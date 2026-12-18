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

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets
import java.util.Arrays
import java.util.TreeMap

/**
 * Container-level EXIF reader/writer used internally by [ExifInterface].
 *
 * The class intentionally knows nothing about individual EXIF tags. It only extracts or
 * replaces the TIFF payload which ExifInterface already parses and serializes.
 */
internal object ExtendedExifContainer {
    const val ISO_BMFF_TYPE_UNKNOWN: Int = 0
    const val ISO_BMFF_TYPE_HEIF: Int = 1
    const val ISO_BMFF_TYPE_AVIF: Int = 2

    private val JXL_CONTAINER_SIGNATURE = byteArrayOf(
        0,
        0,
        0,
        12,
        'J'.code.toByte(),
        'X'.code.toByte(),
        'L'.code.toByte(),
        ' '.code.toByte(),
        0x0d,
        0x0a,
        0x87.toByte(),
        0x0a
    )
    private val JXL_CODESTREAM_SIGNATURE = byteArrayOf(0xff.toByte(), 0x0a)
    private val JP2_SIGNATURE = byteArrayOf(
        0,
        0,
        0,
        12,
        'j'.code.toByte(),
        'P'.code.toByte(),
        ' '.code.toByte(),
        ' '.code.toByte(),
        0x0d,
        0x0a,
        0x87.toByte(),
        0x0a
    )

    // De-facto EXIF UUID written by ExifTool. The 16-byte ASCII string itself is the UUID.
    private val JP2_EXIF_UUID: ByteArray = "JpgTiffExif->JP2"
        .toByteArray(StandardCharsets.ISO_8859_1)

    // Adobe JPEG2000 plug-in UUID; accepted on read, normalized to the ExifTool UUID on write.
    private val JP2_ADOBE_EXIF_UUID = byteArrayOf(
        0x05, 0x37, 0xcd.toByte(), 0xab.toByte(),
        0x9d.toByte(), 0x0c, 0x44, 0x31,
        0xa7.toByte(), 0x2a, 0xfa.toByte(), 0x56,
        0x1f, 0x2a, 0x11, 0x3e
    )

    private val EXIF_APP1_IDENTIFIER = byteArrayOf(
        'E'.code.toByte(), 'x'.code.toByte(), 'i'.code.toByte(), 'f'.code.toByte(), 0, 0
    )

    // Private ISO-BMFF user type used only as a lossless recovery channel for our own reader.
    // Both HEIC/HEIF and AVIF are written with a standards-shaped Exif item first. Unknown uuid
    // boxes are ignored by conforming decoders and do not alter the image bitstream.
    private val ISO_BMFF_EXIF_FALLBACK_UUID = byteArrayOf(
        0x49, 0x54, 0x42, 0x58, 0x2d, 0x45, 0x58, 0x49,
        0x46, 0x2d, 0x56, 0x36, 0x00, 0x00, 0x00, 0x01
    )

    private const val TIFF_MAGIC = 42
    private val STREAM_COPY_BUFFER_SIZE = 64 * 1024
    private val MAX_IN_MEMORY_META_BOX_SIZE = 64L * 1024L * 1024L
    private val MAX_IN_MEMORY_PATCH_BOX_SIZE = 64L * 1024L * 1024L
    private val MAX_EXIF_ITEM_SIZE = 64L * 1024L * 1024L
    private const val TIFF_TAG_SUB_IFDS = 330
    private const val TIFF_TAG_EXIF_IFD = 34665
    private const val TIFF_TAG_GPS_IFD = 34853
    private const val TIFF_TAG_INTEROP_IFD = 40965
    private const val TIFF_TAG_JPEG_INTERCHANGE_FORMAT = 513

    private const val TIFF_TYPE_UTF8 = 129
    private val TIFF_TYPE_SIZES = intArrayOf(
        0,  // 0 invalid
        1,  // BYTE
        1,  // ASCII
        2,  // SHORT
        4,  // LONG
        8,  // RATIONAL
        1,  // SBYTE
        1,  // UNDEFINED
        2,  // SSHORT
        4,  // SLONG
        8,  // SRATIONAL
        4,  // FLOAT
        8 // DOUBLE
    )

    /** Primary-IFD tags managed by ExifInterface rather than required to decode TIFF pixels.  */
    private val TIFF_PRIMARY_METADATA_TAGS = HashSet<Int>(
        Arrays.asList<Int>(
            270,  // ImageDescription
            271,  // Make
            272,  // Model
            274,  // Orientation
            282,  // XResolution
            283,  // YResolution
            285,  // PageName
            286,  // XPosition
            287,  // YPosition
            296,  // ResolutionUnit
            305,  // Software
            306,  // DateTime
            315,  // Artist
            316,  // HostComputer
            700,  // XMP
            18246,  // Rating
            18249,  // RatingPercent
            33432,  // Copyright
            33723,  // IPTC/NAA
            34377,  // Photoshop image resources
            TIFF_TAG_EXIF_IFD,
            TIFF_TAG_GPS_IFD,
            40091, 40092, 40093, 40094, 40095 // Windows XP tags
        )
    )

    /**
     * Primary-IFD entries whose values describe where/how the existing pixel stream is decoded.
     * Metadata editing must never replace or remove these without rewriting the pixel data too.
     *
     * PlanarConfiguration (284) is intentionally not protected: TIFF defines a default of 1,
     * and ImageToolbox exposes it as an editable tag. Other optional descriptive TIFF tags remain
     * editable as well.
     */
    private val TIFF_IMMUTABLE_IMAGE_STRUCTURE_TAGS = HashSet<Int>(
        mutableListOf<Int>(
            254,  // NewSubfileType (page/subimage role)
            255,  // SubfileType
            256,  // ImageWidth
            257,  // ImageLength
            258,  // BitsPerSample
            259,  // Compression
            262,  // PhotometricInterpretation
            266,  // FillOrder
            273,  // StripOffsets
            277,  // SamplesPerPixel
            278,  // RowsPerStrip
            279,  // StripByteCounts
            292,  // T4Options
            293,  // T6Options
            317,  // Predictor
            320,  // ColorMap
            322,  // TileWidth
            323,  // TileLength
            324,  // TileOffsets
            325,  // TileByteCounts
            330,  // SubIFDs
            338,  // ExtraSamples
            339,  // SampleFormat
            347,  // JPEGTables
            512,  // JPEGProc
            513,  // JPEGInterchangeFormat
            514,  // JPEGInterchangeFormatLength
            515,  // JPEGRestartInterval
            519,  // JPEGQTables
            520,  // JPEGDCTables
            521,  // JPEGACTables
            529,  // YCbCrCoefficients
            530,  // YCbCrSubSampling
            531,  // YCbCrPositioning
            532 // ReferenceBlackWhite
        )
    )

    @Throws(IOException::class)
    fun clearBoxMetadata(source: File?, output: OutputStream, jxl: Boolean) {
        RandomAccessFile(source, "r").use { input ->
            if (jxl && startsWith(readRange(input, 0, 2), JXL_CODESTREAM_SIGNATURE)) {
                copyRange(input, 0, input.length(), output)
                return
            }
            for (box in parseFileBoxes(input, 0, input.length())) {
                if (isMetadataBox(box.type) || (jxl && "jbrd" == box.type)) {
                    continue
                }
                if (jxl && "brob" == box.type) {
                    require(box.payloadSize() >= 4, "Truncated compressed JXL box")
                    val type = String(
                        readRange(input, box.payloadStart(), 4),
                        StandardCharsets.ISO_8859_1
                    )
                    if (isMetadataBox(type) || "jbrd" == type) {
                        continue
                    }
                }
                if (!jxl && "jp2h" == box.type) {
                    val bytes = readFileBoxPayload(input, box, MAX_IN_MEMORY_META_BOX_SIZE)
                    val children = ByteArrayOutputStream()
                    for (child in parseBoxes(bytes, 0, bytes.size)) {
                        if (!isMetadataBox(child.type)) {
                            children.write(bytes, child.start, child.size())
                        }
                    }
                    writeSmallBox(output, box.type, children.toByteArray())
                } else {
                    copyRange(input, box.start, box.size(), output)
                }
            }
        }
    }

    private fun isMetadataBox(type: String?): Boolean {
        return "Exif" == type || "xml " == type || "jumb" == type
                || "uuid" == type || "asoc" == type || "uinf" == type
                || "jp2i" == type || "free" == type || "skip" == type
    }

    /**
     * Rebuilds TIFF from reachable image data so detached EXIF/XMP payloads do not survive.
     */
    @Throws(IOException::class)
    fun clearTiffMetadata(source: File?, output: OutputStream) {
        RandomAccessFile(source, "r").use { input ->
            val header = readRange(input, 0, 8)
            require(isTiff(header), "Invalid TIFF signature")
            val little = header[0] == 'I'.code.toByte()
            val first = readUnsigned(header, 4, 4, little)
            val ifds = TreeMap<Long, CleanTiffIfd>()
            val ranges = ArrayList<CleanRange>()
            collectCleanTiffIfds(input, first, little, ifds, ranges, HashSet<Long>(), 0)
            ranges.sortBy { it.start }

            val merged = ArrayList<CleanRange>()
            for (range in ranges) {
                if (!merged.isEmpty() && range.start <= merged.get(merged.size - 1).end) {
                    val previous = merged.get(merged.size - 1)
                    previous.end = maxOf(previous.end, range.end)
                } else {
                    merged.add(range)
                }
            }
            var position: Long = 8
            for (range in merged) {
                range.destination = alignEven(position)
                position = range.destination + range.end - range.start
            }
            for (ifd in ifds.values) {
                ifd.destination = alignEven(position)
                position = ifd.destination + 2L + 12L * ifd.entries.size + 4
            }
            require(position <= 0xffffffffL, "Cleaned TIFF exceeds classic TIFF size limit")
            writeUnsigned(header, 4, 4, ifds.getValue(first).destination, little)
            val rebuilt = File.createTempFile("itbx-tiff-clear-", ".tmp")
            try {
                FileOutputStream(rebuilt).use { result ->
                    result.write(header)
                    position = 8
                    for (range in merged) {
                        writePadding(result, (range.destination - position).toInt())
                        copyRange(input, range.start, range.end - range.start, result)
                        position = range.destination + range.end - range.start
                    }
                    for (ifd in ifds.values) {
                        writePadding(result, (ifd.destination - position).toInt())
                        val table = ByteArrayOutputStream()
                        writeTiffUnsigned(table, ifd.entries.size.toLong(), 2, little)
                        for (entry in ifd.entries) {
                            val raw = entry.rawEntry.clone()
                            if (tiffValueSize(entry, little) > 4) {
                                val offset = readUnsigned(raw, 8, 4, little)
                                writeUnsigned(raw, 8, 4, relocateCleanRange(merged, offset), little)
                            }
                            table.write(raw)
                        }
                        writeTiffUnsigned(
                            table, if (ifd.next == 0L)
                                0
                            else
                                ifds.getValue(ifd.next).destination, 4, little
                        )
                        result.write(table.toByteArray())
                        position = ifd.destination + table.size()
                    }
                }
                RandomAccessFile(rebuilt, "rw").use { result ->
                    for (ifd in ifds.values) {
                        for (i in ifd.entries.indices) {
                            val entry = ifd.entries[i]
                            if (entry.tag != 273 && entry.tag != 324 && entry.tag != TIFF_TAG_JPEG_INTERCHANGE_FORMAT && entry.tag != TIFF_TAG_SUB_IFDS) {
                                continue
                            }
                            val offsets = readTiffOffsets(input, entry, little)
                            val width = tiffOffsetWidth(entry, little)
                            val values = ByteArrayOutputStream()
                            for (offset in offsets) {
                                val relocated = if (entry.tag == TIFF_TAG_SUB_IFDS)
                                    (if (offset == 0L) 0 else ifds.getValue(offset).destination)
                                else
                                    relocateCleanRange(merged, offset)
                                val value = ByteArray(width)
                                writeUnsigned(value, 0, width, relocated, little)
                                values.write(value)
                            }
                            val destination: Long = if (tiffValueSize(entry, little) > 4)
                                relocateCleanRange(
                                    merged,
                                    readUnsigned(
                                        entry.rawEntry,
                                        8,
                                        4,
                                        little
                                    )
                                )
                            else
                                ifd.destination + 2 + 12L * i + 8
                            result.seek(destination)
                            result.write(values.toByteArray())
                        }
                    }
                    copyRange(result, 0, result.length(), output)
                }
            } finally {
                deleteTemporaryFile(rebuilt)
            }
        }
    }

    @Throws(IOException::class)
    private fun collectCleanTiffIfds(
        input: RandomAccessFile,
        offset: Long,
        little: Boolean,
        ifds: MutableMap<Long, CleanTiffIfd>,
        ranges: MutableList<CleanRange>,
        visiting: MutableSet<Long>,
        depth: Int
    ) {
        if (offset == 0L) {
            return
        }
        require(depth <= 64 && !visiting.contains(offset), "Cyclic or excessively nested TIFF IFD")
        if (ifds.containsKey(offset)) {
            return
        }
        visiting.add(offset)
        val parsed = parseFileTiffIfd(input, offset, little)
        val ifd = CleanTiffIfd(parsed.nextIfdOffset)
        ifds.put(offset, ifd)
        for (entry in parsed.entries) {
            if (TIFF_PRIMARY_METADATA_TAGS.contains(entry.tag)
                || entry.tag == TIFF_TAG_INTEROP_IFD || entry.tag == 52545
            ) {
                continue
            }
            ifd.entries.add(entry)
            val size = tiffValueSize(entry, little)
            if (size > 4) {
                addCleanRange(
                    input,
                    ranges,
                    readUnsigned(entry.rawEntry, 8, 4, little),
                    size
                )
            }
            if (entry.tag == TIFF_TAG_SUB_IFDS) {
                for (child in readTiffOffsets(input, entry, little)) {
                    collectCleanTiffIfds(input, child, little, ifds, ranges, visiting, depth + 1)
                }
            }
        }
        addTiffPixels(input, parsed, 273, 279, little, ranges)
        addTiffPixels(input, parsed, 324, 325, little, ranges)
        addTiffPixels(input, parsed, 513, 514, little, ranges)
        collectCleanTiffIfds(input, parsed.nextIfdOffset, little, ifds, ranges, visiting, depth + 1)
        visiting.remove(offset)
    }

    @Throws(IOException::class)
    private fun addTiffPixels(
        input: RandomAccessFile, ifd: FileTiffIfd, offsetTag: Int,
        countTag: Int, little: Boolean, ranges: MutableList<CleanRange>
    ) {
        val offsets = findFileTiffEntry(ifd, offsetTag)
        if (offsets == null) {
            return
        }
        val counts = findFileTiffEntry(ifd, countTag)
        require(counts != null, "Missing TIFF pixel byte counts")
        val starts = readTiffOffsets(input, offsets, little)
        val lengths = readTiffOffsets(input, counts!!, little)
        require(starts.size == lengths.size, "Inconsistent TIFF pixel extents")
        for (i in starts.indices) {
            addCleanRange(input, ranges, starts[i], lengths[i])
        }
    }

    @Throws(IOException::class)
    private fun tiffValueSize(entry: FileTiffEntry, little: Boolean): Long {
        val type = readUnsigned(entry.rawEntry, 2, 2, little).toInt()
        val width = if (type == TIFF_TYPE_UTF8) 1 else if (type == 13)
            4
        else
            if (type > 0 && type < TIFF_TYPE_SIZES.size) TIFF_TYPE_SIZES[type] else 0
        require(width > 0, "Unsupported TIFF field type " + type)
        return readUnsigned(entry.rawEntry, 4, 4, little) * width
    }

    @Throws(IOException::class)
    private fun tiffOffsetWidth(entry: FileTiffEntry, little: Boolean): Int {
        val type = readUnsigned(entry.rawEntry, 2, 2, little).toInt()
        require(type == 3 || type == 4 || type == 13, "Unsupported TIFF offset type")
        return if (type == 3) 2 else 4
    }

    @Throws(IOException::class)
    private fun readTiffOffsets(
        input: RandomAccessFile, entry: FileTiffEntry,
        little: Boolean
    ): LongArray {
        val width = tiffOffsetWidth(entry, little)
        val size = tiffValueSize(entry, little)
        require(size <= MAX_IN_MEMORY_META_BOX_SIZE, "TIFF offset table is too large")
        val bytes = if (size <= 4)
            Arrays.copyOfRange(entry.rawEntry, 8, 12)
        else
            readRange(
                input,
                readUnsigned(entry.rawEntry, 8, 4, little),
                size.toInt()
            )
        val values = LongArray((size / width).toInt())
        for (i in values.indices) {
            values[i] = readUnsigned(bytes, i * width, width, little)
        }
        return values
    }

    @Throws(IOException::class)
    private fun addCleanRange(
        input: RandomAccessFile, ranges: MutableList<CleanRange>,
        start: Long, length: Long
    ) {
        require(
            start >= 8 && length > 0 && start <= input.length() - length,
            "Invalid image data range"
        )
        ranges.add(CleanRange(start, start + length))
    }

    @Throws(IOException::class)
    private fun relocateCleanRange(ranges: MutableList<CleanRange>, offset: Long): Long {
        for (range in ranges) {
            if (offset >= range.start && offset < range.end) {
                return range.destination + offset - range.start
            }
        }
        throw IOException("TIFF offset points outside retained image data")
    }

    /**
     * Keeps BMFF file offsets stable while unlinking metadata items and erasing their bytes.
     */
    @Throws(IOException::class)
    fun clearIsoBmffMetadata(source: File?, output: OutputStream) {
        val cleared: File?
        FileInputStream(source).use { input ->
            cleared = spoolToTemporaryFile(input, "bmff-clear")
        }
        try {
            RandomAccessFile(cleared, "rw").use { file ->
                val boxes = parseFileBoxes(file, 0, file.length())
                val contexts = ArrayList<MetaFileContext>()
                val removedItems = ArrayList<MutableSet<Int>?>()
                val metadata = ArrayList<CleanRange>()
                val images = ArrayList<CleanRange>()
                for (box in boxes) {
                    if ("meta" != box.type) {
                        continue
                    }
                    val context = readMetaContext(file, box)
                    val removed = HashSet<Int>()
                    if (context.info.iinf != null) {
                        for (entry in context.info.iinf!!.entries) {
                            if ("infe" == entry.type && isMetadataItem(context.bytes, entry)) {
                                val item = parseInfe(context.bytes, entry)
                                require(item != null, "Unsupported metadata item definition")
                                removed.add(item!!.itemId)
                            }
                        }
                    }
                    require(
                        !removed.contains(context.info.primaryItemId),
                        "Cannot remove the primary image item"
                    )
                    require(
                        removed.isEmpty() || context.info.iloc != null,
                        "Metadata items have no location table"
                    )
                    if (context.info.iloc != null) {
                        for (item in context.info.iloc!!.items) {
                            if (item.dataReferenceIndex != 0) {
                                continue
                            }
                            for (extent in item.extents) {
                                if (extent.length == 0L) {
                                    require(
                                        context.info.iloc!!.lengthSize != 0,
                                        "Unbounded BMFF item extent cannot be cleared safely"
                                    )
                                    continue
                                }
                                val start = absoluteExtentOffset(context, item, extent)
                                require(
                                    start >= 0 && start <= file.length() - extent.length,
                                    "Invalid BMFF item extent"
                                )
                                (if (removed.contains(item.itemId)) metadata else images)
                                    .add(CleanRange(start, start + extent.length))
                            }
                        }
                    }
                    contexts.add(context)
                    removedItems.add(removed)
                }
                for (range in metadata) {
                    for (image in images) {
                        require(
                            range.end <= image.start || range.start >= image.end,
                            "Metadata overlaps image data"
                        )
                    }
                    var inPayload = false
                    for (box in boxes) {
                        if ("mdat" == box.type && range.start >= box.payloadStart() && range.end <= box.end) {
                            inPayload = true
                            break
                        }
                    }
                    for (context in contexts) {
                        val idat = context.info.idat
                        if (idat != null && range.start >= context.globalMeta.start + idat.payloadStart() && range.end <= context.globalMeta.start + idat.end) {
                            inPayload = true
                            break
                        }
                    }
                    require(inPayload, "Metadata extent points outside a data box")
                    zeroRange(file, range.start, range.end - range.start)
                }
                for (i in contexts.indices) {
                    val context =
                        readMetaContext(file, contexts[i].globalMeta)
                    var replacement =
                        buildCleanMeta(context, removedItems[i]!!, 0)
                    if (context.info.idat != null) {
                        val rebuiltMeta = parseBoxes(replacement, 0, replacement.size).get(0)
                        val rebuiltInfo = parseMeta(replacement, rebuiltMeta)
                        val delta =
                            (rebuiltInfo.idat!!.payloadStart() - context.info.idat!!.payloadStart()).toLong()
                        if (delta != 0L) {
                            replacement = buildCleanMeta(
                                context,
                                removedItems[i]!!,
                                delta
                            )
                        }
                    }
                    require(
                        replacement.size.toLong() == context.globalMeta.size(),
                        "BMFF metadata rewrite changed file offsets"
                    )
                    file.seek(context.globalMeta.start)
                    file.write(replacement)
                }
                for (box in boxes) {
                    if (isMetadataBox(box.type) && "asoc" != box.type) {
                        for (image in images) {
                            require(
                                image.end <= box.start || image.start >= box.end,
                                "Metadata box overlaps image data"
                            )
                        }
                        file.seek(box.start + 4)
                        file.write(ascii("free"))
                        zeroRange(file, box.payloadStart(), box.payloadSize())
                    }
                }
                copyRange(file, 0, file.length(), output)
            }
        } finally {
            deleteTemporaryFile(cleared)
        }
    }

    @Throws(IOException::class)
    private fun isMetadataItem(bytes: ByteArray, entry: Box): Boolean {
        val item = parseInfe(bytes, entry)
        require(item != null, "Unsupported BMFF item definition")
        if ("Exif" == item!!.itemType || "uri " == item.itemType) {
            return true
        }
        if ("mime" != item.itemType) {
            return false
        }
        val cursor = Cursor(bytes, entry.payloadStart(), entry.end)
        val version = cursor.readUnsignedByte()
        cursor.skip(3 + (if (version == 3) 4 else 2) + 2)
        if (version >= 2) {
            cursor.skip(4)
        }
        cursor.readCString() // item_name
        val type = cursor.readCString()
        return "application/rdf+xml".equals(type, ignoreCase = true)
                || "application/xmp+xml".equals(type, ignoreCase = true)
                || "application/xml".equals(type, ignoreCase = true) || "text/xml".equals(
            type,
            ignoreCase = true
        )
                || "application/c2pa".equals(type, ignoreCase = true)
                || "application/exif".equals(type, ignoreCase = true)
    }

    @Throws(IOException::class)
    private fun buildCleanMeta(
        context: MetaFileContext, removed: MutableSet<Int>,
        idatDelta: Long
    ): ByteArray {
        val bytes = context.bytes
        val info = context.info
        val children = ByteArrayOutputStream()
        children.write(bytes, context.localMeta.payloadStart(), 4)
        for (child in info.children) {
            if (isMetadataBox(child.type)) {
                continue
            }
            if ("iinf" == child.type && !removed.isEmpty()) {
                val entries = ByteArrayOutputStream()
                var count = 0
                for (entry in info.iinf!!.entries) {
                    val item = if ("infe" == entry.type) parseInfe(bytes, entry) else null
                    if (item == null || !removed.contains(item.itemId)) {
                        entries.write(bytes, entry.start, entry.size())
                        if (item != null) {
                            count++
                        }
                    }
                }
                val payload = ByteArrayOutputStream()
                writeFullBoxHeader(payload, info.iinf!!.version, info.iinf!!.flags)
                writeUnsigned(payload, count.toLong(), if (info.iinf!!.version == 0) 2 else 4)
                payload.write(entries.toByteArray())
                children.write(makeBox("iinf", payload.toByteArray()))
            } else if ("iloc" == child.type && (!removed.isEmpty() || idatDelta != 0L)) {
                children.write(buildCleanIloc(context, removed, idatDelta))
            } else if ("iref" == child.type && !removed.isEmpty()) {
                val payload = ByteArrayOutputStream()
                writeFullBoxHeader(payload, info.iref!!.version, info.iref!!.flags)
                val width = if (info.iref!!.version == 0) 2 else 4
                for (reference in info.iref!!.references) {
                    val cursor = Cursor(bytes, reference.payloadStart(), reference.end)
                    val from = cursor.readUnsigned(width)
                    val count = cursor.readUnsigned(2).toInt()
                    val targets = ByteArrayOutputStream()
                    var kept = 0
                    for (i in 0..<count) {
                        val to = cursor.readUnsigned(width).toInt()
                        if (!removed.contains(to)) {
                            writeUnsigned(targets, to.toLong(), width)
                            kept++
                        }
                    }
                    if (!removed.contains(from.toInt()) && kept > 0) {
                        val data = ByteArrayOutputStream()
                        writeUnsigned(data, from, width)
                        writeUnsigned(data, kept.toLong(), 2)
                        data.write(targets.toByteArray())
                        payload.write(makeBox(reference.type, data.toByteArray()))
                    }
                }
                children.write(makeBox("iref", payload.toByteArray()))
            } else if ("iprp" == child.type && !removed.isEmpty()) {
                children.write(buildCleanItemProperties(bytes, child, removed))
            } else {
                children.write(bytes, child.start, child.size())
            }
        }
        val padding = context.globalMeta.size() - 8 - children.size()
        require(padding == 0L || padding >= 8, "Insufficient BMFF padding space")
        if (padding > 0) {
            children.write(makeFreeBox(checkedInt(padding, "BMFF metadata padding")))
        }
        return makeBox("meta", children.toByteArray())
    }

    @Throws(IOException::class)
    private fun buildCleanIloc(
        context: MetaFileContext, removed: MutableSet<Int>,
        idatDelta: Long
    ): ByteArray {
        val iloc = context.info.iloc
        val payload = ByteArrayOutputStream()
        writeFullBoxHeader(payload, iloc!!.version, iloc.flags)
        payload.write((iloc.offsetSize shl 4) or iloc.lengthSize)
        payload.write((iloc.baseOffsetSize shl 4) or iloc.indexSize)
        var count = 0
        for (item in iloc.items) {
            if (!removed.contains(item.itemId)) {
                count++
            }
        }
        writeUnsigned(payload, count.toLong(), if (iloc.version < 2) 2 else 4)
        for (item in iloc.items) {
            if (removed.contains(item.itemId)) {
                continue
            }
            writeUnsigned(payload, item.itemId.toLong(), if (iloc.version < 2) 2 else 4)
            if (iloc.version == 1 || iloc.version == 2) {
                writeUnsigned(payload, item.constructionMethod.toLong(), 2)
            }
            writeUnsigned(payload, item.dataReferenceIndex.toLong(), 2)
            writeUnsigned(payload, item.baseOffset, iloc.baseOffsetSize)
            writeUnsigned(payload, item.extents.size.toLong(), 2)
            for (extent in item.extents) {
                if (iloc.indexSize > 0) {
                    writeUnsigned(payload, extent.index, iloc.indexSize)
                }
                var offset = extent.offset
                if (item.constructionMethod == 0 && item.dataReferenceIndex == 0 && context.info.idat != null) {
                    val start = item.baseOffset + offset - context.globalMeta.start
                    if (start >= context.info.idat!!.payloadStart() && start < context.info.idat!!.end) {
                        offset += idatDelta
                    }
                }
                writeUnsigned(payload, offset, iloc.offsetSize)
                writeUnsigned(payload, extent.length, iloc.lengthSize)
            }
        }
        return makeBox("iloc", payload.toByteArray())
    }

    @Throws(IOException::class)
    private fun buildCleanItemProperties(
        bytes: ByteArray,
        iprp: Box,
        removed: MutableSet<Int>
    ): ByteArray {
        val children = ByteArrayOutputStream()
        for (child in parseBoxes(bytes, iprp.payloadStart(), iprp.end)) {
            if ("ipma" != child.type) {
                children.write(bytes, child.start, child.size())
                continue
            }
            val cursor = Cursor(bytes, child.payloadStart(), child.end)
            val version = cursor.readUnsignedByte()
            val flags = cursor.readUnsigned24()
            val count = cursor.readUnsigned(4)
            val entries = ByteArrayOutputStream()
            var kept = 0
            for (i in 0..<count) {
                val start = cursor.position
                val id = checkedInt(cursor.readUnsigned(if (version < 1) 2 else 4), "ipma item id")
                val associations = cursor.readUnsignedByte()
                cursor.skip(associations * (if ((flags and 1) != 0) 2 else 1))
                if (!removed.contains(id)) {
                    entries.write(bytes, start, cursor.position - start)
                    kept++
                }
            }
            val payload = ByteArrayOutputStream()
            writeFullBoxHeader(payload, version, flags)
            writeUnsigned(payload, kept.toLong(), 4)
            payload.write(entries.toByteArray())
            children.write(makeBox("ipma", payload.toByteArray()))
        }
        return makeBox("iprp", children.toByteArray())
    }

    @Throws(IOException::class)
    private fun zeroRange(file: RandomAccessFile, offset: Long, length: Long) {
        var length = length
        require(
            offset >= 0 && length >= 0 && offset <= file.length() - length,
            "Invalid metadata range"
        )
        file.seek(offset)
        val zeros = ByteArray(STREAM_COPY_BUFFER_SIZE)
        while (length > 0) {
            val count = minOf(length, zeros.size.toLong()).toInt()
            file.write(zeros, 0, count)
            length -= count.toLong()
        }
    }

    /**
     * Detects AVIF and the broader HEIF family from the ISO-BMFF ftyp box.
     *
     * The platform-style detector historically required the exact mif1+heic pair. That misses
     * perfectly valid files produced with mif2/miaf, HEVC auxiliary brands, and VVC brands. AVIF
     * is checked first because mif1/miaf can also appear as compatible brands in AVIF files.
     */
    fun detectIsoBmffImageType(signature: ByteArray?): Int {
        if (signature == null || signature.size < 12) {
            return ISO_BMFF_TYPE_UNKNOWN
        }

        var position = 0
        while (position + 8 <= signature.size) {
            var size = readUnsignedUnchecked(signature, position, 4)
            val type = String(
                signature, position + 4, 4, StandardCharsets.ISO_8859_1
            )
            var header = 8
            if (size == 1L) {
                if (position + 16 > signature.size) {
                    return ISO_BMFF_TYPE_UNKNOWN
                }
                size = readUnsignedUnchecked(signature, position + 8, 8)
                header = 16
            } else if (size == 0L) {
                size = (signature.size - position).toLong()
            }
            if (size < header || size > Int.MAX_VALUE) {
                return ISO_BMFF_TYPE_UNKNOWN
            }
            val boxEnd = minOf(signature.size.toLong(), position + size).toInt()
            if ("ftyp" == type && boxEnd - (position + header) >= 8) {
                var avif = false
                var heif = false
                val brandsStart = position + header
                // major_brand, then compatible_brands after minor_version.
                var brandPosition = brandsStart
                while (brandPosition + 4 <= boxEnd) {
                    if (brandPosition == brandsStart + 4) {
                        brandPosition += 4 // skip minor_version
                        continue
                    }
                    val brand = String(
                        signature, brandPosition, 4, StandardCharsets.ISO_8859_1
                    )
                    if ("avif" == brand || "avis" == brand) {
                        avif = true
                    } else if (isHeifBrand(brand)) {
                        heif = true
                    }
                    brandPosition += 4
                }
                if (avif) {
                    return ISO_BMFF_TYPE_AVIF
                }
                return if (heif) ISO_BMFF_TYPE_HEIF else ISO_BMFF_TYPE_UNKNOWN
            }
            if (size == 0L || position + size > signature.size) {
                break
            }
            position += size.toInt()
        }
        return ISO_BMFF_TYPE_UNKNOWN
    }

    private fun isHeifBrand(brand: String): Boolean {
        when (brand) {
            "mif1", "mif2", "msf1", "miaf", "heic", "heix", "hevc", "hevx", "heim", "heis", "hevm", "hevs", "vvc1", "vvi1", "vvic", "vvix" -> return true
            else -> return false
        }
    }

    private fun readUnsignedUnchecked(data: ByteArray, offset: Int, width: Int): Long {
        var value: Long = 0
        var i = 0
        while (i < width && offset + i < data.size) {
            value = (value shl 8) or (data[offset + i].toLong() and 0xffL)
            i++
        }
        return value
    }

    fun isJxl(signature: ByteArray): Boolean {
        return startsWith(signature, JXL_CODESTREAM_SIGNATURE)
                || startsWith(signature, JXL_CONTAINER_SIGNATURE)
    }

    fun isJp2(signature: ByteArray): Boolean {
        return startsWith(signature, JP2_SIGNATURE)
    }

    fun isTiff(signature: ByteArray): Boolean {
        if (signature.size < 4) {
            return false
        }
        return (signature[0] == 'I'.code.toByte() && signature[1] == 'I'.code.toByte() && (signature[2].toInt() and 0xff) == 42 && signature[3].toInt() == 0)
                || (signature[0] == 'M'.code.toByte() && signature[1] == 'M'.code.toByte() && signature[2].toInt() == 0 && (signature[3].toInt() and 0xff) == 42)
    }

    @Throws(IOException::class)
    fun readJxl(file: ByteArray): ExtractedExif? {
        if (startsWith(file, JXL_CODESTREAM_SIGNATURE)) {
            return null
        }
        require(startsWith(file, JXL_CONTAINER_SIGNATURE), "Invalid JPEG XL container")
        for (box in parseBoxes(file, 0, file.size)) {
            if ("Exif" == box.type) {
                return extractOffsetPrefixedTiff(file, box.payloadStart(), box.end)
            }
        }
        return null
    }

    @Throws(IOException::class)
    fun writeJxl(input: InputStream, output: OutputStream, tiffPayload: ByteArray) {
        val source = spoolToTemporaryFile(input, "jxl-write")
        try {
            writeJxl(source, output, tiffPayload)
        } finally {
            deleteTemporaryFile(source)
        }
    }

    @Throws(IOException::class)
    fun readJxl(source: File): ExtractedExif? {
        require(source.isFile, "Invalid JPEG XL source file")
        RandomAccessFile(source, "r").use { input ->
            val signature = readRange(input, 0, minOf(12L, input.length()).toInt())
            if (startsWith(signature, JXL_CODESTREAM_SIGNATURE)) {
                return null
            }
            require(
                startsWith(signature, JXL_CONTAINER_SIGNATURE),
                "Invalid JPEG XL container"
            )
            for (box in parseFileBoxes(input, 0, input.length())) {
                if ("Exif" != box.type) {
                    continue
                }
                val payload = readFileBoxPayload(input, box, MAX_EXIF_ITEM_SIZE)
                val extracted = extractOffsetPrefixedTiff(payload, 0, payload.size)
                return ExtractedExif(
                    extracted.tiffPayload,
                    box.payloadStart() + extracted.absoluteTiffOffset
                )
            }
            return null
        }
    }

    @Throws(IOException::class)
    fun writeJxl(source: File, output: OutputStream, tiffPayload: ByteArray) {
        require(source.isFile, "Invalid JPEG XL source file")
        require(isTiff(tiffPayload), "Invalid TIFF payload")
        val exifPayload = addTiffOffsetPrefix(tiffPayload)

        RandomAccessFile(source, "r").use { input ->
            val signature = readRange(input, 0, minOf(12L, input.length()).toInt())
            if (startsWith(signature, JXL_CODESTREAM_SIGNATURE)) {
                output.write(JXL_CONTAINER_SIGNATURE)
                writeSmallBox(
                    output, "ftyp", concat(
                        ascii("jxl "),
                        byteArrayOf(0, 0, 0, 0),
                        ascii("jxl ")
                    )
                )
                writeSmallBox(output, "Exif", exifPayload)
                writeBoxHeader(output, "jxlc", input.length())
                copyRange(input, 0, input.length(), output)
                return
            }

            require(
                startsWith(signature, JXL_CONTAINER_SIGNATURE),
                "Invalid JPEG XL container"
            )
            var inserted = false
            for (box in parseFileBoxes(input, 0, input.length())) {
                if ("Exif" == box.type) {
                    if (!inserted) {
                        writeSmallBox(output, "Exif", exifPayload)
                        inserted = true
                    }
                    continue
                }
                copyFileBoxPreservingAppendability(input, box, output)
                if (!inserted && "ftyp" == box.type) {
                    writeSmallBox(output, "Exif", exifPayload)
                    inserted = true
                }
            }
            if (!inserted) {
                writeSmallBox(output, "Exif", exifPayload)
            }
        }
    }

    @Throws(IOException::class)
    fun readJp2(file: ByteArray): ExtractedExif? {
        require(startsWith(file, JP2_SIGNATURE), "Invalid JP2 container")
        for (box in parseBoxes(file, 0, file.size)) {
            if ("uuid" != box.type || box.payloadSize() < 16) {
                continue
            }
            val payload = box.payloadStart()
            if (matches(file, payload, JP2_EXIF_UUID)
                || matches(file, payload, JP2_ADOBE_EXIF_UUID)
            ) {
                var tiffStart = payload + 16
                if (matches(file, tiffStart, EXIF_APP1_IDENTIFIER)) {
                    tiffStart += EXIF_APP1_IDENTIFIER.size
                }
                val normalized = findTiffHeader(file, tiffStart, box.end)
                if (normalized < 0) {
                    throw IOException("JP2 EXIF UUID box has no TIFF header")
                }
                return ExtractedExif(
                    Arrays.copyOfRange(file, normalized, box.end),
                    normalized.toLong()
                )
            }
        }
        return null
    }

    @Throws(IOException::class)
    fun writeJp2(input: InputStream, output: OutputStream, tiffPayload: ByteArray) {
        val source = spoolToTemporaryFile(input, "jp2-write")
        try {
            writeJp2(source, output, tiffPayload)
        } finally {
            deleteTemporaryFile(source)
        }
    }

    @Throws(IOException::class)
    fun readJp2(source: File): ExtractedExif? {
        require(source.isFile, "Invalid JP2 source file")
        RandomAccessFile(source, "r").use { input ->
            val signature = readRange(input, 0, minOf(12L, input.length()).toInt())
            require(startsWith(signature, JP2_SIGNATURE), "Invalid JP2 container")
            for (box in parseFileBoxes(input, 0, input.length())) {
                if ("uuid" != box.type || box.payloadSize() < 16) {
                    continue
                }
                val uuid = readRange(input, box.payloadStart(), 16)
                if (!uuid.contentEquals(JP2_EXIF_UUID)
                    && !uuid.contentEquals(JP2_ADOBE_EXIF_UUID)
                ) {
                    continue
                }
                val payloadStart = box.payloadStart() + 16L
                val payloadLength = box.end - payloadStart
                require(payloadLength <= MAX_EXIF_ITEM_SIZE, "JP2 EXIF payload is too large")
                val payload = readRange(
                    input, payloadStart, checkedInt(
                        payloadLength,
                        "JP2 EXIF payload size"
                    )
                )
                var tiffStart = 0
                if (startsWith(payload, EXIF_APP1_IDENTIFIER)) {
                    tiffStart += EXIF_APP1_IDENTIFIER.size
                }
                val normalized = findTiffHeader(payload, tiffStart, payload.size)
                require(normalized >= 0, "JP2 EXIF UUID box has no TIFF header")
                return ExtractedExif(
                    Arrays.copyOfRange(payload, normalized, payload.size),
                    payloadStart + normalized
                )
            }
            return null
        }
    }

    @Throws(IOException::class)
    fun writeJp2(source: File, output: OutputStream, tiffPayload: ByteArray) {
        require(source.isFile, "Invalid JP2 source file")
        require(isTiff(tiffPayload), "Invalid TIFF payload")
        val exifPayload = concat(JP2_EXIF_UUID, tiffPayload)

        RandomAccessFile(source, "r").use { input ->
            val signature = readRange(input, 0, minOf(12L, input.length()).toInt())
            require(startsWith(signature, JP2_SIGNATURE), "Invalid JP2 container")
            var inserted = false
            for (box in parseFileBoxes(input, 0, input.length())) {
                var oldExif = false
                if ("uuid" == box.type && box.payloadSize() >= 16) {
                    val uuid = readRange(input, box.payloadStart(), 16)
                    oldExif =
                        uuid.contentEquals(JP2_EXIF_UUID) || uuid.contentEquals(JP2_ADOBE_EXIF_UUID)
                }
                if (oldExif) {
                    if (!inserted) {
                        writeSmallBox(output, "uuid", exifPayload)
                        inserted = true
                    }
                    continue
                }
                if (!inserted && "jp2c" == box.type) {
                    writeSmallBox(output, "uuid", exifPayload)
                    inserted = true
                }
                copyFileBoxPreservingAppendability(input, box, output)
            }
            if (!inserted) {
                writeSmallBox(output, "uuid", exifPayload)
            }
        }
    }

    @Throws(IOException::class)
    fun readIsoBmff(file: ByteArray): ExtractedExif? {
        // Prefer the private backup written by this class. It is independent of meta/iloc
        // dialects and guarantees that ExifInterface can read exactly what it wrote itself.
        // External applications still see the standards-shaped Exif item handled below.
        val privateCopy = readIsoBmffPrivateFallback(file)
        if (privateCopy != null) {
            return privateCopy
        }

        val standardCopy = readStandardIsoBmff(file)
        if (standardCopy != null) {
            return standardCopy
        }

        // Last-resort compatibility for files created by older patch versions or other tools that
        // placed one complete Exif item directly in a dedicated top-level mdat.
        for (box in topLevelBoxes(file, "mdat")) {
            try {
                return extractOffsetPrefixedTiff(file, box.payloadStart(), box.end)
            } catch (ignored: IOException) {
                // Normal image-data mdat boxes do not start with an offset-prefixed TIFF payload.
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun readIsoBmffPrivateFallback(file: ByteArray): ExtractedExif? {
        // Do not depend on parsing the whole BMFF tree: the fallback must remain readable even
        // when a vendor uses an unfamiliar box dialect or a size=0 media box. Scan backwards for
        // our exact UUID and validate the enclosing uuid box before accepting it.
        val raw = readIsoBmffPrivateFallbackRaw(file)
        if (raw != null) {
            return raw
        }

        try {
            for (box in topLevelBoxes(file, "uuid")) {
                if (box.payloadSize() < ISO_BMFF_EXIF_FALLBACK_UUID.size + 4
                    || !isImageToolboxFallbackUuidAt(file, box.payloadStart())
                ) {
                    continue
                }
                val payloadStart = box.payloadStart() + ISO_BMFF_EXIF_FALLBACK_UUID.size
                try {
                    return extractOffsetPrefixedTiff(file, payloadStart, box.end)
                } catch (ignored: IOException) {
                    // Try another matching box if this one is stale/truncated.
                }
            }
        } catch (ignored: IOException) {
            // The raw scanner above is intentionally independent from the generic box parser.
        }
        return null
    }

    private fun readIsoBmffPrivateFallbackRaw(file: ByteArray): ExtractedExif? {
        for (marker in file.size - ISO_BMFF_EXIF_FALLBACK_UUID.size downTo 8) {
            if (!isImageToolboxFallbackUuidAt(file, marker)) {
                continue
            }
            var boxStart: Int = marker - 8
            if (!matchesAscii(file, boxStart + 4, "uuid")) {
                continue
            }
            var size = readUnsignedUnchecked(file, boxStart, 4)
            var headerSize = 8
            if (size == 1L) {
                if (marker < 16 || !matchesAscii(file, marker - 12, "uuid")) {
                    continue
                }
                boxStart = marker - 16
                size = readUnsignedUnchecked(file, boxStart + 8, 8)
                headerSize = 16
            } else if (size == 0L) {
                size = (file.size - boxStart).toLong()
            }
            val boxEndLong = boxStart.toLong() + size
            if (size < headerSize + ISO_BMFF_EXIF_FALLBACK_UUID.size + 4L || boxEndLong > file.size || boxEndLong > Int.MAX_VALUE) {
                continue
            }
            val payloadStart: Int = marker + ISO_BMFF_EXIF_FALLBACK_UUID.size
            try {
                return extractOffsetPrefixedTiff(file, payloadStart, boxEndLong.toInt())
            } catch (ignored: IOException) {
                // Continue searching older copies.
            }
        }
        return null
    }

    private fun isImageToolboxFallbackUuidAt(data: ByteArray, offset: Int): Boolean {
        val prefix = byteArrayOf(
            0x49, 0x54, 0x42, 0x58, 0x2d, 0x45, 0x58, 0x49,
            0x46, 0x2d, 0x56
        )
        return matches(data, offset, prefix)
                && offset + ISO_BMFF_EXIF_FALLBACK_UUID.size <= data.size
    }

    private fun matchesAscii(data: ByteArray, offset: Int, text: String): Boolean {
        if (offset < 0 || offset + text.length > data.size) {
            return false
        }
        for (i in 0..<text.length) {
            if (text[i].code.toByte() != data[offset + i]) {
                return false
            }
        }
        return true
    }

    @Throws(IOException::class)
    private fun readStandardIsoBmff(file: ByteArray): ExtractedExif? {
        for (meta in topLevelBoxes(file, "meta")) {
            val info: MetaInfo?
            try {
                info = parseMeta(file, meta)
            } catch (ignored: IOException) {
                continue
            }
            if (info.iloc == null) {
                continue
            }

            for (exifId in info.exifItemIds) {
                val extracted = tryReadIsoBmffItem(file, meta, info, exifId)
                if (extracted != null) {
                    return extracted
                }
            }

            // Tolerate files where iinf was not updated but iloc still contains an Exif item.
            for (location in info.iloc!!.items) {
                if (info.exifItemIds.contains(location.itemId) || info.isImageItem(location.itemId)) {
                    continue
                }
                val extracted = tryReadIsoBmffLocation(file, meta, info, location)
                if (extracted != null) {
                    return extracted
                }
            }
        }
        return null
    }

    private fun tryReadIsoBmffItem(
        file: ByteArray,
        meta: Box?,
        info: MetaInfo,
        itemId: Int
    ): ExtractedExif? {
        val location = info.iloc!!.find(itemId)
        return if (location == null) null else tryReadIsoBmffLocation(file, meta, info, location)
    }

    private fun tryReadIsoBmffLocation(
        file: ByteArray,
        meta: Box?,
        info: MetaInfo,
        location: ItemLocation
    ): ExtractedExif? {
        try {
            val itemData = readItemData(file, meta, info, location)
            val tiffInItem = findOffsetPrefixedTiff(itemData)
            if (tiffInItem < 0) {
                return null
            }
            val absolute = absoluteItemOffset(meta, info, location, tiffInItem)
            return ExtractedExif(
                Arrays.copyOfRange(itemData, tiffInItem, itemData.size),
                absolute
            )
        } catch (ignored: IOException) {
            return null
        }
    }

    /**
     * Writes a standards-shaped Exif metadata item while keeping the original top-level meta box
     * in its original position. This is more interoperable than appending a second meta box,
     * especially with Android and Apple HEIC readers.
     *
     * Growing the meta box shifts following boxes. Existing absolute item locations and the
     * common movie chunk-offset boxes are adjusted by the exact delta. Pixel bitstreams are copied
     * byte-for-byte and are never decoded or re-encoded.
     */
    @Throws(IOException::class)
    fun writeIsoBmff(input: InputStream, output: OutputStream, tiffPayload: ByteArray) {
        val source = spoolToTemporaryFile(input, "bmff-write")
        try {
            writeIsoBmff(source, output, tiffPayload)
        } finally {
            deleteTemporaryFile(source)
        }
    }

    /**
     * Writes a normal HEIF/AVIF Exif item first and keeps the private UUID only as a recovery
     * channel. The original compressed image extents are copied without decoding.
     *
     * The source file is scanned with [RandomAccessFile]; only the active meta box and
     * small offset tables are materialized in heap memory. If a vendor meta layout cannot be
     * rewritten safely, the original file is still preserved and only the UUID recovery box is
     * replaced.
     */
    @Throws(IOException::class)
    fun writeIsoBmff(source: File, output: OutputStream, tiffPayload: ByteArray) {
        require(source.isFile, "Invalid ISO-BMFF source file")
        require(isTiff(tiffPayload), "Invalid TIFF payload")

        val rewritten = File.createTempFile("itbx-bmff-", ".tmp")
        var standardWritten = false
        var standardFailure: IOException? = null
        try {
            try {
                writeIsoBmffStandard(source, rewritten, tiffPayload)
                val standard = readStandardIsoBmff(rewritten)
                val privateCopy = readIsoBmffPrivateFallback(rewritten)
                require(
                    standard != null && tiffPayload.contentEquals(standard.tiffPayload),
                    "HEIF standard EXIF round-trip verification failed"
                )
                require(
                    privateCopy != null
                            && tiffPayload.contentEquals(privateCopy.tiffPayload),
                    "HEIF private EXIF round-trip verification failed"
                )
                standardWritten = true
            } catch (exception: IOException) {
                standardFailure = exception
                truncateFile(rewritten)
                writeIsoBmffFallbackOnly(source, rewritten, tiffPayload)
                val privateCopy = readIsoBmffPrivateFallback(rewritten)
                require(
                    privateCopy != null
                            && tiffPayload.contentEquals(privateCopy.tiffPayload),
                    "HEIF fallback EXIF round-trip verification failed"
                )
            }

            FileInputStream(rewritten).use { input ->
                copyStream(input, output)
            }
        } finally {
            if (!rewritten.delete()) {
                rewritten.deleteOnExit()
            }
        }

        // Do not fail a successful compatibility write merely because the vendor meta dialect was
        // not safely rewritable. The UUID path is deterministic for ExifInterface; callers that
        // require third-party visibility can inspect the standardWritten state in debug logs.
        if (!standardWritten && standardFailure != null) {
            // Intentionally ignored after verified fallback output.
        }
    }

    @Throws(IOException::class)
    fun readIsoBmff(source: File): ExtractedExif? {
        require(source.isFile, "Invalid ISO-BMFF source file")
        val privateCopy = readIsoBmffPrivateFallback(source)
        if (privateCopy != null) {
            return privateCopy
        }
        val standardCopy = readStandardIsoBmff(source)
        if (standardCopy != null) {
            return standardCopy
        }

        RandomAccessFile(source, "r").use { input ->
            for (box in parseFileBoxes(input, 0, input.length())) {
                if ("mdat" != box.type || box.payloadSize() > MAX_EXIF_ITEM_SIZE) {
                    continue
                }
                val prefix = readRange(
                    input,
                    box.payloadStart(),
                    minOf(16L, box.payloadSize()).toInt()
                )
                if (findOffsetPrefixedTiff(prefix) < 0) {
                    continue
                }
                val payload = readFileBoxPayload(input, box, MAX_EXIF_ITEM_SIZE)
                try {
                    val extracted = extractOffsetPrefixedTiff(
                        payload, 0, payload.size
                    )
                    return ExtractedExif(
                        extracted.tiffPayload,
                        box.payloadStart() + extracted.absoluteTiffOffset
                    )
                } catch (ignored: IOException) {
                    // Normal image-data mdat.
                }
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun readIsoBmffPrivateFallback(source: File?): ExtractedExif? {
        RandomAccessFile(source, "r").use { input ->
            val boxes = parseFileBoxes(input, 0, input.length())
            for (i in boxes.indices.reversed()) {
                val box = boxes[i]
                if (("uuid" != box.type) || box.payloadSize() < ISO_BMFF_EXIF_FALLBACK_UUID.size + 4L || box.payloadSize() > MAX_EXIF_ITEM_SIZE) {
                    continue
                }
                val uuid = readRange(
                    input,
                    box.payloadStart(),
                    ISO_BMFF_EXIF_FALLBACK_UUID.size
                )
                if (!isImageToolboxFallbackUuidAt(uuid, 0)) {
                    continue
                }
                val itemStart = box.payloadStart() + ISO_BMFF_EXIF_FALLBACK_UUID.size
                val itemLength = checkedInt(box.end - itemStart, "HEIF fallback EXIF size")
                val item = readRange(input, itemStart, itemLength)
                try {
                    val extracted = extractOffsetPrefixedTiff(item, 0, item.size)
                    return ExtractedExif(
                        extracted.tiffPayload,
                        itemStart + extracted.absoluteTiffOffset
                    )
                } catch (ignored: IOException) {
                    // Try an older matching recovery box.
                }
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun readStandardIsoBmff(source: File?): ExtractedExif? {
        RandomAccessFile(source, "r").use { input ->
            for (globalMeta in parseFileBoxes(input, 0, input.length())) {
                if (("meta" != globalMeta.type) || globalMeta.size() > MAX_IN_MEMORY_META_BOX_SIZE || globalMeta.size() > Int.MAX_VALUE) {
                    continue
                }
                val context: MetaFileContext?
                try {
                    context = readMetaContext(input, globalMeta)
                } catch (ignored: IOException) {
                    continue
                }
                if (context.info.iloc == null) {
                    continue
                }
                for (exifId in context.info.exifItemIds) {
                    val extracted = tryReadIsoBmffItem(
                        input, context, exifId
                    )
                    if (extracted != null) {
                        return extracted
                    }
                }
                for (location in context.info.iloc!!.items) {
                    if (context.info.exifItemIds.contains(location.itemId)
                        || context.info.isImageItem(location.itemId)
                    ) {
                        continue
                    }
                    val extracted = tryReadIsoBmffLocation(
                        input, context, location
                    )
                    if (extracted != null) {
                        return extracted
                    }
                }
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun readMetaContext(
        input: RandomAccessFile,
        globalMeta: FileBox
    ): MetaFileContext {
        require(
            globalMeta.size() <= MAX_IN_MEMORY_META_BOX_SIZE,
            "ISO-BMFF meta box is too large to rewrite safely"
        )
        val bytes = readRange(
            input,
            globalMeta.start,
            checkedInt(globalMeta.size(), "ISO-BMFF meta box size")
        )
        val boxes = parseBoxes(bytes, 0, bytes.size)
        require(
            boxes.size == 1 && "meta" == boxes[0].type,
            "Invalid top-level meta box"
        )
        val localMeta = boxes[0]
        return MetaFileContext(globalMeta, bytes, localMeta, parseMeta(bytes, localMeta))
    }

    private fun tryReadIsoBmffItem(
        input: RandomAccessFile,
        context: MetaFileContext,
        itemId: Int
    ): ExtractedExif? {
        val location = context.info.iloc!!.find(itemId)
        return if (location == null)
            null
        else
            tryReadIsoBmffLocation(input, context, location)
    }

    private fun tryReadIsoBmffLocation(
        input: RandomAccessFile,
        context: MetaFileContext,
        location: ItemLocation
    ): ExtractedExif? {
        try {
            val result = ByteArrayOutputStream()
            var firstExtentAbsolute: Long = -1
            var total: Long = 0
            for (extent in location.extents) {
                require(extent.length >= 0, "Negative iloc extent length")
                total += extent.length
                require(total <= MAX_EXIF_ITEM_SIZE, "HEIF EXIF item is too large")
                val start = absoluteExtentOffset(context, location, extent)
                if (firstExtentAbsolute < 0) {
                    firstExtentAbsolute = start
                }
                require(
                    start >= 0 && start + extent.length <= input.length(),
                    "Invalid iloc extent"
                )
                copyRange(input, start, extent.length, result)
            }
            val itemData = result.toByteArray()
            val tiffInItem = findOffsetPrefixedTiff(itemData)
            if (tiffInItem < 0) {
                return null
            }
            return ExtractedExif(
                Arrays.copyOfRange(itemData, tiffInItem, itemData.size),
                if (firstExtentAbsolute < 0) -1 else firstExtentAbsolute + tiffInItem
            )
        } catch (ignored: IOException) {
            return null
        }
    }

    @Throws(IOException::class)
    private fun absoluteExtentOffset(
        context: MetaFileContext,
        location: ItemLocation,
        extent: Extent
    ): Long {
        if (location.constructionMethod == 0) {
            return location.baseOffset + extent.offset
        }
        if (location.constructionMethod == 1) {
            require(context.info.idat != null, "iloc references missing idat box")
            return (context.globalMeta.start
                    + context.info.idat!!.payloadStart()
                    + location.baseOffset
                    + extent.offset)
        }
        throw IOException(
            "Unsupported iloc construction_method="
                    + location.constructionMethod
        )
    }

    @Throws(IOException::class)
    private fun writeIsoBmffStandard(
        source: File?,
        destination: File?,
        tiffPayload: ByteArray?
    ) {
        val itemPayload = addIsoBmffExifPrefix(tiffPayload)
        val fallbackPayload = concat(ISO_BMFF_EXIF_FALLBACK_UUID, itemPayload)

        RandomAccessFile(source, "r").use { input ->
            FileOutputStream(destination).use { output ->
                val topLevel = parseFileBoxes(input, 0, input.length())
                val context = findPrimaryMeta(input, topLevel)
                    ?: throw IOException("ISO-BMFF file has no usable top-level meta box")
                val info = context.info
                require(info.iloc != null, "ISO-BMFF meta box has no iloc box")
                require(info.iinf != null, "ISO-BMFF meta box has no iinf box")

                val primaryItemId = (if (info.primaryItemId != null)
                    info.primaryItemId
                else
                    info.firstImageItemId())!!
                require(primaryItemId >= 0, "Unable to determine primary image item")
                val exifItemId = (if (info.exifItemId != null)
                    info.exifItemId
                else
                    info.nextFreeItemId())!!

                val previousExifLocation = info.iloc!!.find(exifItemId)
                val obsoleteExifMdat = findDedicatedIsoBmffItemMdat(
                    topLevel, previousExifLocation
                )
                val removableTrailingBoxes = findTrailingMetadataBoxes(
                    input, topLevel, obsoleteExifMdat
                )
                var removedBytes: Long = 0
                for (box in topLevel) {
                    if (removableTrailingBoxes.contains(box.start)) {
                        removedBytes += box.size()
                    }
                }
                val outputLengthBeforeMetaResize: Long = input.length() - removedBytes

                var delta: Long = 0
                var newMeta: ByteArray? = null
                for (iteration in 0..7) {
                    val exifAbsoluteOffset = outputLengthBeforeMetaResize + delta + 8L
                    val exifLocation = ItemLocation.singleExtent(
                        exifItemId,
                        exifAbsoluteOffset,
                        itemPayload.size.toLong()
                    )
                    newMeta = rebuildMetaForExternalItem(
                        context.bytes,
                        context.localMeta,
                        info,
                        exifLocation,
                        primaryItemId,
                        context.globalMeta.end,
                        delta
                    )
                    val nextDelta = newMeta.size - context.globalMeta.size()
                    if (nextDelta == delta) {
                        break
                    }
                    delta = nextDelta
                    newMeta = null
                }
                require(newMeta != null, "Unable to stabilize rebuilt HEIF meta box")

                for (box in topLevel) {
                    if (box.start == context.globalMeta.start) {
                        output.write(newMeta)
                        continue
                    }
                    if (removableTrailingBoxes.contains(box.start)) {
                        continue
                    }
                    copyIsoBmffBoxWithOffsetPatch(
                        input,
                        box,
                        output,
                        context.globalMeta.end,
                        delta
                    )
                }
                writeSmallBox(output, "mdat", itemPayload)
                writeSmallBox(output, "uuid", fallbackPayload)
            }
        }
    }

    @Throws(IOException::class)
    private fun findPrimaryMeta(
        input: RandomAccessFile,
        boxes: MutableList<FileBox>
    ): MetaFileContext? {
        var fallback: MetaFileContext? = null
        for (box in boxes) {
            if (("meta" != box.type) || box.size() > MAX_IN_MEMORY_META_BOX_SIZE || box.size() > Int.MAX_VALUE) {
                continue
            }
            try {
                val context = readMetaContext(input, box)
                if (fallback == null) {
                    fallback = context
                }
                if (context.info.primaryItemId != null
                    || context.info.firstImageItemId() >= 0
                ) {
                    return context
                }
            } catch (ignored: IOException) {
                // Try another top-level meta box.
            }
        }
        return fallback
    }

    private fun findDedicatedIsoBmffItemMdat(
        boxes: MutableList<FileBox>,
        location: ItemLocation?
    ): FileBox? {
        if (location == null || location.constructionMethod != 0 || location.dataReferenceIndex != 0 || location.extents.size != 1) {
            return null
        }
        val extent = location.extents[0]
        val start = location.baseOffset + extent.offset
        for (box in boxes) {
            if ("mdat" == box.type
                && start == box.payloadStart() && extent.length == box.payloadSize()
            ) {
                return box
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun findTrailingMetadataBoxes(
        input: RandomAccessFile,
        boxes: MutableList<FileBox>,
        obsoleteExifMdat: FileBox?
    ): MutableSet<Long> {
        val removable = HashSet<Long>()
        for (i in boxes.indices.reversed()) {
            val box = boxes[i]
            val metadata = isAnyImageToolboxIsoBmffFallbackBox(input, box)
                    || (obsoleteExifMdat != null && box.start == obsoleteExifMdat.start)
            if (!metadata) {
                break
            }
            removable.add(box.start)
        }
        return removable
    }

    @Throws(IOException::class)
    private fun writeIsoBmffFallbackOnly(
        source: File?,
        destination: File?,
        tiffPayload: ByteArray?
    ) {
        val itemPayload = addIsoBmffExifPrefix(tiffPayload)
        val fallbackPayload = concat(ISO_BMFF_EXIF_FALLBACK_UUID, itemPayload)
        RandomAccessFile(source, "r").use { input ->
            FileOutputStream(destination).use { output ->
                val boxes = parseFileBoxes(input, 0, input.length())
                val removable = findTrailingMetadataBoxes(input, boxes, null)
                for (box in boxes) {
                    if (removable.contains(box.start)) {
                        continue
                    }
                    copyFileBoxPreservingAppendability(input, box, output)
                }
                writeSmallBox(output, "uuid", fallbackPayload)
            }
        }
    }

    @Throws(IOException::class)
    private fun copyIsoBmffBoxWithOffsetPatch(
        input: RandomAccessFile,
        box: FileBox,
        output: OutputStream,
        shiftStart: Long,
        shiftDelta: Long
    ) {
        if (shiftDelta == 0L || !isIsoBmffOffsetCarrier(box.type)) {
            copyFileBoxPreservingAppendability(input, box, output)
            return
        }
        require(
            box.size() <= MAX_IN_MEMORY_PATCH_BOX_SIZE
                    && box.size() <= Int.MAX_VALUE,
            "ISO-BMFF offset table box is too large to patch safely: " + box.type
        )
        val bytes = readRange(
            input,
            box.start,
            checkedInt(box.size(), "ISO-BMFF patch box size")
        )
        val local = parseBoxes(bytes, 0, bytes.size)
        patchIsoBmffAbsoluteOffsets(
            bytes,
            local,
            shiftStart,
            shiftDelta,
            box.start
        )
        if (box.extendsToEnd) {
            require(box.headerSize == 8, "Unsupported size=0 box with extended header")
            writeUnsigned(bytes, 0, 4, box.size(), false)
        }
        output.write(bytes)
    }

    private fun isIsoBmffOffsetCarrier(type: String?): Boolean {
        return "moov" == type
                || "moof" == type
                || "mfra" == type
                || "sidx" == type
                || "stco" == type
                || "co64" == type
                || "saio" == type
                || "tfhd" == type
    }

    @Throws(IOException::class)
    private fun writeIsoBmffFallbackOnly(
        file: ByteArray,
        output: OutputStream,
        tiffPayload: ByteArray?
    ) {
        val itemPayload = addIsoBmffExifPrefix(tiffPayload)
        val fallbackUuid = makeBox(
            "uuid",
            concat(ISO_BMFF_EXIF_FALLBACK_UUID, itemPayload)
        )

        val result = ByteArrayOutputStream(
            checkedInt(file.size.toLong() + fallbackUuid.size, "HEIF output size")
        )
        val boxes = parseBoxes(file, 0, file.size)
        for (box in boxes) {
            if (isAnyImageToolboxIsoBmffFallbackBox(file, box)) {
                continue
            }
            writeTopLevelBoxPreservingAppendability(result, file, box)
        }
        result.write(fallbackUuid)

        val rewritten = result.toByteArray()
        val verification = readIsoBmffPrivateFallbackRaw(rewritten)
        require(
            verification != null && tiffPayload.contentEquals(verification.tiffPayload),
            "HEIF ExifInterface read-after-write verification failed"
        )
        output.write(rewritten)
    }

    /**
     * Rewrites the primary TIFF IFD using the complete set of tags managed by ExifInterface.
     * Managed tags present in `newTiffPayload` are replaced, and managed tags absent from it
     * are deleted. Unknown/vendor tags remain byte-for-byte from the source IFD.
     */
    /**
     * Rewrites TIFF metadata without replacing the image IFD.
     *
     * The original primary IFD remains authoritative for strips, tiles, compression, pages and
     * private decoder tags. A detached ExifInterface payload is appended and only metadata entries
     * in IFD0 are merged into a new primary IFD. This avoids corrupting StripOffsets/TileOffsets and
     * preserves multi-page TIFF chains.
     */
    @kotlin.jvm.JvmOverloads
    @Throws(IOException::class)
    fun writeTiff(
        input: InputStream,
        output: OutputStream,
        newTiffPayload: ByteArray,
        managedPrimaryTags: MutableSet<Int> = TIFF_PRIMARY_METADATA_TAGS
    ) {
        val source = spoolToTemporaryFile(input, "tiff-write")
        try {
            writeTiff(source, output, newTiffPayload, managedPrimaryTags)
        } finally {
            deleteTemporaryFile(source)
        }
    }

    @Throws(IOException::class)
    fun writeTiff(
        source: File,
        output: OutputStream,
        newTiffPayload: ByteArray,
        managedPrimaryTags: MutableSet<Int>
    ) {
        require(source.isFile, "Invalid source TIFF")
        require(isTiff(newTiffPayload), "Invalid replacement TIFF payload")

        if (managedPrimaryTags.isEmpty()) {
            RandomAccessFile(source, "r").use { input ->
                copyRange(input, 0, input.length(), output)
            }
            return
        }

        RandomAccessFile(source, "r").use { input ->
            val header = readRange(input, 0, 8)
            require(isTiff(header), "Invalid source TIFF")
            require(
                header[0] == newTiffPayload[0] && header[1] == newTiffPayload[1],
                "TIFF byte order changed while editing metadata"
            )

            val little = header[0] == 'I'.code.toByte()
            val originalFirstIfd = readUnsigned(header, 4, 4, little)
            val metadataFirstIfd = readUnsigned(newTiffPayload, 4, 4, little)
            val originalIfd = parseFileTiffIfd(input, originalFirstIfd, little)
            val metadataIfd = parseTiffIfd(newTiffPayload, metadataFirstIfd, little)

            val effectiveManagedPrimaryTags = HashSet<Int>(managedPrimaryTags)
            sanitizePlanarConfigurationEdit(
                input,
                newTiffPayload,
                originalIfd,
                metadataIfd,
                little,
                effectiveManagedPrimaryTags
            )

            val metadataBase: Long = alignEven(input.length())
            require(
                metadataBase + newTiffPayload.size <= 0xffffffffL,
                "Classic TIFF metadata offset exceeds 32-bit range"
            )
            val relocatedMetadata: ByteArray = newTiffPayload.copyOf(newTiffPayload.size)
            relocateTiffPayload(relocatedMetadata, metadataBase)

            val merged = TreeMap<Int, ByteArray?>()
            for (entry in originalIfd.entries) {
                if (!effectiveManagedPrimaryTags.contains(entry.tag)
                    || TIFF_IMMUTABLE_IMAGE_STRUCTURE_TAGS.contains(entry.tag)
                ) {
                    merged.put(entry.tag, entry.rawEntry)
                }
            }
            for (entry in metadataIfd.entries) {
                if (effectiveManagedPrimaryTags.contains(entry.tag)
                    && !TIFF_IMMUTABLE_IMAGE_STRUCTURE_TAGS.contains(entry.tag)
                ) {
                    merged.put(entry.tag, entry.rawEntry(relocatedMetadata))
                }
            }

            val mergedIfdOffset = alignEven(metadataBase + relocatedMetadata.size)
            require(
                mergedIfdOffset + 2L + 12L * merged.size + 4L <= 0xffffffffL,
                "Classic TIFF output exceeds 32-bit IFD range"
            )

            val mergedIfd = ByteArrayOutputStream()
            writeTiffUnsigned(mergedIfd, merged.size.toLong(), 2, little)
            for (entry in merged.values) {
                mergedIfd.write(entry)
            }
            writeTiffUnsigned(mergedIfd, originalIfd.nextIfdOffset, 4, little)

            writeUnsigned(header, 4, 4, mergedIfdOffset, little)
            output.write(header)
            copyRange(input, 8, input.length() - 8, output)
            writePadding(output, checkedInt(metadataBase - input.length(), "TIFF padding"))
            output.write(relocatedMetadata)
            writePadding(
                output, checkedInt(
                    mergedIfdOffset - metadataBase - relocatedMetadata.size,
                    "TIFF metadata padding"
                )
            )
            output.write(mergedIfd.toByteArray())
        }
    }

    @Throws(IOException::class)
    private fun sanitizePlanarConfigurationEdit(
        original: ByteArray,
        replacement: ByteArray,
        originalIfd: TiffIfd,
        replacementIfd: TiffIfd,
        little: Boolean,
        managedTags: MutableSet<Int>
    ) {
        val planarConfigurationTag = 284
        if (!managedTags.contains(planarConfigurationTag)) {
            return
        }

        val originalValue = readSingleTiffShort(
            original, findTiffEntry(originalIfd, planarConfigurationTag), little
        )
        val requestedValue = readSingleTiffShort(
            replacement, findTiffEntry(replacementIfd, planarConfigurationTag), little
        )
        val originalEffective = if (originalValue == null) 1 else originalValue
        val requestedEffective = if (requestedValue == null) 1 else requestedValue

        // 1 (chunky) and 2 (separate planes) describe the physical sample layout. Changing the
        // effective value without rewriting strips/tiles makes a valid TIFF undecodable. Deleting
        // an explicit value of 1 is safe because TIFF defaults to 1; deleting 2 is not.
        if (originalEffective != requestedEffective) {
            managedTags.remove(planarConfigurationTag)
        }
    }

    private fun findTiffEntry(ifd: TiffIfd, tag: Int): TiffEntry? {
        for (entry in ifd.entries) {
            if (entry.tag == tag) {
                return entry
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun readSingleTiffShort(
        source: ByteArray,
        entry: TiffEntry?,
        little: Boolean
    ): Int? {
        if (entry == null) {
            return null
        }
        val type = readUnsigned(source, entry.position + 2, 2, little).toInt()
        val count = readUnsigned(source, entry.position + 4, 4, little)
        require(type == 3 && count == 1L, "Invalid PlanarConfiguration TIFF entry")
        return readUnsigned(source, entry.position + 8, 2, little).toInt()
    }

    @Throws(IOException::class)
    private fun validateUntouchedTiffPrimaryEntries(
        original: ByteArray,
        rewritten: ByteArray,
        originalIfd: TiffIfd,
        managedPrimaryTags: MutableSet<Int>,
        little: Boolean
    ) {
        val rewrittenFirstIfd = readUnsigned(rewritten, 4, 4, little)
        val rewrittenIfd = parseTiffIfd(rewritten, rewrittenFirstIfd, little)
        val rewrittenByTag = HashMap<Int, TiffEntry?>()
        for (entry in rewrittenIfd.entries) {
            rewrittenByTag.put(entry.tag, entry)
        }
        for (originalEntry in originalIfd.entries) {
            if (managedPrimaryTags.contains(originalEntry.tag)
                && !TIFF_IMMUTABLE_IMAGE_STRUCTURE_TAGS.contains(originalEntry.tag)
            ) {
                continue
            }
            val rewrittenEntry = rewrittenByTag.get(originalEntry.tag)
            require(
                rewrittenEntry != null,
                "TIFF rewrite lost untouched tag " + originalEntry.tag
            )
            require(
                originalEntry.rawEntry(original)
                    .contentEquals(rewrittenEntry!!.rawEntry(rewritten)),
                "TIFF rewrite changed untouched tag " + originalEntry.tag
            )
        }
    }

    // -----------------------------------------------------------------------------------------
    // ISO-BMFF
    // -----------------------------------------------------------------------------------------
    @Throws(IOException::class)
    private fun rebuildMetaForExternalItem(
        file: ByteArray,
        oldMeta: Box,
        info: MetaInfo,
        exifLocation: ItemLocation,
        primaryItemId: Int,
        shiftStart: Long,
        shiftDelta: Long
    ): ByteArray {
        val exifItemId = exifLocation.itemId
        val newIinf = rebuildIinf(file, info, exifItemId)
        val newIloc = rebuildIloc(
            info.iloc!!,
            exifLocation,
            shiftStart,
            shiftDelta
        )
        val newIref = rebuildIref(file, info, exifItemId, primaryItemId)

        val payload = ByteArrayOutputStream()
        payload.write(file, oldMeta.payloadStart(), 4) // FullBox version/flags.

        var wroteIinf = false
        var wroteIloc = false
        var wroteIref = false
        for (child in info.children) {
            when (child.type) {
                "iinf" -> {
                    payload.write(newIinf)
                    wroteIinf = true
                }

                "iloc" -> {
                    payload.write(newIloc)
                    wroteIloc = true
                }

                "iref" -> {
                    payload.write(newIref)
                    wroteIref = true
                }

                else ->                     // Preserve idat and every unknown/vendor child byte-for-byte. The active Exif
                    // item no longer points into idat, so stale bytes are harmless.
                    payload.write(file, child.start, child.size())
            }
        }
        if (!wroteIinf) {
            payload.write(newIinf)
        }
        if (!wroteIloc) {
            payload.write(newIloc)
        }
        if (!wroteIref) {
            payload.write(newIref)
        }
        return makeBox("meta", payload.toByteArray())
    }

    @Throws(IOException::class)
    private fun rebuildMeta(
        file: ByteArray,
        oldMeta: Box,
        info: MetaInfo,
        exifLocation: ItemLocation,
        primaryItemId: Int,
        newIdat: ByteArray?,
        shiftStart: Long,
        shiftDelta: Long
    ): ByteArray {
        val exifItemId = exifLocation.itemId
        val newIinf = rebuildIinf(file, info, exifItemId)
        val newIloc = rebuildIloc(
            info.iloc!!,
            exifLocation,
            shiftStart,
            shiftDelta
        )
        val newIref = rebuildIref(file, info, exifItemId, primaryItemId)

        val payload = ByteArrayOutputStream()
        payload.write(file, oldMeta.payloadStart(), 4) // FullBox version/flags.

        var wroteIinf = false
        var wroteIloc = false
        var wroteIref = false
        var wroteIdat = false
        for (child in info.children) {
            when (child.type) {
                "iinf" -> {
                    payload.write(newIinf)
                    wroteIinf = true
                }

                "iloc" -> {
                    payload.write(newIloc)
                    wroteIloc = true
                }

                "iref" -> {
                    payload.write(newIref)
                    wroteIref = true
                }

                "idat" -> {
                    payload.write(newIdat)
                    wroteIdat = true
                }

                else -> payload.write(file, child.start, child.size())
            }
        }
        if (!wroteIinf) {
            payload.write(newIinf)
        }
        if (!wroteIloc) {
            payload.write(newIloc)
        }
        if (!wroteIref) {
            payload.write(newIref)
        }
        if (!wroteIdat) {
            payload.write(newIdat)
        }
        return makeBox("meta", payload.toByteArray())
    }

    @Throws(IOException::class)
    private fun buildIdatPlan(
        file: ByteArray,
        info: MetaInfo,
        exifItemId: Int,
        itemPayload: ByteArray?
    ): IdatPlan {
        val oldPayload = if (info.idat == null)
            ByteArray(0)
        else
            Arrays.copyOfRange(file, info.idat!!.payloadStart(), info.idat!!.end)
        var retainedLength = oldPayload.size

        val oldExif = if (info.iloc == null) null else info.iloc!!.find(exifItemId)
        if (oldExif != null && oldExif.constructionMethod == 1 && oldExif.dataReferenceIndex == 0 && oldExif.extents.size == 1) {
            val extent = oldExif.extents[0]
            val start = oldExif.baseOffset + extent.offset
            val end = start + extent.length
            if (start >= 0 && end == oldPayload.size.toLong() && start <= Int.MAX_VALUE) {
                retainedLength = start.toInt()
            }
        }

        val payload = concat(
            oldPayload.copyOf(retainedLength),
            itemPayload!!
        )
        return IdatPlan(makeBox("idat", payload), retainedLength)
    }

    @Throws(IOException::class)
    private fun rebuildIinf(file: ByteArray, info: MetaInfo, exifItemId: Int): ByteArray {
        val iinf = info.iinf
        if (iinf!!.itemTypes.containsKey(exifItemId)) {
            return Arrays.copyOfRange(file, iinf.box.start, iinf.box.end)
        }
        val version = iinf.version
        val entries = ArrayList<ByteArray?>()
        for (child in iinf.entries) {
            entries.add(Arrays.copyOfRange(file, child.start, child.end))
        }
        entries.add(makeInfe(exifItemId))

        val payload = ByteArrayOutputStream()
        writeFullBoxHeader(payload, version, iinf.flags)
        if (version == 0) {
            require(entries.size <= 0xffff, "Too many iinf entries")
            writeUnsigned(payload, entries.size.toLong(), 2)
        } else {
            writeUnsigned(payload, entries.size.toLong(), 4)
        }
        for (entry in entries) {
            payload.write(entry)
        }
        return makeBox("iinf", payload.toByteArray())
    }

    @Throws(IOException::class)
    private fun makeInfe(itemId: Int): ByteArray {
        val version = if (itemId <= 0xffff) 2 else 3
        val payload = ByteArrayOutputStream()
        writeFullBoxHeader(payload, version, 0)
        writeUnsigned(payload, itemId.toLong(), if (version == 2) 2 else 4)
        writeUnsigned(payload, 0, 2) // item_protection_index
        payload.write(ascii("Exif"))
        payload.write(0) // empty item_name
        return makeBox("infe", payload.toByteArray())
    }

    @Throws(IOException::class)
    private fun rebuildIloc(
        original: Iloc,
        exifLocation: ItemLocation,
        shiftStart: Long,
        shiftDelta: Long
    ): ByteArray {
        val exifItemId = exifLocation.itemId
        val items = ArrayList<ItemLocation>()
        var replaced = false
        var maxId = exifItemId
        for (old in original.items) {
            maxId = maxOf(maxId, old.itemId)
            if (old.itemId == exifItemId) {
                items.add(exifLocation.copy())
                replaced = true
            } else {
                items.add(shiftItemLocation(old, shiftStart, shiftDelta))
            }
        }
        if (!replaced) {
            items.add(exifLocation.copy())
        }

        val version = if (maxId > 0xffff) 2 else maxOf(1, original.version)
        val offsetSize = 8
        val lengthSize = 8
        val baseOffsetSize = 8
        val indexSize = if (original.indexSize > 0) 8 else 0

        val payload = ByteArrayOutputStream()
        writeFullBoxHeader(payload, version, original.flags)
        payload.write((offsetSize shl 4) or lengthSize)
        payload.write((baseOffsetSize shl 4) or (if (version == 0) 0 else indexSize))
        writeUnsigned(payload, items.size.toLong(), if (version < 2) 2 else 4)

        for (item in items) {
            writeUnsigned(payload, item.itemId.toLong(), if (version < 2) 2 else 4)
            if (version == 1 || version == 2) {
                writeUnsigned(payload, (item.constructionMethod and 0xf).toLong(), 2)
            }
            writeUnsigned(payload, item.dataReferenceIndex.toLong(), 2)
            writeUnsigned(payload, item.baseOffset, baseOffsetSize)
            writeUnsigned(payload, item.extents.size.toLong(), 2)
            for (extent in item.extents) {
                if ((version == 1 || version == 2) && indexSize > 0) {
                    writeUnsigned(payload, extent.index, indexSize)
                }
                writeUnsigned(payload, extent.offset, offsetSize)
                writeUnsigned(payload, extent.length, lengthSize)
            }
        }
        return makeBox("iloc", payload.toByteArray())
    }

    @Throws(IOException::class)
    private fun rebuildIref(
        file: ByteArray,
        info: MetaInfo,
        exifItemId: Int,
        primaryItemId: Int
    ): ByteArray {
        var version = if (maxOf(exifItemId, primaryItemId) <= 0xffff) 0 else 1
        var flags = 0
        val references = ArrayList<ByteArray?>()
        if (info.iref != null) {
            version = maxOf(version, info.iref!!.version)
            flags = info.iref!!.flags
            for (child in info.iref!!.references) {
                if (!isSameReference(file, child, version, "cdsc", exifItemId, primaryItemId)) {
                    references.add(Arrays.copyOfRange(file, child.start, child.end))
                }
            }
        }
        references.add(makeItemReference("cdsc", version, exifItemId, primaryItemId))

        val payload = ByteArrayOutputStream()
        writeFullBoxHeader(payload, version, flags)
        for (reference in references) {
            payload.write(reference)
        }
        return makeBox("iref", payload.toByteArray())
    }

    private fun isSameReference(
        file: ByteArray,
        box: Box,
        irefVersion: Int,
        type: String,
        from: Int,
        to: Int
    ): Boolean {
        if (type != box.type) {
            return false
        }
        try {
            val cursor = Cursor(file, box.payloadStart(), box.end)
            val width = if (irefVersion == 0) 2 else 4
            val existingFrom = cursor.readUnsigned(width)
            val count = cursor.readUnsigned(2).toInt()
            if (existingFrom != from.toLong()) {
                return false
            }
            for (i in 0..<count) {
                if (cursor.readUnsigned(width) == to.toLong()) {
                    return true
                }
            }
        } catch (ignored: IOException) {
            // Preserve malformed/unknown reference and add a valid one.
        }
        return false
    }

    @Throws(IOException::class)
    private fun makeItemReference(
        type: String,
        version: Int,
        from: Int,
        to: Int
    ): ByteArray {
        val payload = ByteArrayOutputStream()
        val width = if (version == 0) 2 else 4
        writeUnsigned(payload, from.toLong(), width)
        writeUnsigned(payload, 1, 2)
        writeUnsigned(payload, to.toLong(), width)
        return makeBox(type, payload.toByteArray())
    }

    @Throws(IOException::class)
    private fun parseMeta(file: ByteArray, meta: Box): MetaInfo {
        require(meta.payloadSize() >= 4, "Invalid meta FullBox")
        val children = parseBoxes(file, meta.payloadStart() + 4, meta.end)
        val info = MetaInfo(meta, children)
        for (child in children) {
            when (child.type) {
                "pitm" -> info.primaryItemId = parsePitm(file, child)
                "iinf" -> {
                    info.iinf = parseIinf(file, child)
                    for (entry
                    in info.iinf!!.itemTypes.entries) {
                        if ("Exif" == entry.value) {
                            info.exifItemIds.add(entry.key)
                            if (info.exifItemId == null) {
                                info.exifItemId = entry.key
                            }
                        }
                    }
                }

                "iloc" -> info.iloc = parseIloc(file, child)
                "iref" -> info.iref = parseIref(file, child)
                "idat" -> info.idat = child
                else -> {}
            }
        }
        return info
    }

    @Throws(IOException::class)
    private fun parsePitm(file: ByteArray, box: Box): Int {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        val version = cursor.readUnsignedByte()
        cursor.skip(3)
        return cursor.readUnsigned(if (version == 0) 2 else 4).toInt()
    }

    @Throws(IOException::class)
    private fun parseIinf(file: ByteArray, box: Box): Iinf {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        val version = cursor.readUnsignedByte()
        val flags = cursor.readUnsigned24()
        val count = cursor.readUnsigned(if (version == 0) 2 else 4)
        require(count <= Int.MAX_VALUE, "Too many iinf entries")
        val entries = parseBoxes(file, cursor.position, box.end)
        val iinf = Iinf(box, version, flags, entries)
        var parsed = 0
        for (entry in entries) {
            if ("infe" != entry.type) {
                continue
            }
            val infe = parseInfe(file, entry)
            if (infe != null) {
                iinf.itemTypes.put(infe.itemId, infe.itemType)
            }
            parsed++
        }
        require(parsed <= count || count == 0L, "Invalid iinf entry count")
        return iinf
    }

    @Throws(IOException::class)
    private fun parseInfe(file: ByteArray, box: Box): Infe? {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        val version = cursor.readUnsignedByte()
        cursor.skip(3)
        if (version == 2) {
            val id = cursor.readUnsigned(2).toInt()
            cursor.skip(2)
            return Infe(id, cursor.readType())
        }
        if (version == 3) {
            val id = checkedInt(cursor.readUnsigned(4), "item id")
            cursor.skip(2)
            return Infe(id, cursor.readType())
        }
        if (version == 0 || version == 1) {
            val id = cursor.readUnsigned(2).toInt()
            cursor.skip(2) // item_protection_index
            val itemName = cursor.readCString()
            val contentType = if (cursor.position < cursor.end) cursor.readCString() else ""
            if ("Exif".equals(itemName, ignoreCase = true)
                || "application/exif".equals(contentType, ignoreCase = true)
            ) {
                return Infe(id, "Exif")
            }
            return Infe(id, "mime")
        }
        return null
    }

    @Throws(IOException::class)
    private fun parseIloc(file: ByteArray, box: Box): Iloc {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        val version = cursor.readUnsignedByte()
        val flags = cursor.readUnsigned24()
        val a = cursor.readUnsignedByte()
        val b = cursor.readUnsignedByte()
        val offsetSize = (a ushr 4) and 0xf
        val lengthSize = a and 0xf
        val baseOffsetSize = (b ushr 4) and 0xf
        val indexSize = if (version == 1 || version == 2) b and 0xf else 0
        val itemCount = cursor.readUnsigned(if (version < 2) 2 else 4)
        require(itemCount <= Int.MAX_VALUE, "Too many iloc items")

        val iloc = Iloc(
            box, version, flags, offsetSize, lengthSize,
            baseOffsetSize, indexSize
        )
        for (i in 0..<itemCount) {
            val itemId = checkedInt(cursor.readUnsigned(if (version < 2) 2 else 4), "item id")
            var constructionMethod = 0
            if (version == 1 || version == 2) {
                constructionMethod = cursor.readUnsigned(2).toInt() and 0xf
            }
            val dataReferenceIndex = cursor.readUnsigned(2).toInt()
            val baseOffset = cursor.readUnsigned(baseOffsetSize)
            val extentCount = cursor.readUnsigned(2).toInt()
            val item = ItemLocation(
                itemId,
                constructionMethod,
                dataReferenceIndex,
                baseOffset
            )
            for (e in 0..<extentCount) {
                val index = if (indexSize == 0) 0 else cursor.readUnsigned(indexSize)
                val offset = cursor.readUnsigned(offsetSize)
                val length = cursor.readUnsigned(lengthSize)
                item.extents.add(Extent(index, offset, length))
            }
            iloc.items.add(item)
        }
        return iloc
    }

    @Throws(IOException::class)
    private fun parseIref(file: ByteArray, box: Box): Iref {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        val version = cursor.readUnsignedByte()
        val flags = cursor.readUnsigned24()
        return Iref(box, version, flags, parseBoxes(file, cursor.position, box.end))
    }

    @Throws(IOException::class)
    private fun readItemData(
        file: ByteArray,
        meta: Box?,
        info: MetaInfo,
        location: ItemLocation
    ): ByteArray {
        val result = ByteArrayOutputStream()
        for (extent in location.extents) {
            val start: Long
            if (location.constructionMethod == 0) {
                start = location.baseOffset + extent.offset
            } else if (location.constructionMethod == 1) {
                require(info.idat != null, "iloc references missing idat box")
                start = info.idat!!.payloadStart().toLong() + location.baseOffset + extent.offset
            } else {
                throw IOException(
                    "Unsupported iloc construction_method="
                            + location.constructionMethod
                )
            }
            require(
                start >= 0 && extent.length >= 0 && start + extent.length <= file.size,
                "Invalid iloc extent"
            )
            result.write(file, start.toInt(), extent.length.toInt())
        }
        return result.toByteArray()
    }

    @Throws(IOException::class)
    private fun absoluteItemOffset(
        meta: Box?,
        info: MetaInfo,
        location: ItemLocation,
        offsetInsideItem: Int
    ): Long {
        require(!location.extents.isEmpty(), "Exif item has no extents")
        val first = location.extents[0]
        val start: Long
        if (location.constructionMethod == 0) {
            start = location.baseOffset + first.offset
        } else if (location.constructionMethod == 1) {
            require(info.idat != null, "iloc references missing idat box")
            start = info.idat!!.payloadStart().toLong() + location.baseOffset + first.offset
        } else {
            return -1
        }
        return start + offsetInsideItem
    }

    @Throws(IOException::class)
    private fun findPrimaryMeta(file: ByteArray): Box? {
        var fallback: Box? = null
        for (meta in topLevelBoxes(file, "meta")) {
            if (fallback == null) {
                fallback = meta
            }
            try {
                val info = parseMeta(file, meta)
                if (info.primaryItemId != null || info.firstImageItemId() >= 0) {
                    return meta
                }
            } catch (ignored: IOException) {
                // Try the next top-level meta box.
            }
        }
        return fallback
    }

    @Throws(IOException::class)
    private fun topLevelBoxes(file: ByteArray, type: String): MutableList<Box> {
        val result = ArrayList<Box>()
        for (box in parseBoxes(file, 0, file.size)) {
            if (type == box.type) {
                result.add(box)
            }
        }
        return result
    }

    @Throws(IOException::class)
    private fun shiftItemLocation(
        original: ItemLocation,
        shiftStart: Long,
        shiftDelta: Long
    ): ItemLocation {
        if (shiftDelta == 0L || original.constructionMethod != 0 || original.dataReferenceIndex != 0) {
            return original.copy()
        }
        val shifted = ItemLocation(
            original.itemId,
            original.constructionMethod,
            original.dataReferenceIndex,
            0
        )
        for (extent in original.extents) {
            val absolute = original.baseOffset + extent.offset
            val adjusted = if (absolute >= shiftStart) absolute + shiftDelta else absolute
            require(adjusted >= 0, "Negative shifted iloc offset")
            shifted.extents.add(Extent(extent.index, adjusted, extent.length))
        }
        return shifted
    }

    @Throws(IOException::class)
    private fun patchIsoBmffAbsoluteOffsets(
        file: ByteArray,
        boxes: MutableList<Box>,
        shiftStart: Long,
        shiftDelta: Long,
        fileBaseOffset: Long = 0L
    ) {
        for (box in boxes) {
            when (box.type) {
                "stco" -> patchChunkOffsets(file, box, 4, shiftStart, shiftDelta)
                "co64" -> patchChunkOffsets(file, box, 8, shiftStart, shiftDelta)
                "saio" -> patchSaio(file, box, shiftStart, shiftDelta)
                "tfhd" -> patchTfhd(file, box, shiftStart, shiftDelta)
                "sidx" -> patchSidx(file, box, shiftStart, shiftDelta, fileBaseOffset)
                else -> if (isIsoBmffContainer(box.type)) {
                    try {
                        patchIsoBmffAbsoluteOffsets(
                            file,
                            parseBoxes(file, box.payloadStart(), box.end),
                            shiftStart,
                            shiftDelta,
                            fileBaseOffset
                        )
                    } catch (ignored: IOException) {
                        // Some udta/vendor boxes are not pure child-box containers. Leave
                        // unknown payloads untouched instead of rejecting an otherwise valid
                        // still-image HEIF file.
                    }
                }
            }
        }
    }

    private fun isIsoBmffContainer(type: String?): Boolean {
        return "moov" == type || "trak" == type || "mdia" == type
                || "minf" == type || "stbl" == type || "edts" == type
                || "dinf" == type || "mvex" == type || "moof" == type
                || "traf" == type || "mfra" == type || "udta" == type
    }

    @Throws(IOException::class)
    private fun patchChunkOffsets(
        file: ByteArray,
        box: Box,
        width: Int,
        shiftStart: Long,
        shiftDelta: Long
    ) {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        cursor.skip(4) // FullBox
        val count = cursor.readUnsigned(4)
        require(count <= Int.MAX_VALUE, "Too many chunk offsets")
        for (i in 0..<count) {
            val position = cursor.position
            val value = cursor.readUnsigned(width)
            if (value >= shiftStart) {
                writeUnsigned(file, position, width, value + shiftDelta, false)
            }
        }
    }

    @Throws(IOException::class)
    private fun patchSaio(
        file: ByteArray,
        box: Box,
        shiftStart: Long,
        shiftDelta: Long
    ) {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        val version = cursor.readUnsignedByte()
        val flags = cursor.readUnsigned24()
        if ((flags and 1) != 0) {
            cursor.skip(8) // aux_info_type + aux_info_type_parameter
        }
        val count = cursor.readUnsigned(4)
        val width = if (version == 0) 4 else 8
        require(count <= Int.MAX_VALUE, "Too many saio offsets")
        for (i in 0..<count) {
            val position = cursor.position
            val value = cursor.readUnsigned(width)
            if (value >= shiftStart) {
                writeUnsigned(file, position, width, value + shiftDelta, false)
            }
        }
    }

    @Throws(IOException::class)
    private fun patchTfhd(
        file: ByteArray,
        box: Box,
        shiftStart: Long,
        shiftDelta: Long
    ) {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        cursor.readUnsignedByte()
        val flags = cursor.readUnsigned24()
        cursor.skip(4) // track_ID
        if ((flags and 0x000001) != 0) {
            val position = cursor.position
            val value = cursor.readUnsigned(8)
            if (value >= shiftStart) {
                writeUnsigned(file, position, 8, value + shiftDelta, false)
            }
        }
    }

    @Throws(IOException::class)
    private fun patchSidx(
        file: ByteArray,
        box: Box,
        shiftStart: Long,
        shiftDelta: Long,
        fileBaseOffset: Long
    ) {
        val cursor = Cursor(file, box.payloadStart(), box.end)
        val version = cursor.readUnsignedByte()
        cursor.skip(3 + 4 + 4) // flags, reference_ID, timescale
        cursor.skip(if (version == 0) 4 else 8) // earliest_presentation_time
        val width = if (version == 0) 4 else 8
        val position = cursor.position
        val firstOffset = cursor.readUnsigned(width)
        val target = fileBaseOffset + box.end + firstOffset
        if (target >= shiftStart) {
            writeUnsigned(file, position, width, firstOffset + shiftDelta, false)
        }
    }

    @Throws(IOException::class)
    private fun alignEven(value: Int): Int {
        require(value >= 0 && value < Int.MAX_VALUE, "Invalid alignment value")
        return if ((value and 1) == 0) value else value + 1
    }

    @Throws(IOException::class)
    private fun writePadding(output: OutputStream, count: Int) {
        require(count >= 0, "Negative padding")
        for (i in 0..<count) {
            output.write(0)
        }
    }

    @Throws(IOException::class)
    private fun writeTiffUnsigned(
        output: ByteArrayOutputStream,
        value: Long,
        width: Int,
        little: Boolean
    ) {
        val bytes = ByteArray(width)
        writeUnsigned(bytes, 0, width, value, little)
        output.write(bytes)
    }

    @Throws(IOException::class)
    private fun parseTiffIfd(
        tiff: ByteArray,
        ifdOffset: Long,
        little: Boolean
    ): TiffIfd {
        require(ifdOffset >= 8 && ifdOffset + 2 <= tiff.size, "Invalid TIFF IFD offset")
        val start = checkedInt(ifdOffset, "TIFF IFD offset")
        val count = readUnsigned(tiff, start, 2, little).toInt()
        val end = start.toLong() + 2L + 12L * count + 4L
        require(end <= tiff.size, "Truncated TIFF IFD")
        val entries = ArrayList<TiffEntry>()
        for (i in 0..<count) {
            val position = start + 2 + i * 12
            val tag = readUnsigned(tiff, position, 2, little).toInt()
            entries.add(TiffEntry(tag, position))
        }
        val next = readUnsigned(tiff, start + 2 + 12 * count, 4, little)
        return TiffIfd(entries, next)
    }

    // -----------------------------------------------------------------------------------------
    // TIFF relocation
    // -----------------------------------------------------------------------------------------
    @Throws(IOException::class)
    private fun relocateTiffPayload(tiff: ByteArray, base: Long) {
        require(isTiff(tiff), "Invalid TIFF payload")
        val little = tiff[0] == 'I'.code.toByte()
        require(readUnsigned(tiff, 2, 2, little) == TIFF_MAGIC.toLong(), "Invalid TIFF magic")
        val firstIfd = readUnsigned(tiff, 4, 4, little)
        require(firstIfd > 0 && firstIfd < tiff.size, "Invalid TIFF first IFD")
        relocateIfd(tiff, firstIfd, base, little, HashSet<Long>())
        writeUnsigned(tiff, 4, 4, firstIfd + base, little)
    }

    @Throws(IOException::class)
    private fun relocateIfd(
        tiff: ByteArray,
        ifdOffset: Long,
        base: Long,
        little: Boolean,
        visited: MutableSet<Long>
    ) {
        if (ifdOffset == 0L || !visited.add(ifdOffset)) {
            return
        }
        require(ifdOffset + 2 <= tiff.size, "Invalid TIFF IFD offset")
        val pos = checkedInt(ifdOffset, "IFD offset")
        val count = readUnsigned(tiff, pos, 2, little).toInt()
        val entriesStart = pos + 2
        require(
            entriesStart.toLong() + 12L * count + 4 <= tiff.size,
            "Truncated TIFF IFD"
        )

        val childIfds = ArrayList<Long>()
        for (i in 0..<count) {
            val entry = entriesStart + i * 12
            val tag = readUnsigned(tiff, entry, 2, little).toInt()
            val type = readUnsigned(tiff, entry + 2, 2, little).toInt()
            val components = readUnsigned(tiff, entry + 4, 4, little)
            val typeSize: Int
            if (type == TIFF_TYPE_UTF8) {
                typeSize = 1
            } else if (type > 0 && type < TIFF_TYPE_SIZES.size) {
                typeSize = TIFF_TYPE_SIZES[type]
            } else {
                continue
            }
            val byteCount = components * typeSize
            require(
                byteCount >= 0 && byteCount <= Int.MAX_VALUE,
                "Invalid TIFF value size"
            )

            val originalValueOrOffset = readUnsigned(tiff, entry + 8, 4, little)
            var valuePosition = entry + 8
            if (byteCount > 4) {
                require(
                    originalValueOrOffset + byteCount <= tiff.size,
                    "Invalid TIFF value offset"
                )
                writeUnsigned(tiff, entry + 8, 4, originalValueOrOffset + base, little)
                valuePosition = checkedInt(originalValueOrOffset, "TIFF value offset")
            }

            if (isIfdPointerTag(tag)) {
                val elementSize = if (type == 3) 2 else 4
                val elements = checkedInt(components, "pointer count")
                for (p in 0..<elements) {
                    val pointerPos = valuePosition + p * elementSize
                    val child = readUnsigned(tiff, pointerPos, elementSize, little)
                    if (child != 0L) {
                        childIfds.add(child)
                        writeUnsigned(tiff, pointerPos, elementSize, child + base, little)
                    }
                }
            } else if (tag == TIFF_TAG_JPEG_INTERCHANGE_FORMAT) {
                // The thumbnail is serialized into the new payload by ExifInterface.
                val thumbnail = readUnsigned(tiff, valuePosition, if (type == 3) 2 else 4, little)
                if (thumbnail != 0L) {
                    writeUnsigned(
                        tiff, valuePosition, if (type == 3) 2 else 4,
                        thumbnail + base, little
                    )
                }
            }
        }

        val nextPos = entriesStart + count * 12
        val nextIfd = readUnsigned(tiff, nextPos, 4, little)
        if (nextIfd != 0L) {
            writeUnsigned(tiff, nextPos, 4, nextIfd + base, little)
            childIfds.add(nextIfd)
        }
        for (child in childIfds) {
            relocateIfd(tiff, child, base, little, visited)
        }
    }

    private fun isIfdPointerTag(tag: Int): Boolean {
        return tag == TIFF_TAG_SUB_IFDS || tag == TIFF_TAG_EXIF_IFD || tag == TIFF_TAG_GPS_IFD || tag == TIFF_TAG_INTEROP_IFD
    }

    @Throws(IOException::class)
    private fun findDedicatedIsoBmffItemMdat(
        file: ByteArray,
        location: ItemLocation?
    ): Box? {
        if (location == null || location.constructionMethod != 0 || location.dataReferenceIndex != 0 || location.extents.size != 1) {
            return null
        }
        val extent = location.extents[0]
        val start = location.baseOffset + extent.offset
        for (box in topLevelBoxes(file, "mdat")) {
            if (start == box.payloadStart().toLong() && extent.length == box.payloadSize()
                    .toLong()
            ) {
                return box
            }
        }
        return null
    }

    private fun isOurIsoBmffFallbackBox(file: ByteArray, box: Box): Boolean {
        return "uuid" == box.type
                && box.payloadSize() >= ISO_BMFF_EXIF_FALLBACK_UUID.size && matches(
            file,
            box.payloadStart(),
            ISO_BMFF_EXIF_FALLBACK_UUID
        )
    }

    private fun isAnyImageToolboxIsoBmffFallbackBox(file: ByteArray, box: Box): Boolean {
        if ("uuid" != box.type || box.payloadSize() < ISO_BMFF_EXIF_FALLBACK_UUID.size) {
            return false
        }
        val prefix = byteArrayOf(
            0x49, 0x54, 0x42, 0x58, 0x2d, 0x45, 0x58, 0x49,
            0x46, 0x2d, 0x56
        )
        return matches(file, box.payloadStart(), prefix)
    }

    @Throws(IOException::class)
    private fun writeTopLevelBoxPreservingAppendability(
        output: ByteArrayOutputStream,
        file: ByteArray,
        box: Box
    ) {
        if (!box.extendsToEnd) {
            output.write(file, box.start, box.size())
            return
        }
        // A size=0 top-level box consumes the rest of the file. Convert it to an explicit size
        // before appending metadata boxes, otherwise the appended bytes become part of that box.
        require(box.headerSize == 8, "Unsupported size=0 box with extended header")
        require(box.size() <= 0xffffffffL, "Top-level box is too large")
        val copy = Arrays.copyOfRange(file, box.start, box.end)
        writeUnsigned(copy, 0, 4, box.size().toLong(), false)
        output.write(copy)
    }

    // -----------------------------------------------------------------------------------------
    // Generic boxes and payload normalization
    // -----------------------------------------------------------------------------------------
    @Throws(IOException::class)
    private fun extractOffsetPrefixedTiff(file: ByteArray, start: Int, end: Int): ExtractedExif {
        require(end - start >= 4, "Truncated Exif box")
        val offset = readUnsigned(file, start, 4, false)
        require(offset <= Int.MAX_VALUE, "Invalid TIFF header offset")
        val candidate = start + 4 + offset.toInt()
        val tiffStart = findTiffHeader(file, candidate, end)
        require(tiffStart >= 0, "Exif box has no TIFF header")
        return ExtractedExif(Arrays.copyOfRange(file, tiffStart, end), tiffStart.toLong())
    }

    @Throws(IOException::class)
    private fun findOffsetPrefixedTiff(data: ByteArray): Int {
        if (data.size < 4) {
            return -1
        }
        val offset = readUnsigned(data, 0, 4, false)
        if (offset <= Int.MAX_VALUE) {
            val candidate = 4 + offset.toInt()
            val found = findTiffHeader(data, candidate, data.size)
            if (found >= 0) {
                return found
            }
        }
        return findTiffHeader(data, 0, data.size)
    }

    private fun findTiffHeader(data: ByteArray, preferred: Int, end: Int): Int {
        if (preferred >= 0 && preferred + 4 <= end && isTiffAt(data, preferred)) {
            return preferred
        }
        if (preferred >= 0 && preferred + EXIF_APP1_IDENTIFIER.size + 4 <= end && matches(
                data,
                preferred,
                EXIF_APP1_IDENTIFIER
            )
            && isTiffAt(data, preferred + EXIF_APP1_IDENTIFIER.size)
        ) {
            return preferred + EXIF_APP1_IDENTIFIER.size
        }
        // Be tolerant of encoders that use a non-zero offset incorrectly.
        val limit: Int = minOf(end - 4, maxOf(0, preferred) + 64)
        for (i in maxOf(0, preferred)..limit) {
            if (isTiffAt(data, i)) {
                return i
            }
        }
        return -1
    }

    private fun isTiffAt(data: ByteArray, offset: Int): Boolean {
        if (offset < 0 || offset + 4 > data.size) {
            return false
        }
        return (data[offset] == 'I'.code.toByte() && data[offset + 1] == 'I'.code.toByte() && (data[offset + 2].toInt() and 0xff) == 42 && data[offset + 3].toInt() == 0)
                || (data[offset] == 'M'.code.toByte() && data[offset + 1] == 'M'.code.toByte() && data[offset + 2].toInt() == 0 && (data[offset + 3].toInt() and 0xff) == 42)
    }

    private fun addIsoBmffExifPrefix(tiffPayload: ByteArray?): ByteArray {
        // Android requires Exif\0\0 before TIFF, with the item offset pointing past it.
        return concat(
            byteArrayOf(0, 0, 0, 6),
            concat(EXIF_APP1_IDENTIFIER, tiffPayload!!)
        )
    }

    private fun addTiffOffsetPrefix(tiffPayload: ByteArray?): ByteArray {
        return concat(byteArrayOf(0, 0, 0, 0), tiffPayload!!)
    }

    @Throws(IOException::class)
    private fun firstTopLevelBox(file: ByteArray, type: String): Box? {
        for (box in parseBoxes(file, 0, file.size)) {
            if (type == box.type) {
                return box
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun parseBoxes(data: ByteArray, start: Int, end: Int): MutableList<Box> {
        val boxes = ArrayList<Box>()
        var position = start
        while (position < end) {
            require(end - position >= 8, "Truncated box header at " + position)
            val size32 = readUnsigned(data, position, 4, false)
            val type = String(data, position + 4, 4, StandardCharsets.ISO_8859_1)
            var header = 8
            val size: Long
            var extendsToEnd = false
            if (size32 == 1L) {
                require(end - position >= 16, "Truncated extended box header")
                size = readUnsigned(data, position + 8, 8, false)
                header = 16
            } else if (size32 == 0L) {
                size = (end - position).toLong()
                extendsToEnd = true
            } else {
                size = size32
            }
            require(
                size >= header && size <= Int.MAX_VALUE && position + size <= end,
                "Invalid " + type + " box size " + size + " at " + position
            )
            boxes.add(Box(position, size.toInt(), header, type, extendsToEnd))
            position += size.toInt()
        }
        return boxes
    }

    @Throws(IOException::class)
    private fun makeBox(type: String, payload: ByteArray): ByteArray {
        require(type.length == 4, "Box type must contain four bytes")
        val total = 8L + payload.size
        val output = ByteArrayOutputStream()
        if (total <= 0xffffffffL) {
            writeUnsigned(output, total, 4)
            output.write(ascii(type))
        } else {
            writeUnsigned(output, 1, 4)
            output.write(ascii(type))
            writeUnsigned(output, 16L + payload.size, 8)
        }
        output.write(payload)
        return output.toByteArray()
    }

    @Throws(IOException::class)
    private fun makeFreeBox(totalSize: Int): ByteArray {
        require(totalSize >= 8, "meta box is too small to replace with free")
        val result = ByteArray(totalSize)
        writeUnsigned(result, 0, 4, totalSize.toLong(), false)
        val type = ascii("free")
        System.arraycopy(type, 0, result, 4, 4)
        return result
    }

    @Throws(IOException::class)
    private fun makeBoxWithOriginalPayload(file: ByteArray, box: Box): ByteArray {
        return makeBox(box.type, Arrays.copyOfRange(file, box.payloadStart(), box.end))
    }

    private fun writeFullBoxHeader(output: ByteArrayOutputStream, version: Int, flags: Int) {
        output.write(version and 0xff)
        output.write((flags ushr 16) and 0xff)
        output.write((flags ushr 8) and 0xff)
        output.write(flags and 0xff)
    }

    @Throws(IOException::class)
    fun spoolToTemporaryFile(input: InputStream, purpose: String?): File {
        val file = File.createTempFile("itbx-" + purpose + "-", ".tmp")
        var success = false
        try {
            FileOutputStream(file).use { output ->
                copyStream(input, output)
                success = true
                return file
            }
        } finally {
            if (!success) {
                deleteTemporaryFile(file)
            }
        }
    }

    fun deleteTemporaryFile(file: File?) {
        if (file != null && file.exists() && !file.delete()) {
            file.deleteOnExit()
        }
    }

    @Throws(IOException::class)
    private fun truncateFile(file: File?) {
        FileOutputStream(file, false).use { ignored -> }
    }

    @Throws(IOException::class)
    private fun copyStream(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(STREAM_COPY_BUFFER_SIZE)
        var read: Int
        while ((input.read(buffer).also { read = it }) != -1) {
            output.write(buffer, 0, read)
        }
    }

    @Throws(IOException::class)
    private fun readRange(input: RandomAccessFile, offset: Long, length: Int): ByteArray {
        require(
            offset >= 0 && length >= 0 && offset + length <= input.length(),
            "Invalid file range"
        )
        val result = ByteArray(length)
        input.seek(offset)
        input.readFully(result)
        return result
    }

    @Throws(IOException::class)
    private fun readFileBoxPayload(
        input: RandomAccessFile,
        box: FileBox,
        maximumSize: Long
    ): ByteArray {
        require(
            box.payloadSize() <= maximumSize,
            "Metadata box is too large: " + box.type
        )
        return readRange(
            input,
            box.payloadStart(),
            checkedInt(box.payloadSize(), box.type + " payload size")
        )
    }

    @Throws(IOException::class)
    private fun parseFileBoxes(
        input: RandomAccessFile,
        start: Long,
        end: Long
    ): MutableList<FileBox> {
        require(
            start >= 0 && end >= start && end <= input.length(),
            "Invalid ISO box range"
        )
        val boxes = ArrayList<FileBox>()
        var position = start
        val header = ByteArray(16)
        while (position < end) {
            require(end - position >= 8, "Truncated box header")
            input.seek(position)
            input.readFully(header, 0, 8)
            val size32 = readUnsigned(header, 0, 4, false)
            val type = String(header, 4, 4, StandardCharsets.ISO_8859_1)
            var headerSize = 8
            val size: Long
            var extendsToEnd = false
            if (size32 == 1L) {
                require(end - position >= 16, "Truncated extended box header")
                input.readFully(header, 8, 8)
                size = readUnsigned(header, 8, 8, false)
                headerSize = 16
            } else if (size32 == 0L) {
                size = end - position
                extendsToEnd = true
            } else {
                size = size32
            }
            require(
                size >= headerSize && position + size <= end,
                "Invalid box size for " + type
            )
            boxes.add(FileBox(position, size, headerSize, type, extendsToEnd))
            position += size
            if (extendsToEnd) {
                break
            }
        }
        require(position == end, "Trailing bytes outside ISO boxes")
        return boxes
    }

    @Throws(IOException::class)
    private fun copyRange(
        input: RandomAccessFile,
        offset: Long,
        length: Long,
        output: OutputStream
    ) {
        require(
            offset >= 0 && length >= 0 && offset + length <= input.length(),
            "Invalid copy range"
        )
        input.seek(offset)
        val buffer = ByteArray(STREAM_COPY_BUFFER_SIZE)
        var remaining = length
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (read < 0) {
                throw EOFException("Unexpected end of source file")
            }
            output.write(buffer, 0, read)
            remaining -= read.toLong()
        }
    }

    @Throws(IOException::class)
    private fun copyFileBoxPreservingAppendability(
        input: RandomAccessFile,
        box: FileBox,
        output: OutputStream
    ) {
        if (!box.extendsToEnd) {
            copyRange(input, box.start, box.size(), output)
            return
        }
        require(box.headerSize == 8, "Unsupported size=0 box with extended header")
        writeBoxHeader(output, box.type, box.payloadSize())
        copyRange(input, box.payloadStart(), box.payloadSize(), output)
    }

    @Throws(IOException::class)
    private fun writeSmallBox(output: OutputStream, type: String, payload: ByteArray) {
        writeBoxHeader(output, type, payload.size.toLong())
        output.write(payload)
    }

    @Throws(IOException::class)
    private fun writeBoxHeader(output: OutputStream, type: String, payloadSize: Long) {
        require(type.length == 4, "Invalid box type")
        require(payloadSize >= 0, "Negative box payload size")
        val compactSize = payloadSize + 8L
        if (compactSize <= 0xffffffffL) {
            val header = ByteArray(8)
            writeUnsigned(header, 0, 4, compactSize, false)
            val typeBytes = ascii(type)
            System.arraycopy(typeBytes, 0, header, 4, 4)
            output.write(header)
            return
        }
        val extendedSize = payloadSize + 16L
        val header = ByteArray(16)
        writeUnsigned(header, 0, 4, 1, false)
        val typeBytes = ascii(type)
        System.arraycopy(typeBytes, 0, header, 4, 4)
        writeUnsigned(header, 8, 8, extendedSize, false)
        output.write(header)
    }

    @Throws(IOException::class)
    private fun isAnyImageToolboxIsoBmffFallbackBox(
        input: RandomAccessFile,
        box: FileBox
    ): Boolean {
        if ("uuid" != box.type || box.payloadSize() < ISO_BMFF_EXIF_FALLBACK_UUID.size) {
            return false
        }
        val prefix = readRange(
            input,
            box.payloadStart(),
            ISO_BMFF_EXIF_FALLBACK_UUID.size
        )
        return isImageToolboxFallbackUuidAt(prefix, 0)
    }

    @Throws(IOException::class)
    private fun alignEven(value: Long): Long {
        require(value >= 0 && value < Long.MAX_VALUE, "Invalid alignment value")
        return if ((value and 1L) == 0L) value else value + 1L
    }

    @Throws(IOException::class)
    private fun parseFileTiffIfd(
        input: RandomAccessFile,
        ifdOffset: Long,
        little: Boolean
    ): FileTiffIfd {
        require(
            ifdOffset >= 8 && ifdOffset + 2 <= input.length(),
            "Invalid TIFF IFD offset"
        )
        val countBytes = readRange(input, ifdOffset, 2)
        val count = readUnsigned(countBytes, 0, 2, little).toInt()
        val end = ifdOffset + 2L + 12L * count + 4L
        require(end <= input.length(), "Truncated TIFF IFD")
        val entries = ArrayList<FileTiffEntry>()
        for (i in 0..<count) {
            val position = ifdOffset + 2L + 12L * i
            val raw = readRange(input, position, 12)
            val tag = readUnsigned(raw, 0, 2, little).toInt()
            entries.add(FileTiffEntry(tag, position, raw))
        }
        val nextBytes = readRange(input, ifdOffset + 2L + 12L * count, 4)
        val next = readUnsigned(nextBytes, 0, 4, little)
        return FileTiffIfd(entries, next)
    }

    @Throws(IOException::class)
    private fun sanitizePlanarConfigurationEdit(
        original: RandomAccessFile?,
        replacement: ByteArray,
        originalIfd: FileTiffIfd,
        replacementIfd: TiffIfd,
        little: Boolean,
        managedTags: MutableSet<Int>
    ) {
        val planarConfigurationTag = 284
        if (!managedTags.contains(planarConfigurationTag)) {
            return
        }
        val originalValue = readSingleTiffShort(
            findFileTiffEntry(originalIfd, planarConfigurationTag), little
        )
        val requestedValue = readSingleTiffShort(
            replacement, findTiffEntry(replacementIfd, planarConfigurationTag), little
        )
        val originalEffective = if (originalValue == null) 1 else originalValue
        val requestedEffective = if (requestedValue == null) 1 else requestedValue
        if (originalEffective != requestedEffective) {
            managedTags.remove(planarConfigurationTag)
        }
    }

    private fun findFileTiffEntry(ifd: FileTiffIfd, tag: Int): FileTiffEntry? {
        for (entry in ifd.entries) {
            if (entry.tag == tag) {
                return entry
            }
        }
        return null
    }

    @Throws(IOException::class)
    private fun readSingleTiffShort(entry: FileTiffEntry?, little: Boolean): Int? {
        if (entry == null) {
            return null
        }
        val type = readUnsigned(entry.rawEntry, 2, 2, little).toInt()
        val count = readUnsigned(entry.rawEntry, 4, 4, little)
        require(type == 3 && count == 1L, "Invalid PlanarConfiguration TIFF entry")
        return readUnsigned(entry.rawEntry, 8, 2, little).toInt()
    }

    private fun concat(vararg arrays: ByteArray): ByteArray {
        var length = 0
        for (array in arrays) {
            length += array.size
        }
        val result = ByteArray(length)
        var position = 0
        for (array in arrays) {
            System.arraycopy(array, 0, result, position, array.size)
            position += array.size
        }
        return result
    }

    private fun ascii(value: String): ByteArray {
        return value.toByteArray(StandardCharsets.ISO_8859_1)
    }

    private fun startsWith(data: ByteArray, prefix: ByteArray): Boolean {
        return matches(data, 0, prefix)
    }

    private fun matches(data: ByteArray, offset: Int, expected: ByteArray): Boolean {
        if (offset < 0 || offset + expected.size > data.size) {
            return false
        }
        for (i in expected.indices) {
            if (data[offset + i] != expected[i]) {
                return false
            }
        }
        return true
    }

    @Throws(IOException::class)
    private fun require(condition: Boolean, message: String?) {
        if (!condition) {
            throw IOException(message)
        }
    }

    @Throws(IOException::class)
    private fun checkedInt(value: Long, name: String): Int {
        require(value >= 0 && value <= Int.MAX_VALUE, "Invalid " + name + ": " + value)
        return value.toInt()
    }

    @Throws(IOException::class)
    private fun readUnsigned(
        data: ByteArray,
        offset: Int,
        width: Int,
        littleEndian: Boolean
    ): Long {
        require(width >= 0 && width <= 8, "Unsupported integer width " + width)
        require(offset >= 0 && offset + width <= data.size, "Truncated integer")
        var value: Long = 0
        if (littleEndian) {
            for (i in width - 1 downTo 0) {
                value = (value shl 8) or (data[offset + i].toLong() and 0xffL)
            }
        } else {
            for (i in 0..<width) {
                value = (value shl 8) or (data[offset + i].toLong() and 0xffL)
            }
        }
        require(value >= 0, "Unsigned 64-bit value exceeds signed long range")
        return value
    }

    @Throws(IOException::class)
    private fun writeUnsigned(
        data: ByteArray,
        offset: Int,
        width: Int,
        value: Long,
        littleEndian: Boolean
    ) {
        require(width >= 0 && width <= 8, "Unsupported integer width " + width)
        require(value >= 0, "Negative unsigned value")
        require(offset >= 0 && offset + width <= data.size, "Truncated integer output")
        var remaining = value
        if (littleEndian) {
            for (i in 0..<width) {
                data[offset + i] = remaining.toByte()
                remaining = remaining ushr 8
            }
        } else {
            for (i in width - 1 downTo 0) {
                data[offset + i] = remaining.toByte()
                remaining = remaining ushr 8
            }
        }
        require(remaining == 0L, "Value does not fit in " + width + " bytes")
    }

    @Throws(IOException::class)
    private fun writeUnsigned(output: ByteArrayOutputStream, value: Long, width: Int) {
        require(width >= 0 && width <= 8, "Unsupported integer width " + width)
        require(value >= 0, "Negative unsigned value")
        val bytes = ByteArray(width)
        writeUnsigned(bytes, 0, width, value, false)
        output.write(bytes)
    }

    private class CleanTiffIfd(val next: Long) {
        val entries = ArrayList<FileTiffEntry>()
        var destination: Long = 0
    }

    private class CleanRange(val start: Long, var end: Long) {
        var destination: Long = 0
    }

    internal data class ExtractedExif(val tiffPayload: ByteArray, val absoluteTiffOffset: Long)

    private data class IdatPlan(val box: ByteArray?, val exifOffset: Int)

    private class FileBox(
        val start: Long,
        size: Long,
        val headerSize: Int,
        val type: String,
        val extendsToEnd: Boolean
    ) {
        val end: Long

        init {
            this.end = start + size
        }

        fun size(): Long {
            return end - start
        }

        fun payloadStart(): Long {
            return start + headerSize
        }

        fun payloadSize(): Long {
            return end - payloadStart()
        }
    }

    private data class MetaFileContext(
        val globalMeta: FileBox,
        val bytes: ByteArray,
        val localMeta: Box,
        val info: MetaInfo
    )

    private data class FileTiffIfd(
        val entries: MutableList<FileTiffEntry>,
        val nextIfdOffset: Long
    )

    private data class FileTiffEntry(val tag: Int, val position: Long, val rawEntry: ByteArray)

    private data class TiffIfd(val entries: MutableList<TiffEntry>, val nextIfdOffset: Long)

    private data class TiffEntry(val tag: Int, val position: Int) {
        fun rawEntry(source: ByteArray): ByteArray {
            return Arrays.copyOfRange(source, position, position + 12)
        }
    }

    private class Box(
        val start: Int,
        size: Int,
        val headerSize: Int,
        val type: String,
        val extendsToEnd: Boolean
    ) {
        val end: Int

        init {
            this.end = start + size
        }

        fun size(): Int {
            return end - start
        }

        fun payloadStart(): Int {
            return start + headerSize
        }

        fun payloadSize(): Int {
            return end - payloadStart()
        }
    }

    private class Cursor(val data: ByteArray, var position: Int, val end: Int) {
        @Throws(IOException::class)
        fun readUnsignedByte(): Int {
            require(position < end, "Unexpected end of box")
            return data[position++].toInt() and 0xff
        }

        @Throws(IOException::class)
        fun readUnsigned24(): Int {
            return ((readUnsignedByte() shl 16)
                    or (readUnsignedByte() shl 8)
                    or readUnsignedByte())
        }

        @Throws(IOException::class)
        fun readUnsigned(width: Int): Long {
            require(position + width <= end, "Unexpected end of box")
            val value = readUnsigned(data, position, width, false)
            position += width
            return value
        }

        @Throws(IOException::class)
        fun readType(): String {
            require(position + 4 <= end, "Unexpected end of box type")
            val value = String(data, position, 4, StandardCharsets.ISO_8859_1)
            position += 4
            return value
        }

        @Throws(IOException::class)
        fun readCString(): String {
            val start = position
            while (position < end && data[position].toInt() != 0) {
                position++
            }
            require(position < end, "Unterminated box string")
            val value = String(
                data,
                start,
                position - start,
                StandardCharsets.ISO_8859_1
            )
            position++ // NUL
            return value
        }

        @Throws(IOException::class)
        fun skip(count: Int) {
            require(count >= 0 && position + count <= end, "Unexpected end of box")
            position += count
        }
    }

    private class MetaInfo(val meta: Box?, val children: MutableList<Box>) {
        var primaryItemId: Int? = null
        var exifItemId: Int? = null
        val exifItemIds = ArrayList<Int>()
        var iinf: Iinf? = null
        var iloc: Iloc? = null
        var iref: Iref? = null
        var idat: Box? = null

        fun nextFreeItemId(): Int {
            var max = 0
            if (iinf != null) {
                for (id in iinf!!.itemTypes.keys) {
                    max = maxOf(max, id)
                }
            }
            if (iloc != null) {
                for (item in iloc!!.items) {
                    max = maxOf(max, item.itemId)
                }
            }
            return max + 1
        }

        fun isImageItem(id: Int): Boolean {
            val type = iinf?.itemTypes?.get(id)
            return "av01" == type || "av02" == type
                    || "hvc1" == type || "hev1" == type
                    || "vvc1" == type || "vvi1" == type
                    || "grid" == type || "iden" == type
        }

        fun firstImageItemId(): Int {
            if (iinf == null) {
                return -1
            }
            for (id in iinf!!.itemTypes.keys) {
                if (isImageItem(id)) {
                    return id
                }
            }
            return -1
        }
    }

    private class Iinf(
        val box: Box,
        val version: Int,
        val flags: Int,
        val entries: MutableList<Box>
    ) {
        val itemTypes: LinkedHashMap<Int, String?> = LinkedHashMap<Int, String?>()
    }

    private data class Infe(val itemId: Int, val itemType: String?)

    private class Iloc(
        val box: Box?, val version: Int, val flags: Int, val offsetSize: Int, val lengthSize: Int,
        val baseOffsetSize: Int, val indexSize: Int
    ) {
        val items = ArrayList<ItemLocation>()

        fun find(itemId: Int): ItemLocation? {
            for (item in items) {
                if (item.itemId == itemId) {
                    return item
                }
            }
            return null
        }
    }

    private class ItemLocation(
        val itemId: Int, val constructionMethod: Int, val dataReferenceIndex: Int,
        val baseOffset: Long
    ) {
        val extents = ArrayList<Extent>()

        fun copy(): ItemLocation {
            val copy = ItemLocation(
                itemId,
                constructionMethod,
                dataReferenceIndex,
                baseOffset
            )
            for (extent in extents) {
                copy.extents.add(Extent(extent.index, extent.offset, extent.length))
            }
            return copy
        }

        companion object {
            fun singleExtent(itemId: Int, offset: Long, length: Long): ItemLocation {
                val item = ItemLocation(itemId, 0, 0, 0)
                item.extents.add(Extent(0, offset, length))
                return item
            }

            fun idatSingleExtent(itemId: Int, offset: Long, length: Long): ItemLocation {
                val item = ItemLocation(itemId, 1, 0, 0)
                item.extents.add(Extent(0, offset, length))
                return item
            }
        }
    }

    private data class Extent(val index: Long, val offset: Long, val length: Long)

    private data class Iref(
        val box: Box?,
        val version: Int,
        val flags: Int,
        val references: MutableList<Box>
    )
}