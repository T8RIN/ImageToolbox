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

import com.t8rin.exif.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream

internal object ImageHeaderParser {

    private const val MAX_PROFILE_SIZE = 8 * 1024 * 1024
    private const val BUFFER_SIZE = 64 * 1024
    private const val JPEG = 0xffd8
    private const val EXIF = 0xe1
    private const val ICC = 0xe2

    private val pngSignature = byteArrayOf(0x89.toByte(), 80, 78, 71, 13, 10, 26, 10)
    private val iccPrefix = "ICC_PROFILE\u0000".encodeToByteArray()
    private val iccType = "iCCP".encodeToByteArray()

    fun hasPngSignature(file: File): Boolean = try {
        file.inputStream().use { input ->
            val header = ByteArray(pngSignature.size)
            input.read(header) == header.size && header.contentEquals(pngSignature)
        }
    } catch (_: IOException) {
        false
    }

    fun getOrientation(input: InputStream): Int {
        val data = DataInputStream(input.buffered())
        if (data.readUnsignedShort() == JPEG) {
            data.readJpegSegments(EXIF, null) { segment ->
                val exif =
                    ExifInterface(segment.inputStream(), ExifInterface.STREAM_TYPE_EXIF_DATA_ONLY)
                return exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_UNDEFINED
                )
            }
        }
        return ExifInterface.ORIENTATION_UNDEFINED
    }

    fun copyIccProfileToPng(
        sourcePath: String,
        imageOutputPath: String,
        cancellationSignal: AtomicBoolean? = null
    ) {
        cancellationSignal.ensureActive()
        val data = try {
            DataInputStream(File(sourcePath).inputStream().buffered()).use { input ->
                input.mark(2)
                when (input.readUnsignedShort()) {
                    JPEG -> input.readJpegProfile(cancellationSignal)?.toPngProfile()
                    0x8950 -> {
                        input.reset()
                        input.readPngProfile(cancellationSignal)
                    }

                    0x5249 -> {
                        input.reset()
                        input.readWebpProfile(cancellationSignal)?.toPngProfile()
                    }

                    else -> null
                }
            }
        } catch (_: EOFException) {
            null
        } ?: return

        File(imageOutputPath).insertProfile(data, cancellationSignal)
    }

    private fun DataInputStream.readPngProfile(cancelled: AtomicBoolean?): ByteArray? {
        if (!readData(pngSignature.size).contentEquals(pngSignature)) return null

        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            cancelled.ensureActive()
            val size = readInt()
            if (size < 0) return null
            when (readType()) {
                "iCCP" -> return if (size <= MAX_PROFILE_SIZE) readData(size) else null
                "IDAT", "IEND" -> return null
                else -> copyBytes(size + 4L, buffer, cancelled)
            }
        }
    }

    private fun DataInputStream.readJpegProfile(cancelled: AtomicBoolean?): ByteArray? {
        val parts = mutableMapOf<Int, ByteArray>()
        var expectedCount = 0
        val metadataSize = iccPrefix.size + 2
        readJpegSegments(ICC, cancelled) { segment ->
            if (segment.size < metadataSize || iccPrefix.indices.any { segment[it] != iccPrefix[it] }) {
                return@readJpegSegments
            }
            val index = segment[iccPrefix.size].toInt() and 0xff
            val count = segment[iccPrefix.size + 1].toInt() and 0xff
            if (index > 0 && count > 0) {
                expectedCount = count
                parts[index] = segment.copyOfRange(metadataSize, segment.size)
            }
        }

        if (expectedCount == 0 || parts.size != expectedCount) return null
        val size = parts.values.sumOf { it.size }
        if (size > MAX_PROFILE_SIZE) return null

        val profile = ByteArray(size)
        var offset = 0
        for (index in 1..expectedCount) {
            val part = parts[index] ?: return null
            part.copyInto(profile, offset)
            offset += part.size
        }
        return profile
    }

    private inline fun DataInputStream.readJpegSegments(
        type: Int,
        cancelled: AtomicBoolean?,
        onSegment: (ByteArray) -> Unit
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            cancelled.ensureActive()
            if (read() != 0xff) throw EOFException()
            var marker = read()
            while (marker == 0xff) marker = read()
            when (marker) {
                -1, 0xda, 0xd9 -> return
                0x01, in 0xd0..0xd8 -> continue
            }

            val length = readUnsignedShort() - 2
            if (length < 0) throw EOFException()
            if (marker == type) onSegment(readData(length))
            else copyBytes(length.toLong(), buffer, cancelled)
        }
    }

    private fun DataInputStream.readWebpProfile(cancelled: AtomicBoolean?): ByteArray? {
        if (readType() != "RIFF") return null
        readInt()
        if (readType() != "WEBP") return null

        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            cancelled.ensureActive()
            val type = readType()
            val size = Integer.reverseBytes(readInt())
            if (size < 0) return null
            when (type) {
                "ICCP" -> return if (size <= MAX_PROFILE_SIZE) readData(size) else null
                "VP8 ", "VP8L", "ANIM", "ANMF" -> return null
                else -> copyBytes(size.toLong() + (size and 1), buffer, cancelled)
            }
        }
    }

    private fun ByteArray.toPngProfile(): ByteArray {
        val output = ByteArrayOutputStream()
        output.write("ICC Profile\u0000\u0000".encodeToByteArray())
        DeflaterOutputStream(output).use { it.write(this) }
        return output.toByteArray()
    }

    private fun File.insertProfile(data: ByteArray, cancelled: AtomicBoolean?) {
        val temporary = File.createTempFile("icc_", ".png", parentFile)
        try {
            DataInputStream(inputStream().buffered()).use { input ->
                DataOutputStream(temporary.outputStream().buffered()).use { output ->
                    if (!input.readData(pngSignature.size).contentEquals(pngSignature)) return
                    output.write(pngSignature)

                    val buffer = ByteArray(BUFFER_SIZE)
                    var inserted = false
                    while (true) {
                        cancelled.ensureActive()
                        val size = input.readInt()
                        if (size < 0) return
                        val type = input.readType()

                        if (!inserted && type == "IDAT") {
                            output.writeProfile(data)
                            inserted = true
                        }
                        when (type) {
                            "iCCP", "sRGB", "gAMA", "cHRM" -> input.copyBytes(
                                size + 4L,
                                buffer,
                                cancelled
                            )

                            else -> {
                                output.writeInt(size)
                                output.writeBytes(type)
                                input.copyBytes(size + 4L, buffer, cancelled, output)
                            }
                        }
                        if (type == "IEND") break
                    }
                    if (!inserted) return
                }
            }

            cancelled.ensureActive()
            if (!temporary.renameTo(this)) {
                throw IOException("Unable to replace PNG after copying its ICC profile")
            }
        } catch (_: EOFException) {
            return
        } finally {
            temporary.delete()
        }
    }

    private fun DataOutputStream.writeProfile(data: ByteArray) {
        writeInt(data.size)
        write(iccType)
        write(data)
        val crc = CRC32()
        crc.update(iccType)
        crc.update(data)
        writeInt(crc.value.toInt())
    }

    private fun DataInputStream.readType(): String = readData(4).decodeToString()

    private fun DataInputStream.readData(size: Int): ByteArray = ByteArray(size).also(::readFully)

    private fun DataInputStream.copyBytes(
        size: Long,
        buffer: ByteArray,
        cancelled: AtomicBoolean?,
        output: OutputStream? = null
    ) {
        var remaining = size
        while (remaining > 0) {
            cancelled.ensureActive()
            val count = minOf(remaining, buffer.size.toLong()).toInt()
            readFully(buffer, 0, count)
            output?.write(buffer, 0, count)
            remaining -= count
        }
    }

    private fun AtomicBoolean?.ensureActive() {
        if (this?.get() == true) throw InterruptedIOException("ICC copy cancelled")
    }
}