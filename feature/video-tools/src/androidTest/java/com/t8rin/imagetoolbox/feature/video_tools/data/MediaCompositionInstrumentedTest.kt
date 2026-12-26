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
import android.graphics.Paint
import android.graphics.PixelFormat
import android.media.ImageReader
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import com.t8rin.exif.ExifInterface
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioDuration
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
import com.t8rin.imagetoolbox.feature.video_tools.data.export.VideoExporter
import com.t8rin.imagetoolbox.feature.video_tools.data.export.mediaComposition
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.animationInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoFrame
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.sourcePosition
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.createCompositionPlayer
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import oupson.apng.encoder.ApngEncoder
import java.io.File
import kotlin.math.abs

@OptIn(UnstableApi::class, ExperimentalApi::class)
class MediaCompositionInstrumentedTest {

    private val context = videoTestContext
    private val files = mutableListOf<File>()
    private val exporter = VideoExporter(
        object : WatermarkApplier<Bitmap> {
            override suspend fun applyWatermark(
                image: Bitmap,
                originalSize: Boolean,
                params: WatermarkParams
            ) = error("Unexpected watermark")

            override suspend fun checkHiddenWatermark(image: Bitmap) = error("Unexpected check")
        }
    )

    @After
    fun tearDown() {
        files.forEach { it.delete() }
    }

    @Test
    fun slideshowPreservesIndividualDurationsAndLoopsAudio() = runBlocking(Dispatchers.IO) {
        val first = image(createBitmap(320, 240).applyCanvas {
            drawColor(Color.GREEN)
            drawRect(0f, 0f, 52f, 240f, Paint().apply { color = Color.RED })
        })
        val second = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) }, "bin")
        val audio = video(800)
        val params = VideoParams.Merge(
            clips = listOf(first.still(700), second.still(1100)),
            soundtrack = VideoParams.ReplaceAudio(audio = audio.toString(), audioDurationMs = 800),
            zoom = 100
        )
        val preview = params.mediaComposition(listOf(first, second), first.imageVideoInfo())
        assertEquals(2, preview.sequences.size)
        assertEquals(
            listOf(700_000L, 1_100_000L),
            preview.sequences.first().editedMediaItems.map { it.durationUs }
        )
        val output = export(params, first, second)
        output.checkDuration(1800)
        output.checkFrame(50) { assertTrue(Color.red(it.getPixel(26, 120)) > 190) }
        output.checkFrame(550) { assertTrue(Color.green(it.getPixel(26, 120)) > 190) }
        output.checkFrame(950) { assertTrue(Color.blue(it.getPixel(160, 120)) > 190) }
        assertTrue(output.peak(1250..1550) > 5000)
    }

    @Test
    fun audioCoverLastsForTheEntireTrack() = runBlocking(Dispatchers.IO) {
        val cover = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) })
        val audio = video()
        val params = VideoParams.AudioToVideo(
            soundtrack = VideoParams.ReplaceAudio(
                audio = audio.toString(),
                audioDurationMs = audio.audioDuration()
            )
        )
        val output = export(params, cover)
        output.checkDuration(2000)
        output.checkFrame(1750) { assertTrue(Color.blue(it.getPixel(160, 120)) > 190) }
        assertTrue(output.peak(1500..1750) > 5000)
    }

    @Test
    fun mirroredPhotoMatchesTheTimelineAndExport() = runBlocking(Dispatchers.IO) {
        val source = file("jpg")
        val image = createBitmap(320, 240).applyCanvas {
            drawColor(Color.BLUE)
            drawRect(0f, 0f, 160f, 240f, Paint().apply { color = Color.RED })
        }
        source.outputStream().use { image.compress(Bitmap.CompressFormat.JPEG, 100, it) }
        ExifInterface(source).apply {
            setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL.toString()
            )
            saveAttributes()
        }
        val input = source.toUri()
        val clip = input.still(600)
        fun checkMirror(bitmap: Bitmap) {
            assertTrue(Color.blue(bitmap.getPixel(80, 120)) > 190)
            assertTrue(Color.red(bitmap.getPixel(240, 120)) > 190)
        }
        checkMirror(input.imageVideoFrame(clip.info, 320))
        val output = export(VideoParams.Merge(clips = listOf(clip)), input)
        output.checkFrame(300, ::checkMirror)
    }

    @Test
    fun mergeInsertsSilentImageAndScalesTheLastClipAudio() = runBlocking(Dispatchers.IO) {
        val first = video(1000)
        val second = video(1000)
        val slide = image(createBitmap(320, 240).apply { eraseColor(Color.RED) })
        val params = VideoParams.Merge(
            clips = listOf(first.clip(), slide.still(700), second.clip().copy(volume = 0.25f))
        )
        val result = export(params, first, slide, second)
        result.checkDuration(2700)
        result.checkFrame(1350) {
            assertTrue(Color.red(it.getPixel(160, 120)) > 190)
            assertTrue(Color.green(it.getPixel(160, 120)) < 50)
        }
        val original = result.peak(200..700)
        val last = result.peak(1900..2400)
        assertTrue(original > 5000)
        assertTrue("original=$original last=$last", last.toFloat() / original in 0.15f..0.35f)
        assertTrue(result.peak(1150..1450) < 200)
    }

    @Test
    fun mergeKeepsVideoSoundAndAddsDelayedMusicOverThePhoto() = runBlocking(Dispatchers.IO) {
        val clip = video(1000)
        val slide = image(createBitmap(120, 240).apply { eraseColor(Color.GREEN) })
        val music = video(800)
        val params = VideoParams.Merge(
            clips = listOf(clip.clip(), slide.still(800)),
            crop = true,
            soundtrack = VideoParams.ReplaceAudio(
                audio = music.toString(),
                audioDurationMs = 800,
                offsetMs = 1000,
                volume = 0.25f
            )
        )
        var frame = VideoPreviewFrame(params)
        val preview =
            params.mediaComposition(listOf(clip, slide), params.clips.first().info) { frame }
        val zoom = preview.effects.videoEffects.single() as MatrixTransformation
        val middleUs = (params.clips.first().durationMs + 400) * 1000
        assertTrue(zoom.getMatrix(middleUs).isIdentity)
        frame = VideoPreviewFrame(params.copy(zoom = 100))
        assertEquals(1.5f, zoom.getMatrix(middleUs).mapRadius(1f), 0.01f)
        assertTrue(zoom.getMatrix(500_000).isIdentity)

        val output = export(params, clip, slide)
        output.checkDuration(1800)
        output.checkFrame(1400) { assertTrue(Color.green(it.getPixel(10, 120)) > 190) }
        val original = output.peak(200..700)
        val added = output.peak(1200..1600)
        assertTrue(original > 5000)
        assertTrue("original=$original added=$added", added.toFloat() / original in 0.15f..0.35f)
    }

    @Test
    fun freezeInsertsTheSelectedFrameAndResumesSound() = runBlocking(Dispatchers.IO) {
        val input = video()
        lateinit var still: Uri
        input.checkFrame(600) { still = image(it) }
        val params =
            VideoParams.Freeze(positionMs = 600, durationMs = 800, image = still.toString())
        assertEquals(600L, params.sourcePosition(900))
        assertEquals(1400L, params.sourcePosition(2200))
        val result = export(params, input)
        result.checkDuration(2800)
        val expected = input.red(600)
        assertTrue(abs(result.red(800) - expected) < 16)
        assertTrue(abs(result.red(1200) - expected) < 16)
        assertTrue(abs(result.red(2200) - input.red(1400)) < 16)
        assertTrue(result.peak(850..1150) < 200)
        assertTrue(result.peak(1850..2150) > 5000)
    }

    @Test
    fun collagePlaysBothInputsUntilTheShorterOneEnds() = runBlocking(Dispatchers.IO) {
        val first = video()
        val second = video(1000)
        val params = VideoParams.Collage(clips = listOf(first.clip(), second.clip()))
        val result = export(params, first, second)
        result.checkDuration(1000)
        result.checkFrame(700) {
            val left = Color.red(it.getPixel(80, 120))
            val right = Color.red(it.getPixel(240, 120))
            assertTrue("left=$left right=$right", left in 55..125 && right > left + 40)
        }
        assertTrue(result.peak(250..700) > 5000)
    }

    @Test
    fun collagePreviewHandlesRemovingAClipAtTheSelectedTime() = runBlocking(Dispatchers.IO) {
        val first = video()
        val second = video(1000)
        val params = VideoParams.Collage(clips = listOf(first.clip(), second.clip()))
        val [left, right] = params.previewAt(700, first, second)
        assertTrue("left=$left right=$right", left in 55..125 && right > left + 40)
        val single = params.copy(clips = params.clips.take(1))
        val [start, end] = single.previewAt(700, first)
        assertTrue("start=$start end=$end", start in 55..125 && abs(start - end) < 10)
    }

    @Test
    fun overlayPreviewUsesTheTimeOfEachTrack() = runBlocking(Dispatchers.IO) {
        val first = video()
        val second = video(1000)
        val params = VideoParams.Overlay(
            video = second.toString(),
            info = second.videoInfo(),
            scale = 50,
            x = 100,
            y = 0,
            startMs = 900,
            durationMs = 700
        )
        val [base, overlay] = params.previewAt(1000, first)
        assertTrue("base=$base overlay=$overlay", base > overlay + 50)
    }

    private suspend fun VideoParams.previewAt(timeMs: Long, vararg inputs: Uri): Pair<Int, Int> {
        val preview = mediaComposition(inputs.toList(), inputs.first().videoInfo())
        return withContext(Dispatchers.Main) {
            val frame = CompletableDeferred<Pair<Int, Int>>()
            ImageReader.newInstance(320, 240, PixelFormat.RGBA_8888, 2).use { reader ->
                reader.setOnImageAvailableListener({ source ->
                    source.acquireLatestImage()?.use { image ->
                        val plane = image.planes.first()
                        fun red(x: Int): Int = plane.buffer.get(
                            120 * plane.rowStride + x * plane.pixelStride
                        ).toInt() and 255

                        frame.complete(red(80) to red(240))
                    }
                }, null)
                val player = createCompositionPlayer()
                try {
                    player.addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            frame.completeExceptionally(error)
                        }
                    })
                    player.setVideoSurface(reader.surface, Size(320, 240))
                    player.setComposition(preview, timeMs)
                    player.prepare()
                    withTimeout(10_000) { frame.await() }
                } finally {
                    player.release()
                }
            }
        }
    }

    @Test
    fun overlayIsOnlyVisibleAtTheRequestedTimeAndPosition() = runBlocking(Dispatchers.IO) {
        val first = video()
        val second = video(1000)
        val params = VideoParams.Overlay(
            video = second.toString(),
            info = second.videoInfo(),
            scale = 50,
            x = 100,
            y = -100,
            startMs = 900,
            durationMs = 700
        )
        val result = export(params, first)
        result.checkDuration(2000)
        result.checkFrame(1000) {
            val base = Color.red(it.getPixel(80, 60))
            val overlay = Color.red(it.getPixel(240, 180))
            assertTrue("base=$base overlay=$overlay", base > overlay + 50)
        }
        for (time in listOf(400L, 1800L)) {
            result.checkFrame(time) {
                val base = Color.red(it.getPixel(80, 60))
                val overlay = Color.red(it.getPixel(240, 180))
                assertTrue("time=$time base=$base overlay=$overlay", abs(base - overlay) < 10)
            }
        }
        assertTrue(result.peak(1150..1350) > 5000)
    }

    @Test
    fun animatedStickerPreservesTransparencyAndFrameDelays() = runBlocking(Dispatchers.IO) {
        val video = video()
        val sticker = file("png")
        sticker.outputStream().use { stream ->
            val encoder = ApngEncoder(stream, 160, 120, 2)
            encoder.setOptimiseApng(false)
            val frame = createBitmap(160, 120)
            encoder.writeFrame(frame, 300f)
            frame.eraseColor(Color.RED)
            encoder.writeFrame(frame, 200f)
            encoder.writeEnd()
        }
        val params = VideoParams.Overlay(
            video = sticker.toUri().toString(),
            animation = true,
            info = sticker.toUri().animationInfo(),
            scale = 50,
            x = 0,
            y = 0,
            startMs = 400,
            durationMs = 1000
        )
        val result = export(params, video)
        result.checkDuration(2000)
        for (time in listOf(500L, 800L, 1100L, 1300L, 1500L)) {
            result.checkFrame(time) {
                val center = it.getPixel(160, 120)
                val corner = it.getPixel(40, 30)
                if (time == 800L || time == 1300L) {
                    assertTrue("time=$time", Color.red(center) > 190 && Color.green(center) < 50)
                    assertTrue(abs(Color.red(corner) - Color.green(corner)) < 10)
                } else {
                    assertTrue("time=$time", abs(Color.red(center) - Color.red(corner)) < 10)
                }
            }
        }
        assertTrue(result.peak(1000..1250) > 5000)
    }

    private fun file(extension: String) =
        File.createTempFile("composition", ".$extension", context.cacheDir).also(files::add)

    private suspend fun video(durationMs: Int = 2000): Uri =
        context.createTestVideo(durationMs = durationMs).also(files::add).toUri()

    private fun image(bitmap: Bitmap, extension: String = "png"): Uri {
        val input = file(extension)
        input.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return input.toUri()
    }

    private fun Uri.still(durationMs: Long) = VideoClip(imageVideoInfo(), toString(), durationMs)

    private fun Uri.clip() = VideoClip(videoInfo(), toString())

    private suspend fun export(params: VideoParams, vararg inputs: Uri): Uri {
        val output = file("mp4")
        exporter.export(inputs.toList(), params, output) {}
        return output.toUri()
    }

    private fun Uri.checkDuration(expectedMs: Long) {
        val info = videoInfo()
        assertEquals(1, info.audioTracks.size)
        assertEquals(320, info.width)
        assertEquals(240, info.height)
        assertTrue("duration=${info.durationMs}", abs(info.durationMs - expectedMs) <= 150)
    }

    private fun Uri.red(timeMs: Long): Int {
        var value = 0
        checkFrame(timeMs) { value = Color.red(it.getPixel(160, 120)) }
        return value
    }

    private fun Uri.checkFrame(timeMs: Long, check: (Bitmap) -> Unit) {
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(context, this)
            val frame = requireNotNull(
                reader.getFrameAtTime(timeMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
            )
            check(frame)
            frame.recycle()
        } finally {
            reader.release()
        }
    }

    private suspend fun Uri.peak(rangeMs: IntRange): Int {
        var peak = 0
        decodePcm(
            input = this,
            track = 0,
            onFormat = { _, _ -> },
            onBuffer = { buffer, timeUs ->
                if ((timeUs / 1000).toInt() in rangeMs) {
                    while (buffer.hasRemaining()) peak = maxOf(peak, abs(buffer.short.toInt()))
                }
            }
        )
        return peak
    }
}