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

package com.t8rin.imagetoolbox.core.data.image.utils.compressor

import android.graphics.Bitmap
import android.system.Os
import java.io.FileDescriptor
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal fun ByteArray.withJpegColorInfo(source: Bitmap): ByteArray {
    val profile = source.colorProfile()?.toIccSegment()
    val gainmap = source.gainmapSample(Bitmap.CompressFormat.JPEG)?.readJpegGainmap()
    if (profile == null && gainmap == null) return this

    val header = jpegHeader() ?: return this
    val scanOffset = header.lastOrNull()?.end ?: 2
    val retained = header.filterNot { segment ->
        (profile != null && segment.matches(this, APP2, ICC_SIGNATURE)) ||
                (gainmap != null && segment.isGainmapMetadata(this))
    }
    val primarySize = 2 + retained.sumOf { it.size } + (profile?.size ?: 0) +
            (gainmap?.metadataSize ?: 0) + size - scanOffset

    return ByteBuffer.allocate(primarySize + (gainmap?.length ?: 0)).apply {
        put(this@withJpegColorInfo, 0, 2)
        retained.forEach { put(this@withJpegColorInfo, it.start, it.size) }
        profile?.let { put(it) }
        gainmap?.writeMetadata(this, primarySize)
        put(this@withJpegColorInfo, scanOffset, size - scanOffset)
        gainmap?.let { put(it.sample, it.offset, it.length) }
    }.array()
}

private data class JpegGainmap(
    val sample: ByteArray,
    val offset: Int,
    val length: Int,
    val mpf: JpegSegment,
    val tiff: ByteBuffer,
    val entriesOffset: Int,
    val metadata: List<JpegSegment>
) {
    val metadataSize: Int get() = metadata.sumOf { it.size } + mpf.size

    fun writeMetadata(out: ByteBuffer, primarySize: Int) {
        metadata.forEach { out.put(sample, it.start, it.size) }
        // MP offsets are relative to the TIFF header inside APP2.
        val tiffOffset = out.position() + mpf.payload - mpf.start + MPF_SIGNATURE.size
        tiff.putInt(entriesOffset + 4, primarySize)
        tiff.putInt(entriesOffset + 24, primarySize - tiffOffset)
        out.put(sample, mpf.start, mpf.size)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as JpegGainmap

        if (offset != other.offset) return false
        if (length != other.length) return false
        if (entriesOffset != other.entriesOffset) return false
        if (!sample.contentEquals(other.sample)) return false
        if (mpf != other.mpf) return false
        if (tiff != other.tiff) return false
        if (metadata != other.metadata) return false
        if (metadataSize != other.metadataSize) return false

        return true
    }

    override fun hashCode(): Int {
        var result = offset
        result = 31 * result + length
        result = 31 * result + entriesOffset
        result = 31 * result + sample.contentHashCode()
        result = 31 * result + mpf.hashCode()
        result = 31 * result + tiff.hashCode()
        result = 31 * result + metadata.hashCode()
        result = 31 * result + metadataSize
        return result
    }
}

private fun ByteArray.readJpegGainmap(): JpegGainmap? {
    val header = jpegHeader() ?: return null
    val mpf = header.firstOrNull { it.matches(this, APP2, MPF_SIGNATURE) } ?: return null
    val tiffStart = mpf.payload + MPF_SIGNATURE.size
    val tiff = ByteBuffer.wrap(this, tiffStart, mpf.end - tiffStart).slice()
    val entries = tiff.mpEntriesOffset() ?: return null
    val relativeOffset = tiff.getInt(entries + 24)
    val length = tiff.getInt(entries + 20)
    if (relativeOffset !in 0..size - tiffStart) return null
    val offset = tiffStart + relativeOffset
    if (offset < mpf.end || length !in 2..size - offset || unsignedShort(offset) != SOI) return null

    return JpegGainmap(
        sample = this,
        offset = offset,
        length = length,
        mpf = mpf,
        tiff = tiff,
        entriesOffset = entries,
        metadata = header.filter { it != mpf && it.isGainmapMetadata(this) }
    )
}

// EXIF rewrites move the MP index with the auxiliary image, leaving its relative offset valid.
internal fun FileDescriptor.updateJpegPrimarySize() {
    val size = Os.fstat(this).st_size.takeIf { it in 2L..Int.MAX_VALUE.toLong() }?.toInt() ?: return
    val scratch = ByteArray(1)
    val header = jpegHeader(size) { offset ->
        if (Os.pread(this, scratch, 0, 1, offset.toLong()) == 1) scratch[0].toInt() and 0xFF
        else -1
    } ?: return
    val signature = ByteArray(MPF_SIGNATURE.size)
    val mpf = header.firstOrNull { segment ->
        segment.marker == APP2 && signature.size <= segment.end - segment.payload &&
                Os.pread(
                    this,
                    signature,
                    0,
                    signature.size,
                    segment.payload.toLong()
                ) == signature.size &&
                signature.contentEquals(MPF_SIGNATURE)
    } ?: return
    val tiffStart = mpf.payload + MPF_SIGNATURE.size
    val bytes = ByteArray(mpf.end - tiffStart)
    if (Os.pread(this, bytes, 0, bytes.size, tiffStart.toLong()) != bytes.size) return
    val tiff = ByteBuffer.wrap(bytes)
    val entries = tiff.mpEntriesOffset() ?: return
    val auxiliary = tiffStart.toLong() + tiff.getInt(entries + 24)
    val length = tiff.getInt(entries + 20)
    if (length < 2 || auxiliary !in mpf.end.toLong()..(size.toLong() - length)) return
    if (tiff.getInt(entries + 4).toLong() == auxiliary) return
    val boundary = ByteArray(4)
    if (Os.pread(this, boundary, 0, boundary.size, auxiliary - 2) != boundary.size ||
        boundary.unsignedShort(0) != EOI || boundary.unsignedShort(2) != SOI
    ) return
    tiff.putInt(entries + 4, auxiliary.toInt())
    check(Os.pwrite(this, bytes, entries + 4, 4, tiffStart.toLong() + entries + 4) == 4)
}

private fun ByteBuffer.mpEntriesOffset(): Int? {
    if (remaining() < 8) return null
    order(
        when (getShort(0).toInt()) {
            0x4949 -> ByteOrder.LITTLE_ENDIAN
            0x4D4D -> ByteOrder.BIG_ENDIAN
            else -> return null
        }
    )
    if (getShort(2).toInt() != 42) return null
    val ifd = getInt(4)
    if (ifd !in 8..limit() - 2) return null
    val count = getShort(ifd).toInt() and 0xFFFF
    if (count > (limit() - ifd - 2) / 12) return null
    val tag = (0 until count).firstNotNullOfOrNull { index ->
        val entry = ifd + 2 + index * 12
        entry.takeIf { (getShort(it).toInt() and 0xFFFF) == MP_ENTRY_TAG }
    } ?: return null
    // Two 16-byte MP entries: the primary and the auxiliary JPEG.
    if (getInt(tag + 4) != 32) return null
    return getInt(tag + 8).takeIf { it in 8..limit() - 32 }
}

private data class JpegSegment(val marker: Int, val start: Int, val payload: Int, val end: Int) {
    val size: Int get() = end - start

    fun matches(jpeg: ByteArray, marker: Int, signature: ByteArray): Boolean =
        this.marker == marker && signature.size <= end - payload &&
                signature.indices.all { jpeg[payload + it] == signature[it] }

    fun isGainmapMetadata(jpeg: ByteArray): Boolean =
        matches(jpeg, APP1, XMP_SIGNATURE) || matches(jpeg, APP2, ISO_GAINMAP_SIGNATURE) ||
                matches(jpeg, APP2, MPF_SIGNATURE)
}

private fun ByteArray.jpegHeader(): List<JpegSegment>? = jpegHeader(size) {
    this[it].toInt() and 0xFF
}

private inline fun jpegHeader(size: Int, byteAt: (Int) -> Int): List<JpegSegment>? {
    if (size < 2 || byteAt(0) != 0xFF || byteAt(1) != 0xD8) return null
    val segments = mutableListOf<JpegSegment>()
    var start = 2
    while (start < size - 1 && byteAt(start) == 0xFF) {
        var markerOffset = start + 1
        while (markerOffset < size && byteAt(markerOffset) == 0xFF) markerOffset++
        if (markerOffset >= size - 2) break
        val marker = byteAt(markerOffset)
        if (marker == SOS) return segments
        val length = (byteAt(markerOffset + 1) shl 8) or byteAt(markerOffset + 2)
        if (length !in 2..size - markerOffset - 1) break
        val end = markerOffset + 1 + length
        segments += JpegSegment(marker, start, markerOffset + 3, end)
        start = end
    }
    return null
}

private fun ByteArray.toIccSegment(): ByteArray {
    val length = ICC_SIGNATURE.size + 4 + size
    require(length <= 0xFFFF)
    return ByteBuffer.allocate(length + 2).apply {
        putShort(0xFFE2.toShort())
        putShort(length.toShort())
        put(ICC_SIGNATURE)
        put(1)
        put(1)
        put(this@toIccSegment)
    }.array()
}

private fun ByteArray.unsignedShort(offset: Int): Int =
    ((this[offset].toInt() and 0xFF) shl 8) or (this[offset + 1].toInt() and 0xFF)

private const val SOI = 0xFFD8
private const val EOI = 0xFFD9
private const val SOS = 0xDA
private const val APP1 = 0xE1
private const val APP2 = 0xE2
private const val MP_ENTRY_TAG = 0xB002
private val ICC_SIGNATURE = "ICC_PROFILE\u0000".encodeToByteArray()
private val MPF_SIGNATURE = "MPF\u0000".encodeToByteArray()
private val XMP_SIGNATURE = "http://ns.adobe.com/xap/1.0/\u0000".encodeToByteArray()
private val ISO_GAINMAP_SIGNATURE = "urn:iso:std:iso:ts:21496:-1\u0000".encodeToByteArray()
