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

import android.graphics.ColorSpace
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.graphics.createBitmap
import com.t8rin.trickle.colorProfile
import java.nio.ByteBuffer

internal fun ByteArray.preferDisplayP3Nclx() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

    val source = ByteBuffer.wrap(this)
    val profile = runCatching { source.redundantDisplayP3Profile() }.getOrNull() ?: return
    // Keep property indices and offsets intact in the decoder's private input buffer.
    source.putInt(profile.start + 4, FREE)
}

@RequiresApi(Build.VERSION_CODES.O)
private fun ByteBuffer.redundantDisplayP3Profile(): Box? {
    val meta = boxes(0, capacity()).firstOrNull { it.type == META } ?: return null
    val metadata = boxes(meta.payload + 4, meta.end)
    val pitm = metadata.firstOrNull { it.type == PITM } ?: return null
    val primaryId = getUnsigned(pitm.payload + 4, if (get(pitm.payload) == 0.toByte()) 2 else 4)
    val iprp = metadata.firstOrNull { it.type == IPRP } ?: return null
    val container = boxes(iprp.payload, iprp.end)
    val ipco = container.firstOrNull { it.type == IPCO } ?: return null
    val ipma = container.firstOrNull { it.type == IPMA } ?: return null
    val entries = boxes(ipco.payload, ipco.end)
    val properties = ignorablePrimaryProperties(ipma, primaryId, entries)
    if (properties.keys.none { it.type == HVCC }) return null
    if (properties.keys.none {
            it.type == COLR && it.size >= 19 && getInt(it.payload) == NCLX &&
                    getShort(it.payload + 4).toInt() == 12 && getShort(it.payload + 6).toInt() == 13
        }
    ) return null

    val profile = properties.keys.singleOrNull {
        it.type == COLR && it.size >= 12 && getInt(it.payload) in ICC_TYPES
    } ?: return null
    if (properties[profile] != true) return null
    val expected = DisplayP3Profile.bytes ?: return null
    val start = profile.payload + 4
    return profile.takeIf {
        profile.end - start == expected.size && expected.indices.all { get(start + it) == expected[it] }
    }
}

private fun ByteBuffer.ignorablePrimaryProperties(
    ipma: Box,
    primaryId: Long,
    entries: List<Box>
): Map<Box, Boolean> {
    val input = duplicate().apply {
        limit(ipma.end)
        position(ipma.payload)
    }
    val flags = input.int
    val itemCount = input.int
    val itemIdSize = if (flags ushr 24 == 0) 2 else 4
    val indexSize = if (flags and 1 == 0) 1 else 2
    val essential = if (indexSize == 1) 0x80 else 0x8000
    val primary = mutableMapOf<Box, Boolean>()
    val otherItems = mutableSetOf<Box>()
    repeat(itemCount) {
        val itemId = input.readUnsigned(itemIdSize)
        val count = input.readUnsigned(1).toInt()
        repeat(count) {
            val association = input.readUnsigned(indexSize).toInt()
            val index = association and (essential - 1)
            entries.getOrNull(index - 1)?.let { property ->
                if (itemId == primaryId) {
                    primary[property] = primary[property] == true || association and essential != 0
                } else {
                    otherItems.add(property)
                }
            }
        }
    }
    return primary.mapValues { (property, isEssential) -> !isEssential && property !in otherItems }
}

@RequiresApi(Build.VERSION_CODES.O)
private object DisplayP3Profile {
    val bytes by lazy {
        val sample = createBitmap(1, 1, colorSpace = ColorSpace.get(ColorSpace.Named.DISPLAY_P3))
        try {
            sample.colorProfile()
        } finally {
            sample.recycle()
        }
    }
}

internal fun ByteArray.withHeifColorProfile(profile: ByteArray?): ByteArray {
    if (profile == null) return this
    val source = ByteBuffer.wrap(this)
    val meta = source.boxes(0, size).first { it.type == META }
    val metadata = source.boxes(meta.payload + 4, meta.end)
    val pitm = metadata.first { it.type == PITM }
    val primaryId =
        source.getUnsigned(pitm.payload + 4, if (source[pitm.payload] == 0.toByte()) 2 else 4)
    val iprp = metadata.first { it.type == IPRP }
    val properties = source.boxes(iprp.payload, iprp.end)
    val ipco = properties.first { it.type == IPCO }
    val ipma = properties.first { it.type == IPMA }
    val entries = source.boxes(ipco.payload, ipco.end)
    if (entries.any { it.type == COLR && source.getInt(it.payload) in ICC_TYPES }) return this

    val property = ByteBuffer.allocate(12 + profile.size).apply {
        putInt(capacity())
        putInt(COLR)
        putInt(PROF)
        put(profile)
    }.array()

    val associations = source.withPrimaryProfile(ipma, primaryId)
    val delta = property.size + associations.size - ipma.size
    val output = ByteBuffer.allocate(Math.addExact(size, delta))
    output.put(this, 0, ipco.payload)
    output.put(property)
    output.put(this, ipco.payload, ipma.start - ipco.payload)
    output.put(associations)
    output.put(this, ipma.end, size - ipma.end)
    output.putInt(ipco.start, ipco.size + property.size)
    output.putInt(iprp.start, iprp.size + delta)
    output.putInt(meta.start, meta.size + delta)

    // File-relative item offsets move with mdat. idat-relative offsets stay the same.
    val iloc = metadata.first { it.type == ILOC }
    val ilocOffset = if (iloc.start > iprp.start) iloc.start + delta else iloc.start
    output.shiftItemOffsets(ilocOffset + 8, meta.end, delta)
    return output.array()
}

private fun ByteBuffer.withPrimaryProfile(ipma: Box, primaryId: Long): ByteArray {
    val input = duplicate().apply { position(ipma.payload) }
    val flags = input.int
    val itemCount = input.int
    val wideIndex = flags and 1 != 0
    val itemIdSize = if (flags ushr 24 == 0) 2 else 4
    val indexSize = if (wideIndex) 2 else 1
    val essential = if (wideIndex) 0x8000 else 0x80
    val output = ByteBuffer.allocate(ipma.size + indexSize)
    output.putInt(output.capacity())
    output.putInt(IPMA)
    output.putInt(flags)
    output.putInt(itemCount)
    repeat(itemCount) {
        val itemId = input.readUnsigned(itemIdSize)
        output.writeUnsigned(itemIdSize, itemId)
        val count = input.readUnsigned(1).toInt()
        val primary = itemId == primaryId
        output.writeUnsigned(1, count.toLong() + if (primary) 1 else 0)
        if (primary) output.writeUnsigned(indexSize, 1)
        repeat(count) {
            val value = input.readUnsigned(indexSize).toInt()
            val index = value and (essential - 1)
            require(index < essential - 1)
            output.writeUnsigned(indexSize, (if (index == 0) value else value + 1).toLong())
        }
    }
    check(input.position() == ipma.end && !output.hasRemaining())
    return output.array()
}

private fun ByteBuffer.shiftItemOffsets(payload: Int, previousMetaEnd: Int, delta: Int) {
    val input = duplicate().apply { position(payload) }
    val version = input.int ushr 24
    val sizes = input.short.toInt() and 0xffff
    val offsetSize = sizes ushr 12
    val lengthSize = (sizes ushr 8) and 15
    val baseSize = (sizes ushr 4) and 15
    val indexSize = if (version == 0) 0 else sizes and 15
    val count = input.readUnsigned(if (version < 2) 2 else 4).toInt()

    repeat(count) {
        input.readUnsigned(if (version < 2) 2 else 4)
        val method = if (version == 0) 0 else input.short.toInt() and 15
        val reference = input.short.toInt()
        val basePosition = input.position()
        val base = input.readUnsigned(baseSize)
        val absolute = method == 0 && reference == 0
        val shiftBase = absolute && base >= previousMetaEnd
        if (shiftBase) putUnsigned(basePosition, baseSize, base + delta)
        val extentCount = input.readUnsigned(2).toInt()
        repeat(extentCount) {
            input.readUnsigned(indexSize)
            val extentPosition = input.position()
            val offset = input.readUnsigned(offsetSize)
            input.readUnsigned(lengthSize)
            if (absolute && !shiftBase && base + offset >= previousMetaEnd) {
                putUnsigned(extentPosition, offsetSize, offset + delta)
            }
        }
    }
}

private data class Box(val start: Int, val size: Int, val type: Int) {
    val payload get() = start + 8
    val end get() = start + size
}

private fun ByteBuffer.boxes(start: Int, end: Int): List<Box> = buildList {
    var position = start
    while (position < end) {
        require(end - position >= 8)
        val size = getInt(position)
        require(size in 8..(end - position))
        add(Box(position, size, getInt(position + 4)))
        position += size
    }
}

private fun ByteBuffer.getUnsigned(position: Int, size: Int): Long {
    require(size in 0..8)
    var value = 0L
    repeat(size) { value = (value shl 8) or (get(position + it).toLong() and 0xffL) }
    return value
}

private fun ByteBuffer.readUnsigned(size: Int): Long =
    getUnsigned(position(), size).also { position(position() + size) }

private fun ByteBuffer.putUnsigned(position: Int, size: Int, value: Long) {
    require(value >= 0 && (size == 8 || value ushr (8 * size) == 0L))
    repeat(size) { put(position + it, (value ushr (8 * (size - it - 1))).toByte()) }
}

private fun ByteBuffer.writeUnsigned(size: Int, value: Long) {
    putUnsigned(position(), size, value)
    position(position() + size)
}

private const val META = 0x6d657461
private const val PITM = 0x7069746d
private const val ILOC = 0x696c6f63
private const val IPRP = 0x69707270
private const val IPCO = 0x6970636f
private const val IPMA = 0x69706d61
private const val COLR = 0x636f6c72
private const val FREE = 0x66726565
private const val HVCC = 0x68766343
private const val NCLX = 0x6e636c78
private const val PROF = 0x70726f66
private val ICC_TYPES = setOf(PROF, 0x72494343)