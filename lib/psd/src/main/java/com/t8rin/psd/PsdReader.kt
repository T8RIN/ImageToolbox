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

package com.t8rin.psd

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ColorSpace
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Build
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import coil3.request.Options
import coil3.request.bitmapConfig
import coil3.size.Scale
import coil3.size.pxOrElse
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import kotlin.math.roundToInt

internal class PsdReader(
    private val file: File,
    private val fileStart: Long = 0,
    private val fileEnd: Long = file.length()
) {
    fun embedded(offset: Long, size: Long) = PsdReader(file, offset, offset + size)

    var width = 0
        private set
    var height = 0
        private set

    private var large = false
    private var depth = 0
    private var channels = 0
    private var colors = 0
    private var mode = 0
    private var colorModeData: PsdData? = null
    private var palette: ByteArray? = null
    private var transparentIndex = -1
    private var profile: ByteArray? = null
    private val patterns = mutableMapOf<String, PsdPattern>()
    private val objects = mutableMapOf<String, PsdSmartObject>()
    private val filterInputs = mutableMapOf<String, Pair<Rect, LongArray>>()
    private var light = 120
    private var hasComposite = true
    private var hasAlpha = false
    private var layerStart = 0L
    private var layerEnd = 0L
    private var layerCount = 0
    private var scale = 1.0

    fun decode(options: Options): Bitmap? = RandomAccessFile(file, "r").use { input ->
        with(input) {
            if (!readHeader()) return null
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

    fun readDocument(): PsdDocument = RandomAccessFile(file, "r").use { input ->
        val resources = mutableMapOf<Int, PsdData>()
        require(input.readHeader(resources))
        val offset = input.filePointer
        val merged = hasComposite && offset + 2 <= fileEnd
        val composite = if (merged) List(channels) {
            PsdPlane(file, offset, large, width, height, depth, channels, it)
        } else emptyList()
        val layers = if (layerCount > 0) input.indexLayers() else emptyList()
        val alpha = if (hasAlpha && channels > colors && mode != MULTICHANNEL) colors else null
        val first = if (mode == MULTICHANNEL) 0 else colors
        PsdDocument(
            width, height, depth, mode, large, merged, alpha, composite,
            resources.extraChannels(first, channels - first), layers, resources,
            objects.mapValues { [_, source] ->
                val data = if (source.size > 0) PsdData(file, source.offset, source.size) else null
                PsdDocument.SmartObject(source.name, source.type, source.linked, data)
            },
            colorModeData
        )
    }

    private fun RandomAccessFile.indexLayers(): List<PsdDocument.Layer> {
        val records = readLayers(width, height, inspect = true)
        var offset = filePointer
        val channels = records.map { layer ->
            buildMap {
                for ([id, size] in layer.channels) {
                    require(size in 0..layerEnd - offset)
                    val info = layer.info
                    val area = when (id) {
                        -2 -> (info.vector ?: info.user)?.bounds
                        -3 -> info.user?.bounds
                        else -> layer.bounds
                    }
                    if (size > 2 && area != null && !area.isEmpty) {
                        put(id, PsdPlane(file, offset, large, area.width(), area.height(), depth))
                    }
                    offset += size
                }
            }
        }
        return buildList {
            var parent: PsdDocument.Layer? = null
            for (index in records.indices.reversed()) {
                val layer = records[index]
                val info = layer.info
                if (info.section == 3) {
                    parent = parent?.parent
                    continue
                }
                val group = info.section == 1 || info.section == 2
                val item = PsdDocument.Layer(
                    info.name, layer.bounds, parent, group, info.section == 1, layer.visible,
                    layer.clipped, info.groupBlend ?: layer.blend, layer.opacity, info.fillOpacity,
                    channels[index], info.user, info.vector, info.smartObject?.text("Idnt")
                )
                add(item)
                if (group) parent = item
            }
        }
    }

    private fun RandomAccessFile.readHeader(resources: MutableMap<Int, PsdData>? = null): Boolean {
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
            else -> return false
        }
        require(channels in colors..56)
        val colorEnd = sectionEnd()
        if (mode == INDEXED) {
            require(depth == 8 && colorEnd - filePointer >= 768)
            palette = ByteArray(768).also(::readFully)
        }
        if (resources != null && colorEnd > filePointer) {
            colorModeData = PsdData(file, filePointer, colorEnd - filePointer)
        }
        seek(colorEnd)
        readResources(resources)
        readLayerInfo(resources != null)
        return true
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

    private fun RandomAccessFile.readResources(resources: MutableMap<Int, PsdData>?) {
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
            if (resources != null) resources[id] = PsdData(file, filePointer, size)
            when (id) {
                1037 -> if (size >= 4) light = readInt()
                1039 -> if (resources == null && size in 128..4_194_304) {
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

    private fun RandomAccessFile.readLayerInfo(inspect: Boolean) {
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
            val next = sectionEnd(large && (signature == 0x38423634 || key in LARGE_KEYS))
            require(next <= end)
            val size = next - filePointer
            val render = !hasComposite || end == fileEnd
            when (key) {
                "Lr16", "Lr32", "Layr" -> if (size >= 2) readLayerCount(next)
                "lnkD", "lnk2", "lnk3", "lnkE" -> if (fileStart == 0L && (inspect || render)) {
                    PsdSmartObject.read(this, next, objects)
                }

                "FEid", "FXid", "FELS" -> if (!inspect && mode == RGB && render) {
                    readFilterInputs(next)
                }

                "Patt", "Pat2", "Pat3" -> if (!inspect && render && size in 1..16_777_216) {
                    val bytes = ByteArray(size.toInt()).also(::readFully)
                    PsdPattern.read(ByteBuffer.wrap(bytes), patterns)
                }

                "Mtrn", "Mt16", "Mt32" -> hasAlpha = true
            }
            seek(next + (4 - size % 4) % 4)
        }
        seek(end)
    }

    // FEid stores the transformed input to the filter stack, keyed by placement, not asset.
    // Keep only offsets. A layer with its own raster never needs these channels.
    private fun RandomAccessFile.readFilterInputs(end: Long) {
        if (end - filePointer < 4 || readInt() !in 1..3) return
        while (end - filePointer >= 8 && filterInputs.size < 32768) {
            if (Thread.interrupted()) throw InterruptedException()
            val size = readLong()
            if (size !in 13..end - filePointer) return
            val next = filePointer + size
            val length = readUnsignedByte()
            if (length + 12 > next - filePointer) return
            val id = ByteArray(length).also(::readFully).decodeToString()
            val version = readInt()
            val body = readLong()
            if (version in 0..1 && body in 24..next - filePointer) {
                val limit = filePointer + body
                val rect = readBounds()
                val bits = readInt()
                val count = readInt()
                if (bits == depth && count in 3..56 && rect.width() in 1..300_000 &&
                    rect.height() in 1..300_000
                ) {
                    val offsets = LongArray(4)
                    for (i in 0..count + 1) {
                        if (limit - filePointer < 4) return
                        if (readInt() == 0) continue
                        if (limit - filePointer < 8) return
                        val bytes = readLong()
                        if (bytes !in 0..limit - filePointer) return
                        if (bytes > 2 && (i < 3 || i == count + 1)) {
                            offsets[minOf(3, i)] = filePointer
                        }
                        seek(filePointer + bytes)
                    }
                    if (offsets.all { it != 0L }) filterInputs[id] = rect to offsets
                }
            }
            seek(next + (4 - size % 4) % 4)
        }
    }

    fun displacementMap(name: String): PsdSmartObject? =
        objects.values.singleOrNull { it.size > 0 && it.name.equals(name, ignoreCase = true) }

    fun filterInput(descriptor: PsdDescriptor): Pair<Rect, PsdPixels>? {
        if (descriptor.child("filterFX")?.flag("validAtPosition") != true) return null
        val [rect, offsets] = filterInputs[descriptor.text("placed")] ?: return null
        val w = scaled(rect.width())
        val h = scaled(rect.height())
        if (w.toLong() * h > 8_388_608) return null
        return try {
            val pixels = pixels(w, h, true)
            for ([channel, offset] in offsets.withIndex()) {
                // Filter-effect channels use PSB-sized PackBits row lengths even inside a PSD.
                readChannels(
                    offset, rect.width(), rect.height(), pixels, 1, intArrayOf(channel),
                    longRows = true
                )
            }
            rect to pixels
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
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
        ids: IntArray,
        longRows: Boolean = large
    ) {
        val channel = PsdChannel(
            sourceWidth, sourceHeight, depth, pixels.width, pixels.height, mode == INDEXED
        )
        val planes = PsdPlane(file, offset, longRows, sourceWidth, sourceHeight, depth, count)
        planes.readChannels(channel, ids.size) { index, y, row ->
            pixels.write(ids[index], y, row)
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
        val maskChannel = if (info.realMask) -3 else -2
        val vectorMask = info.path != null && (info.realMask || info.vectorDensity < 255 ||
                info.vectorFeather > 0 || info.combinedMask && info.maskFeather > 0)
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
        bounds: Rect, w: Int, h: Int, hasRaster: Boolean, hasRealMask: Boolean, inspect: Boolean
    ): PsdLayerInfo {
        val info = PsdLayerInfo()
        val end = sectionEnd()
        require(end <= layerEnd)
        if (filePointer == end) return info
        val maskEnd = sectionEnd()
        require(maskEnd <= end)
        if (maskEnd - filePointer >= 18) {
            val combinedBounds = readBounds()
            val combinedDefault = readUnsignedByte()
            val flags = readUnsignedByte()
            var active = flags
            var mask = combinedBounds
            // With both masks, -2 contains a flattened mask. The real user channel (-3)
            // has its own rectangle and flags before the optional density and feather.
            info.combinedMask = flags and 8 != 0
            val separate = hasRealMask && maskEnd - filePointer >= 18
            if (separate) {
                active = readUnsignedByte()
                info.maskDefault = readUnsignedByte()
                mask = readBounds()
            }
            // Either mask can signal the shared density and feather block.
            if ((flags or active) and 16 != 0 && filePointer < maskEnd) {
                val params = readUnsignedByte()
                fun feather(): Double = readDouble().takeIf { it in 0.0..1000.0 } ?: 0.0
                if (params and 1 != 0 && filePointer < maskEnd) info.maskDensity =
                    readUnsignedByte()
                if (params and 2 != 0 && filePointer + 8 <= maskEnd) info.maskFeather = feather()
                if (params and 4 != 0 && filePointer < maskEnd) info.vectorDensity =
                    readUnsignedByte()
                if (params and 8 != 0 && filePointer + 8 <= maskEnd) info.vectorFeather = feather()
            }
            if (inspect) {
                fun maskInfo(area: Rect, color: Int, bits: Int, vector: Boolean): PsdDocument.Mask {
                    val rect = Rect(area)
                    if (bits and 1 != 0) rect.offset(bounds.left, bounds.top)
                    return PsdDocument.Mask(
                        rect, color, bits and 2 != 0, bits and 4 != 0,
                        if (vector) info.vectorDensity else info.maskDensity,
                        if (vector) info.vectorFeather else info.maskFeather
                    )
                }
                if (info.combinedMask || separate) {
                    info.vector = maskInfo(combinedBounds, combinedDefault, flags, true)
                }
                if (separate || !info.combinedMask) {
                    val color = if (separate) info.maskDefault else combinedDefault
                    info.user = maskInfo(mask, color, active, false)
                }
            }
            // Prefer the cached combined coverage when no mask needs separate processing.
            info.realMask = separate && (info.maskDensity < 255 || info.maskFeather > 0 ||
                    info.vectorDensity < 255 || info.vectorFeather > 0)
            if (!info.realMask) {
                mask = combinedBounds
                info.maskDefault = combinedDefault
                active = flags
            }
            if (active and 1 != 0) mask.offset(bounds.left, bounds.top)
            if (active and 2 == 0) info.mask = mask
            info.maskInverted = active and 4 != 0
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
        if (filePointer < end) {
            val length = readUnsignedByte()
            val next = filePointer + (length or 3)
            if (inspect && next <= end) {
                info.name = ByteArray(length).also(::readFully).toString(Charsets.ISO_8859_1)
            }
            seek(next)
        }
        while (filePointer + 12 <= end) {
            val signature = readInt()
            if (signature != 0x3842494d && signature != 0x38423634) break
            val key = ByteArray(4).also(::readFully).decodeToString()
            val next = sectionEnd(large && (signature == 0x38423634 || key in LARGE_KEYS))
            require(next <= end)
            val size = next - filePointer
            if (key == "TySh" || key == "tySh") info.isText = true
            val cached = hasRaster && !inspect && (key == "SoLd" || key == "SoLE")
            val keys = if (inspect) DOCUMENT_KEYS else LAYER_KEYS
            if (fileStart == 0L && key == "lnk2") PsdSmartObject.read(this, next, objects)
            if (!cached && key in keys &&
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

    private inline fun Bitmap.blendPixels(
        backdrop: Bitmap,
        left: Int,
        top: Int,
        blend: (Int, Int, Int, Int) -> Int
    ) {
        val x = maxOf(0, -left)
        val count = minOf(width, backdrop.width - left) - x
        if (count <= 0) return
        val row = IntArray(count)
        val back = IntArray(count)
        for (y in maxOf(0, -top) until minOf(height, backdrop.height - top)) {
            if (Thread.interrupted()) throw InterruptedException()
            getPixels(row, 0, count, x, y, count, 1)
            backdrop.getPixels(back, 0, count, left + x, top + y, count, 1)
            for (i in row.indices) row[i] = blend(row[i], back[i], x + i, y)
            setPixels(row, 0, count, x, y, count, 1)
        }
    }

    // Blend the fill against the backdrop first. The overlay shares the shape of the
    // layer, so coverage and layer opacity must be applied only once, after both blends.
    private fun Bitmap.blendOverlay(
        backdrop: Bitmap,
        left: Int,
        top: Int,
        layer: Layer,
        effect: PsdDescriptor,
        overlay: PsdFill
    ) {
        val fill = layer.info.fillOpacity / 255f
        val opacity = layer.opacity / 255f
        val mode = effect.text("Md  ")
        val strength = (effect.number("Opct", 100.0).coerceIn(0.0, 100.0) * 255 / 100)
            .roundToInt() / 255f
        blendPixels(backdrop, left, top) { pixel, back, x, y ->
            val shape = Color.alpha(pixel) / 255f
            val a = if (layer.independent) opacity else shape * opacity
            if (a == 0f) return@blendPixels back
            val b = Color.alpha(back) / 255f
            val color = overlay.color(x, y)
            val tint = Color.alpha(color) / 255f * strength
            val alpha = b + a * (fill + tint * (1 - fill)) * (1 - b)
            if (alpha == 0f) return@blendPixels Color.TRANSPARENT

            fun channel(shift: Int): Int {
                val source = (pixel ushr shift and 255) / 255f
                val background = (back ushr shift and 255) / 255f
                val value = (color ushr shift and 255) / 255f
                val blended = when (layer.blend) {
                    "lddg" -> minOf(1f, background + source * fill)
                    "lbrn" -> maxOf(0f, background - (1 - source) * fill)
                    "div " -> minOf(1f, background / maxOf(1e-6f, 1 - source * fill))
                    "idiv" -> maxOf(
                        0f,
                        1 - (1 - background) / maxOf(1e-6f, 1 - (1 - source) * fill)
                    )

                    "mul " -> background * (1 - fill + source * fill)
                    else -> background + (1 - background) * source * fill
                }
                val base = blended * b + source * fill * (1 - b)
                val input = if (layer.independent) {
                    base * shape + background * b * (1 - shape)
                } else base
                val mixed = when (mode) {
                    "Mltp", "multiply" -> input * (1 - tint + value * tint)
                    "Scrn", "screen" -> input + (1 - input) * value * tint
                    else -> input * (1 - tint) + value * tint
                }
                return ((background * b * (1 - a) + mixed * a) * 255 / alpha)
                    .roundToInt().coerceIn(0, 255)
            }
            Color.argb((alpha * 255).roundToInt(), channel(16), channel(8), channel(0))
        }
    }

    // Precompute the blend only where source and backdrop overlap. Canvas still handles
    // source coverage, clipping and layer opacity.
    private fun Canvas.drawInsideStroke(info: PsdLayerInfo) {
        val path = info.path ?: return
        val stroke = info.vectorStroke ?: return
        if (stroke.text("strokeStyleLineAlignment") != "strokeStyleAlignInside" ||
            !stroke.flag("fillEnabled", true) || stroke.number("strokeStyleOpacity", 100.0) != 100.0
        ) return
        val color = stroke.child("strokeStyleContent")?.color() ?: return
        val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (stroke.number("strokeStyleLineWidth") * scale * 2).toFloat()
            this.color = color
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        withSave {
            clipPath(path)
            drawPath(path, brush)
            val effect = info.effects?.takeIf { it.flag("masterFXSwitch", true) }?.child("FrFX")
            if (effect != null && effect.flag("enab") && effect.text("Styl") == "InsF" &&
                effect.text("Md  ") == "Nrml" && effect.text("PntT") == "SClr"
            ) {
                brush.color = effect.color() ?: return@withSave
                brush.alpha = (effect.number("Opct", 100.0) * 2.55).roundToInt().coerceIn(0, 255)
                brush.strokeWidth = (effect.number("Sz  ") * scale * 2).toFloat()
                drawPath(path, brush)
            }
        }
    }

    private fun Bitmap.blendWith(
        backdrop: Bitmap,
        left: Int,
        top: Int,
        mode: String,
        fill: Int,
        groupFill: Int
    ) {
        blendPixels(backdrop, left, top) { pixel, back, _, _ ->
            val alpha = Color.alpha(pixel)
            val coverage = Color.alpha(back)
            if (alpha == 0 || coverage == 0) return@blendPixels pixel
            val color = PsdAdjustment.blendColor(back, pixel, mode, fill / 255f)
            // A pass-through group applies its fill again when the buffer is composited.
            val weight = if (groupFill == 255) coverage / 255f else {
                val f = groupFill / 255f
                val a = alpha / 255f
                coverage / 255f * (1 - (1 - f) * (1 - a) / (1 - f * a))
            }
            val mixed = if (weight == 1f) color else ColorUtils.blendARGB(pixel, color, weight)
            ColorUtils.setAlphaComponent(mixed, alpha)
        }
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
        if (info.combinedMask && !info.realMask && vectorMask) return null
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

    private fun Layer.maskBitmap(bitmap: Bitmap, origin: Rect? = null, backdrop: Bitmap? = null) {
        val mask = readMask()
        val path = info.path?.takeIf { vectorMask }
        if (mask == null && path == null) return
        val left = (((info.mask?.left ?: 0) - (origin?.left ?: 0)) * scale).roundToInt()
        val top = (((info.mask?.top ?: 0) - (origin?.top ?: 0)) * scale).roundToInt()
        val w = bitmap.width
        val h = bitmap.height
        val vector = path?.let {
            val image = createBitmap(w, h)
            Canvas(image).apply {
                translate(
                    -((origin?.left ?: 0) * scale).toFloat(),
                    -((origin?.top ?: 0) * scale).toFloat()
                )
                drawPath(it, Paint(Paint.ANTI_ALIAS_FLAG))
            }
            val alpha = PsdMask(image, 0).alpha
            image.recycle()
            alpha.blur(w, h, (info.vectorFeather * scale).roundToInt(), 3)
        }
        val radius = (info.maskFeather * scale).roundToInt()
        val inverted = info.maskDefault == 255 && !info.maskInverted
        val blurred = if (mask != null && radius > 0) {
            ByteArray(w * h) { i ->
                val value = mask.coverage(i % w - left, i / w - top, info, 255)
                (if (inverted) 255 - value else value).toByte()
            }.blur(w, h, radius, 3)
        } else null
        val row = IntArray(bitmap.width)
        val background = backdrop?.let { IntArray(w) }
        for (y in 0 until bitmap.height) {
            if (Thread.interrupted()) throw InterruptedException()
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            if (background != null) backdrop.getPixels(background, 0, w, 0, y, w, 1)
            for (x in row.indices) {
                val i = y * w + x
                val coverage = if (blurred != null) {
                    val value = blurred[i].toInt() and 255
                    val hidden = if (inverted) value else 255 - value
                    255 - (hidden * info.maskDensity + 127) / 255
                } else mask?.coverage(x - left, y - top, info) ?: 255
                var alpha = Color.alpha(row[x]) * coverage / 255
                if (vector != null) {
                    val hidden = 255 - (vector[i].toInt() and 255)
                    alpha = alpha * (255 - hidden * info.vectorDensity / 255) / 255
                }
                // The pass-through buffer already includes its parent. Interpolate the
                // masked result in premultiplied space instead of adding that alpha twice.
                if (background != null && coverage < 255) {
                    val back = background[x]
                    val remaining = Color.alpha(back) * (255 - coverage) / 255
                    if (remaining > 0) {
                        val weight = alpha.toFloat() / (alpha + remaining)
                        row[x] = ColorUtils.blendARGB(back, row[x], weight)
                        alpha += remaining
                    }
                }
                row[x] = ColorUtils.setAlphaComponent(row[x], alpha)
            }
            bitmap.setPixels(row, 0, row.size, 0, y, row.size, 1)
        }
    }

    private fun RandomAccessFile.readLayers(w: Int, h: Int, inspect: Boolean): List<Layer> {
        seek(layerStart)
        return List(layerCount) {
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
                readExtras(bounds, w, h, raster, planes.any { it.first == -3 }, inspect)
            )
        }
    }

    private fun RandomAccessFile.renderLayers(
        w: Int,
        h: Int,
        options: Options
    ): Bitmap? {
        val config = options.bitmapConfig
        if (layerCount == 0) return null
        val layers = readLayers(w, h, inspect = false)
        // PSD records are bottom-up. A divider precedes its children and the group header follows.
        var offset = filePointer
        val dividers = ArrayDeque<Int>()
        val groups = mutableMapOf<Int, Int>()
        for ([index, layer] in layers.withIndex()) {
            for ([id, length] in layer.channels) {
                require(length in 0..layerEnd - offset)
                if (length > 2 && id == layer.maskChannel) {
                    layer.maskOffset = offset
                }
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
        fun createBuffer() = if (depth == 32 && Build.VERSION.SDK_INT >= 26) {
            createBitmap(
                w, h, Bitmap.Config.RGBA_F16, true,
                ColorSpace.get(ColorSpace.Named.LINEAR_EXTENDED_SRGB)
            )
        } else createBitmap(w, h)

        val space = if (Build.VERSION.SDK_INT >= 26 && mode == RGB && depth != 32) {
            profile?.let(::readColorSpace)
        } else null
        val srgb = Build.VERSION.SDK_INT >= 26 && space?.isSrgb == true
        val grayCurve = if (mode == GRAYSCALE && depth != 32) {
            profile?.let { PsdColorProfile(it).grayCurve() }
        } else null
        val cmyk by lazy(LazyThreadSafetyMode.NONE) {
            if (mode == CMYK) profile?.let { PsdColorProfile(it).cmykTable() } else null
        }
        val result = createBuffer()
        var canvas = Canvas(result)
        val parents = ArrayDeque<Triple<Int, Canvas, Bitmap>>()
        val clippedBoards = ArrayDeque<Int>()
        var hiddenUntil = -1
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val clip = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        var group: Layer? = null
        var rectangularClip = false
        var inks: PsdPixels? = null
        var deferredGradient: PsdDescriptor? = null
        var deferredShadow: (() -> Unit)? = null
        var clippingBuffer: Bitmap? = null
        var clippingCanvas: Canvas? = null
        for ([index, layer] in layers.withIndex()) {
            if (Thread.interrupted()) throw InterruptedException()
            val info = layer.info
            val previousInks = inks
            inks = null
            val end = groups[index]
            if (index > hiddenUntil && end != null) {
                val header = layers[end]
                if (!header.visible || header.opacity == 0) {
                    hiddenUntil = end
                } else if ((header.opacity < 255 || header.info.fillOpacity < 255 ||
                            header.info.mask != null || header.info.effects != null ||
                            header.info.artboard != null || layers.getOrNull(end + 1)?.clipped == true ||
                            header.info.groupBlend?.let { it != "pass" } == true) &&
                    w.toLong() * h * (parents.size + 1) <= 16L * 1024 * 1024
                ) {
                    val buffer = createBuffer()
                    parents.addLast(Triple(end, canvas, buffer))
                    canvas = Canvas(buffer)
                    if (header.info.artboard == null && header.info.groupBlend == "pass" &&
                        (header.info.mask != null || header.opacity < 255) &&
                        (layers.getOrNull(end + 1)?.clipped != true ||
                                layers[end + 1].bounds.isEmpty && (index + 1 until end).any {
                            !layers[it].bounds.isEmpty
                        })
                    ) {
                        val backdrop = parents.elementAtOrNull(parents.size - 2)?.third ?: result
                        canvas.drawBitmap(backdrop, 0f, 0f, null)
                    }
                }
                if (index > hiddenUntil) header.info.artboard?.let { board ->
                    // Clip even when a large artboard is rendered directly into its parent.
                    canvas.save()
                    clippedBoards.addLast(end)
                    canvas.clipRect(
                        (board.left * scale).roundToInt(), (board.top * scale).roundToInt(),
                        (board.right * scale).roundToInt(), (board.bottom * scale).roundToInt()
                    )
                    canvas.drawColor(header.info.background)
                }
            }
            if (clippedBoards.lastOrNull() == index) {
                clippedBoards.removeLast()
                canvas.restore()
            }
            val finished = if (parents.lastOrNull()?.first == index) parents.removeLast() else null
            if (finished != null) canvas = finished.second
            val visible = index > hiddenUntil && layer.visible && layer.opacity > 0
            if (index > hiddenUntil && !layer.clipped && layers.getOrNull(index + 1)?.clipped == true) {
                group = layer
                if (layer.isolateClipping) {
                    // Adjustments need to read the isolated pixels, which Canvas.saveLayer hides.
                    val separateShadow = !layer.independent && layer.blend == "norm" &&
                            info.effects?.let { style ->
                                style.child("DrSh")?.flag("enab") == true ||
                                        style.list("dropShadowMulti").any { it.flag("enab") }
                            } == true
                    val isolate = separateShadow || layer.independent && info.mask != null ||
                            (index + 1 until layers.size).asSequence()
                                .map { layers[it] }
                                .takeWhile { it.clipped }
                                .any {
                                    it.info.adjustment != null || it.info.ranges != null || it.blend in CUSTOM_MODES
                                }
                    if (isolate && w.toLong() * h <= 16L * 1024 * 1024) {
                        val buffer = createBuffer()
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
                val style = info.effects
                // Only interpolate 8-bit buffers here. Preserve Canvas precision for deep color
                // and keep its normal mask compositing over an opaque document background.
                val backdrop = if (depth == 8 && (hasAlpha || parents.isNotEmpty()) &&
                    info.groupBlend == "pass" && info.mask != null && info.artboard == null &&
                    info.path == null && style == null &&
                    layer.opacity == 255 && info.fillOpacity == 255 &&
                    layers.getOrNull(index + 1)?.clipped != true
                ) parents.lastOrNull()?.third ?: result else null
                layer.maskBitmap(buffer, backdrop = backdrop)
                paint.setPsdBlend(info.groupBlend ?: layer.blend)
                if (backdrop != null) paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
                paint.alpha = layer.opacity * info.fillOpacity / 255
                if (style != null) {
                    PsdEffects(
                        parent,
                        buffer,
                        scale,
                        light,
                        patterns,
                        layer.opacity,
                        info,
                        srgb
                    ).draw(
                        style
                    ) {
                        parent.drawBitmap(buffer, 0f, 0f, paint)
                    }
                } else parent.drawBitmap(buffer, 0f, 0f, paint)
                buffer.recycle()
            }
            val independent = group?.independent == true
            val vectorFill = layer.vectorMask && info.fillStyle?.color() != null
            val generated = info.fillStyle?.takeIf {
                visible && (vectorFill || layer.channels.none { [id, size] -> id >= -1 && size > 2 })
            }
            // A fill layer without a cached raster can have zero bounds even on a full canvas.
            val rect =
                if (vectorFill || generated != null && info.path == null && layer.bounds.isEmpty) {
                    Rect(0, 0, width, height)
                } else layer.bounds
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
                if (!deferMask && !layer.vectorMask && info.maskFeather == 0.0) layer.readMask()
                    ?.let { mask ->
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
                val fillStyle = info.fillStyle
                val target = clippingBuffer ?: parents.lastOrNull()?.third ?: result
                if (adjustment != null && (group?.isolateClipping != true || clippingBuffer != null)) {
                    adjustment.apply(
                        target, info, layer.blend, paint.alpha, layer.readMask(),
                        ((info.mask?.left ?: 0) * scale).roundToInt(),
                        ((info.mask?.top ?: 0) * scale).roundToInt()
                    )
                } else if (pixels != null || replay) {
                    val ranges = info.ranges
                    val simpleInks = mode == CMYK && depth == 8 && pixels != null &&
                            group == null && info.mask == null && !layer.vectorMask &&
                            info.effects == null && ranges == null && info.fillOpacity == 255
                    if (simpleInks && layer.blend == "norm" && opacity == 255 &&
                        pixels.width.toLong() * pixels.height <= 16L * 1024 * 1024 &&
                        layers.getOrNull(index + 1)?.blend in INK_MODES
                    ) inks = pixels
                    val blend = if (simpleInks && previousInks != null) {
                        val previous = layers[index - 1].bounds
                        pixels.blendInks(
                            previousInks, ((rect.left - previous.left) * scale).roundToInt(),
                            ((rect.top - previous.top) * scale).roundToInt(), layer.blend
                        )
                        paint.setPsdBlend("norm")
                        "norm"
                    } else layer.blend
                    val bitmap = pixels?.bitmap(
                        if (ranges == null) config else Bitmap.Config.ARGB_8888,
                        false,
                        keepInks = inks != null
                    ) ?: if (generated != null) {
                        val width = scaled(rect.width())
                        val height = scaled(rect.height())
                        require(width.toLong() * height <= 64L * 1024 * 1024)
                        val alignment = info.mask?.takeIf {
                            generated.child("Grad") != null && generated.flag("Algn", true) &&
                                    info.maskDefault == 0 && !it.isEmpty
                        } ?: rect
                        PsdFill.create(
                            generated, width, height, scale, patterns, mode, grayCurve, cmyk,
                            Rect(
                                ((alignment.left - rect.left) * scale).roundToInt(),
                                ((alignment.top - rect.top) * scale).roundToInt(),
                                ((alignment.right - rect.left) * scale).roundToInt(),
                                ((alignment.bottom - rect.top) * scale).roundToInt()
                            ),
                            srgb
                        )?.let {
                            val image = createBitmap(width, height)
                            val fillPaint = Paint()
                            if (mode == GRAYSCALE) {
                                fillPaint.colorFilter = ColorMatrixColorFilter(
                                    ColorMatrix().apply { setSaturation(0f) }
                                )
                            }
                            it.draw(Canvas(image), Rect(0, 0, width, height), fillPaint)
                            if (depth == 32 && Build.VERSION.SDK_INT >= 29) {
                                image.setColorSpace(ColorSpace.get(ColorSpace.Named.LINEAR_SRGB))
                            }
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
                        if ((replay || layer.vectorMask || info.maskFeather > 0) &&
                            !(group == layer && independent && clippingBuffer != null)
                        ) {
                            layer.maskBitmap(bitmap, rect)
                        }
                        val parent = parents.lastOrNull()
                        val through = blend == "smud" && parent != null &&
                                layers[parent.first].info.groupBlend == "pass" &&
                                layers.getOrNull(parent.first + 1)?.clipped == true
                        val effect = if (depth == 8 && bitmap.isMutable && group == null &&
                            info.path == null && !info.blendInterior && blend in OVERLAY_MODES
                        ) info.effects?.singleOverlay()?.takeIf {
                            it.text("Md  ") in TINT_MODES && (opacity < 255 ||
                                    blend == "div " || blend == "idiv" || it.child("Clr ") != null)
                        } else null
                        val tint = effect?.overlayFill(bitmap, scale, patterns, info, rect, srgb)
                        val softBase = group == layer && !independent && !info.blendClipped &&
                                info.blendInterior && pixels?.isOpaque == false && blend == "mul "
                        val add = blend == "lddg" && group == null && parent != null &&
                                layers[parent.first].info.groupBlend == "pass"
                        val groupFill = parent?.let { layers[it.first] }?.takeIf {
                            group == null && (blend == "lgCl" || blend == "dkCl") &&
                                    it.info.groupBlend == "pass" && it.opacity == 255 &&
                                    it.info.mask == null && it.info.artboard == null
                        }?.info?.fillOpacity ?: 255
                        val custom = softBase || add ||
                                blend in CUSTOM_MODES && (group == null || clippingBuffer != null)
                        if (tint == null && depth != 32 && bitmap.isMutable && (custom || through)) {
                            val backdrop = if (through || groupFill < 255) {
                                parents.elementAtOrNull(parents.size - 2)?.third ?: result
                            } else target
                            bitmap.blendWith(
                                backdrop, (rect.left * scale).roundToInt(),
                                (rect.top * scale).roundToInt(), blend, info.fillOpacity, groupFill
                            )
                            if (!clipToAlpha) paint.setPsdBlend("norm")
                            if (blend == "vLit") paint.alpha = opacity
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
                        if (layer == group && !independent && !info.blendClipped && info.blendInterior &&
                            info.fillOpacity < 255 && path != null
                        ) {
                            canvas.clipPath(path)
                            rectangularClip = true
                        }
                        val restricted = if (group == null) info.restrictedChannels else emptyList()
                        target.withRestrictedChannels(restricted) {
                            canvas.withSave {
                                if (path != null && !layer.vectorMask && (replay ||
                                            pixels?.isOpaque == true || layer.channels.none { it.first == -1 })
                                ) {
                                    clipPath(path)
                                }
                                translate(
                                    (rect.left * scale).toFloat(),
                                    (rect.top * scale).toFloat()
                                )
                                val style = info.effects
                                if (layer == group && info.blendClipped &&
                                    style?.flag("masterFXSwitch", true) == true
                                ) {
                                    deferredGradient = style.child("GrFl")?.takeIf {
                                        it.flag("enab") && it.text("Md  ") == "Nrml"
                                    }
                                }
                                val overlay = info.overlay
                                val deferOverlay =
                                    layer == group && (info.blendClipped || !info.blendInterior)
                                val skipOverlay = overlay != null && (deferOverlay ||
                                        paint.colorFilter == null && info.canTint())
                                if (tint != null) {
                                    bitmap.blendOverlay(
                                        target,
                                        (rect.left * scale).roundToInt(),
                                        (rect.top * scale).roundToInt(),
                                        layer,
                                        effect,
                                        tint
                                    )
                                    paint.setPsdBlend("norm")
                                    paint.alpha = 255
                                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
                                } else if (skipOverlay && !deferOverlay) {
                                    // Tint before layer opacity to preserve coverage at mask edges.
                                    paint.colorFilter =
                                        PorterDuffColorFilter(overlay, PorterDuff.Mode.SRC_ATOP)
                                }
                                if (style != null && !clipToAlpha && tint == null) {
                                    val shadow = PsdEffects(
                                        this,
                                        bitmap,
                                        scale,
                                        light,
                                        patterns,
                                        opacity,
                                        info,
                                        srgb,
                                        rect,
                                        pixels?.mask
                                    ).draw(
                                        style,
                                        skipOverlay,
                                        layer == group && deferredGradient != null,
                                        clippingCanvas?.takeIf {
                                            layer == group && !independent && blend == "norm"
                                        },
                                        deferShadow = rectangular && info.blendInterior
                                    ) {
                                        drawBitmap(bitmap, 0f, 0f, paint)
                                    }
                                    if (shadow != null) deferredShadow = shadow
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
                } else if (path != null && fillStyle != null) {
                    val fill = fillStyle.color()
                    val overlay = info.overlay
                    if (fill != null) {
                        val color = if (overlay != null && (group != layer ||
                                    !info.blendClipped && info.blendInterior)
                        ) {
                            ColorUtils.compositeColors(overlay, fill)
                        } else fill
                        if (depth == 32 && Build.VERSION.SDK_INT >= 29) {
                            paint.setColor(
                                Color.pack(
                                    Color.red(color) / 255f, Color.green(color) / 255f,
                                    Color.blue(color) / 255f, 1f,
                                    ColorSpace.get(ColorSpace.Named.LINEAR_SRGB)
                                )
                            )
                        } else paint.color = color
                        paint.alpha = opacity * info.fillOpacity / 255
                        canvas.drawPath(path, paint)
                    } else {
                        canvas.withSave {
                            if (clipPath(path)) {
                                val area = clipBounds
                                PsdFill.create(
                                    fillStyle, area.width(), area.height(), scale,
                                    patterns,
                                    mode,
                                    grayCurve,
                                    cmyk,
                                    Rect(0, 0, area.width(), area.height()),
                                    srgb
                                )?.draw(this, area, paint)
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
            if (visible && layer.clipped && info.overlay != null && layer.opacity == 255 &&
                group?.isolateClipping == true && !independent
            ) canvas.drawInsideStroke(info)
            if (group != null && layers.getOrNull(index + 1)?.clipped != true) {
                val base = group.info
                val gradient = deferredGradient
                if (gradient != null) {
                    val area = group.bounds
                    val left = (area.left * scale).roundToInt()
                    val top = (area.top * scale).roundToInt()
                    val width = scaled(area.width())
                    val height = scaled(area.height())
                    paint.xfermode = clip
                    paint.colorFilter = null
                    val percent = gradient.number("Opct", 100.0).coerceIn(0.0, 100.0)
                    paint.alpha = (group.opacity * percent / 100).roundToInt()
                    PsdFill.create(gradient, width, height, scale, patterns, srgb = srgb)?.draw(
                        canvas, Rect(left, top, left + width, top + height), paint
                    )
                    deferredGradient = null
                }
                if (base.blendClipped || !base.blendInterior) {
                    base.overlay?.let { canvas.drawColor(it, PorterDuff.Mode.SRC_ATOP) }
                }
                deferredShadow?.invoke()
                deferredShadow = null
                // The base shape's inside stroke sits above its clipped content and overlays.
                if (group.visible && group.opacity == 255 && base.blendClipped && !group.independent) {
                    canvas.drawInsideStroke(base)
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
        // Blend in document RGB and tag the final pixels once, just like the merged image.
        if (Build.VERSION.SDK_INT >= 29 && mode == RGB && depth != 32) {
            space?.let { result.setColorSpace(it) }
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

        private val INK_MODES = setOf("diff", "smud", "fsub")
        private val OVERLAY_MODES = setOf("lddg", "lbrn", "div ", "idiv", "mul ", "scrn")
        private val TINT_MODES = setOf("Nrml", "normal", "Mltp", "multiply", "Scrn", "screen")
        private val CUSTOM_MODES =
            setOf("vLit", "lbrn", "lLit", "pLit", "hMix", "fsub", "lgCl", "dkCl")
        private val DOCUMENT_KEYS = setOf("luni", "lsct", "lsdk", "iOpa", "SoLd", "SoLE")
        private val LAYER_KEYS = setOf(
            "SoCo", "lrFX", "lfx2", "lfxs", "lmfx", "vmsk", "vsms", "clbl", "infx",
            "iOpa", "lsct", "lsdk", "tsly", "brst", "nvrt", "brit", "CgEd", "levl", "curv",
            "expA", "vibA", "hue2", "blwh", "mixr", "selc", "blnc", "phfl", "post", "thrs",
            "artb", "artd", "abdd", "fxrp", "grdm", "clrL", "SoLd", "SoLE", "vstk", "GdFl", "PtFl"
        )
        private val LARGE_KEYS = setOf(
            "LMsk", "Lr16", "Lr32", "Layr", "Mt16", "Mt32", "Mtrn", "Alph",
            "FMsk", "lnk2", "FEid", "FXid", "PxSD"
        )
    }
}