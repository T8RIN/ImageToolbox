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
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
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
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.zip.InflaterInputStream
import kotlin.math.roundToInt

internal class PsdReader(
    private val file: File,
    private val fileStart: Long = 0,
    private val fileEnd: Long = file.length()
) {
    fun embedded(offset: Long, size: Int) = PsdReader(file, offset, offset + size)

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
    private val patterns = mutableMapOf<String, PsdPattern>()
    private val objects = mutableMapOf<String, PsdSmartObject>()
    private var light = 120
    private var hasComposite = true
    private var hasAlpha = false
    private var layerStart = 0L
    private var layerEnd = 0L
    private var layerCount = 0
    private var scale = 1.0

    fun decode(options: Options): Bitmap? = RandomAccessFile(file, "r").use { input ->
        with(input) {
            seek(fileStart)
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
            if (!hasComposite || filePointer == fileEnd) {
                return renderLayers(w, h, options)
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
        require(size in 0..fileEnd - filePointer)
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
                1037 -> if (size >= 4) light = readInt()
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
                "lnkD", "lnk2", "lnk3" -> if (fileStart == 0L && (!hasComposite || end == fileEnd)) {
                    PsdSmartObject.read(this, next, objects)
                }

                "Patt", "Pat2", "Pat3" -> if ((!hasComposite || end == fileEnd) && size in 1..16_777_216) {
                    val bytes = ByteArray(size.toInt()).also(::readFully)
                    PsdPattern.read(ByteBuffer.wrap(bytes), patterns)
                }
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
    ) {
        var maskOffset = 0L
        val independent get() = !info.transparencyShapesLayer
        val isolateClipping
            get() = info.adjustment == null && (!independent || info.mask != null ||
                    opacity != 255 || info.blendClipped || info.overlay != null)
    }

    private fun RandomAccessFile.readBounds(): Rect {
        val top = readInt()
        val left = readInt()
        val bottom = readInt()
        val right = readInt()
        return Rect(left, top, right, bottom)
    }

    private fun RandomAccessFile.readExtras(
        bounds: Rect, w: Int, h: Int, hasRaster: Boolean
    ): PsdLayerInfo {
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
            if (flags and 16 != 0 && maskEnd - filePointer >= 2 && readUnsignedByte() and 1 != 0) {
                info.maskDensity = readUnsignedByte()
            }
        }
        seek(maskEnd)
        if (filePointer + 4 <= end) {
            val rangesEnd = sectionEnd()
            require(rangesEnd <= end)
            val length = rangesEnd - filePointer
            if (length >= 8 && (mode == RGB || mode == GRAYSCALE)) {
                val bytes = ByteArray(minOf(length, 32).toInt()).also(::readFully)
                info.ranges = PsdBlendRanges.read(ByteBuffer.wrap(bytes), colors)
            }
            seek(rangesEnd)
        }
        if (filePointer < end) skipBytes(readUnsignedByte() or 3) // Padded layer name
        while (filePointer + 12 <= end) {
            val signature = readInt()
            if (signature != 0x3842494d && signature != 0x38423634) break
            val key = ByteArray(4).also(::readFully).decodeToString()
            val next = sectionEnd(large && key in LARGE_KEYS)
            require(next <= end)
            val size = next - filePointer
            val cached = hasRaster && (key == "SoLd" || key == "SoLE")
            if (!cached && key in LAYER_KEYS &&
                (size in 1..4_194_304 || key == "nvrt" && size == 0L)
            ) {
                val bytes = ByteArray(size.toInt()).also(::readFully)
                info.read(key, ByteBuffer.wrap(bytes), w, h, mode)
            }
            seek(next + size % 2)
        }
        seek(end)
        return info
    }

    // Photoshop can exclude individual RGB channels from both the layer and its effects.
    private inline fun Bitmap.withRestrictedChannels(channels: List<Int>, draw: () -> Unit) {
        if (channels.isEmpty() || mode != RGB) return draw()
        val row = IntArray(width)
        val saved = channels.distinct().associate { (2 - it) * 8 to ByteArray(width * height) }
        for (y in 0 until height) {
            if (Thread.interrupted()) throw InterruptedException()
            getPixels(row, 0, width, 0, y, width, 1)
            saved.forEach { [shift, values] ->
                for (x in row.indices) values[y * width + x] = (row[x] ushr shift).toByte()
            }
        }
        draw()
        for (y in 0 until height) {
            if (Thread.interrupted()) throw InterruptedException()
            getPixels(row, 0, width, 0, y, width, 1)
            saved.forEach { [shift, values] ->
                val mask = (255 shl shift).inv()
                for (x in row.indices) {
                    val value = values[y * width + x].toInt() and 255
                    row[x] = (row[x] and mask) or (value shl shift)
                }
            }
            setPixels(row, 0, width, 0, y, width, 1)
        }
    }

    private fun Layer.readMask(): PsdPixels? {
        val mask = info.mask ?: return null
        if (mask.isEmpty || maskOffset == 0L) return null
        require(mask.width() in 1..300_000 && mask.height() in 1..300_000)
        val pixels = PsdPixels(
            scaled(mask.width()), scaled(mask.height()), depth, GRAYSCALE, 1,
            false, null, -1, null
        )
        readChannels(maskOffset, mask.width(), mask.height(), pixels, 1, intArrayOf(0))
        return pixels
    }

    private fun Layer.maskBitmap(bitmap: Bitmap, origin: Rect? = null) {
        val mask = readMask() ?: return
        val left = (((info.mask?.left ?: 0) - (origin?.left ?: 0)) * scale).roundToInt()
        val top = (((info.mask?.top ?: 0) - (origin?.top ?: 0)) * scale).roundToInt()
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            if (Thread.interrupted()) throw InterruptedException()
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            for (x in row.indices) {
                val alpha = Color.alpha(row[x]) * mask.coverage(x - left, y - top, info) / 255
                row[x] = ColorUtils.setAlphaComponent(row[x], alpha)
            }
            bitmap.setPixels(row, 0, row.size, 0, y, row.size, 1)
        }
    }

    private fun RandomAccessFile.renderLayers(
        w: Int,
        h: Int,
        options: Options
    ): Bitmap? {
        val config = options.bitmapConfig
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
            val raster = planes.any { it.first >= 0 && it.second > 2 }
            Layer(
                bounds,
                planes,
                blend,
                opacity,
                visible,
                clipped,
                readExtras(bounds, w, h, raster)
            )
        }
        // PSD records are bottom-up. A divider precedes its children and the group header follows.
        var offset = filePointer
        val dividers = ArrayDeque<Int>()
        val groups = mutableMapOf<Int, Int>()
        for ([index, layer] in layers.withIndex()) {
            for ([id, length] in layer.channels) {
                require(length in 0..layerEnd - offset)
                if (id == -2 && length > 2) layer.maskOffset = offset
                offset += length
            }
            when (layer.info.section) {
                3 -> dividers.addLast(index)
                1, 2 -> dividers.removeLastOrNull()?.let { groups[it] = index }
            }
        }
        offset = filePointer
        // Keep the original component values until all top-level tonal corrections are applied.
        val nativeAdjustments = if (mode == GRAYSCALE || mode == CMYK) {
            layers.takeLastWhile {
                val passThrough = it.info.groupBlend == "pass" && it.info.mask == null
                val tonal = it.info.adjustment != null && it.info.adjustmentKey != "expA"
                (passThrough || tonal) && it.visible && !it.clipped && it.opacity == 255 &&
                        it.blend == "norm" && it.info.fillOpacity == 255
            }.filter { it.info.adjustment != null }
        } else emptyList()
        require(w.toLong() * h <= 64L * 1024 * 1024)
        val result = createBitmap(w, h)
        var canvas = Canvas(result)
        val parents = ArrayDeque<Triple<Int, Canvas, Bitmap>>()
        var hiddenUntil = -1
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val clip = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        var group: Layer? = null
        var rectangularClip = false
        var clippingBuffer: Bitmap? = null
        var clippingCanvas: Canvas? = null
        for ([index, layer] in layers.withIndex()) {
            if (Thread.interrupted()) throw InterruptedException()
            val rect = layer.bounds
            val info = layer.info
            val end = groups[index]
            if (index > hiddenUntil && end != null) {
                val header = layers[end]
                if (!header.visible || header.opacity == 0) {
                    hiddenUntil = end
                } else if ((header.opacity < 255 || header.info.fillOpacity < 255 ||
                            header.info.mask != null || header.info.effects != null ||
                            header.info.groupBlend?.let { it != "pass" } == true) &&
                    w.toLong() * h * (parents.size + 1) <= 16L * 1024 * 1024
                ) {
                    val buffer = createBitmap(w, h)
                    parents.addLast(Triple(end, canvas, buffer))
                    canvas = Canvas(buffer)
                    if (header.info.groupBlend == "pass" && header.info.mask != null &&
                        layers.getOrNull(end + 1)?.clipped != true
                    ) {
                        val backdrop = parents.elementAtOrNull(parents.size - 2)?.third ?: result
                        canvas.drawBitmap(backdrop, 0f, 0f, null)
                    }
                }
            }
            val finished = if (parents.lastOrNull()?.first == index) parents.removeLast() else null
            if (finished != null) canvas = finished.second
            val visible = index > hiddenUntil && layer.visible && layer.opacity > 0
            if (index > hiddenUntil && !layer.clipped && layers.getOrNull(index + 1)?.clipped == true) {
                group = layer
                if (layer.isolateClipping) {
                    // Adjustments need to read the isolated pixels, which Canvas.saveLayer hides.
                    val adjust = layer.independent && info.mask != null ||
                            (index + 1 until layers.size).asSequence()
                                .map { layers[it] }
                                .takeWhile { it.clipped }
                                .any { it.info.adjustment != null || it.info.ranges != null }
                    if (adjust && w.toLong() * h <= 16L * 1024 * 1024) {
                        val buffer = createBitmap(w, h)
                        clippingBuffer = buffer
                        clippingCanvas = canvas
                        canvas = Canvas(buffer)
                    } else {
                        val composite = Paint()
                        if (info.blendClipped) composite.setPsdBlend(layer.blend)
                        if (layer.independent) composite.alpha = layer.opacity
                        canvas.saveLayer(null, composite)
                    }
                }
            }
            if (finished != null) {
                val buffer = finished.third
                val parent = canvas
                layer.maskBitmap(buffer)
                val style = info.effects
                paint.setPsdBlend(info.groupBlend ?: layer.blend)
                paint.alpha = layer.opacity * info.fillOpacity / 255
                if (style != null) {
                    PsdEffects(parent, buffer, scale, light, patterns, layer.opacity, info).draw(
                        style
                    ) {
                        parent.drawBitmap(buffer, 0f, 0f, paint)
                    }
                } else parent.drawBitmap(buffer, 0f, 0f, paint)
                buffer.recycle()
            }
            val independent = group?.independent == true
            val draw = visible && !rect.isEmpty &&
                    rect.intersects(0, 0, width, height)
            val adjustment = info.adjustment
            if (adjustment != null && layer in nativeAdjustments) {
                offset += layer.channels.sumOf { it.second }
                continue
            }
            // Photoshop normally stores the filtered raster in the layer channels. Only replay
            // the embedded filter stack when the writer omitted that raster.
            val smart = info.smartObject
            val generated = info.fillStyle?.takeIf {
                draw && layer.channels.none { [id, size] -> id >= -1 && size > 2 }
            }
            val replay = draw && (smart != null || generated != null)
            val pixels = if (draw && adjustment == null && !replay) {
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
                offset += length
            }
            if (pixels != null) {
                for (correction in nativeAdjustments) {
                    val settings = correction.info
                    pixels.adjust(
                        checkNotNull(settings.adjustment), settings, correction.readMask(),
                        (((settings.mask?.left ?: 0) - rect.left) * scale).roundToInt(),
                        (((settings.mask?.top ?: 0) - rect.top) * scale).roundToInt()
                    )
                }
                val deferMask = group == layer && independent && clippingBuffer != null
                if (!deferMask) layer.readMask()?.let { mask ->
                    pixels.applyMask(
                        mask,
                        (((info.mask?.left ?: 0) - rect.left) * scale).roundToInt(),
                        (((info.mask?.top ?: 0) - rect.top) * scale).roundToInt(),
                        info
                    )
                }
            }
            if (visible) {
                paint.color = Color.BLACK
                val clipToAlpha = layer.clipped && !independent && !rectangularClip
                val opacity = if (independent && group == layer) 255 else layer.opacity
                paint.alpha = opacity * info.fillOpacity / 255
                when {
                    clipToAlpha -> {
                        paint.colorFilter = null
                        paint.xfermode = clip
                    }

                    group == layer && info.blendClipped -> paint.setPsdBlend("norm")
                    else -> paint.setPsdBlend(layer.blend)
                }
                val path = info.path
                val fill = info.fill
                val target = clippingBuffer ?: parents.lastOrNull()?.third ?: result
                if (adjustment != null && (group?.isolateClipping != true || clippingBuffer != null)) {
                    adjustment.apply(
                        target, info, paint.alpha, layer.readMask(),
                        ((info.mask?.left ?: 0) * scale).roundToInt(),
                        ((info.mask?.top ?: 0) * scale).roundToInt()
                    )
                } else if (pixels != null || replay) {
                    val ranges = info.ranges
                    val bitmap = if (pixels != null) {
                        pixels.bitmap(
                            if (ranges == null) config else Bitmap.Config.ARGB_8888,
                            false
                        )
                    } else if (generated != null) {
                        val width = scaled(rect.width())
                        val height = scaled(rect.height())
                        require(width.toLong() * height <= 64L * 1024 * 1024)
                        PsdFill.create(generated, width, height, scale, patterns)?.let {
                            val image = createBitmap(width, height)
                            val fillPaint = Paint()
                            if (mode == GRAYSCALE) {
                                fillPaint.colorFilter = ColorMatrixColorFilter(
                                    ColorMatrix().apply { setSaturation(0f) }
                                )
                            }
                            it.draw(Canvas(image), Rect(0, 0, width, height), fillPaint)
                            image
                        }
                    } else try {
                        smart?.let { descriptor ->
                            objects[descriptor.text("Idnt")]?.render(
                                this, this@PsdReader, options, descriptor, rect, scale
                            )
                        }
                    } catch (_: IOException) {
                        null
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                    if (bitmap != null) {
                        if (replay && !(group == layer && independent && clippingBuffer != null)) {
                            layer.maskBitmap(bitmap, rect)
                        }
                        val rectangular =
                            layer == group && !independent && pixels?.isOpaque == true &&
                                    paint.alpha == 255 && path == null && info.mask == null && ranges == null
                        if (rectangular && !info.blendClipped && info.blendInterior && clippingBuffer == null) {
                            canvas.restore()
                            canvas.save()
                        }
                        ranges?.apply(
                            bitmap,
                            target,
                            (rect.left * scale).roundToInt(),
                            (rect.top * scale).roundToInt()
                        )
                        val restricted = if (group == null) info.restrictedChannels else emptyList()
                        target.withRestrictedChannels(restricted) {
                            canvas.withSave {
                                if (path != null && (replay || layer.channels.none { it.first == -1 })) {
                                    clipPath(path)
                                }
                                translate(
                                    (rect.left * scale).toFloat(),
                                    (rect.top * scale).toFloat()
                                )
                                val style = info.effects
                                val overlay = info.overlay
                                val deferOverlay =
                                    layer == group && (info.blendClipped || !info.blendInterior)
                                // Tint the source before applying layer opacity to preserve its alpha at mask edges.
                                val skipOverlay = overlay != null && (deferOverlay ||
                                        paint.colorFilter == null && info.canTint())
                                if (skipOverlay && !deferOverlay) {
                                    paint.colorFilter =
                                        PorterDuffColorFilter(overlay, PorterDuff.Mode.SRC_ATOP)
                                }
                                if (style != null && !clipToAlpha) {
                                    PsdEffects(
                                        this,
                                        bitmap,
                                        scale,
                                        light,
                                        patterns,
                                        opacity,
                                        info,
                                        rect
                                    )
                                        .draw(style, skipOverlay) {
                                            drawBitmap(bitmap, 0f, 0f, paint)
                                        }
                                } else drawBitmap(bitmap, 0f, 0f, paint)
                            }
                        }
                        // Opaque bases can clip the canvas directly, retaining the blend mode of each child.
                        if (rectangular) {
                            rectangularClip = true
                            val left = (rect.left * scale).toFloat()
                            val top = (rect.top * scale).toFloat()
                            canvas.clipRect(left, top, left + bitmap.width, top + bitmap.height)
                        }
                        bitmap.recycle()
                    }
                } else if (path != null && (fill != null || info.fillStyle != null)) {
                    val overlay = info.overlay
                    if (fill != null) {
                        paint.color = if (overlay != null && (group != layer ||
                                    !info.blendClipped && info.blendInterior)
                        ) {
                            ColorUtils.compositeColors(overlay, fill)
                        } else fill
                        paint.alpha = opacity * info.fillOpacity / 255
                        canvas.drawPath(path, paint)
                    } else info.fillStyle?.let { style ->
                        canvas.withSave {
                            if (clipPath(path)) {
                                val area = clipBounds
                                PsdFill.create(style, area.width(), area.height(), scale, patterns)
                                    ?.draw(this, area, paint)
                            }
                        }
                    }
                    info.vectorStroke?.let { stroke ->
                        val color = stroke.child("strokeStyleContent")?.color() ?: return@let
                        val brush = Paint(paint).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = (stroke.number("strokeStyleLineWidth") * scale).toFloat()
                            this.color = color
                            alpha = (opacity * stroke.number("strokeStyleOpacity", 100.0) / 100)
                                .roundToInt().coerceIn(0, 255)
                        }
                        canvas.drawPath(path, brush)
                    }
                }
            }
            if (group != null && layers.getOrNull(index + 1)?.clipped != true) {
                val base = group.info
                if (base.blendClipped || !base.blendInterior) {
                    base.overlay?.let { canvas.drawColor(it, PorterDuff.Mode.SRC_ATOP) }
                }
                val buffer = clippingBuffer
                if (buffer != null) {
                    if (group.independent) group.maskBitmap(buffer)
                    canvas = checkNotNull(clippingCanvas)
                    paint.setPsdBlend(if (base.blendClipped) group.blend else null)
                    paint.alpha = if (group.independent) group.opacity else 255
                    canvas.drawBitmap(buffer, 0f, 0f, paint)
                    buffer.recycle()
                    clippingBuffer = null
                    clippingCanvas = null
                } else if (group.isolateClipping) canvas.restore()
                group = null
                rectangularClip = false
            }

        }
        return result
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

        private val LAYER_KEYS = setOf(
            "SoCo", "lrFX", "lfx2", "lfxs", "lmfx", "vmsk", "vsms", "clbl", "infx",
            "iOpa", "lsct", "lsdk", "tsly", "brst", "nvrt", "brit", "CgEd", "levl", "curv",
            "expA", "vibA", "hue2", "blwh", "mixr", "selc", "blnc", "phfl", "post", "thrs",
            "grdm", "clrL", "SoLd", "SoLE", "vstk", "GdFl", "PtFl"
        )
        private val LARGE_KEYS = setOf(
            "LMsk", "Lr16", "Lr32", "Layr", "Mt16", "Mt32", "Mtrn", "Alph",
            "FMsk", "lnk2", "FEid", "FXid", "PxSD"
        )
    }
}