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

package com.t8rin.neural_tools.scans

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.toRgbInput

object UvDocUnwarper {

    private const val TAG = "UvDocUnwarper"
    private const val INPUT_WIDTH = 496
    private const val INPUT_HEIGHT = 720
    private const val GRID_WIDTH = 31
    private const val GRID_HEIGHT = 45

    fun unwarp(
        image: Bitmap,
        session: LiteRtSession
    ): Bitmap? = runCatching {
        val inputImage = image.scale(INPUT_WIDTH, INPUT_HEIGHT)
        val output = try {
            session.run(inputImage.toRgbInput())
        } finally {
            if (inputImage !== image) inputImage.recycle()
        }
        check(output.size == GRID_WIDTH * GRID_HEIGHT * 2)

        applyGrid(image, output)
    }.onFailure {
        it.makeLog(TAG)
    }.getOrNull()

    private fun applyGrid(
        source: Bitmap,
        grid: FloatArray
    ): Bitmap {
        val width = source.width
        val height = source.height
        val sourcePixels = IntArray(width * height)
        val resultPixels = IntArray(width * height)
        source.getPixels(sourcePixels, 0, width, 0, 0, width, height)

        val columns = FloatArray(width) { x ->
            if (width > 1) x.toFloat() / (width - 1) * (GRID_WIDTH - 1) else 0f
        }
        for (y in 0 until height) {
            val row = if (height > 1) y.toFloat() / (height - 1) * (GRID_HEIGHT - 1) else 0f
            val top = row.toInt()
            val bottom = minOf(top + 1, GRID_HEIGHT - 1)
            val ty = row - top
            val first = top * GRID_WIDTH * 2
            val second = bottom * GRID_WIDTH * 2

            for (x in columns.indices) {
                val column = columns[x]
                val left = column.toInt()
                val right = minOf(left + 1, GRID_WIDTH - 1)
                val tx = column - left

                fun sample(channel: Int): Float {
                    val a = left * 2 + channel
                    val b = right * 2 + channel
                    val upper = grid[first + a] * (1f - tx) + grid[first + b] * tx
                    val lower = grid[second + a] * (1f - tx) + grid[second + b] * tx
                    return upper * (1f - ty) + lower * ty
                }

                resultPixels[y * width + x] = sampleSourcePixel(
                    pixels = sourcePixels,
                    width = width,
                    height = height,
                    x = (sample(0) + 1f) * 0.5f * (width - 1),
                    y = (sample(1) + 1f) * 0.5f * (height - 1)
                )
            }
        }

        return Bitmap.createBitmap(
            resultPixels,
            width,
            height,
            Bitmap.Config.ARGB_8888
        )
    }

    private fun sampleSourcePixel(
        pixels: IntArray,
        width: Int,
        height: Int,
        x: Float,
        y: Float
    ): Int {
        val safeX = x.coerceIn(0f, (width - 1).toFloat())
        val safeY = y.coerceIn(0f, (height - 1).toFloat())
        val x0 = safeX.toInt()
        val y0 = safeY.toInt()
        val x1 = (x0 + 1).coerceAtMost(width - 1)
        val y1 = (y0 + 1).coerceAtMost(height - 1)
        val tx = safeX - x0
        val ty = safeY - y0

        val topLeft = pixels[y0 * width + x0]
        val topRight = pixels[y0 * width + x1]
        val bottomLeft = pixels[y1 * width + x0]
        val bottomRight = pixels[y1 * width + x1]

        return Color.argb(
            bilinearChannel(topLeft, topRight, bottomLeft, bottomRight, tx, ty, Color::alpha),
            bilinearChannel(topLeft, topRight, bottomLeft, bottomRight, tx, ty, Color::red),
            bilinearChannel(topLeft, topRight, bottomLeft, bottomRight, tx, ty, Color::green),
            bilinearChannel(topLeft, topRight, bottomLeft, bottomRight, tx, ty, Color::blue)
        )
    }

    private inline fun bilinearChannel(
        topLeft: Int,
        topRight: Int,
        bottomLeft: Int,
        bottomRight: Int,
        tx: Float,
        ty: Float,
        channel: (Int) -> Int
    ): Int {
        val top = channel(topLeft) * (1f - tx) + channel(topRight) * tx
        val bottom = channel(bottomLeft) * (1f - tx) + channel(bottomRight) * tx
        return (top * (1f - ty) + bottom * ty).toInt().coerceIn(0, 255)
    }
}