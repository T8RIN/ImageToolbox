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
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import coil3.request.Options
import coil3.size.Scale
import coil3.size.Size
import java.io.RandomAccessFile
import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// The linked data belongs to the document. Never resolve external paths from a PSD.
internal class PsdSmartObject(
    val offset: Long,
    val size: Long,
    val name: String,
    val type: String,
    val linked: Boolean
) {
    fun render(
        input: RandomAccessFile,
        document: PsdReader,
        options: Options,
        descriptor: PsdDescriptor,
        bounds: Rect,
        scale: Double
    ): Bitmap? {
        val transform = descriptor.numbers("Trnf")
        if (transform.size != 8 || transform.any { !it.isFinite() || abs(it) > 1e7 }) return null
        val width = (bounds.width() * scale).roundToInt().coerceAtLeast(1)
        val height = (bounds.height() * scale).roundToInt().coerceAtLeast(1)
        if (width.toLong() * height > 8_388_608) return null
        val effects = descriptor.child("filterFX")
        val filters = if (effects?.flag("enab", true) == true) {
            // The descriptor stores application order, opposite to the Layers panel.
            effects.list("filterFXList").filter { it.flag("enab", true) }
        } else emptyList()
        val single = filters.singleOrNull()?.filterKey()
        val saved = if (filters.isNotEmpty() &&
            filters.first().child("Fltr")?.classId != "Adobe Camera Raw Filter"
        ) document.filterInput(descriptor) else null
        val offset = filters.singleOrNull()?.takeIf {
            saved == null && it.filterKey() == "Ofst" && it.child("Fltr")?.text("Fl  ") == "Bckg"
        }?.child("Fltr")
        // Distortions use document coordinates and can pull pixels from outside the result bounds.
        val canvasWidth = (document.width * scale).roundToInt().coerceAtLeast(1)
        val canvasHeight = (document.height * scale).roundToInt().coerceAtLeast(1)
        // A seeded sequence starts at the layer origin, even for a document-sized FEid.
        val local = saved != null && (single == "AdNs" || single == "Pntl" || single == "Crst") &&
                saved.first.contains(bounds)
        val expand = if (saved != null) !local else {
            canvasWidth.toLong() * canvasHeight <= 8_388_608 && filters.any {
                val key = it.filterKey()
                it.child("Fltr")?.classId == "blurbTransform" ||
                        key in PsdWarp.keys || key == "ClrH" || key == "Tls " ||
                        key == "Extr" || key == "Mztn"
            }
        }
        val w = if (expand) saved?.second?.width ?: canvasWidth else width
        val h = if (expand) saved?.second?.height ?: canvasHeight else height
        val left = ((bounds.left.toDouble() - (saved?.first?.left ?: 0)) * scale).toFloat()
        val top = ((bounds.top.toDouble() - (saved?.first?.top ?: 0)) * scale).toFloat()
        val bitmap = createBitmap(w, h)
        val pixels = if (saved != null) {
            val source = saved.second
            if (local || filters.first().filterKey() in sampledFilters) {
                val layer = source.bitmap(Bitmap.Config.ARGB_8888, false)
                val x = if (local) left.roundToInt().coerceIn(0, layer.width - w) else 0
                val y = if (local) top.roundToInt().coerceIn(0, layer.height - h) else 0
                IntArray(w * h).also {
                    layer.getPixels(it, 0, w, x, y, w, h)
                    layer.recycle()
                }
            } else source.filterPixels()
        } else {
            val source = decodeSource(input, document, options, width, height) ?: return null
            val x = source.width.toFloat()
            val y = source.height.toFloat()
            val corners = floatArrayOf(0f, 0f, x, 0f, x, y, 0f, y)
            val destination = FloatArray(8) {
                val origin = if (it % 2 == 0) bounds.left else bounds.top
                ((transform[it] - origin) * scale).toFloat()
            }
            // Apply a non-wrapping offset before clipping to the stored result bounds.
            if (offset != null) {
                for (i in destination.indices) {
                    destination[i] += (offset.number(if (i % 2 == 0) "Hrzn" else "Vrtc") * scale).toFloat()
                }
            }
            val matrix = Matrix()
            if (!matrix.setPolyToPoly(corners, 0, destination, 0, 4)) {
                source.recycle()
                return null
            }
            Canvas(bitmap).apply {
                if (expand) translate(left, top)
                drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
            }
            source.recycle()
            if (filters.isEmpty() || offset != null) return bitmap
            IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
        }
        val output =
            if (expand && (single == "Dspl" || single == "Wave") && left >= 0 && top >= 0 &&
                left + width <= w && top + height <= h
            ) {
                Rect(0, 0, width, height).apply { offset(left.roundToInt(), top.roundToInt()) }
            } else null
        var registerWave = false
        for (effect in filters) {
            val blend = effect.child("blendOptions")
            val opacity = (blend?.number("Opct", 100.0) ?: 100.0).coerceIn(0.0, 100.0)
            if (opacity == 0.0) continue
            val mode = when (blend?.text("Md  ")) {
                "multiply", "Mltp" -> "mul "
                "screen", "Scrn" -> "scrn"
                "overlay", "Ovrl" -> "over"
                else -> "norm"
            }
            val before = if (opacity < 100 || mode != "norm") pixels.copyOf() else null
            val params = effect.child("Fltr")
            if (effect.filterKey() == "Dspl" && params != null) {
                val map = params.mapName()?.let(document::displacementMap)
                    ?.decodeSource(input, document, options, w, h)
                try {
                    val warp = PsdWarp(pixels, w, h, scale)
                    if (map != null) warp.displace(params, map)
                    else if (output != null && saved != null) warp.estimateDisplacement(
                        params,
                        output
                    )
                } finally {
                    map?.recycle()
                }
            } else {
                registerWave = single == "Wave" && params != null && params.number("AmMx") > 0 &&
                        params.text("UndA") != "WrpA"
                filter(pixels, w, h, effect, scale, saved != null)
            }
            if (before != null) {
                for (i in pixels.indices) {
                    val original = before[i]
                    val filtered = pixels[i]
                    val color = PsdAdjustment.blendColor(original, filtered, mode)
                    val amount = (opacity * Color.alpha(filtered) / 100).roundToInt()
                    pixels[i] = ColorUtils.compositeColors(
                        ColorUtils.setAlphaComponent(color, amount), original
                    )
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        if (!expand || output == null && left == 0f && top == 0f && w == width && h == height) return bitmap
        val result = createBitmap(width, height)
        val canvas = Canvas(result)
        if (output != null && registerWave) {
            // Register the generated wave to the recorded extent of the filtered layer.
            val area = pixels.alphaBounds(w, h)
            if (!area.isEmpty) {
                canvas.drawBitmap(
                    bitmap,
                    area,
                    Rect(0, 0, width, height),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
            }
        } else canvas.drawBitmap(bitmap, -left, -top, null)
        bitmap.recycle()
        return result
    }

    // Windows Pth records store a UTF-16 filename. Only match it against embedded assets.
    private fun PsdDescriptor.mapName(): String? {
        val path = bytes("DspF") ?: return null
        if (path.size < 14 || ByteBuffer.wrap(path).int != 0x74787475) return null
        return String(path, 12, path.size - 12, Charsets.UTF_16LE).trimEnd('\u0000')
            .substringAfterLast('\\').substringAfterLast('/').takeIf { it.isNotBlank() }
    }

    private fun decodeSource(
        input: RandomAccessFile,
        document: PsdReader,
        options: Options,
        width: Int,
        height: Int
    ): Bitmap? {
        if (size < 4) return null
        input.seek(offset)
        return if (input.readInt() == 0x38425053) {
            document.embedded(offset, size)
                .decode(options.copy(size = Size(width, height), scale = Scale.FIT))
        } else {
            input.seek(offset)
            if (size > 64L * 1024 * 1024) return null
            val bytes = ByteArray(size.toInt()).also(input::readFully)
            val config = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inSampleSize = 1
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, config)
            if (config.outWidth <= 0 || config.outHeight <= 0) return null
            while (config.outWidth.toLong() * config.outHeight / config.inSampleSize /
                config.inSampleSize > 8_388_608
            ) config.inSampleSize *= 2
            config.inJustDecodeBounds = false
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, config)
        }
    }

    private fun PsdDescriptor.filterKey(): String {
        val id = number("filterID").toInt()
        return ByteArray(4) { (id ushr (24 - it * 8)).toByte() }.decodeToString()
    }

    private fun filter(
        pixels: IntArray,
        w: Int,
        h: Int,
        effect: PsdDescriptor,
        scale: Double,
        savedInput: Boolean
    ) {
        val id = effect.number("filterID").toInt()
        val key = effect.filterKey()
        val params = effect.child("Fltr")
        val radius = ((params?.number("Rds ", 1.0) ?: 1.0) * scale).coerceIn(0.0, 512.0)
        when {
            params?.classId == "blurbTransform" -> {
                PsdWarp(pixels, w, h, scale).tiltShift(params)
                return
            }

            params != null && (key in PsdWarp.keys ||
                    key == "RdlB" && params.text("BlrM") == "Zm  ") -> {
                PsdWarp(pixels, w, h, scale).apply(key, params)
                return
            }

            key in PsdFilter.keys || id == 633 || id == 701 || id == 702 ||
                    params?.classId == "surfaceBlur" -> {
                PsdFilter(pixels, w, h, scale, effect).apply(key, id)
                return
            }

            params?.classId == "Adobe Camera Raw Filter" -> {
                params.cameraRaw(pixels, w, h, scale)
                return
            }
        }
        val adjustment = PsdAdjustment.smartFilter(key, params ?: effect)
        if (adjustment != null) {
            for (i in pixels.indices) {
                pixels[i] = ColorUtils.setAlphaComponent(
                    adjustment.color(pixels[i]), Color.alpha(pixels[i])
                )
            }
            return
        }
        when (key) {
            "Avrg", "Msc " -> {
                val block = if (key == "Avrg") maxOf(w, h)
                else ((params?.number("ClSz") ?: 1.0) * scale).roundToInt().coerceIn(1, maxOf(w, h))
                for (y in 0 until h step block) {
                    if (Thread.interrupted()) throw InterruptedException()
                    for (x in 0 until w step block) {
                        var red = 0L
                        var green = 0L
                        var blue = 0L
                        var alpha = 0L
                        val bottom = minOf(h, y + block)
                        val end = minOf(w, x + block)
                        for (v in y until bottom) for (u in x until end) {
                            val color = pixels[v * w + u]
                            val a = if (key == "Avrg" && savedInput) 1 else Color.alpha(color)
                            alpha += a
                            red += Color.red(color) * a
                            green += Color.green(color) * a
                            blue += Color.blue(color) * a
                        }
                        if (alpha == 0L) continue
                        val rgb = Color.rgb(
                            ((red + alpha / 2) / alpha).toInt(),
                            ((green + alpha / 2) / alpha).toInt(),
                            ((blue + alpha / 2) / alpha).toInt()
                        )
                        for (v in y until bottom) for (u in x until end) {
                            val i = v * w + u
                            val a = if (key == "Avrg") Color.alpha(pixels[i])
                            else (alpha / ((end - x) * (bottom - y))).toInt()
                            pixels[i] = ColorUtils.setAlphaComponent(rgb, a)
                        }
                    }
                }
            }

            "Ofst" -> {
                val dx = ((params?.number("Hrzn") ?: 0.0) * scale).roundToInt()
                val dy = ((params?.number("Vrtc") ?: 0.0) * scale).roundToInt()
                val copy = pixels.copyOf()
                val fill = params?.text("Fl  ")
                for (i in pixels.indices) {
                    val x = i % w - dx
                    val y = i / w - dy
                    pixels[i] = when (fill) {
                        "Bckg" -> if (x in 0 until w && y in 0 until h) copy[y * w + x] else 0
                        "Rpt " -> copy[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)]
                        else -> copy[y.mod(h) * w + x.mod(w)]
                    }
                }
            }

            "Slrz" -> {
                val solarize = PsdAdjustment.map { minOf(it, 255 - it).toDouble() }
                for (i in pixels.indices) {
                    pixels[i] = ColorUtils.setAlphaComponent(
                        solarize.color(pixels[i]),
                        Color.alpha(pixels[i])
                    )
                }
            }

            else -> {
                val box = id == 697 || params?.classId == "boxblur"
                val sharpen = key == "UnsM" || id == 698 || params?.classId == "smartSharpen"
                val highPass = key == "HghP"
                val motionSharpen = sharpen && params?.text("blur") == "MtnB"
                val straight = box || highPass || sharpen || key == "Mnm " || key == "Mxm "
                if (straight) pixels.extendColors(w, h)
                val length = if (motionSharpen) radius else (params?.number("Dstn") ?: 0.0) * scale
                val distance = length.roundToInt().coerceIn(1, 64)
                val angle = (params?.number("Angl") ?: 0.0) * PI / 180
                val smart = params?.takeIf { it.classId == "smartSharpen" }
                val accurate = smart?.flag("moreAccurate") == true
                val modern = smart?.flag("useLegacy", true) == false
                val gain = when {
                    accurate -> 1.8
                    modern -> 0.9
                    else -> 1.0
                }
                val amount = (params?.number("Amnt") ?: 100.0) / 100 * gain
                // Approximate the wider subpixel kernel and the tighter detail pass.
                val sigma = when {
                    smart == null || motionSharpen -> radius
                    radius in 0.0..1.0 -> radius * (1.5 - radius * 0.5)
                    accurate -> radius * 0.95
                    modern -> radius * 0.9
                    else -> radius
                }
                val fade = smart?.sharpenFade(pixels, w, h, scale)
                val threshold = params?.number("Thsh")?.toInt() ?: 0
                val alpha = ByteArray(pixels.size) { Color.alpha(pixels[it]).toByte() }
                val filteredAlpha = alpha.copyOf()
                for (shift in 24 downTo 0 step 8) {
                    if (Thread.interrupted()) throw InterruptedException()
                    if (shift == 24 && highPass) continue
                    val channel = if (shift == 24) filteredAlpha else ByteArray(pixels.size) {
                        val value = pixels[it] ushr shift and 255
                        if (straight) value.toByte()
                        else ((value * (alpha[it].toInt() and 255) + 127) / 255).toByte()
                    }
                    when {
                        box -> channel.blur(w, h, radius.roundToInt(), 1, clampEdges = true)
                        !motionSharpen && (sharpen || highPass || key == "GsnB") ->
                            channel.gaussian(w, h, sigma)
                        key == "Mnm " || key == "Mxm " -> {
                            val maximum = (key == "Mxm ") != (shift == 24)
                            if (params?.text("preserveShape") == "Rndn") {
                                channel.roundExtrema(w, h, radius, maximum)
                            } else channel.extrema(w, h, radius.roundToInt(), maximum)
                        }

                        key == "MtnB" || motionSharpen -> channel.motionBlur(
                            w, h, distance, angle, motionSharpen
                        )

                        else -> return
                    }
                    for (i in pixels.indices) {
                        val a = filteredAlpha[i].toInt() and 255
                        val value = channel[i].toInt() and 255
                        val original = pixels[i] ushr shift and 255
                        val blurred = if (straight || shift == 24) value
                        else (value * 255 + a / 2) / maxOf(1, a)
                        val diff = original - blurred
                        var result = when {
                            highPass -> 128 + diff
                            sharpen -> {
                                val detail = (abs(diff) * amount).toInt() - threshold
                                original + maxOf(0, detail) * diff.compareTo(0)
                            }
                            else -> blurred
                        }.coerceIn(0, 255)
                        if (fade != null && shift != 24) {
                            result += ((original - result) * fade[i]).roundToInt()
                        }
                        pixels[i] = (pixels[i] and (255 shl shift).inv()) or (result shl shift)
                    }
                }
            }
        }
    }

    private fun PsdDescriptor.sharpenFade(
        pixels: IntArray,
        w: Int,
        h: Int,
        scale: Double
    ): FloatArray? {
        val shadows = child("sdwM")?.takeIf { it.number("Amnt") > 0 }
        val highlights = child("hglM")?.takeIf { it.number("Amnt") > 0 }
        if (shadows == null && highlights == null) return null
        val fade = FloatArray(pixels.size)
        fun apply(range: PsdDescriptor, shadow: Boolean) {
            val amount = range.number("Amnt").coerceIn(0.0, 100.0) / 50
            val width = range.number("Wdth", 50.0).coerceIn(1.0, 100.0) / 50
            val luma = ByteArray(pixels.size) { gray(pixels[it]).toByte() }
            val radius = (range.number("Rds ") * scale - 1).coerceIn(0.0, 512.0)
            luma.gaussian(w, h, radius)
            for (i in pixels.indices) {
                val value = (luma[i].toInt() and 255) / 255.0
                val weight = (1 - (if (shadow) value else 1 - value) / width).coerceAtLeast(0.0)
                fade[i] = (fade[i] + amount * weight * weight).toFloat().coerceAtMost(1f)
            }
        }
        shadows?.let { apply(it, true) }
        highlights?.let { apply(it, false) }
        return fade
    }

    private fun ByteArray.motionBlur(
        w: Int,
        h: Int,
        distance: Int,
        angle: Double,
        sharpen: Boolean
    ) {
        val src = copyOf()
        val center = if (sharpen) (distance / 2).toDouble() else distance / 2.0
        val dx = DoubleArray(distance + 1) { cos(angle) * (it - center) }
        val dy = DoubleArray(distance + 1) { -sin(angle) * (it - center) }
        fun sample(x: Int, y: Int) =
            src[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)].toInt() and 255
        for (y in 0 until h) {
            if (Thread.interrupted()) throw InterruptedException()
            for (x in 0 until w) {
                var sum = 0.0
                for (i in dx.indices) {
                    val u = floor(dx[i]).toInt()
                    val v = floor(dy[i]).toInt()
                    val fx = dx[i] - u
                    val fy = dy[i] - v
                    val a = sample(x + u, y + v) * (1 - fx) +
                            sample(x + u + 1, y + v) * fx
                    val b = sample(x + u, y + v + 1) * (1 - fx) +
                            sample(x + u + 1, y + v + 1) * fx
                    sum += a * (1 - fy) + b * fy
                }
                this[y * w + x] = (sum / dx.size).roundToInt().toByte()
            }
        }
    }

    private fun ByteArray.gaussian(w: Int, h: Int, radius: Double) {
        if (radius <= 0.0) return
        if (radius > 12) {
            blur(w, h, (radius - 0.5).roundToInt(), 3, clampEdges = true)
            return
        }
        val size = (radius * 3).roundToInt().coerceAtLeast(1)
        val kernel = DoubleArray(size * 2 + 1) {
            val x = (it - size) / radius
            exp(-0.5 * x * x)
        }
        val total = kernel.sum()
        val tmp = ByteArray(this.size)
        fun pass(src: ByteArray, dst: ByteArray, lines: Int, length: Int, step: Int) {
            for (line in 0 until lines) {
                if (Thread.interrupted()) throw InterruptedException()
                val start = if (step == 1) line * length else line
                for (i in 0 until length) {
                    var sum = 0.0
                    for (j in kernel.indices) {
                        val index = start + (i + j - size).coerceIn(0, length - 1) * step
                        sum += kernel[j] * (src[index].toInt() and 255)
                    }
                    dst[start + i * step] = (sum / total).roundToInt().toByte()
                }
            }
        }
        pass(this, tmp, h, w, 1)
        pass(tmp, this, w, h, w)
    }

    // A disk is a union of centred rectangles. Bound the number of passes for large radii.
    private fun ByteArray.roundExtrema(w: Int, h: Int, radius: Double, maximum: Boolean) {
        val original = copyOf()
        val tmp = ByteArray(size)
        val steps = radius.roundToInt().coerceIn(1, 12)
        val squared = radius * (radius + 0.5)
        for (step in 0..steps) {
            val y = (radius * step / steps).roundToInt()
            val x = sqrt((squared - y * y).coerceAtLeast(0.0)).toInt()
            if (step < steps) {
                val next = (radius * (step + 1) / steps).roundToInt()
                if (x * x + next * next <= squared) continue
            }
            original.copyInto(tmp)
            tmp.extrema(w, h, x, maximum, y)
            for (i in indices) {
                val a = this[i].toInt() and 255
                val b = tmp[i].toInt() and 255
                if (if (maximum) b > a else b < a) this[i] = tmp[i]
            }
        }
    }

    // Sliding extrema keep minimum and maximum filters linear in the image area.
    private fun ByteArray.extrema(
        w: Int,
        h: Int,
        horizontal: Int,
        maximum: Boolean,
        vertical: Int = horizontal
    ) {
        val queue = IntArray(maxOf(w, h))
        val copy = ByteArray(queue.size)
        fun pass(count: Int, length: Int, step: Int, radius: Int) {
            if (radius == 0) return
            for (line in 0 until count) {
                if (Thread.interrupted()) throw InterruptedException()
                val start = if (step == 1) line * length else line
                for (x in 0 until length) copy[x] = this[start + x * step]
                var first = 0
                var last = 0
                var next = 0
                for (x in 0 until length) {
                    while (first < last && queue[first] < x - radius) first++
                    while (next < length && next <= x + radius) {
                        val value = copy[next].toInt() and 255
                        while (last > first) {
                            val tail = copy[queue[last - 1]].toInt() and 255
                            if (if (maximum) tail > value else tail < value) break
                            last--
                        }
                        queue[last++] = next++
                    }
                    this[start + x * step] = copy[queue[first]]
                }
            }
        }
        pass(h, w, 1, horizontal)
        pass(w, h, w, vertical)
    }

    companion object {
        private val sampledFilters = setOf("Tls ", "Mztn", "Rple", "Wave", "Dspl")

        fun read(input: RandomAccessFile, end: Long, objects: MutableMap<String, PsdSmartObject>) {
            while (input.filePointer + 8 <= end) {
                if (Thread.interrupted()) throw InterruptedException()
                val size = input.readLong()
                val start = input.filePointer
                if (size !in 8..end - start) return
                val bytes = ByteArray(minOf(size, 65536).toInt()).also(input::readFully)
                val data = ByteBuffer.wrap(bytes)
                val kind = data.int
                if (kind == 0x6c694644 || kind == 0x6c694645 || kind == 0x6c694641) {
                    try {
                        val version = data.int
                        val id =
                            ByteArray(data.get().toInt() and 255).also(data::get).decodeToString()
                        val count = data.int
                        require(count in 0..data.remaining() / 2)
                        val name = String(bytes, data.position(), count * 2, Charsets.UTF_16BE)
                            .trimEnd('\u0000')
                        data.position(data.position() + count * 2)
                        val type = ByteArray(4).also(data::get).decodeToString()
                        data.int // Creator
                        val length = data.long
                        val linked = kind != 0x6c694644
                        var source: PsdSmartObject? = null

                        // An open descriptor can carry the file itself. Keep the range even
                        // when the payload extends beyond our small header buffer.
                        fun descriptor(): Boolean {
                            val parsed = PsdDescriptor.read(data) { offset, count ->
                                if (source == null && count in 4..size - offset) {
                                    source = PsdSmartObject(
                                        start + offset, count.toLong(), name, type, linked
                                    )
                                }
                            }
                            return parsed != null
                        }

                        val open = data.get().toInt() == 0 || descriptor()
                        if (open && source == null && kind == 0x6c694645) {
                            // liFE can include a local copy. Never follow the external path or URL.
                            require(version in 2..8)
                            if (descriptor()) {
                                if (version > 3) data.position(data.position() + 16)
                                data.long // External file size, distinct from the cached payload length.
                            } else require(source != null)
                        }
                        if (source == null && open && kind != 0x6c694641 &&
                            length in 4..size - data.position()
                        ) {
                            source = PsdSmartObject(
                                start + data.position(), length, name, type, linked
                            )
                        }
                        if (source == null && linked) {
                            source = PsdSmartObject(0, 0, name, type, true)
                        }
                        source?.let {
                            if (id !in objects || !linked || objects[id]?.size == 0L) objects[id] =
                                it
                        }
                    } catch (_: BufferUnderflowException) {
                        // Ignore an incomplete link while keeping other embedded objects available.
                    } catch (_: IllegalArgumentException) {
                        // Invalid name or descriptor length.
                    }
                }
                input.seek(start + size + (4 - size % 4) % 4)
            }
        }
    }
}