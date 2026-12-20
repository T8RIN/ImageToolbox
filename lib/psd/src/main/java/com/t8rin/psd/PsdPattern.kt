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

import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.zip.InflaterInputStream
import kotlin.math.roundToInt

internal class PsdPattern(
    private val width: Int,
    private val height: Int,
    private val pixels: IntArray
) {
    operator fun get(x: Int, y: Int) = pixels[y.mod(height) * width + x.mod(width)]

    companion object {
        fun read(data: ByteBuffer, patterns: MutableMap<String, PsdPattern>) {
            while (data.remaining() >= 4) {
                val size = data.int
                if (size !in 1..data.remaining()) break
                val record = data.slice().apply { limit(size) }
                try {
                    record.readPattern(patterns)
                } catch (_: java.nio.BufferUnderflowException) {
                    // Broken patterns don't invalidate the layer pixels.
                } catch (_: IOException) {
                    // An individual compressed channel may be incomplete.
                }
                val padded = (size + 3) and -4
                if (padded > data.remaining()) break
                data.position(data.position() + padded)
            }
        }

        private fun ByteBuffer.readPattern(patterns: MutableMap<String, PsdPattern>) {
            if (int != 1) return
            val mode = int
            if (mode !in 1..3) return
            int // Tile dimensions
            val length = int
            if (length !in 0..remaining() / 2) return
            position(position() + length * 2)
            val id = ByteArray(get().toInt() and 255).also(::get).decodeToString()
            val palette = if (mode == 2) ByteArray(768).also(::get) else null
            if (palette != null) int
            if (int != 3) return
            int // Virtual memory array list length
            val top = int
            val left = int
            val height = int - top
            val width = int - left
            val channels = int
            if (width !in 1..30000 || height !in 1..30000 || channels !in 1..56) return
            val area = width.toLong() * height
            if (area + patterns.values.sumOf { it.pixels.size.toLong() } > 4_194_304) return
            val pixels = IntArray(area.toInt())
            val count = if (mode == 3) 3 else 1
            val reader = PsdChannel(width, height, 8, width, height, false)
            // The final virtual memory array holds transparency, after any unused channels.
            repeat(channels + 2) { channel ->
                if (int == 0) {
                    if (channel < count) return
                    return@repeat
                }
                val size = int
                val alpha = channel == channels + 1
                if (channel >= count && !alpha) {
                    if (size !in 0..remaining()) return
                    position(position() + size)
                    return@repeat
                }
                if (size !in 23..remaining()) return
                val end = position() + size
                if (int != 8 || int != top || int != left || int != top + height ||
                    int != left + width || short.toInt() != 8
                ) return
                val compression = get().toInt()
                if (compression !in 0..3) return
                val bytes =
                    ByteArrayInputStream(array(), arrayOffset() + position(), end - position())
                val stream = if (compression >= 2) InflaterInputStream(bytes) else bytes
                DataInputStream(stream).use { input ->
                    val lengths =
                        if (compression == 1) IntArray(height) { input.readUnsignedShort() } else null
                    reader.read(input, lengths, 0, compression == 3) { y, row ->
                        for (x in row.indices) {
                            val index = (row[x] * 255).roundToInt()
                            val offset = y * width + x
                            if (alpha) {
                                pixels[offset] = (pixels[offset] and 0xffffff) or (index shl 24)
                                continue
                            }
                            val rgb = when {
                                palette != null -> {
                                    fun component(i: Int) = palette[index * 3 + i].toInt() and 255
                                    (component(0) shl 16) or (component(1) shl 8) or component(2)
                                }

                                mode == 1 -> index * 0x010101
                                else -> index shl (16 - 8 * channel)
                            }
                            pixels[offset] = pixels[offset] or rgb or -0x1000000
                        }
                    }
                }
                position(end)
            }
            patterns[id] = PsdPattern(width, height, pixels)
        }
    }
}