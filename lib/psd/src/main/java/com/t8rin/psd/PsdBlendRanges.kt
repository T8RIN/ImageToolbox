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
import java.nio.ByteBuffer

internal class PsdBlendRanges private constructor(private val ranges: List<Range>) {
    private class Range(val channel: Int, val underlying: Boolean, limits: Int) {
        private val low = limits ushr 24
        private val lowEnd = limits ushr 16 and 255
        private val highStart = limits ushr 8 and 255
        private val high = limits and 255

        fun coverage(color: Int): Int {
            val value = when (channel) {
                1 -> Color.red(color)
                2 -> Color.green(color)
                3 -> Color.blue(color)
                // The composite Blend If slider uses its own rounded luma weights.
                else -> (299 * Color.red(color) + 590 * Color.green(color) +
                        111 * Color.blue(color) + 500) / 1000
            }
            return when {
                value < low || value > high -> 0
                // Both endpoints participate in the fade of a split slider.
                value < lowEnd -> (value - low + 1) * 255 / (lowEnd - low + 1)
                value > highStart -> (high - value + 1) * 255 / (high - highStart + 1)
                else -> 255
            }
        }
    }

    fun coverage(source: Int, backdrop: Int): Int {
        var amount = 255
        for (range in ranges) {
            if (range.underlying && Color.alpha(backdrop) == 0) continue
            amount = minOf(amount, range.coverage(if (range.underlying) backdrop else source))
        }
        return amount
    }

    fun apply(source: Bitmap, backdrop: Bitmap, left: Int, top: Int) {
        val x = maxOf(0, -left)
        val width = minOf(source.width, backdrop.width - left) - x
        if (width <= 0) return
        val row = IntArray(width)
        val background = IntArray(width)
        for (y in maxOf(0, -top) until minOf(source.height, backdrop.height - top)) {
            if (Thread.interrupted()) throw InterruptedException()
            source.getPixels(row, 0, width, x, y, width, 1)
            backdrop.getPixels(background, 0, width, x + left, y + top, width, 1)
            for (i in row.indices) {
                val alpha = Color.alpha(row[i]) * coverage(row[i], background[i]) / 255
                row[i] = (row[i] and 0xffffff) or (alpha shl 24)
            }
            source.setPixels(row, 0, width, x, y, width, 1)
        }
    }

    companion object {
        fun read(data: ByteBuffer, colors: Int): PsdBlendRanges? {
            val ranges = mutableListOf<Range>()
            repeat(minOf(data.remaining() / 8, colors + 1)) { channel ->
                val source = data.int
                val backdrop = data.int
                if (source != 0xffff) ranges += Range(channel, false, source)
                if (backdrop != 0xffff) ranges += Range(channel, true, backdrop)
            }
            return if (ranges.isEmpty()) null else PsdBlendRanges(ranges)
        }
    }
}

internal fun gray(color: Int) =
    (Color.red(color) * 77 + Color.green(color) * 151 + Color.blue(color) * 28 + 128) shr 8