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

package com.t8rin.imagetoolbox.feature.video_tools.data.audio

import android.net.Uri
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.BANDS
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.WAVE_POINTS
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

internal suspend fun Uri.analyzeAudio(
    durationMs: Long,
    track: Int,
    visualize: Boolean,
    onProgress: (Float) -> Unit
): AudioAnalysis {
    val analyzer = AudioAnalyzer(durationMs, visualize)
    var progress = -1
    decodePcm(
        input = this,
        track = track,
        endUs = durationMs * 1000,
        onFormat = analyzer::configure,
        onBuffer = { buffer, timeUs ->
            analyzer.append(buffer, timeUs)
            val percent = (timeUs / (durationMs * 10L)).toInt().coerceIn(0, 100)
            if (progress != percent) {
                progress = percent
                onProgress(percent / 100f)
            }
        }
    )
    require(analyzer.hasSamples) { getString(R.string.video_no_audio) }
    return analyzer.finish()
}

internal class AudioAnalyzer(
    private val durationMs: Long,
    visualize: Boolean
) {

    private val stepMs = maxOf(10L, (durationMs + 999_999) / 1_000_000)
    private val levels = ByteArray(((durationMs - 1) / stepMs + 1).toInt()) { -96 }
    private val frameMs = maxOf(16L, (durationMs + 65_535) / 65_536)
    private val frames = if (visualize) ((durationMs - 1) / frameMs + 1).toInt() else 0
    private val spectrum = ByteArray(frames * BANDS)
    private val waveform = ByteArray(frames * WAVE_POINTS)
    private val fft = if (visualize) SpectrumAnalyzer() else null
    private var rate = 0
    private var channels = 0
    private var index = -1
    private var frame = -1
    private var sum = 0.0
    private var count = 0

    val hasSamples: Boolean get() = index >= 0

    fun configure(sampleRate: Int, channelCount: Int) {
        require(sampleRate > 0 && channelCount > 0)
        rate = sampleRate
        channels = channelCount
    }

    fun append(buffer: ByteBuffer, timeUs: Long) {
        val samples = buffer.asShortBuffer()
        val end = durationMs * rate
        var time = timeUs * rate / 1000
        while (time < end && samples.remaining() >= channels) {
            if (time < 0) {
                samples.position(samples.position() + channels)
                time += 1000
                continue
            }
            val window = (time / (rate * stepMs)).toInt()
            if (index != window) {
                saveLevel()
                index = window
            }
            var loudest = 0
            repeat(channels) {
                val sample = samples.get().toInt()
                if (abs(sample) > abs(loudest)) loudest = sample
            }
            sum += loudest * loudest
            count++
            if (fft != null) {
                val current = (time / (rate * frameMs)).toInt()
                if (frame != current) {
                    saveFrame()
                    if (frame + 1 < current) fft.reset()
                    frame = current
                }
                fft.append(loudest / 32768f)
            }
            time += 1000
        }
    }

    private fun saveLevel() {
        if (count == 0) return
        val db = if (sum == 0.0) -96 else (10 * log10(sum / count / (32768.0 * 32768))).roundToInt()
        levels[index] = maxOf(levels[index], db.coerceAtLeast(-96).toByte())
        sum = 0.0
        count = 0
    }

    private fun saveFrame() {
        if (frame >= 0) fft?.write(spectrum, waveform, frame)
    }

    fun finish(): AudioAnalysis {
        saveLevel()
        saveFrame()
        return AudioAnalysis(durationMs, stepMs, levels, frameMs, spectrum, waveform)
    }
}