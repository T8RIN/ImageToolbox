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

package com.t8rin.imagetoolbox.feature.ai_tools.data

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TensorSize
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TileArea
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.readTile
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.toModelInput
import com.t8rin.neural_tools.LiteRtSession
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import javax.inject.Inject
import kotlin.math.roundToInt

internal class DocShadowProcessor @Inject constructor() {

    suspend fun process(source: Bitmap, session: LiteRtSession): Bitmap = coroutineScope {
        val ratio = minOf(1f, 1024f / maxOf(source.width, source.height))
        val width = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val height = (source.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = source.scale(width, height)
        val inputWidth = (width + 127) / 128 * 128
        val inputHeight = (height + 127) / 128 * 128
        val size = TensorSize(inputWidth, inputHeight)
        val pixels = IntArray(size.pixelCount)
        scaled.readTile(TileArea(0, 0, width, height), size, pixels)
        if (scaled !== source) scaled.recycle()
        val input = pixels.toModelInput(size, channels = 3, interleaved = true)
        val values = session.run(input, intArrayOf(1, inputHeight, inputWidth, 3))
        ensureActive()
        fun gain(index: Int) = (values[index] / input[index].coerceAtLeast(0.03f)).coerceIn(0f, 8f)

        if (ratio == 1f) {
            for (y in 0 until height) {
                ensureActive()
                for (x in 0 until width) {
                    val index = y * inputWidth + x
                    val offset = index * 3
                    pixels[index] = applyGains(
                        pixels[index], gain(offset), gain(offset + 1), gain(offset + 2)
                    )
                }
            }
            return@coroutineScope source.copy(Bitmap.Config.ARGB_8888, true).apply {
                setPixels(pixels, 0, inputWidth, 0, 0, width, height)
            }
        }

        for (index in values.indices) values[index] = gain(index)

        val left = IntArray(source.width)
        val right = IntArray(source.width)
        val mix = FloatArray(source.width)
        for (x in left.indices) {
            val position = ((x + 0.5f) * width / source.width - 0.5f).coerceIn(0f, width - 1f)
            val column = position.toInt()
            left[x] = column * 3
            right[x] = minOf(column + 1, width - 1) * 3
            mix[x] = position - column
        }

        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val row = IntArray(source.width)
        try {
            for (y in 0 until source.height) {
                ensureActive()
                val position =
                    ((y + 0.5f) * height / source.height - 0.5f).coerceIn(0f, height - 1f)
                val top = position.toInt()
                val first = top * inputWidth * 3
                val second = minOf(top + 1, height - 1) * inputWidth * 3
                val ty = position - top
                source.getPixels(row, 0, row.size, 0, y, row.size, 1)
                for (x in row.indices) {
                    val tx = mix[x]
                    fun sample(channel: Int): Float {
                        val a = left[x] + channel
                        val b = right[x] + channel
                        return (values[first + a] * (1 - tx) + values[first + b] * tx) * (1 - ty) +
                                (values[second + a] * (1 - tx) + values[second + b] * tx) * ty
                    }
                    row[x] = applyGains(row[x], sample(0), sample(1), sample(2))
                }
                result.setPixels(row, 0, row.size, 0, y, row.size, 1)
            }
            result
        } catch (error: Throwable) {
            result.recycle()
            throw error
        }
    }

    private fun applyGains(color: Int, red: Float, green: Float, blue: Float) = Color.argb(
        Color.alpha(color),
        (Color.red(color) * red).roundToInt().coerceIn(0, 255),
        (Color.green(color) * green).roundToInt().coerceIn(0, 255),
        (Color.blue(color) * blue).roundToInt().coerceIn(0, 255)
    )
}