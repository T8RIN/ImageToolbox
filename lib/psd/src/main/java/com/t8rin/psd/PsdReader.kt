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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import coil3.request.Options
import coil3.request.bitmapConfig
import coil3.size.Scale
import coil3.size.pxOrElse
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.zip.InflaterInputStream
import kotlin.math.roundToInt

internal class PsdReader(private val file: File) {
    var width = 0
        private set
    var height = 0
        private set

    private var large = false
    private var depth = 0
    private var channels = 0
    private var colors = 0
    private var mode = 0
    private var palette: ByteArray? = null
    private var transparentIndex = -1
    private var profile: ByteArray? = null
    private var hasComposite = true
    private var hasAlpha = false
    private var layerStart = 0L
    private var layerEnd = 0L
    private var layerCount = 0
    private var scale = 1.0

    fun decode(options: Options): Bitmap? = RandomAccessFile(file, "r").use { input ->
        with(input) {
            require(readInt() == 0x38425053)
            val version = readUnsignedShort()
            require(version == 1 || version == 2)
            large = version == 2
            skipBytes(6)
            channels = readUnsignedShort()
            height = readInt()
            width = readInt()
            depth = readUnsignedShort()
            mode = readUnsignedShort()
            val limit = if (large) 300_000 else 30_000
            require(width in 1..limit && height in 1..limit)
            require(depth == 1 || depth == 8 || depth == 16 || depth == 32)
            colors = when (mode) {
                // Independent plates have no RGB composite. Show the first plate as grayscale.
                BITMAP, GRAYSCALE, INDEXED, MULTICHANNEL, DUOTONE -> 1
                RGB, LAB -> 3
                CMYK -> 4
                else -> return null
            }
            require(channels in colors..56)
            val colorEnd = sectionEnd()
            if (mode == INDEXED) {
                require(depth == 8 && colorEnd - filePointer >= 768)
                palette = ByteArray(768).also(::readFully)
            }
            seek(colorEnd)
            readResources()
            readLayerInfo()

            val sx = options.size.width.pxOrElse { width }.toDouble() / width
            val sy = options.size.height.pxOrElse { height }.toDouble() / height
            scale = when (options.scale) {
                Scale.FILL -> maxOf(sx, sy)
                Scale.FIT -> minOf(sx, sy)
            }.coerceIn(0.0, 1.0)
            val w = scaled(width)
            val h = scaled(height)
            if (!hasComposite || filePointer == length()) {
                return renderLayers(w, h, options.bitmapConfig)
            }

            val alpha = hasAlpha && channels > colors && mode != MULTICHANNEL
            val pixels = pixels(w, h, alpha)
            readChannels(
                offset = filePointer,
                sourceWidth = width,
                sourceHeight = height,
                pixels = pixels,
                count = channels,
                ids = IntArray(colors + if (alpha) 1 else 0) { it }
            )
            pixels.bitmap(options.bitmapConfig, merged = true)
        }
    }

    private fun scaled(size: Int) = (size * scale).roundToInt().coerceAtLeast(1)

    private fun pixels(width: Int, height: Int, alpha: Boolean) = PsdPixels(
        width, height, depth, mode, colors, alpha, palette, transparentIndex, profile
    )

    private fun RandomAccessFile.sizeField(wide: Boolean): Long =
        if (wide) readLong() else readInt().toLong() and 0xffffffffL

    private fun RandomAccessFile.sectionEnd(wide: Boolean = false): Long {
        val size = sizeField(wide)
        require(size in 0..length() - filePointer)
        return filePointer + size
    }

    private fun RandomAccessFile.readResources() {
        val end = sectionEnd()
        while (filePointer + 12 <= end) {
            if (Thread.interrupted()) throw InterruptedException()
            skipBytes(4)
            val id = readUnsignedShort()
            val name = readUnsignedByte()
            skipBytes(name or 1)
            val next = sectionEnd()
            val size = next - filePointer
            require(next <= end)
            when (id) {
                1039 -> if (size in 128..4_194_304) {
                    profile = ByteArray(size.toInt()).also(::readFully)
                }

                1047 -> if (size >= 2) transparentIndex = readUnsignedShort()
                1057 -> if (size >= 5) {
                    skipBytes(4)
                    hasComposite = readBoolean()
                }
            }
            seek(next + size % 2)
        }
        seek(end)
    }

    private fun RandomAccessFile.readLayerInfo() {
        val end = sectionEnd(large)
        if (filePointer == end) return
        val firstEnd = sectionEnd(large)
        require(firstEnd <= end)
        if (firstEnd > filePointer) readLayerCount(firstEnd)
        seek(firstEnd)
        if (filePointer + 4 <= end) seek(sectionEnd())
        while (filePointer + 12 <= end) {
            if (Thread.interrupted()) throw InterruptedException()
            val signature = readInt()
            if (signature != 0x3842494d && signature != 0x38423634) break
            val key = ByteArray(4).also(::readFully).decodeToString()
            val next = sectionEnd(large && key in LARGE_KEYS)
            require(next <= end)
            val size = next - filePointer
            when (key) {
                "Lr16", "Lr32", "Layr" -> if (size >= 2) readLayerCount(next)
                "Mtrn", "Mt16", "Mt32" -> hasAlpha = true
            }
            seek(next + (4 - size % 4) % 4)
        }
        seek(end)
    }

    private fun RandomAccessFile.readLayerCount(end: Long) {
        val count = readShort().toInt()
        layerCount = kotlin.math.abs(count)
        hasAlpha = hasAlpha || count < 0
        layerStart = filePointer
        layerEnd = end
    }

    private fun readChannels(
        offset: Long,
        sourceWidth: Int,
        sourceHeight: Int,
        pixels: PsdPixels,
        count: Int,
        ids: IntArray
    ) {
        val channel = PsdChannel(
            sourceWidth, sourceHeight, depth, pixels.width, pixels.height, mode == INDEXED
        )
        FileInputStream(file).use { stream ->
            stream.channel.position(offset)
            val input = DataInputStream(stream.buffered(65536))
            val compression = input.readUnsignedShort()
            require(compression in 0..3)
            val lengths = if (compression == 1) {
                IntArray(ids.size * sourceHeight) {
                    if (large) input.readInt() else input.readUnsignedShort()
                }.also {
                    val skip = (count - ids.size) * sourceHeight * if (large) 4 else 2
                    require(input.skipBytes(skip) == skip)
                }
            } else null
            val data = if (compression >= 2) DataInputStream(InflaterInputStream(input)) else input
            data.use {
                ids.forEachIndexed { index, id ->
                    channel.read(data, lengths, index * sourceHeight, compression == 3) { y, row ->
                        pixels.write(id, y, row)
                    }
                }
            }
        }
    }

    private class Layer(
        val bounds: Rect,
        val channels: List<Pair<Int, Long>>,
        val blend: String,
        val opacity: Int,
        val visible: Boolean,
        val clipped: Boolean,
        val info: PsdLayerInfo
    )

    private fun RandomAccessFile.readBounds(): Rect {
        val top = readInt()
        val left = readInt()
        val bottom = readInt()
        val right = readInt()
        return Rect(left, top, right, bottom)
    }

    private fun RandomAccessFile.readExtras(bounds: Rect, w: Int, h: Int): PsdLayerInfo {
        val info = PsdLayerInfo()
        val end = sectionEnd()
        require(end <= layerEnd)
        if (filePointer == end) return info
        val maskEnd = sectionEnd()
        require(maskEnd <= end)
        if (maskEnd - filePointer >= 18) {
            val mask = readBounds()
            info.maskDefault = readUnsignedByte()
            val flags = readUnsignedByte()
            if (flags and 1 != 0) mask.offset(bounds.left, bounds.top)
            if (flags and 2 == 0) info.mask = mask
            info.maskInverted = flags and 4 != 0
        }
        seek(maskEnd)
        if (filePointer + 4 <= end) seek(sectionEnd()) // Blending ranges
        if (filePointer < end) skipBytes(readUnsignedByte() or 3) // Padded layer name
        while (filePointer + 12 <= end) {
            val signature = readInt()
            if (signature != 0x3842494d && signature != 0x38423634) break
            val key = ByteArray(4).also(::readFully).decodeToString()
            val next = sectionEnd(large && key in LARGE_KEYS)
            require(next <= end)
            val size = next - filePointer
            if (key in LAYER_KEYS && size in 1..4_194_304) {
                val bytes = ByteArray(size.toInt()).also(::readFully)
                info.read(key, ByteBuffer.wrap(bytes), w, h)
            }
            seek(next + size % 2)
        }
        seek(end)
        return info
    }

    private fun RandomAccessFile.renderLayers(
        w: Int,
        h: Int,
        config: Bitmap.Config
    ): Bitmap? {
        if (layerCount == 0) return null
        seek(layerStart)
        val layers = List(layerCount) {
            require(filePointer < layerEnd)
            val bounds = readBounds()
            val count = readUnsignedShort()
            require(count <= 56)
            val planes = List(count) { readShort().toInt() to sizeField(large) }
            skipBytes(4)
            val blend = ByteArray(4).also(::readFully).decodeToString()
            val opacity = readUnsignedByte()
            val clipped = readBoolean()
            val visible = readUnsignedByte() and 2 == 0
            skipBytes(1)
            Layer(bounds, planes, blend, opacity, visible, clipped, readExtras(bounds, w, h))
        }
        var offset = filePointer
        require(w.toLong() * h <= 64L * 1024 * 1024)
        val result = createBitmap(w, h)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val clip = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        var group: Layer? = null
        for ([index, layer] in layers.withIndex()) {
            if (Thread.interrupted()) throw InterruptedException()
            val rect = layer.bounds
            val info = layer.info
            if (!layer.clipped && layers.getOrNull(index + 1)?.clipped == true) {
                group = layer
                canvas.saveLayer(null, null)
            }
            val draw = layer.visible && !rect.isEmpty && layer.opacity > 0 &&
                    rect.intersects(0, 0, width, height)
            val pixels = if (draw) {
                require(rect.width() in 1..300_000 && rect.height() in 1..300_000)
                pixels(
                    scaled(rect.width()),
                    scaled(rect.height()),
                    layer.channels.any { it.first == -1 }
                )
            } else null
            for ([id, length] in layer.channels) {
                require(length in 0..layerEnd - offset)
                if (pixels != null && id in -1 until colors && length > 2) {
                    readChannels(
                        offset, rect.width(), rect.height(), pixels, 1,
                        intArrayOf(if (id == -1) colors else id)
                    )
                }
                val mask = info.mask
                if (pixels != null && id == -2 && mask != null && !mask.isEmpty && length > 2) {
                    require(mask.width() in 1..300_000 && mask.height() in 1..300_000)
                    val maskPixels = PsdPixels(
                        scaled(mask.width()), scaled(mask.height()), depth, GRAYSCALE, 1,
                        false, null, -1, null
                    )
                    readChannels(offset, mask.width(), mask.height(), maskPixels, 1, intArrayOf(0))
                    pixels.applyMask(
                        maskPixels,
                        ((mask.left - rect.left) * scale).roundToInt(),
                        ((mask.top - rect.top) * scale).roundToInt(),
                        info.maskDefault,
                        info.maskInverted
                    )
                }
                offset += length
            }
            if (layer.visible && layer.opacity > 0) {
                paint.color = Color.BLACK
                paint.alpha = layer.opacity
                paint.xfermode = if (layer.clipped) clip else when (layer.blend) {
                    "mul " -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                    "scrn" -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    "dark" -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
                    "lite" -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
                    else -> null
                }
                val path = info.path
                val fill = info.fill
                if (pixels != null) {
                    val bitmap = pixels.bitmap(config, merged = false)
                    canvas.withSave {
                        if (path != null) clipPath(path)
                        translate((rect.left * scale).toFloat(), (rect.top * scale).toFloat())
                        if (!layer.clipped && layer.blend == "norm" && layer.opacity == 255) {
                            info.stroke?.let { drawOutsideStroke(bitmap, it) }
                        }
                        drawBitmap(bitmap, 0f, 0f, paint)
                    }
                    bitmap.recycle()
                } else if (path != null && fill != null) {
                    val overlay = info.overlay
                    paint.color = if (overlay != null && (group != layer ||
                            !info.blendClipped && info.blendInterior)
                    ) {
                        ColorUtils.compositeColors(overlay, fill)
                    } else fill
                    paint.alpha = layer.opacity
                    canvas.drawPath(path, paint)
                }
            }
            if (group != null && layers.getOrNull(index + 1)?.clipped != true) {
                val base = group.info
                if (base.blendClipped || !base.blendInterior) {
                    base.overlay?.let { canvas.drawColor(it, PorterDuff.Mode.SRC_ATOP) }
                }
                canvas.restore()
                group = null
            }
        }
        return result
    }

    private fun Canvas.drawOutsideStroke(bitmap: Bitmap, stroke: PsdLayerInfo.Stroke) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL_AND_STROKE
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (2 * stroke.size * scale).toFloat()
            color = stroke.color
        }
        // Expand runs of nontransparent pixels behind the layer without allocating another bitmap.
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            if (Thread.interrupted()) throw InterruptedException()
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            var x = 0
            while (x < row.size) {
                while (x < row.size && Color.alpha(row[x]) == 0) x++
                val start = x
                while (x < row.size && Color.alpha(row[x]) != 0) x++
                if (start < x) drawRect(start.toFloat(), y.toFloat(), x.toFloat(), y + 1f, paint)
            }
        }
    }

    companion object {
        const val BITMAP = 0
        const val GRAYSCALE = 1
        const val INDEXED = 2
        const val RGB = 3
        const val CMYK = 4
        const val MULTICHANNEL = 7
        const val DUOTONE = 8
        const val LAB = 9

        private val LAYER_KEYS = setOf("SoCo", "lrFX", "lfx2", "vmsk", "vsms", "clbl", "infx")
        private val LARGE_KEYS = setOf(
            "LMsk", "Lr16", "Lr32", "Layr", "Mt16", "Mt32", "Mtrn", "Alph",
            "FMsk", "lnk2", "FEid", "FXid", "PxSD"
        )
    }
}