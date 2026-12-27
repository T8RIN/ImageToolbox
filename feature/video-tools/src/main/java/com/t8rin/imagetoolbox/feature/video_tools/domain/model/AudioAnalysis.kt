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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import kotlin.math.roundToInt

class AudioAnalysis internal constructor(
    internal val durationMs: Long,
    private val stepMs: Long,
    private val levels: ByteArray,
    private val frameMs: Long,
    private val spectrum: ByteArray,
    private val waveform: ByteArray
) {

    internal fun silence(thresholdDb: Int, minimumMs: Int, paddingMs: Int): List<VideoRange> =
        buildList {
            var start = -1L
            for (index in 0..levels.size) {
                val time = minOf(durationMs, index * stepMs)
                if (index < levels.size && levels[index] <= thresholdDb) {
                    if (start < 0) start = time
                } else if (start >= 0) {
                    val from = if (start == 0L) 0L else start + paddingMs
                    val end = if (time == durationMs) time else time - paddingMs
                    if (time - start >= minimumMs && end > from) add(
                        VideoRange(
                            startMs = from,
                            endMs = end
                        )
                    )
                    start = -1L
                }
            }
        }

    internal fun peak(start: Float, end: Float): Float {
        val from = (levels.size * start).toInt().coerceIn(levels.indices)
        val to = (levels.size * end).roundToInt().coerceIn(from + 1, levels.size)
        var db = -96
        for (index in from until to) db = maxOf(db, levels[index].toInt())
        return (1f + db / 60f).coerceAtLeast(0f)
    }

    internal fun sample(
        positionMs: Long,
        index: Int,
        waveform: Boolean,
        smoothing: Int
    ): Float {
        val values = if (waveform) this.waveform else spectrum
        val columns = if (waveform) WAVE_POINTS else BANDS
        val frame = (positionMs / frameMs).coerceIn(0, (values.size / columns - 1).toLong()).toInt()
        val next = minOf(frame + 1, values.size / columns - 1)
        val fraction = (positionMs % frameMs).toFloat() / frameMs
        val weight = smoothing / 100f
        var total = 0f
        var sum = 0f
        var factor = 1f
        for (offset in 0..minOf(frame, 4)) {
            val a = values[(frame - offset) * columns + index]
            val b = values[(next - offset) * columns + index]
            sum += (a + (b - a) * fraction) * factor
            total += factor
            if (waveform || weight == 0f) break
            factor *= weight
        }
        return sum / (total * 127f)
    }

    internal companion object {
        const val BANDS = 64
        const val WAVE_POINTS = 128
    }
}

internal fun visualizerInfo(durationMs: Long) = VideoInfo(
    width = 1280,
    height = 720,
    durationMs = durationMs
)