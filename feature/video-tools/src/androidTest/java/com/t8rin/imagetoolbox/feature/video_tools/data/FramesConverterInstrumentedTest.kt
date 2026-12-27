/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.graphics.Bitmap
import android.graphics.Color
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.canPreview
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.videoSubtitles
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.ContactSheet
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.FramesConverter
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.animationInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.prepareAnimation
import com.t8rin.imagetoolbox.feature.video_tools.data.input.readMediaBytes
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AnimationFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFrameMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import oupson.apng.decoder.ApngDecoder
import oupson.apng.encoder.ApngEncoder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import kotlin.math.abs

class FramesConverterInstrumentedTest {

    private val context = videoTestContext

    @Test
    fun timelineStartsWithTheFirstFrameWhenAudioStartsEarlier() = runBlocking {
        val input = context.createTestVideo(
            durationMs = 500,
            firstFrameMs = 40
        )
        try {
            val uri = input.toUri()
            assertEquals(40L, FramesConverter.frameTimes(uri).first())
            assertEquals(
                listOf(40L),
                FramesConverter.frameTimes(
                    uri = uri,
                    startMs = 0,
                    endMs = 0
                )
            )
            val frames = mutableListOf<Int>()
            FramesConverter.previews(
                input = uri,
                positions = listOf(0, 40, 100),
                size = 160,
                onFrame = { _, frame ->
                    frames += Color.red(frame.getPixel(80, 60))
                }
            )
            assertEquals(3, frames.size)
            assertEquals(frames[0], frames[1])
            assertTrue(frames[1] < frames[2])
        } finally {
            input.delete()
        }
    }

    @Test
    @OptIn(UnstableApi::class)
    fun unknownHevcProfileDoesNotRequireDecoderInitialization() {
        val format = Format.Builder()
            .setSampleMimeType(MimeTypes.VIDEO_H265)
            .setCodecs("hvc1.4.4.L120.B0")
            .build()
        assertFalse(format.canPreview())
    }

    @Test
    @OptIn(UnstableApi::class)
    fun dolbyVisionPreviewRequiresASupportedDecoderOrCompatibleBaseLayer() {
        val format = Format.Builder()
            .setSampleMimeType(MimeTypes.VIDEO_DOLBY_VISION)
            .setCodecs("dvhe.08.07")
            .setWidth(3840)
            .setHeight(2160)
            .setFrameRate(24f)
            .build()
        val dolbyVision = MediaCodecUtil.getDecoderInfos(MimeTypes.VIDEO_DOLBY_VISION, false, false)
        val hevc = MediaCodecUtil.getDecoderInfos(MimeTypes.VIDEO_H265, false, false)
        assertEquals(
            (dolbyVision + hevc).any { it.isFormatSupported(context, format) },
            format.canPreview()
        )
        val profile5 = format.buildUpon().setCodecs("dvhe.05.07").build()
        assertEquals(
            dolbyVision.any { it.isFormatSupported(context, profile5) },
            profile5.canPreview()
        )
    }

    @Test
    fun editingCopyKeepsAudioAndDisplayOrientation() = runBlocking {
        val input = context.createTestVideo(
            durationMs = 800,
            rotation = 90
        )
        val output = File.createTempFile("editing", ".mp4", context.cacheDir)
        try {
            val uri = input.toUri()
            FramesConverter.toSdr(
                input = uri,
                info = uri.videoInfo(),
                output = output
            )
            val info = output.toUri().videoInfo()
            assertEquals(240, info.width)
            assertEquals(320, info.height)
            assertEquals(1, info.audioTracks.size)
            assertEquals(
                FramesConverter.frameTimes(uri),
                FramesConverter.frameTimes(output.toUri())
            )
        } finally {
            input.delete()
            output.delete()
        }
    }

    @Test
    fun everyFrameUsesSourceTimestampsAndDisplayOrientation() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            durationMs = 800,
            rotation = 90,
            variableFrameRate = true
        )
        try {
            val times = mutableListOf<Long>()
            val levels = mutableListOf<Int>()
            val params = VideoParams.Images(
                mode = VideoFrameMode.All,
                range = VideoRange(
                    startMs = 100,
                    endMs = 600
                )
            )
            extract(
                input = input,
                params = params,
                onFrame = { bitmap, time ->
                    assertEquals(240, bitmap.width)
                    assertEquals(320, bitmap.height)
                    times += time
                    levels += Color.red(bitmap.getPixel(120, 160))
                }
            )
            assertEquals(listOf(125L, 200L, 325L, 400L, 525L), times)
            assertTrue(levels.zipWithNext().all { [a, b] -> a < b })

            val positions = listOf(125L, 170L, 190L, 200L, 325L)
            val previews = mutableListOf<Int>()
            FramesConverter.previews(
                input = input.toUri(),
                positions = positions,
                size = 160,
                onFrame = { _, frame ->
                    previews += Color.red(frame.getPixel(60, 80))
                }
            )
            assertEquals(listOf(levels[0], levels[0], levels[0], levels[1], levels[2]), previews)

            val held = mutableListOf<Long>()
            extract(
                input = input,
                params = params.copy(
                    range = VideoRange(
                        startMs = 201,
                        endMs = 325
                    )
                ),
                onFrame = { bitmap, time ->
                    assertEquals(240, bitmap.width)
                    assertEquals(320, bitmap.height)
                    assertTrue(abs(Color.red(bitmap.getPixel(120, 160)) - levels[1]) < 8)
                    held += time
                }
            )
            assertEquals(listOf(200L), held)
        } finally {
            input.delete()
        }
    }

    @Test
    fun singlePreviewUsesTheVisibleFrameEvenJustBeforeACut() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            durationMs = 500,
            luma = { frame, _, _ -> if (frame < 2) 24 else 224 }
        )
        try {
            val levels = mutableListOf<Int>()
            for (time in listOf(199L, 200L)) {
                FramesConverter.previews(
                    input = input.toUri(),
                    positions = listOf(time),
                    size = 160,
                    onFrame = { _, frame -> levels += Color.red(frame.getPixel(80, 60)) }
                )
            }
            assertEquals(2, levels.size)
            assertTrue(levels.first() < 20 && levels.last() > 220)
        } finally {
            input.delete()
        }
    }

    @Test
    fun sparseSelectionKeepsExactFramesAtFractionalMillisecondBoundaries() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            fps = 24,
            luma = { frame, _, _ -> if (frame == 1 || frame == 31) 224 else 24 }
        )
        try {
            val positions = listOf(41L, 1291L)
            val times = mutableListOf<Long>()
            extract(
                input = input,
                params = VideoParams.Images(positions = positions),
                onFrame = { bitmap, time ->
                    assertTrue(Color.red(bitmap.getPixel(160, 120)) > 220)
                    times += time
                }
            )
            assertEquals(positions, times)
        } finally {
            input.delete()
        }
    }

    @Test
    fun selectedFramesMatchPortraitPreviewsAt24Fps() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            durationMs = 500,
            fps = 24,
            rotation = 90
        )
        try {
            val uri = input.toUri()
            val times = FramesConverter.frameTimes(uri)
            assertEquals(12, times.size)
            val positions = listOf(times[1], times[4], times[7])
            assertEquals(listOf(41L, 166L, 291L), positions)
            val previews = mutableListOf<Int>()
            FramesConverter.previews(
                input = uri,
                positions = positions,
                size = 160,
                timestamps = times,
                onFrame = { index, frame ->
                    assertEquals(index, previews.size)
                    assertEquals(120, frame.width)
                    assertEquals(160, frame.height)
                    previews += Color.red(frame.getPixel(60, 80))
                }
            )
            val actual = mutableListOf<Long>()
            extract(
                input = input,
                params = VideoParams.Images(positions = positions),
                onFrame = { frame, time ->
                    val level = Color.red(frame.getPixel(120, 160))
                    assertTrue(abs(previews[actual.size] - level) < 8)
                    actual += time
                }
            )
            assertEquals(positions, actual)

            var attempts = 0
            val failure = runCatching {
                extract(
                    input = input,
                    params = VideoParams.Images(positions = positions),
                    onFrame = { _, _ ->
                        attempts++
                        throw IOException("Cannot save frame")
                    }
                )
            }.exceptionOrNull()
            assertTrue(failure is IOException)
            assertEquals(1, attempts)
        } finally {
            input.delete()
        }
    }

    @Test
    fun positionsIntervalsAndContactSheetUseRequestedFrames() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            durationMs = 800
        )
        try {
            val positions = listOf(0L, 300L, 700L)
            val times = mutableListOf<Long>()
            extract(
                input = input,
                params = VideoParams.Images(positions = positions),
                onFrame = { _, time -> times += time }
            )
            assertEquals(positions, times)

            val levels = mutableListOf<Int>()
            extract(
                input = input,
                params = VideoParams.Images(
                    mode = VideoFrameMode.Interval,
                    intervalMs = 200
                ),
                onFrame = { bitmap, _ ->
                    levels += Color.red(bitmap.getPixel(160, 120))
                }
            )
            assertEquals(4, levels.size)
            assertTrue(levels.zipWithNext().all { [a, b] -> a < b })
            var sheets = 0
            val params = VideoParams.ContactSheet(
                columns = 2,
                rows = 2,
                width = 320,
                spacing = 0,
                margin = 0
            )
            extract(
                input = input,
                params = params,
                onFrame = { sheet, _ ->
                    sheets++
                    assertEquals(320, sheet.width)
                    assertEquals(240, sheet.height)
                    levels.forEachIndexed { index, expected ->
                        val pixel = sheet.getPixel(index % 2 * 160 + 80, index / 2 * 120 + 60)
                        assertTrue(abs(Color.red(pixel) - expected) < 8)
                    }
                }
            )
            assertEquals(1, sheets)
        } finally {
            input.delete()
        }
    }

    @Test
    fun oversizedContactSheetStillAllowsScaledPreview() {
        val info = VideoInfo(
            width = 160,
            height = 640,
            durationMs = 800
        )
        val params = VideoParams.ContactSheet(
            columns = 1,
            rows = 10,
            width = 4096
        )
        val preview = ContactSheet(
            info = info,
            params = params,
            maxSize = 320
        ).bitmap
        assertEquals(320, preview.height)
        assertEquals(8, preview.width)
        preview.recycle()

        for (extension in listOf("jpg", "JPEG")) {
            val error = assertThrows(IllegalArgumentException::class.java) {
                ContactSheet(
                    info = info,
                    params = params,
                    extension = extension
                )
            }
            assertEquals(context.getString(R.string.data_is_too_large), error.message)
        }
        val error = assertThrows(IllegalArgumentException::class.java) {
            ContactSheet(
                info = info,
                params = params,
                extension = "png"
            )
        }
        assertEquals(context.getString(R.string.oom_description), error.message)
    }

    @Test
    @OptIn(UnstableApi::class)
    fun oversizedSubtitlesAreRejectedBeforeParsing() {
        val input = File.createTempFile("subtitles", ".srt", context.cacheDir)
        try {
            RandomAccessFile(input, "rw").use { it.setLength(Runtime.getRuntime().maxMemory()) }
            val error = assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    input.toUri().videoSubtitles(VideoParams.Subtitles())
                }
            }
            assertEquals(context.getString(R.string.file_is_too_large), error.message)
        } finally {
            input.delete()
        }
    }

    @Test
    fun mediaReaderHandlesInaccurateSizeAndCancellationBetweenChunks() = runBlocking {
        val input = File.createTempFile("media", ".gif", context.cacheDir)
        try {
            val bytes = ByteArray(DEFAULT_BUFFER_SIZE * 2 + 1) { it.toByte() }
            val stream = object : ByteArrayInputStream(bytes) {
                override fun available(): Int = Int.MAX_VALUE
            }
            assertArrayEquals(bytes, input.toUri().readMediaBytes(stream))

            var reads = 0
            val job = launch {
                val cancelled = object : ByteArrayInputStream(bytes) {
                    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                        reads++
                        cancel()
                        return super.read(buffer, offset, length)
                    }
                }
                input.toUri().readMediaBytes(cancelled)
            }
            job.join()
            assertTrue(job.isCancelled)
            assertEquals(1, reads)
        } finally {
            input.delete()
        }
    }

    @Test
    fun allAnimationFormatsPreserveTimingOrderAndRepeats() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            width = 640,
            height = 480,
            durationMs = 800
        )
        try {
            val source = input.toUri().videoInfo()
            AnimationFormat.entries.forEach { format ->
                val animation =
                    File.createTempFile("animation", ".${format.name}", context.cacheDir)
                val output = File.createTempFile("animation", ".mp4", context.cacheDir)
                try {
                    val params = VideoParams.ToAnimation(
                        range = VideoRange(
                            startMs = 0,
                            endMs = 730
                        ),
                        format = format,
                        width = 160,
                        fps = 5
                    )
                    FramesConverter.convert(
                        input = input.toUri(),
                        info = source,
                        params = params,
                        output = animation,
                        onProgress = {},
                        onImage = { _, _ -> error("Image") }
                    )
                    val info = animation.toUri().animationInfo()
                    assertEquals(format.name, 160, info.width)
                    assertEquals(format.name, 120, info.height)
                    assertEquals(format.name, 730L, info.durationMs)
                    val [clip, clipInfo] = requireNotNull(animation.toUri().prepareAnimation())
                    try {
                        assertEquals(format.name, 730L, clipInfo.durationMs)
                        val times = FramesConverter.frameTimes(clip.toUri())
                        assertTrue(format.name, times.containsAll(listOf(0L, 200L, 400L, 600L)))
                        assertTrue(
                            format.name,
                            times.zipWithNext().all { [a, b] -> b - a in 1..34 })
                    } finally {
                        clip.delete()
                        clip.parentFile?.delete()
                    }
                    FramesConverter.convert(
                        input = animation.toUri(),
                        info = info,
                        params = VideoParams.FromAnimation(repeats = 2),
                        output = output,
                        onProgress = {},
                        onImage = { _, _ -> error("Image") }
                    )
                    val levels = mutableListOf<Int>()
                    val times = mutableListOf<Long>()
                    extract(
                        input = output,
                        params = VideoParams.Images(mode = VideoFrameMode.All),
                        onFrame = { bitmap, time ->
                            levels += Color.red(bitmap.getPixel(80, 60))
                            times += time
                        }
                    )
                    val expected = listOf(0L, 200L, 400L, 600L, 730L, 930L, 1130L, 1330L)
                    assertEquals(format.name, expected.size, times.size)
                    times.forEachIndexed { i, pts ->
                        assertTrue("$format frame $i at $pts", abs(pts - expected[i]) <= 1)
                    }
                    levels.chunked(4).forEach { loop ->
                        assertTrue(format.name, loop.zipWithNext().all { [a, b] -> a < b })
                    }
                } finally {
                    output.delete()
                    animation.delete()
                }
            }
        } finally {
            input.delete()
        }
    }

    @Test
    fun animationStartsWithFrameVisibleAtCut() = runBlocking {
        val input =
            context.createTestVideo(
                withAudio = false,
                durationMs = 800,
                variableFrameRate = true
            )
        val output = File.createTempFile("clip", ".png", context.cacheDir)
        try {
            val params = VideoParams.ToAnimation(
                range = VideoRange(
                    startMs = 100,
                    endMs = 340
                ),
                format = AnimationFormat.Apng,
                width = 160,
                fps = 10
            )
            val uri = input.toUri()
            FramesConverter.convert(
                input = uri,
                info = uri.videoInfo(),
                params = params,
                output = output,
                onProgress = {},
                onImage = { _, _ -> error("Image") }
            )
            assertEquals(240L, output.toUri().animationInfo().durationMs)
            val levels = mutableListOf<Int>()
            output.inputStream().use { stream ->
                ApngDecoder(stream).decodeAsync(
                    coroutineContext = coroutineContext,
                    onGetFrame = { bitmap ->
                        levels += Color.red(bitmap.getPixel(80, 60))
                    }
                )
            }
            assertEquals(3, levels.size)
            assertTrue(levels.first() < 20)
            assertTrue(levels[1] > levels.first() + 40)
            assertEquals(levels[1], levels[2])
        } finally {
            input.delete()
            output.delete()
        }
    }

    @Test
    fun transparentOddSizedAnimationUsesBackgroundAndCustomRate() = runBlocking {
        val input = File.createTempFile("odd-animation", ".png", context.cacheDir)
        val output = File.createTempFile("odd-animation", ".mp4", context.cacheDir)
        try {
            input.outputStream().use { stream ->
                val encoder = ApngEncoder(
                    outputStream = stream,
                    width = 159,
                    height = 119,
                    numberOfFrames = 2
                )
                encoder.setOptimiseApng(false)
                val frame = createBitmap(159, 119)
                encoder.writeFrame(frame, 200f)
                frame.eraseColor(Color.RED)
                encoder.writeFrame(frame, 350f)
                encoder.writeEnd()
            }
            FramesConverter.convert(
                input = input.toUri(),
                info = input.toUri().animationInfo(),
                params = VideoParams.FromAnimation(
                    fps = 10,
                    background = Color.GREEN
                ),
                output = output,
                onProgress = {},
                onImage = { _, _ -> error("Image") }
            )
            val colors = mutableListOf<Int>()
            val times = mutableListOf<Long>()
            extract(
                input = output,
                params = VideoParams.Images(mode = VideoFrameMode.All),
                onFrame = { bitmap, time ->
                    assertEquals(160, bitmap.width)
                    assertEquals(120, bitmap.height)
                    colors += bitmap.getPixel(80, 60)
                    times += time
                }
            )
            assertEquals(listOf(0L, 100L), times)
            assertTrue(Color.green(colors.first()) > 220 && Color.red(colors.first()) < 40)
            assertTrue(Color.red(colors.last()) > 220 && Color.green(colors.last()) < 40)
        } finally {
            input.delete()
            output.delete()
        }
    }

    private suspend fun extract(
        input: File,
        params: VideoParams,
        onFrame: suspend (Bitmap, Long) -> Unit
    ) = withContext(Dispatchers.IO) {
        val output = File.createTempFile("images", ".tmp", context.cacheDir)
        try {
            val uri = input.toUri()
            FramesConverter.convert(
                input = uri,
                info = uri.videoInfo(),
                params = params,
                output = output,
                onProgress = {},
                onImage = onFrame
            )
        } finally {
            output.delete()
        }
    }

}