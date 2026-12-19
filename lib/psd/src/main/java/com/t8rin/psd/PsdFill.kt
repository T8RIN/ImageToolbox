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
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal fun interface PsdFill {
    fun color(x: Int, y: Int): Int

    companion object {
        fun create(
            effect: PsdDescriptor,
            width: Int,
            height: Int,
            scale: Double,
            patterns: Map<String, PsdPattern>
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
                    val u = (x + 0.5) / scale - left
                    val v = (y + 0.5) / scale - top
                    tile[floor((u * dx + v * dy) / factor).toInt(), floor((v * dx - u * dy) / factor).toInt()]
                }
            }
            if (gradient == null) return null
            val colors = gradient.list("Clrs").sortedBy { it.number("Lctn") }
            val opacity = gradient.list("Trns").sortedBy { it.number("Lctn") }
            val table = IntArray(4097)
            if (colors.isEmpty()) {
                if (gradient.text("GrdF") != "ClNs") return null
                gradient.noise(table)
            }
            interpolate(colors) { i, a, b, amount ->
                table[i] =
                    ColorUtils.blendARGB(a.color() ?: Color.BLACK, b.color() ?: Color.WHITE, amount)
            }
            interpolate(opacity) { i, a, b, amount ->
                val alpha = a.number("Opct") * (1 - amount) + b.number("Opct") * amount
                table[i] = ColorUtils.setAlphaComponent(
                    table[i],
                    (alpha * 255 / 100).roundToInt().coerceIn(0, 255)
                )
            }
            val offset = effect.child("Ofst")
            val cx = width * (0.5 + (offset?.number("Hrzn") ?: 0.0) / 100)
            val cy = height * (0.5 + (offset?.number("Vrtc") ?: 0.0) / 100)
            val length = minOf(width / abs(dx), height / abs(dy)) * factor
            val style = effect.text("Type")
            val reverse = effect.flag("Rvrs")
            return PsdFill { x, y ->
                val u = (x + 0.5 - cx) / length
                val v = (y + 0.5 - cy) / length
                val t = when (style) {
                    "Rdl " -> hypot(u, v) * 2
                    "Rflc" -> abs(u * dx + v * dy) * 2
                    "Angl" -> ((atan2(-v, u) - angle) / (2 * PI)).mod(1.0)
                    "Dmnd" -> (abs(u * dx + v * dy) + abs(v * dx - u * dy)) * 2
                    else -> 0.5 + u * dx + v * dy
                }
                val index = (t.coerceIn(0.0, 1.0) * 4096).roundToInt()
                table[if (reverse) 4096 - index else index]
            }
        }

        // Noise gradients have a seed and channel limits instead of explicit color stops.
        private fun PsdDescriptor.noise(table: IntArray) {
            val random = Random(number("RndS").toInt())
            val low = numbers("Mnm ")
            val high = numbers("Mxm ")
            val roughness = (number("Smth", 2048.0) / 4096).coerceIn(0.0, 1.0)
            val channels = Array(if (flag("ShTr")) 4 else 3) { DoubleArray(table.size) }
            for ([channel, values] in channels.withIndex()) {
                val min =
                    low.getOrNull(channel)?.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
                val max =
                    high.getOrNull(channel)?.takeIf { it.isFinite() }?.coerceIn(min, 100.0) ?: 100.0
                values[0] = random.nextDouble()
                values[table.lastIndex] = random.nextDouble()
                var step = table.lastIndex / 2
                var amplitude = roughness
                while (step > 0) {
                    for (i in step until table.lastIndex step 2 * step) {
                        val mean = (values[i - step] + values[i + step]) / 2
                        values[i] =
                            (mean + (2 * random.nextDouble() - 1) * amplitude).coerceIn(0.0, 1.0)
                    }
                    amplitude *= sqrt(roughness)
                    step /= 2
                }
                val start = values.min()
                val range = values.max() - start
                for (i in values.indices) {
                    val t = if (range > 0) (values[i] - start) / range else values[i]
                    values[i] = (min + (max - min) * t) / 100
                }
            }
            val model = text("ClrS")
            val restrict = flag("VctC")
            val hsv = FloatArray(3)
            for (i in table.indices) {
                val x = channels[0][i]
                val y = channels[1][i]
                val z = channels[2][i]
                val alpha = ((channels.getOrNull(3)?.get(i) ?: 1.0) * 255).roundToInt()
                val rgb = when (model) {
                    "HSBl" -> {
                        hsv[0] = (x * 360).toFloat()
                        hsv[1] = y.toFloat()
                        hsv[2] = z.toFloat()
                        Color.HSVToColor(hsv)
                    }

                    "LbCl" -> ColorUtils.LABToColor(x * 100, y * 255 - 128, z * 255 - 128)
                    else -> Color.rgb(
                        (x * 255).roundToInt(),
                        (y * 255).roundToInt(),
                        (z * 255).roundToInt()
                    )
                }
                val color = if (restrict) {
                    Color.colorToHSV(rgb, hsv)
                    hsv[1] = hsv[1].coerceAtMost(0.8f)
                    Color.HSVToColor(hsv)
                } else rgb
                table[i] = ColorUtils.setAlphaComponent(color, alpha)
            }
        }

        private inline fun interpolate(
            stops: List<PsdDescriptor>,
            write: (Int, PsdDescriptor, PsdDescriptor, Float) -> Unit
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
                val mid = (a.number("Mdpn", 50.0) / 100).coerceIn(0.01, 0.99)
                val value = if (t < mid) t / (2 * mid) else 0.5 + (t - mid) / (2 * (1 - mid))
                write(i, a, b, value.toFloat())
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