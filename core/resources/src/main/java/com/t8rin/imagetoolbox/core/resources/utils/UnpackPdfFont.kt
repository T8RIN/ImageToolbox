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

package com.t8rin.imagetoolbox.core.resources.utils

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

internal fun InputStream.unpackPdfFont(target: OutputStream) {
    val input = DataInputStream(buffered())
    val output = DataOutputStream(target)
    val header = input.readInt()
    if (header != 0x676C7966) {
        // The original resource in debug builds is a regular TrueType font.
        output.writeInt(header)
        input.copyTo(output)
        return
    }

    // PackPdfFont leaves the tables before loca and after glyf intact.
    val block = ByteArray(1024 * 1024)
    val prefix = input.readInt()
    input.readFully(block, 0, prefix)
    output.write(block, 0, prefix)
    var offset = 0
    output.writeInt(offset)
    val sizes = IntArray(input.readInt()) {
        val size = input.readUnsignedShort()
        offset += size
        output.writeInt(offset)
        size
    }

    val columns = Array(14) { ByteBuffer.wrap(block) }
    val glyph = ByteBuffer.allocate(sizes.max())
    var index = 0
    while (index < sizes.size) {
        val count = input.readInt()
        check(count in 1..sizes.size - index)
        var length = 0
        columns.forEach { column ->
            column.position(length)
            length += input.readInt()
        }
        input.readFully(block, 0, length)
        repeat(count) {
            val size = sizes[index++]
            if (size > 0) {
                glyph.clear()
                glyph.unpackGlyph(columns, size)
                check(glyph.position() == size)
                output.write(glyph.array(), 0, size)
            }
        }
    }
    input.copyTo(output)
}

private fun ByteBuffer.unpackGlyph(columns: Array<ByteBuffer>, size: Int) {
    fun take(index: Int, length: Int) {
        val column = columns[index]
        put(column.array(), column.position(), length)
        column.position(column.position() + length)
    }

    val contours = columns[0].short
    putShort(contours)
    if (contours <= 0) {
        take(1, size - 2)
        return
    }

    repeat(4) { putShort(columns[2 + it].short) }
    var points = 0
    repeat(contours.toInt()) {
        points += columns[6].short.toInt() and 0xffff
        putShort((points - 1).toShort())
    }
    val instructions = columns[7].short
    putShort(instructions)
    take(8, instructions.toInt() and 0xffff)

    val flags = position()
    while (points > 0) {
        val flag = columns[9].get()
        put(flag)
        points--
        if (flag.toInt() and 8 != 0) {
            val repeats = columns[9].get()
            put(repeats)
            points -= repeats.toInt() and 0xff
        }
    }

    val end = position()
    repeat(2) { axis ->
        var index = flags
        while (index < end) {
            val flag = get(index++).toInt()
            val run = if (flag and 8 == 0) 1 else 1 + (get(index++).toInt() and 0xff)
            when {
                flag and (2 shl axis) != 0 -> take(10 + axis, run)
                flag and (16 shl axis) == 0 -> take(12 + axis, 2 * run)
            }
        }
    }
}