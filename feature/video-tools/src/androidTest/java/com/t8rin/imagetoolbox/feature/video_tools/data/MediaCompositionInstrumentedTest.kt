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
import com.t8rin.gif_converter.GifEncoder
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.analyzeAudio
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioDuration
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.export.VideoExporter
import com.t8rin.imagetoolbox.feature.video_tools.data.export.mediaComposition
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.animationInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.prepareAnimation
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoFrame
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoTransition
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.sourcePosition
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.createCompositionPlayer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.previewRatio
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
        val first = image(
            createBitmap(320, 240).applyCanvas {
                drawColor(Color.GREEN)
                drawRect(0f, 0f, 52f, 240f, Paint().apply { color = Color.RED })
            }
        )
        val second = image(
            bitmap = createBitmap(320, 240).applyCanvas {
                drawColor(Color.BLUE)
                drawRect(0f, 0f, 52f, 240f, Paint().apply { color = Color.RED })
            },
            extension = "bin"
        )
        val audio = video(800)
        val params = VideoParams.Merge(
            clips = listOf(first.still(700), second.still(1100)),
            soundtrack = VideoParams.ReplaceAudio(
                audio = audio.toString(),
                audioDurationMs = 800
            ),
            zoom = 100
        )
        val preview = params.mediaComposition(
            inputs = listOf(first, second),
            info = first.imageVideoInfo()
        )
        assertEquals(2, preview.sequences.size)
        assertEquals(
            listOf(700_000L, 1_100_000L),
            preview.sequences.first().editedMediaItems.map { it.durationUs }
        )
        val output = export(
            params = params,
            inputs = listOf(first, second)
        )
        output.checkDuration(1800)
        output.checkFrame(
            timeMs = 50,
            check = { assertTrue(Color.red(it.getPixel(26, 120)) > 190) }
        )
        output.checkFrame(
            timeMs = 550,
            check = { assertTrue(Color.green(it.getPixel(26, 120)) > 190) }
        )
        output.checkFrame(
            timeMs = 780,
            check = { assertTrue(Color.red(it.getPixel(26, 120)) > 190) }
        )
        output.checkFrame(
            timeMs = 1600,
            check = { assertTrue(Color.blue(it.getPixel(26, 120)) > 190) }
        )
        assertTrue(output.peak(1250..1550) > 5000)
    }

    @Test
    fun visualizerRendersAnalyzedAudioInPreviewAndExport() = runBlocking(Dispatchers.IO) {
        val source = video()
        val analysis = source.analyzeAudio(
            durationMs = source.audioDuration(),
            track = 0,
            visualize = true,
            onProgress = {}
        )
        val params = VideoParams.Visualizer(
            width = 320,
            height = 240,
            background = Color.RED,
            color = Color.WHITE,
            analysis = analysis
        )
        val [left, right] = params.previewAt(
            timeMs = 1200,
            inputs = listOf(source)
        )
        assertTrue(left > 180 && right > 180)
        val output = export(
            params = params,
            inputs = listOf(source)
        )
        output.checkDuration(2000)
        output.checkFrame(
            timeMs = 1200,
            check = { frame ->
                assertTrue(Color.red(frame.getPixel(3, 3)) > 180)
                assertTrue((16..304).any { x -> Color.green(frame.getPixel(x, 120)) > 120 })
            }
        )
        assertTrue(output.peak(1500..1750) > 5000)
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
        val output = export(
            params = params,
            inputs = listOf(cover)
        )
        output.checkDuration(2000)
        output.checkFrame(
            timeMs = 1750,
            check = { assertTrue(Color.blue(it.getPixel(160, 120)) > 190) }
        )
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
        checkMirror(
            input.imageVideoFrame(
                info = clip.info,
                size = 320
            )
        )
        val output = export(
            params = VideoParams.Merge(clips = listOf(clip)),
            inputs = listOf(input)
        )
        output.checkFrame(
            timeMs = 300,
            check = ::checkMirror
        )
    }

    @Test
    fun mergeInsertsSilentImageAndScalesTheLastClipAudio() = runBlocking(Dispatchers.IO) {
        val first = video(1000)
        val second = video(1000)
        val slide = image(createBitmap(320, 240).apply { eraseColor(Color.RED) })
        val params = VideoParams.Merge(
            clips = listOf(first.clip(), slide.still(700), second.clip().copy(volume = 0.25f))
        )
        val result = export(
            params = params,
            inputs = listOf(first, slide, second)
        )
        result.checkDuration(2700)
        result.checkFrame(
            timeMs = 1350,
            check = {
                assertTrue(Color.red(it.getPixel(160, 120)) > 190)
                assertTrue(Color.green(it.getPixel(160, 120)) < 50)
            }
        )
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
            params.mediaComposition(
                inputs = listOf(clip, slide),
                info = params.clips.first().info,
                preview = { frame }
            )
        val items = preview.sequences.first().editedMediaItems
        val zoom = items[1].effects.videoEffects.last() as MatrixTransformation
        val middleUs = (params.clips.first().durationMs + 400) * 1000
        assertTrue(zoom.getMatrix(middleUs).isIdentity)
        frame = VideoPreviewFrame(params.copy(zoom = 100))
        assertEquals(1.5f, zoom.getMatrix(middleUs).mapRadius(1f), 0.01f)
        assertEquals(1, items[0].effects.videoEffects.size)

        val output = export(
            params = params,
            inputs = listOf(clip, slide)
        )
        output.checkDuration(1800)
        output.checkFrame(
            timeMs = 1400,
            check = { assertTrue(Color.green(it.getPixel(10, 120)) > 190) }
        )
        val original = output.peak(200..700)
        val added = output.peak(1200..1600)
        assertTrue(original > 5000)
        assertTrue("original=$original added=$added", added.toFloat() / original in 0.15f..0.35f)
    }

    @Test
    fun freezeInsertsTheSelectedFrameAndResumesSound() = runBlocking(Dispatchers.IO) {
        val input = video()
        lateinit var still: Uri
        input.checkFrame(
            timeMs = 600,
            check = { still = image(it) }
        )
        val params =
            VideoParams.Freeze(
                positionMs = 600,
                durationMs = 800,
                image = still.toString()
            )
        assertEquals(600L, params.sourcePosition(900))
        assertEquals(1400L, params.sourcePosition(2200))
        val result = export(
            params = params,
            inputs = listOf(input)
        )
        result.checkDuration(2800)
        val expected = input.red(600)
        assertTrue(abs(result.red(800) - expected) < 16)
        assertTrue(abs(result.red(1200) - expected) < 16)
        assertTrue(abs(result.red(2200) - input.red(1400)) < 16)
        assertTrue(result.peak(850..1150) < 200)
        assertTrue(result.peak(1850..2150) > 5000)
    }

    @Test
    fun chromaKeyPreservesForegroundAndLoopsShortVideoBackground() = runBlocking(Dispatchers.IO) {
        val input = video()
        val background = video(1000)
        val red = image(createBitmap(320, 240).applyCanvas { drawColor(Color.RED) })
        val params = ChromaKeyFilterCodec.Default.copy(
            key = Color.BLACK,
            color = Color.RED,
            tolerance = 30,
            softness = 5
        )
        for (source in listOf(null, red.still(2000))) {
            val options = VideoParams.Filters(
                filters = listOf(ChromaKeyFilter(params.copy(background = FileModel(source?.uri.orEmpty())))),
                background = source
            )
            val [left, right] = options.previewAt(
                timeMs = 100,
                inputs = listOf(input)
            )
            assertTrue("left=$left right=$right", left > 190 && right > 190)
            val result = export(
                params = options,
                inputs = listOf(input)
            )
            result.checkDuration(2000)
            assertTrue(result.red(100) > 190)
            assertTrue(result.red(1400) in 120..205)
        }
        val loop = VideoParams.Filters(
            filters = listOf(
                ChromaKeyFilter(
                    value = params.copy(
                        tolerance = 100,
                        background = FileModel(background.toString())
                    )
                )
            ),
            background = background.clip()
        )
        val [start, end] = loop.previewAt(
            timeMs = 1300,
            inputs = listOf(input)
        )
        assertTrue("start=$start end=$end", start in 35..120 && end in 35..120)
        val result = export(
            params = loop,
            inputs = listOf(input)
        )
        result.checkDuration(2000)
        assertTrue(result.red(1300) in 35..120)
        assertTrue(result.peak(1200..1500) > 5000)
    }

    @Test
    fun timedChromaKeyCompositesBetweenFiltersAndBypassesForOriginal() = runBlocking(Dispatchers.IO) {
        val source = video()
        val backdrop = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) })
        val negative = VideoFilter.Negative::class.newFilter()
        val key = ChromaKeyFilter(
            value = ChromaKeyFilterCodec.Default.copy(
                key = Color.WHITE,
                background = FileModel(backdrop.toString())
            )
        )
        val params = VideoParams.Filters(
            filters = listOf(negative, key, negative),
            background = backdrop.still(2000),
            range = VideoRange(
                startMs = 200,
                endMs = 500
            )
        )
        val [left, right] = params.previewAt(
            timeMs = 300,
            inputs = listOf(source)
        )
        assertTrue("left=$left right=$right", left > 190 && right > 190)
        assertTrue(
            params.previewAt(
                timeMs = 100,
                inputs = listOf(source)
            ).first < 80
        )
        assertTrue(
            params.previewAt(
                timeMs = 500,
                inputs = listOf(source)
            ).first < 120
        )
        val original = params.copy(showOriginal = true).previewAt(
            timeMs = 300,
            inputs = listOf(source)
        )
        assertTrue("original=$original", original.first < 100 && original.second < 100)
        val output = export(
            params = params,
            inputs = listOf(source)
        )
        output.checkDuration(2000)
        assertTrue(output.red(100) < 80)
        assertTrue(output.red(200) > 190)
        output.checkFrame(
            timeMs = 300,
            check = {
                val pixel = it.getPixel(160, 120)
                assertTrue(Color.red(pixel) > 190 && Color.green(pixel) > 190 && Color.blue(pixel) < 60)
            }
        )
        assertTrue(output.red(500) < 120)
        assertTrue(output.red(600) < 120)
    }

    @Test
    fun dualCropStacksSelectedAreasAndKeepsAudio() = runBlocking(Dispatchers.IO) {
        val input = context.createTestVideo(
            luma = { _, x, y ->
                when {
                    x < 160 && y < 120 -> 26
                    x < 160 -> 96
                    y < 120 -> 164
                    else -> 226
                }
            }
        ).also(files::add).toUri()
        val params = VideoParams.DualCrop(
            first = VideoParams.Crop(left = 0.55f, top = 0.25f, right = 0.95f, bottom = 0.65f),
            second = VideoParams.Crop(left = 0.05f, top = 0.25f, right = 0.35f, bottom = 0.85f)
        )
        for (layout in listOf(params, params.copy(horizontal = true))) {
            val result = export(
                params = layout,
                inputs = listOf(input)
            )
            val info = result.videoInfo()
            assertEquals(if (layout.horizontal) 288 else 128, info.width)
            assertEquals(if (layout.horizontal) 144 else 288, info.height)
            assertEquals(1, info.audioTracks.size)
            assertTrue(abs(info.durationMs - 2000) <= 150)
            assertTrue(result.peak(300..700) > 5000)
            result.checkFrame(
                timeMs = 600,
                check = { frame ->
                    fun red(x: Int, y: Int) = Color.red(frame.getPixel(x, y))
                    if (layout.horizontal) {
                        assertTrue(red(176, 72) in 135..200)
                        assertTrue(red(176, 116) > 205)
                        assertTrue(red(208, 28) < 60)
                        assertTrue(red(208, 72) in 65..125)
                    } else {
                        assertTrue(red(64, 44) in 135..200)
                        assertTrue(red(64, 80) > 205)
                        assertTrue(red(64, 112) < 60)
                        assertTrue(red(64, 212) in 65..125)
                    }
                }
            )
            val [first, second] = layout.swapped(input.videoInfo()).previewAt(
                timeMs = 600,
                inputs = listOf(input),
                vertical = !layout.horizontal
            )
            if (layout.horizontal) {
                assertTrue("left=$first right=$second", first in 65..125 && second in 135..200)
            } else {
                assertTrue("top=$first bottom=$second", first < 60 && second > 205)
            }
        }
    }

    @Test
    fun framingKeepsFullCanvasAndDecoratesOnlyTheBorder() = runBlocking(Dispatchers.IO) {
        val input = video()
        val params = VideoParams.Framing(
            colors = listOf(Color.RED, Color.BLUE),
            gradient = false,
            padding = 40,
            showShadow = false
        )
        val result = export(
            params = params,
            inputs = listOf(input)
        )
        result.checkDuration(2000)
        result.checkFrame(
            timeMs = 600,
            check = {
                val edge = it.getPixel(16, 16)
                assertTrue(Color.red(edge) > 190 && Color.blue(edge) < 40)
                assertTrue(Color.red(it.getPixel(160, 120)) in 35..110)
            }
        )
        val [left, right] = params.copy(
            gradient = true,
            showShadow = true,
            shadowBlur = 12
        ).previewAt(
            timeMs = 600,
            inputs = listOf(input)
        )
        assertTrue("left=$left right=$right", left > right + 25)
    }

    @Test
    fun framingPreservesCustomAspectRatiosAndRejectsSubpixelEdges() = runBlocking(Dispatchers.IO) {
        val input = video(500)
        val square = VideoParams.Framing(
            aspectRatio = DomainAspectRatio.Custom(
                widthProportion = 1f,
                heightProportion = 1f
            )
        )
        val info = export(
            params = square,
            inputs = listOf(input)
        ).videoInfo()
        assertEquals(320, info.width)
        assertEquals(320, info.height)

        val ratios = listOf(
            DomainAspectRatio.Custom(
                widthProportion = 1f,
                heightProportion = 10_000f
            ),
            DomainAspectRatio.Custom(
                widthProportion = 10_000f,
                heightProportion = 1f
            )
        )
        for (ratio in ratios) {
            val result = runCatching {
                export(
                    params = square.copy(aspectRatio = ratio),
                    inputs = listOf(input)
                )
            }
            assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test
    fun createVideoPreservesGifTimingInPreviewAndExport() = runBlocking(Dispatchers.IO) {
        val video = video()
        val gif = gif(Color.RED to 400, Color.BLUE to 800)
        val params = VideoParams.Merge(clips = listOf(video.clip(), gif.clip()))
        val start = params.clips.first().durationMs
        assertTrue(abs(params.clips.last().durationMs - 1200L) <= 50)
        listOf(0L, 150L, 399L, 400L, 550L).forEach { offset ->
            val red = params.previewAt(
                timeMs = start + offset,
                inputs = listOf(video, gif)
            ).first
            assertTrue("time=$offset red=$red", if (offset < 400) red > 200 else red < 50)
        }
        val result = export(
            params = params,
            inputs = listOf(video, gif)
        )
        result.checkDuration(start + 1200)
        assertTrue(result.red(start + 150) > 200)
        assertTrue(result.red(start + 550) < 50)
    }

    @Test
    fun singleFrameGifRemainsAnEditableSlide() = runBlocking(Dispatchers.IO) {
        val still = gif(Color.RED to 100)
        val video = video()
        val params = VideoParams.Merge(clips = listOf(still.still(900), video.clip()))
        assertTrue(
            params.previewAt(
                timeMs = 300,
                inputs = listOf(still, video)
            ).first > 200
        )
        val result = export(
            params = params,
            inputs = listOf(still, video)
        )
        result.checkDuration(900 + params.clips.last().durationMs)
        assertTrue(result.red(300) > 200)
    }

    private suspend fun gif(vararg frames: Pair<Int, Int>): Uri {
        val source = file("gif")
        source.outputStream().buffered().use { stream ->
            val encoder = GifEncoder().setSize(320, 240)
            check(encoder.start(stream))
            frames.forEach { [color, delay] ->
                val bitmap = createBitmap(320, 240).applyCanvas { drawColor(color) }
                check(encoder.setDelay(delay).addFrame(bitmap))
            }
            check(encoder.finish())
        }
        val uri = source.toUri()
        val prepared = requireNotNull(uri.prepareAnimation())
        files.add(prepared.first)
        files.add(requireNotNull(prepared.first.parentFile))
        return prepared.first.toUri()
    }

    @Test
    fun mergeTransitionsMixVideoAndPhotoWithoutLosingTheSoundtrack() = runBlocking(Dispatchers.IO) {
        val input = video(1200)
        val slide = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) })
        val music = video(800)
        val params = VideoParams.Merge(
            clips = listOf(input.clip(), slide.still(1200)),
            transition = VideoTransition(
                type = VideoTransition.Type.PushLeft,
                durationMs = 400
            ),
            soundtrack = VideoParams.ReplaceAudio(
                audio = music.toString(),
                audioDurationMs = 800
            ),
            zoom = 50,
            mute = true
        )
        val join = requireNotNull(params.playlist).starts[1]
        val [left, right] = params.previewAt(
            timeMs = join + 200,
            inputs = listOf(input, slide)
        )
        assertTrue("left=$left right=$right", left > 140 && right < 40)
        val result = export(
            params = params,
            inputs = listOf(input, slide)
        )
        result.checkDuration(2000)
        result.checkFrame(
            timeMs = join + 200,
            check = {
                assertTrue(Color.red(it.getPixel(80, 120)) > 140)
                assertTrue(Color.blue(it.getPixel(240, 120)) > 190)
            }
        )
        assertTrue(result.peak(1400..1750) > 5000)
    }

    @Test
    fun threeSecondTransitionCoversAShortSlideInPreviewAndExport() = runBlocking(Dispatchers.IO) {
        val input = video(4000)
        val slide = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) })
        val params = VideoParams.Merge(
            clips = listOf(input.clip(), slide.still(750)),
            transition = VideoTransition(
                type = VideoTransition.Type.PushLeft,
                durationMs = 3000
            )
        )
        val join = requireNotNull(params.playlist).starts[1]
        assertEquals(3000, params.timeline.overlap(0))
        val [left, right] = params.previewAt(
            timeMs = join + 1500,
            inputs = listOf(input, slide)
        )
        assertTrue("left=$left right=$right", left > 140 && right < 40)
        val result = export(
            params = params,
            inputs = listOf(input, slide)
        )
        result.checkDuration(params.durationMs)
        result.checkFrame(
            timeMs = join + 1500,
            check = {
                assertTrue(Color.red(it.getPixel(80, 120)) > 140)
                assertTrue(Color.blue(it.getPixel(240, 120)) > 190)
            }
        )
    }

    @Test
    fun slideToSlideTransitionPlaysAcrossTheCut() = runBlocking(Dispatchers.IO) {
        val next = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) })
        checkSlideTransition(next.still(2000))
    }

    @Test
    fun slideToVideoTransitionPlaysAcrossTheCut() = runBlocking(Dispatchers.IO) {
        val next = video()
        checkSlideTransition(next.clip())
    }

    @Test
    fun videoAfterTwoSlidesPlaysAcrossTheCut() = runBlocking(Dispatchers.IO) {
        val next = video()
        val previous = image(createBitmap(320, 240).apply { eraseColor(Color.CYAN) })
        checkSlideTransition(
            next = next.clip(),
            previous = previous.still(2000)
        )
    }

    @Test
    fun videoAfterASlideAndVideoPlaysAcrossTheCut() = runBlocking(Dispatchers.IO) {
        val next = video()
        checkSlideTransition(
            next = next.clip(),
            previous = video().clip()
        )
    }

    private suspend fun checkSlideTransition(next: VideoClip, previous: VideoClip? = null) {
        val first = image(createBitmap(320, 240).apply { eraseColor(Color.RED) })
        val params = VideoParams.Merge(
            clips = listOfNotNull(previous, first.still(2000), next),
            transition = VideoTransition(
                type = VideoTransition.Type.PushLeft,
                durationMs = 800
            )
        )
        val inputs = params.clips.map { it.uri.toUri() }
        val range = params.timeline.previewRange(params.timeline.cuts.lastIndex)
        val middle = requireNotNull(params.playlist).starts.last() + 400
        val [left, right] = params.previewAt(
            timeMs = middle,
            inputs = inputs
        )
        assertTrue("left=$left right=$right", left > 190 && right < 100)
        var started = false
        var moving = false
        params.previewAt(
            timeMs = range.first,
            inputs = inputs,
            untilFrame = { a, b ->
                if (a > 190 && b > 190) started = true
                if (started && a > 190 && b < 100) moving = true
                moving && a < 140 && b < 140
            }
        )
        val result = export(
            params = params,
            inputs = inputs
        )
        result.checkFrame(
            timeMs = middle,
            check = {
                assertTrue(Color.red(it.getPixel(80, 120)) > 190)
                assertTrue(Color.red(it.getPixel(240, 120)) < 100)
            }
        )
    }

    @Test
    fun transitionsRespectMissingAudioBeforeAndAfterAnAudibleClip() = runBlocking(Dispatchers.IO) {
        val first = video(
            durationMs = 1200,
            withAudio = false
        )
        val last = video(
            durationMs = 1200,
            withAudio = false
        )
        val silent = VideoParams.Merge(
            clips = listOf(first.clip(), last.clip()),
            transition = VideoTransition(
                type = VideoTransition.Type.PushLeft,
                durationMs = 400
            )
        )
        val [left, right] = silent.previewAt(
            timeMs = 1000,
            inputs = listOf(first, last)
        )
        assertTrue("left=$left right=$right", left > 140 && right < 90)
        val output = export(
            params = silent,
            inputs = listOf(first, last)
        ).videoInfo()
        assertTrue(output.audioTracks.isEmpty())
        assertTrue("duration=${output.durationMs}", abs(output.durationMs - silent.durationMs) < 150)

        val middle = video(1200)
        val mixed = silent.withClips(listOf(first.clip(), middle.clip(), last.clip()))
        val result = export(
            params = mixed,
            inputs = listOf(first, middle, last)
        )
        result.checkDuration(mixed.durationMs)
        assertTrue(result.peak(200..500) < 200)
        assertTrue(result.peak(1250..1550) > 5000)
        assertTrue(result.peak(2200..2500) < 200)
    }

    @Test
    fun transitionsReuseTwoTracksAcrossDifferentShapesAndLengths() = runBlocking(Dispatchers.IO) {
        val types = VideoTransition.Type.entries - VideoTransition.Type.None
        val inputs = List(types.size + 1) { index ->
            val portrait = index % 2 == 1
            context.createTestVideo(
                width = if (portrait) 240 else 320,
                height = if (portrait) 320 else 240,
                durationMs = if (portrait) 1200 else 1600
            ).also(files::add).toUri()
        }
        val clips = inputs.map { it.clip() }
        val transitions = types.mapIndexed { index, type ->
            clips[index].uri to VideoTransition(
                type = type,
                durationMs = 400
            )
        }
        val params = VideoParams.Merge(
            clips = clips,
            overrides = transitions.toMap(),
            crop = true
        )
        val playlist = requireNotNull(params.timeline.playlist)
        val starts = playlist.starts
        val [a, b] = params.previewAt(
            timeMs = starts[1] + 200,
            inputs = inputs
        )
        assertTrue("a=$a b=$b", a in 55..190 && b in 55..190)
        val result = export(
            params = params,
            inputs = inputs
        )
        result.checkDuration(params.durationMs)
        for ([index, clip] in clips.withIndex()) {
            val sample = starts[index] + clip.durationMs / 2
            val red = result.red(sample)
            assertTrue("clip=$index red=$red", red in 65..175)
        }
        val levels = IntArray(clips.size)
        MediaDecoder(
            input = result,
            video = true
        ).use { decoder ->
            decoder.frames(
                startUs = 0,
                endUs = params.durationMs * 1000,
                onFrame = { image, timeUs ->
                    val [index, position] = playlist.positionAt(timeUs / 1000)
                    if (index > 0 && position < params.timeline.overlap(index - 1)) return@frames
                    val plane = image.planes.first()
                    val offset =
                        image.height / 2 * plane.rowStride + image.width / 2 * plane.pixelStride
                    val level = plane.buffer.get(offset).toInt() and 255
                    assertTrue("clip=$index time=$timeUs level=$level", level >= levels[index] - 4)
                    levels[index] = level
                }
            )
        }
        assertTrue(result.red(starts.last() + 200) < 60)
        assertTrue(result.peak(300..500) > 5000)
    }

    @Test
    fun collagePlaysBothInputsUntilTheShorterOneEnds() = runBlocking(Dispatchers.IO) {
        val first = video()
        val second = video(1000)
        val params = VideoParams.Collage(clips = listOf(first.clip(), second.clip()))
        val result = export(
            params = params,
            inputs = listOf(first, second)
        )
        result.checkDuration(1000)
        result.checkFrame(
            timeMs = 700,
            check = {
                val left = Color.red(it.getPixel(80, 120))
                val right = Color.red(it.getPixel(240, 120))
                assertTrue("left=$left right=$right", left in 55..125 && right > left + 40)
            }
        )
        assertTrue(result.peak(250..700) > 5000)
    }

    @Test
    fun collagePreviewHandlesRemovingAClipAtTheSelectedTime() = runBlocking(Dispatchers.IO) {
        val first = video()
        val second = video(1000)
        val params = VideoParams.Collage(clips = listOf(first.clip(), second.clip()))
        val [left, right] = params.previewAt(
            timeMs = 700,
            inputs = listOf(first, second)
        )
        assertTrue("left=$left right=$right", left in 55..125 && right > left + 40)
        val single = params.copy(clips = params.clips.take(1))
        val [start, end] = single.previewAt(
            timeMs = 700,
            inputs = listOf(first)
        )
        assertTrue("start=$start end=$end", start in 55..125 && abs(start - end) < 10)
    }

    @Test
    fun delayedPortraitOverlayKeepsTheLandscapeCanvas() = runBlocking(Dispatchers.IO) {
        val base = video()
        val info = base.videoInfo()
        val overlay = context.createTestVideo(
            width = 240,
            height = 320
        ).also(files::add).toUri()
        val params = VideoParams.Overlay(
            video = overlay.toString(),
            info = overlay.videoInfo(),
            startMs = 500,
            durationMs = 1000
        )
        val composition = params.mediaComposition(
            inputs = listOf(base),
            info = info
        )
        assertEquals(
            320f / 240,
            composition.previewRatio(
                params = params,
                info = info
            ),
            0.0001f
        )
        export(
            params = params,
            inputs = listOf(base)
        ).checkDuration(2000)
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
        val [base, overlay] = params.previewAt(
            timeMs = 1000,
            inputs = listOf(first)
        )
        assertTrue("base=$base overlay=$overlay", base > overlay + 50)
    }

    private suspend fun VideoParams.previewAt(
        timeMs: Long,
        inputs: List<Uri>,
        vertical: Boolean = false,
        untilFrame: ((Int, Int) -> Boolean)? = null
    ): Pair<Int, Int> {
        val preview = exporter.buildComposition(
            inputs = inputs,
            params = this,
            info = (this as? VideoParams.Sequence)?.clips?.first()?.info ?: inputs.first().videoInfo(),
            preview = {
                VideoPreviewFrame(
                    params = this,
                    pausedPositionMs = timeMs
                )
            }
        )
        return withContext(Dispatchers.Main) {
            val frame = CompletableDeferred<Pair<Int, Int>>()
            val samples = mutableSetOf<Pair<Int, Int>>()
            ImageReader.newInstance(320, 240, PixelFormat.RGBA_8888, 2).use { reader ->
                reader.setOnImageAvailableListener(
                    { source ->
                        source.acquireLatestImage()?.use { image ->
                            val plane = image.planes.first()
                            fun red(x: Int, y: Int): Int = plane.buffer.get(
                                y * plane.rowStride + x * plane.pixelStride
                            ).toInt() and 255

                            val colors = if (vertical) red(160, 18) to red(160, 222)
                            else red(80, 120) to red(240, 120)
                            samples.add(colors)
                            if (untilFrame == null || untilFrame(colors.first, colors.second)) {
                                frame.complete(colors)
                            }
                        }
                    },
                    null
                )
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
                    if (untilFrame != null) player.play()
                    withTimeoutOrNull(10_000) { frame.await() }
                        ?: error("Preview from $timeMs at ${player.currentPosition} ms, frames=$samples")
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
        val result = export(
            params = params,
            inputs = listOf(first)
        )
        result.checkDuration(2000)
        result.checkFrame(
            timeMs = 1000,
            check = {
                val base = Color.red(it.getPixel(80, 60))
                val overlay = Color.red(it.getPixel(240, 180))
                assertTrue("base=$base overlay=$overlay", base > overlay + 50)
            }
        )
        for (time in listOf(400L, 1800L)) {
            result.checkFrame(
                timeMs = time,
                check = {
                    val base = Color.red(it.getPixel(80, 60))
                    val overlay = Color.red(it.getPixel(240, 180))
                    assertTrue("time=$time base=$base overlay=$overlay", abs(base - overlay) < 10)
                }
            )
        }
        assertTrue(result.peak(1150..1350) > 5000)
    }

    @Test
    fun animatedStickerPreservesTransparencyAndFrameDelays() = runBlocking(Dispatchers.IO) {
        val video = video()
        val sticker = file("png")
        sticker.outputStream().use { stream ->
            val encoder = ApngEncoder(
                outputStream = stream,
                width = 160,
                height = 120,
                numberOfFrames = 2
            )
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
        val result = export(
            params = params,
            inputs = listOf(video)
        )
        result.checkDuration(2000)
        for (time in listOf(500L, 800L, 1100L, 1300L, 1500L)) {
            result.checkFrame(
                timeMs = time,
                check = {
                    val center = it.getPixel(160, 120)
                    val corner = it.getPixel(40, 30)
                    if (time == 800L || time == 1300L) {
                        assertTrue(
                            "time=$time",
                            Color.red(center) > 190 && Color.green(center) < 50
                        )
                        assertTrue(abs(Color.red(corner) - Color.green(corner)) < 10)
                    } else {
                        assertTrue("time=$time", abs(Color.red(center) - Color.red(corner)) < 10)
                    }
                }
            )
        }
        assertTrue(result.peak(1000..1250) > 5000)
    }

    private fun file(extension: String) =
        File.createTempFile("composition", ".$extension", context.cacheDir).also(files::add)

    private suspend fun video(durationMs: Int = 2000, withAudio: Boolean = true): Uri =
        context.createTestVideo(
            durationMs = durationMs,
            withAudio = withAudio
        ).also(files::add).toUri()

    private fun image(bitmap: Bitmap, extension: String = "png"): Uri {
        val input = file(extension)
        input.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return input.toUri()
    }

    private fun Uri.still(durationMs: Long) = VideoClip(
        info = imageVideoInfo(),
        uri = toString(),
        durationMs = durationMs
    )

    private fun Uri.clip() = VideoClip(
        info = videoInfo(),
        uri = toString()
    )

    private suspend fun export(
        params: VideoParams,
        inputs: List<Uri>
    ): Uri {
        val output = file("mp4")
        exporter.export(
            inputs = inputs,
            params = params,
            output = output
        )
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
        checkFrame(
            timeMs = timeMs,
            check = { value = Color.red(it.getPixel(160, 120)) }
        )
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