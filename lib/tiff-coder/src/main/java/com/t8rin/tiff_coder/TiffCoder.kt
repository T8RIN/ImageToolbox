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

@file:Suppress("UsePropertyAccessSyntax")

package com.t8rin.tiff_coder

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.Rect
import android.os.Build
import androidx.core.graphics.createBitmap
import org.beyka.tiffbitmapfactory.CompressionScheme
import org.beyka.tiffbitmapfactory.DecodeArea
import org.beyka.tiffbitmapfactory.Orientation
import org.beyka.tiffbitmapfactory.Photometric
import org.beyka.tiffbitmapfactory.Tiff16
import org.beyka.tiffbitmapfactory.TiffBitmapFactory
import org.beyka.tiffbitmapfactory.TiffSaver
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream

object TiffCoder {

    @JvmStatic
    fun isTiff(file: File): Boolean = runCatching {
        if (!file.isFile || file.length() < CLASSIC_HEADER_SIZE) return@runCatching false
        RandomAccessFile(file, "r").use { input ->
            val header = ByteArray(BIG_TIFF_HEADER_SIZE)
            val read = input.read(header)
            if (read < CLASSIC_HEADER_SIZE) return@use false
            val order = when {
                header[0] == 0x49.toByte() && header[1] == 0x49.toByte() -> ByteOrder.LITTLE_ENDIAN
                header[0] == 0x4d.toByte() && header[1] == 0x4d.toByte() -> ByteOrder.BIG_ENDIAN
                else -> return@use false
            }
            val buffer = ByteBuffer.wrap(header).order(order)
            when (buffer.getShort(2).toInt() and 0xffff) {
                CLASSIC_MAGIC -> {
                    val offset = buffer.getInt(4).toLong() and 0xffff_ffffL
                    offset >= CLASSIC_HEADER_SIZE && offset < file.length()
                }

                BIG_TIFF_MAGIC -> {
                    if (read < BIG_TIFF_HEADER_SIZE ||
                        (buffer.getShort(4).toInt() and 0xffff) != 8 ||
                        buffer.getShort(6).toInt() != 0
                    ) return@use false
                    val offset = buffer.getLong(8)
                    offset >= BIG_TIFF_HEADER_SIZE && offset < file.length()
                }

                else -> false
            }
        }
    }.getOrDefault(false)

    @JvmStatic
    fun pageCount(file: File): Int = scanDirectories(file)

    /** Directory numbers of actual pages, excluding reduced-resolution previews. */
    fun pageIndices(file: File): List<Int> {
        val pages = mutableListOf<Int>()
        return if (scanDirectories(file, pages) == 0) emptyList() else pages
    }

    private fun scanDirectories(file: File, pages: MutableList<Int>? = null): Int = runCatching {
        RandomAccessFile(file, "r").use { input ->
            val order = readByteOrder(input) ?: return@use 0
            val magic = input.readUnsignedShort(order)
            val bigTiff = magic == BIG_TIFF_MAGIC
            if (magic != CLASSIC_MAGIC && !bigTiff) return@use 0
            val offset = if (bigTiff) {
                if (input.readUnsignedShort(order) != 8 ||
                    input.readUnsignedShort(order) != 0
                ) return@use 0
                input.readLong(order)
            } else {
                input.readUnsignedInt(order)
            }
            countDirectories(input, offset, bigTiff, order, pages)
        }
    }.getOrDefault(0)

    @JvmStatic
    @JvmOverloads
    fun decode(
        file: File,
        page: Int = 0,
        sampleSize: Int = 1,
        applyOrientation: Boolean = true,
        config: TiffBitmapFactory.ImageConfig = TiffBitmapFactory.ImageConfig.ARGB_8888
    ): Bitmap? {
        val bounds = readBounds(file, page.coerceAtLeast(0)) ?: return null
        return decodePage(
            file,
            bounds,
            sampleSize.coerceAtLeast(1).takeHighestOneBit(),
            applyOrientation,
            config
        )
    }

    fun readBounds(file: File, page: Int): TiffBitmapFactory.Options? {
        if (page !in 0 until pageCount(file)) return null
        val bounds = TiffBitmapFactory.Options().apply {
            inDirectoryNumber = page
            inJustDecodeBounds = true
            inThrowException = false
            inAvailableMemory = MAX_DECODE_BYTES
        }
        runCatching { decodeLocalFile(file, bounds) }.onFailure { return null }
        return bounds.takeIf { it.outWidth > 0 && it.outHeight > 0 }
    }

    /** Regions use the stored pixel coordinates. The pager applies orientation when drawing. */
    fun regionDecoder(
        file: File,
        bounds: TiffBitmapFactory.Options
    ): ((Rect, Int) -> Bitmap?)? {
        val highPrecision = bounds.has16BitColor()
        if (bounds.outBitsPerSample > 8 && (!highPrecision || Build.VERSION.SDK_INT < 26)) return null
        val space = if (Build.VERSION.SDK_INT >= 26) {
            runCatching { readColorInfo(file, bounds.inDirectoryNumber, false) }
                .getOrNull()?.profile?.let(::readColorSpace)
        } else null

        return { region, sample ->
            if (Build.VERSION.SDK_INT >= 26 && highPrecision) {
                decode16(file, bounds, sample, false, space, region)
            } else {
                bounds.inJustDecodeBounds = false
                bounds.inUseOrientationTag = false
                bounds.inSampleSize = sample
                bounds.inDecodeArea =
                    DecodeArea(region.left, region.top, region.width(), region.height())
                decodeLocalFile(file, bounds)?.also { bitmap ->
                    if (Build.VERSION.SDK_INT >= 29 && space != null) bitmap.setColorSpace(space)
                }
            }
        }
    }

    private fun TiffBitmapFactory.Options.has16BitColor() = outBitsPerSample == 16 &&
            (outPhotometric == Photometric.RGB || outPhotometric == Photometric.MINISBLACK ||
                    outPhotometric == Photometric.MINISWHITE)

    internal fun decodePage(
        file: File,
        bounds: TiffBitmapFactory.Options,
        sampleSize: Int,
        applyOrientation: Boolean = true,
        config: TiffBitmapFactory.ImageConfig = TiffBitmapFactory.ImageConfig.ARGB_8888
    ): Bitmap? {
        val color = if (Build.VERSION.SDK_INT >= 26) {
            runCatching { readColorInfo(file, bounds.inDirectoryNumber) }.getOrNull()
        } else null
        val bitmap = if (Build.VERSION.SDK_INT >= 26 && bounds.has16BitColor() &&
            config == TiffBitmapFactory.ImageConfig.ARGB_8888
        ) {
            decode16(
                file,
                bounds,
                sampleSize,
                applyOrientation,
                color?.profile?.let(::readColorSpace)
            )
                ?: return null
        } else {
            bounds.inJustDecodeBounds = false
            bounds.inSampleSize = sampleSize
            bounds.inUseOrientationTag = applyOrientation
            bounds.inPreferredConfig = config
            // Use the block reader when the full raster would exceed the decoder budget.
            if (bounds.outImageOrientation == Orientation.TOP_LEFT &&
                bounds.outWidth.toLong() * bounds.outHeight > MAX_DECODE_BYTES / 4
            ) {
                bounds.inDecodeArea = DecodeArea(0, 0, bounds.outWidth, bounds.outHeight)
            }
            val decoded = runCatching { decodeLocalFile(file, bounds) }.getOrNull() ?: return null
            if (Build.VERSION.SDK_INT >= 29) {
                color?.profile?.let(::readColorSpace)?.let { space ->
                    runCatching { decoded.setColorSpace(space) }
                }
            }
            decoded
        }
        if (Build.VERSION.SDK_INT >= 34 && color?.gainmap != null) {
            restoreGainmap(bitmap, color.gainmap)
        }
        return bitmap
    }

    @androidx.annotation.RequiresApi(26)
    private fun decode16(
        file: File,
        bounds: TiffBitmapFactory.Options,
        sample: Int,
        applyOrientation: Boolean,
        colorSpace: ColorSpace?,
        region: Rect? = null
    ): Bitmap? {
        val swap = region == null && !applyOrientation && bounds.outImageOrientation in setOf(
            Orientation.LEFT_TOP, Orientation.RIGHT_TOP, Orientation.RIGHT_BOT, Orientation.LEFT_BOT
        )
        val sourceWidth = region?.width() ?: if (swap) bounds.outHeight else bounds.outWidth
        val sourceHeight = region?.height() ?: if (swap) bounds.outWidth else bounds.outHeight
        if (sample <= 0 || sourceWidth <= 0 || sourceHeight <= 0) return null
        val width = (sourceWidth - 1) / sample + 1
        val height = (sourceHeight - 1) / sample + 1
        val limit = bounds.inAvailableMemory
        if (width.toLong() * height > limit / 8) return null
        val space = colorSpace ?: ColorSpace.get(ColorSpace.Named.SRGB)
        val output = createBitmap(width, height, Bitmap.Config.RGBA_F16, true, space)
        val decoded = if (region == null) {
            Tiff16.decode(
                file.path,
                bounds.inDirectoryNumber,
                output,
                sample,
                applyOrientation,
                limit
            )
        } else {
            Tiff16.decodeRegion(
                file.path, bounds.inDirectoryNumber, output, sample,
                region.left, region.top, region.right, region.bottom, limit
            )
        }
        if (decoded) return output
        output.recycle()
        return null
    }

    // Only app-owned files are passed here. The native FD overload closes the descriptor.
    @Suppress("DEPRECATION")
    private fun decodeLocalFile(file: File, options: TiffBitmapFactory.Options): Bitmap? =
        TiffBitmapFactory.decodeFile(file, options)

    /** Pass zero for a new file, then append consecutive pages in order. */
    @JvmStatic
    fun savePage(
        file: File,
        bitmap: Bitmap,
        page: Int,
        compression: CompressionScheme,
        iccProfile: ByteArray?
    ) {
        require(page in 0 until MAX_DIRECTORIES)
        val highPrecision = Build.VERSION.SDK_INT >= 26 && compression.supports16Bit() &&
                (bitmap.config == Bitmap.Config.RGBA_F16 ||
                        Build.VERSION.SDK_INT >= 33 && bitmap.config == Bitmap.Config.RGBA_1010102)
        val config = if (highPrecision) Bitmap.Config.RGBA_F16 else Bitmap.Config.ARGB_8888
        val image = if (bitmap.config == config) bitmap else bitmap.copy(config, false)
        try {
            if (highPrecision) {
                check(Tiff16.save(file.path, image, page > 0, Tiff16.compressionValue(compression)))
            } else {
                val options = TiffSaver.SaveOptions().apply {
                    compressionScheme = compression
                    orientation = Orientation.TOP_LEFT
                }
                val saved = if (page == 0) TiffSaver.saveBitmap(file, image, options)
                else TiffSaver.appendBitmap(file, image, options)
                check(saved)
            }
        } finally {
            if (image !== bitmap) image.recycle()
        }

        if (compression == CompressionScheme.CCITTRLE ||
            compression == CompressionScheme.CCITTFAX3 ||
            compression == CompressionScheme.CCITTFAX4
        ) return

        writeColorInfo(file, page, iccProfile, encodeGainmap(bitmap), associatedAlpha = true)
    }

    private fun CompressionScheme.supports16Bit() = this == CompressionScheme.NONE ||
            this == CompressionScheme.LZW || this == CompressionScheme.PACKBITS ||
            this == CompressionScheme.DEFLATE || this == CompressionScheme.ADOBE_DEFLATE

    /** Preserve all source samples when assembling a document without editing the pixels. */
    fun copy16BitPage(
        source: File,
        sourcePage: Int,
        file: File,
        page: Int,
        compression: CompressionScheme
    ): Boolean {
        require(page in 0 until MAX_DIRECTORIES && source.canonicalFile != file.canonicalFile)
        if (!compression.supports16Bit() || readBounds(
                source,
                sourcePage
            )?.has16BitColor() != true
        ) return false
        check(
            Tiff16.copyPage(
                source.path, sourcePage, file.path, page > 0,
                Tiff16.compressionValue(compression), MAX_DECODE_BYTES
            )
        )
        readColorInfo(source, sourcePage)?.let {
            writeColorInfo(file, page, it.profile, it.gainmap, associatedAlpha = false)
        }
        return true
    }

    @JvmStatic
    @JvmOverloads
    fun writeIccProfile(file: File, profile: ByteArray, page: Int = 0) {
        require(page in 0 until MAX_DIRECTORIES)
        writeColorInfo(file, page, profile, null, associatedAlpha = false)
    }

    private fun writeColorInfo(
        file: File,
        page: Int,
        profile: ByteArray?,
        gainmap: ByteArray?,
        associatedAlpha: Boolean
    ) {
        require(profile == null || profile.size in 128..MAX_PROFILE_BYTES)
        RandomAccessFile(file, "rw").use { output ->
            val order = checkNotNull(readByteOrder(output))
            check(output.readUnsignedShort(order) == CLASSIC_MAGIC)
            val directory = output.directoryAt(page, order)
            val entries = directory.entries.toMutableList()
            fun addData(id: Int, bytes: ByteArray) {
                val offset = alignOffset(output.length())
                check(offset + bytes.size <= 0xffff_ffffL)
                output.seek(offset)
                output.write(bytes)
                entries.removeAll { tag(it, order) == id }
                entries += ByteBuffer.allocate(12).order(order).apply {
                    putShort(id.toShort())
                    putShort(7)
                    putInt(bytes.size)
                    putInt(offset.toInt())
                }.array()
            }
            if (profile != null) addData(ICC_TAG, profile)
            if (gainmap != null) addData(GAINMAP_TAG, gainmap)
            if (associatedAlpha && entries.none { tag(it, order) == EXTRA_SAMPLES }) {
                entries += ByteBuffer.allocate(12).order(order).apply {
                    putShort(EXTRA_SAMPLES.toShort())
                    putShort(3)
                    putInt(1)
                    putShort(1)
                }.array()
            }
            val offset = alignOffset(output.length())
            check(entries.size <= 65535 && offset + 6 + 12L * entries.size <= 0xffff_ffffL)
            output.seek(offset)
            output.write(
                ByteBuffer.allocate(2).order(order).putShort(entries.size.toShort()).array()
            )
            entries.sortedBy { tag(it, order) }.forEach(output::write)
            output.write(ByteBuffer.allocate(4).order(order).putInt(directory.next.toInt()).array())
            output.seek(directory.link)
            output.write(ByteBuffer.allocate(4).order(order).putInt(offset.toInt()).array())
        }
    }

    // A private tag carries Android's gain map and metadata on a 1x1 base.
    // The auxiliary image must not become another page in the TIFF directory chain.
    private fun encodeGainmap(bitmap: Bitmap): ByteArray? {
        if (Build.VERSION.SDK_INT < 34 || !bitmap.hasGainmap()) return null
        val sample = createBitmap(1, 1)
        return try {
            sample.gainmap = bitmap.gainmap
            val format = if (Build.VERSION.SDK_INT >= 36) Bitmap.CompressFormat.PNG
            else Bitmap.CompressFormat.JPEG
            ByteArrayOutputStream().use { output ->
                check(sample.compress(format, 100, output))
                check(output.size() <= MAX_GAINMAP_BYTES)
                output.toByteArray()
            }
        } finally {
            sample.recycle()
        }
    }

    private class ColorInfo(val profile: ByteArray?, val gainmap: ByteArray?)

    private fun readColorInfo(file: File, page: Int, includeGainmap: Boolean = true): ColorInfo? =
        RandomAccessFile(file, "r").use { input ->
            val order = readByteOrder(input) ?: return null
            if (input.readUnsignedShort(order) != CLASSIC_MAGIC) return null
            val entries = input.directoryAt(page, order).entries
            fun data(id: Int, sizes: IntRange): ByteArray? {
                val entry = entries.firstOrNull { tag(it, order) == id } ?: return null
                val buffer = ByteBuffer.wrap(entry).order(order)
                val size = buffer.getInt(4)
                val offset = buffer.getInt(8).toLong() and 0xffff_ffffL
                if (size !in sizes || offset > input.length() - size) return null
                input.seek(offset)
                return ByteArray(size).also(input::readFully)
            }

            val profile = data(ICC_TAG, 128..MAX_PROFILE_BYTES)
            val gainmap = if (includeGainmap) data(GAINMAP_TAG, 33..MAX_GAINMAP_BYTES) else null
            if (profile == null && gainmap == null) null else ColorInfo(profile, gainmap)
        }

    @androidx.annotation.RequiresApi(34)
    private fun restoreGainmap(bitmap: Bitmap, bytes: ByteArray) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth != 1 || bounds.outHeight != 1) return
        if (bounds.outMimeType != "image/png" && bounds.outMimeType != "image/jpeg") return
        val sample = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
        try {
            sample.gainmap?.let { bitmap.gainmap = it }
        } finally {
            sample.recycle()
        }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun readColorSpace(iccProfile: ByteArray): ColorSpace? = runCatching {
        val bitmap = createBitmap(1, 1)
        val plain = try {
            ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                .toByteArray()
        } finally {
            bitmap.recycle()
        }
        val payload = ByteArrayOutputStream().apply {
            write(byteArrayOf(73, 67, 67, 0, 0))
            DeflaterOutputStream(this).use { it.write(iccProfile) }
        }.toByteArray()
        val type = "iCCP".encodeToByteArray()
        val crc = CRC32().apply { update(type); update(payload) }
        val png = ByteArrayOutputStream().also { bytes ->
            DataOutputStream(bytes).use { stream ->
                stream.write(plain, 0, 33)
                stream.writeInt(payload.size)
                stream.write(type)
                stream.write(payload)
                stream.writeInt(crc.value.toInt())
                stream.write(plain, 33, plain.size - 33)
            }
        }.toByteArray()
        val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(png, 0, png.size, info)
        info.outColorSpace
    }.getOrNull()

    private fun RandomAccessFile.directoryAt(page: Int, order: ByteOrder): Directory {
        var link = 4L
        repeat(page) {
            seek(link)
            val offset = readUnsignedInt(order)
            check(offset in CLASSIC_HEADER_SIZE.toLong()..length() - 6)
            seek(offset)
            link = offset + 2 + readUnsignedShort(order) * 12L
        }
        seek(link)
        val offset = readUnsignedInt(order)
        check(offset in CLASSIC_HEADER_SIZE.toLong()..length() - 6)
        seek(offset)
        val count = readUnsignedShort(order)
        check(count.toLong() * 12 <= length() - offset - 6)
        val entries = List(count) { ByteArray(12).also(this::readFully) }
        return Directory(entries, readUnsignedInt(order), link)
    }

    private fun alignOffset(offset: Long): Long = (offset + 1) and -2

    private fun tag(entry: ByteArray, order: ByteOrder): Int =
        ByteBuffer.wrap(entry).order(order).short.toInt() and 0xffff

    private data class Directory(val entries: List<ByteArray>, val next: Long, val link: Long)

    private const val NEW_SUBFILE_TYPE = 254
    private const val EXTRA_SAMPLES = 338
    private const val GAINMAP_TAG = 65000
    private const val MAX_GAINMAP_BYTES = 64 * 1024 * 1024
    private const val ICC_TAG = 34675
    private const val MAX_PROFILE_BYTES = 1_048_576

    const val MAX_DECODE_BYTES = 256L * 1024 * 1024

    private fun countDirectories(
        input: RandomAccessFile,
        firstOffset: Long,
        bigTiff: Boolean,
        order: ByteOrder,
        pages: MutableList<Int>?
    ): Int {
        val visited = HashSet<Long>()
        var offset = firstOffset
        var count = 0
        while (offset != 0L && count < MAX_DIRECTORIES) {
            if (offset < 0 || offset >= input.length() || !visited.add(offset)) return 0
            input.seek(offset)
            val entries =
                if (bigTiff) input.readLong(order) else input.readUnsignedShort(order).toLong()
            if (entries !in 0..MAX_IFD_ENTRIES) return 0
            val entrySize = if (bigTiff) 20L else 12L
            val countSize = if (bigTiff) 8L else 2L
            val nextPosition =
                offset.safeAdd(countSize)?.safeAdd(entries.safeMultiply(entrySize) ?: return 0)
                    ?: return 0
            val nextSize = if (bigTiff) 8L else 4L
            if (nextPosition < 0 || nextPosition > input.length() - nextSize) return 0
            if (pages != null && (count == 0 || !input.isReducedImage(entries, order, bigTiff))) {
                pages.add(count)
            }
            input.seek(nextPosition)
            offset = if (bigTiff) input.readLong(order) else input.readUnsignedInt(order)
            count++
        }
        return if (offset == 0L) count else 0
    }

    private fun RandomAccessFile.isReducedImage(
        entries: Long,
        order: ByteOrder,
        bigTiff: Boolean
    ): Boolean {
        // IFD entries are sorted by tag. NewSubfileType precedes ImageWidth.
        repeat(entries.toInt()) {
            val tag = readUnsignedShort(order)
            if (tag > NEW_SUBFILE_TYPE) return false
            if (tag == NEW_SUBFILE_TYPE) {
                if (readUnsignedShort(order) != 4) return false
                val count = if (bigTiff) readLong(order) else readUnsignedInt(order)
                return count == 1L && readUnsignedInt(order) and 1L != 0L
            }
            skipBytes(if (bigTiff) 18 else 10)
        }
        return false
    }

    private fun readByteOrder(input: RandomAccessFile): ByteOrder? {
        if (input.length() < CLASSIC_HEADER_SIZE) return null
        input.seek(0)
        val first = input.read()
        val second = input.read()
        return when {
            first == 0x49 && second == 0x49 -> ByteOrder.LITTLE_ENDIAN
            first == 0x4d && second == 0x4d -> ByteOrder.BIG_ENDIAN
            else -> null
        }
    }

    private fun RandomAccessFile.readUnsignedShort(order: ByteOrder): Int {
        val first = read()
        val second = read()
        if (first < 0 || second < 0) throw java.io.EOFException()
        return if (order == ByteOrder.LITTLE_ENDIAN) first or (second shl 8)
        else (first shl 8) or second
    }

    private fun RandomAccessFile.readUnsignedInt(order: ByteOrder): Long {
        val bytes = ByteArray(4)
        readFully(bytes)
        return ByteBuffer.wrap(bytes).order(order).int.toLong() and 0xffff_ffffL
    }

    private fun RandomAccessFile.readLong(order: ByteOrder): Long {
        val bytes = ByteArray(8)
        readFully(bytes)
        return ByteBuffer.wrap(bytes).order(order).long
    }

    private fun Long.safeAdd(other: Long): Long? =
        if (other > Long.MAX_VALUE - this) null else this + other

    private fun Long.safeMultiply(other: Long): Long? =
        if (this != 0L && other > Long.MAX_VALUE / this) null else this * other

    private const val MAX_DIRECTORIES = 10_000
    private const val MAX_IFD_ENTRIES = 1_000_000L
    private const val CLASSIC_MAGIC = 42
    private const val BIG_TIFF_MAGIC = 43
    private const val CLASSIC_HEADER_SIZE = 8
    private const val BIG_TIFF_HEADER_SIZE = 16
}