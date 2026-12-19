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
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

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
    private val foreground = effect.color("FrgC") ?: Color.BLACK
    private val background = effect.color("BckC") ?: Color.WHITE

    fun apply(key: String, id: Int) {
        val radius = (params.number("Rds ", 1.0) * scale).roundToInt().coerceIn(1, 128)
        val threshold = params.number("Thsh").toInt().coerceIn(0, 255)
        when {
            key == "Cstm" -> {
                val weights = params.numbers("Mtrx")
                if (weights.size != 25 || weights.any { !it.isFinite() }) return
                val divisor = params.number("Scl ", 1.0)
                if (divisor == 0.0) return
                val offset = params.number("Ofst")
                val taps = weights.indices.filter { weights[it] != 0.0 }.toIntArray()
                channels { x, y, shift, _ ->
                    var sum = 0.0
                    for (i in taps) sum += weights[i] * value(x + i % 5 - 2, y + i / 5 - 2, shift)
                    (sum / divisor + offset).toInt()
                }
            }

            key == "TrcC" -> {
                val level = params.number("Lvl ").toInt()
                val lower = params.text("Edg ") == "Lwr "
                channels { x, y, shift, c ->
                    fun edge(dx: Int, dy: Int) = (value(x + dx, y + dy, shift) > level) != lower
                    when {
                        (c > level) != lower -> 255
                        edge(-1, 0) || edge(1, 0) || edge(0, -1) || edge(0, 1) -> 0
                        else -> 255
                    }
                }
            }

            key == "FndE" -> channels { x, y, shift, _ ->
                val a = value(x - 1, y - 1, shift) - value(x + 1, y + 1, shift)
                val b = value(x - 1, y + 1, shift) - value(x + 1, y - 1, shift)
                val dx = a + b + 2 * (value(x - 1, y, shift) - value(x + 1, y, shift))
                val dy = a - b + 2 * (value(x, y - 1, shift) - value(x, y + 1, shift))
                255 - hypot(dx.toDouble(), dy.toDouble()).roundToInt()
            }

            key == "Embs" -> {
                val angle = params.number("Angl").mod(360.0) * PI / 180
                val size = params.number("Hght").coerceIn(1.0, 100.0) * scale / 2
                val dx = (size * cos(angle)).roundToInt()
                val dy = (-size * sin(angle)).roundToInt()
                val amount = params.number("Amnt") / 100
                channels { x, y, shift, _ ->
                    val diff = value(x + dx, y + dy, shift) - value(x - dx, y - dy, shift)
                    128 + (diff * amount).toInt()
                }
            }

            key == "Dntr" -> {
                val removeFirst = params.text("IntE") == "ElmO"
                val interpolate = params.text("IntC") == "CrtI"
                render { x, y, c ->
                    when {
                        (y % 2 == 0) != removeFirst -> c
                        interpolate -> ColorUtils.blendARGB(at(x, y - 1), at(x, y + 1), 0.5f)
                        else -> at(x, y - 1)
                    }
                }
            }

            key == "Mdn " || key == "DstS" -> median(radius, threshold, key == "Mdn ")
            key == "RdlB" || key == "Frgm" || id == 702 -> blur(key, radius)
            key == "Dfs " && params.text("Md  ") != "anisotropic" -> render { x, y, c ->
                val other = at(x + random.nextInt(-1, 2), y + random.nextInt(-1, 2))
                when (params.text("Md  ")) {
                    "DrkO" -> if (gray(other) < gray(c)) other else c
                    "LghO" -> if (gray(other) > gray(c)) other else c
                    else -> other
                }
            }

            key == "Fct " -> channels { x, y, shift, center ->
                var sum = 0
                var weight = 0
                for (dy in -1..1) for (dx in -1..1) {
                    val c = value(x + dx, y + dy, shift)
                    val k = maxOf(0, 45 - abs(c - center))
                    sum += c * k
                    weight += k
                }
                (sum + weight / 2) / weight
            }

            key == "SmrB" || key == "Dspc" || key == "Dfs " ||
                    id == 633 || id == 701 -> {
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
                    id == 701 -> 0.25
                    else -> 0.5
                }
                val sharpen =
                    if (id == 633) params.number("Shrp").coerceIn(0.0, 100.0) / 100 else 0.0
                smooth(
                    radius, limit.coerceIn(0, 255), strength, sharpen,
                    preserveEdges = key == "SmrB" || id == 633 || id == 701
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

    // Slide a histogram across each scanline instead of sorting a window at every pixel.
    private fun median(radius: Int, threshold: Int, alpha: Boolean) {
        val counts = IntArray(256)
        val groups = IntArray(16)
        for (shift in (if (alpha) 24 else 16) downTo 0 step 8) {
            for (y in 0 until h) {
                if (Thread.interrupted()) throw InterruptedException()
                counts.fill(0)
                groups.fill(0)
                var count = 0
                fun column(x: Int, step: Int) {
                    if (x !in 0 until w) return
                    for (v in maxOf(0, y - radius)..minOf(y + radius, h - 1)) {
                        val c = source[v * w + x]
                        if (shift != 24 && Color.alpha(c) == 0) continue
                        val n = c ushr shift and 255
                        counts[n] += step
                        groups[n shr 4] += step
                        count += step
                    }
                }
                for (x in 0 until radius) column(x, 1)
                for (x in 0 until w) {
                    column(x + radius, 1)
                    column(x - radius - 1, -1)
                    if (count == 0) continue
                    var index = count / 2
                    var group = 0
                    while (index >= groups[group]) index -= groups[group++]
                    var n = group * 16
                    while (index >= counts[n]) index -= counts[n++]
                    val i = y * w + x
                    if (abs((source[i] ushr shift and 255) - n) > threshold) {
                        pixels[i] = (pixels[i] and (255 shl shift).inv()) or (n shl shift)
                    }
                }
            }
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
        val distance = (4 * scale).roundToInt()
        val amount = params.number("Amnt").coerceIn(0.0, 100.0)
        val zoom = params.text("BlrM") == "Zm  "
        val samples = if (key == "Frgm") 4 else 32
        val dx = DoubleArray(samples)
        val dy = DoubleArray(samples)
        for (i in 0 until samples) {
            val t = i.toDouble() / samples
            when (key) {
                "RdlB" -> {
                    val angle = (t - 0.5) * amount * PI / 180
                    dx[i] = if (zoom) 1 - t * amount / 100 else cos(angle)
                    dy[i] = if (zoom) 0.0 else sin(angle)
                }

                "Frgm" -> {
                    dx[i] = if (i % 2 == 0) -distance.toDouble() else distance.toDouble()
                    dy[i] = if (i < 2) -distance.toDouble() else distance.toDouble()
                }

                else -> {
                    val r = radius * sqrt(t)
                    dx[i] = r * cos(i * 2.399963)
                    dy[i] = r * sin(i * 2.399963)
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
            "Clds", "DfrC", "Fbrs" -> clouds(key)
            "Crst", "Pntl", "Tls " -> cells(key)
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

            "AdNs", "Mztn" -> {
                val mono = params.flag("Mnch")
                val gaussian = params.text("Dstr") == "Gsn "
                val amount = params.number("Nose").coerceIn(0.0, 400.0) * 2.55
                fun noise(): Int {
                    val n = if (gaussian) (random.nextDouble() + random.nextDouble() +
                            random.nextDouble() - 1.5) * 2 else 2 * random.nextDouble() - 1
                    return (n * amount).roundToInt()
                }
                render { _, _, c ->
                    val threshold = if (key == "Mztn") random.nextInt(256) else 0
                    val delta = if (mono) noise() else 0
                    fun channel(v: Int) = if (key == "Mztn") {
                        if (v > threshold) 255 else 0
                    } else (v + if (mono) delta else noise()).coerceIn(0, 255)
                    Color.argb(
                        Color.alpha(c),
                        channel(Color.red(c)),
                        channel(Color.green(c)),
                        channel(Color.blue(c))
                    )
                }
            }

            "ClrH" -> {
                val size = (params.number("Rds ") * sqrt(2.0) * scale).coerceAtLeast(1.0)
                val angle = DoubleArray(3) { params.number("Ang${it + 1}").mod(360.0) * PI / 180 }
                val dx = angle.map { cos(it) * 2 * PI / size }
                val dy = angle.map { sin(it) * 2 * PI / size }
                channels { x, y, shift, c ->
                    val i = 2 - shift / 8
                    val u = x + 0.5 - w / 2.0
                    val v = y + 0.5 - h / 2.0
                    val screen = cos(u * dx[i] + v * dy[i]) + cos(v * dx[i] - u * dy[i])
                    ((c - 127.5 - screen * 112) * size / 2 + 127.5).toInt()
                }
            }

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

    private fun clouds(key: String) {
        val fibers = key == "Fbrs"
        val seed = random.nextInt()
        val variance = params.number("Vrnc", 16.0).coerceIn(1.0, 64.0)
        val strength = params.number("Strg", 4.0).coerceIn(1.0, 64.0)
        fun noise(x: Int, y: Int): Double {
            var n = x * 374761393 + y * 668265263 + seed
            n = (n xor (n ushr 13)) * 1274126177
            return (n xor (n ushr 16)) / 2147483648.0
        }
        render { x, y, c ->
            var amplitude = 0.32
            var size = (if (fibers) 32 / variance else 64.0) * scale
            var t = 0.5
            repeat(6) {
                val u = x / size
                val v = y / (if (fibers) size * strength * 8 else size)
                val i = u.toInt()
                val j = v.toInt()
                val a = u - i
                val b = v - j
                val top = noise(i, j) * (1 - a) + noise(i + 1, j) * a
                val bottom = noise(i, j + 1) * (1 - a) + noise(i + 1, j + 1) * a
                t += (top * (1 - b) + bottom * b) * amplitude
                amplitude *= 0.6
                size *= 0.5
            }
            val color = ColorUtils.blendARGB(background, foreground, t.toFloat().coerceIn(0f, 1f))
            when (key) {
                "Clds" -> color
                "DfrC" -> Color.argb(
                    Color.alpha(c), abs(Color.red(c) - Color.red(color)),
                    abs(Color.green(c) - Color.green(color)), abs(Color.blue(c) - Color.blue(color))
                )

                else -> ColorUtils.setAlphaComponent(color, Color.alpha(c))
            }
        }
    }

    // Project tile faces away from the vanishing point.
    private fun extrude() {
        val size = (params.number("ExtS") * scale).roundToInt().coerceIn(1, maxOf(w, h))
        val depth = (params.number("ExtD") * scale).coerceIn(0.0, minOf(w, h).toDouble())
        val columns = (w + size - 1) / size
        val rows = (h + size - 1) / size
        val left = (w - columns * size) / 2
        val top = (h - rows * size) / 2
        val flat = params.flag("ExtF")
        val randomDepth = params.text("ExtR") == "Rndm"
        if (params.flag("ExtM")) pixels.fill(Color.BLACK)
        for (row in 0 until rows) {
            if (Thread.interrupted()) throw InterruptedException()
            for (col in 0 until columns) {
                val x = left + col * size
                val y = top + row * size
                val cx = x + size / 2
                val cy = y + size / 2
                val face = at(cx, cy)
                val height = depth * if (randomDepth) random.nextDouble() else gray(face) / 255.0
                val dx = ((cx * 2.0 / w - 1) * height).roundToInt()
                val dy = ((cy * 2.0 / h - 1) * height).roundToInt()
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

    private fun cells(key: String) {
        val tiles = key == "Tls "
        val size = when {
            tiles -> minOf(w, h) / params.number("TlNm").toInt().coerceAtLeast(1)
            else -> (params.number("ClSz") * scale).roundToInt()
        }.coerceIn(1, maxOf(w, h))
        val seed = random.nextInt()
        val distance = params.number("TlOf") * size / 100
        render { x, y, c ->
            val u = x / size
            val v = y / size
            if (tiles) {
                val hash = (u * 73856093 xor v * 19349663 xor seed) * 1111111111
                val dx = (hash and 255) / 127.5 - 1
                val dy = (hash ushr 8 and 255) / 127.5 - 1
                val px = x - (dx * distance).roundToInt()
                val py = y - (dy * distance).roundToInt()
                val color = when {
                    px / size == u && py / size == v -> at(px, py)
                    params.text("FlCl") == "FlFr" -> foreground
                    params.text("FlCl") == "FlIn" -> c xor 0x00ffffff
                    params.text("FlCl") == "FlUn" -> c
                    else -> background
                }
                ColorUtils.setAlphaComponent(color, Color.alpha(c))
            } else {
                var best = Double.MAX_VALUE
                var color = c
                for (j in v - 1..v + 1) for (i in u - 1..u + 1) {
                    val hash = (i * 73856093 xor j * 19349663 xor seed) * 1111111111
                    val px = i * size + (hash and 65535) % size
                    val py = j * size + (hash ushr 16) % size
                    val dx = (x - px).toDouble()
                    val dy = (y - py).toDouble()
                    val d = dx * dx + dy * dy
                    if (d < best) {
                        best = d
                        color = at(px, py)
                    }
                }
                if (Color.alpha(color) == 0) color = c
                if (key == "Pntl") {
                    val edge = (sqrt(best) - size * 0.5 + 0.5).toFloat().coerceIn(0f, 1f)
                    color = ColorUtils.blendARGB(color, background, edge)
                }
                ColorUtils.setAlphaComponent(color, Color.alpha(c))
            }
        }
    }

    companion object {
        val keys = setOf(
            "Cstm", "TrcC", "FndE", "Embs", "Dntr", "Dfs ", "Fct ", "Dspc", "SmrB",
            "Mdn ", "DstS", "RdlB", "Frgm", "AdNs", "Mztn", "NTSC", "Clds", "DfrC",
            "Fbrs", "Crst", "Pntl", "ClrH", "LnsF", "Wnd ", "Tls ", "Extr"
        )
    }
}