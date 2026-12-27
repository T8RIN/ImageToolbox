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
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.analyzeAudio
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioDuration
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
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
        val first = image(createBitmap(320, 240).applyCanvas {
            drawColor(Color.GREEN)
            drawRect(0f, 0f, 52f, 240f, Paint().apply { color = Color.RED })
        })
        val second = image(createBitmap(320, 240).applyCanvas {
            drawColor(Color.BLUE)
            drawRect(0f, 0f, 52f, 240f, Paint().apply { color = Color.RED })
        }, "bin")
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
        output.checkFrame(780) { assertTrue(Color.red(it.getPixel(26, 120)) > 190) }
        output.checkFrame(1600) { assertTrue(Color.blue(it.getPixel(26, 120)) > 190) }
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
        val [left, right] = params.previewAt(1200, source)
        assertTrue(left > 180 && right > 180)
        val output = export(params, source)
        output.checkDuration(2000)
        output.checkFrame(1200) { frame ->
            assertTrue(Color.red(frame.getPixel(3, 3)) > 180)
            assertTrue((16..304).any { x -> Color.green(frame.getPixel(x, 120)) > 120 })
        }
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
        val items = preview.sequences.first().editedMediaItems
        val zoom = items[1].effects.videoEffects.last() as MatrixTransformation
        val middleUs = (params.clips.first().durationMs + 400) * 1000
        assertTrue(zoom.getMatrix(middleUs).isIdentity)
        frame = VideoPreviewFrame(params.copy(zoom = 100))
        assertEquals(1.5f, zoom.getMatrix(middleUs).mapRadius(1f), 0.01f)
        assertEquals(1, items[0].effects.videoEffects.size)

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
    fun chromaKeyPreservesForegroundAndLoopsShortVideoBackground() = runBlocking(Dispatchers.IO) {
        val input = video()
        val background = video(1000)
        val red = image(createBitmap(320, 240).applyCanvas { drawColor(Color.RED) })
        fun filters(key: VideoFilter.ChromaKey) = VideoParams.Filters(
            layers = listOf(VideoFilter(VideoFilter.Type.ChromaKey, chromaKey = key))
        )
        val params = VideoFilter.ChromaKey(
            key = Color.BLACK,
            color = Color.RED,
            tolerance = 30,
            softness = 5
        )
        for (source in listOf(null, red.still(2000))) {
            val options = filters(params.copy(background = source))
            val [left, right] = options.previewAt(100, input)
            assertTrue("left=$left right=$right", left > 190 && right > 190)
            val result = export(options, input)
            result.checkDuration(2000)
            assertTrue(result.red(100) > 190)
            assertTrue(result.red(1400) in 120..205)
        }
        val loop = filters(params.copy(tolerance = 100, background = background.clip()))
        val [start, end] = loop.previewAt(1300, input)
        assertTrue("start=$start end=$end", start in 35..120 && end in 35..120)
        val result = export(loop, input)
        result.checkDuration(2000)
        assertTrue(result.red(1300) in 35..120)
        assertTrue(result.peak(1200..1500) > 5000)
    }

    @Test
    fun timedChromaKeyCompositesBetweenFiltersAndBypassesForOriginal() = runBlocking(Dispatchers.IO) {
        val source = video()
        val backdrop = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) })
        val negative = VideoFilter(VideoFilter.Type.Negative)
        val key = VideoFilter(
            type = VideoFilter.Type.ChromaKey,
            chromaKey = VideoFilter.ChromaKey(
                key = Color.WHITE,
                background = backdrop.still(2000)
            )
        )
        val params = VideoParams.Filters(
            layers = listOf(negative, key, negative),
            range = VideoRange(200, 500)
        )
        val [left, right] = params.previewAt(300, source)
        assertTrue("left=$left right=$right", left > 190 && right > 190)
        assertTrue(params.previewAt(100, source).first < 80)
        assertTrue(params.previewAt(500, source).first < 120)
        val original = params.copy(showOriginal = true).previewAt(300, source)
        assertTrue("original=$original", original.first < 100 && original.second < 100)
        val output = export(params, source)
        output.checkDuration(2000)
        assertTrue(output.red(100) < 80)
        assertTrue(output.red(200) > 190)
        output.checkFrame(300) {
            val pixel = it.getPixel(160, 120)
            assertTrue(Color.red(pixel) > 190 && Color.green(pixel) > 190 && Color.blue(pixel) < 60)
        }
        assertTrue(output.red(500) < 120)
        assertTrue(output.red(600) < 120)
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
        val result = export(params, input)
        result.checkDuration(2000)
        result.checkFrame(600) {
            val edge = it.getPixel(16, 16)
            assertTrue(Color.red(edge) > 190 && Color.blue(edge) < 40)
            assertTrue(Color.red(it.getPixel(160, 120)) in 35..110)
        }
        val [left, right] = params.copy(
            gradient = true,
            showShadow = true,
            shadowBlur = 12
        ).previewAt(600, input)
        assertTrue("left=$left right=$right", left > right + 25)
    }

    @Test
    fun framingPreservesCustomAspectRatiosAndRejectsSubpixelEdges() = runBlocking(Dispatchers.IO) {
        val input = video(500)
        val square = VideoParams.Framing(aspectRatio = DomainAspectRatio.Custom(1f, 1f))
        val info = export(square, input).videoInfo()
        assertEquals(320, info.width)
        assertEquals(320, info.height)

        val ratios = listOf(
            DomainAspectRatio.Custom(1f, 10_000f),
            DomainAspectRatio.Custom(10_000f, 1f)
        )
        for (ratio in ratios) {
            val result = runCatching { export(square.copy(aspectRatio = ratio), input) }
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
            val red = params.previewAt(start + offset, video, gif).first
            assertTrue("time=$offset red=$red", if (offset < 400) red > 200 else red < 50)
        }
        val result = export(params, video, gif)
        result.checkDuration(start + 1200)
        assertTrue(result.red(start + 150) > 200)
        assertTrue(result.red(start + 550) < 50)
    }

    @Test
    fun singleFrameGifRemainsAnEditableSlide() = runBlocking(Dispatchers.IO) {
        val still = gif(Color.RED to 100)
        val video = video()
        val params = VideoParams.Merge(clips = listOf(still.still(900), video.clip()))
        assertTrue(params.previewAt(300, still, video).first > 200)
        val result = export(params, still, video)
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
            transition = VideoTransition(VideoTransition.Type.PushLeft, 400),
            soundtrack = VideoParams.ReplaceAudio(audio = music.toString(), audioDurationMs = 800),
            zoom = 50,
            mute = true
        )
        val join = requireNotNull(params.playlist).starts[1]
        val [left, right] = params.previewAt(join + 200, input, slide)
        assertTrue("left=$left right=$right", left > 140 && right < 40)
        val result = export(params, input, slide)
        result.checkDuration(2000)
        result.checkFrame(join + 200) {
            assertTrue(Color.red(it.getPixel(80, 120)) > 140)
            assertTrue(Color.blue(it.getPixel(240, 120)) > 190)
        }
        assertTrue(result.peak(1400..1750) > 5000)
    }

    @Test
    fun threeSecondTransitionCoversAShortSlideInPreviewAndExport() = runBlocking(Dispatchers.IO) {
        val input = video(4000)
        val slide = image(createBitmap(320, 240).apply { eraseColor(Color.BLUE) })
        val params = VideoParams.Merge(
            clips = listOf(input.clip(), slide.still(750)),
            transition = VideoTransition(VideoTransition.Type.PushLeft, 3000)
        )
        val join = requireNotNull(params.playlist).starts[1]
        assertEquals(3000, params.timeline.overlap(0))
        val [left, right] = params.previewAt(join + 1500, input, slide)
        assertTrue("left=$left right=$right", left > 140 && right < 40)
        val result = export(params, input, slide)
        result.checkDuration(params.durationMs)
        result.checkFrame(join + 1500) {
            assertTrue(Color.red(it.getPixel(80, 120)) > 140)
            assertTrue(Color.blue(it.getPixel(240, 120)) > 190)
        }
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
        checkSlideTransition(next.clip(), previous.still(2000))
    }

    @Test
    fun videoAfterASlideAndVideoPlaysAcrossTheCut() = runBlocking(Dispatchers.IO) {
        val next = video()
        checkSlideTransition(next.clip(), video().clip())
    }

    private suspend fun checkSlideTransition(next: VideoClip, previous: VideoClip? = null) {
        val first = image(createBitmap(320, 240).apply { eraseColor(Color.RED) })
        val params = VideoParams.Merge(
            clips = listOfNotNull(previous, first.still(2000), next),
            transition = VideoTransition(VideoTransition.Type.PushLeft, 800)
        )
        val inputs = params.clips.map { it.uri.toUri() }.toTypedArray()
        val range = params.timeline.previewRange(params.timeline.cuts.lastIndex)
        val middle = requireNotNull(params.playlist).starts.last() + 400
        val [left, right] = params.previewAt(middle, *inputs)
        assertTrue("left=$left right=$right", left > 190 && right < 100)
        var started = false
        var moving = false
        params.previewAt(range.first, *inputs) { a, b ->
            if (a > 190 && b > 190) started = true
            if (started && a > 190 && b < 100) moving = true
            moving && a < 140 && b < 140
        }
        val result = export(params, *inputs)
        result.checkFrame(middle) {
            assertTrue(Color.red(it.getPixel(80, 120)) > 190)
            assertTrue(Color.red(it.getPixel(240, 120)) < 100)
        }
    }

    @Test
    fun transitionsRespectMissingAudioBeforeAndAfterAnAudibleClip() = runBlocking(Dispatchers.IO) {
        val first = video(1200, withAudio = false)
        val last = video(1200, withAudio = false)
        val silent = VideoParams.Merge(
            clips = listOf(first.clip(), last.clip()),
            transition = VideoTransition(VideoTransition.Type.PushLeft, 400)
        )
        val [left, right] = silent.previewAt(1000, first, last)
        assertTrue("left=$left right=$right", left > 140 && right < 90)
        val output = export(silent, first, last).videoInfo()
        assertTrue(output.audioTracks.isEmpty())
        assertTrue("duration=${output.durationMs}", abs(output.durationMs - silent.durationMs) < 150)

        val middle = video(1200)
        val mixed = silent.withClips(listOf(first.clip(), middle.clip(), last.clip()))
        val result = export(mixed, first, middle, last)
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
            clips[index].uri to VideoTransition(type = type, durationMs = 400)
        }
        val params = VideoParams.Merge(
            clips = clips,
            overrides = transitions.toMap(),
            crop = true
        )
        val playlist = requireNotNull(params.timeline.playlist)
        val starts = playlist.starts
        val [a, b] = params.previewAt(starts[1] + 200, *inputs.toTypedArray())
        assertTrue("a=$a b=$b", a in 55..190 && b in 55..190)
        val result = export(params, *inputs.toTypedArray())
        result.checkDuration(params.durationMs)
        for ([index, clip] in clips.withIndex()) {
            val sample = starts[index] + clip.durationMs / 2
            val red = result.red(sample)
            assertTrue("clip=$index red=$red", red in 65..175)
        }
        val levels = IntArray(clips.size)
        MediaDecoder(result, video = true).use { decoder ->
            decoder.frames(0, params.durationMs * 1000) { image, timeUs ->
                val [index, position] = playlist.positionAt(timeUs / 1000)
                if (index > 0 && position < params.timeline.overlap(index - 1)) return@frames
                val plane = image.planes.first()
                val offset = image.height / 2 * plane.rowStride + image.width / 2 * plane.pixelStride
                val level = plane.buffer.get(offset).toInt() and 255
                assertTrue("clip=$index time=$timeUs level=$level", level >= levels[index] - 4)
                levels[index] = level
            }
        }
        assertTrue(result.red(starts.last() + 200) < 60)
        assertTrue(result.peak(300..500) > 5000)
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
    fun delayedPortraitOverlayKeepsTheLandscapeCanvas() = runBlocking(Dispatchers.IO) {
        val base = video()
        val info = base.videoInfo()
        val overlay = context.createTestVideo(width = 240, height = 320).also(files::add).toUri()
        val params = VideoParams.Overlay(
            video = overlay.toString(),
            info = overlay.videoInfo(),
            startMs = 500,
            durationMs = 1000
        )
        val composition = params.mediaComposition(listOf(base), info)
        assertEquals(320f / 240, composition.previewRatio(params, info), 0.0001f)
        export(params, base).checkDuration(2000)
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

    private suspend fun VideoParams.previewAt(
        timeMs: Long,
        vararg inputs: Uri,
        untilFrame: ((Int, Int) -> Boolean)? = null
    ): Pair<Int, Int> {
        val preview = exporter.buildComposition(
            inputs = inputs.toList(),
            params = this,
            info = (this as? VideoParams.Sequence)?.clips?.first()?.info ?: inputs.first().videoInfo(),
            preview = { VideoPreviewFrame(this, timeMs) }
        )
        return withContext(Dispatchers.Main) {
            val frame = CompletableDeferred<Pair<Int, Int>>()
            val samples = mutableSetOf<Pair<Int, Int>>()
            ImageReader.newInstance(320, 240, PixelFormat.RGBA_8888, 2).use { reader ->
                reader.setOnImageAvailableListener({ source ->
                    source.acquireLatestImage()?.use { image ->
                        val plane = image.planes.first()
                        fun red(x: Int): Int = plane.buffer.get(
                            120 * plane.rowStride + x * plane.pixelStride
                        ).toInt() and 255

                        val colors = red(80) to red(240)
                        samples.add(colors)
                        if (untilFrame == null || untilFrame(colors.first, colors.second)) {
                            frame.complete(colors)
                        }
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

    private suspend fun video(durationMs: Int = 2000, withAudio: Boolean = true): Uri =
        context.createTestVideo(durationMs = durationMs, withAudio = withAudio).also(files::add).toUri()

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