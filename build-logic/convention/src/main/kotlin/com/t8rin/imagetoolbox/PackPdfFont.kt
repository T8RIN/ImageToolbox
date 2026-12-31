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

package com.t8rin.imagetoolbox

import org.tukaani.xz.LZMA2Options
import org.tukaani.xz.XZ
import org.tukaani.xz.XZInputStream
import org.tukaani.xz.XZOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer

private const val GLYF = 0x676C7966
private const val LOCA = 0x6C6F6361
private const val BLOCK_SIZE = 1024 * 1024

internal fun packPdfFont(source: File, target: File) {
    val bytes = XZInputStream(source.inputStream().buffered()).use { it.readBytes() }
    val font = ByteBuffer.wrap(bytes)
    val tables = (0 until font.getShort(4).toInt()).associate {
        val entry = 12 + it * 16
        font.getInt(entry) to font.getInt(entry + 8)
    }
    val loca = tables.getValue(LOCA)
    val glyf = tables.getValue(GLYF)
    // The bundled TTF uses long offsets and has loca immediately before glyf.
    val count = (glyf - loca) / Int.SIZE_BYTES - 1
    check(loca in 1..BLOCK_SIZE && count > 0 && font.getInt(loca) == 0)
    val offsets = IntArray(count + 1) { glyf + font.getInt(loca + it * Int.SIZE_BYTES) }

    target.parentFile.mkdirs()
    val options = LZMA2Options(6).apply {
        dictSize = 3 * BLOCK_SIZE
        pb = 1
    }
    val stream = XZOutputStream(target.outputStream().buffered(), options, XZ.CHECK_CRC32)
    DataOutputStream(stream.buffered()).use { output ->
        output.writeInt(GLYF)
        output.writeInt(loca)
        output.write(bytes, 0, loca)
        output.writeInt(count)
        for (i in 0 until count) {
            val size = offsets[i + 1] - offsets[i]
            check(size in 0..65535)
            output.writeShort(size)
        }

        // Keep like fields together without requiring the entire font in memory on Android.
        val columns = Array(14) { ByteArrayOutputStream() }
        var first = 0
        for (i in 0 until count) {
            val size = offsets[i + 1] - offsets[i]
            if (size > 0) {
                font.position(offsets[i])
                font.packGlyph(columns, size)
                check(font.position() == offsets[i + 1])
            }
            if (i + 1 == count || offsets[i + 2] - offsets[first] > BLOCK_SIZE) {
                output.writeInt(i + 1 - first)
                columns.forEach { output.writeInt(it.size()) }
                columns.forEach {
                    it.writeTo(output)
                    it.reset()
                }
                first = i + 1
            }
        }
        output.write(bytes, offsets.last(), bytes.size - offsets.last())
    }
}

private fun ByteBuffer.packGlyph(columns: Array<ByteArrayOutputStream>, size: Int) {
    fun take(column: Int, length: Int) {
        columns[column].write(array(), position(), length)
        position(position() + length)
    }

    val contours = getShort(position()).toInt()
    take(0, 2)
    if (contours <= 0) {
        take(1, size - 2)
        return
    }

    repeat(4) { take(2 + it, 2) } // Bounding box
    var points = 0
    repeat(contours) {
        val end = (short.toInt() and 0xffff) + 1
        val length = end - points
        columns[6].write(length ushr 8)
        columns[6].write(length)
        points = end
    }
    val instructions = getShort(position()).toInt() and 0xffff
    take(7, 2)
    take(8, instructions)

    val flags = position()
    var remaining = points
    while (remaining > 0) {
        val flag = get().toInt()
        remaining -= if (flag and 8 == 0) 1 else 1 + (get().toInt() and 0xff)
    }
    check(remaining == 0)
    val end = position()
    columns[9].write(array(), flags, end - flags)

    // TrueType flags encode repeated points, short deltas, long deltas and unchanged axes.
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