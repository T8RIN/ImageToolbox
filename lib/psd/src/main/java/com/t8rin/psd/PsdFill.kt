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

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import com.t8rin.psd.PsdColorProfile.Companion.lookup
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal fun interface PsdFill {
    fun color(x: Int, y: Int): Int

    companion object {
        fun create(
            effect: PsdDescriptor,
            width: Int,
            height: Int,
            scale: Double,
            patterns: Map<String, PsdPattern>,
            mode: Int = PsdReader.RGB,
            grayCurve: FloatArray? = null,
            cmyk: PsdColorProfile.CmykTable? = null,
            alignment: Rect? = null,
            srgb: Boolean = false
        ): PsdFill? {
            val gradient = effect.child("Grad")
            val pattern = effect.child("Ptrn")
            val type = effect.text("PntT")
            if (type == null && gradient == null && pattern == null || type == "SClr") {
                val color = effect.color() ?: return null
                return PsdFill { _, _ -> color }
            }
            val angle = effect.number("Angl") * PI / 180
            val dx = cos(angle)
            val dy = -sin(angle)
            val factor = effect.number("Scl ", 100.0).coerceIn(1.0, 10000.0) / 100
            if (pattern != null) {
                val tile = patterns[pattern.text("Idnt")] ?: return null
                val phase = effect.child("phase")
                val left = phase?.number("Hrzn") ?: 0.0
                val top = phase?.number("Vrtc") ?: 0.0
                return PsdFill { x, y ->
                    val u = x / scale - left
                    val v = y / scale - top
                    val tx = (u * dx + v * dy) / factor
                    val ty = (v * dx - u * dy) / factor
                    val x0 = floor(tx).toInt()
                    val y0 = floor(ty).toInt()
                    if (factor <= 1) tile[x0, y0] else {
                        val fx = (tx - x0).toFloat()
                        ColorUtils.blendARGB(
                            ColorUtils.blendARGB(tile[x0, y0], tile[x0 + 1, y0], fx),
                            ColorUtils.blendARGB(tile[x0, y0 + 1], tile[x0 + 1, y0 + 1], fx),
                            (ty - y0).toFloat()
                        )
                    }
                }
            }
            if (gradient == null) return null
            val colors = gradient.list("Clrs").sortedBy { it.number("Lctn") }
            val opacity = gradient.list("Trns").sortedBy { it.number("Lctn") }
            val table = IntArray(4097)
            val noise = colors.isEmpty()
            if (noise) {
                if (gradient.text("GrdF") != "ClNs") return null
                gradient.noise(table, mode, srgb)
            }
            val method = effect.text("gradientsInterpolationMethod")
                ?: effect.text("gs99")?.takeUnless { it == "Gcls" }
            val classicStroke = type == "GrFl" && method == null && effect.text("Type") == "Lnr " &&
                    opacity.size > 2
            val smooth = when {
                method != null || alignment != null || classicStroke -> 0.5f
                effect.text("PntT") == "GrFl" -> 1f
                else -> 0f
            } * (gradient.number("Intr") / 4096).coerceIn(0.0, 1.0).toFloat()

            // Classic gradients use the neighbouring stops as tangents for colour and opacity.
            fun tangent(previous: Double, start: Double, end: Double, following: Double, t: Float) =
                smooth * t * (1 - t) * ((start - previous) * (1 - t) - (following - end) * t)

            interpolate(colors, classicStroke) { i, next, a, b, t ->
                val amount = t + smooth * t * (1 - t) * (2 * t - 1)
                val first = a.child("Clr ")
                val last = b.child("Clr ")
                fun channel(key: String): Float {
                    val start = first?.number(key) ?: 0.0
                    val end = last?.number(key) ?: 0.0
                    val linear = start + amount * (end - start)
                    if (alignment == null && !classicStroke || smooth == 0f ||
                        colors.size < 3 || next == 0
                    ) return linear.toFloat()
                    val previous = colors.getOrNull(next - 2)?.child("Clr ")?.number(key) ?: start
                    val following = colors.getOrNull(next + 1)?.child("Clr ")?.number(key) ?: end
                    return (linear + tangent(previous, start, end, following, t)).toFloat()
                }

                fun rgb(r: Float, g: Float, b: Float): Int {
                    fun byte(value: Float) = (value * 255).roundToInt().coerceIn(0, 255)
                    return Color.rgb(byte(r), byte(g), byte(b))
                }
                table[i] = when {
                    first?.contains("Gry ") == true && last?.contains("Gry ") == true -> {
                        val gray = 1 - channel("Gry ") / 100
                        rgb(gray, gray, gray)
                    }

                    first?.contains("Lmnc") == true && last?.contains("Lmnc") == true ->
                        labToRgb(
                            channel("Lmnc") / 100,
                            (channel("A   ") + 128) / 255,
                            (channel("B   ") + 128) / 255,
                            ::rgb
                        )

                    first?.contains("Cyn ") == true && last?.contains("Cyn ") == true -> {
                        fun ink(key: String) = 1 - channel(key).coerceIn(0f, 100f) / 100
                        val c = ink("Cyn ")
                        val m = ink("Mgnt")
                        val y = ink("Ylw ")
                        val k = ink("Blck")
                        val lab = cmyk?.convert(c, m, y, k)
                        if (lab == null) rgb(c * k, m * k, y * k)
                        else labToRgb(lab[0], lab[1], lab[2], ::rgb)
                    }

                    method == "Lnr " || method == "Perc" || method == "Smoo" ->
                        mixRgb(
                            a.color() ?: Color.BLACK,
                            b.color() ?: Color.WHITE,
                            amount,
                            method != "Lnr "
                        )

                    (alignment != null || classicStroke) && colors.size >= 4 &&
                            first?.contains("Rd  ") == true && last?.contains("Rd  ") == true ->
                        rgb(channel("Rd  ") / 255, channel("Grn ") / 255, channel("Bl  ") / 255)

                    else -> ColorUtils.blendARGB(
                        a.color() ?: Color.BLACK,
                        b.color() ?: Color.WHITE,
                        amount
                    )
                }
            }
            // Grayscale stops are ink percentages in the document profile.
            if (grayCurve != null && colors.firstOrNull()?.child("Clr ")
                    ?.contains("Gry ") == true
            ) {
                for (i in table.indices) {
                    val linear = grayCurve.lookup(Color.red(table[i]) / 255f)
                    val value = (srgb(linear) * 255).roundToInt().coerceIn(0, 255)
                    table[i] = Color.rgb(value, value, value)
                }
            }
            interpolate(opacity, classicStroke) { i, next, a, b, t ->
                val amount = t + smooth * t * (1 - t) * (2 * t - 1)
                val mix = if (alignment == null && !classicStroke) t else amount
                val start = a.number("Opct")
                val end = b.number("Opct")
                var alpha = start * (1 - mix) + end * mix
                if (classicStroke && next > 0) {
                    val previous = opacity.getOrNull(next - 2)?.number("Opct") ?: start
                    val following = opacity.getOrNull(next + 1)?.number("Opct") ?: end
                    alpha += tangent(previous, start, end, following, t)
                }
                table[i] = ColorUtils.setAlphaComponent(
                    table[i],
                    (alpha * 255 / 100).roundToInt().coerceIn(0, 255)
                )
            }
            if (effect.contains("GlwT")) return PsdFill { coverage, _ ->
                table[(255 - coverage.coerceIn(0, 255)) * 4096 / 255]
            }
            val offset = effect.child("Ofst")
            val bounds = alignment?.takeUnless { it.isEmpty } ?: Rect(0, 0, width, height)
            val style = effect.text("Type")
            val radial = style == "Rdl " && alignment != null && type == null
            fun position(value: Double) = if (radial) floor(value / scale) * scale else value
            val cx = position(
                bounds.left + bounds.width() * (0.5 + (offset?.number("Hrzn") ?: 0.0) / 100)
            )
            val cy = position(
                bounds.top + bounds.height() * (0.5 + (offset?.number("Vrtc") ?: 0.0) / 100)
            )
            val radius = minOf(bounds.width() / abs(dx), bounds.height() / abs(dy)) * factor / 2
            val length = 2 * (position(radius).takeIf { it > 0.0 } ?: radius)
            // A reflected gradient runs from its centre to a pixel endpoint in document space.
            val endX = floor((cx + dx * length / 2) / scale) * scale - cx
            val endY = floor((cy + dy * length / 2) / scale) * scale - cy
            val squared = endX * endX + endY * endY
            val reverse = effect.flag("Rvrs")
            val aligned = alignment != null || method != null || classicStroke ||
                    type == "GrFl" && noise
            val center = if (radial || aligned && style == "Lnr ") 0.0 else 0.5
            return PsdFill { x, y ->
                val u = (x + center - cx) / length
                val v = (y + center - cy) / length
                val t = when (style) {
                    "Rdl " -> hypot(u, v) * 2
                    "Rflc" -> if (squared > 0) {
                        abs((x + 0.5 - cx) * endX + (y + 0.5 - cy) * endY) / squared
                    } else abs(u * dx + v * dy) * 2
                    "Angl" -> ((atan2(-v, u) - angle) / (2 * PI)).mod(1.0)
                    "Dmnd" -> (abs(u * dx + v * dy) + abs(v * dx - u * dy)) * 2
                    else -> 0.5 + u * dx + v * dy
                }
                val position = t.coerceIn(0.0, 1.0) * table.lastIndex
                if (noise) {
                    table[(if (reverse) table.lastIndex - position else position).toInt()]
                } else {
                    val index = position.roundToInt()
                    table[if (reverse) table.lastIndex - index else index]
                }
            }
        }

        private fun mixRgb(start: Int, end: Int, t: Float, perceptual: Boolean): Int {
            fun mix(a: Float, b: Float) = a + t * (b - a)
            fun byte(value: Float) = (srgb(value) * 255).roundToInt().coerceIn(0, 255)
            val r = linear(Color.red(start))
            val g = linear(Color.green(start))
            val b = linear(Color.blue(start))
            val red = linear(Color.red(end))
            val green = linear(Color.green(end))
            val blue = linear(Color.blue(end))
            if (!perceptual) return Color.rgb(
                byte(mix(r, red)),
                byte(mix(g, green)),
                byte(mix(b, blue))
            )

            // Oklab interpolation commutes with the final linear transform of the LMS cube roots.
            fun component(x: Float, y: Float, z: Float): Float {
                val value = mix(cbrt(x * r + y * g + z * b), cbrt(x * red + y * green + z * blue))
                return value * value * value
            }

            val l = component(0.41222147f, 0.53633254f, 0.05144599f)
            val m = component(0.2119035f, 0.6806995f, 0.10739696f)
            val s = component(0.08830246f, 0.28171885f, 0.6299787f)
            return Color.rgb(
                byte(4.0767417f * l - 3.3077116f * m + 0.23096994f * s),
                byte(-1.268438f * l + 2.6097574f * m - 0.3413194f * s),
                byte(-0.00419609f * l - 0.7034186f * m + 1.7076147f * s)
            )
        }

        // Noise gradients have a seed and channel limits instead of explicit color stops.
        private fun PsdDescriptor.noise(table: IntArray, mode: Int, srgb: Boolean) {
            val seed = number("RndS").toInt()
            val model = text("ClrS")
            val count = if (flag("ShTr")) 4 else 3
            val low = numbers("Mnm ")
            val high = numbers("Mxm ")
            val minimum = DoubleArray(count) {
                low.getOrNull(it)?.takeIf { v -> v.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
            }
            val range = DoubleArray(count) {
                val max = high.getOrNull(it)?.takeIf { v -> v.isFinite() } ?: 100.0
                max.coerceIn(minimum[it], 100.0) - minimum[it]
            }
            val roughness = (number("Smth", 2048.0) / 4096).coerceIn(0.0, 1.0)
            val channels = Array(count) { DoubleArray(table.lastIndex) }
            if (range.any { it > 0 }) noiseWaves(channels, seed, roughness)
            val restrict = flag("VctC")
            // Lab noise in an sRGB document uses the D65 white point, unlike Lab colour stops.
            val convert =
                if (Build.VERSION.SDK_INT >= 26 && !srgb) noiseConversion(model, mode) else null
            val hsv = FloatArray(3)
            for (i in 0 until table.lastIndex) {
                // Restrict the vector in the gradient's own colour space before applying limits.
                val lengthSquared = if (restrict) channels.sumOf { it[i] * it[i] } else 0.0
                val scale = if (lengthSquared > 0.25) 0.5 / sqrt(lengthSquared) else 1.0
                for ([channel, values] in channels.withIndex()) {
                    val value = (0.5 + values[i] * scale).coerceIn(0.0, 1.0)
                    values[i] = (minimum[channel] + range[channel] * value) / 100
                }
                val x = channels[0][i]
                val y = channels[1][i]
                val z = channels[2][i]
                val alpha = ((channels.getOrNull(3)?.get(i) ?: 1.0) * 255).roundToInt()
                val sampled = when (model) {
                    "HSBl" -> {
                        hsv[0] = (x * 360).toFloat()
                        hsv[1] = y.toFloat()
                        hsv[2] = z.toFloat()
                        Color.HSVToColor(hsv)
                    }

                    "LbCl" -> when {
                        mode == PsdReader.GRAYSCALE -> {
                            val lightness = (x * 255).roundToInt()
                            Color.rgb(lightness, lightness, lightness)
                        }

                        convert != null -> convert(
                            (x * 100).toFloat(),
                            (y * 255 - 128).toFloat(),
                            (z * 255 - 128).toFloat()
                        )

                        else -> ColorUtils.LABToColor(x * 100, y * 255 - 128, z * 255 - 128)
                    }
                    else -> Color.rgb(
                        (x * 255).roundToInt(),
                        (y * 255).roundToInt(),
                        (z * 255).roundToInt()
                    )
                }
                val rgb = when {
                    model == "LbCl" -> sampled
                    mode == PsdReader.GRAYSCALE -> {
                        val lightness = gray(sampled)
                        Color.rgb(lightness, lightness, lightness)
                    }

                    convert != null -> convert(
                        Color.red(sampled) / 255f,
                        Color.green(sampled) / 255f,
                        Color.blue(sampled) / 255f
                    )

                    else -> sampled
                }
                table[i] = ColorUtils.setAlphaComponent(rgb, alpha)
            }
            // Stop gradients include the endpoint, noise gradients have 4096 bins.
            table[table.lastIndex] = table[table.lastIndex - 1]
        }

        // Photoshop noise model measured by Patchy (Seth A. Robinson):
        // https://github.com/SethRobinson/Patchy/blob/main/docs/gradients.md#noise-gradients
        private fun noiseWaves(channels: Array<DoubleArray>, seed: Int, roughness: Double) {
            var state = seed.toUInt().toLong()
            fun next(): Double {
                state = state * 16807 % Int.MAX_VALUE
                return state.toDouble() / Int.MAX_VALUE
            }

            val persistence = (0.2 + 0.7 * roughness).pow(0.15)
            val weights = DoubleArray(4)
            var amplitude = 1.0
            var step = 2 * PI * 0.12 / channels.first().size
            repeat(51) {
                // Park–Miller draws four amplitudes and four phases even without alpha.
                for (i in weights.indices) weights[i] = amplitude * (0.5 - next())
                val twiceCos = 2 * cos(step)
                for (i in weights.indices) {
                    val phase = 2 * PI * next()
                    val values = channels.getOrNull(i) ?: continue
                    // sin(x + step) + sin(x - step) = 2 cos(step) sin(x)
                    var previous = weights[i] * sin(phase - step)
                    var current = weights[i] * sin(phase)
                    for (j in values.indices) {
                        values[j] += current
                        val following = twiceCos * current - previous
                        previous = current
                        current = following
                    }
                }
                amplitude *= persistence
                step *= 1.18
            }
        }

        // A noise descriptor carries no working profile. Use Adobe RGB for cross-model
        // conversions and keep RGB and HSB stops in their original space in RGB documents.
        @RequiresApi(26)
        private fun noiseConversion(model: String?, mode: Int): ((Float, Float, Float) -> Int)? {
            if (mode == PsdReader.GRAYSCALE || model != "LbCl" && mode == PsdReader.RGB) return null
            val input =
                if (model == "LbCl") ColorSpace.Named.CIE_LAB else ColorSpace.Named.ADOBE_RGB
            val output =
                if (mode == PsdReader.RGB) ColorSpace.Named.ADOBE_RGB else ColorSpace.Named.SRGB
            val connector = ColorSpace.connect(ColorSpace.get(input), ColorSpace.get(output))
            val color = FloatArray(3)
            return { r, g, b ->
                color[0] = r
                color[1] = g
                color[2] = b
                connector.transform(color)
                Color.rgb(color[0], color[1], color[2])
            }
        }

        private inline fun interpolate(
            stops: List<PsdDescriptor>,
            rightMidpoint: Boolean,
            write: (Int, Int, PsdDescriptor, PsdDescriptor, Float) -> Unit
        ) {
            if (stops.isEmpty()) return
            var next = 0
            for (i in 0..4096) {
                while (next < stops.lastIndex && stops[next].number("Lctn") < i) next++
                val a = stops[maxOf(next - 1, 0)]
                val b = stops[next]
                val start = a.number("Lctn")
                val end = b.number("Lctn")
                val t = if (end > start) ((i - start) / (end - start)).coerceIn(0.0, 1.0) else 1.0
                val stop = if (rightMidpoint) b else a
                val mid = (stop.number("Mdpn", 50.0) / 100).coerceIn(0.01, 0.99)
                val value = if (t < mid) t / (2 * mid) else 0.5 + (t - mid) / (2 * (1 - mid))
                write(i, next, a, b, value.toFloat())
            }
        }
    }
}

internal inline fun PsdFill.draw(
    canvas: Canvas,
    bounds: Rect,
    paint: Paint,
    padding: Int = 0,
    coverage: (Int, Int) -> Int = { _, _ -> 255 }
) {
    val width = bounds.width()
    val strip = createBitmap(width, minOf(64, bounds.height()))
    val pixels = IntArray(width * strip.height)
    val src = Rect(0, 0, width, 0)
    val dst = Rect()
    try {
        for (top in 0 until bounds.height() step strip.height) {
            if (Thread.interrupted()) throw InterruptedException()
            src.bottom = minOf(strip.height, bounds.height() - top)
            for (y in top until top + src.bottom) {
                for (x in 0 until width) {
                    val alpha = coverage(x, y)
                    val color =
                        if (alpha == 0) 0 else color(x - padding, y - padding)
                    pixels[(y - top) * width + x] = (color and 0xffffff) or
                            ((alpha * Color.alpha(color) / 255) shl 24)
                }
            }
            strip.setPixels(pixels, 0, width, 0, 0, width, src.bottom)
            dst.set(src)
            dst.offset(bounds.left, top + bounds.top)
            canvas.drawBitmap(strip, src, dst, paint)
        }
    } finally {
        strip.recycle()
    }
}