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

import java.io.DataInputStream
import java.io.IOException

internal class PsdChannel(
    private val width: Int,
    private val height: Int,
    private val depth: Int,
    private val targetWidth: Int,
    private val targetHeight: Int,
    private val indexed: Boolean
) {
    private val row = ByteArray((width * depth + 7) / 8)
    private val samples = FloatArray(targetWidth)

    fun read(
        input: DataInputStream,
        lengths: IntArray?,
        start: Int,
        prediction: Boolean,
        writeRow: (Int, FloatArray) -> Unit
    ) {
        var top = 0
        for (y in 0 until targetHeight) {
            val bottom = ((y + 1L) * height / targetHeight).toInt()
            samples.fill(0f)
            for (line in top until bottom) {
                if (Thread.interrupted()) throw InterruptedException()
                if (lengths == null) {
                    input.readFully(row)
                    if (prediction) undoPrediction()
                } else {
                    readPackBits(input, lengths[start + line])
                }
                if (indexed) {
                    // Averaging palette indices would select an unrelated color.
                    if (line == (top + bottom) / 2) {
                        for (x in samples.indices) {
                            val center = ((2L * x + 1) * width / (2 * targetWidth)).toInt()
                            samples[x] = byte(center) / 255f
                        }
                    }
                    continue
                }
                if (targetWidth == width && depth == 8) {
                    for (x in samples.indices) samples[x] += byte(x) / 255f
                    continue
                }
                var left = 0
                for (x in samples.indices) {
                    val right = ((x + 1L) * width / targetWidth).toInt()
                    var sum = 0f
                    for (i in left until right) {
                        sum += when (depth) {
                            1 -> 1f - ((byte(i / 8) shr (7 - i % 8)) and 1)
                            8 -> byte(i) / 255f
                            16 -> word(i * 2) / 65535f
                            else -> {
                                val step = if (prediction) width else 1
                                val offset = if (prediction) i else i * 4
                                val bits = (byte(offset) shl 24) or
                                        (byte(offset + step) shl 16) or
                                        (byte(offset + step * 2) shl 8) or byte(offset + step * 3)
                                Float.fromBits(bits).takeIf { it.isFinite() } ?: 0f
                            }
                        }
                    }
                    samples[x] += sum / (right - left)
                    left = right
                }
            }
            if (!indexed && bottom - top > 1) {
                for (x in samples.indices) samples[x] /= (bottom - top).toFloat()
            }
            writeRow(y, samples)
            top = bottom
        }
    }

    private fun byte(index: Int) = row[index].toInt() and 255

    private fun word(index: Int) = (byte(index) shl 8) or byte(index + 1)

    private fun undoPrediction() {
        if (depth == 16) {
            for (i in 2 until row.size step 2) {
                val value = word(i) + word(i - 2)
                row[i] = (value shr 8).toByte()
                row[i + 1] = value.toByte()
            }
        } else {
            // 32-bit ZIP stores the four byte planes consecutively in each row.
            for (i in 1 until row.size) row[i] = (row[i] + row[i - 1]).toByte()
        }
    }

    private fun readPackBits(input: DataInputStream, length: Int) {
        var remaining = length
        var offset = 0
        while (remaining > 0) {
            val header = input.readByte().toInt()
            remaining--
            if (header == -128) continue
            val count = 1 + kotlin.math.abs(header)
            val bytes = if (header < 0) 1 else count
            if (offset + count > row.size || bytes > remaining) {
                throw IOException("Invalid PSD run length")
            }
            if (header < 0) {
                row.fill(input.readByte(), offset, offset + count)
            } else {
                input.readFully(row, offset, count)
            }
            offset += count
            remaining -= bytes
        }
        if (offset != row.size) throw IOException("Incomplete PSD row")
    }
}