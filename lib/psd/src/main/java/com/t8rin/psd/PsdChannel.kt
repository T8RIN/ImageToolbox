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
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.util.zip.InflaterInputStream

class PsdPlane internal constructor(
    private val file: File,
    private val offset: Long,
    private val large: Boolean,
    val width: Int,
    val height: Int,
    val depth: Int,
    private val count: Int = 1,
    private val index: Int = 0
) {
    /** Rows are reused. Integer samples are normalized to 0..1, float samples retain HDR values. */
    fun readRows(read: (Int, FloatArray) -> Unit) {
        require(width in 1..300_000 && height in 1..300_000)
        val channel = PsdChannel(width, height, depth, width, height, false)
        readChannels(channel, 1) { _, y, row -> read(y, row) }
    }

    /** Copy into one channel of a planar or interleaved canvas, clipping at its edges. */
    fun copyTo(
        canvas: FloatArray,
        width: Int,
        left: Int = 0,
        top: Int = 0,
        channels: Int = 1,
        channel: Int = 0
    ) {
        require(width > 0 && channel in 0 until channels && width.toLong() * channels <= canvas.size)
        val stride = width * channels
        require(canvas.size % stride == 0)
        val height = canvas.size / stride
        if (left >= width || left <= -this.width || top >= height || top <= -this.height) return
        val start = maxOf(0, -left)
        val end = minOf(this.width.toLong(), width.toLong() - left).toInt()
        readRows { y, row ->
            if (y + top in 0 until height) {
                val offset = (y + top) * stride + (left + start) * channels + channel
                if (channels == 1) row.copyInto(canvas, offset, start, end)
                else for (x in start until end) canvas[offset + (x - start) * channels] = row[x]
            }
        }
    }

    internal fun readChannels(
        channel: PsdChannel,
        amount: Int,
        write: (Int, Int, FloatArray) -> Unit
    ) {
        require(width in 1..300_000 && height in 1..300_000)
        FileInputStream(file).use { stream ->
            stream.channel.position(offset)
            val input = DataInputStream(stream.buffered(65536))
            val compression = input.readUnsignedShort()
            require(compression in 0..3)
            val lengths = if (compression == 1) {
                fun length() = if (large) {
                    input.readInt().also { require(it >= 0) }
                } else input.readUnsignedShort()

                var skip = 0L
                repeat(index * height) { skip += length() }
                IntArray(amount * height) { length() }.also {
                    skip += (count - index - amount) * height * if (large) 4 else 2
                    input.skipFully(skip)
                }
            } else null
            val data = if (compression >= 2) DataInputStream(InflaterInputStream(input)) else input
            data.use {
                if (index > 0 && lengths == null) {
                    data.skipFully((width * depth + 7L) / 8 * height * index)
                }
                repeat(amount) { i ->
                    channel.read(data, lengths, i * height, compression == 3) { y, row ->
                        write(i, y, row)
                    }
                }
            }
        }
    }

    private fun DataInputStream.skipFully(bytes: Long) {
        var left = bytes
        while (left > 0) {
            if (Thread.interrupted()) throw InterruptedException()
            val skipped = skip(left.coerceAtMost(Int.MAX_VALUE.toLong()))
            if (skipped == 0L) throw IOException("Incomplete PSD channel")
            left -= skipped
        }
    }
}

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