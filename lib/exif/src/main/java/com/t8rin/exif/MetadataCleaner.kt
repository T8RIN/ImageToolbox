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

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

/**
 * Container metadata removal; compressed image data is copied verbatim.
 */
internal object MetadataCleaner {
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(),
        'P'.code.toByte(),
        'N'.code.toByte(),
        'G'.code.toByte(),
        0x0d,
        0x0a,
        0x1a,
        0x0a
    )
    private val EXIF_IDENTIFIER: ByteArray = "Exif\u0000\u0000"
        .toByteArray(StandardCharsets.US_ASCII)
    private val ICC_IDENTIFIER = "ICC_PROFILE\u0000".encodeToByteArray()
    private val XMP_IDENTIFIER: ByteArray = "http://ns.adobe.com/xap/1.0/\u0000"
        .toByteArray(StandardCharsets.US_ASCII)
    private val EXTENDED_XMP_IDENTIFIER: ByteArray = "http://ns.adobe.com/xmp/extension/\u0000"
        .toByteArray(StandardCharsets.US_ASCII)
    private val BUFFER_SIZE = 64 * 1024

    @Throws(IOException::class)
    fun remove(source: File?, output: OutputStream) {
        var signature = ByteArray(512)
        DataInputStream(FileInputStream(source)).use { input ->
            var length = 0
            while (length < signature.size) {
                val count = input.read(signature, length, signature.size - length)
                if (count <= 0) break

                length += count
            }
            signature = signature.copyOf(length)
        }
        if (ExtendedExifContainer.isTiff(signature)) {
            ExtendedExifContainer.clearTiffMetadata(source, output)
        } else if (ExtendedExifContainer.isJxl(signature)) {
            ExtendedExifContainer.clearBoxMetadata(source, output, true)
        } else if (ExtendedExifContainer.isJp2(signature)) {
            ExtendedExifContainer.clearBoxMetadata(source, output, false)
        } else if (ExtendedExifContainer.detectIsoBmffImageType(signature)
            != ExtendedExifContainer.ISO_BMFF_TYPE_UNKNOWN
        ) {
            ExtendedExifContainer.clearIsoBmffMetadata(source, output)
        } else {
            FileInputStream(source).use { input ->
                remove(input, output)
            }
        }
    }

    @Throws(IOException::class)
    fun remove(input: InputStream?, output: OutputStream) {
        val data = DataInputStream(BufferedInputStream(input, BUFFER_SIZE))
        val signature = data.readUnsignedShort()
        if (signature == 0xffd8) {
            removeJpeg(data, output)
        } else if (signature == 0x8950) {
            val rest = ByteArray(6)
            data.readFully(rest)
            require(
                rest.contentEquals(PNG_SIGNATURE.copyOfRange(2, 8)),
                "Invalid PNG signature"
            )
            removePng(data, output)
        } else if (signature == 0x5249) {
            require(data.readUnsignedShort() == 0x4646, "Invalid RIFF signature")
            val size = readLittleEndianInt(data)
            require("WEBP" == readType(data), "Unsupported RIFF format")
            removeWebp(data, output, size)
        } else {
            throw IOException("Metadata removal supports JPEG, PNG and WebP only")
        }
    }

    @Throws(IOException::class)
    fun removeJpeg(
        input: DataInputStream,
        output: OutputStream,
        forEmbedding: Boolean = false
    ): Pair<Int, ByteArray?> {
        var orientation = ExifInterface.ORIENTATION_NORMAL
        var profileParts = emptyArray<ByteArray?>()
        output.write(0xff)
        output.write(0xd8)
        var marker = readJpegMarker(input, output)
        while (true) {
            if (marker == 0xd9) {
                output.write(0xff)
                output.write(marker)
                return orientation to profileParts.joinProfile()
            }
            require(marker != 0xd8 && marker != 0, "Invalid JPEG marker")
            if (marker == 0x01 || (marker >= 0xd0 && marker <= 0xd7)) {
                output.write(0xff)
                output.write(marker)
                marker = readJpegMarker(input, output)
                continue
            }
            val length = input.readUnsignedShort()
            require(length >= 2, "Invalid JPEG segment length")
            val payload = ByteArray(length - 2)
            input.readFully(payload)
            val keep = if (forEmbedding && marker in 0xe0..0xef) {
                if (marker == 0xe1 && startsWith(payload, EXIF_IDENTIFIER)) {
                    val value = ExifInterface(
                        payload.inputStream(),
                        ExifInterface.STREAM_TYPE_EXIF_DATA_ONLY
                    ).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_UNDEFINED
                    )
                    if (value in ExifInterface.ORIENTATION_NORMAL..ExifInterface.ORIENTATION_ROTATE_270) {
                        orientation = value
                    }
                } else if (marker == 0xe2 && startsWith(payload, ICC_IDENTIFIER)) {
                    val offset = ICC_IDENTIFIER.size
                    require(payload.size > offset + 2, "Invalid JPEG ICC segment")
                    val index = payload[offset].toInt() and 0xff
                    val count = payload[offset + 1].toInt() and 0xff
                    if (profileParts.isEmpty()) profileParts = arrayOfNulls(count)
                    require(
                        count == profileParts.size && index in 1..count && profileParts[index - 1] == null,
                        "Invalid JPEG ICC sequence"
                    )
                    profileParts[index - 1] = payload
                }
                when (marker) {
                    0xe0 -> payload.size == 14 && startsWith(
                        payload,
                        "JFIF\u0000".encodeToByteArray()
                    )

                    0xee -> payload.size == 12 && startsWith(payload, "Adobe".encodeToByteArray())
                    else -> false
                }
            } else when (marker) {
                0xfe, 0xed -> false
                0xe1 -> !startsWith(payload, EXIF_IDENTIFIER) &&
                        !startsWith(payload, XMP_IDENTIFIER) &&
                        !startsWith(payload, EXTENDED_XMP_IDENTIFIER)

                0xeb -> payload.size < 16 || payload[0] != 'J'.code.toByte() ||
                        payload[1] != 'P'.code.toByte() || payload.decodeToString(12, 16) != "jumb"

                else -> true
            }
            if (keep) {
                output.write(0xff)
                output.write(marker)
                output.write(length shr 8)
                output.write(length)
                output.write(payload)
            }
            // Walk all scans, including markers between progressive scans. Copying everything
            // after the first SOS would leave metadata placed later in the JPEG behind.
            marker = if (marker == 0xda || marker == 0xdc)
                copyJpegScan(input, output)
            else
                readJpegMarker(input, output)
        }
    }

    private fun Array<ByteArray?>.joinProfile(): ByteArray? {
        if (isEmpty()) return null
        val offset = ICC_IDENTIFIER.size + 2
        val parts = requireNoNulls()
        val profile = ByteArray(parts.sumOf { it.size - offset })
        var position = 0
        for (part in parts) {
            part.copyInto(profile, position, offset)
            position += part.size - offset
        }
        return profile
    }

    @Throws(IOException::class)
    private fun readJpegMarker(input: DataInputStream, output: OutputStream): Int {
        require(input.readUnsignedByte() == 0xff, "Invalid JPEG marker")
        var marker = input.readUnsignedByte()
        while (marker == 0xff) {
            output.write(0xff)
            marker = input.readUnsignedByte()
        }
        return marker
    }

    @Throws(IOException::class)
    private fun copyJpegScan(input: DataInputStream, output: OutputStream): Int {
        while (true) {
            val value = input.readUnsignedByte()
            if (value != 0xff) {
                output.write(value)
                continue
            }
            var marker = input.readUnsignedByte()
            while (marker == 0xff) {
                output.write(0xff)
                marker = input.readUnsignedByte()
            }
            if (marker == 0 || marker == 0x01 || (marker >= 0xd0 && marker <= 0xd7)) {
                output.write(0xff)
                output.write(marker)
            } else {
                return marker
            }
        }
    }

    @Throws(IOException::class)
    private fun removePng(input: DataInputStream, output: OutputStream) {
        output.write(PNG_SIGNATURE)
        val buffer = ByteArray(BUFFER_SIZE)
        var firstChunk = true
        var hasImageData = false
        while (true) {
            val length = input.readInt()
            require(length >= 0, "Invalid PNG chunk length")
            val type = readType(input)
            if (firstChunk) {
                require("IHDR" == type && length == 13, "Invalid PNG header")
                firstChunk = false
            }
            val metadata = "eXIf" == type || "caBX" == type
                    || "tEXt" == type || "zTXt" == type || "iTXt" == type
                    || "tIME" == type
            if (!metadata) {
                writeBigEndianInt(output, length)
                writeType(output, type)
            }
            transfer(input, if (metadata) null else output, length.toLong() + 4, buffer)
            hasImageData = hasImageData or ("IDAT" == type)
            if ("IEND" == type) {
                require(length == 0 && hasImageData, "Invalid PNG end chunk")
                return
            }
        }
    }

    @Throws(IOException::class)
    private fun removeWebp(input: DataInputStream, output: OutputStream, riffSize: Long) {
        require(riffSize >= 4, "Invalid WebP RIFF size")
        val chunks = File.createTempFile("webp-metadata", ".tmp")
        try {
            val buffer = ByteArray(BUFFER_SIZE)
            BufferedOutputStream(FileOutputStream(chunks)).use { body ->
                var remaining = riffSize - 4
                while (remaining > 0) {
                    require(remaining >= 8, "Truncated WebP chunk header")
                    val type = readType(input)
                    val length = readLittleEndianInt(input)
                    val paddedLength = length + (length and 1L)
                    require(paddedLength <= remaining - 8, "Invalid WebP chunk length")
                    val metadata = "EXIF" == type || "XMP " == type
                            || "C2PA" == type
                    if (!metadata) {
                        writeType(body, type)
                        writeLittleEndianInt(body, length)
                    }
                    if ("VP8X" == type) {
                        require(length == 10L, "Invalid WebP VP8X length")
                        body.write(input.readUnsignedByte() and 0x0c.inv()) // Clear EXIF and XMP flags.
                        transfer(input, body, paddedLength - 1, buffer)
                    } else {
                        transfer(input, if (metadata) null else body, paddedLength, buffer)
                    }
                    remaining -= 8 + paddedLength
                }
            }
            writeType(output, "RIFF")
            writeLittleEndianInt(output, chunks.length() + 4)
            writeType(output, "WEBP")
            FileInputStream(chunks).use { body ->
                transfer(body, output, chunks.length(), buffer)
            }
        } finally {
            chunks.delete()
        }
    }

    @Throws(IOException::class)
    private fun transfer(
        input: InputStream,
        output: OutputStream?,
        length: Long,
        buffer: ByteArray
    ) {
        var length = length
        while (length > 0) {
            var count = input.read(buffer, 0, minOf(length, buffer.size.toLong()).toInt())
            if (count < 0) {
                throw EOFException("Truncated image data")
            }
            if (count == 0) {
                val value = input.read()
                if (value < 0) {
                    throw EOFException("Truncated image data")
                }
                buffer[0] = value.toByte()
                count = 1
            }
            if (output != null) {
                output.write(buffer, 0, count)
            }
            length -= count.toLong()
        }
    }

    private fun startsWith(bytes: ByteArray, prefix: ByteArray): Boolean {
        if (bytes.size < prefix.size) {
            return false
        }
        for (i in prefix.indices) {
            if (bytes[i] != prefix[i]) {
                return false
            }
        }
        return true
    }

    @Throws(IOException::class)
    private fun readType(input: DataInputStream): String {
        val bytes = ByteArray(4)
        input.readFully(bytes)
        return String(bytes, StandardCharsets.ISO_8859_1)
    }

    @Throws(IOException::class)
    private fun writeType(output: OutputStream, type: String) {
        output.write(type.toByteArray(StandardCharsets.ISO_8859_1))
    }

    @Throws(IOException::class)
    private fun readLittleEndianInt(input: DataInputStream): Long {
        return Integer.reverseBytes(input.readInt()).toLong() and 0xffffffffL
    }

    @Throws(IOException::class)
    private fun writeLittleEndianInt(output: OutputStream, value: Long) {
        for (i in 0..3) {
            output.write((value shr (8 * i)).toInt() and 0xff)
        }
    }

    @Throws(IOException::class)
    private fun writeBigEndianInt(output: OutputStream, value: Int) {
        for (i in 3 downTo 0) {
            output.write((value shr (8 * i)) and 0xff)
        }
    }

    @Throws(IOException::class)
    private fun require(condition: Boolean, message: String?) {
        if (!condition) {
            throw IOException(message)
        }
    }
}

fun InputStream.copyJpegWithoutMetadata(output: OutputStream): Pair<Int, ByteArray?> {
    val input = DataInputStream(buffered())
    require(input.readUnsignedShort() == 0xffd8) { "Invalid JPEG signature" }
    return MetadataCleaner.removeJpeg(
        input = input,
        output = output,
        forEmbedding = true
    )
}