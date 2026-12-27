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

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.AudioAnalyzer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.BANDS
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.WAVE_POINTS
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MotionPhotoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.gaps
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.output
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class AudioAnalysisTest {

    @Test
    fun silenceThresholdsAndPaddingPreserveSpeechOnBothSidesOfCuts() {
        val analysis = analyze(
            sample = {
                when (it / 32) {
                    in 300..599, in 1200..1599 -> 5000
                    else -> 100
                }
            }
        )
        val cuts = analysis.silence(
            thresholdDb = -40,
            minimumMs = 300,
            paddingMs = 50
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 0,
                    endMs = 250
                ),
                VideoRange(
                    startMs = 650,
                    endMs = 1150
                ),
                VideoRange(
                    startMs = 1650,
                    endMs = 2000
                )
            ),
            cuts
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 250,
                    endMs = 650
                ),
                VideoRange(
                    startMs = 1150,
                    endMs = 1650
                )
            ),
            cuts.gaps(2000)
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 650,
                    endMs = 1150
                )
            ),
            analysis.silence(
                thresholdDb = -40,
                minimumMs = 500,
                paddingMs = 50
            )
        )
        assertTrue(
            analysis.silence(
                thresholdDb = -60,
                minimumMs = 100,
                paddingMs = 0
            ).isEmpty()
        )
        assertTrue(
            analysis.silence(
                thresholdDb = -40,
                minimumMs = 500,
                paddingMs = 300
            ).isEmpty()
        )
    }

    @Test
    fun silenceBatchSkipsUnchangedAndFullySilentTracks() {
        val settings = VideoParams.Silence(paddingMs = 0)
        assertFalse(settings.previewReady)
        val items = listOf(
            analyze(sample = { if (it < 16000) 0 else 5000 }),
            analyze(sample = { 5000 }),
            analyze(sample = { 0 }),
            analyze(sample = { if (it < 32000) 5000 else 0 })
        ).map { settings.copy(analysis = it) }
        assertTrue(items.all { it.previewReady })
        assertEquals(
            listOf(
                listOf(VideoRange(500)),
                listOf(
                    VideoRange(
                        startMs = 0,
                        endMs = 1000
                    )
                )
            ),
            items.filter { it.canCut }.map { it.ranges(2000) }
        )
        assertFalse(items.first().copy(minimumMs = 600).canCut)
        assertTrue(items.last().copy(minimumMs = 600).canCut)
    }

    @Test
    fun silentAudioDoesNotProduceAZeroDurationExport() {
        val analysis = analyze(sample = { 0 })
        val params = VideoParams.Silence(analysis = analysis)
        assertEquals(2000L, params.removedMs)
        assertTrue(params.cuts.gaps(2000L).isEmpty())
        assertEquals(
            0f,
            analysis.peak(
                start = 0f,
                end = 1f
            )
        )
    }

    @Test
    fun negativePrerollDoesNotShiftTheFirstAudibleWindow() {
        val analyzer = AudioAnalyzer(
            durationMs = 100,
            visualize = true
        )
        analyzer.configure(
            sampleRate = 1000,
            channelCount = 1
        )
        val pcm = ByteBuffer.allocate(240).order(ByteOrder.nativeOrder())
        repeat(120) { pcm.putShort(if (it < 20 || it >= 100) 20000 else 0) }
        pcm.flip()
        analyzer.append(
            buffer = pcm,
            timeUs = -20000
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 0,
                    endMs = 80
                )
            ),
            analyzer.finish().silence(
                thresholdDb = -40,
                minimumMs = 50,
                paddingMs = 0
            )
        )
    }

    @Test
    fun packetTimestampRoundingKeepsTransientsInTheirOwnWindows() {
        val analyzer = AudioAnalyzer(
            durationMs = 100,
            visualize = true
        )
        analyzer.configure(
            sampleRate = 48000,
            channelCount = 1
        )
        val packet = 1024
        val pcm = ByteBuffer.allocate(packet * Short.SIZE_BYTES).order(ByteOrder.nativeOrder())
        pcm.putShort((30 * 48 - packet) * Short.SIZE_BYTES, 30000)
        pcm.putShort((32 * 48 - packet) * Short.SIZE_BYTES, 30000)
        analyzer.append(
            buffer = pcm,
            timeUs = packet * 1_000_000L / 48000
        )
        val analysis = analyzer.finish()
        assertEquals(
            0f,
            analysis.peak(
                start = 0.2f,
                end = 0.3f
            )
        )
        assertTrue(
            analysis.peak(
                start = 0.3f,
                end = 0.4f
            ) > 0.5f
        )
        assertEquals(
            0f,
            analysis.sample(
                positionMs = 16,
                index = WAVE_POINTS - 1,
                waveform = true,
                smoothing = 0
            )
        )
    }

    @Test
    fun lastPcmBufferIsClippedBeforeBothLevelAndSpectrumWindows() {
        val analyzer = AudioAnalyzer(
            durationMs = 31,
            visualize = true
        )
        analyzer.configure(
            sampleRate = 1000,
            channelCount = 1
        )
        val pcm = ByteBuffer.allocate(96).order(ByteOrder.nativeOrder())
        repeat(48) { pcm.putShort(if (it < 31) 0 else 20000) }
        pcm.flip()
        analyzer.append(
            buffer = pcm,
            timeUs = 0
        )
        val analysis = analyzer.finish()
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 0,
                    endMs = 31
                )
            ),
            analysis.silence(
                thresholdDb = -40,
                minimumMs = 20,
                paddingMs = 0
            )
        )
        assertEquals(
            0f,
            analysis.sample(
                positionMs = 31,
                index = WAVE_POINTS - 1,
                waveform = true,
                smoothing = 0
            )
        )
    }

    @Test
    fun longFilesKeepTheFinalSampleAfterReducingAnalysisResolution() {
        val durationMs = 86_400_000L
        val analyzer = AudioAnalyzer(
            durationMs = durationMs,
            visualize = true
        )
        analyzer.configure(
            sampleRate = 48000,
            channelCount = 1
        )
        val pcm = ByteBuffer.allocate(96).order(ByteOrder.nativeOrder())
        repeat(48) { pcm.putShort(20000) }
        pcm.flip()
        analyzer.append(
            buffer = pcm,
            timeUs = (durationMs - 1) * 1000
        )
        val analysis = analyzer.finish()
        assertTrue(
            analysis.peak(
                start = 0.99f,
                end = 1f
            ) > 0.9f
        )
        assertTrue(
            analysis.sample(
                positionMs = durationMs,
                index = WAVE_POINTS - 1,
                waveform = true,
                smoothing = 0
            ) > 0.5f
        )
    }

    @Test
    fun independentStereoTonesDoNotCreateExtraFrequencies() {
        fun spectrum(vararg periods: Int): List<Float> {
            val analyzer = AudioAnalyzer(
                durationMs = 32,
                visualize = true
            )
            analyzer.configure(
                sampleRate = 32000,
                channelCount = periods.size
            )
            val pcm = ByteBuffer.allocate(1024 * periods.size * Short.SIZE_BYTES)
                .order(ByteOrder.nativeOrder())
            repeat(1024) { frame ->
                periods.forEach { period ->
                    pcm.putShort((sin(2 * PI * frame / period) * 16000).toInt().toShort())
                }
            }
            pcm.flip()
            analyzer.append(
                buffer = pcm,
                timeUs = 0
            )
            val audio = analyzer.finish()
            return List(BANDS) {
                audio.sample(
                    positionMs = 16,
                    index = it,
                    waveform = false,
                    smoothing = 0
                )
            }
        }

        val left = spectrum(64)
        val right = spectrum(8)
        val stereo = spectrum(64, 8)
        assertTrue(stereo.count { it > 0.85f } >= 2)
        stereo.forEachIndexed { band, level ->
            assertEquals("Band $band", maxOf(left[band], right[band]), level, 1f / 127)
        }
    }

    @Test
    fun oppositePhaseStereoHasWaveformAndFrequencyPeaksAtTheRightTimes() {
        val analysis = analyze(
            visualize = true,
            sample = {
                when {
                    it < 16000 -> (sin(2 * PI * it / 64) * 16000).toInt()
                    it < 32000 -> (sin(2 * PI * it / 8) * 16000).toInt()
                    else -> 0
                }
            }
        )

        fun spectrum(timeMs: Long) = List(BANDS) {
            analysis.sample(
                positionMs = timeMs,
                index = it,
                waveform = false,
                smoothing = 0
            )
        }

        val low = spectrum(300)
        val high = spectrum(800)
        assertTrue(low.indexOf(low.max()) < high.indexOf(high.max()))
        assertTrue(low.max() > 0.85f)
        assertTrue(high.max() > 0.85f)
        assertEquals(0f, spectrum(1500).max())
        assertEquals(0f, spectrum(2000).max())
        val waveform = List(WAVE_POINTS) {
            analysis.sample(
                positionMs = 128,
                index = it,
                waveform = true,
                smoothing = 0
            )
        }
        assertTrue(waveform.min() < -0.45f)
        assertTrue(waveform.max() > 0.45f)
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 1000,
                    endMs = 2000
                )
            ),
            analysis.silence(
                thresholdDb = -40,
                minimumMs = 100,
                paddingMs = 0
            )
        )
    }

    @Test
    fun motionPhotoKeepsThePhotoContainerWhenExtractingButCreatesJpeg() {
        val motion = MotionPhotoInfo(
            photoStart = 0,
            photoSize = 500,
            videoStart = 500,
            videoSize = 1000,
            heic = true
        )
        val source = VideoInfo(
            width = 320,
            height = 240,
            durationMs = 2000,
            motionPhoto = motion
        )
        val photo = VideoParams.MotionPhoto(VideoParams.MotionPhoto.Part.Photo)
        val still = photo.output(
            imageFormat = ImageFormat.Jpg,
            info = source
        )
        assertEquals("heic", still.extension)
        assertEquals(MimeType.Heic, still.mime)
        val video = photo.copy(part = VideoParams.MotionPhoto.Part.Video)
        assertEquals(
            "mp4",
            video.output(
                imageFormat = ImageFormat.Jpg,
                info = source
            ).extension
        )
        val created = VideoParams.MotionPhotoCreator().output(
            imageFormat = ImageFormat.Jpg,
            info = source
        )
        assertEquals("jpg", created.extension)
        assertEquals(MimeType.Jpeg, created.mime)
    }

    private fun analyze(visualize: Boolean = false, sample: (Int) -> Int): AudioAnalysis {
        val analyzer = AudioAnalyzer(
            durationMs = 2000,
            visualize = visualize
        )
        analyzer.configure(
            sampleRate = 32000,
            channelCount = 2
        )
        val buffer = ByteBuffer.allocate(4000).order(ByteOrder.nativeOrder())
        repeat(64) { chunk ->
            buffer.clear()
            repeat(1000) {
                val value = sample(chunk * 1000 + it)
                buffer.putShort(value.toShort())
                buffer.putShort((-value).toShort())
            }
            buffer.flip()
            analyzer.append(
                buffer = buffer,
                timeUs = chunk * 31250L
            )
        }
        return analyzer.finish()
    }
}