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
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerOutline
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioDuration
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.audioEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.readCubeLut
import com.t8rin.imagetoolbox.feature.video_tools.data.export.VideoExporter
import com.t8rin.imagetoolbox.feature.video_tools.data.export.fromAnimation
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.animationInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.copyPart
import com.t8rin.imagetoolbox.feature.video_tools.data.input.extractMotionVideo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.Mp4Mode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoBitrateMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCodec
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoExportParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoScale
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoSplitMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.output
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkingType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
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
        val cut = VideoParams.Trim(VideoRange(500, 1_500))
        export(input, cut).videoInfo().checkDuration(1_000)
        export(input, cut.copy(remove = true)).videoInfo().checkDuration(1_000)
        export(input, cut.copy(fast = true)).videoInfo().checkDuration(1_000)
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
        val [clip, parts] = motion.extractMotionVideo()
        try {
            val still = createFile("jpg")
            motion.copyPart(parts.photoStart, parts.photoSize, still)
            assertTrue(still.readBytes().contentEquals(photo))
            assertTrue(clip.readBytes().contentEquals(video))
        } finally {
            clip.delete()
            clip.parentFile?.delete()
        }
    }

    @Test
    fun keepAndRemoveDisjointIntervals() = runBlocking {
        val input = input()
        val params = VideoParams.Trim(
            range = VideoRange(250, 650),
            intervals = listOf(VideoRange(1100, 1400))
        )
        export(input, params).videoInfo().checkDuration(700)
        export(input, params.copy(remove = true)).videoInfo().checkDuration(1300)
    }

    @Test
    fun speedRampPreservesAudioAndOriginalSpeedOutsideSelection() = runBlocking {
        val input = input()
        val ramp = VideoParams.Speed(
            variable = true,
            range = VideoRange(500, 1500),
            startSpeed = 1f,
            endSpeed = 3f
        )
        val info = export(input, ramp).videoInfo()
        info.checkDuration(1560)
        assertTrue(info.audioTracks.isNotEmpty())
    }

    @Test
    fun splitStartsEachClipAtTheSelectedFrameBetweenKeyFrames() = runBlocking {
        val input = input(withAudio = false)
        val params = VideoParams.Split(mode = VideoSplitMode.Points, points = listOf(500, 1_500))
        val ranges = params.ranges(input.videoInfo())
        assertEquals(3, ranges.size)
        ranges.forEach { range ->
            val result = export(input, VideoParams.Trim(range))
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
        val params = VideoParams.Rotate(45f, flipHorizontal = true, autoCrop = true)
        val result = export(input, params)
        val info = result.videoInfo()
        info.checkSize(168, 168)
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
        val crop = VideoParams.Crop(0.25f, 0.25f, 0.75f, 0.75f)
        export(input, crop).videoInfo().checkSize(160, 120)
        val rotate = VideoParams.Rotate(degrees = 90f, flipHorizontal = true)
        export(input, rotate).videoInfo().checkSize(240, 320)
        VideoScale.entries.forEach { mode ->
            val resize = VideoParams.Resize(192, 192, mode = mode, color = Color.WHITE)
            val result = export(input, resize)
            result.videoInfo().checkSize(192, 192)
            val top = result.maxLuma(0)
            assertEquals(mode == VideoScale.Fit || mode == VideoScale.Padding, top > 200)
        }
    }

    @Test
    fun changeSpeedWithAndWithoutPitchCorrection() = runBlocking {
        val input = input()
        listOf(true, false).forEach { keepPitch ->
            val result = export(input, VideoParams.Speed(speed = 2f, keepPitch = keepPitch))
            result.videoInfo().checkDuration(1_000)
            val crossings = result.leftChannelCrossings()
            val expected = if (keepPitch) 70..120 else 155..235
            assertTrue("keepPitch=$keepPitch, crossings=$crossings", crossings in expected)
        }
    }

    @Test
    fun mergeSilentAndAudibleVideosAtDifferentSizes() = runBlocking {
        val silent = input(withAudio = false)
        val audible = input(width = 240, height = 320)
        val result = export(silent, VideoParams.Merge(), audible).videoInfo()
        result.checkSize(320, 240)
        result.checkDuration(4_000)
        assertEquals(1, result.audioTracks.size)
    }

    @Test
    fun compressAndConvertToAvailableCodecs() = runBlocking {
        val input = input()
        val compressed = export(
            input,
            VideoParams.Compress(settings = VideoExportParams(height = 120, fps = 5, bitrate = 300))
        ).videoInfo()
        compressed.checkSize(160, 120)
        assertTrue("fps=${compressed.fps}", compressed.fps in 4f..6f)
        AndroidVideoCapabilities.codecs.forEach { codec ->
            val audioSupported = AndroidVideoCapabilities.supportsAudio(codec)
            val settings = VideoExportParams().withCodec(codec, audioSupported)
            val output = export(input, VideoParams.Convert(settings))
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
        val settings = VideoExportParams(codec = VideoCodec.Mp4Vp9, removeAudio = true)
        val mp4 = export(input(withAudio = false), VideoParams.Convert(settings))
        val rotated = export(mp4, VideoParams.Rotate(degrees = 90f))
        rotated.videoInfo().checkSize(240, 320)

        val webm = export(rotated, VideoParams.Convert(settings.copy(codec = VideoCodec.Vp9)))
        webm.videoInfo().checkSize(240, 320)
    }

    @Test
    fun extractAndResampleAudio() = runBlocking {
        val input = input()
        AndroidVideoCapabilities.audioFormats.forEach { format ->
            val rate = if (format == AudioFormat.Ogg) 48_000 else 44_100
            val output = export(input, VideoParams.ExtractAudio(format = format, sampleRate = rate))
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
            MediaDecoder(output, video = false).use {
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
            val original = export(source, VideoParams.ExtractAudio(format = AudioFormat.Original))
            assertEquals(extension, original.toFile().extension)
            val samples = source.samples()
            assertTrue(samples.isNotEmpty())
            assertEquals(samples, original.samples())
        }

        val source = input()
        checkSamples(source, "m4a")
        if (AudioFormat.Ogg in AndroidVideoCapabilities.audioFormats) {
            val opus = export(source, VideoParams.Convert(VideoExportParams(useOpus = true)))
            assertEquals(listOf("audio/opus"), opus.videoInfo().audioCodecs)
            checkSamples(opus, "ogg")
        }
    }

    @Test
    fun previewVolumeChangesBetweenBuffersAndSaturatesBothChannels() {
        var params = VideoParams.Volume()
        val processor = params.audioEffects(2_000, 0) { VideoPreviewFrame(params) }.single()
        processor.configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        fun checkVolume(volume: Float, left: Int, right: Int) {
            params = params.copy(volume = volume)
            processor.queueInput(ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
                putShort(20_000)
                putShort(-20_000)
                flip()
            })
            val output = processor.output
            assertEquals(left, output.short.toInt())
            assertEquals(right, output.short.toInt())
        }

        checkVolume(1f, 20_000, -20_000)
        checkVolume(3f, 32_767, -32_768)
        checkVolume(0f, 0, 0)
        checkVolume(0.5f, 10_000, -10_000)
    }

    @Test
    fun previewFadeUpdatesAfterSeeking() {
        var params = VideoParams.Volume()
        val processor = params.audioEffects(2_000, 0) { VideoPreviewFrame(params) }.single()
        processor.configure(AudioProcessor.AudioFormat(48_000, 1, C.ENCODING_PCM_FLOAT))

        fun sampleAt(positionUs: Long): Float {
            processor.flush(
                AudioProcessor.StreamMetadata.Builder().setPositionOffsetUs(positionUs).build()
            )
            processor.queueInput(ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
                putFloat(1f)
                flip()
            })
            return processor.output.float
        }

        assertEquals(1f, sampleAt(250_000), 0f)
        params = params.copy(volume = 0.5f, fade = VideoFade(500, 500))
        assertEquals(0.25f, sampleAt(250_000), 0.001f)
        assertEquals(0.1f, sampleAt(1_900_000), 0.001f)
        assertEquals(0.5f, sampleAt(1_000_000), 0f)
    }

    @Test
    fun changeVolumeChannelsPitchAndFades() = runBlocking {
        val source = input()
        val mono = export(source, VideoParams.Volume(volume = 0.5f, channels = 1))
        val stereo = export(mono, VideoParams.ExtractAudio(AudioFormat.Wav, channels = 2))
        mono.checkHalfVolume(expectedChannels = 1)
        MediaDecoder(stereo, video = false).use {
            assertEquals(2, it.format.getInteger(MediaFormat.KEY_CHANNEL_COUNT))
        }
        val params = VideoParams.Volume(volume = 0.5f, pitch = 12)
        val shifted = export(source, params)
        shifted.checkHalfVolume(expectedChannels = 2)
        shifted.videoInfo().checkDuration(2_000)
        val crossings = shifted.leftChannelCrossings()
        assertTrue("crossings=$crossings", crossings in 160..230)

        val faded = export(source, params.copy(channels = 1, fade = VideoFade(500, 500)))
        faded.checkAudioFade(expectedChannels = 1, expectedPeak = 3500..9000)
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
            val result = export(source, VideoParams.Convert(options.copy(mp4Mode = mode)))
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
            val encoder = ApngEncoder(stream, 160, 120, 2)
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
            params = VideoParams.FromAnimation(boomerang = true, soundtrack = soundtrack),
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
    fun extractSecondAudioTrack() = runBlocking {
        val multi = input().withShortAudioTrack(keepOriginal = true)
        assertEquals(2, multi.videoInfo().audioTracks.size)
        val result = export(multi, VideoParams.ExtractAudio(track = 1))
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
        val donor = input(width = 240, height = 320).withShortAudioTrack(keepOriginal = false)
        val duration = donor.audioDuration()
        assertTrue("duration=$duration", duration in 950L..1_050L)
        val params = VideoParams.ReplaceAudio(audio = donor.toString(), audioDurationMs = duration)
        val result = export(video, params)
        val info = result.videoInfo()
        info.checkDuration(2_000)
        info.checkSize(320, 240)
        assertEquals(1, info.audioTracks.size)
        assertTrue(abs(result.maxLuma(1_500) - video.maxLuma(1_500)) < 10)
        val crossings = result.leftChannelCrossings(1_200_000)
        assertTrue("crossings=$crossings", crossings in 240..340)
    }

    @Test
    fun muteReplaceAndMixAudio() = runBlocking {
        val input = input()
        val muted = export(input, VideoParams.Mute)
        assertTrue(muted.videoInfo().audioTracks.isEmpty())
        val audio = export(input, VideoParams.ExtractAudio())
        val replacement = VideoParams.ReplaceAudio(audio = audio.toString(), offsetMs = 250)
        val replaced = export(muted, replacement)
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
        val mix = replacement.copy(originalVolume = 0.5f, volume = 0.25f, offsetMs = -500)
        export(input, mix).videoInfo().checkDuration(2_000)
    }

    @OptIn(UnstableApi::class)
    @Test
    fun loopsShortWavUntilTheLastVideoFrame() = runBlocking {
        val video = input(withAudio = false)
        val info = video.videoInfo()
        val short = context.createTestVideo(durationMs = 800).also(files::add).toUri()
        val wav = export(short, VideoParams.ExtractAudio(format = AudioFormat.Wav))
        val params = VideoParams.ReplaceAudio(audio = wav.toString())
        val audio = exporter.buildComposition(listOf(video), params, info).sequences.last()
        val clips = audio.editedMediaItems
        assertEquals(3, clips.size)
        assertEquals(
            info.durationMs % wav.videoInfo().durationMs,
            clips.last().mediaItem.clippingConfiguration.endPositionMs
        )

        val result = export(video, params)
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
        val tagged = export(source, tags)
        val info = tagged.videoInfo()
        assertEquals(90, info.rotation)
        assertEquals(tags.title, info.title)
        assertEquals(tags.artist, info.artist)
        assertEquals(tags.comment, info.comment)
        assertEquals(tags.album, info.album)
        assertEquals(tags.genre, info.genre)
        assertEquals(tags.year, info.year)
        tagged.checkPlatformTags(tags.title, tags.artist)
        val output = export(tagged, tags.copy(clear = true))
        val cleared = output.videoInfo()
        assertEquals(90, cleared.rotation)
        assertEquals("", cleared.title)
        assertEquals("", cleared.artist)
        assertEquals("", cleared.comment)
        assertEquals("", cleared.album)
        assertEquals("", cleared.genre)
        assertEquals("", cleared.year)
        output.checkPlatformTags("", "")
    }

    @Test
    fun watermarkIsOnlyVisibleInsideTheRange() = runBlocking {
        val watermark = WatermarkParams.Default.copy(
            watermarkingType = WatermarkingType.Text.Default.copy(text = "{filename}")
        )
        val result = export(input(), VideoParams.Watermark(watermark, VideoRange(200, 800)))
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
                VideoParams.Subtitles(file.toUri().toString(), offsetMs = 200, size = 0.15f)
            val result = export(input, subtitles)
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
        val params = VideoParams.Subtitles(file.toUri().toString(), size = 0.15f, y = 0.5f)
        val result = export(input(withAudio = false), params)
        assertTrue(result.maxLuma(0, 0 until 100) > 200)
        assertTrue(result.maxLuma(0, 140 until 240) > 200)
        assertTrue(result.maxLuma(200, 0 until 100) < 100)
        assertTrue(result.maxLuma(600, 0 until 100) > 200)
        assertTrue(result.maxLuma(600, 140 until 240) > 200)
        assertTrue(result.maxLuma(1_000) > 200)
        assertTrue(result.maxLuma(1_400) < 190)
    }

    @Test
    fun cropKeepsTheSelectedAreaThroughoutExport() = runBlocking(Dispatchers.IO) {
        val crop = VideoParams.Crop(right = 0.75f)
        val output = export(input(), crop)
        val info = output.videoInfo()
        info.checkSize(240, 240)
        info.checkDuration(2_000)
        assertEquals(1, info.audioTracks.size)
        assertTrue(output.maxLuma(1_800) > 160)
    }

    @Test
    fun adjustmentsFiltersAndLutChangeTheExportedPixels() = runBlocking(Dispatchers.IO) {
        val source = input()
        val adjust = VideoParams.Adjust(brightness = 80, saturation = -20, blue = 10)
        assertTrue(export(source, adjust).maxLuma(0) > 150)

        val negative = VideoParams.Filters(VideoParams.Filters.Filter.Negative)
        val filtered = export(source, negative)
        assertTrue(filtered.maxLuma(0) > 200)
        assertTrue(filtered.maxLuma(1_800) < 120)

        val file = createFile("cube")
        file.writeText("LUT_3D_SIZE 2\n" + "1 1 1\n".repeat(8))
        val lut = negative.copy(
            useLut = true,
            lut = VideoParams.Filters.Lut(
                path = file.toUri().toString(),
                table = file.bufferedReader().use { it.readCubeLut() }
            )
        )
        assertTrue(export(source, lut).maxLuma(1_800) > 210)
        assertTrue(export(source, lut.copy(useLut = false)).maxLuma(1_800) < 120)
        assertTrue(export(source, lut.copy(strength = 0)).maxLuma(0) < 60)
    }

    @Test
    fun filledBordersLanczosAndTimedBlurRetainDimensionsAndAudio() = runBlocking(Dispatchers.IO) {
        val source = input()
        val params = VideoParams.Resize(mode = VideoScale.Padding, color = Color.WHITE)
        val result = export(source, params)
        result.videoInfo().checkSize(320, 320)
        assertTrue(result.maxLuma(0, 0 until 20) > 210)

        val resize = VideoParams.Resize(192, 192, keepRatio = false, blurred = true, lanczos = true)
        val blurred = export(source, resize)
        blurred.videoInfo().checkSize(192, 192)
        assertTrue(blurred.maxLuma(1_600, 0 until 15) > 110)
        val crop = export(source, resize.copy(mode = VideoScale.Crop))
        crop.videoInfo().checkSize(192, 192)

        val blur = VideoParams.Blur(range = VideoRange(300, 1_200))
        val info = export(source, blur).videoInfo()
        info.checkSize(320, 240)
        info.checkDuration(2_000)
        assertEquals(1, info.audioTracks.size)
    }

    @Test
    fun videoAndWatermarkFadesFollowFrameTimes() = runBlocking(Dispatchers.IO) {
        val source = input()
        val fade = VideoParams.Fade(color = Color.WHITE, syncAudio = true)
        val faded = export(source, fade)
        faded.checkAudioFade(expectedChannels = 2, expectedPeak = 9000..16000)
        val silent = export(input(withAudio = false), fade)
        assertTrue(silent.videoInfo().audioTracks.isEmpty())
        assertTrue(silent.maxLuma(0) > 210)
        assertTrue(faded.maxLuma(0) > 210)
        assertTrue(faded.maxLuma(1_000) < 175)
        assertTrue(faded.maxLuma(1_900) > 210)
        val watermark = VideoParams.Watermark(
            params = WatermarkParams.Default.copy(
                watermarkingType = WatermarkingType.Text.Default.copy(text = "{filename}")
            ),
            range = VideoRange(200, 1_400),
            fade = VideoFade(400, 400)
        )
        val marked = export(source, watermark)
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
            outline = MarkupLayerOutline(color = Color.WHITE, width = 16f)
        )
        val result = export(input(withAudio = false), params)
        assertTrue(result.maxLuma(0) > 195)
        assertTrue(result.maxLuma(800) < 145)
    }

    private suspend fun input(
        withAudio: Boolean = true,
        width: Int = 320,
        height: Int = 240
    ): Uri = context.createTestVideo(withAudio, width, height).also(files::add).toUri()

    private fun createFile(extension: String): File =
        File.createTempFile("video-export", ".$extension", context.cacheDir).also(files::add)

    private suspend fun export(input: Uri, params: VideoParams, vararg others: Uri): Uri {
        val source =
            if (params is VideoParams.ExtractAudio && params.format == AudioFormat.Original) {
                input.videoInfo()
            } else null
        val output = createFile(params.output(ImageFormat.Jpg, source).extension)
        var progress = 0f
        exporter.export(listOf(input, *others), params, output) { progress = it }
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

    private fun Uri.withShortAudioTrack(keepOriginal: Boolean): Uri {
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
            val short = if (keepOriginal) muxer.addTrack(formats[audio]) else tracks[audio]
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
                if (index == audio && timeUs >= 1_000_000) {
                    sample.presentationTimeUs -= 1_000_000
                    muxer.writeSampleData(short, buffer, sample)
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
        MediaDecoder(this, video = true).use { decoder ->
            decoder.frames(timeMs * 1000, (timeMs + 90) * 1000) { image, _ ->
                val plane = image.planes.first()
                val buffer = plane.buffer
                for (y in rows ?: (0 until image.height)) {
                    for (x in 0 until image.width) {
                        val pixel = buffer.get(y * plane.rowStride + x * plane.pixelStride)
                        maximum = maxOf(maximum, pixel.toInt() and 0xff)
                    }
                }
            }
        }
        assertTrue("Missing frame at $timeMs ms", maximum >= 0)
        return maximum
    }
}