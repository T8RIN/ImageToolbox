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
import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import kotlin.math.roundToInt

internal class PsdDescriptor private constructor(
    val classId: String,
    private val values: Map<String, Any>
) {
    fun number(key: String, default: Double = 0.0): Double =
        (values[key] as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: default

    fun contains(key: String) = key in values
    fun bytes(key: String) = values[key] as? ByteArray
    fun reference(key: String) = (values[key] as? List<*>)?.firstOrNull() as? String
    fun numbers(key: String) =
        (values[key] as? List<*>)?.filterIsInstance<Number>()?.map { it.toDouble() }.orEmpty()
    fun text(key: String) = values[key] as? String
    fun flag(key: String, default: Boolean = false) = values[key] as? Boolean ?: default
    fun child(key: String) = values[key] as? PsdDescriptor
    fun list(key: String) = (values[key] as? List<*>)?.filterIsInstance<PsdDescriptor>().orEmpty()

    fun color(key: String = "Clr "): Int? {
        val color = child(key) ?: return null
        fun channel(name: String) = color.number(name).roundToInt().coerceIn(0, 255)
        return when {
            "Rd  " in color.values -> Color.rgb(channel("Rd  "), channel("Grn "), channel("Bl  "))
            "Cyn " in color.values -> {
                val white = 255 * (1 - color.number("Blck").coerceIn(0.0, 100.0) / 100)
                fun ink(key: String) =
                    (white * (1 - color.number(key).coerceIn(0.0, 100.0) / 100)).roundToInt()
                Color.rgb(ink("Cyn "), ink("Mgnt"), ink("Ylw "))
            }

            "Gry " in color.values -> {
                val gray = (color.number("Gry ").coerceIn(0.0, 100.0) * 255 / 100).roundToInt()
                Color.rgb(gray, gray, gray)
            }

            else -> null
        }
    }

    companion object {
        // Action descriptors use length-prefixed IDs, with zero denoting a four-byte ID.
        fun read(data: ByteBuffer, effects: Boolean = false): PsdDescriptor? = try {
            if (effects) data.int
            require(data.int == 16)
            data.descriptor(0)
        } catch (_: BufferUnderflowException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

        private fun ByteBuffer.string(size: Int, charset: java.nio.charset.Charset): String {
            require(size in 0..remaining())
            return String(array(), arrayOffset() + position(), size, charset).also {
                position(position() + size)
            }
        }

        private fun ByteBuffer.id() = string(int.let { if (it == 0) 4 else it }, Charsets.US_ASCII)

        private fun ByteBuffer.unicode(): String {
            val count = int
            require(count in 0..remaining() / 2)
            return string(count * 2, Charsets.UTF_16BE).trimEnd('\u0000')
        }

        private fun ByteBuffer.count() = int.also { require(it in 0..minOf(remaining() / 4, 4096)) }

        private fun ByteBuffer.descriptor(depth: Int): PsdDescriptor {
            unicode()
            val classId = id()
            val entries = mutableMapOf<String, Any>()
            repeat(count()) {
                val key = id()
                entries[key] = value(depth, key == "profile" || key == "LqMe")
            }
            return PsdDescriptor(classId, entries)
        }

        private fun ByteBuffer.value(depth: Int, readBytes: Boolean = false): Any {
            require(depth < 24)
            return when (string(4, Charsets.US_ASCII)) {
                "Objc", "GlbO" -> descriptor(depth + 1)
                "ObAr" -> {
                    int
                    descriptor(depth + 1)
                }

                "UnFl" -> {
                    int
                    val size = int
                    require(size in 0..remaining() / 8)
                    position(position() + size * 8)
                    Unit
                }

                "obj " -> List(count()) { value(depth + 1) }
                "Enmr" -> {
                    unicode()
                    id()
                    id()
                    id()
                }

                "VlLs" -> List(count()) { value(depth + 1) }
                "bool" -> get().toInt() != 0
                "long" -> int
                "comp" -> long
                "doub" -> double
                "UntF" -> {
                    int // Unit ID, e.g. #Pxl or #Prc
                    double
                }

                "enum" -> {
                    id()
                    id()
                }

                "TEXT" -> unicode()
                "tdta", "alis", "Pth " -> {
                    val size = int
                    require(size in 0..remaining())
                    if (readBytes) ByteArray(size).also(::get) else {
                        position(position() + size)
                        Unit
                    }
                }

                else -> throw IllegalArgumentException("Unsupported descriptor value")
            }
        }
    }
}