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

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Assign hidden RGB from the closest visible pixel without changing coverage.
// A horizontal pass followed by the lower envelope of squared distances is linear in area.
internal fun IntArray.extendColors(w: Int, h: Int, preferVertical: Boolean = true) {
    if (none { Color.alpha(it) == 0 }) return
    val nearest = IntArray(size)
    for (y in 0 until h) {
        if (Thread.interrupted()) throw InterruptedException()
        val row = y * w
        var left = -1
        for (x in 0 until w) {
            if (Color.alpha(this[row + x]) != 0) left = x
            nearest[row + x] = left
        }
        var right = -1
        for (x in w - 1 downTo 0) {
            left = nearest[row + x]
            if (left == x) right = x
            if (right >= 0 && (left < 0 || right - x <= x - left)) nearest[row + x] = right
        }
    }
    val rows = IntArray(h)
    val start = IntArray(h)
    for (x in 0 until w) {
        if (Thread.interrupted()) throw InterruptedException()
        fun cost(y: Int): Long {
            val dx = nearest[y * w + x].toLong() - x
            return dx * dx + y.toLong() * y
        }

        var last = -1
        for (y in 0 until h) {
            if (nearest[y * w + x] < 0) continue
            var first = 0
            while (last >= 0) {
                val prev = rows[last]
                // On an exact tie prefer a vertical neighbour, then the lower row.
                val tie = if (preferVertical &&
                    abs(nearest[y * w + x] - x) > abs(nearest[prev * w + x] - x)
                ) 1 else 0
                first = (-(cost(prev) - cost(y) - tie).floorDiv(2L * (y - prev)))
                    .coerceIn(0, h.toLong()).toInt()
                if (first > start[last]) break
                last--
            }
            rows[++last] = y
            start[last] = if (last == 0) 0 else first
        }
        if (last < 0) return
        var k = 0
        for (y in 0 until h) {
            if (k < last && y >= start[k + 1]) k++
            if (Color.alpha(this[y * w + x]) != 0) continue
            val row = rows[k] * w
            this[y * w + x] = this[row + nearest[row + x]] and 0xffffff
        }
    }
}

internal class PsdFilter(
    private val pixels: IntArray,
    private val w: Int,
    private val h: Int,
    private val scale: Double,
    effect: PsdDescriptor
) {
    private val params = effect.child("Fltr") ?: effect
    private val source = pixels.copyOf()
    private val random = Random(params.number("FlRs", params.number("RndS")).toInt())
    private val foreground = effect.filterColor("FrgC") ?: Color.BLACK
    private val background = effect.filterColor("BckC") ?: Color.WHITE

    // Filters in RGB documents can store the picker colour in CMYK without its working
    // profile. Approximate coated ink overprints with a quadratic fit in sRGB.
    private fun PsdDescriptor.filterColor(key: String): Int? {
        val ink = child(key) ?: return null
        if (!ink.contains("Cyn ")) return color(key)
        fun amount(name: String) = ink.number(name).coerceIn(0.0, 100.0) / 100
        val c = amount("Cyn ")
        val m = amount("Mgnt")
        val y = amount("Ylw ")
        val white = 1 - amount("Blck")
        fun channel(change: Double) = ((255 + change) * white).roundToInt().coerceIn(0, 255)
        return Color.rgb(
            channel(c * (-199 - 134 * c + 136 * m + 12 * y) - m * (27 + 10 * m + 16 * y) + y * (14 - 4 * y)),
            channel(c * (-99 - 3 * c + 106 * m + 2 * y) + m * (-177 - 53 * m + 22 * y) - y * (7 + 6 * y)),
            channel(c * (-12 - 8 * c + 6 * m + 56 * y) + m * (-115 - 9 * m + 115 * y) - y * (202 + 35 * y))
        )
    }

    fun apply(key: String, id: Int) {
        val radius = (params.number("Rds ", 1.0) * scale).roundToInt().coerceIn(1, 128)
        val threshold = params.number("Thsh").toInt().coerceIn(0, 255)
        when {
            key == "GEfc" || key == "PlsW" || key == "Ct  " -> {
                val filters = params.list("GEfs").ifEmpty { listOf(params) }
                for ([index, filter] in filters.withIndex()) {
                    if (index > 0) pixels.copyInto(source)
                    when (filter.text("GEfk") ?: key) {
                        "PlsW" -> plasticWrap(filter)
                        "Ct  " -> cutout(filter)
                    }
                }
            }

            key == "Cstm" -> {
                val weights = params.numbers("Mtrx")
                if (weights.size != 25 || weights.any { !it.isFinite() }) return
                val divisor = params.number("Scl ", 1.0).toInt()
                if (divisor !in 1..9999) return
                val reciprocal = 32768 / divisor
                val offset = params.number("Ofst").toInt().coerceIn(-9999, 9999)
                val kernel = IntArray(25) { weights[it].toInt().coerceIn(-999, 999) }
                val taps = kernel.indices.filter { kernel[it] != 0 }.toIntArray()
                source.extendColors(w, h)
                channels { x, y, shift, _ ->
                    var sum = divisor / 2
                    for (i in taps) sum += kernel[i] * value(x + i % 5 - 2, y + i / 5 - 2, shift)
                    ((sum.toLong() * reciprocal) shr 15).toInt() + offset
                }
            }

            key == "TrcC" -> {
                val level = params.number("Lvl ").toInt()
                val lower = params.text("Edg ") == "Lwr "
                channels { x, y, shift, c ->
                    fun edge(dx: Int, dy: Int): Boolean {
                        val neighbor = at(x + dx, y + dy)
                        val v = if (Color.alpha(neighbor) == 0) 0 else neighbor ushr shift and 255
                        return if (lower) c >= level && v < level
                        else (c <= level && v > level) || (c == 255 && v != 255)
                    }
                    if (edge(-1, 0) || edge(1, 0) || edge(0, -1) || edge(0, 1)) 0 else 255
                }
            }

            key == "FndE" -> channels { x, y, shift, _ ->
                val alpha = Color.alpha(at(x, y))
                val strength = sobel(x, y, shift, matte = true).coerceAtMost(255)
                255 - (strength * 255 + alpha / 2) / alpha
            }

            key == "Blr " || key == "BlrM" || key == "Frgm" -> soften(key)
            key == "Shrp" || key == "ShrM" || key == "ShrE" -> sharpen(key)
            id == 701 || params.classId == "surfaceBlur" -> surfaceBlur(radius, threshold)

            key == "Embs" -> {
                val angle = params.number("Angl").mod(360.0) * PI / 180
                val size = params.number("Hght").coerceIn(1.0, 100.0) * scale / 2
                val dx = size * cos(angle)
                val dy = -size * sin(angle)
                val amount = params.number("Amnt") / 100
                source.extendColors(w, h)
                fun sample(x: Double, y: Double, shift: Int): Double {
                    val i = floor(x).toInt()
                    val j = floor(y).toInt()
                    fun row(v: Int) = value(i, v, shift) * (1 - (x - i)) +
                            value(i + 1, v, shift) * (x - i)
                    return row(j) * (1 - (y - j)) + row(j + 1) * (y - j)
                }
                channels { x, y, shift, _ ->
                    val diff = sample(x + dx, y + dy, shift) - sample(x - dx, y - dy, shift)
                    128 + (diff * amount).roundToInt()
                }
            }

            key == "Dntr" -> {
                val removeFirst = params.text("IntE") == "ElmO"
                val interpolate = params.text("IntC") == "CrtI"
                render { x, y, c ->
                    when {
                        (y % 2 == 0) != removeFirst -> c
                        interpolate -> {
                            fun channel(shift: Int): Int {
                                val near = value(x, y - 1, shift) + value(x, y + 1, shift)
                                val far = value(x, y - 3, shift) + value(x, y + 3, shift)
                                return ((9 * near - far + 8) / 16).coerceIn(0, 255)
                            }
                            Color.argb(channel(24), channel(16), channel(8), channel(0))
                        }
                        else -> at(x, y - 1)
                    }
                }
            }

            key == "Mdn " || key == "DstS" -> median(radius, threshold, key == "Mdn ")
            key == "RdlB" || id == 702 -> blur(key, radius)
            key == "Dfs " && params.text("Md  ") != "anisotropic" -> diffuse()
            key == "Fct " -> facet()

            key == "SmrB" || key == "Dspc" || key == "Dfs " ||
                    id == 633 -> {
                val settings = params.list("channelDenoise").firstOrNull()
                val limit = when {
                    id == 633 -> (100 - (settings?.number("EdgF") ?: 0.0).toInt()) / 4
                    key == "Dspc" -> 12
                    key == "Dfs " -> 128
                    else -> threshold
                }
                val strength = when {
                    id == 633 -> (settings?.number("Amnt") ?: 0.0).coerceIn(0.0, 10.0) / 10
                    key == "Dspc" -> 0.5
                    key == "Dfs " -> 0.75
                    else -> 0.5
                }
                val sharpen =
                    if (id == 633) params.number("Shrp").coerceIn(0.0, 100.0) / 100 else 0.0
                smooth(
                    radius, limit.coerceIn(0, 255), strength, sharpen,
                    preserveEdges = key == "SmrB" || id == 633
                )
            }

            else -> stylize(key)
        }
    }

    private fun at(x: Int, y: Int) = source[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)]

    private fun value(x: Int, y: Int, shift: Int) = at(x, y) ushr shift and 255

    private inline fun render(color: (Int, Int, Int) -> Int) {
        for (y in 0 until h) {
            if (Thread.interrupted()) throw InterruptedException()
            for (x in 0 until w) {
                val i = y * w + x
                pixels[i] = color(x, y, source[i])
            }
        }
    }

    private inline fun channels(value: (Int, Int, Int, Int) -> Int) {
        render { x, y, c ->
            if (Color.alpha(c) == 0) 0 else Color.argb(
                Color.alpha(c),
                value(x, y, 16, Color.red(c)).coerceIn(0, 255),
                value(x, y, 8, Color.green(c)).coerceIn(0, 255),
                value(x, y, 0, Color.blue(c)).coerceIn(0, 255)
            )
        }
    }

    private fun sobel(x: Int, y: Int, shift: Int, matte: Boolean): Int {
        fun sample(dx: Int, dy: Int): Int {
            val color = at(x + dx, y + dy)
            val component = color ushr shift and 255
            return if (matte) 255 - ((255 - component) * Color.alpha(color) + 127) / 255
            else component
        }

        val a = sample(-1, -1) - sample(1, 1)
        val b = sample(-1, 1) - sample(1, -1)
        val dx = a + b + 2 * (sample(-1, 0) - sample(1, 0))
        val dy = a - b + 2 * (sample(0, -1) - sample(0, 1))
        return sqrt((dx * dx + dy * dy).toDouble()).toInt()
    }

    private fun soften(key: String) {
        val fragment = key == "Frgm"
        val more = key == "BlrM"
        val d = if (fragment) (4 * scale).roundToInt() else 1
        render { x, y, _ ->
            fun channel(shift: Int): Int {
                fun sample(dx: Int, dy: Int): Int {
                    val color = at(x + dx, y + dy)
                    val a = Color.alpha(color)
                    return if (shift == 24) a else ((color ushr shift and 255) * a + 127) / 255
                }

                val corners = if (fragment || more) {
                    sample(-d, -d) + sample(-d, d) + sample(d, -d) + sample(d, d)
                } else 0
                if (fragment) return (corners + 2) / 4
                val cross = sample(-1, 0) + sample(1, 0) + sample(0, -1) + sample(0, 1)
                val center = sample(0, 0)
                return if (more) (corners + 2 * (cross + center) + 7) / 14
                else (cross + 4 * center + 4) / 8
            }

            val a = channel(24)
            fun straight(shift: Int) = ((channel(shift) * 255 + a / 2) / a).coerceAtMost(255)
            if (a == 0) 0 else Color.argb(a, straight(16), straight(8), straight(0))
        }
    }

    private fun sharpen(key: String) {
        source.extendColors(w, h)
        render { x, y, color ->
            fun channel(shift: Int): Int {
                val center = color ushr shift and 255
                val cross = value(x - 1, y, shift) + value(x + 1, y, shift) +
                        value(x, y - 1, shift) + value(x, y + 1, shift)
                val sum = if (key == "ShrM") {
                    12 * center - cross - value(x - 1, y - 1, shift) - value(x + 1, y - 1, shift) -
                            value(x - 1, y + 1, shift) - value(x + 1, y + 1, shift)
                } else 8 * center - cross
                val sharp = ((sum + 2) / 4).coerceIn(0, 255)
                if (key != "ShrE") return sharp
                val edge = (sobel(x, y, shift, matte = false) - 64).coerceIn(0, 191)
                return (center * (191 - edge) + sharp * edge + 95) / 191
            }
            Color.argb(channel(24), channel(16), channel(8), channel(0))
        }
    }

    private fun surfaceBlur(radius: Int, threshold: Int) {
        if (threshold == 0) return
        source.extendColors(w, h)
        val step = maxOf(1, radius / 8)
        val limit = radius / step * step
        render { x, y, color ->
            fun channel(shift: Int): Int {
                val center = color ushr shift and 255
                var sum = 0
                var total = 0
                for (dy in -limit..limit step step) for (dx in -limit..limit step step) {
                    val sample = value(x + dx, y + dy, shift)
                    val weight = maxOf(0, 5 * threshold - 2 * abs(sample - center))
                    sum += weight * sample
                    total += weight
                }
                return round(sum.toDouble() / total).toInt()
            }
            Color.argb(channel(24), channel(16), channel(8), channel(0))
        }
    }

    // Slide a histogram across each scanline instead of sorting a window at every pixel.
    private fun median(radius: Int, threshold: Int, alpha: Boolean) {
        source.extendColors(w, h)
        val counts = IntArray(256)
        val groups = IntArray(16)
        for (shift in (if (alpha) 24 else 16) downTo 0 step 8) {
            for (y in 0 until h) {
                if (Thread.interrupted()) throw InterruptedException()
                counts.fill(0)
                groups.fill(0)
                fun column(x: Int, step: Int) {
                    for (v in y - radius..y + radius) {
                        val n = value(x, v, shift)
                        counts[n] += step
                        groups[n shr 4] += step
                    }
                }
                for (x in -radius until radius) column(x, 1)
                for (x in 0 until w) {
                    column(x + radius, 1)
                    if (x > 0) column(x - radius - 1, -1)
                    var index = 2 * radius * (radius + 1)
                    var group = 0
                    while (index >= groups[group]) index -= groups[group++]
                    var n = group * 16
                    while (index >= counts[n]) index -= counts[n++]
                    val i = y * w + x
                    pixels[i] = (pixels[i] and (255 shl shift).inv()) or (n shl shift)
                }
            }
        }
        if (!alpha) {
            for (i in pixels.indices) {
                val a = source[i]
                val b = pixels[i]
                if (abs(Color.red(a) - Color.red(b)) <= threshold &&
                    abs(Color.green(a) - Color.green(b)) <= threshold &&
                    abs(Color.blue(a) - Color.blue(b)) <= threshold
                ) pixels[i] = a
            }
        }
    }

    private fun diffuse() {
        val mode = params.text("Md  ")
        val seeded = params.contains("FlRs")
        render { x, y, c ->
            val other = if (seeded) {
                at(x + random.nextInt(-1, 2), y + random.nextInt(-1, 2))
            } else {
                val index = random.nextInt(8)
                val neighbor = if (index < 4) index else index + 1
                at(x + neighbor % 3 - 1, y + neighbor / 3 - 1)
            }
            when (mode) {
                "DrkO" -> if (gray(other) < gray(c)) other else c
                "LghO" -> if (gray(other) > gray(c)) other else c
                else -> other
            }
        }
    }

    // Kuwahara filter. Pick the most uniform of the four overlapping quadrants per channel.
    private fun facet() {
        source.extendColors(w, h)
        render { x, y, _ ->
            fun channel(shift: Int): Int {
                var best = Int.MAX_VALUE
                var mean = 0
                for (dy in -2..0 step 2) for (dx in -2..0 step 2) {
                    var sum = 0
                    var squares = 0
                    for (v in y + dy..y + dy + 2) for (u in x + dx..x + dx + 2) {
                        val sample = value(u, v, shift)
                        sum += sample
                        squares += sample * sample
                    }
                    val variance = 9 * squares - sum * sum
                    if (variance < best) {
                        best = variance
                        mean = (sum + 4) / 9
                    }
                }
                return mean
            }
            Color.argb(channel(24), channel(16), channel(8), channel(0))
        }
    }

    private fun smooth(
        radius: Int,
        threshold: Int,
        strength: Double,
        sharpen: Double,
        preserveEdges: Boolean
    ) {
        val step = maxOf(1, radius / 8)
        channels { x, y, shift, center ->
            var total = 0.0
            var weight = 0.0
            var detail = 0.0
            for (d in 1..radius step step) {
                val left = value(x - d, y, shift) - center
                val right = value(x + d, y, shift) - center
                val top = value(x, y - d, shift) - center
                val bottom = value(x, y + d, shift) - center
                val diff = (left + right + top + bottom) * 0.25
                if (d == 1 && abs(diff) < 50) detail = -diff * sharpen
                val edge = if (preserveEdges) {
                    maxOf(maxOf(abs(left), abs(right)), maxOf(abs(top), abs(bottom))).toDouble()
                } else abs(diff)
                if (edge > threshold) break
                val k = 1.0 / d
                total += diff * k
                weight += k
            }
            center + (strength * total / maxOf(1.0, weight) + detail).roundToInt()
        }
    }

    private fun blur(key: String, radius: Int) {
        val amount = params.number("Amnt").coerceIn(0.0, 100.0)
        val shape = params.child("customShape")
        val heart = shape?.text("Idnt") == "e06d65dd-d132-11d5-9a4a-a011a4cb2b24" ||
                shape?.text("Nm  ") == "Heart Card"
        val samples = if (heart) 128 else 32
        val dx = DoubleArray(samples)
        val dy = DoubleArray(samples)
        // Shape Blur stores a preset reference, not a raster of the aperture.
        if (heart) {
            var count = 0
            var point = 0
            while (count < samples) {
                val u = (point * 0.754877666).mod(1.0) * 2 - 1
                val v = (point * 0.569840291).mod(1.0) * 2 - 1
                point++
                val d = u * u + v * v - 1
                if (d * d * d > u * u * v * v * v) continue
                dx[count] = radius * u
                dy[count++] = radius * v
            }
        } else {
            for (i in 0 until samples) {
                val t = i.toDouble() / samples
                when (key) {
                    "RdlB" -> {
                        val angle = (t - 0.5) * amount * PI / 180
                        dx[i] = cos(angle)
                        dy[i] = sin(angle)
                    }

                    else -> {
                        val r = radius * sqrt(t)
                        dx[i] = r * cos(i * 2.399963)
                        dy[i] = r * sin(i * 2.399963)
                    }
                }
            }
        }
        render { x, y, _ ->
            var red = 0
            var green = 0
            var blue = 0
            var alpha = 0
            for (i in 0 until samples) {
                val c = if (key == "RdlB") {
                    val u = x - w / 2.0
                    val v = y - h / 2.0
                    at(
                        (w / 2.0 + u * dx[i] - v * dy[i]).roundToInt(),
                        (h / 2.0 + v * dx[i] + u * dy[i]).roundToInt()
                    )
                } else at(x + dx[i].roundToInt(), y + dy[i].roundToInt())
                val a = Color.alpha(c)
                alpha += a
                red += Color.red(c) * a
                green += Color.green(c) * a
                blue += Color.blue(c) * a
            }
            if (alpha == 0) 0 else Color.argb(
                alpha / samples,
                red / alpha,
                green / alpha,
                blue / alpha
            )
        }
    }

    private fun stylize(key: String) {
        when (key) {
            "Fbrs" -> fibers()
            "Clds", "DfrC" -> clouds(key)
            "Crst", "Pntl" -> cells(key == "Pntl")
            "Tls " -> tiles()
            "Extr" -> extrude()
            "LnsF" -> {
                val center = params.child("FlrC") ?: return
                val cx = center.number("Hrzn") * w
                val cy = center.number("Vrtc") * h
                val brightness = params.number("Brgh") / 100
                val size = minOf(w, h) * 0.18
                channels { x, y, shift, value ->
                    val r = hypot(x - cx, y - cy) / size
                    val glow = exp(-r * r * 12) + 0.45 * exp(-r * r)
                    val tint = if (shift == 16) 1.2 else 0.9
                    value + ((255 - value) * glow * brightness * tint).toInt()
                }
            }

            "Wnd " -> {
                val direction = if (params.text("Drct") == "Left") 1 else -1
                val length = when (params.text("WndM")) {
                    "Blst" -> 32
                    "Stgr" -> 16
                    else -> 8
                }
                render { x, y, c ->
                    val other = at(x + direction * random.nextInt(length), y)
                    if (gray(other) > gray(c)) ColorUtils.blendARGB(c, other, 0.4f) else c
                }
            }

            "AdNs" -> addNoise()
            "Mztn" -> mezzotint()

            "ClrH" -> halftone()

            "NTSC" -> render { _, _, c ->
                val y = gray(c)
                val i = 0.596 * Color.red(c) - 0.274 * Color.green(c) - 0.322 * Color.blue(c)
                val q = 0.211 * Color.red(c) - 0.523 * Color.green(c) + 0.312 * Color.blue(c)
                val chroma = hypot(i, q)
                val limit = minOf(128.0, 281.0 - y)
                if (chroma <= limit) c else ColorUtils.blendARGB(
                    Color.argb(Color.alpha(c), y, y, y), c, (limit / chroma).toFloat()
                )
            }
        }
    }

    private fun halftone() {
        val size = (params.number("Rds ") * sqrt(2.0) * scale).coerceIn(1.0, 4096.0)
        source.extendColors(w, h, preferVertical = false)
        for (shift in 16 downTo 0 step 8) {
            val angle = params.number("Ang${3 - shift / 8}").mod(360.0) * PI / 180
            val dx = cos(angle)
            val dy = sin(angle)
            val radius = size / 2
            val step = maxOf(1, (size / 12).roundToInt())
            val cache = HashMap<Long, Double>()
            for (y in 0 until h) {
                if (Thread.interrupted()) throw InterruptedException()
                if (cache.size > 16384) cache.clear()
                for (x in 0 until w) {
                    val i = y * w + x
                    if (Color.alpha(source[i]) == 0) continue
                    val u = x + 0.5 - w / 2.0
                    val v = y + 0.5 - h / 2.0
                    val a = u * dx + v * dy
                    val b = v * dx - u * dy
                    val col = (a / size).roundToInt()
                    val row = (b / size).roundToInt()
                    val key = (row.toLong() shl 32) or (col.toLong() and 0xffffffffL)
                    val dot = cache.getOrPut(key) {
                        val cx = w / 2.0 + (col * dx - row * dy) * size
                        val cy = h / 2.0 + (row * dx + col * dy) * size
                        var sum = 0
                        var count = 0
                        val r = radius.toInt()
                        for (sy in -r..r step step) for (sx in -r..r step step) {
                            sum += value(
                                (cx + sx * dx - sy * dy).toInt(),
                                (cy + sy * dx + sx * dy).toInt(), shift
                            )
                            count++
                        }
                        size * sqrt((1 - sum / (255.0 * count)) / PI)
                    }
                    val distance = hypot(a - col * size, b - row * size)
                    val ink = (127.5 + 155 * (distance - dot)).roundToInt().coerceIn(0, 255)
                    pixels[i] = (pixels[i] and (255 shl shift).inv()) or (ink shl shift)
                }
            }
        }
    }

    private fun cutout(filter: PsdDescriptor) {
        val levels = filter.number("NmbL", 4.0).toInt().coerceIn(2, 8)
        val simplicity = filter.number("EdgS", 4.0).coerceIn(0.0, 10.0)
        val fidelity = filter.number("EdgF", 2.0).coerceIn(1.0, 3.0)
        val radius = (simplicity * scale * 1.5 / fidelity).roundToInt().coerceIn(0, 128)
        source.extendColors(w, h)
        val tones = ByteArray(source.size) { gray(source[it]).toByte() }
        tones.blur(w, h, radius, 3, clampEdges = true)
        val weights = LongArray(levels)
        val red = LongArray(levels)
        val green = LongArray(levels)
        val blue = LongArray(levels)
        fun band(i: Int) = (tones[i].toInt() and 255) * levels / 256
        for (i in source.indices) {
            val color = source[i]
            val a = Color.alpha(color)
            val k = band(i)
            weights[k] += a.toLong()
            red[k] += (a * Color.red(color)).toLong()
            green[k] += (a * Color.green(color)).toLong()
            blue[k] += (a * Color.blue(color)).toLong()
        }
        val palette = IntArray(levels) {
            val weight = weights[it].coerceAtLeast(1)
            Color.rgb(
                (red[it] / weight).toInt(),
                (green[it] / weight).toInt(),
                (blue[it] / weight).toInt()
            )
        }
        render { x, y, color ->
            ColorUtils.setAlphaComponent(palette[band(y * w + x)], Color.alpha(color))
        }
    }

    // Approximate the reflective coating with highlights over a smoothed relief.
    private fun plasticWrap(filter: PsdDescriptor) {
        val strength = filter.number("Hghl", 13.0).coerceIn(0.0, 20.0) / 20
        val detail = filter.number("Dtl ", 9.0).coerceIn(1.0, 15.0)
        val smooth = filter.number("Smth", 7.0).coerceIn(1.0, 15.0)
        val radius = (scale * smooth).roundToInt().coerceIn(1, 128)
        val relief = ByteArray(source.size) {
            (gray(source[it]) * Color.alpha(source[it]) / 255).toByte()
        }
        val base = relief.copyOf().blur(w, h, radius, 3, clampEdges = true)
        val peak = base.maxOf { it.toInt() and 255 } + 0.5
        val edge = (scale * smooth / sqrt(detail * 0.75)).roundToInt().coerceIn(1, 128)
        relief.blur(w, h, edge, 3, clampEdges = true)
        fun height(x: Int, y: Int) =
            relief[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)].toInt() and 255

        render { x, y, color ->
            if (Color.alpha(color) == 0) return@render 0
            fun flat(dx: Int, dy: Int): Boolean {
                val other = at(x + dx, y + dy)
                return Color.alpha(other) == 0 || other == color
            }
            if (flat(-1, 0) && flat(1, 0) && flat(0, -1) && flat(0, 1)) {
                val depth = sqrt(1 - (base[y * w + x].toInt() and 255) / peak)
                val light = strength * (1.15 - 0.86 * depth)
                val diffuse = 1 - strength * (1.15 - 0.5 * depth)
                fun channel(c: Int) = (255 * light + diffuse * c).roundToInt().coerceIn(0, 255)
                Color.argb(
                    Color.alpha(color), channel(Color.red(color)),
                    channel(Color.green(color)), channel(Color.blue(color))
                )
            } else {
                val center = height(x, y)
                val luma = gray(color)
                val ridge = center > height(x - 1, y) && center >= height(x + 1, y) &&
                        center > maxOf(height(x - edge, y), height(x + edge, y)) + 1
                val contrast = luma - center
                if (ridge && contrast in 1..32 && edge > 1) {
                    val tone = (center * 0.7).roundToInt()
                    val shade = Color.argb(Color.alpha(color), tone, tone, tone)
                    val opacity = strength * (1 - luma / 255.0) * detail / 32
                    ColorUtils.blendARGB(color, shade, opacity.toFloat())
                } else color
            }
        }
    }

    private fun fibers() {
        val variance = params.number("Vrnc", 16.0).coerceIn(1.0, 64.0)
        val strength = params.number("Strg", 4.0).coerceIn(1.0, 64.0)
        val vertical = exp(-variance / (384 * scale))
        val horizontal = exp(-strength / (16 * scale))
        val gain = sqrt(3 * (1 - vertical * vertical) * (1 - horizontal * horizontal))
        val columns = DoubleArray(w)
        val contrast = 0.15 + strength / 160
        // The seeded variant retains layer coverage. The fill variant spans the canvas.
        val masked = params.contains("RndS")
        val center = if (masked) 0.5 else 0.46 + 0.2 * exp(-strength / 16)
        var row = 0.0
        render { x, _, c ->
            if (x == 0) row = 0.0
            row = horizontal * row + gain * (2 * random.nextDouble() - 1)
            val value = vertical * columns[x] + row
            columns[x] = value
            val color = ColorUtils.blendARGB(
                foreground, background, (center + contrast * value).toFloat().coerceIn(0f, 1f)
            )
            if (masked) ColorUtils.setAlphaComponent(color, Color.alpha(c)) else color
        }
    }

    private fun clouds(key: String) {
        val seed = random.nextInt()
        fun noise(x: Int, y: Int): Double {
            var n = x * 374761393 + y * 668265263 + seed
            n = (n xor (n ushr 13)) * 1274126177
            return (n xor (n ushr 16)) / 2147483648.0
        }
        render { x, y, c ->
            var amplitude = 0.20
            var size = 64.0 * scale
            var t = 0.5
            repeat(6) {
                val u = x / size
                val v = y / size
                val i = u.toInt()
                val j = v.toInt()
                fun smooth(t: Double) = t * t * (3 - 2 * t)
                val a = smooth(u - i)
                val b = smooth(v - j)
                val top = noise(i, j) * (1 - a) + noise(i + 1, j) * a
                val bottom = noise(i, j + 1) * (1 - a) + noise(i + 1, j + 1) * a
                t += (top * (1 - b) + bottom * b) * amplitude
                amplitude *= 0.6
                size *= 0.5
            }
            val color = ColorUtils.blendARGB(background, foreground, t.toFloat().coerceIn(0f, 1f))
            if (key == "Clds") color else Color.argb(
                Color.alpha(c), abs(Color.red(c) - Color.red(color)),
                abs(Color.green(c) - Color.green(color)), abs(Color.blue(c) - Color.blue(color))
            )
        }
    }

    // Project tile faces away from the vanishing point.
    private fun extrude() {
        val size = (params.number("ExtS") * scale).roundToInt().coerceIn(1, maxOf(w, h))
        val depth = (params.number("ExtD") * scale).coerceIn(0.0, minOf(w, h).toDouble())
        val left = (w / 2) % size
        val top = (h / 2) % size
        val columns = (w - left + size - 1) / size
        val rows = (h - top + size - 1) / size
        val flat = params.flag("ExtF")
        val randomDepth = params.text("ExtR") == "Rndm"
        if (params.flag("ExtM")) {
            for (i in pixels.indices) pixels[i] = source[i] and Color.BLACK
        }
        for (row in (if (top == 0) 0 else -1) until rows) {
            if (Thread.interrupted()) throw InterruptedException()
            for (col in (if (left == 0) 0 else -1) until columns) {
                val x = left + col * size
                val y = top + row * size
                val cx = x + size / 2
                val cy = y + size / 2
                val face = at(cx, cy)
                val height = depth * if (randomDepth) random.nextDouble() else gray(face) / 255.0
                val dx = ((x - w / 2) * height / maxOf(w, h)).toInt()
                val dy = ((y - h / 2) * height / maxOf(w, h)).toInt()
                for (v in maxOf(y, -dy, 0) until minOf(y + size, h - dy, h)) {
                    for (u in maxOf(x, -dx, 0) until minOf(x + size, w - dx, w)) {
                        val i = (v + dy) * w + u + dx
                        val c = if (flat) face else at(u, v)
                        if (Color.alpha(c) != 0) pixels[i] =
                            ColorUtils.setAlphaComponent(c, Color.alpha(source[i]))
                    }
                }
            }
        }
    }

    private fun tiles() {
        val size = (minOf(w, h) / params.number("TlNm").toInt().coerceAtLeast(1)).coerceAtLeast(1)
        val gap = (params.number("TlOf") * size / 100).toInt().coerceIn(0, size - 1)
        if (gap == 0) return
        val fill = params.text("FlCl")
        val random = PsdRandom(params.number("FlRs").toInt())
        var dx = random.next() % (gap + 1)
        for (y in 0 until h step size) {
            if (Thread.interrupted()) throw InterruptedException()
            for (x in 0 until w step size) {
                val partial = w - x < size && w - x <= gap * 2 + dx
                val dy = if (partial) 0 else random.next() % (gap + 1)
                for (v in 0 until minOf(size, h - y)) for (u in 0 until minOf(size, w - x)) {
                    val i = (y + v) * w + x + u
                    val c = source[i]
                    if (Color.alpha(c) == 0) continue
                    val color = when {
                        !partial && u - dx in 0 until size - gap && v - dy in 0 until size - gap ->
                            source[i - dy * w - dx]

                        fill == "FlFr" -> foreground
                        fill == "FlIn" -> c xor 0x00ffffff
                        fill == "FlSm" -> c
                        else -> background
                    }
                    pixels[i] = ColorUtils.setAlphaComponent(color, Color.alpha(c))
                }
                if (!partial) dx = random.next() % (gap + 1)
            }
        }
    }

    private fun addNoise() {
        val mono = params.flag("Mnch")
        val gaussian = params.text("Dstr") == "Gsn "
        val amount = params.number("Nose").coerceIn(0.0, 400.0) * 2.55
        // Box-Muller produces two independent samples, including the tails of the distribution.
        var spare = 0.0
        var hasSpare = false
        fun noise(): Int {
            if (!gaussian) return ((2 * random.nextDouble() - 1) * amount).roundToInt()
            if (hasSpare) {
                hasSpare = false
                return spare.roundToInt()
            }
            val r = sqrt(-2 * ln(1 - random.nextDouble())) * amount
            val angle = 2 * PI * random.nextDouble()
            hasSpare = true
            spare = r * sin(angle)
            return (r * cos(angle)).roundToInt()
        }
        render { _, _, c ->
            val delta = noise()
            Color.argb(
                Color.alpha(c),
                (Color.red(c) + delta).coerceIn(0, 255),
                (Color.green(c) + if (mono) delta else noise()).coerceIn(0, 255),
                (Color.blue(c) + if (mono) delta else noise()).coerceIn(0, 255)
            )
        }
    }

    private fun mezzotint() {
        val type = params.text("MztT")
        val width = when (type) {
            "MdmD", "GrnD" -> 2
            "CrsD" -> 3
            "ShrL" -> 4
            "MdmL", "ShSt" -> 8
            "LngL", "MdmS" -> 16
            "LngS" -> 32
            else -> 1
        }
        val stroke = type == "MdmS" || type == "LngS" || type == "ShSt"
        val height = when {
            stroke -> 2
            type?.endsWith("L") == true -> 1
            else -> width
        }
        val dx = (width * scale).roundToInt().coerceAtLeast(1)
        val dy = (height * scale).roundToInt().coerceAtLeast(1)
        val seed = PsdRandom(params.number("FlRs").toInt())
        val thresholds = IntArray(16)
        // Stratify each 4×4 screen to keep the local tone stable in flat areas.
        for (top in 0 until h step 4 * dy) {
            if (Thread.interrupted()) throw InterruptedException()
            for (left in 0 until w step 4 * dx) {
                for (i in thresholds.indices) thresholds[i] = i * 16
                for (i in thresholds.lastIndex downTo 1) {
                    val j = seed.next() * (i + 1) / 32768
                    val value = thresholds[i]
                    thresholds[i] = thresholds[j]
                    thresholds[j] = value
                }
                // Fine dots have a steeper midtone response and leave some grain even
                // in solid black and white. Keep a common threshold for all channels.
                for (i in thresholds.indices) {
                    val value = thresholds[i] + seed.next() % 16
                    val t = value / 127.5f - 1
                    thresholds[i] = when {
                        type == "FnDt" -> (127.5f * (1 + t * (0.625f + 0.5f * t * t))).roundToInt()
                        stroke -> (127.5f + 88 * t).roundToInt()
                        else -> value
                    }
                }
                for (y in top until minOf(h, top + 4 * dy)) {
                    val row = (y - top) / dy * 4
                    for (x in left until minOf(w, left + 4 * dx)) {
                        val threshold = thresholds[row + (x - left) / dx]
                        fun channel(v: Int) = if (v > threshold) 255 else 0
                        val c = source[y * w + x]
                        pixels[y * w + x] = Color.argb(
                            Color.alpha(c), channel(Color.red(c)), channel(Color.green(c)),
                            channel(Color.blue(c))
                        )
                    }
                }
            }
        }
    }

    // Keep three rows of Voronoi sites. The colour of each site is sampled once per cell.
    private fun cells(dots: Boolean) {
        val size = (params.number("ClSz") * scale).roundToInt().coerceIn(1, maxOf(w, h))
        val count = (w - 1) / size + 3
        val xs = IntArray(3 * count)
        val ys = IntArray(xs.size)
        val colors = IntArray(xs.size)
        val radius = size / 3
        fun row(v: Int) {
            val start = v.mod(3) * count
            for (col in 0 until count) {
                val i = start + col
                val jitter = maxOf(1, size * 2 / 3)
                val x = (col - 1) * size + (size - jitter) / 2 + random.nextInt(jitter)
                val y = v * size + (size - jitter) / 2 + random.nextInt(jitter)
                xs[i] = x
                ys[i] = y
                var r = 0L
                var g = 0L
                var b = 0L
                var weight = 0L
                for (py in maxOf(0, y - radius)..minOf(h - 1, y + radius)) {
                    for (px in maxOf(0, x - radius)..minOf(w - 1, x + radius)) {
                        val c = source[py * w + px]
                        val a = Color.alpha(c)
                        weight += a
                        r += a * Color.red(c)
                        g += a * Color.green(c)
                        b += a * Color.blue(c)
                    }
                }
                fun channel(value: Long): Int {
                    val tint = if (dots) random.nextInt(-24, 25) else 0
                    return ((value / weight).toInt() + tint).coerceIn(0, 255)
                }
                colors[i] = if (weight == 0L) 0 else Color.rgb(channel(r), channel(g), channel(b))
            }
        }
        row(-1)
        row(0)
        render { x, y, c ->
            val v = y / size
            if (x == 0 && y % size == 0) row(v + 1)
            if (Color.alpha(c) == 0) return@render 0
            var first = Double.MAX_VALUE
            var second = Double.MAX_VALUE
            var a = c
            var b = c
            for (j in v - 1..v + 1) {
                val start = j.mod(3) * count + x / size
                for (i in start..start + 2) {
                    val dx = (x - xs[i]).toDouble()
                    val dy = (y - ys[i]).toDouble()
                    val d = dx * dx + dy * dy
                    if (d < first) {
                        second = first
                        b = a
                        first = d
                        a = colors[i]
                    } else if (d < second) {
                        second = d
                        b = colors[i]
                    }
                }
            }
            val edge = if (dots) sqrt(first) - size * 0.6 + 0.5
            else (1 + sqrt(first) - sqrt(second)) / 2
            val color = ColorUtils.blendARGB(
                if (a == 0) c else a,
                if (dots) background else if (b == 0) c else b,
                edge.toFloat().coerceIn(0f, 1f)
            )
            ColorUtils.setAlphaComponent(color, Color.alpha(c))
        }
    }

    companion object {
        val keys = setOf(
            "GEfc", "PlsW", "Ct  ", "Blr ", "BlrM", "Shrp", "ShrM", "ShrE",
            "Cstm", "TrcC", "FndE", "Embs", "Dntr", "Dfs ", "Fct ", "Dspc", "SmrB",
            "Mdn ", "DstS", "RdlB", "Frgm", "AdNs", "Mztn", "NTSC", "Clds", "DfrC",
            "Fbrs", "Crst", "Pntl", "ClrH", "LnsF", "Wnd ", "Tls ", "Extr"
        )
    }
}

// Photoshop stores the initial state of the Windows 15-bit generator in the filter descriptor.
internal class PsdRandom(private var state: Int) {
    fun next(): Int {
        state = state * 214013 + 2531011
        return state ushr 16 and 32767
    }
}