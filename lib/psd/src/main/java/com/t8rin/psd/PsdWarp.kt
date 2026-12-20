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
import android.graphics.Color
import android.graphics.Rect
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal class PsdWarp(
    private val pixels: IntArray,
    private val w: Int,
    private val h: Int,
    private val scale: Double
) {
    private val source = pixels.copyOf()
    private var wrap = false

    fun apply(key: String, params: PsdDescriptor) {
        wrap = params.text("UndA") == "WrpA"
        val amount = params.number("Amnt").coerceIn(-999.0, 999.0) / 100
        val angle = -params.number("Angl").coerceIn(-9999.0, 9999.0) * PI / 180
        val ridges = params.number("NmbR")
        val mode = params.text("SphM")
        val style = params.text("ZZTy")
        val rectangular = params.text("Cnvr") == "RctP"
        val cx = w / 2.0
        val cy = h / 2.0
        // The radial filters evaluate the distortion in discrete radius steps.
        val steps = maxOf(w, h) * if (key == "ZgZg") 4.0 else 2.0
        when (key) {
            "LqFy" -> params.bytes("LqMe")?.let { liquify(ByteBuffer.wrap(it)) }
            "Wave" -> wave(params)
            "RdlB" -> zoom(params)
            "Shr " -> {
                val points = params.list("ShrP").sortedBy { it.number("Vrtc") }
                    .distinctBy { it.number("Vrtc") }
                if (points.size < 2) return
                val shifts = PsdAdjustment.spline(
                    points.map { it.number("Vrtc") },
                    points.map { it.number("Hrzn") * h / 128 },
                    h + 1,
                    128.0 / h
                )
                // Shear evaluates the curve at the lower edge of each scanline.
                remap { x, y -> sample(x - shifts[y.toInt() + 1], y) }
            }

            "Rple" -> {
                val size = scale * when (params.text("RplS")) {
                    "Sml " -> 5
                    "Lrg " -> 50
                    else -> 15
                }
                val amplitude = amount * size / 24
                remap { x, y ->
                    sample(
                        x + amplitude * cos(2 * PI * y / size) * cos(PI * x / size),
                        y + amplitude * cos(2 * PI * x / size) * cos(PI * y / size)
                    )
                }
            }

            else -> remap { x, y ->
                val rx = if (key == "Sphr") maxOf(1.0, cx - 1) else cx
                val ry = if (key == "Sphr") maxOf(1.0, cy - 1) else cy
                val u = (x - 0.5 - cx) / rx
                val v = (y - 0.5 - cy) / ry
                val r = when {
                    key == "Sphr" && mode == "HrzO" -> abs(u)
                    key == "Sphr" && mode == "VrtO" -> abs(v)
                    else -> hypot(u, v)
                }
                when {
                    key == "Plr " && rectangular -> sample(
                        (0.75 - atan2(v, u) / (2 * PI)).mod(1.0) * w + 0.5, r * h + 0.5
                    )

                    key == "Plr " -> sample(
                        cx + 0.5 - sin((x + 0.5) * 2 * PI / w) * cx * (y - 0.5) / h,
                        cy + 0.5 - cos((x + 0.5) * 2 * PI / w) * (y - 0.5) / 2
                    )

                    r >= 1 || r == 0.0 -> source[y.toInt() * w + x.toInt()]
                    key == "Sphr" -> {
                        val d = floor(r * steps) / steps
                        val radius = if (amount > 0) asin(d) * 2 / PI else sin(d * PI / 2)
                        val factor = if (d == 0.0) 1.0 else 1 + abs(amount) * (radius / d - 1)
                        sample(
                            if (mode == "VrtO") x else cx + 0.5 + u * rx * factor,
                            if (mode == "HrzO") y else cy + 0.5 + v * ry * factor
                        )
                    }

                    key == "Pnch" -> {
                        val factor = 1 + 0.78125 * amount * (1 - r * r) * (1 - r * r)
                        sample(cx + 0.5 + u * rx * factor, cy + 0.5 + v * ry * factor)
                    }

                    else -> {
                        val d = floor(r * steps) / steps
                        val strength = (1 - d) * (1 - cos(2 * PI * ridges * d))
                        if (key == "ZgZg" && style != "ArnC") {
                            val offset = amount * 100 * scale * strength / maxOf(cx, cy)
                            sample(x + offset * cx, y + offset * cy)
                        } else {
                            val phase = if (key == "Twrl") angle * (1 - d) * (1 - d)
                            else -amount * 100 * PI / 180 * strength
                            val c = cos(phase)
                            val s = sin(phase)
                            sample(cx + 0.5 + cx * (u * c - v * s), cy + 0.5 + cy * (v * c + u * s))
                        }
                    }
                }
            }
        }
    }

    private fun zoom(params: PsdDescriptor) {
        val cx = w / 2.0
        val cy = h / 2.0
        val count = when (params.text("BlrQ")) {
            "Drft" -> 8
            "Bst " -> 32
            else -> 16
        }
        val span = params.number("Amnt").coerceIn(0.0, 100.0) / 400
        val offsets = DoubleArray(count) { ((2.0 * it + 1) / count - 1) * span }
        remap { x, y ->
            average(count) {
                val offset = offsets[it]
                sample(x + (x - cx) * offset, y + (y - cy) * offset)
            }
        }
    }

    fun tiltShift(params: PsdDescriptor) {
        val widget = params.list("blurbWidgetList").firstOrNull {
            it.number("blurbWidgetType") == 3.0 && it.flag("blurbWidgetEffectEnabled", true)
        } ?: return

        fun point(key: String) = widget.number("blurbTiltShift$key") * scale
        val x1 = point("InnerPoint1X")
        val y1 = point("InnerPoint1Y")
        val dx = point("InnerPoint2X") - x1
        val dy = point("InnerPoint2Y") - y1
        val length = hypot(dx, dy)
        if (length <= 0.0) return
        fun distance(x: Double, y: Double) = ((x - x1) * dx + (y - y1) * dy) / length
        val start = -distance(point("OuterPoint1X"), point("OuterPoint1Y"))
        val end = distance(point("OuterPoint2X"), point("OuterPoint2Y")) - length
        val radius = point("BlurAmount").coerceIn(0.0, 512.0)
        if (radius == 0.0 || start <= 0 || end <= 0) return
        val distortion = widget.number("blurbTiltShiftDistortion").coerceIn(-100.0, 100.0) / 100
        val symmetric = widget.flag("blurbTiltShiftSymmetricDistortion")
        val focus = widget.number("blurbWidgetFade", 100.0).coerceIn(0.0, 100.0) / 100

        // Sample an aperture disk in a spiral so the cost is bounded even at full blur.
        val count = if (params.flag("blurbHighQuality")) 256 else 128
        val angle = PI * (3 - sqrt(5.0))
        val u = DoubleArray(count) { sqrt((it + 0.5) / count) * cos(it * angle) }
        val v = DoubleArray(count) { sqrt((it + 0.5) / count) * sin(it * angle) }
        remap { x, y ->
            val d = distance(x, y)
            val t = maxOf(-d / start, (d - length) / end).coerceIn(0.0, 1.0)
            val size = radius * (1 - focus + focus * t * t * (3 - 2 * t))
            val stretch = if (symmetric || d > length) distortion * 0.8 else 0.0
            if (size < 0.5) source[y.toInt() * w + x.toInt()]
            else average(count) {
                val a = size * u[it] * (1 + minOf(0.0, stretch))
                val b = size * v[it] * (1 + stretch)
                val i = (x + (a * dy + b * dx) / length).toInt().coerceIn(0, w - 1)
                val j = (y + (b * dy - a * dx) / length).toInt().coerceIn(0, h - 1)
                source[j * w + i]
            }
        }
    }

    private inline fun average(count: Int, color: (Int) -> Int): Int {
        var alpha = 0
        var red = 0
        var green = 0
        var blue = 0
        repeat(count) {
            val pixel = color(it)
            val a = Color.alpha(pixel)
            alpha += a
            red += a * Color.red(pixel)
            green += a * Color.green(pixel)
            blue += a * Color.blue(pixel)
        }
        return if (alpha == 0) 0 else Color.argb(
            (alpha + count / 2) / count,
            (red + alpha / 2) / alpha,
            (green + alpha / 2) / alpha,
            (blue + alpha / 2) / alpha
        )
    }

    fun displace(params: PsdDescriptor, map: Bitmap) {
        wrap = params.text("UndA") == "WrpA"
        val tile = params.text("DspM") == "Tile"
        val horizontal = params.number("HrzS") * scale / 100
        val vertical = params.number("VrtS") * scale / 100
        val row = IntArray(map.width)
        var previous = -1
        remap { x, y ->
            val u = if (tile) x.toInt() % map.width else (x * map.width / w).toInt()
            val v = if (tile) y.toInt() % map.height else (y * map.height / h).toInt()
            if (v != previous) {
                map.getPixels(row, 0, row.size, 0, v, row.size, 1)
                previous = v
            }
            val color = row[u]
            sample(
                x + (Color.red(color) - 128) * horizontal,
                y + (Color.green(color) - 128) * vertical
            )
        }
    }

    // If the external map is absent, four edge shifts constrain a planar grayscale ramp.
    // Reject clipped or inconsistent bounds instead of stretching the entire smart object.
    fun estimateDisplacement(params: PsdDescriptor, output: Rect) {
        if (params.text("DspM") != "StrF" || params.text("UndA") != "RptE") return
        val horizontal = params.number("HrzS") * scale / 100
        val vertical = params.number("VrtS") * scale / 100
        if (horizontal == 0.0 || vertical == 0.0) return
        if (output.left == 0 || output.top == 0 || output.right >= w || output.bottom >= h) return
        val area = source.alphaBounds(w, h)
        if (area.isEmpty || area == output) return
        val shifts = doubleArrayOf(
            (area.left - output.left) / horizontal,
            (area.right - output.right) / horizontal,
            (area.top - output.top) / vertical,
            (area.bottom - output.bottom) / vertical
        )
        if (shifts.any { abs(it) > 128 }) return
        // At saturation the edge only gives a lower bound. For two clipped axes,
        // allow a diagonal ramp to continue beyond the range of the map.
        fun saturated(i: Int): Boolean {
            val step = abs(if (i < 2) horizontal else vertical)
            return step * 127 >= 1 && (127 - abs(shifts[i])) * step < 1
        }
        if (saturated(0) != saturated(1) && saturated(2) != saturated(3)) {
            val i = if (saturated(0)) 0 else 1
            val j = if (saturated(2)) 2 else 3
            if (shifts[i] * shifts[j] > 0) {
                val extent = hypot(shifts[i], shifts[j])
                shifts[i] = if (shifts[i] < 0) -extent else extent
                shifts[j] = shifts[i]
            }
        }
        val [left, right, top, bottom] = shifts

        fun midpoint(start: Int, step: Int, length: Int): Double {
            var sum = 0.0
            var count = 0
            for (i in 0 until length) {
                if (Color.alpha(source[start + i * step]) == 0) continue
                sum += i + 0.5
                count++
            }
            return sum / count
        }

        val y1 = midpoint(area.left, w, h)
        val y2 = midpoint(area.right - 1, w, h)
        val x1 = midpoint(area.top * w, 1, w)
        val x2 = midpoint((area.bottom - 1) * w, 1, w)
        val dx = area.width() - 1.0
        val dy = area.height() - 1.0
        val determinant = dx * dy - (x2 - x1) * (y2 - y1)
        if (determinant < 1.0) return
        val ax = ((right - left) * dy - (bottom - top) * (y2 - y1)) / determinant
        val ay = ((bottom - top) * dx - (right - left) * (x2 - x1)) / determinant
        val offset = (left + right + top + bottom - ax * (area.left + area.right + x1 + x2) -
                ay * (area.top + area.bottom + y1 + y2)) / 4
        remap { x, y ->
            val shift = (ax * x + ay * y + offset).coerceIn(-128.0, 127.0)
            sample(x + shift * horizontal, y + shift * vertical)
        }
    }

    private fun wave(params: PsdDescriptor) {
        val random = PsdRandom(params.number("RndS").toInt())
        val count = params.number("NmbG").toInt().coerceIn(1, 999)
        val type = params.text("Wvtp")
        val shortest = params.number("WLMn", 1.0).coerceIn(1.0, 999.0)
        val longest = params.number("WLMx", shortest).coerceIn(shortest, 999.0)
        val min = params.number("AmMn").coerceIn(0.0, 999.0)
        val max = params.number("AmMx", min).coerceIn(min, 999.0)
        val dx = DoubleArray(h)
        val dy = DoubleArray(w)
        fun add(offsets: DoubleArray, frequency: Double, amplitude: Double, phase: Double) {
            for (i in offsets.indices) {
                val value = sin((i + 0.5) * frequency + phase)
                offsets[i] += amplitude * when (type) {
                    "WvTr" -> asin(value) * 2 / PI
                    "WvSq" -> if (value > 0) 1.0 else -1.0
                    else -> value
                }
            }
        }

        // A generator has one wavelength and amplitude, with separate phases for X and Y.
        val phases = DoubleArray(count) { random.next() * PI / 16384 }
        val amplitudes = DoubleArray(count) { min + (max - min) * random.next() / 32768 }
        val lengths = DoubleArray(count) { shortest + (longest - shortest) * random.next() / 32768 }
        for (i in 0 until count) {
            if (Thread.interrupted()) throw InterruptedException()
            val length = floor(lengths[i])
            val frequency = PI / (length * scale)
            val phase = random.next() * PI / 16384
            // A single generator has constant gain. Approximate the coupled phases of
            // a stack, limiting short waves before summing their displacements.
            val amplitude = if (count == 1) amplitudes[i] * 0.78125 * scale
            else amplitudes[i].coerceAtMost(
                maxOf(
                    min,
                    length / 2
                )
            ) * length / longest * 1.25 * scale
            add(dy, frequency, amplitude, if (count == 1) phases[i] else (phase + phases[i]) / 2)
            add(dx, frequency, amplitude, phase)
        }
        val horizontal = params.number("SclH", 100.0) / 100
        val vertical = params.number("SclV", 100.0) / 100
        remap { x, y -> sample(x + dx[y.toInt()] * horizontal, y + dy[x.toInt()] * vertical) }
    }

    // Version 4 uses a little-endian Mesh v2. Each row stores only [start, end) displacements.
    private fun liquify(data: ByteBuffer) {
        if (data.remaining() < 64 || data.int != 4) return
        data.order(ByteOrder.LITTLE_ENDIAN)
        if (data.int != 0x4c716679 || data.int != 0x4d657368 || data.int != 2) return
        val cols = data.int
        val rows = data.int
        if (cols <= 0 || rows <= 0 || cols.toLong() * rows > 2_097_152) return
        data.position(48)
        val top = data.int * scale
        val left = data.int * scale
        val dy = (data.int * scale - top) / rows
        val dx = (data.int * scale - left) / cols
        if (dx <= 0 || dy <= 0 || rows > data.remaining() / 8) return
        val mesh = FloatArray(cols * rows * 2)
        for (y in 0 until rows) {
            if (data.remaining() < 8) return
            val start = data.int
            val end = data.int
            if (start !in 0..cols || end !in start..cols || end - start > data.remaining() / 8) return
            for (i in 2 * (y * cols + start) until 2 * (y * cols + end)) {
                val value = data.float
                if (!value.isFinite()) return
                mesh[i] = value
            }
        }
        remap { x, y ->
            val u = ((x - left) / dx - 0.5).coerceIn(0.0, cols - 1.0)
            val v = ((y - top) / dy - 0.5).coerceIn(0.0, rows - 1.0)
            val a = 2 * (v.toInt() * cols + u.toInt())
            val b = if (u.toInt() == cols - 1) a else a + 2
            val stride = if (v.toInt() == rows - 1) 0 else cols * 2
            val fx = u - u.toInt()
            val fy = v - v.toInt()
            fun delta(i: Int) =
                (mesh[a + i] * (1 - fx) + mesh[b + i] * fx) * (1 - fy) +
                        (mesh[a + stride + i] * (1 - fx) + mesh[b + stride + i] * fx) * fy
            sample(x + delta(0) * dx, y + delta(1) * dy)
        }
    }

    private inline fun remap(color: (Double, Double) -> Int) {
        for (y in 0 until h) {
            if (Thread.interrupted()) throw InterruptedException()
            for (x in 0 until w) pixels[y * w + x] = color(x + 0.5, y + 0.5)
        }
    }

    // Interpolate premultiplied components to avoid dark fringes along transparent edges.
    private fun sample(x: Double, y: Double): Int {
        if (!x.isFinite() || !y.isFinite()) return 0
        val u = if (wrap) (x - 0.5).mod(w.toDouble()) else (x - 0.5).coerceIn(0.0, w - 1.0)
        val v = if (wrap) (y - 0.5).mod(h.toDouble()) else (y - 0.5).coerceIn(0.0, h - 1.0)
        val i = floor(u).toInt().coerceAtMost(w - 1)
        val j = floor(v).toInt().coerceAtMost(h - 1)
        val next = (i + 1) % w
        val row = (j + 1) % h
        val a = source[j * w + i]
        val b = source[j * w + next]
        val c = source[row * w + i]
        val d = source[row * w + next]
        val fx = u - i
        val fy = v - j
        val wa = Color.alpha(a) * (1 - fx) * (1 - fy)
        val wb = Color.alpha(b) * fx * (1 - fy)
        val wc = Color.alpha(c) * (1 - fx) * fy
        val wd = Color.alpha(d) * fx * fy
        val alpha = wa + wb + wc + wd
        if (alpha < 0.5) return 0
        fun channel(shift: Int) = (((a ushr shift and 255) * wa + (b ushr shift and 255) * wb +
                (c ushr shift and 255) * wc + (d ushr shift and 255) * wd) / alpha).roundToInt()
        return Color.argb(alpha.roundToInt(), channel(16), channel(8), channel(0))
    }

    companion object {
        val keys =
            setOf("LqFy", "Dspl", "Wave", "Shr ", "Rple", "Twrl", "ZgZg", "Sphr", "Pnch", "Plr ")
    }
}

internal fun IntArray.alphaBounds(width: Int, height: Int): Rect {
    val bounds = Rect(width, height, 0, 0)
    for (y in 0 until height) {
        if (Thread.interrupted()) throw InterruptedException()
        for (x in 0 until width) {
            if (Color.alpha(this[y * width + x]) == 0) continue
            bounds.left = minOf(bounds.left, x)
            bounds.top = minOf(bounds.top, y)
            bounds.right = maxOf(bounds.right, x + 1)
            bounds.bottom = maxOf(bounds.bottom, y + 1)
        }
    }
    return bounds
}