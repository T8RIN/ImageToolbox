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

import android.graphics.Color
import java.nio.ByteBuffer
import kotlin.math.pow
import kotlin.math.roundToInt

/** Embedded ICC curves and CMYK lookup tables that Android RGB color spaces cannot represent. */
internal class PsdColorProfile(bytes: ByteArray) {
    private val profile = ByteBuffer.wrap(bytes)

    private fun tag(signature: Int): ByteBuffer? {
        if (profile.limit() < 132 || profile.getInt(36) != 0x61637370) return null
        val count = profile.getInt(128)
        if (count !in 1..(profile.limit() - 132) / 12) return null
        repeat(count) {
            val entry = 132 + it * 12
            if (profile.getInt(entry) != signature) return@repeat
            val offset = profile.getInt(entry + 4)
            val size = profile.getInt(entry + 8)
            if (offset !in 0..profile.limit() || size !in 12..profile.limit() - offset) return null
            return ByteBuffer.wrap(profile.array(), offset, size).slice()
        }
        return null
    }

    // RGB device links stored by Color Lookup use an ICC mAB table with identity curves.
    fun rgbTable(): PsdAdjustment? {
        val table = tag(0x41324230) ?: return null
        if (table.limit() < 32 || table.int != 0x6d414220 || table.getShort(8)
                .toInt() != 0x303
        ) return null
        val offset = table.getInt(24)
        if (offset !in 32..table.limit() - 20) return null
        val grid = table.get(offset).toInt() and 255
        if (grid !in 2..64 || table.get(offset + 1).toInt() != grid ||
            table.get(offset + 2).toInt() != grid || table.get(offset + 16).toInt() != 2
        ) return null
        val start = offset + 20
        if (start + grid * grid * grid * 6 > table.limit()) return null
        val scale = (grid - 1) / 255.0
        return PsdAdjustment { color ->
            val r = Color.red(color) * scale
            val g = Color.green(color) * scale
            val b = Color.blue(color) * scale
            val x = minOf(r.toInt(), grid - 2)
            val y = minOf(g.toInt(), grid - 2)
            val z = minOf(b.toInt(), grid - 2)
            val base = start + ((x * grid + y) * grid + z) * 6
            fun channel(index: Int): Int {
                fun blue(i: Int): Double {
                    val a = table.word(i)
                    return a + (table.word(i + 6) - a) * (b - z)
                }

                fun green(i: Int) = blue(i) * (1 - (g - y)) + blue(i + grid * 6) * (g - y)
                val i = base + index * 2
                return ((green(i) * (1 - (r - x)) + green(i + grid * grid * 6) * (r - x)) / 257).roundToInt()
            }
            Color.rgb(channel(0), channel(1), channel(2))
        }
    }

    fun grayCurve(): FloatArray? {
        if (profile.getInt(16) != 0x47524159) return null // GRAY
        val curve = tag(0x6b545243) ?: return null // kTRC
        if (curve.int != 0x63757276) return null // curv
        val count = curve.getInt(8)
        if (count !in 0..(curve.limit() - 12) / 2) return null
        return when (count) {
            0 -> floatArrayOf(0f, 1f)
            1 -> {
                val gamma = curve.word(12) / 256f
                FloatArray(4096) { (it / 4095f).pow(gamma) }
            }

            else -> FloatArray(count) { curve.word(12 + it * 2) / 65535f }
        }
    }

    fun cmykTable(): CmykTable? {
        if (profile.getLong(16) != 0x434d594b4c616220L) return null // CMYK to Lab
        val table = tag(0x41324230) ?: tag(0x41324231) ?: return null // A2B0 or A2B1
        if (table.limit() < 52 || table.int != 0x6d667432 || table.word(8) != 0x0403) return null
        val grid = table.get(10).toInt() and 255
        val inputs = table.word(48)
        val outputs = table.word(50)
        if (grid !in 2..33 || inputs < 2 || outputs < 2) return null
        val entries = grid * grid * grid * grid * 3
        if (52 + 2 * (4 * inputs + entries + 3 * outputs) > table.limit()) return null
        table.position(52)
        fun curve(size: Int) = FloatArray(size) { (table.short.toInt() and 65535) / 65535f }
        val input = Array(4) { curve(inputs) }
        val values = curve(entries)
        val output = Array(3) { curve(outputs) }
        return CmykTable(grid, input, values, output)
    }

    class CmykTable(
        private val grid: Int,
        private val input: Array<FloatArray>,
        private val values: FloatArray,
        private val output: Array<FloatArray>
    ) {
        private val steps = intArrayOf(grid * grid * grid * 3, grid * grid * 3, grid * 3, 3)
        private val fraction = FloatArray(4)
        private val lab = FloatArray(3)
        private var previous = -1L

        fun convert(c: Float, m: Float, y: Float, k: Float): FloatArray {
            // Photoshop stores inverted ink levels. Interpolate the 16 corners of the ICC cell.
            val key = ((c * 65535).toLong() shl 40) or ((m * 65535).toLong() shl 24) or
                    ((y * 65535).toLong() shl 8) or (k * 255).toLong()
            if (previous == key) return lab
            previous = key
            var base = 0
            for (i in 0..3) {
                val value = when (i) {
                    0 -> c
                    1 -> m
                    2 -> y
                    else -> k
                }
                val position = input[i].lookup(1f - value) * (grid - 1)
                val index = minOf(position.toInt(), grid - 2)
                base += index * steps[i]
                fraction[i] = position - index
            }
            lab.fill(0f)
            for (corner in 0 until 16) {
                var index = base
                var weight = 1f
                for (i in 0..3) {
                    if (corner and (1 shl i) == 0) weight *= 1f - fraction[i]
                    else {
                        index += steps[i]
                        weight *= fraction[i]
                    }
                }
                for (i in 0..2) lab[i] += values[index + i] * weight
            }
            // The 16-bit Lab encoding in lut16Type uses 0xff00 as full scale.
            for (i in 0..2) lab[i] = output[i].lookup(lab[i]) * (65535f / 65280f)
            return lab
        }
    }

    private fun ByteBuffer.word(offset: Int) = getShort(offset).toInt() and 65535

    companion object {
        fun FloatArray.lookup(value: Float): Float {
            val position = value.coerceIn(0f, 1f) * lastIndex
            val index = minOf(position.toInt(), lastIndex - 1)
            return this[index] + (this[index + 1] - this[index]) * (position - index)
        }
    }
}