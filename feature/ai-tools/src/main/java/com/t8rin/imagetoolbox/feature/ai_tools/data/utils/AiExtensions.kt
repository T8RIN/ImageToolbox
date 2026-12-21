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

package com.t8rin.imagetoolbox.feature.ai_tools.data.utils

import android.graphics.Color
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TensorSize
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.AiExtensions.OPAQUE
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt

internal object AiExtensions {
    const val LOG_TAG = "AiProcessor"
    const val MODEL_ALIGNMENT = 8
    const val OPAQUE = 255
}

internal fun Int.roundedUpTo(block: Int): Int = ((this + block - 1) / block) * block

internal fun clamp255(value: Float): Int = value.toInt().coerceIn(0, OPAQUE)

internal fun smoothStep(
    position: Int,
    length: Int
): Float {
    val x = (position.toFloat() / (length - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

internal fun mixColors(
    from: Int,
    to: Int,
    amount: Float
): Int {
    val keep = 1f - amount
    return Color.argb(
        (keep * Color.alpha(from) + amount * Color.alpha(to)).roundToInt(),
        (keep * Color.red(from) + amount * Color.red(to)).toInt(),
        (keep * Color.green(from) + amount * Color.green(to)).toInt(),
        (keep * Color.blue(from) + amount * Color.blue(to)).toInt()
    )
}

internal suspend fun IntArray.toModelInput(
    size: TensorSize,
    channels: Int,
    interleaved: Boolean,
    output: FloatArray = FloatArray(size.pixelCount * channels)
): FloatArray {
    val context = currentCoroutineContext()
    val plane = size.pixelCount
    for (y in 0 until size.height) {
        context.ensureActive()
        val start = y * size.width
        for (index in start until start + size.width) {
            val color = this[index]
            if (channels == 1) {
                output[index] = (
                        Color.red(color) + Color.green(color) + Color.blue(color)
                        ) / 3 / 255f
            } else if (interleaved) {
                output[index * 3] = Color.red(color) / 255f
                output[index * 3 + 1] = Color.green(color) / 255f
                output[index * 3 + 2] = Color.blue(color) / 255f
            } else {
                output[index] = Color.red(color) / 255f
                output[plane + index] = Color.green(color) / 255f
                output[plane * 2 + index] = Color.blue(color) / 255f
            }
        }
    }
    return output
}