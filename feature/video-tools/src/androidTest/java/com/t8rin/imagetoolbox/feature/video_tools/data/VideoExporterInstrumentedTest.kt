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
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.t8rin.exif.ExifInterface
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerOutline
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.analyzeAudio
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioDuration
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.BrightnessFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.CubeLutFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MotionHeatmapFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MotionHeatmapFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ToneCurvesFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.readCubeLut
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.stabilization
import com.t8rin.imagetoolbox.feature.video_tools.data.export.VideoExporter
import com.t8rin.imagetoolbox.feature.video_tools.data.export.createMotionPhoto
import com.t8rin.imagetoolbox.feature.video_tools.data.export.fromAnimation
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.ReverseVideo
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.animationInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.cameraPath
import com.t8rin.imagetoolbox.feature.video_tools.data.input.copyPart
import com.t8rin.imagetoolbox.feature.video_tools.data.input.extractMotionVideo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.repair.repairVideo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.CameraPath
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.Mp4Mode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoBitrateMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCodec
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoExportParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoScale
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoSplitMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.output
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.withValue
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkingType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import oupson.apng.encoder.ApngEncoder
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class VideoExporterInstrumentedTest {

    private val context = videoTestContext
    private val files = mutableListOf<File>()
    private val exporter = VideoExporter(
        object : WatermarkApplier<Bitmap> {
            override suspend fun applyWatermark(
                image: Bitmap,
                originalSize: Boolean,
                params: WatermarkParams
            ): Bitmap {
                assertTrue(originalSize)
                val type = params.watermarkingType as WatermarkingType.Text
                assertEquals(files.first().nameWithoutExtension, type.text)
                return image.apply { eraseColor(Color.WHITE) }
            }

            override suspend fun checkHiddenWatermark(image: Bitmap) = error("Unexpected check")
        }
    )

    @After
    fun tearDown() {
        files.forEach { it.delete() }
    }

    @Test
    fun keepAndRemoveSections() = runBlocking {
        val input = input()
        val cut = VideoParams.Trim(
            VideoRange(
                startMs = 500,
                endMs = 1_500
            )
        )
        export(
            input = input,
            params = cut
        ).videoInfo().checkDuration(1_000)
        export(
            input = input,
            params = cut.copy(remove = true)
        ).videoInfo().checkDuration(1_000)
        export(
            input = input,
            params = cut.copy(fast = true)
        ).videoInfo().checkDuration(1_000)
    }

    @Test
    fun cancellingAfterWritingAPreviewRemovesTheTemporaryDirectory() = runBlocking(Dispatchers.IO) {
        lateinit var directory: File
        val job = launch(Dispatchers.Default) {
            cacheVideoPreview(
                dispatcher = Dispatchers.IO,
                write = { folder ->
                    directory = folder
                    File(folder, "frame.png").writeBytes(byteArrayOf(1, 2))
                    cancel()
                }
            )
            fail("Cancelled preview returned a file")
        }
        job.join()
        assertTrue(job.isCancelled)
        assertTrue(!directory.exists())
    }

    @Test
    fun createdMotionPhotoRoundTripsThroughExtractor() = runBlocking(Dispatchers.IO) {
        val source = input()
        val video = source.toFile()
        val motion = createFile("jpg")
        exporter.createMotionPhoto(
            input = source,
            info = source.videoInfo().copy(sizeBytes = video.length()),
            cover = createBitmap(160, 120).apply { eraseColor(Color.MAGENTA) },
            positionMs = 750,
            output = motion,
            onProgress = {}
        )
        val clip = createFile("mp4")
        val parts = motion.toUri().extractMotionVideo(clip)
        assertEquals(video.length(), parts.videoSize)
        assertEquals(parts.photoSize, parts.videoStart)
        assertTrue(clip.readBytes().contentEquals(video.readBytes()))
        val bitmap = BitmapFactory.decodeFile(motion.path)
        assertEquals(160, bitmap.width)
        assertTrue(Color.blue(bitmap.getPixel(50, 50)) > 230)
        assertTrue(Color.red(bitmap.getPixel(50, 50)) > 230)
    }

    @Test
    fun motionPhotoUsesTheFrameAtItsPresentationTimestamp() = runBlocking(Dispatchers.IO) {
        val video = context.createTestVideo(
            withAudio = false,
            luma = { frame, _, _ ->
                if (frame == 12) 224 else 24
            }
        ).also(files::add)
        val motion = createFile("jpg")
        exporter.createMotionPhoto(
            input = video.toUri(),
            info = video.toUri().videoInfo().copy(sizeBytes = video.length()),
            cover = null,
            positionMs = 1200,
            output = motion,
            onProgress = {}
        )
        val bitmap = BitmapFactory.decodeFile(motion.path)
        assertEquals(320, bitmap.width)
        assertEquals(240, bitmap.height)
        assertTrue(Color.red(bitmap.getPixel(160, 120)) > 200)
        val xmp = requireNotNull(ExifInterface(motion).getAttribute(ExifInterface.TAG_XMP))
        assertTrue(xmp.contains("MotionPhotoPresentationTimestampUs=\"1200000\""))
        val clip = createFile("mp4")
        motion.toUri().extractMotionVideo(clip)
        assertTrue(clip.readBytes().contentEquals(video.readBytes()))
    }

    @Test
    fun stabilizationRequiresCameraMotionBeforePreviewAndExport() {
        val params = VideoParams.Stabilizer()
        assertFalse(params.previewReady)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking(Dispatchers.IO) {
                val source = input()
                exporter.buildComposition(
                    inputs = listOf(source),
                    params = params,
                    info = source.videoInfo()
                )
            }
        }
    }

    @Test
    fun stabilizationReducesHorizontalCameraShake() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(
            withAudio = false,
            luma = { frame, x, y ->
                val column = x - if (frame % 2 == 0) 0 else 6
                if ((column / 32 + y / 24) % 2 == 0) 30 else 210
            }
        ).also(files::add).toUri()
        val path = source.cameraPath()
        assertEquals(0, path.samples.last().scene)
        val offset = path.samples[5].x - path.samples[4].x
        assertEquals(6f, offset * 320, 1f)
        val output = export(
            input = source,
            params = VideoParams.Stabilizer(
                path = path,
                strength = 100,
                autoCrop = false
            )
        )
        val stabilized = output.cameraPath()
        val remaining = stabilized.samples.zipWithNext { a, b -> abs(a.x - b.x) * 320 }
        assertEquals(0, stabilized.samples.last().scene)
        assertTrue("Jitter $remaining", remaining.average() < 2.0)
    }

    @Test
    fun stabilizationTracksShortIntervalsOnVariableRateVideo() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(
            withAudio = false,
            durationMs = 500,
            fps = 60,
            variableFrameRate = true,
            luma = { frame, x, y ->
                val row = y - if (frame % 2 == 0) 0 else 4
                if ((x / 32 + row / 24) % 2 == 0) 30 else 210
            }
        ).also(files::add).toUri()
        val path = source.cameraPath()
        assertEquals(30, path.samples.size)
        val corrections = path.smooth(
            windowMs = 300,
            aspect = 320f / 240
        )
        for (index in 10..19) {
            val sample = path.samples[index]
            val offset = if (index % 2 == 0) 0f else 4f
            assertEquals(offset, sample.y * 240, 1f)
            assertEquals(2f, (sample.y + corrections.at(sample.timeUs).y) * 240, 0.5f)
        }
    }

    @Test
    fun stabilizationKeepsSteadyPansIndependentAcrossACut() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(
            withAudio = false,
            luma = { frame, x, y ->
                val offset = if (frame < 9) frame * 2 else (19 - frame) * 2
                when {
                    frame in 9..10 -> 128
                    ((x + 32 - offset) / 32 + y / 24) % 2 == 0 -> 30
                    else -> 210
                }
            }
        ).also(files::add).toUri()
        val path = source.cameraPath()
        val samples = path.samples
        assertTrue(samples[8].scene != samples[11].scene)
        assertEquals(16f, (samples[8].x - samples.first().x) * 320, 1f)
        assertEquals(-16f, (samples.last().x - samples[11].x) * 320, 1f)
        val corrections = path.smooth(
            windowMs = 1_000,
            aspect = 320f / 240
        )
        for (sample in corrections.samples) {
            assertEquals(0f, sample.x * 320, 0.5f)
            assertEquals(0f, sample.y * 240, 0.5f)
        }
    }

    @OptIn(UnstableApi::class)
    @Test
    fun stabilizationPreviewMatchesExportAndKeepsAllCornersCovered() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(luma = { _, _, _ -> 195 }).also(files::add).toUri()
        val path = CameraPath(
            List(20) { index ->
                val shake = if (index % 2 == 0) -1f else 1f
                CameraPath.Sample(
                    timeUs = index * 100_000L,
                    x = shake * if (index == 8) 0.3f else 0.06f,
                    y = -shake * 0.04f,
                    angle = shake * 0.08f,
                    scene = if (index < 11) 0 else 1
                )
            }
        )
        val info = source.videoInfo()
        val params = VideoParams.Stabilizer(
            path = path,
            strength = 100
        )
        var live = params.copy(strength = 0)
        val preview = path.stabilization(
            params = params,
            info = info,
            preview = { VideoPreviewFrame(live) }
        )
        assertTrue(preview.getMatrix(800_000).isIdentity)
        live = params
        val exportEffect = path.stabilization(
            params = params,
            info = info,
            preview = null
        )
        for (timeUs in listOf(800_000L, 1_100_000L, 350_000L)) {
            val matrix = preview.getMatrix(timeUs)
            assertTrue(!matrix.isIdentity)
            assertEquals(exportEffect.getMatrix(timeUs), matrix)
        }

        val result = export(
            input = source,
            params = params
        )
        assertEquals(1, result.videoInfo().audioTracks.size)
        var count = 0
        MediaDecoder(
            input = result,
            video = true
        ).use { decoder ->
            decoder.frames(
                startUs = 0,
                endUs = 2_000_000,
                onFrame = { image, timeUs ->
                    val plane = image.planes.first()
                    for (x in listOf(0, image.width - 1)) {
                        for (y in listOf(0, image.height - 1)) {
                            val offset = y * plane.rowStride + x * plane.pixelStride
                            val luma = plane.buffer.get(offset).toInt() and 0xff
                            assertTrue("Empty corner ($x, $y) at $timeUs", luma > 150)
                        }
                    }
                    count++
                }
            )
        }
        assertEquals(20, count)
    }

    @Test
    fun cancelledStabilizationCanRetryOnRotatedVariableRateVideo() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(
            withAudio = false,
            rotation = 90,
            variableFrameRate = true,
            luma = { frame, x, y ->
                val column = x - if (frame % 2 == 0) 0 else 6
                if ((column / 32 + y / 24) % 2 == 0) 30 else 210
            }
        ).also(files::add).toUri()
        val job = launch {
            source.cameraPath(onProgress = { if (it >= 0.3f) cancel() })
            fail("Cancelled camera analysis completed")
        }
        job.join()
        assertTrue(job.isCancelled)
        val path = source.cameraPath()
        assertEquals(20, path.samples.size)
        val before = path.samples[4]
        val after = path.samples[5]
        assertEquals(125_000L, after.timeUs - before.timeUs)
        assertEquals(0f, (after.x - before.x) * 240, 1f)
        assertEquals(6f, (after.y - before.y) * 320, 1f)
    }

    private fun heatmapFilter(
        sensitivity: Int = 55,
        trailMs: Int = 400,
        opacity: Int = 85
    ) = VideoParams.Filters(
        listOf(
            MotionHeatmapFilter(
                value = MotionHeatmapFilterCodec.Default.copy(
                    sensitivity = sensitivity,
                    trailMs = trailMs,
                    opacity = opacity
                )
            )
        )
    )

    @Test
    fun heatmapHistoryStartsAtTheSelectedIntervalAndStopsAtItsEnd() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(
            withAudio = false,
            luma = { frame, _, _ ->
                if (frame % 2 == 0) 16 else 150
            }
        ).also(files::add).toUri()
        val params = heatmapFilter(opacity = 100).copy(
            range = VideoRange(
                startMs = 400,
                endMs = 1_000
            )
        )
        val output = export(
            input = source,
            params = params
        )
        assertTrue(output.maxLuma(400) < 60)
        assertTrue(output.maxLuma(600) > 180)
        assertTrue(output.maxLuma(1000) < 60)
    }

    @Test
    fun heatmapDetectsMotionOnOneFramePerSecondVideo() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(
            withAudio = false,
            durationMs = 3000,
            fps = 1,
            luma = { frame, _, _ -> if (frame == 0) 200 else 16 }
        ).also(files::add).toUri()
        val output = export(
            input = source,
            params = heatmapFilter(
                trailMs = 0,
                opacity = 100
            )
        )
        assertTrue(output.maxLuma(1000) > source.maxLuma(1000) + 15)
        assertTrue(abs(output.maxLuma(2000) - source.maxLuma(2000)) < 10)
    }

    @Test
    fun heatmapTrailDisappearsAfterHighFrameRateMotionStops() = runBlocking(Dispatchers.IO) {
        val source = context.createTestVideo(
            withAudio = false,
            fps = 60,
            luma = { frame, _, _ -> if (frame == 0) 40 else 16 }
        ).also(files::add).toUri()
        val output = export(
            input = source,
            params = heatmapFilter(
                sensitivity = 100,
                trailMs = 300,
                opacity = 100
            )
        )
        assertTrue(output.maxLuma(100) > source.maxLuma(100) + 15)
        assertTrue(abs(output.maxLuma(1800) - source.maxLuma(1800)) < 10)
    }

    @Test
    fun motionEffectsKeepSizeTimingAndAudio() = runBlocking(Dispatchers.IO) {
        val source = input()
        val path = source.cameraPath()
        assertEquals(20, path.samples.size)
        val stabilized = export(
            input = source,
            params = VideoParams.Stabilizer(path = path)
        )
        val heatmap = export(
            input = source,
            params = heatmapFilter(sensitivity = 100)
        )
        for (clip in listOf(stabilized, heatmap)) {
            val info = clip.videoInfo()
            info.checkSize(
                expectedWidth = 320,
                expectedHeight = 240
            )
            info.checkDuration(2_000)
            assertEquals(1, info.audioTracks.size)
        }
        assertTrue(abs(stabilized.maxLuma(500) - source.maxLuma(500)) < 12)
        assertTrue(abs(heatmap.maxLuma(500) - source.maxLuma(500)) > 5)
    }

    @Test
    fun motionPhotoKeepsBothOriginalPayloads() = runBlocking(Dispatchers.IO) {
        val video = input(withAudio = false).toFile().readBytes()
        val jpeg = ByteArrayOutputStream().use {
            createBitmap(20, 20).compress(Bitmap.CompressFormat.JPEG, 95, it)
            it.toByteArray()
        }
        val xmp = ("http://ns.adobe.com/xap/1.0/\u0000" + """
            <x:xmpmeta xmlns:x="adobe:ns:meta/">
              <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
                <rdf:Description xmlns:GCamera="http://ns.google.com/photos/1.0/camera/"
                    GCamera:MicroVideo="1" GCamera:MicroVideoOffset="VIDEO_LENGTH"/>
              </rdf:RDF>
            </x:xmpmeta>
        """.trimIndent()).replace("VIDEO_LENGTH", video.size.toString()).encodeToByteArray()
        val length = xmp.size + 2
        val header = byteArrayOf(-1, -31, (length shr 8).toByte(), length.toByte())
        val photo = jpeg.copyOfRange(0, 2) + header + xmp + jpeg.copyOfRange(2, jpeg.size)
        val motion = createFile("jpg").apply { writeBytes(photo + video) }.toUri()
        val clip = createFile("mp4")
        val parts = motion.extractMotionVideo(clip)
        val still = createFile("jpg")
        motion.copyPart(
            start = parts.photoStart,
            size = parts.photoSize,
            output = still
        )
        assertTrue(still.readBytes().contentEquals(photo))
        assertTrue(clip.readBytes().contentEquals(video))
    }

    @Test
    fun keepAndRemoveDisjointIntervals() = runBlocking {
        val input = input()
        val params = VideoParams.Trim(
            range = VideoRange(
                startMs = 250,
                endMs = 650
            ),
            intervals = listOf(
                VideoRange(
                    startMs = 1100,
                    endMs = 1400
                )
            )
        )
        export(
            input = input,
            params = params
        ).videoInfo().checkDuration(700)
        export(
            input = input,
            params = params.copy(remove = true)
        ).videoInfo().checkDuration(1300)
    }

    @Test
    fun speedRampPreservesAudioAndOriginalSpeedOutsideSelection() = runBlocking {
        val input = input()
        val ramp = VideoParams.Speed(
            variable = true,
            range = VideoRange(
                startMs = 500,
                endMs = 1500
            ),
            startSpeed = 1f,
            endSpeed = 3f
        )
        val info = export(
            input = input,
            params = ramp
        ).videoInfo()
        info.checkDuration(1560)
        assertTrue(info.audioTracks.isNotEmpty())
    }

    @Test
    fun splitStartsEachClipAtTheSelectedFrameBetweenKeyFrames() = runBlocking {
        val input = input(withAudio = false)
        val params = VideoParams.Split(
            mode = VideoSplitMode.Points,
            points = listOf(500, 1_500)
        )
        val ranges = params.ranges(input.videoInfo())
        assertEquals(3, ranges.size)
        ranges.forEach { range ->
            val result = export(
                input = input,
                params = VideoParams.Trim(range)
            )
            result.videoInfo().checkDuration(range.endMs - range.startMs)
            assertTrue(
                "start=${range.startMs}",
                abs(result.maxLuma(0) - input.maxLuma(range.startMs)) < 10
            )
        }
    }

    @Test
    fun autoCropRemovesEmptyCornersWithoutLosingAudio() = runBlocking {
        val input = input()
        val params = VideoParams.Rotate(
            degrees = 45f,
            flipHorizontal = true,
            autoCrop = true
        )
        val result = export(
            input = input,
            params = params
        )
        val info = result.videoInfo()
        info.checkSize(
            expectedWidth = 168,
            expectedHeight = 168
        )
        assertEquals(1, info.audioTracks.size)
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(context, result)
            val frame = requireNotNull(
                reader.getFrameAtTime(
                    1_500_000,
                    MediaMetadataRetriever.OPTION_CLOSEST
                )
            )
            for (x in listOf(0, frame.width - 1)) {
                for (y in listOf(0, frame.height - 1)) {
                    assertTrue(Color.red(frame.getPixel(x, y)) > 100)
                }
            }
            frame.recycle()
        } finally {
            reader.release()
        }
    }

    @Test
    fun cropResizeAndRotate() = runBlocking {
        val input = input()
        val crop = VideoParams.Crop(
            left = 0.25f,
            top = 0.25f,
            right = 0.75f,
            bottom = 0.75f
        )
        export(
            input = input,
            params = crop
        ).videoInfo().checkSize(
            expectedWidth = 160,
            expectedHeight = 120
        )
        val rotate = VideoParams.Rotate(
            degrees = 90f,
            flipHorizontal = true
        )
        export(
            input = input,
            params = rotate
        ).videoInfo().checkSize(
            expectedWidth = 240,
            expectedHeight = 320
        )
        VideoScale.entries.forEach { mode ->
            val resize = VideoParams.Resize(
                width = 192,
                height = 192,
                mode = mode,
                color = Color.WHITE
            )
            val result = export(
                input = input,
                params = resize
            )
            result.videoInfo().checkSize(
                expectedWidth = 192,
                expectedHeight = 192
            )
            val top = result.maxLuma(0)
            assertEquals(mode == VideoScale.Fit || mode == VideoScale.Padding, top > 200)
        }
    }

    @Test
    fun changeSpeedWithAndWithoutPitchCorrection() = runBlocking {
        val input = input()
        listOf(true, false).forEach { keepPitch ->
            val result = export(
                input = input,
                params = VideoParams.Speed(
                    speed = 2f,
                    keepPitch = keepPitch
                )
            )
            result.videoInfo().checkDuration(1_000)
            val crossings = result.leftChannelCrossings()
            val expected = if (keepPitch) 70..120 else 155..235
            assertTrue("keepPitch=$keepPitch, crossings=$crossings", crossings in expected)
        }
    }

    @Test
    fun mergeSilentAndAudibleVideosAtDifferentSizes() = runBlocking {
        val silent = input(withAudio = false)
        val audible = input(
            width = 240,
            height = 320
        )
        val result = export(
            input = silent,
            params = VideoParams.Merge(),
            others = listOf(audible)
        ).videoInfo()
        result.checkSize(
            expectedWidth = 320,
            expectedHeight = 240
        )
        result.checkDuration(4_000)
        assertEquals(1, result.audioTracks.size)
    }

    @Test
    fun compressAndConvertToAvailableCodecs() = runBlocking {
        val input = input()
        val compressed = export(
            input = input,
            params = VideoParams.Compress(
                settings = VideoExportParams(
                    height = 120,
                    fps = 5,
                    bitrate = 300
                )
            )
        ).videoInfo()
        compressed.checkSize(
            expectedWidth = 160,
            expectedHeight = 120
        )
        assertTrue("fps=${compressed.fps}", compressed.fps in 4f..6f)
        AndroidVideoCapabilities.codecs.forEach { codec ->
            val audioSupported = AndroidVideoCapabilities.supportsAudio(codec)
            val settings = VideoExportParams().withCodec(
                codec = codec,
                audioSupported = audioSupported
            )
            val output = export(
                input = input,
                params = VideoParams.Convert(settings)
            )
            val result = output.videoInfo()
            assertEquals(codec.mimeType, result.codec)
            assertEquals(if (audioSupported) 1 else 0, result.audioTracks.size)
            if (codec.isWebm && audioSupported) {
                assertTrue(output.leftChannelCrossings() > 0)
            }
            result.checkDuration(2_000)
        }
    }

    @Test
    fun webmPreservesOrientationOfRotatedVp9() = runBlocking {
        assumeTrue(VideoCodec.Vp9 in AndroidVideoCapabilities.codecs)
        val settings = VideoExportParams(
            codec = VideoCodec.Mp4Vp9,
            removeAudio = true
        )
        val mp4 = export(
            input = input(withAudio = false),
            params = VideoParams.Convert(settings)
        )
        val rotated = export(
            input = mp4,
            params = VideoParams.Rotate(degrees = 90f)
        )
        rotated.videoInfo().checkSize(
            expectedWidth = 240,
            expectedHeight = 320
        )

        val webm = export(
            input = rotated,
            params = VideoParams.Convert(settings.copy(codec = VideoCodec.Vp9))
        )
        webm.videoInfo().checkSize(
            expectedWidth = 240,
            expectedHeight = 320
        )
    }

    @Test
    fun extractAndResampleAudio() = runBlocking {
        val input = input()
        AndroidVideoCapabilities.audioFormats.forEach { format ->
            val rate = if (format == AudioFormat.Ogg) 48_000 else 44_100
            val output = export(
                input = input,
                params = VideoParams.ExtractAudio(
                    format = format,
                    sampleRate = rate
                )
            )
            val signature = ByteArray(8)
            context.contentResolver.openInputStream(output)!!.use {
                assertEquals(signature.size, it.read(signature))
            }
            when (format) {
                AudioFormat.Original -> error("Requires a compatible audio track")
                AudioFormat.Flac -> assertEquals("fLaC", signature.decodeToString(0, 4))
                AudioFormat.Wav -> assertEquals("RIFF", signature.decodeToString(0, 4))
                AudioFormat.M4a -> assertEquals("ftyp", signature.decodeToString(4, 8))
                AudioFormat.Ogg -> assertEquals("OggS", signature.decodeToString(0, 4))
                AudioFormat.Aac -> {
                    assertEquals(0xff, signature.first().toInt() and 0xff)
                    assertEquals(1, signature[2].toInt() shr 6 and 3)
                }
            }
            MediaDecoder(
                input = output,
                video = false
            ).use {
                assertEquals(rate, it.format.getInteger(MediaFormat.KEY_SAMPLE_RATE))
            }
        }
    }

    @Test
    fun originalAudioPreservesEncodedSamples() = runBlocking {
        fun Uri.samples(): List<ByteBuffer> {
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, this, null)
                val track = (0 until extractor.trackCount).first {
                    extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)
                        ?.startsWith("audio/") == true
                }
                extractor.selectTrack(track)
                return buildList {
                    val buffer = ByteBuffer.allocate(64 * 1024)
                    do {
                        buffer.clear()
                        val size = extractor.readSampleData(buffer, 0)
                        if (size < 0) break
                        add(ByteBuffer.wrap(buffer.array().copyOf(size)))
                    } while (extractor.advance())
                }
            } finally {
                extractor.release()
            }
        }

        suspend fun checkSamples(source: Uri, extension: String) {
            val original = export(
                input = source,
                params = VideoParams.ExtractAudio(format = AudioFormat.Original)
            )
            assertEquals(extension, original.toFile().extension)
            val samples = source.samples()
            assertTrue(samples.isNotEmpty())
            assertEquals(samples, original.samples())
        }

        val source = input()
        checkSamples(
            source = source,
            extension = "m4a"
        )
        if (AudioFormat.Ogg in AndroidVideoCapabilities.audioFormats) {
            val opus = export(
                input = source,
                params = VideoParams.Convert(VideoExportParams(useOpus = true))
            )
            assertEquals(listOf("audio/opus"), opus.videoInfo().audioCodecs)
            checkSamples(
                source = opus,
                extension = "ogg"
            )
        }
    }

    @Test
    fun previewVolumeChangesBetweenBuffersAndSaturatesBothChannels() {
        var params = VideoParams.Volume()
        val processor = params.audioEffects(
            durationMs = 2_000,
            sampleRate = 0,
            previewParams = { VideoPreviewFrame(params) }
        ).single()
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        fun checkVolume(volume: Float, left: Int, right: Int) {
            params = params.copy(volume = volume)
            processor.queueInput(
                ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
                    putShort(20_000)
                    putShort(-20_000)
                    flip()
                }
            )
            val output = processor.output
            assertEquals(left, output.short.toInt())
            assertEquals(right, output.short.toInt())
        }

        processor.queueInput(AudioProcessor.EMPTY_BUFFER)
        assertEquals(0, processor.output.remaining())
        checkVolume(1f, 20_000, -20_000)
        checkVolume(3f, 32_767, -32_768)
        checkVolume(0f, 0, 0)
        checkVolume(0.5f, 10_000, -10_000)
    }

    @Test
    fun previewFadeUpdatesAfterSeeking() {
        var params = VideoParams.Volume()
        val processor = params.audioEffects(
            durationMs = 2_000,
            sampleRate = 0,
            previewParams = { VideoPreviewFrame(params) }
        ).single()
        processor.configure(AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_FLOAT))

        fun sampleAt(positionUs: Long): Float {
            processor.flush(
                AudioProcessor.StreamMetadata.Builder().setPositionOffsetUs(positionUs).build()
            )
            processor.queueInput(
                ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
                    putFloat(1f)
                    flip()
                }
            )
            return processor.output.float
        }

        assertEquals(1f, sampleAt(250_000), 0f)
        params = params.copy(
            volume = 0.5f,
            fade = VideoFade(
                inMs = 500,
                outMs = 500
            )
        )
        assertEquals(0.25f, sampleAt(250_000), 0.001f)
        assertEquals(0.1f, sampleAt(1_900_000), 0.001f)
        assertEquals(0.5f, sampleAt(1_000_000), 0f)
    }

    @Test
    fun changeVolumeChannelsPitchAndFades() = runBlocking {
        val source = input()
        val mono = export(
            input = source,
            params = VideoParams.Volume(
                volume = 0.5f,
                channels = 1
            )
        )
        val stereo = export(
            input = mono,
            params = VideoParams.ExtractAudio(
                format = AudioFormat.Wav,
                channels = 2
            )
        )
        mono.checkHalfVolume(expectedChannels = 1)
        MediaDecoder(
            input = stereo,
            video = false
        ).use {
            assertEquals(2, it.format.getInteger(MediaFormat.KEY_CHANNEL_COUNT))
        }
        val params = VideoParams.Volume(
            volume = 0.5f,
            pitch = 12
        )
        val shifted = export(
            input = source,
            params = params
        )
        shifted.checkHalfVolume(expectedChannels = 2)
        shifted.videoInfo().checkDuration(2_000)
        val crossings = shifted.leftChannelCrossings()
        assertTrue("crossings=$crossings", crossings in 160..230)

        val faded = export(
            input = source,
            params = params.copy(
                channels = 1,
                fade = VideoFade(
                    inMs = 500,
                    outMs = 500
                )
            )
        )
        faded.checkAudioFade(
            expectedChannels = 1,
            expectedPeak = 3500..9000
        )
    }

    @Test
    fun repairRebuildsMissingIndexFromReference() = runBlocking {
        val recording = input(withAudio = false)
        val bytes = recording.toFile().readBytes()
        val atoms = bytes.toString(Charsets.ISO_8859_1)
        val mdat = atoms.indexOf("mdat")
        val moov = atoms.indexOf("moov")
        assertTrue(mdat in 4 until moov)
        val broken = createFile("mp4")
        broken.writeBytes(bytes.copyOf(moov - 4))
        val reference = context.createTestVideo(
            withAudio = false,
            durationMs = 1_000,
            luma = { _, _, _ -> 100 }
        ).also(files::add)
        val output = createFile("mp4")
        broken.toUri().repairVideo(reference.toUri(), output) {}
        output.toUri().videoInfo().checkDuration(2_000)
        for (time in listOf(0L, 900L, 1800L)) {
            assertEquals(recording.maxLuma(time), output.toUri().maxLuma(time))
        }
        assertTrue(bytes.copyOf(moov - 4).contentEquals(broken.readBytes()))
    }

    @Test
    fun repairReadsInlineAvcHeadersWithoutReference() = runBlocking {
        val recording = context.createTestVideo(withAudio = false, fps = 30).also(files::add)
        val bytes = recording.readBytes()
        val atoms = bytes.toString(Charsets.ISO_8859_1)
        val mdat = atoms.indexOf("mdat")
        val moov = atoms.indexOf("moov")
        assertTrue(mdat in 4 until moov)
        val extended = ByteBuffer.wrap(bytes).getInt(mdat - 4) == 1
        val start = mdat + if (extended) 12 else 4
        val broken = createFile("mp4")
        broken.outputStream().use { stream ->
            stream.write(byteArrayOf(0, 0, 0, 0) + "mdat".toByteArray())
            MediaDecoder(input = recording.toUri(), video = true).use { decoder ->
                for (key in listOf("csd-0", "csd-1")) {
                    val header = checkNotNull(decoder.format.getByteBuffer(key)).duplicate()
                    assertEquals(1, header.int)
                    stream.write(ByteBuffer.allocate(4).putInt(header.remaining()).array())
                    stream.write(ByteArray(header.remaining()).also { header.get(it) })
                }
            }
            stream.write(bytes, start, moov - 4 - start)
        }
        val output = createFile("mp4")
        broken.toUri().repairVideo(null, output) {}
        output.toUri().videoInfo().checkDuration(2_000)
        assertEquals(recording.toUri().maxLuma(1800), output.toUri().maxLuma(1800))
    }

    @Test
    fun repairKeepsCompleteFramesWhenFastStartRecordingIsCutShort() = runBlocking {
        val recording = export(
            input = input(),
            params = VideoParams.Convert(VideoExportParams(mp4Mode = Mp4Mode.FastStart))
        )
        val bytes = recording.toFile().readBytes()
        val broken = createFile("mp4")
        val payload = bytes.toString(Charsets.ISO_8859_1).indexOf("mdat") + 4
        assertTrue(payload in 8 until bytes.size)
        broken.writeBytes(bytes.copyOf(payload + (bytes.size - payload) * 4 / 5))
        val output = createFile("mp4")
        broken.toUri().repairVideo(null, output) {}
        val info = output.toUri().videoInfo()
        assertTrue(info.durationMs in 500L until recording.videoInfo().durationMs)
        assertTrue(info.audioTracks.isNotEmpty())
        assertEquals(recording.maxLuma(200), output.toUri().maxLuma(200))
    }

    @Test
    fun repairRecoversVideoAcrossFragments() = runBlocking {
        val source = input(withAudio = false)
        val recording = export(
            input = source,
            params = VideoParams.Convert(
                VideoExportParams(mp4Mode = Mp4Mode.Fragmented, keyframeInterval = 1)
            )
        )
        val bytes = recording.toFile().readBytes()
        val atoms = bytes.toString(Charsets.ISO_8859_1)
        val moov = atoms.indexOf("moov")
        assertTrue(moov > 0)
        val start = atoms.indexOf("moof") - 4
        assertTrue(start > moov)
        val broken = createFile("mp4")
        broken.writeBytes(bytes.copyOfRange(start, bytes.size))
        for (file in listOf(recording, broken.toUri())) {
            val output = createFile("mp4")
            file.repairVideo(recording.takeUnless { file == recording }, output) {}
            output.toUri().videoInfo().checkDuration(2_000)
            assertEquals(recording.maxLuma(1800), output.toUri().maxLuma(1800))
        }
    }

    @Test
    fun repairRejectsAnEmptyMediaBoxEvenWithAReference() = runBlocking {
        val broken = createFile("mp4")
        broken.writeBytes(byteArrayOf(0, 0, 0, 8) + "mdat".toByteArray())
        val output = createFile("mp4")
        val reference = input()
        val result = runCatching { broken.toUri().repairVideo(reference, output) {} }
        assertTrue(result.isFailure)
        assertEquals(0L, output.length())
    }

    @Test
    fun fragmentedAndFastStartMp4() = runBlocking {
        val source = input()
        val modes = AndroidVideoCapabilities.bitrateModes(VideoCodec.Avc)
        val options = VideoExportParams(
            bitrate = 500,
            bitrateMode = if (VideoBitrateMode.Vbr in modes) VideoBitrateMode.Vbr else VideoBitrateMode.Auto,
            keyframeInterval = 1
        )
        for (mode in listOf(Mp4Mode.Fragmented, Mp4Mode.FastStart)) {
            val result = export(
                input = source,
                params = VideoParams.Convert(options.copy(mp4Mode = mode))
            )
            val bytes = context.contentResolver.openInputStream(result)!!.use { it.readBytes() }
            val atoms = bytes.toString(Charsets.ISO_8859_1)
            assertTrue(atoms.indexOf("moov") in 0 until atoms.indexOf("mdat"))
            assertEquals(mode == Mp4Mode.Fragmented, "moof" in atoms)
            result.videoInfo().checkDuration(2_000)
        }
    }

    @Test
    fun animationBoomerangWithSoundtrack() = runBlocking {
        val source = createFile("png")
        source.outputStream().use { stream ->
            val encoder = ApngEncoder(
                outputStream = stream,
                width = 160,
                height = 120,
                numberOfFrames = 2
            )
            encoder.setOptimiseApng(false)
            val frame = createBitmap(160, 120)
            frame.eraseColor(Color.BLACK)
            encoder.writeFrame(frame, 200f)
            frame.eraseColor(Color.WHITE)
            encoder.writeFrame(frame, 300f)
            encoder.writeEnd()
        }
        val soundtrack = VideoParams.ReplaceAudio(audio = input().toString())
        val output = createFile("mp4")
        exporter.fromAnimation(
            input = source.toUri(),
            info = source.toUri().animationInfo(),
            params = VideoParams.FromAnimation(
                boomerang = true,
                soundtrack = soundtrack
            ),
            output = output,
            onProgress = {}
        )
        val result = output.toUri()
        val info = result.videoInfo()
        assertEquals(1, info.audioTracks.size)
        info.checkDuration(1_000)
        assertTrue(result.maxLuma(0) < 60)
        assertTrue(result.maxLuma(490) > 200)
        assertTrue(result.maxLuma(790) < 60)
    }

    @Test
    fun cancelledAnalysisCanRestartOnAnotherTrack() = runBlocking(Dispatchers.IO) {
        val source = input().withShortAudioTrack(keepOriginal = true)
        val duration = source.videoInfo().durationMs
        val job = launch {
            source.analyzeAudio(
                durationMs = duration,
                track = 0,
                visualize = true,
                onProgress = {
                    if (it >= 0.25f) cancel()
                }
            )
            fail("Cancelled analysis completed")
        }
        job.join()
        assertTrue(job.isCancelled)
        val analysis = source.analyzeAudio(
            durationMs = duration,
            track = 1,
            visualize = true,
            onProgress = {}
        )
        val tail = analysis.silence(
            thresholdDb = -40,
            minimumMs = 500,
            paddingMs = 0
        ).single()
        assertTrue(tail.startMs in 850..1150)
        assertEquals(duration, tail.endMs)
    }

    @Test
    fun silenceUsesTheSelectedTrackAndRemovesTheQuietTail() = runBlocking(Dispatchers.IO) {
        val input = input().withShortAudioTrack(keepOriginal = true)
        val analysis = input.analyzeAudio(
            durationMs = input.videoInfo().durationMs,
            track = 1,
            visualize = false,
            onProgress = {}
        )
        val params = VideoParams.Silence(
            track = 1,
            paddingMs = 0,
            analysis = analysis
        )
        assertTrue(params.removedMs in 850..1150)
        val result = export(
            input = input,
            params = params
        )
        result.videoInfo().checkDuration(1000)
        assertTrue(result.leftChannelCrossings() in 240..340)
    }

    @Test
    fun packetGapsKeepTheirPositionInPcmAndReversedAudio() = runBlocking(Dispatchers.IO) {
        val source = input().editAudioTrack(
            keepOriginal = false,
            timestamp = { time -> time.takeUnless { it in 400_000 until 900_000 } }
        )

        suspend fun Uri.checkGap(startMs: Long, endMs: Long) {
            val analysis = analyzeAudio(
                durationMs = 2_000,
                track = 0,
                visualize = false,
                onProgress = {}
            )
            val gap = analysis.silence(
                thresholdDb = -40,
                minimumMs = 300,
                paddingMs = 0
            ).single()
            assertTrue("Gap starts at ${gap.startMs}", abs(gap.startMs - startMs) < 70)
            assertTrue("Gap ends at ${gap.endMs}", abs(gap.endMs - endMs) < 70)
        }

        val wav = export(
            input = source,
            params = VideoParams.ExtractAudio(format = AudioFormat.Wav)
        )
        wav.checkGap(
            startMs = 400,
            endMs = 900
        )
        val reversed = createFile("mp4")
        ReverseVideo.export(
            input = source,
            params = VideoParams.Reverse(),
            output = reversed,
            onProgress = {}
        )
        reversed.toUri().checkGap(
            startMs = 1100,
            endMs = 1600
        )
    }

    @Test
    fun extractSecondAudioTrack() = runBlocking {
        val multi = input().withShortAudioTrack(keepOriginal = true)
        assertEquals(2, multi.videoInfo().audioTracks.size)
        val result = export(
            input = multi,
            params = VideoParams.ExtractAudio(track = 1)
        )
        val crossings = result.leftChannelCrossings()
        assertTrue("crossings=$crossings", crossings in 240..340)
    }

    @Test
    fun rejectVideoWithoutSoundAsReplacementAudio() = runBlocking {
        val video = input(withAudio = false)
        val error = assertThrows(IllegalArgumentException::class.java) {
            video.audioDuration()
        }
        assertEquals(context.getString(R.string.video_no_audio), error.message)
    }

    @Test
    fun replaceAudioWithShortTrackFromAnotherVideo() = runBlocking {
        val video = input(withAudio = false)
        val donor = input(
            width = 240,
            height = 320
        ).withShortAudioTrack(keepOriginal = false)
        val duration = donor.audioDuration()
        assertTrue("duration=$duration", duration in 950L..1_050L)
        val params = VideoParams.ReplaceAudio(
            audio = donor.toString(),
            audioDurationMs = duration
        )
        val result = export(
            input = video,
            params = params
        )
        val info = result.videoInfo()
        info.checkDuration(2_000)
        info.checkSize(
            expectedWidth = 320,
            expectedHeight = 240
        )
        assertEquals(1, info.audioTracks.size)
        assertTrue(abs(result.maxLuma(1_500) - video.maxLuma(1_500)) < 10)
        val crossings = result.leftChannelCrossings(1_200_000)
        assertTrue("crossings=$crossings", crossings in 240..340)
    }

    @Test
    fun muteReplaceAndMixAudio() = runBlocking {
        val input = input()
        val muted = export(
            input = input,
            params = VideoParams.Mute
        )
        assertTrue(muted.videoInfo().audioTracks.isEmpty())
        val audio = export(
            input = input,
            params = VideoParams.ExtractAudio()
        )
        val replacement = VideoParams.ReplaceAudio(
            audio = audio.toString(),
            offsetMs = 250
        )
        val replaced = export(
            input = muted,
            params = replacement
        )
        assertEquals(1, replaced.videoInfo().audioTracks.size)
        replaced.videoInfo().checkDuration(2_000)
        var peakBefore = 0
        var peakAfter = 0
        decodePcm(
            input = replaced,
            track = 0,
            onFormat = { _, _ -> },
            onBuffer = { buffer, ptsUs ->
                while (buffer.hasRemaining()) {
                    val value = abs(buffer.short.toInt())
                    if (ptsUs < 150_000) peakBefore = maxOf(peakBefore, value)
                    if (ptsUs > 300_000) peakAfter = maxOf(peakAfter, value)
                }
            }
        )
        assertTrue("before=$peakBefore after=$peakAfter", peakBefore < 200 && peakAfter > 5000)
        val mix = replacement.copy(
            originalVolume = 0.5f,
            volume = 0.25f,
            offsetMs = -500
        )
        export(
            input = input,
            params = mix
        ).videoInfo().checkDuration(2_000)
    }

    @OptIn(UnstableApi::class)
    @Test
    fun loopsShortWavUntilTheLastVideoFrame() = runBlocking {
        val video = input(withAudio = false)
        val info = video.videoInfo()
        val short = context.createTestVideo(durationMs = 800).also(files::add).toUri()
        val wav = export(
            input = short,
            params = VideoParams.ExtractAudio(format = AudioFormat.Wav)
        )
        val params = VideoParams.ReplaceAudio(audio = wav.toString())
        val audio = exporter.buildComposition(
            inputs = listOf(video),
            params = params,
            info = info
        ).sequences.last()
        val clips = audio.editedMediaItems
        assertEquals(3, clips.size)
        assertEquals(
            info.durationMs % wav.videoInfo().durationMs,
            clips.last().mediaItem.clippingConfiguration.endPositionMs
        )

        val result = export(
            input = video,
            params = params
        )
        result.videoInfo().checkDuration(info.durationMs)
        var peak = 0
        decodePcm(
            input = result,
            track = 0,
            onFormat = { _, _ -> },
            onBuffer = { buffer, ptsUs ->
                if (ptsUs >= 1_850_000) {
                    while (buffer.hasRemaining()) peak = maxOf(peak, abs(buffer.short.toInt()))
                }
            }
        )
        assertTrue("peak=$peak", peak > 5000)
    }

    @Test
    fun writeAndClearMetadata() = runBlocking {
        fun Uri.checkPlatformTags(title: String, artist: String) {
            val reader = MediaMetadataRetriever()
            try {
                reader.setDataSource(context, this)
                assertEquals(
                    title,
                    reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
                )
                assertEquals(
                    artist,
                    reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
                )
            } finally {
                reader.release()
            }
        }

        val tags = VideoParams.Metadata(
            title = "Видео",
            artist = "Artist",
            comment = "Comment",
            album = "Album",
            genre = "Rock",
            year = "2026"
        )
        val source = context.createTestVideo(rotation = 90).also(files::add).toUri()
        val tagged = export(
            input = source,
            params = tags
        )
        val info = tagged.videoInfo()
        assertEquals(90, info.rotation)
        assertEquals(tags.title, info.title)
        assertEquals(tags.artist, info.artist)
        assertEquals(tags.comment, info.comment)
        assertEquals(tags.album, info.album)
        assertEquals(tags.genre, info.genre)
        assertEquals(tags.year, info.year)
        tagged.checkPlatformTags(
            title = tags.title,
            artist = tags.artist
        )
        val output = export(
            input = tagged,
            params = tags.copy(clear = true)
        )
        val cleared = output.videoInfo()
        assertEquals(90, cleared.rotation)
        assertEquals("", cleared.title)
        assertEquals("", cleared.artist)
        assertEquals("", cleared.comment)
        assertEquals("", cleared.album)
        assertEquals("", cleared.genre)
        assertEquals("", cleared.year)
        output.checkPlatformTags(
            title = "",
            artist = ""
        )
    }

    @Test
    fun watermarkIsOnlyVisibleInsideTheRange() = runBlocking {
        val watermark = WatermarkParams.Default.copy(
            watermarkingType = WatermarkingType.Text.Default.copy(text = "{filename}")
        )
        val result = export(
            input = input(),
            params = VideoParams.Watermark(
                params = watermark,
                range = VideoRange(
                    startMs = 200,
                    endMs = 800
                )
            )
        )
        assertTrue(result.maxLuma(0) < 100)
        assertTrue(result.maxLuma(500) > 200)
        assertTrue(result.maxLuma(1_000) < 170)
    }

    @Test
    fun burnInTimedSubtitles() = runBlocking {
        val input = input()
        val dialogue = "[Events]\nFormat: Start, End, Text\nDialogue: 0:00:00.00,0:00:00.60,Test\n"
        val examples = mapOf(
            "srt" to "1\n00:00:00,000 --> 00:00:00,600\nTest\n\n",
            "vtt" to "WEBVTT\n\n00:00.000 --> 00:00.600\nTest\n\n",
            "ssa" to dialogue,
            "ass" to dialogue
        )
        examples.forEach { [extension, text] ->
            val file = createFile(extension).apply { writeText(text) }
            val subtitles =
                VideoParams.Subtitles(
                    file = file.toUri().toString(),
                    offsetMs = 200,
                    size = 0.15f
                )
            val result = export(
                input = input,
                params = subtitles
            )
            assertEquals(0, result.videoInfo().subtitleTracks)
            assertTrue(extension, result.maxLuma(0) < 100)
            assertTrue(extension, result.maxLuma(500) > 200)
            assertTrue(extension, result.maxLuma(1_000) < 170)
        }
    }

    @Test
    fun overlappingSubtitlesRemainVisibleUntilTheirOwnEnd() = runBlocking {
        val file = createFile("srt").apply {
            writeText(
                "1\n00:00:00,000 --> 00:00:01,200\nFIRST\n\n" +
                        "2\n00:00:00,000 --> 00:00:00,200\nSECOND\n\n" +
                        "3\n00:00:00,400 --> 00:00:00,800\nTHIRD\n\n"
            )
        }
        val params = VideoParams.Subtitles(
            file = file.toUri().toString(),
            size = 0.15f,
            y = 0.5f
        )
        val result = export(
            input = input(withAudio = false),
            params = params
        )
        assertTrue(
            result.maxLuma(
                timeMs = 0,
                rows = 0 until 100
            ) > 200
        )
        assertTrue(
            result.maxLuma(
                timeMs = 0,
                rows = 140 until 240
            ) > 200
        )
        assertTrue(
            result.maxLuma(
                timeMs = 200,
                rows = 0 until 100
            ) < 100
        )
        assertTrue(
            result.maxLuma(
                timeMs = 600,
                rows = 0 until 100
            ) > 200
        )
        assertTrue(
            result.maxLuma(
                timeMs = 600,
                rows = 140 until 240
            ) > 200
        )
        assertTrue(result.maxLuma(1_000) > 200)
        assertTrue(result.maxLuma(1_400) < 190)
    }

    @Test
    fun cropKeepsTheSelectedAreaThroughoutExport() = runBlocking(Dispatchers.IO) {
        val crop = VideoParams.Crop(right = 0.75f)
        val output = export(
            input = input(),
            params = crop
        )
        val info = output.videoInfo()
        info.checkSize(
            expectedWidth = 240,
            expectedHeight = 240
        )
        info.checkDuration(2_000)
        assertEquals(1, info.audioTracks.size)
        assertTrue(output.maxLuma(1_800) > 160)
    }

    @Test
    fun adjustmentsFiltersAndLutChangeTheExportedPixels() = runBlocking(Dispatchers.IO) {
        val source = input()
        val adjust = VideoParams.Adjust(
            brightness = 80,
            saturation = -20,
            blue = 10
        )
        assertTrue(
            export(
                input = source,
                params = adjust
            ).maxLuma(0) > 150
        )

        val negative = VideoParams.Filters(listOf(VideoFilter.Negative::class.newFilter()))
        val filtered = export(
            input = source,
            params = negative
        )
        assertTrue(filtered.maxLuma(0) > 200)
        assertTrue(filtered.maxLuma(1_800) < 120)

        val file = createFile("cube")
        file.writeText("LUT_3D_SIZE 2\n" + "1 1 1\n".repeat(8))
        val path = file.toUri().toString()
        val filter = CubeLutFilter(
            value = VideoFilterValues.cubeLut(
                file = FileModel(path),
                intensity = 1f,
                lut = VideoParams.Filters.Lut(
                    path = path,
                    table = file.bufferedReader().use { it.readCubeLut() }
                )
            )
        )
        val lut = VideoParams.Filters(listOf(filter))
        assertTrue(
            export(
                input = source,
                params = lut
            ).maxLuma(1_800) > 210
        )
        val disabled = negative.copy(
            filters = negative.filters + filter.toUiFilter().apply { isVisible = false }
        )
        assertTrue(
            export(
                input = source,
                params = disabled
            ).maxLuma(1_800) < 120
        )
        val noEffect = VideoParams.Filters(
            listOf(filter.withValue(filter.value.copy(intensity = 0f)))
        )
        assertTrue(
            export(
                input = source,
                params = noEffect
            ).maxLuma(0) < 60
        )
        val chain = VideoParams.Filters(
            filters = listOf(
                VideoFilter.Denoise::class.newFilter(),
                filter,
                BrightnessFilter(VideoFilterValues.brightness(bias = 0.1f))
            ),
            range = VideoRange(
                startMs = 400,
                endMs = 1_000
            )
        )
        val output = export(
            input = source,
            params = chain
        )
        assertTrue(abs(output.maxLuma(0) - source.maxLuma(0)) < 10)
        assertTrue(output.maxLuma(400) > 210)
        assertTrue(output.maxLuma(500) > 210)
        assertTrue(output.maxLuma(900) > 210)
        assertTrue(abs(output.maxLuma(1_000) - source.maxLuma(1_000)) < 10)
        assertEquals(1, output.videoInfo().audioTracks.size)
    }

    @Test
    fun timedCurvesRespectFilterOrderAndTheSourceTrack() = runBlocking(Dispatchers.IO) {
        val source = input()
        val curves = ToneCurvesFilter(
            value = VideoFilterValues.toneCurves(listOf(listOf(0f, 1f, 1f, 1f)))
        )
        val params = VideoParams.Filters(
            filters = listOf(curves, VideoFilter.Negative::class.newFilter()),
            range = VideoRange(
                startMs = 400,
                endMs = 1_000
            )
        )
        val output = export(
            input = source,
            params = params
        )
        assertTrue(abs(output.maxLuma(0) - source.maxLuma(0)) < 10)
        assertTrue(output.maxLuma(400) < 40)
        assertTrue(output.maxLuma(500) < 40)
        assertTrue(output.maxLuma(900) < 40)
        assertTrue(abs(output.maxLuma(1_000) - source.maxLuma(1_000)) < 10)
        assertTrue(output.maxLuma(1_200) > 75)
        assertEquals(1, output.videoInfo().audioTracks.size)
    }

    @Test
    fun filledBordersLanczosAndTimedBlurRetainDimensionsAndAudio() = runBlocking(Dispatchers.IO) {
        val source = input()
        val params = VideoParams.Resize(
            mode = VideoScale.Padding,
            color = Color.WHITE
        )
        val result = export(
            input = source,
            params = params
        )
        result.videoInfo().checkSize(
            expectedWidth = 320,
            expectedHeight = 320
        )
        assertTrue(
            result.maxLuma(
                timeMs = 0,
                rows = 0 until 20
            ) > 210
        )

        val resize = VideoParams.Resize(
            width = 192,
            height = 192,
            keepRatio = false,
            blurred = true,
            lanczos = true
        )
        val blurred = export(
            input = source,
            params = resize
        )
        blurred.videoInfo().checkSize(
            expectedWidth = 192,
            expectedHeight = 192
        )
        assertTrue(
            blurred.maxLuma(
                timeMs = 1_600,
                rows = 0 until 15
            ) > 110
        )
        val crop = export(
            input = source,
            params = resize.copy(mode = VideoScale.Crop)
        )
        crop.videoInfo().checkSize(
            expectedWidth = 192,
            expectedHeight = 192
        )

        val blur = VideoParams.Filters(
            filters = listOf(VideoFilter.GaussianBlur::class.newFilter()),
            range = VideoRange(
                startMs = 300,
                endMs = 1_200
            )
        )
        val info = export(
            input = source,
            params = blur
        ).videoInfo()
        info.checkSize(
            expectedWidth = 320,
            expectedHeight = 240
        )
        info.checkDuration(2_000)
        assertEquals(1, info.audioTracks.size)
    }

    @Test
    fun videoAndWatermarkFadesFollowFrameTimes() = runBlocking(Dispatchers.IO) {
        val source = input()
        val fade = VideoParams.Fade(
            color = Color.WHITE,
            syncAudio = true
        )
        val faded = export(
            input = source,
            params = fade
        )
        faded.checkAudioFade(
            expectedChannels = 2,
            expectedPeak = 9000..16000
        )
        val silent = export(
            input = input(withAudio = false),
            params = fade
        )
        assertTrue(silent.videoInfo().audioTracks.isEmpty())
        assertTrue(silent.maxLuma(0) > 210)
        assertTrue(faded.maxLuma(0) > 210)
        assertTrue(faded.maxLuma(1_000) < 175)
        assertTrue(faded.maxLuma(1_900) > 210)
        val watermark = VideoParams.Watermark(
            params = WatermarkParams.Default.copy(
                watermarkingType = WatermarkingType.Text.Default.copy(text = "{filename}")
            ),
            range = VideoRange(
                startMs = 200,
                endMs = 1_400
            ),
            fade = VideoFade(
                inMs = 400,
                outMs = 400
            )
        )
        val marked = export(
            input = source,
            params = watermark
        )
        assertTrue(marked.maxLuma(200) < 120)
        assertTrue(marked.maxLuma(800) > 210)
        assertTrue(marked.maxLuma(1_300) < 180)
    }

    @Test
    fun subtitleOutlineDrawsAroundBlackText() = runBlocking(Dispatchers.IO) {
        val file = createFile("srt").apply {
            writeText("1\n00:00:00,000 --> 00:00:00,600\nTest\n\n")
        }
        val params = VideoParams.Subtitles(
            file = file.toUri().toString(),
            size = 0.2f,
            color = Color.BLACK,
            outline = MarkupLayerOutline(
                color = Color.WHITE,
                width = 16f
            )
        )
        val result = export(
            input = input(withAudio = false),
            params = params
        )
        assertTrue(result.maxLuma(0) > 195)
        assertTrue(result.maxLuma(800) < 145)
    }

    private suspend fun input(
        withAudio: Boolean = true,
        width: Int = 320,
        height: Int = 240
    ): Uri = context.createTestVideo(
        withAudio = withAudio,
        width = width,
        height = height
    ).also(files::add).toUri()

    private fun createFile(extension: String): File =
        File.createTempFile("video-export", ".$extension", context.cacheDir).also(files::add)

    private suspend fun export(
        input: Uri,
        params: VideoParams,
        others: List<Uri> = emptyList()
    ): Uri {
        val source =
            if (params is VideoParams.ExtractAudio && params.format == AudioFormat.Original) {
                input.videoInfo()
            } else null
        val output = createFile(
            params.output(
                imageFormat = ImageFormat.Jpg,
                info = source
            ).extension
        )
        var progress = 0f
        exporter.export(
            inputs = listOf(input) + others,
            params = params,
            output = output,
            onProgress = { progress = it }
        )
        assertEquals(1f, progress, 0f)
        assertTrue(output.length() > 0)
        return output.toUri()
    }

    private fun VideoInfo.checkDuration(expectedMs: Long) {
        assertTrue("duration=${durationMs}ms", abs(durationMs - expectedMs) <= 150)
    }

    private fun VideoInfo.checkSize(expectedWidth: Int, expectedHeight: Int) {
        assertEquals(expectedWidth, width)
        assertEquals(expectedHeight, height)
    }

    private fun Uri.withShortAudioTrack(keepOriginal: Boolean): Uri = editAudioTrack(
        keepOriginal = keepOriginal,
        timestamp = { time -> (time - 1_000_000).takeIf { it >= 0 } }
    )

    private fun Uri.editAudioTrack(
        keepOriginal: Boolean,
        timestamp: (Long) -> Long?
    ): Uri {
        val output = createFile("mp4")
        val extractor = MediaExtractor()
        val muxer = MediaMuxer(output.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            extractor.setDataSource(context, this, null)
            val formats = List(extractor.trackCount) { index ->
                extractor.selectTrack(index)
                extractor.getTrackFormat(index)
            }
            val audio = formats.indexOfFirst {
                it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }
            val tracks = formats.map(muxer::addTrack)
            val edited = if (keepOriginal) muxer.addTrack(formats[audio]) else tracks[audio]
            muxer.start()
            val buffer = ByteBuffer.allocateDirect(320 * 240 * 4)
            val sample = MediaCodec.BufferInfo()
            while (extractor.sampleTrackIndex >= 0) {
                val size = extractor.readSampleData(buffer, 0)
                val timeUs = extractor.sampleTime
                val index = extractor.sampleTrackIndex
                val keyFrame = extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
                sample.set(0, size, timeUs, if (keyFrame) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                if (index != audio || keepOriginal) {
                    muxer.writeSampleData(tracks[index], buffer, sample)
                }
                if (index == audio) {
                    timestamp(timeUs)?.let {
                        sample.presentationTimeUs = it
                        muxer.writeSampleData(edited, buffer, sample)
                    }
                }
                extractor.advance()
            }
            muxer.stop()
        } finally {
            extractor.release()
            muxer.release()
        }
        return output.toUri()
    }

    private suspend fun Uri.checkAudioFade(expectedChannels: Int, expectedPeak: IntRange) {
        var start = -1
        var middle = -1
        var end = -1
        decodePcm(
            input = this,
            track = 0,
            onFormat = { _, channels -> assertEquals(expectedChannels, channels) },
            onBuffer = { samples, timeUs ->
                while (samples.hasRemaining()) {
                    val amplitude = abs(samples.short.toInt())
                    when {
                        timeUs < 100_000 -> start = maxOf(start, amplitude)
                        timeUs > 1_900_000 -> end = maxOf(end, amplitude)
                        else -> middle = maxOf(middle, amplitude)
                    }
                }
            }
        )
        assertTrue(
            "start=$start middle=$middle end=$end",
            middle in expectedPeak && start in 0 until middle / 2 && end in 0 until middle / 2
        )
    }

    private suspend fun Uri.checkHalfVolume(expectedChannels: Int) {
        var peak = 0
        decodePcm(
            input = this,
            track = 0,
            onFormat = { _, channels -> assertEquals(expectedChannels, channels) },
            onBuffer = { samples, _ ->
                while (samples.hasRemaining()) peak = maxOf(peak, abs(samples.short.toInt()))
            }
        )
        assertTrue("peak=$peak", peak in 3500..9000)
    }

    private suspend fun Uri.leftChannelCrossings(startUs: Long = 80_000): Int {
        var previous = 0
        var crossings = 0
        decodePcm(
            input = this,
            track = 0,
            onFormat = { _, channels -> assertEquals(2, channels) },
            onBuffer = { buffer, ptsUs ->
                if (ptsUs in startUs..startUs + 320_000) {
                    while (buffer.hasRemaining()) {
                        val sample = buffer.short.toInt()
                        buffer.short
                        if (sample > 0 && previous <= 0) crossings++
                        previous = sample
                    }
                }
            }
        )
        return crossings
    }

    private suspend fun Uri.maxLuma(timeMs: Long, rows: IntRange? = null): Int {
        var maximum = -1
        MediaDecoder(
            input = this,
            video = true
        ).use { decoder ->
            decoder.frames(
                startUs = timeMs * 1000,
                endUs = (timeMs + 90) * 1000,
                onFrame = { image, _ ->
                    val plane = image.planes.first()
                    val buffer = plane.buffer
                    for (y in rows ?: (0 until image.height)) {
                        for (x in 0 until image.width) {
                            val pixel = buffer.get(y * plane.rowStride + x * plane.pixelStride)
                            maximum = maxOf(maximum, pixel.toInt() and 0xff)
                        }
                    }
                }
            )
        }
        assertTrue("Missing frame at $timeMs ms", maximum >= 0)
        return maximum
    }
}
