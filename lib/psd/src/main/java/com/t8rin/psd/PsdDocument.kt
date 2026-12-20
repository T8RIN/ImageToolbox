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

package com.t8rin.psd

import android.graphics.Rect
import java.io.File
import java.io.OutputStream
import java.io.RandomAccessFile

/**
 * Index of a PSD or PSB. Layers are listed from top to bottom, like the Layers panel.
 * Keep the source file available while reading channels or copying embedded data.
 */
class PsdDocument internal constructor(
    val width: Int,
    val height: Int,
    val depth: Int,
    val colorMode: Int,
    val isPsb: Boolean,
    val hasComposite: Boolean,
    val transparencyChannel: Int?,
    val channels: List<PsdPlane>,
    val extraChannels: List<ExtraChannel>,
    val layers: List<Layer>,
    val resources: Map<Int, PsdData>,
    val smartObjects: Map<String, SmartObject>,
    val colorModeData: PsdData?
) {
    val iccProfile get() = resources[1039]
    val exif get() = resources[1058] ?: resources[1059]
    val xmp get() = resources[1060]
    val thumbnail = (resources[1036] ?: resources[1033])?.thumbnail()

    class Thumbnail internal constructor(val width: Int, val height: Int, val jpeg: PsdData)

    class SmartObject internal constructor(
        val name: String,
        val type: String,
        val isLinked: Boolean,
        val data: PsdData?
    )

    class ExtraChannel internal constructor(
        val index: Int,
        val name: String?,
        val colorSpace: Int?,
        val color: List<Int>,
        val opacity: Int?,
        val mode: Mode?
    ) {
        enum class Mode { Alpha, InvertedAlpha, Spot }
    }

    class Layer internal constructor(
        val name: String,
        val bounds: Rect,
        val parent: Layer?,
        val isGroup: Boolean,
        val isExpanded: Boolean,
        val isVisible: Boolean,
        val isClipped: Boolean,
        val blendMode: String,
        val opacity: Int,
        val fillOpacity: Int,
        val channels: Map<Int, PsdPlane>,
        val mask: Mask?,
        val vectorMask: Mask?,
        val smartObjectId: String?
    )

    class Mask internal constructor(
        val bounds: Rect,
        val defaultColor: Int,
        val isDisabled: Boolean,
        val isInverted: Boolean,
        val density: Int,
        val feather: Double
    )

    companion object {
        fun read(file: File): PsdDocument = PsdReader(file).readDocument()
    }
}

/** A range in the original document. Large embedded objects can be copied without buffering them. */
class PsdData internal constructor(
    private val file: File,
    private val offset: Long,
    val size: Long
) {
    fun copyTo(output: OutputStream) = read {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var left = size
        while (left > 0) {
            if (Thread.interrupted()) throw InterruptedException()
            val count = minOf(buffer.size.toLong(), left).toInt()
            readFully(buffer, 0, count)
            output.write(buffer, 0, count)
            left -= count
        }
    }

    internal fun <T> read(block: RandomAccessFile.() -> T): T = RandomAccessFile(file, "r").use {
        it.seek(offset)
        it.block()
    }

    internal fun thumbnail(): PsdDocument.Thumbnail? {
        if (size < 28) return null
        return read {
            if (readInt() != 1) return@read null
            val w = readInt()
            val h = readInt()
            skipBytes(8)
            val length = readInt().toLong()
            if (w <= 0 || h <= 0 || length !in 1..size - 28) return@read null
            PsdDocument.Thumbnail(w, h, PsdData(file, offset + 28, length))
        }
    }
}

internal fun Map<Int, PsdData>.extraChannels(
    first: Int,
    count: Int
): List<PsdDocument.ExtraChannel> {
    if (count <= 0) return emptyList()
    val names = arrayOfNulls<String>(count)
    get(1006)?.let { data ->
        data.read {
            val end = filePointer + data.size
            for (i in names.indices) {
                if (filePointer >= end) break
                val length = readUnsignedByte()
                if (length > end - filePointer) break
                names[i] = ByteArray(length).also(::readFully).toString(Charsets.ISO_8859_1)
            }
        }
    }
    get(1045)?.let { data ->
        data.read {
            val end = filePointer + data.size
            for (i in names.indices) {
                if (end - filePointer < 4) break
                val length = readInt()
                if (length !in 0..32768 || length * 2 > end - filePointer) break
                names[i] = ByteArray(length * 2).also(::readFully)
                    .toString(Charsets.UTF_16BE).trimEnd('\u0000')
            }
        }
    }
    val info = get(1077) ?: get(1007)
    val records = info?.read {
        val end = filePointer + info.size
        val modern = 1077 in this@extraChannels
        if (modern && info.size >= 4) skipBytes(4)
        val length = if (modern) 13 else 14
        List(minOf(count, ((end - filePointer) / length).toInt())) { i ->
            val space = readUnsignedShort()
            val color = List(4) { readUnsignedShort() }
            val opacity = readUnsignedShort()
            val mode = PsdDocument.ExtraChannel.Mode.entries.getOrNull(readUnsignedByte())
            if (!modern) skipBytes(1)
            PsdDocument.ExtraChannel(first + i, names[i], space, color, opacity, mode)
        }
    }.orEmpty()
    return List(count) { i ->
        records.getOrNull(i) ?: PsdDocument.ExtraChannel(
            first + i, names[i], null, emptyList(), null, null
        )
    }
}