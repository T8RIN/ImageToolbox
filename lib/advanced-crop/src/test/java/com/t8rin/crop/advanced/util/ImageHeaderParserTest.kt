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

package com.t8rin.crop.advanced.util

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.InterruptedIOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream

class ImageHeaderParserTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val header = byteArrayOf(0x89.toByte(), 80, 78, 71, 13, 10, 26, 10) +
            chunk("IHDR", ByteArray(13))
    private val pixels = chunk("IDAT", ByteArray(100_000) { it.toByte() }) + chunk("IEND")
    private val output =
        header + chunk("gAMA", ByteArray(4)) + chunk("sRGB", byteArrayOf(0)) + pixels
    private val profile = chunk("iCCP", ByteArrayOutputStream().apply {
        write("ICC Profile\u0000\u0000".encodeToByteArray())
        DeflaterOutputStream(this).use { it.write(byteArrayOf(1, 2, 3, 4)) }
    }.toByteArray())

    @Test
    fun pngReplacesColorChunksWithoutChangingPixelData() {
        val source = header + profile + pixels
        assertArrayEquals(source, copyProfile(source))
    }

    @Test
    fun jpegReassemblesOutOfOrderSegments() {
        val source = jpeg(2, 1)
        assertArrayEquals(header + profile + pixels, copyProfile(source))
    }

    @Test
    fun incompleteProfileLeavesOutputUntouched() {
        assertArrayEquals(output, copyProfile(jpeg(2)))
    }

    @Test
    fun webpSkipsOddChunkPadding() {
        val source = bytes {
            writeBytes("RIFF")
            writeInt(Integer.reverseBytes(26))
            writeBytes("WEBP")
            writeBytes("JUNK")
            writeInt(Integer.reverseBytes(1))
            writeShort(0)
            writeBytes("ICCP")
            writeInt(Integer.reverseBytes(4))
            write(byteArrayOf(1, 2, 3, 4))
        }
        assertArrayEquals(header + profile + pixels, copyProfile(source))
    }

    @Test
    fun cancelledCopyKeepsOriginalFile() {
        val source = folder.newFile().apply { writeBytes(header + profile + pixels) }
        val target = folder.newFile().apply { writeBytes(output) }

        assertThrows(InterruptedIOException::class.java) {
            ImageHeaderParser.copyIccProfileToPng(source.path, target.path, AtomicBoolean(true))
        }
        assertArrayEquals(output, target.readBytes())
    }

    private fun copyProfile(data: ByteArray): ByteArray {
        val source = folder.newFile().apply { writeBytes(data) }
        val target = folder.newFile().apply { writeBytes(output) }
        ImageHeaderParser.copyIccProfileToPng(source.path, target.path)
        return target.readBytes()
    }

    private fun jpeg(vararg indexes: Int): ByteArray = bytes {
        writeShort(0xffd8)
        indexes.forEach { index ->
            writeShort(0xffe2)
            writeShort(18)
            writeBytes("ICC_PROFILE\u0000")
            writeByte(index)
            writeByte(2)
            writeByte(2 * index - 1)
            writeByte(2 * index)
        }
        writeShort(0xffd9)
    }

    private fun chunk(type: String, data: ByteArray = byteArrayOf()): ByteArray = bytes {
        writeInt(data.size)
        writeBytes(type)
        write(data)
        val crc = CRC32()
        crc.update(type.encodeToByteArray())
        crc.update(data)
        writeInt(crc.value.toInt())
    }

    private fun bytes(write: DataOutputStream.() -> Unit): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use(write)
        return bytes.toByteArray()
    }
}