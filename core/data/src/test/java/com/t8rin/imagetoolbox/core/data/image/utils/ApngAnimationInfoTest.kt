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

package com.t8rin.imagetoolbox.core.data.image.utils

import okio.Buffer
import okio.ByteString.Companion.decodeHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.util.zip.CRC32

class ApngAnimationInfoTest {

    @Test
    fun readsFrameDelaysWhenStreamCannotSkip() {
        val bytes = animation()
        val stream = object : ByteArrayInputStream(bytes) {
            override fun skip(n: Long): Long = 0
        }

        assertEquals(ApngAnimationInfo(4, 3, 2, listOf(10, 20)), bytes.apngAnimationInfo())
        assertEquals(
            ApngAnimationInfo(4, 3, 2, listOf(1, 20)),
            stream.apngAnimationInfo(minFrameDelayMillis = 1)
        )
    }

    @Test
    fun rejectsShortFrameControlAndTruncatedData() {
        assertThrows(IllegalArgumentException::class.java) {
            animation(frameControlSize = 24).apngAnimationInfo()
        }
        val bytes = animation()
        assertThrows(EOFException::class.java) {
            bytes.copyOf(bytes.size / 2).apngAnimationInfo()
        }
    }

    private fun animation(frameControlSize: Int = 26): ByteArray = Buffer().apply {
        fun chunk(name: String, data: ByteArray) {
            writeInt(data.size)
            writeUtf8(name)
            write(data)
            val crc = CRC32().apply {
                update(name.encodeToByteArray())
                update(data)
            }
            writeInt(crc.value.toInt())
        }

        fun frame(sequence: Int, numerator: Int, denominator: Int) = Buffer().apply {
            writeInt(sequence)
            writeInt(4)
            writeInt(3)
            writeLong(0)
            writeShort(numerator)
            writeShort(denominator)
            writeShort(0)
        }.readByteArray()

        write("89504e470d0a1a0a".decodeHex())
        chunk("IHDR", "00000004000000030806000000".decodeHex().toByteArray())
        chunk("acTL", "0000000200000002".decodeHex().toByteArray())
        chunk("fcTL", frame(0, 1, 1000).copyOf(frameControlSize))
        chunk("IDAT", "789c63602019000000330001".decodeHex().toByteArray())
        chunk("tEXt", "Comment\u0000".encodeToByteArray() + ByteArray(10_000) { 65 })
        chunk("fcTL", frame(1, 2, 0))
        chunk("fdAT", "00000002789c63f88f0618080a0000c3a72fd1".decodeHex().toByteArray())
        chunk("IEND", byteArrayOf())
    }.readByteArray()
}