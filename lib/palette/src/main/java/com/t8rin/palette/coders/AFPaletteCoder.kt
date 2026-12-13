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

package com.t8rin.palette.coders

import com.t8rin.palette.ColorSpace
import com.t8rin.palette.Palette
import com.t8rin.palette.PaletteCoder
import com.t8rin.palette.PaletteCoderException
import com.t8rin.palette.PaletteColor
import com.t8rin.palette.utils.ByteOrder
import com.t8rin.palette.utils.BytesReader
import com.t8rin.palette.utils.BytesWriter
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

class AFPaletteCoder : PaletteCoder {

    override fun decode(input: InputStream): Palette {
        val parser = BytesReader(input)
        val result = Palette.Builder()

        if (!parser.seekMarker("NClP", reversed = true)) {
            throw PaletteCoderException.InvalidBOM()
        }
        val filenameLen = try {
            parser.readUInt32(ByteOrder.LITTLE_ENDIAN).toInt()
        } catch (_: EOFException) {
            throw PaletteCoderException.InvalidFormat()
        }
        result.name = try {
            if (filenameLen <= 0) "" else parser.readStringASCII(filenameLen)
        } catch (_: EOFException) {
            ""
        }

        if (!parser.seekMarker("VlaP", reversed = true)) {
            throw PaletteCoderException.InvalidFormat()
        }

        val colorCount = try {
            parser.readUInt32(ByteOrder.LITTLE_ENDIAN).toInt()
        } catch (_: EOFException) {
            throw PaletteCoderException.InvalidFormat()
        }

        val colors = mutableListOf<PaletteColor>()

        for (index in 0 until colorCount) {
            if (!parser.seekMarker("rloC")) break

            try {
                parser.trySkipBytes(6)
                val colorType = parser.readStringASCII(4)
                when (colorType) {
                    "ABGR" -> {
                        parser.seekMarker("Dloc_")
                        val r = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        val g = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        val b = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        colors.add(PaletteColor.rgb(r = r, g = g, b = b))
                    }

                    "ABAL" -> {
                        parser.seekMarker("<loc_")
                        val l = parser.readUInt16(ByteOrder.LITTLE_ENDIAN).toInt()
                        val a = parser.readUInt16(ByteOrder.LITTLE_ENDIAN).toInt()
                        val b = parser.readUInt16(ByteOrder.LITTLE_ENDIAN).toInt()
                        val lab = PaletteColor.lab(
                            l = l / 65535.0 * 100.0,
                            a = a / 65535.0 * 256.0 - 128.0,
                            b = b / 65535.0 * 256.0 - 128.0
                        )
                        colors.add(lab.converted(ColorSpace.RGB))
                    }

                    "KYMC" -> {
                        parser.seekMarker("Hloc_")
                        val c = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        val m = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        val y = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        val k = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        colors.add(PaletteColor.cmyk(c = c, m = m, y = y, k = k))
                    }

                    "ALSH" -> {
                        parser.seekMarker("Dloc_")
                        val h = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        val s = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        val l = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        colors.add(PaletteColor.hsl(hf = h, sf = s, lf = l))
                    }

                    "YARG" -> {
                        parser.seekMarker("<loc_")
                        val g1 = parser.readFloat32(ByteOrder.LITTLE_ENDIAN).toDouble()
                        colors.add(PaletteColor.white(white = g1))
                    }

                    else -> throw PaletteCoderException.UnsupportedPaletteType()
                }
            } catch (_: EOFException) {
                if (colors.isEmpty()) throw PaletteCoderException.InvalidFormat()
                break
            }
        }

        if (parser.seekMarker("VNaP", reversed = true)) {
            try {
                parser.seek(4)
                val nameCount = parser.readUInt32(ByteOrder.LITTLE_ENDIAN).toInt()
                for (i in 0 until minOf(nameCount, colors.size)) {
                    val length = parser.readUInt32(ByteOrder.LITTLE_ENDIAN).toInt()
                    colors[i] = colors[i].copy(name = parser.readStringUTF8(length))
                }
            } catch (_: EOFException) {
                // Names are optional.
            }
        }

        if (colors.isEmpty()) throw PaletteCoderException.InvalidFormat()
        result.colors = colors
        return result.build()
    }

    private fun BytesReader.seekMarker(marker: String, reversed: Boolean = false): Boolean {
        val bytes = marker.toByteArray(Charsets.US_ASCII)
        val position = findPattern(bytes).takeIf { it >= 0 }
            ?: if (reversed) findPattern(bytes.reversedArray()) else -1
        if (position < 0) return false

        seekSet(position + bytes.size)
        return true
    }

    override fun encode(palette: Palette, output: OutputStream) {
        val writer = BytesWriter(output)
        val allColors = palette.allColors()
        val colorCount = allColors.size
        if (colorCount == 0) throw PaletteCoderException.TooFewColors()

        writer.writeUInt32(0x414BFF00u, ByteOrder.LITTLE_ENDIAN)
        writer.writeUInt32(11u, ByteOrder.LITTLE_ENDIAN)
        writer.writePattern(0x50, 0x6C, 0x43, 0x4E) // NClP
        val filename = palette.name.ifEmpty { "Palette" }
        writer.writeStringASCIIWithLength(filename, ByteOrder.LITTLE_ENDIAN)
        writer.writePattern(0x50, 0x61, 0x6C, 0x56) // VlaP
        writer.writeUInt32(colorCount.toUInt(), ByteOrder.LITTLE_ENDIAN)

        allColors.forEach { color ->
            writer.writePattern(0x72, 0x6C, 0x6F, 0x43) // rloC
            writer.writePattern(0x00, 0x00, 0x00, 0x00, 0x00, 0x00) // skip 6
            writer.writePattern(0x41, 0x42, 0x47, 0x52) // ABGR
            writer.writePattern(0x44, 0x6C, 0x6F, 0x63, 0x5F) // Dloc_
            val rgb = color.toRgb()
            writer.writeFloat32(rgb.rf.toFloat(), ByteOrder.LITTLE_ENDIAN)
            writer.writeFloat32(rgb.gf.toFloat(), ByteOrder.LITTLE_ENDIAN)
            writer.writeFloat32(rgb.bf.toFloat(), ByteOrder.LITTLE_ENDIAN)
        }

        writer.writePattern(0x50, 0x61, 0x4E, 0x56) // VNaP
        writer.writeUInt32(0u, ByteOrder.LITTLE_ENDIAN)
        writer.writeUInt32(colorCount.toUInt(), ByteOrder.LITTLE_ENDIAN)
        allColors.forEach { color ->
            val colorName = color.name.ifEmpty { "Color" }
            writer.writeStringUTF8WithLength(colorName, ByteOrder.LITTLE_ENDIAN)
        }
    }
}