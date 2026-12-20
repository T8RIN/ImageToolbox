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
import android.graphics.Rect
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal class PsdMask(bitmap: Bitmap, val padding: Int, samples: Int = 1) {
    val width = bitmap.width / samples + 2 * padding
    val height = bitmap.height / samples + 2 * padding
    val alpha = ByteArray(width * height)

    init {
        val row = IntArray(bitmap.width * samples)
        for (y in 0 until bitmap.height / samples) {
            if (Thread.interrupted()) throw InterruptedException()
            bitmap.getPixels(row, 0, bitmap.width, 0, y * samples, bitmap.width, samples)
            val start = (y + padding) * width + padding
            if (samples == 1) {
                for (x in row.indices) alpha[start + x] = Color.alpha(row[x]).toByte()
            } else {
                val count = samples * samples
                for (x in 0 until bitmap.width / samples) {
                    var sum = 0
                    for (dy in 0 until samples) {
                        val offset = dy * bitmap.width + x * samples
                        for (dx in 0 until samples) sum += Color.alpha(row[offset + dx])
                    }
                    alpha[start + x] = ((sum + count / 2) / count).toByte()
                }
            }
        }
    }

    fun contentBounds(threshold: Int = 1): Rect {
        val bounds = Rect()
        val w = width - 2 * padding
        for (y in 0 until height - 2 * padding) {
            val start = (y + padding) * width + padding
            var left = 0
            while (left < w && (alpha[start + left].toInt() and 255) < threshold) left++
            if (left == w) continue
            var right = w
            while ((alpha[start + right - 1].toInt() and 255) < threshold) right--
            bounds.union(left, y, right, y + 1)
        }
        return bounds
    }

    fun sample(values: ByteArray, x: Int, y: Int): Int =
        if (x in 0 until width && y in 0 until height) values[y * width + x].toInt() and 255 else 0

    // A partial edge starts a fraction of a pixel further from the stroke.
    // Use the original three units per pixel for the hard mask used by glows.
    fun distance(inside: Boolean, threshold: Int = 1, precision: Int? = null): ShortArray {
        val unit = precision ?: 3
        val diagonal = (unit * sqrt(2.0)).roundToInt()
        val knight = (unit * sqrt(5.0)).roundToInt()
        val distances = ShortArray(alpha.size) { i ->
            val value = alpha[i].toInt() and 255
            val coverage = if (inside) 255 - value else value
            when {
                precision != null && coverage > 0 -> (((255 - coverage) * unit + 127) / 255).toShort()
                (value >= threshold) == inside -> 30000
                else -> 0
            }
        }

        fun pass(step: Int, rows: IntProgression, columns: IntProgression) {
            for (y in rows) {
                if (Thread.interrupted()) throw InterruptedException()
                for (x in columns) {
                    val i = y * width + x
                    var d = distances[i].toInt()
                    if (d == 0) continue
                    if (x != columns.first) d = minOf(d, distances[i - step] + unit)
                    if (y != rows.first) {
                        val previous = i - step * width
                        d = minOf(d, distances[previous] + unit)
                        if (x > 0) d = minOf(d, distances[previous - 1] + diagonal)
                        if (x + 1 < width) d = minOf(d, distances[previous + 1] + diagonal)
                        if (unit > 3 && d > knight) {
                            if (x >= 2) d = minOf(d, distances[previous - 2] + knight)
                            if (x + 2 < width) d = minOf(d, distances[previous + 2] + knight)
                            if (y - step != rows.first) {
                                val far = previous - step * width
                                if (x > 0) d = minOf(d, distances[far - 1] + knight)
                                if (x + 1 < width) d = minOf(d, distances[far + 1] + knight)
                            }
                        }
                    }
                    distances[i] = d.toShort()
                }
            }
        }
        pass(1, 0 until height, 0 until width)
        pass(-1, height - 1 downTo 0, width - 1 downTo 0)
        return distances
    }

    fun blurred(
        size: Double,
        spread: Double = 0.0,
        inset: Boolean = false,
        paired: Boolean = false
    ): ByteArray {
        val expand = (size * spread).roundToInt()
        val values = if (expand > 0) {
            val distances = distance(inset)
            ByteArray(alpha.size) { i ->
                if ((distances[i] <= expand * 3) != inset) -1 else 0
            }
        } else alpha.copyOf()
        if (paired && size - expand >= 2) {
            val diameter = (size - expand).roundToInt()
            return values.blur(width, height, diameter / 2, 2, diameter % 2 == 0)
        }
        val radius = ((size - expand) * 0.45).roundToInt()
        return values.blur(width, height, radius, 3)
    }
}

internal fun ByteArray.blur(
    width: Int,
    height: Int,
    radius: Int,
    passes: Int,
    even: Boolean = false,
    clampEdges: Boolean = false
): ByteArray {
    val values = this
    if (radius <= 0) return values
    val temp = ByteArray(values.size)

    // Three separable box filters approximate a Gaussian with constant work per pixel.
    fun filter(src: ByteArray, dst: ByteArray, count: Int, length: Int, step: Int, pass: Int) {
        // Opposite half-pixel shifts keep an even pair of box filters centred.
        val left = if (even && pass == 0) radius - 1 else radius
        val right = if (even && pass == 1) radius - 1 else radius
        val divisor = left + right + 1
        for (line in 0 until count) {
            if (Thread.interrupted()) throw InterruptedException()
            val start = if (step == 1) line * length else line
            val first = if (clampEdges) src[start].toInt() and 255 else 0
            val last = if (clampEdges) src[start + (length - 1) * step].toInt() and 255 else 0
            var sum = left * first + maxOf(0, right - length + 1) * last
            for (x in 0..minOf(right, length - 1)) sum += src[start + x * step].toInt() and 255
            for (x in 0 until length) {
                val index = start + x * step
                dst[index] = ((sum + divisor / 2) / divisor).toByte()
                sum -= if (x >= left) src[index - left * step].toInt() and 255 else first
                sum += if (x + right + 1 < length) {
                    src[index + (right + 1) * step].toInt() and 255
                } else last
            }
        }
    }
    repeat(passes) {
        filter(values, temp, height, width, 1, it)
        filter(temp, values, width, height, width, it)
    }
    return values
}