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
        val analysis = analyze {
            when (it / 32) {
                in 300..599, in 1200..1599 -> 5000
                else -> 100
            }
        }
        val cuts = analysis.silence(-40, 300, 50)
        assertEquals(
            listOf(VideoRange(0, 250), VideoRange(650, 1150), VideoRange(1650, 2000)),
            cuts
        )
        assertEquals(listOf(VideoRange(250, 650), VideoRange(1150, 1650)), cuts.gaps(2000))
        assertEquals(listOf(VideoRange(650, 1150)), analysis.silence(-40, 500, 50))
        assertTrue(analysis.silence(-60, 100, 0).isEmpty())
        assertTrue(analysis.silence(-40, 500, 300).isEmpty())
    }

    @Test
    fun silenceBatchSkipsUnchangedAndFullySilentTracks() {
        val settings = VideoParams.Silence(paddingMs = 0)
        assertFalse(settings.previewReady)
        val items = listOf(
            analyze { if (it < 16000) 0 else 5000 },
            analyze { 5000 },
            analyze { 0 },
            analyze { if (it < 32000) 5000 else 0 }
        ).map { settings.copy(analysis = it) }
        assertTrue(items.all { it.previewReady })
        assertEquals(
            listOf(listOf(VideoRange(500)), listOf(VideoRange(0, 1000))),
            items.filter { it.canCut }.map { it.ranges(2000) }
        )
        assertFalse(items.first().copy(minimumMs = 600).canCut)
        assertTrue(items.last().copy(minimumMs = 600).canCut)
    }

    @Test
    fun silentAudioDoesNotProduceAZeroDurationExport() {
        val analysis = analyze { 0 }
        val params = VideoParams.Silence(analysis = analysis)
        assertEquals(2000L, params.removedMs)
        assertTrue(params.cuts.gaps(2000L).isEmpty())
        assertEquals(0f, analysis.peak(0f, 1f))
    }

    @Test
    fun negativePrerollDoesNotShiftTheFirstAudibleWindow() {
        val analyzer = AudioAnalyzer(durationMs = 100, visualize = true)
        analyzer.configure(sampleRate = 1000, channelCount = 1)
        val pcm = ByteBuffer.allocate(240).order(ByteOrder.nativeOrder())
        repeat(120) { pcm.putShort(if (it < 20 || it >= 100) 20000 else 0) }
        pcm.flip()
        analyzer.append(pcm, -20000)
        assertEquals(listOf(VideoRange(0, 80)), analyzer.finish().silence(-40, 50, 0))
    }

    @Test
    fun lastPcmBufferIsClippedBeforeBothLevelAndSpectrumWindows() {
        val analyzer = AudioAnalyzer(durationMs = 31, visualize = true)
        analyzer.configure(sampleRate = 1000, channelCount = 1)
        val pcm = ByteBuffer.allocate(96).order(ByteOrder.nativeOrder())
        repeat(48) { pcm.putShort(if (it < 31) 0 else 20000) }
        pcm.flip()
        analyzer.append(pcm, 0)
        val analysis = analyzer.finish()
        assertEquals(listOf(VideoRange(0, 31)), analysis.silence(-40, 20, 0))
        assertEquals(0f, analysis.sample(31, WAVE_POINTS - 1, waveform = true, smoothing = 0))
    }

    @Test
    fun longFilesKeepTheFinalSampleAfterReducingAnalysisResolution() {
        val durationMs = 86_400_000L
        val analyzer = AudioAnalyzer(durationMs, visualize = true)
        analyzer.configure(sampleRate = 48000, channelCount = 1)
        val pcm = ByteBuffer.allocate(96).order(ByteOrder.nativeOrder())
        repeat(48) { pcm.putShort(20000) }
        pcm.flip()
        analyzer.append(pcm, (durationMs - 1) * 1000)
        val analysis = analyzer.finish()
        assertTrue(analysis.peak(0.99f, 1f) > 0.9f)
        assertTrue(analysis.sample(durationMs, WAVE_POINTS - 1, waveform = true, smoothing = 0) > 0.5f)
    }

    @Test
    fun oppositePhaseStereoHasWaveformAndFrequencyPeaksAtTheRightTimes() {
        val analysis = analyze(visualize = true) {
            when {
                it < 16000 -> (sin(2 * PI * it / 64) * 16000).toInt()
                it < 32000 -> (sin(2 * PI * it / 8) * 16000).toInt()
                else -> 0
            }
        }

        fun spectrum(timeMs: Long) = List(BANDS) {
            analysis.sample(timeMs, it, waveform = false, smoothing = 0)
        }

        val low = spectrum(300)
        val high = spectrum(800)
        assertTrue(low.indexOf(low.max()) < high.indexOf(high.max()))
        assertTrue(low.max() > 0.85f)
        assertTrue(high.max() > 0.85f)
        assertEquals(0f, spectrum(1500).max())
        assertEquals(0f, spectrum(2000).max())
        val waveform = List(WAVE_POINTS) {
            analysis.sample(128, it, waveform = true, smoothing = 0)
        }
        assertTrue(waveform.min() < -0.45f)
        assertTrue(waveform.max() > 0.45f)
        assertEquals(listOf(VideoRange(1000, 2000)), analysis.silence(-40, 100, 0))
    }

    @Test
    fun motionPhotoKeepsThePhotoContainerWhenExtractingButCreatesJpeg() {
        val motion = MotionPhotoInfo(0, 500, 500, 1000, heic = true)
        val source = VideoInfo(320, 240, 2000, motionPhoto = motion)
        val photo = VideoParams.MotionPhoto(VideoParams.MotionPhoto.Part.Photo)
        val still = photo.output(ImageFormat.Jpg, source)
        assertEquals("heic", still.extension)
        assertEquals(MimeType.Heic, still.mime)
        val video = photo.copy(part = VideoParams.MotionPhoto.Part.Video)
        assertEquals("mp4", video.output(ImageFormat.Jpg, source).extension)
        val created = VideoParams.MotionPhotoCreator().output(ImageFormat.Jpg, source)
        assertEquals("jpg", created.extension)
        assertEquals(MimeType.Jpeg, created.mime)
    }

    private fun analyze(visualize: Boolean = false, sample: (Int) -> Int): AudioAnalysis {
        val analyzer = AudioAnalyzer(durationMs = 2000, visualize = visualize)
        analyzer.configure(sampleRate = 32000, channelCount = 2)
        val buffer = ByteBuffer.allocate(4000).order(ByteOrder.nativeOrder())
        repeat(64) { chunk ->
            buffer.clear()
            repeat(1000) {
                val value = sample(chunk * 1000 + it)
                buffer.putShort(value.toShort())
                buffer.putShort((-value).toShort())
            }
            buffer.flip()
            analyzer.append(buffer, chunk * 31250L)
        }
        return analyzer.finish()
    }
}
