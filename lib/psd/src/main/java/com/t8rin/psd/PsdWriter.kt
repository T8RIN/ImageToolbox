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
import android.util.Xml
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream

/** Writes raster layers in panel order (top first). The optional composite is supplied by the caller. */
class PsdWriter(
    private val width: Int,
    private val height: Int,
    private val depth: Int = 8,
    private val mode: ColorMode = ColorMode.Rgb,
    private val psb: Boolean = width > 30_000 || height > 30_000
) {
    enum class ColorMode(internal val channels: Int) { Grayscale(1), Rgb(3) }
    enum class Compression { Raw, Rle, Zip, ZipPrediction }

    /** One row-major plane. Shorts store unsigned 16-bit samples, floats store linear HDR values. */
    class Channel private constructor(
        internal val depth: Int,
        internal val size: Int,
        internal val read: (ByteBuffer, Int, Int) -> Unit
    ) {
        constructor(samples: ByteArray) : this(8, samples.size, { row, start, count ->
            row.put(samples, start, count)
        })

        constructor(samples: ShortArray) : this(16, samples.size, { row, start, count ->
            row.asShortBuffer().put(samples, start, count)
        })

        constructor(samples: FloatArray) : this(32, samples.size, { row, start, count ->
            row.asFloatBuffer().put(samples, start, count)
        })
    }

    class Layer(
        val name: String,
        val bounds: Rect,
        val channels: List<Channel>,
        val alpha: Channel? = null,
        val compression: Compression = Compression.ZipPrediction,
        val opacity: Int = 255,
        val blendMode: String = "norm",
        val visible: Boolean = true,
        val clipped: Boolean = false
    )

    class ExtraChannel(
        val name: String,
        val samples: Channel,
        val mode: PsdDocument.ExtraChannel.Mode = PsdDocument.ExtraChannel.Mode.Alpha,
        val color: List<Int> = listOf(65535, 0, 0, 0),
        val opacity: Int = 50
    )

    class Thumbnail(val width: Int, val height: Int, val jpeg: ByteArray)

    private val limit = if (psb) 300_000 else 30_000

    init {
        require(width in 1..limit && height in 1..limit)
        require(depth == 8 || depth == 16 || depth == 32)
    }

    /** ICC, EXIF and XMP are complete Photoshop resource payloads, without an 8BIM header. */
    fun write(
        file: File,
        layers: List<Layer> = emptyList(),
        composite: List<Channel> = emptyList(),
        extraChannels: List<ExtraChannel> = emptyList(),
        iccProfile: ByteArray? = null,
        exif: ByteArray? = null,
        xmp: ByteArray? = null,
        thumbnail: Thumbnail? = null
    ) {
        require(layers.isNotEmpty() || composite.isNotEmpty())
        require(layers.size <= 32767 && mode.channels + extraChannels.size <= 56)
        if (composite.isNotEmpty()) checkChannels(composite, width, height)
        for (layer in layers) {
            val w = layer.bounds.width()
            val h = layer.bounds.height()
            require(w in 1..limit && h in 1..limit && !layer.bounds.isEmpty)
            checkChannels(layer.channels, w, h)
            layer.alpha?.let { checkChannel(it, w, h) }
            require(layer.opacity in 0..255)
            require(layer.blendMode.length == 4 && layer.blendMode.all { it in ' '..'~' })
        }
        for (extra in extraChannels) {
            checkChannel(extra.samples, width, height)
            require(extra.color.size == 4 && extra.color.all { it in 0..65535 })
            require(extra.opacity in 0..100)
        }

        val temp = File.createTempFile("psd", ".tmp", file.absoluteFile.parentFile)
        try {
            RandomAccessFile(temp, "rw").use { output ->
                with(output) {
                    writeBytes("8BPS")
                    writeShort(if (psb) 2 else 1)
                    write(ByteArray(6))
                    writeShort(mode.channels + extraChannels.size)
                    writeInt(height)
                    writeInt(width)
                    writeShort(depth)
                    writeShort(mode.channels)
                    writeInt(0)
                    section {
                        resource(1057) {
                            writeInt(1)
                            writeBoolean(composite.isNotEmpty())
                            unicode("ImageToolbox")
                            unicode("ImageToolbox")
                            writeInt(1)
                        }
                        iccProfile?.let { resource(1039) { write(it) } }
                        exif?.let { resource(1058) { write(it) } }
                        xmp?.let { resource(1060) { write(it) } }
                        thumbnail?.let { writeThumbnail(it) }
                        if (extraChannels.isNotEmpty()) writeExtras(extraChannels)
                    }
                    section(wide = psb) {
                        if (layers.isNotEmpty()) writeLayers(layers.asReversed())
                    }
                    writeShort(0)
                    if (composite.isEmpty()) {
                        // Even without a saved render, readers expect the image data section.
                        val blank = ByteArray(width * (depth / 8))
                        repeat(mode.channels * height) {
                            if (Thread.interrupted()) throw InterruptedException()
                            write(blank)
                        }
                    } else composite.forEach { writePlane(it, width, height, Compression.Raw) }
                    extraChannels.forEach { writePlane(it.samples, width, height, Compression.Raw) }
                }
            }
            check(temp.renameTo(file)) { "Could not replace ${file.name}" }
        } finally {
            temp.delete()
        }
    }

    private fun checkChannels(channels: List<Channel>, w: Int, h: Int) {
        require(channels.size == mode.channels)
        channels.forEach { checkChannel(it, w, h) }
    }

    private fun checkChannel(channel: Channel, w: Int, h: Int) {
        require(channel.depth == depth && channel.size.toLong() == w.toLong() * h)
    }

    private fun RandomAccessFile.unicode(text: String) {
        writeInt(text.length)
        write(text.toByteArray(Charsets.UTF_16BE))
    }

    private fun RandomAccessFile.pascal(text: String) {
        val bytes = text.take(255).toByteArray(Charsets.ISO_8859_1)
        writeByte(bytes.size)
        write(bytes)
    }

    private fun RandomAccessFile.length(value: Long, wide: Boolean) {
        if (wide) writeLong(value) else {
            require(value in 0..0xffffffffL) { "Section too large for PSD" }
            writeInt(value.toInt())
        }
    }

    private inline fun RandomAccessFile.section(
        wide: Boolean = false,
        alignment: Int = 1,
        body: () -> Unit
    ) {
        val position = filePointer
        length(0, wide)
        val start = filePointer
        body()
        while ((filePointer - start) % alignment != 0L) writeByte(0)
        val end = filePointer
        seek(position)
        length(end - start, wide)
        seek(end)
    }

    private inline fun RandomAccessFile.resource(id: Int, body: () -> Unit) {
        writeBytes("8BIM")
        writeShort(id)
        writeShort(0)
        section(body = body)
        if (filePointer % 2 != 0L) writeByte(0)
    }

    private fun RandomAccessFile.writeThumbnail(thumbnail: Thumbnail) {
        resource(1036) {
            val w = thumbnail.width
            val h = thumbnail.height
            require(w in 1..limit && h in 1..limit)
            val stride = (w * 3 + 3) and -4
            writeInt(1)
            writeInt(w)
            writeInt(h)
            writeInt(stride)
            length(stride.toLong() * h, false)
            writeInt(thumbnail.jpeg.size)
            writeShort(24)
            writeShort(1)
            write(thumbnail.jpeg)
        }
    }

    private fun RandomAccessFile.writeExtras(channels: List<ExtraChannel>) {
        resource(1006) { channels.forEach { pascal(it.name) } }
        resource(1045) { channels.forEach { unicode(it.name) } }
        resource(1077) {
            writeInt(1)
            for (channel in channels) {
                writeShort(0)
                channel.color.forEach(::writeShort)
                writeShort(channel.opacity)
                writeByte(channel.mode.ordinal)
            }
        }
    }

    private fun RandomAccessFile.writeLayers(layers: List<Layer>) {
        if (depth != 8) {
            length(0, psb)
            writeInt(0)
            writeBytes("8BIM")
            writeBytes(if (depth == 16) "Lr16" else "Lr32")
        }
        section(wide = psb, alignment = 4) {
            writeShort(layers.size)
            val offsets = LongArray(layers.size)
            for ([index, layer] in layers.withIndex()) {
                val area = layer.bounds
                writeInt(area.top)
                writeInt(area.left)
                writeInt(area.bottom)
                writeInt(area.right)
                val count = mode.channels + if (layer.alpha == null) 0 else 1
                writeShort(count)
                offsets[index] = filePointer
                repeat(count) { id ->
                    writeShort(if (id == mode.channels) -1 else id)
                    length(0, psb)
                }
                writeBytes("8BIM")
                writeBytes(layer.blendMode)
                writeByte(layer.opacity)
                writeBoolean(layer.clipped)
                writeByte(if (layer.visible) 0 else 2)
                writeByte(0)
                section {
                    writeInt(0)
                    writeInt(0)
                    val start = filePointer
                    pascal(layer.name)
                    while ((filePointer - start) % 4 != 0L) writeByte(0)
                    writeBytes("8BIMluni")
                    section(alignment = 4) { unicode(layer.name) }
                }
            }
            for ([index, layer] in layers.withIndex()) {
                val channels = layer.channels + listOfNotNull(layer.alpha)
                for ([id, channel] in channels.withIndex()) {
                    val start = filePointer
                    writeShort(layer.compression.ordinal)
                    writePlane(
                        channel,
                        layer.bounds.width(),
                        layer.bounds.height(),
                        layer.compression
                    )
                    val end = filePointer
                    seek(offsets[index] + id * (if (psb) 10 else 6) + 2)
                    length(end - start, psb)
                    seek(end)
                }
            }
        }
        if (depth == 8) writeInt(0)
    }

    private fun RandomAccessFile.writePlane(
        channel: Channel,
        w: Int,
        h: Int,
        compression: Compression
    ) {
        val row = ByteBuffer.allocate(w * (depth / 8))
        val start = filePointer
        val lengths = if (compression == Compression.Rle) {
            ByteBuffer.allocate(h * if (psb) 4 else 2).also { seek(start + it.capacity()) }
        } else null
        val packed = lengths?.let { ByteArray(row.capacity() * 2) }
        val planes = if (compression == Compression.ZipPrediction && depth == 32) {
            ByteArray(row.capacity())
        } else null
        val deflater =
            if (compression == Compression.Zip || compression == Compression.ZipPrediction) {
                Deflater()
            } else null
        val zip = deflater?.let {
            DeflaterOutputStream(object : OutputStream() {
                override fun write(b: Int) = writeByte(b)
                override fun write(b: ByteArray, off: Int, len: Int) =
                    this@writePlane.write(b, off, len)
            }, it, 65536)
        }
        try {
            for (y in 0 until h) {
                if (Thread.interrupted()) throw InterruptedException()
                row.clear()
                channel.read(row, y * w, w)
                val bytes = row.array()
                when {
                    packed != null -> {
                        val count = pack(bytes, packed)
                        if (psb) lengths.putInt(count) else {
                            require(count <= 65535) { "RLE row too large for PSD" }
                            lengths.putShort(count.toShort())
                        }
                        write(packed, 0, count)
                    }

                    zip != null -> {
                        if (compression == Compression.ZipPrediction) predict(row, planes)
                        zip.write(planes ?: bytes)
                    }

                    else -> write(bytes)
                }
            }
            zip?.finish()
        } finally {
            deflater?.end()
        }
        if (lengths != null) {
            val end = filePointer
            seek(start)
            write(lengths.array())
            seek(end)
        }
    }

    private fun predict(row: ByteBuffer, planes: ByteArray?) {
        if (depth == 16) {
            for (i in row.capacity() - 2 downTo 2 step 2) {
                row.putShort(i, (row.getShort(i) - row.getShort(i - 2)).toShort())
            }
            return
        }
        val bytes = row.array()
        if (planes != null) {
            val width = bytes.size / 4
            for (i in bytes.indices) planes[i % 4 * width + i / 4] = bytes[i]
        }
        val data = planes ?: bytes
        for (i in data.lastIndex downTo 1) data[i] = (data[i] - data[i - 1]).toByte()
    }

    private fun pack(row: ByteArray, result: ByteArray): Int {
        var i = 0
        var out = 0
        while (i < row.size) {
            val start = i++
            while (i < row.size && i - start < 128 && row[i] == row[start]) i++
            if (i - start >= 3) {
                result[out++] = (1 - (i - start)).toByte()
                result[out++] = row[start]
            } else {
                while (i < row.size && i - start < 128) {
                    if (i + 2 < row.size && row[i] == row[i + 1] && row[i] == row[i + 2]) break
                    i++
                }
                result[out++] = (i - start - 1).toByte()
                row.copyInto(result, out, start, i)
                out += i - start
            }
        }
        return out
    }

    companion object {
        fun xmp(properties: Map<String, String>): ByteArray {
            val output = ByteArrayOutputStream()
            val xmp = "http://ns.adobe.com/xap/1.0/"
            val rdf = "http://www.w3.org/1999/02/22-rdf-syntax-ns#"
            val meta = "adobe:ns:meta/"
            Xml.newSerializer().apply {
                setOutput(output, "UTF-8")
                setPrefix("x", meta)
                startTag(meta, "xmpmeta")
                setPrefix("rdf", rdf)
                startTag(rdf, "RDF")
                setPrefix("xmp", xmp)
                startTag(rdf, "Description")
                attribute(rdf, "about", "")
                val name = Regex("[A-Za-z_][A-Za-z0-9_.-]*")
                for ([key, value] in properties) {
                    require(name.matches(key))
                    startTag(xmp, key)
                    text(value)
                    endTag(xmp, key)
                }
                endTag(rdf, "Description")
                endTag(rdf, "RDF")
                endTag(meta, "xmpmeta")
                endDocument()
            }
            return output.toByteArray()
        }
    }
}