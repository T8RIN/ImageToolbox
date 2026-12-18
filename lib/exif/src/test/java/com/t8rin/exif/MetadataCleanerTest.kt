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

package com.t8rin.exif

import org.junit.Assert
import org.junit.Test
import org.junit.function.ThrowingRunnable
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32

class MetadataCleanerTest {
    @Test
    @Throws(IOException::class)
    fun jpegRemovesDuplicateAndExtendedXmpAndAllJumbfFragments() {
        val image: ByteArray = jpegSegment(0xdb, byteArrayOf(1, 2, 3))
        val profile: ByteArray = jpegSegment(0xe2, ascii("ICC_PROFILE\u0000profile"))
        val unknownApp1: ByteArray =
            jpegSegment(0xe1, ascii("unrelated application data"))
        val imageExtension: ByteArray = jpegSegment(0xeb, jpegBox("jhdr", 1))
        val input: ByteArray = join(
            byteArrayOf(0xff.toByte(), 0xd8.toByte()),
            jpegSegment(0xe1, ascii("Exif\u0000\u0000private EXIF and thumbnail")),
            jpegSegment(0xe1, ascii("http://ns.adobe.com/xap/1.0/\u0000first XMP")),
            jpegSegment(0xe1, ascii("http://ns.adobe.com/xap/1.0/\u0000second XMP")),
            jpegSegment(
                0xe1,
                ascii("http://ns.adobe.com/xmp/extension/\u0000extended XMP")
            ),
            jpegSegment(0xeb, jpegBox("jumb", 1)),
            jpegSegment(0xeb, jpegBox("jumb", 2)),
            jpegSegment(0xed, ascii("Photoshop 3.0\u0000IPTC")),
            jpegSegment(0xfe, ascii("private comment")),
            profile, unknownApp1, imageExtension, image,
            byteArrayOf(0xff.toByte(), 0xd9.toByte()), ascii("trailing metadata")
        )

        Assert.assertArrayEquals(
            join(
                byteArrayOf(0xff.toByte(), 0xd8.toByte()), profile, unknownApp1,
                imageExtension, image, byteArrayOf(0xff.toByte(), 0xd9.toByte())
            ), clean(input)
        )
    }

    @Test
    @Throws(IOException::class)
    fun jpegCleansBetweenProgressiveScansAndPreservesStuffingAndRestartMarkers() {
        val scanHeader: ByteArray = jpegSegment(0xda, byteArrayOf(1, 1, 0, 0, 63, 0))
        val scan = byteArrayOf(1, 0xff.toByte(), 0, 2, 0xff.toByte(), 0xd0.toByte(), 3)
        val start = byteArrayOf(0xff.toByte(), 0xd8.toByte())
        val end = byteArrayOf(0xff.toByte(), 0xd9.toByte())
        val input: ByteArray = join(
            start, scanHeader, scan,
            jpegSegment(
                0xe1,
                ascii("http://ns.adobe.com/xmp/extension/\u0000late XMP")
            ),
            jpegSegment(0xeb, jpegBox("jumb", 1)),
            jpegSegment(0xfe, ascii("late comment")), scanHeader, scan, end
        )

        Assert.assertArrayEquals(join(start, scanHeader, scan, scanHeader, scan, end), clean(input))
    }

    @Test
    @Throws(IOException::class)
    fun jpegPreservesScanDataAfterDefineNumberOfLines() {
        val input: ByteArray = join(
            byteArrayOf(0xff.toByte(), 0xd8.toByte()),
            jpegSegment(0xda, byteArrayOf(1, 1, 0, 0, 63, 0)), byteArrayOf(1, 2, 3),
            jpegSegment(0xdc, byteArrayOf(0, 1)), byteArrayOf(4, 5, 6),
            byteArrayOf(0xff.toByte(), 0xd9.toByte())
        )
        Assert.assertArrayEquals(input, clean(input))
    }

    @Test
    @Throws(IOException::class)
    fun pngRemovesCompressedAndInternationalTextAndC2paAfterImageData() {
        val header: ByteArray = pngChunk("IHDR", ByteArray(13))
        val profile: ByteArray = pngChunk("iCCP", ascii("profile\u0000compressed ICC"))
        val animation: ByteArray = pngChunk("acTL", ByteArray(8))
        val frame: ByteArray = pngChunk("fcTL", ByteArray(26))
        val pixels: ByteArray = pngChunk("IDAT", ByteArray(100000))
        val framePixels: ByteArray = pngChunk("fdAT", ByteArray(20))
        val end: ByteArray = pngChunk("IEND", ByteArray(0))
        val input: ByteArray = join(
            pngSignature(), header,
            pngChunk("eXIf", ascii("private EXIF")),
            pngChunk(
                "iTXt",
                ascii("XML:com.adobe.xmp\u0000\u0000\u0000\u0000\u0000first XMP")
            ),
            profile, animation, frame, pixels,
            pngChunk(
                "iTXt",
                ascii("XML:com.adobe.xmp\u0000\u0001\u0000en\u0000description\u0000compressed XMP")
            ),
            pngChunk("tEXt", ascii("parameters\u0000AI generation parameters")),
            pngChunk("zTXt", ascii("Raw profile type xmp\u0000\u0000compressed XMP")),
            pngChunk("caBX", ascii("C2PA manifest")),
            pngChunk("tIME", ByteArray(7)), framePixels, end, ascii("trailing metadata")
        )

        Assert.assertArrayEquals(
            join(
                pngSignature(), header, profile, animation, frame, pixels,
                framePixels, end
            ), clean(input)
        )
    }

    @Test
    @Throws(IOException::class)
    fun webpRemovesAllMetadataAndUpdatesSizeAndFlagsWithoutChangingAnimation() {
        val extendedHeader = byteArrayOf(0x3e, 0, 0, 0, 1, 0, 0, 1, 0, 0)
        val profile: ByteArray = riffChunk("ICCP", ascii("profile"))
        val animation: ByteArray = riffChunk("ANIM", ByteArray(6))
        val pixels: ByteArray = riffChunk("ANMF", ByteArray(100001))
        val unknown: ByteArray = riffChunk("test", ascii("unknown chunk"))
        val input: ByteArray = webp(
            join(
                riffChunk("VP8X", extendedHeader), profile, animation, pixels,
                riffChunk("EXIF", ascii("Exif\u0000\u0000private data")),
                riffChunk("EXIF", ascii("duplicate EXIF")),
                riffChunk("XMP ", ascii("first XMP")),
                riffChunk("XMP ", ascii("second XMP")),
                riffChunk("C2PA", ascii("manifest")), unknown
            )
        )
        extendedHeader[0] = 0x32
        val expected: ByteArray = webp(
            join(
                riffChunk("VP8X", extendedHeader), profile, animation,
                pixels, unknown
            )
        )

        Assert.assertArrayEquals(
            expected,
            clean(join(input, ascii("trailing metadata")))
        )
    }

    @Test
    @Throws(IOException::class)
    fun webpPreservesSimpleLosslessImageAndOddChunkPadding() {
        val chunk: ByteArray = riffChunk("VP8L", byteArrayOf(1, 2, 3))
        chunk[chunk.size - 1] = 17
        val input: ByteArray = webp(chunk)
        Assert.assertArrayEquals(input, clean(input))
    }

    @Test
    @Throws(IOException::class)
    fun supportsShortReadsWithoutClosingOrFlushingCallerStreams() {
        val input: ByteArray = join(
            pngSignature(), pngChunk("IHDR", ByteArray(13)),
            pngChunk("IDAT", ByteArray(100000)), pngChunk("IEND", ByteArray(0))
        )
        val closed = booleanArrayOf(false, false, false)
        val source: InputStream = object : ByteArrayInputStream(input) {
            @kotlin.jvm.Synchronized
            override fun read(bytes: ByteArray?, offset: Int, length: Int): Int {
                return super.read(bytes, offset, minOf(3, length))
            }

            override fun close() {
                closed[0] = true
            }
        }
        val target: ByteArrayOutputStream = object : ByteArrayOutputStream() {
            override fun close() {
                closed[1] = true
            }

            override fun flush() {
                closed[2] = true
            }
        }
        MetadataCleaner.remove(source, target)

        Assert.assertArrayEquals(input, target.toByteArray())
        Assert.assertFalse(closed[0])
        Assert.assertFalse(closed[1])
        Assert.assertFalse(closed[2])
    }

    @Test
    fun unsupportedFormatDoesNotWriteOutput() {
        for (input in arrayOf<ByteArray?>(
            ascii("GIF89a"), ascii("II*\u0000"), ascii("RIFF\u0000\u0000\u0000\u0000WAVE"),
            ByteArray(0), byteArrayOf(1)
        )) {
            val target = ByteArrayOutputStream()
            Assert.assertThrows<IOException?>(
                IOException::class.java,
                ThrowingRunnable { MetadataCleaner.remove(ByteArrayInputStream(input), target) })
            Assert.assertEquals(0, target.size().toLong())
        }
    }

    @Test
    @Throws(IOException::class)
    fun truncatedImagesAndInvalidLengthsFail() {
        val png: ByteArray = join(
            pngSignature(), pngChunk("IHDR", ByteArray(13)),
            pngChunk("IDAT", ByteArray(10)), pngChunk("IEND", ByteArray(0))
        )
        val webp: ByteArray = webp(riffChunk("VP8L", ByteArray(10)))
        val invalidRiffLength = webp.clone()
        invalidRiffLength[16] = 0xff.toByte()
        invalidRiffLength[17] = 0xff.toByte()
        invalidRiffLength[18] = 0xff.toByte()
        invalidRiffLength[19] = 0xff.toByte()
        for (input in arrayOf<ByteArray?>(
            byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte(), 0xe1.toByte(), 0, 1),
            byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte(), 0xe1.toByte(), 0, 20),
            join(
                byteArrayOf(0xff.toByte(), 0xd8.toByte()),
                jpegSegment(0xda, ByteArray(6)), byteArrayOf(1, 2, 3)
            ),
            png.copyOf(png.size - 1),
            join(pngSignature(), byteArrayOf(0x80.toByte(), 0, 0, 0)),
            join(pngSignature(), pngChunk("IDAT", ByteArray(0))),
            webp.copyOf(webp.size - 1), invalidRiffLength,
            webp(riffChunk("VP8X", ByteArray(9)))
        )) {
            Assert.assertThrows<IOException?>(
                IOException::class.java,
                ThrowingRunnable { clean(input) })
        }
    }

    @Test
    @Throws(IOException::class)
    fun cleaningIsIdempotentForAllSupportedFormats() {
        for (input in arrayOf<ByteArray?>(
            join(
                byteArrayOf(0xff.toByte(), 0xd8.toByte()),
                jpegSegment(0xfe, ascii("comment")),
                byteArrayOf(0xff.toByte(), 0xd9.toByte())
            ),
            join(
                pngSignature(), pngChunk("IHDR", ByteArray(13)),
                pngChunk("tEXt", ascii("private text")),
                pngChunk("IDAT", ByteArray(10)), pngChunk("IEND", ByteArray(0))
            ),
            webp(
                join(
                    riffChunk("VP8L", ByteArray(10)),
                    riffChunk("C2PA", ascii("manifest"))
                )
            )
        )) {
            val cleaned: ByteArray = clean(input)
            Assert.assertArrayEquals(cleaned, clean(cleaned))
        }
    }

    companion object {
        @Throws(IOException::class)
        private fun clean(input: ByteArray?): ByteArray {
            val output = ByteArrayOutputStream()
            MetadataCleaner.remove(ByteArrayInputStream(input), output)
            return output.toByteArray()
        }

        @Throws(IOException::class)
        private fun jpegSegment(marker: Int, payload: ByteArray): ByteArray {
            val bytes = ByteArrayOutputStream()
            val output = DataOutputStream(bytes)
            output.writeByte(0xff)
            output.writeByte(marker)
            output.writeShort(payload.size + 2)
            output.write(payload)
            return bytes.toByteArray()
        }

        @Throws(IOException::class)
        private fun jpegBox(type: String?, sequence: Int): ByteArray {
            val bytes = ByteArrayOutputStream()
            val output = DataOutputStream(bytes)
            output.writeBytes("JP")
            output.writeShort(1)
            output.writeInt(sequence)
            output.writeInt(24)
            output.writeBytes(type)
            output.writeBytes("box data")
            return bytes.toByteArray()
        }

        private fun pngSignature(): ByteArray {
            return byteArrayOf(
                0x89.toByte(),
                'P'.code.toByte(),
                'N'.code.toByte(),
                'G'.code.toByte(),
                13,
                10,
                26,
                10
            )
        }

        @Throws(IOException::class)
        private fun pngChunk(type: String, payload: ByteArray): ByteArray {
            val bytes = ByteArrayOutputStream()
            val output = DataOutputStream(bytes)
            output.writeInt(payload.size)
            output.writeBytes(type)
            output.write(payload)
            val crc = CRC32()
            crc.update(ascii(type))
            crc.update(payload)
            output.writeInt(crc.getValue().toInt())
            return bytes.toByteArray()
        }

        @Throws(IOException::class)
        private fun webp(chunks: ByteArray): ByteArray {
            val output = ByteArrayOutputStream()
            output.write(ascii("RIFF"))
            writeLittleEndianInt(output, chunks.size + 4)
            output.write(ascii("WEBP"))
            output.write(chunks)
            return output.toByteArray()
        }

        @Throws(IOException::class)
        private fun riffChunk(type: String, payload: ByteArray): ByteArray {
            val output = ByteArrayOutputStream()
            output.write(ascii(type))
            writeLittleEndianInt(output, payload.size)
            output.write(payload)
            if ((payload.size and 1) != 0) {
                output.write(0)
            }
            return output.toByteArray()
        }

        private fun writeLittleEndianInt(output: ByteArrayOutputStream, value: Int) {
            for (i in 0..3) {
                output.write((value shr (8 * i)) and 0xff)
            }
        }

        private fun ascii(value: String): ByteArray {
            return value.toByteArray(StandardCharsets.US_ASCII)
        }

        @Throws(IOException::class)
        private fun join(vararg parts: ByteArray): ByteArray {
            val output = ByteArrayOutputStream()
            for (part in parts) {
                output.write(part)
            }
            return output.toByteArray()
        }
    }
}