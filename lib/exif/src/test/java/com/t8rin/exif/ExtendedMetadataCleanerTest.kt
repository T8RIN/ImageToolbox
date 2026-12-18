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
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.Arrays

class ExtendedMetadataCleanerTest {
    @Test
    @Throws(IOException::class)
    fun jxlRemovesExifXmlJumbfCompressedMetadataAndJpegReconstruction() {
        val original = join(
            box("JXL ", byteArrayOf(13, 10, -121, 10)),
            box("ftyp", ascii("jxl ") + ints(0) + ascii("jxl ")),
            box("jxlc", byteArrayOf(-1, 10, 1, 2))
        )
        val metadata: ByteArray = box("Exif", metadataTiff())
        val input: ByteArray = join(
            original, metadata, box("xml ", ascii("private XMP")),
            box("jumb", ascii("private C2PA")),
            box("brob", ascii("Exifcompressed EXIF")),
            box("brob", ascii("xml compressed XMP")),
            box("jbrd", ascii("original JPEG metadata"))
        )
        Assert.assertArrayEquals(original, clean(input))
        val rawCodestream = byteArrayOf(0xff.toByte(), 0x0a, 1, 2, 3, 4)
        Assert.assertArrayEquals(rawCodestream, clean(rawCodestream))
    }

    @Test
    @Throws(IOException::class)
    fun jp2RemovesUuidXmlAssociationsAndIntellectualPropertyMetadata() {
        val original = join(
            box("jP  ", byteArrayOf(13, 10, -121, 10)),
            box("ftyp", ascii("jp2 ") + ints(0) + ascii("jp2 ")),
            box("jp2c", byteArrayOf(-1, 79, -1, 81))
        )
        val input: ByteArray = join(
            original,
            box("uuid", join(ascii("JpgTiffExif->JP2"), metadataTiff())),
            box("uuid", join(ByteArray(16), ascii("private XMP"))),
            box("xml ", ascii("private XMP")),
            box("asoc", box("jumb", ascii("private C2PA"))),
            box("jp2i", ascii("private copyright"))
        )
        Assert.assertArrayEquals(original, clean(input))
    }

    @Test
    @Throws(IOException::class)
    fun tiffRebuildPreservesBothPagesAndRemovesDetachedOldMetadata() {
        val original = ByteBuffer.allocate(70).order(ByteOrder.LITTLE_ENDIAN).apply {
            putShort(0x4949).putShort(42).putInt(8)
            repeat(2) { page ->
                putShort(2)
                putShort(273).putShort(4).putInt(1).putInt(68 + page)
                putShort(279).putShort(4).putInt(1).putInt(1)
                putInt(if (page == 0) 38 else 0)
            }
            put(13).put(42)
        }.array()
        val source = temporary(original)
        var edited: File? = null
        try {
            val bytes = ByteArrayOutputStream()
            ExtendedExifContainer.writeTiff(
                source,
                bytes,
                metadataTiff(),
                mutableSetOf<Int>(700, 315, 52545)
            )
            edited = temporary(bytes.toByteArray())
            bytes.reset()
            ExtendedExifContainer.writeTiff(
                edited,
                bytes,
                metadataTiff(),
                mutableSetOf<Int>(700, 315, 52545)
            )
            val cleaned: ByteArray = clean(bytes.toByteArray())
            Assert.assertFalse(text(cleaned).contains("private metadata"))
            Assert.assertTrue(cleaned.size < bytes.size())
            Assert.assertArrayEquals(tiffPixels(original), tiffPixels(cleaned))
        } finally {
            source.delete()
            if (edited != null) edited.delete()
        }
    }

    @Test
    @Throws(IOException::class)
    fun heifAndAvifEraseMetadataItemsAndKeepMdatAndIdatImageExtents() {
        for (brand in arrayOf("heic", "avif")) {
            for (storage in 0..2) {
                val input: ByteArray = bmff(brand, storage)
                val cleaned: ByteArray = clean(input)
                Assert.assertEquals(input.size.toLong(), cleaned.size.toLong())
                Assert.assertFalse(text(cleaned).contains("private metadata"))
                Assert.assertFalse(text(cleaned).contains("private XMP"))
                Assert.assertFalse(text(cleaned).contains("private C2PA"))
                Assert.assertNull(ExtendedExifContainer.readIsoBmff(cleaned))
                Assert.assertArrayEquals(ascii("compressed image"), imageItem(cleaned))
                Assert.assertArrayEquals(cleaned, clean(cleaned))
            }
        }
    }

    companion object {
        @Throws(IOException::class)
        private fun tiffPixels(bytes: ByteArray): ByteArray {
            val input = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var ifd = input.getInt(4)
            var pages = 0
            val pixels = ByteArrayOutputStream()
            while (ifd != 0) {
                val count = input.getShort(ifd).toInt() and 0xffff
                var offset = 0
                var length = 0
                for (i in 0..<count) {
                    val position = ifd + 2 + 12 * i
                    val tag = input.getShort(position).toInt() and 0xffff
                    if (tag == 273) offset = input.getInt(position + 8)
                    if (tag == 279) length = input.getInt(position + 8)
                }
                Assert.assertTrue(offset > 0 && length > 0)
                pixels.write(bytes, offset, length)
                ifd = input.getInt(ifd + 2 + 12 * count)
                pages++
            }
            Assert.assertEquals(2, pages.toLong())
            return pixels.toByteArray()
        }

        @Throws(IOException::class)
        private fun bmff(brand: String, storage: Int): ByteArray {
            val ftyp: ByteArray =
                box("ftyp", join(ascii(brand), ByteArray(4), ascii("mif1"), ascii(brand)))
            val data: ByteArray =
                join(ascii("compressed image"), metadataTiff(), ascii("private XMP"))
            var meta: ByteArray = meta(brand, storage, 0, data)
            val offset: Int = if (storage == 0)
                ftyp.size + meta.size + 8
            else
                if (storage == 1) 0 else ftyp.size + find(meta, "idat") + 4
            meta = meta(brand, storage, offset, data)
            return join(
                ftyp, meta, if (storage == 0) box("mdat", data) else ByteArray(0),
                box("uuid", join(ByteArray(16), ascii("private C2PA")))
            )
        }

        @Throws(IOException::class)
        private fun meta(brand: String?, storage: Int, offset: Int, data: ByteArray): ByteArray {
            val iinf: ByteArray = box(
                "iinf", join(
                    ByteArray(4), shorts(3),
                    infe(1, if ("avif" == brand) "av01" else "hvc1", "image", ""),
                    infe(2, "Exif", "Exif", ""),
                    infe(3, "mime", "XMP", "application/rdf+xml")
                )
            )
            val locations = ByteArrayOutputStream()
            val output = DataOutputStream(locations)
            output.write(byteArrayOf(1, 0, 0, 0, 0x44, 0))
            output.writeShort(3)
            var position = offset
            val lengths = intArrayOf(
                ascii("compressed image").size, metadataTiff().size,
                ascii("private XMP").size
            )
            for (i in 0..2) {
                output.writeShort(i + 1)
                output.writeShort(if (storage == 1) 1 else 0)
                output.writeShort(0)
                output.writeShort(1)
                output.writeInt(position)
                output.writeInt(lengths[i])
                position += lengths[i]
            }
            val iref: ByteArray = box(
                "iref", join(
                    ByteArray(4),
                    box("cdsc", shorts(2, 1, 1)), box("cdsc", shorts(3, 1, 1))
                )
            )
            val ipma: ByteArray = box(
                "ipma", join(
                    ByteArray(4), ints(3), shorts(1), byteArrayOf(1, 1),
                    shorts(2), byteArrayOf(1, 1), shorts(3), byteArrayOf(1, 1)
                )
            )
            val iprp: ByteArray =
                box("iprp", join(box("ipco", box("colr", ascii("nclxcolor profile"))), ipma))
            return box(
                "meta", join(
                    ByteArray(4), box("pitm", join(ByteArray(4), shorts(1))),
                    iinf, box("iloc", locations.toByteArray()), iref, iprp,
                    if (storage == 0) ByteArray(0) else box("idat", data)
                )
            )
        }

        private fun imageItem(bytes: ByteArray): ByteArray {
            val input = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
            val iloc: Int = find(bytes, "iloc")
            Assert.assertEquals(
                1,
                input.getShort(iloc + 10).toLong()
            ) // Only the image item remains.
            Assert.assertEquals(1, input.getShort(iloc + 12).toLong())
            val method = input.getShort(iloc + 14).toInt()
            var offset = input.getInt(iloc + 20)
            val length = input.getInt(iloc + 24)
            if (method == 1) {
                offset += find(bytes, "idat") + 4
            }
            return Arrays.copyOfRange(bytes, offset, offset + length)
        }

        @Throws(IOException::class)
        private fun infe(id: Int, type: String, name: String, contentType: String?): ByteArray {
            return box(
                "infe", join(
                    byteArrayOf(2, 0, 0, 0),
                    shorts(id, 0),
                    ascii(type),
                    ascii(name + "\u0000"),
                    if ("mime" == type) ascii(contentType + "\u0000") else ByteArray(0)
                )
            )
        }

        private fun metadataTiff(): ByteArray {
            val privateData: ByteArray = ascii("private metadata\u0000")
            val bytes = ByteBuffer.allocate(64 + privateData.size).order(ByteOrder.LITTLE_ENDIAN)
            bytes.put(byteArrayOf('I'.code.toByte(), 'I'.code.toByte(), 42, 0)).putInt(8)
                .putShort(3.toShort())
            for (tag in intArrayOf(315, 700, 52545)) {
                bytes.putShort(tag.toShort()).putShort(1.toShort()).putInt(privateData.size)
                    .putInt(64)
            }
            bytes.putInt(0)
            bytes.position(64)
            bytes.put(privateData)
            return bytes.array()
        }

        @Throws(IOException::class)
        private fun clean(bytes: ByteArray?): ByteArray {
            val source: File = temporary(bytes)
            try {
                val output = ByteArrayOutputStream()
                MetadataCleaner.remove(source, output)
                return output.toByteArray()
            } finally {
                source.delete()
            }
        }

        @Throws(IOException::class)
        private fun temporary(bytes: ByteArray?): File {
            val file = File.createTempFile("metadata-test", ".tmp")
            Files.write(file.toPath(), bytes)
            return file
        }

        private fun find(bytes: ByteArray, value: String): Int {
            val position: Int = text(bytes).indexOf(value)
            Assert.assertTrue(value, position >= 0)
            return position
        }

        @Throws(IOException::class)
        private fun box(type: String, payload: ByteArray): ByteArray {
            return join(ints(payload.size + 8), ascii(type), payload)
        }

        private fun ints(vararg values: Int): ByteArray {
            val bytes = ByteBuffer.allocate(values.size * 4)
            for (value in values) bytes.putInt(value)
            return bytes.array()
        }

        private fun shorts(vararg values: Int): ByteArray {
            val bytes = ByteBuffer.allocate(values.size * 2)
            for (value in values) bytes.putShort(value.toShort())
            return bytes.array()
        }

        private fun ascii(value: String): ByteArray {
            return value.toByteArray(StandardCharsets.ISO_8859_1)
        }

        private fun text(value: ByteArray): String {
            return String(value, StandardCharsets.ISO_8859_1)
        }

        @Throws(IOException::class)
        private fun join(vararg parts: ByteArray): ByteArray {
            val output = ByteArrayOutputStream()
            for (part in parts) output.write(part)
            return output.toByteArray()
        }
    }
}