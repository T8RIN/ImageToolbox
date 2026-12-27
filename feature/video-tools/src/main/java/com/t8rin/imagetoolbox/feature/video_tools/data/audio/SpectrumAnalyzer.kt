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

import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.BANDS
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.WAVE_POINTS
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

internal class SpectrumAnalyzer(channelCount: Int) {

    private val samples = Array(channelCount) { FloatArray(SIZE) }
    private val real = FloatArray(SIZE)
    private val imaginary = FloatArray(SIZE)
    private var cursor = 0

    fun append(channel: Int, sample: Float) {
        samples[channel][cursor] = sample
        if (channel == samples.lastIndex) cursor = (cursor + 1) and (SIZE - 1)
    }

    fun reset() = samples.forEach { it.fill(0f) }

    fun write(spectrum: ByteArray, waveform: ByteArray, frame: Int) {
        val step = SIZE / WAVE_POINTS
        for (channel in samples.indices step 2) {
            val left = samples[channel]
            val right = samples.getOrNull(channel + 1)
            var peak = 0f
            for (index in left.indices) {
                val position = (cursor + index) and (SIZE - 1)
                val a = left[position]
                val b = right?.get(position) ?: 0f
                real[reversed[index]] = a * window[index]
                imaginary[reversed[index]] = b * window[index]
                if (abs(a) > abs(peak)) peak = a
                if (abs(b) > abs(peak)) peak = b
                if ((index + 1) % step == 0) {
                    val offset = frame * WAVE_POINTS + index / step
                    val value = (peak * 127).roundToInt()
                    if (abs(value) > abs(waveform[offset].toInt())) waveform[offset] =
                        value.toByte()
                    peak = 0f
                }
            }

            transform()
            for (band in 0 until BANDS) {
                var power = 0f
                for (bin in bins[band] until bins[band + 1]) {
                    val a = real[bin] + real[SIZE - bin]
                    val b = imaginary[bin] - imaginary[SIZE - bin]
                    val c = imaginary[bin] + imaginary[SIZE - bin]
                    val d = real[bin] - real[SIZE - bin]
                    power = maxOf(power, a * a + b * b, c * c + d * d)
                }
                val normalized = power * 4f / (SIZE * SIZE)
                val level = if (normalized > 0f) 1 + log10(normalized) / 6f else 0f
                val value = (level.coerceIn(0f, 1f) * 127).roundToInt().toByte()
                val offset = frame * BANDS + band
                spectrum[offset] = maxOf(spectrum[offset], value)
            }
        }
    }

    private fun transform() {
        var half = 1
        while (half < SIZE) {
            val stride = SIZE / (2 * half)
            for (start in real.indices step (2 * half)) {
                for (j in 0 until half) {
                    val left = start + j
                    val right = left + half
                    val c = cosine[j * stride]
                    val s = sine[j * stride]
                    val x = real[right] * c - imaginary[right] * s
                    val y = real[right] * s + imaginary[right] * c
                    real[right] = real[left] - x
                    imaginary[right] = imaginary[left] - y
                    real[left] += x
                    imaginary[left] += y
                }
            }
            half *= 2
        }
    }

    private companion object {
        const val SIZE = 1024
        val reversed = IntArray(SIZE) { Integer.reverse(it) ushr (32 - SIZE.countTrailingZeroBits()) }
        val window = FloatArray(SIZE) { (0.5 - 0.5 * cos(2 * PI * it / (SIZE - 1))).toFloat() }
        val cosine = FloatArray(SIZE / 2) { cos(-2 * PI * it / SIZE).toFloat() }
        val sine = FloatArray(SIZE / 2) { sin(-2 * PI * it / SIZE).toFloat() }
        val bins = IntArray(BANDS + 1) {
            val t = it.toFloat() / BANDS
            1 + it + (t * t * t * (SIZE / 2 - BANDS - 1)).roundToInt()
        }
    }
}