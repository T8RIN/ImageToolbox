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
import kotlin.math.roundToInt
import kotlin.math.sin

// The linked data belongs to the document. Never resolve external paths from a PSD.
internal class PsdSmartObject(private val offset: Long, private val size: Int) {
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
        input.seek(offset)
        val source = if (input.readInt() == 0x38425053) {
            document.embedded(offset, size)
                .decode(options.copy(size = Size(width, height), scale = Scale.FIT))
        } else {
            input.seek(offset)
            val bytes = ByteArray(size).also(input::readFully)
            val config = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inSampleSize = 1
            }
            BitmapFactory.decodeByteArray(bytes, 0, size, config)
            if (config.outWidth <= 0 || config.outHeight <= 0) return null
            while (config.outWidth.toLong() * config.outHeight / config.inSampleSize /
                config.inSampleSize > 8_388_608
            ) config.inSampleSize *= 2
            config.inJustDecodeBounds = false
            BitmapFactory.decodeByteArray(bytes, 0, size, config)
        } ?: return null
        val x = source.width.toFloat()
        val y = source.height.toFloat()
        val corners = floatArrayOf(0f, 0f, x, 0f, x, y, 0f, y)
        val destination = FloatArray(8) {
            val origin = if (it % 2 == 0) bounds.left else bounds.top
            ((transform[it] - origin) * scale).toFloat()
        }
        val effects = descriptor.child("filterFX")
        val filters = if (effects?.flag("enab", true) == true) {
            effects.list("filterFXList").filter { it.flag("enab", true) }.asReversed()
        } else emptyList()
        val offset = filters.singleOrNull()?.takeIf {
            it.number("filterID").toInt() == 0x4f667374 && it.child("Fltr")?.text("Fl  ") == "Bckg"
        }?.child("Fltr")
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
        // Distortions use document coordinates and can pull pixels from outside the result bounds.
        val canvasWidth = (document.width * scale).roundToInt().coerceAtLeast(1)
        val canvasHeight = (document.height * scale).roundToInt().coerceAtLeast(1)
        val expand = canvasWidth.toLong() * canvasHeight <= 8_388_608 && filters.any {
            val key = it.filterKey()
            key in PsdWarp.keys || key == "ClrH"
        }
        val w = if (expand) canvasWidth else width
        val h = if (expand) canvasHeight else height
        val left = if (expand) (bounds.left * scale).toFloat() else 0f
        val top = if (expand) (bounds.top * scale).toFloat() else 0f
        val bitmap = createBitmap(w, h)
        Canvas(bitmap).apply {
            translate(left, top)
            drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        source.recycle()
        if (filters.isEmpty() || offset != null) return bitmap
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        for (effect in filters) {
            val blend = effect.child("blendOptions")
            val opacity = (blend?.number("Opct", 100.0) ?: 100.0).coerceIn(0.0, 100.0)
            if (opacity == 0.0) continue
            val before = if (opacity < 100) pixels.copyOf() else null
            filter(pixels, w, h, effect, scale)
            if (before != null) {
                for (i in pixels.indices) {
                    pixels[i] = ColorUtils.blendARGB(before[i], pixels[i], opacity.toFloat() / 100)
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        if (!expand) return bitmap
        val result = createBitmap(width, height)
        Canvas(result).drawBitmap(bitmap, -left, -top, null)
        bitmap.recycle()
        return result
    }

    private fun PsdDescriptor.filterKey(): String {
        val id = number("filterID").toInt()
        return ByteArray(4) { (id ushr (24 - it * 8)).toByte() }.decodeToString()
    }

    private fun filter(pixels: IntArray, w: Int, h: Int, effect: PsdDescriptor, scale: Double) {
        val id = effect.number("filterID").toInt()
        val key = effect.filterKey()
        val params = effect.child("Fltr")
        val radius = ((params?.number("Rds ", 1.0) ?: 1.0) * scale).coerceIn(0.0, 512.0)
        when {
            key in PsdWarp.keys && params != null -> {
                PsdWarp(pixels, w, h, scale).apply(key, params)
                return
            }

            key in PsdFilter.keys || id == 633 || id == 701 || id == 702 -> {
                PsdFilter(pixels, w, h, scale, effect).apply(key, id)
                return
            }

            params?.classId == "Adobe Camera Raw Filter" -> {
                params.cameraRaw(pixels, w, h, scale)
                return
            }
        }
        when (key) {
            "Crvs" -> {
                val tables = Array(4) { IntArray(256) { it } }
                for (item in params?.list("Adjs").orEmpty()) {
                    val channel = when (item.reference("Chnl")) {
                        "Cmps" -> 0
                        "Rd  " -> 1
                        "Grn " -> 2
                        "Bl  " -> 3
                        else -> continue
                    }
                    val points = item.list("Crv ").map {
                        it.number("Hrzn").roundToInt() to it.number("Vrtc").roundToInt()
                    }
                    if (points.size in 2..256) tables[channel] = PsdAdjustment.curve(points)
                }
                val curves = PsdAdjustment.curves(tables)
                for (i in pixels.indices) pixels[i] = ColorUtils.setAlphaComponent(
                    curves.color(pixels[i]), Color.alpha(pixels[i])
                )
            }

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
                            val a = Color.alpha(color)
                            alpha += a
                            red += Color.red(color) * a
                            green += Color.green(color) * a
                            blue += Color.blue(color) * a
                        }
                        if (alpha == 0L) continue
                        val rgb = Color.rgb(
                            (red / alpha).toInt(),
                            (green / alpha).toInt(),
                            (blue / alpha).toInt()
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
                for (i in pixels.indices) pixels[i] =
                    copy[(i / w - dy).mod(h) * w + (i % w - dx).mod(w)]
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
                val box = id == 697
                val sharpen = key == "UnsM" || key == "Shrp" || key == "ShrM" ||
                        key == "ShrE" || id == 698
                val highPass = key == "HghP"
                val distance =
                    ((params?.number("Dstn") ?: 0.0) * scale).roundToInt().coerceIn(1, 64)
                val angle = (params?.number("Angl") ?: 0.0) * PI / 180
                val amount = when (key) {
                    "ShrM" -> 2.0
                    "UnsM" -> (params?.number("Amnt") ?: 100.0) / 100
                    else -> if (id == 698) (params?.number("Amnt") ?: 100.0) / 100 else 1.0
                }
                val threshold = if (key == "ShrE") 12 else params?.number("Thsh")?.toInt() ?: 0
                val alpha = ByteArray(pixels.size) { Color.alpha(pixels[it]).toByte() }
                val filteredAlpha = alpha.copyOf()
                for (shift in 24 downTo 0 step 8) {
                    if (Thread.interrupted()) throw InterruptedException()
                    val channel = if (shift == 24) filteredAlpha else ByteArray(pixels.size) {
                        (((pixels[it] ushr shift and 255) * (alpha[it].toInt() and 255) + 127) / 255).toByte()
                    }
                    when {
                        box -> channel.blur(w, h, radius.roundToInt(), 1)
                        sharpen || highPass || key == "GsnB" -> channel.blur(
                            w,
                            h,
                            radius.roundToInt(),
                            3
                        )

                        key == "Blr " || key == "BlrM" -> channel.blur(
                            w,
                            h,
                            1,
                            if (key == "Blr ") 1 else 3
                        )

                        key == "Mnm " || key == "Mxm " -> {
                            val maximum = (key == "Mxm ") != (shift == 24)
                            channel.extrema(w, h, radius.roundToInt(), maximum)
                        }

                        key == "MtnB" -> {
                            val src = channel.copyOf()
                            val offsets = List(distance + 1) {
                                val t = it - distance / 2.0
                                (cos(angle) * t).roundToInt() to (-sin(angle) * t).roundToInt()
                            }
                            for (y in 0 until h) {
                                if (Thread.interrupted()) throw InterruptedException()
                                for (x in 0 until w) {
                                    var sum = 0
                                    for ([dx, dy] in offsets) {
                                        if (x + dx in 0 until w && y + dy in 0 until h) {
                                            sum += src[(y + dy) * w + x + dx].toInt() and 255
                                        }
                                    }
                                    channel[y * w + x] = (sum / offsets.size).toByte()
                                }
                            }
                        }

                        else -> return
                    }
                    if (shift == 24 && (sharpen || highPass)) continue
                    for (i in pixels.indices) {
                        val a = filteredAlpha[i].toInt() and 255
                        val value = channel[i].toInt() and 255
                        val original = pixels[i] ushr shift and 255
                        val blurred = if (shift == 24) value else value * 255 / maxOf(1, a)
                        val diff = original - blurred
                        val result = when {
                            highPass -> 128 + diff
                            sharpen && abs(diff) < threshold -> original
                            sharpen -> original + (amount * diff).roundToInt()
                            else -> blurred
                        }
                        pixels[i] = (pixels[i] and (255 shl shift).inv()) or (result.coerceIn(
                            0,
                            255
                        ) shl shift)
                    }
                }
            }
        }
    }

    // Sliding extrema keep minimum and maximum filters linear in the image area.
    private fun ByteArray.extrema(w: Int, h: Int, radius: Int, maximum: Boolean) {
        val queue = IntArray(maxOf(w, h))
        val copy = ByteArray(queue.size)
        fun pass(count: Int, length: Int, step: Int) {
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
        pass(h, w, 1)
        pass(w, h, w)
    }

    companion object {
        fun read(input: RandomAccessFile, end: Long, objects: MutableMap<String, PsdSmartObject>) {
            while (input.filePointer + 8 <= end) {
                if (Thread.interrupted()) throw InterruptedException()
                val size = input.readLong()
                val start = input.filePointer
                if (size !in 8..end - start) return
                val bytes = ByteArray(minOf(size, 65536).toInt()).also(input::readFully)
                val data = ByteBuffer.wrap(bytes)
                if (data.int == 0x6c694644) {
                    try {
                        data.int
                        val id =
                            ByteArray(data.get().toInt() and 255).also(data::get).decodeToString()
                        val count = data.int
                        require(count in 0..data.remaining() / 2)
                        data.position(data.position() + count * 2 + 8)
                        val length = data.long
                        val descriptor = data.get().toInt() != 0
                        if ((!descriptor || PsdDescriptor.read(data) != null) &&
                            length in 4..minOf(size - data.position(), 64L * 1024 * 1024)
                        ) objects[id] = PsdSmartObject(start + data.position(), length.toInt())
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