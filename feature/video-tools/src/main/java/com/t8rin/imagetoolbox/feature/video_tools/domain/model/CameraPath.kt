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

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class CameraPath internal constructor(
    internal val samples: List<Sample>
) {
    internal data class Sample(
        val timeUs: Long,
        val x: Float,
        val y: Float,
        val angle: Float,
        val scene: Int
    )

    internal suspend fun smooth(windowMs: Int, aspect: Float): CameraPath {
        val radius = windowMs * 500L
        val context = currentCoroutineContext()
        var start = 0
        val result = samples.map { point ->
            context.ensureActive()
            while (samples[start].scene != point.scene ||
                samples[start].timeUs < point.timeUs - radius
            ) {
                start++
            }

            var weight = 0.0
            var time = 0.0
            var timeSquared = 0.0
            var x = 0.0
            var y = 0.0
            var angle = 0.0
            var xTime = 0.0
            var yTime = 0.0
            var angleTime = 0.0
            for (index in start until samples.size) {
                val sample = samples[index]
                if (sample.scene != point.scene || sample.timeUs > point.timeUs + radius) break
                val t = (sample.timeUs - point.timeUs).toDouble() / radius
                val w = 1 - t * t
                val dx = (sample.x - point.x) * w
                val dy = (sample.y - point.y) * w
                val rotation = (sample.angle - point.angle) * w
                weight += w
                time += t * w
                timeSquared += t * t * w
                x += dx
                y += dy
                angle += rotation
                xTime += dx * t
                yTime += dy * t
                angleTime += rotation * t
            }
            val determinant = weight * timeSquared - time * time
            if (determinant == 0.0) return@map point.copy(
                x = 0f,
                y = 0f,
                angle = 0f
            )
            val dx = (x * timeSquared - xTime * time) / determinant
            val dy = (y * timeSquared - yTime * time) / determinant
            val c = cos(point.angle)
            val s = sin(point.angle)
            point.copy(
                x = (c * dx - s * dy / aspect).toFloat(),
                y = (c * dy + s * dx * aspect).toFloat(),
                angle = ((angle * timeSquared - angleTime * time) / determinant).toFloat()
            )
        }
        return CameraPath(result)
    }

    internal fun at(timeUs: Long): Sample {
        val index = samples.binarySearchBy(timeUs) { it.timeUs }
        if (index >= 0) return samples[index]
        val right = -index - 1
        if (right == 0) return samples.first()
        val before = samples[right - 1]
        val after = samples.getOrNull(right) ?: return before
        if (before.scene != after.scene) return before
        val fraction = (timeUs - before.timeUs).toFloat() / (after.timeUs - before.timeUs)
        return before.copy(
            timeUs = timeUs,
            x = before.x + (after.x - before.x) * fraction,
            y = before.y + (after.y - before.y) * fraction,
            angle = before.angle + (after.angle - before.angle) * fraction
        )
    }

    internal fun cropScale(aspect: Float): Float {
        var scale = 1f
        for (sample in samples) {
            val rotation = abs(sample.angle)
            scale = maxOf(
                scale,
                (1 + rotation / aspect) / (1 - 2 * abs(sample.x)).coerceAtLeast(0f),
                (1 + rotation * aspect) / (1 - 2 * abs(sample.y)).coerceAtLeast(0f)
            )
            if (scale >= 1.5f) return 1.5f
        }
        return scale
    }
}