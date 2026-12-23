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

import android.graphics.Bitmap
import android.graphics.Color
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TensorSize
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TileArea
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.AiExtensions.MODEL_ALIGNMENT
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

internal fun Bitmap.readTile(
    area: TileArea,
    size: TensorSize,
    pixels: IntArray,
    reflectEdges: Boolean = false
) {
    getPixels(pixels, 0, size.width, area.x, area.y, area.width, area.height)
    if (size.width == area.width && size.height == area.height) return

    if (reflectEdges) {
        // SCUNet reflects the edge of the aligned input up to a multiple of 64.
        fun reflect(index: Int, length: Int): Int {
            val period = 2 * (length.roundedUpTo(MODEL_ALIGNMENT) - 1)
            val offset = index % period
            return minOf(offset, period - offset, length - 1)
        }

        for (x in area.width until size.width) {
            val from = reflect(x, area.width)
            for (y in 0 until area.height) {
                val row = y * size.width
                pixels[row + x] = pixels[row + from]
            }
        }
        for (y in area.height until size.height) {
            val row = reflect(y, area.height) * size.width
            pixels.copyInto(pixels, y * size.width, row, row + size.width)
        }
        return
    }

    if (size.width > area.width) {
        for (y in 0 until area.height) {
            val end = y * size.width + area.width
            pixels.fill(pixels[end - 1], end, (y + 1) * size.width)
        }
    }
    if (size.height > area.height) {
        val end = area.height * size.width
        for (y in area.height until size.height) {
            pixels.copyInto(pixels, y * size.width, end - size.width, end)
        }
    }
}

private val normalized = FloatArray(256) { it / 255f }

internal suspend fun IntArray.toModelInput(
    size: TensorSize,
    channels: Int,
    interleaved: Boolean,
    output: FloatArray = FloatArray(size.pixelCount * channels)
): FloatArray {
    val context = currentCoroutineContext()
    val plane = size.pixelCount
    var position = 0
    for (y in 0 until size.height) {
        context.ensureActive()
        val start = y * size.width
        val end = start + size.width
        when {
            channels == 1 -> for (index in start until end) {
                val color = this[index]
                val gray = (Color.red(color) + Color.green(color) + Color.blue(color)) / 3
                output[index] = normalized[gray]
            }

            interleaved -> for (index in start until end) {
                val color = this[index]
                output[position++] = normalized[Color.red(color)]
                output[position++] = normalized[Color.green(color)]
                output[position++] = normalized[Color.blue(color)]
            }

            else -> for (index in start until end) {
                val color = this[index]
                output[index] = normalized[Color.red(color)]
                output[plane + index] = normalized[Color.green(color)]
                output[plane * 2 + index] = normalized[Color.blue(color)]
            }
        }
    }
    return output
}