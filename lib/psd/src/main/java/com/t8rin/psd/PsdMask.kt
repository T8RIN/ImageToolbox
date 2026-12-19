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

package com.t8rin.psd

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.roundToInt

internal class PsdMask(bitmap: Bitmap, val padding: Int) {
    val width = bitmap.width + 2 * padding
    val height = bitmap.height + 2 * padding
    val alpha = ByteArray(width * height)

    init {
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            if (Thread.interrupted()) throw InterruptedException()
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            val start = (y + padding) * width + padding
            for (x in row.indices) alpha[start + x] = Color.alpha(row[x]).toByte()
        }
    }

    fun sample(values: ByteArray, x: Int, y: Int): Int =
        if (x in 0 until width && y in 0 until height) values[y * width + x].toInt() and 255 else 0

    // Two chamfer passes approximate Euclidean distance in thirds of a pixel.
    fun distance(inside: Boolean): ShortArray {
        val distances = ShortArray(alpha.size) { i ->
            if ((alpha[i].toInt() != 0) == inside) 30000 else 0
        }

        fun pass(step: Int, rows: IntProgression, columns: IntProgression) {
            for (y in rows) {
                if (Thread.interrupted()) throw InterruptedException()
                for (x in columns) {
                    val i = y * width + x
                    var d = distances[i].toInt()
                    if (d == 0) continue
                    if (x != columns.first) d = minOf(d, distances[i - step] + 3)
                    if (y != rows.first) {
                        val previous = i - step * width
                        d = minOf(d, distances[previous] + 3)
                        if (x != 0) d = minOf(d, distances[previous - 1] + 4)
                        if (x != width - 1) d = minOf(d, distances[previous + 1] + 4)
                    }
                    distances[i] = d.toShort()
                }
            }
        }
        pass(1, 0 until height, 0 until width)
        pass(-1, height - 1 downTo 0, width - 1 downTo 0)
        return distances
    }

    fun blurred(size: Double, spread: Double = 0.0, inset: Boolean = false): ByteArray {
        val expand = (size * spread).roundToInt()
        val values = if (expand > 0) {
            val distances = distance(inset)
            ByteArray(alpha.size) { i ->
                if ((distances[i] <= expand * 3) != inset) -1 else 0
            }
        } else alpha.copyOf()
        val radius = ((size - expand) * 0.45).roundToInt()
        return values.blur(width, height, radius, 3)
    }
}

internal fun ByteArray.blur(width: Int, height: Int, radius: Int, passes: Int): ByteArray {
    val values = this
    if (radius <= 0) return values
    val temp = ByteArray(values.size)

    // Three separable box filters approximate a Gaussian with constant work per pixel.
    fun filter(src: ByteArray, dst: ByteArray, count: Int, length: Int, step: Int) {
        val divisor = 2 * radius + 1
        for (line in 0 until count) {
            if (Thread.interrupted()) throw InterruptedException()
            val start = if (step == 1) line * length else line
            var sum = 0
            for (x in 0..minOf(radius, length - 1)) sum += src[start + x * step].toInt() and 255
            for (x in 0 until length) {
                val index = start + x * step
                dst[index] = ((sum + radius) / divisor).toByte()
                if (x >= radius) sum -= src[index - radius * step].toInt() and 255
                if (x + radius + 1 < length) sum += src[index + (radius + 1) * step].toInt() and 255
            }
        }
    }
    repeat(passes) {
        filter(values, temp, height, width, 1)
        filter(temp, values, width, height, width)
    }
    return values
}