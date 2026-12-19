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
import androidx.core.graphics.ColorUtils
import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

internal fun interface PsdAdjustment {
    fun color(input: Int): Int

    fun cmyk(input: Int): Int {
        val black = Color.alpha(input)
        val k = Color.red(color(Color.rgb(black, black, black)))
        return ColorUtils.setAlphaComponent(color(input), k)
    }

    fun apply(
        bitmap: Bitmap,
        info: PsdLayerInfo,
        opacity: Int,
        mask: PsdPixels?,
        left: Int,
        top: Int
    ) {
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            if (Thread.interrupted()) throw InterruptedException()
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            for (x in row.indices) {
                val input = row[x]
                val alpha = Color.alpha(input)
                if (alpha == 0) continue
                val amount = mask?.coverage(x - left, y - top, info) ?: 255
                if (amount == 0) continue
                val output = color(input)
                if ((output and 0xffffff) == (input and 0xffffff)) continue
                val blend = info.ranges?.coverage(output, input) ?: 255
                val weight = opacity * amount * blend / (255f * 255 * 255)
                val result =
                    if (weight == 1f) output else ColorUtils.blendARGB(input, output, weight)
                row[x] = ColorUtils.setAlphaComponent(result, alpha)
            }
            bitmap.setPixels(row, 0, row.size, 0, y, row.size, 1)
        }
    }

    companion object {
        private fun ByteBuffer.word() = short.toInt()

        fun read(key: String, data: ByteBuffer, mode: Int): PsdAdjustment? = try {
            with(data) {
                when (key) {
                    "nvrt" -> PsdAdjustment { it xor 0xffffff }
                    "thrs" -> {
                        val threshold = word()
                        object : PsdAdjustment {
                            override fun color(input: Int) =
                                if (gray(input) >= threshold) Color.WHITE else Color.BLACK

                            override fun cmyk(input: Int): Int {
                                val value = gray(input) * Color.alpha(input) / 255
                                return if (value >= threshold) Color.WHITE else 0xffffff
                            }
                        }
                    }

                    "post" -> {
                        val steps = word().coerceIn(2, 255) - 1
                        map { (it * (steps + 1) / 256) * 255.0 / steps }
                    }

                    "brit" -> brightness(word(), word(), true)
                    "CgEd" -> PsdDescriptor.read(data)?.let {
                        if (!it.contains("Brgh")) null else brightness(
                            it.number("Brgh").toInt(),
                            it.number("Cntr").toInt(),
                            it.flag("useLegacy")
                        )
                    }

                    "expA" -> {
                        require(word() == 1)
                        val exposure = 2.0.pow(float.toDouble().coerceIn(-20.0, 20.0))
                        val offset = float
                        val gamma = float.coerceIn(0.01f, 10f)
                        map {
                            val linear = (it / 255.0).pow(2.2)
                            255 * (linear * exposure + offset).coerceAtLeast(0.0)
                                .pow(1 / (2.2 * gamma))
                        }
                    }

                    "levl" -> {
                        require(word() == 2)
                        val tables = Array(5) {
                            val low = word()
                            val high = word()
                            val black = word()
                            val white = word()
                            val gamma = word().coerceIn(1, 999)
                            table {
                                val t = ((it - low).toDouble() / maxOf(1, high - low)).coerceIn(
                                    0.0,
                                    1.0
                                )
                                black + (white - black) * t.pow(100.0 / gamma)
                            }
                        }
                        curves(tables)
                    }

                    "curv" -> {
                        val mapped = get().toInt() != 0
                        require(word() == 1)
                        val channels = int
                        val tables = Array(5) { channel ->
                            when {
                                channels and (1 shl channel) == 0 -> IntArray(256) { it }
                                mapped -> IntArray(256) { get().toInt() and 255 }
                                else -> curve(List(word().also { require(it in 2..256) }) {
                                    val y = word()
                                    word() to y
                                })
                            }
                        }
                        curves(tables)
                    }

                    "mixr" -> {
                        require(word() == 1)
                        val mono = word() != 0
                        val matrix = Array(4) { IntArray(5) { word() } }
                        object : PsdAdjustment {
                            fun mix(input: Int, i: Int, cmyk: Boolean): Int {
                                val c = matrix[if (mono) 0 else i]
                                val k = if (cmyk) Color.alpha(input) * c[3] else 0
                                return ((Color.red(input) * c[0] + Color.green(input) * c[1] +
                                        Color.blue(input) * c[2] + k + 255 * c[4]) / 100).coerceIn(
                                    0,
                                    255
                                )
                            }

                            override fun color(input: Int) = Color.rgb(
                                mix(input, 0, false), mix(input, 1, false), mix(input, 2, false)
                            )

                            override fun cmyk(input: Int): Int {
                                val ink = input.inv()
                                val k = mix(ink, 3, true)
                                if (mono) return Color.argb(255 - k, 255, 255, 255)
                                return Color.argb(
                                    k,
                                    mix(ink, 0, true),
                                    mix(ink, 1, true),
                                    mix(ink, 2, true)
                                ).inv()
                            }
                        }
                    }

                    "hue2" -> hueSaturation()
                    "blwh" -> PsdDescriptor.read(data)?.blackAndWhite()
                    "vibA" -> PsdDescriptor.read(data)?.vibrance()
                    "selc" -> selectiveColor(mode == PsdReader.CMYK)
                    "blnc" -> colorBalance()
                    "grdm" -> gradientMap()
                    "phfl" -> photoFilter()
                    "clrL" -> {
                        require(word() == 1)
                        PsdDescriptor.read(data)?.bytes("profile")
                            ?.let { PsdColorProfile(it).rgbTable() }
                    }

                    else -> null
                }
            }
        } catch (_: BufferUnderflowException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

        private fun Double.byte() = roundToInt().coerceIn(0, 255)

        private fun table(transform: (Int) -> Double) = IntArray(256) { transform(it).byte() }

        fun map(transform: (Int) -> Double): PsdAdjustment {
            val lut = table(transform)
            return PsdAdjustment {
                Color.rgb(
                    lut[Color.red(it)],
                    lut[Color.green(it)],
                    lut[Color.blue(it)]
                )
            }
        }

        fun curves(tables: Array<IntArray>) = object : PsdAdjustment {
            override fun color(input: Int): Int {
                val master = tables[0]
                return Color.rgb(
                    master[tables[1][Color.red(input)]],
                    master[tables[2][Color.green(input)]],
                    master[tables[3][Color.blue(input)]]
                )
            }

            override fun cmyk(input: Int) =
                ColorUtils.setAlphaComponent(color(input), tables[0][tables[4][Color.alpha(input)]])
        }

        // Natural cubic spline through the points on the Photoshop curve.
        fun curve(points: List<Pair<Int, Int>>): IntArray {
            val stops = points.sortedBy { it.first }.distinctBy { it.first }
            val last = stops.lastIndex
            require(last >= 1 && stops.all { it.first in 0..255 && it.second in 0..255 })
            val x = stops.map { it.first.toDouble() }
            val y = stops.map { it.second.toDouble() }
            val values = spline(x, y, 256, 1.0)
            return table { values[it] }
        }

        fun spline(x: List<Double>, y: List<Double>, count: Int, step: Double): DoubleArray {
            val last = x.lastIndex
            val slope = DoubleArray(last + 1)
            val second = DoubleArray(last + 1)
            for (i in 1 until last) {
                val a = x[i] - x[i - 1]
                val b = x[i + 1] - x[i]
                val div = 2 * (a + b) - a * slope[i - 1]
                slope[i] = b / div
                second[i] = (6 * ((y[i + 1] - y[i]) / b - (y[i] - y[i - 1]) / a) -
                        a * second[i - 1]) / div
            }
            for (i in last - 1 downTo 1) second[i] -= slope[i] * second[i + 1]
            var i = 0
            return DoubleArray(count) { index ->
                val value = index * step
                while (i + 1 < last && x[i + 1] < value) i++
                val width = x[i + 1] - x[i]
                val t = ((value - x[i]) / width).coerceIn(0.0, 1.0)
                val s = 1 - t
                s * y[i] + t * y[i + 1] + width * width / 6 *
                        ((s * s * s - s) * second[i] + (t * t * t - t) * second[i + 1])
            }
        }

        private fun brightness(brightness: Int, contrast: Int, legacy: Boolean): PsdAdjustment {
            val c = contrast.coerceIn(-100, 100) / 100.0
            return map { value ->
                if (legacy) {
                    val factor = if (c > 0) 1 / (1 - c).coerceAtLeast(0.001) else 1 + c
                    (value + brightness - 127.5) * factor + 127.5
                } else {
                    val x =
                        1 - (1 - value / 255.0).pow(2.0.pow(brightness.coerceIn(-150, 150) / 80.0))
                    255 * (x + c * (1 + abs(c) / 2) * x * (1 - x) * (2 * x - 1))
                }
            }
        }

        private fun PsdDescriptor.blackAndWhite(): PsdAdjustment {
            val weights =
                listOf("Rd  ", "Yllw", "Grn ", "Cyn ", "Bl  ", "Mgnt").map { number(it) / 100 }
            val tint = if (flag("useTint")) color("tintColor") else null
            val luminosity = tint?.let(::gray) ?: 0
            return PsdAdjustment {
                val r = Color.red(it)
                val g = Color.green(it)
                val b = Color.blue(it)
                val low = minOf(r, g, b)
                val high = maxOf(r, g, b)
                val middle = r + g + b - low - high
                val primary = when (high) {
                    r -> 0
                    g -> 2
                    else -> 4
                }
                val secondary = when (low) {
                    r -> 3
                    g -> 5
                    else -> 1
                }
                val gray = (low + (high - middle) * weights[primary] +
                        (middle - low) * weights[secondary]).byte()
                if (tint == null) Color.rgb(gray, gray, gray) else {
                    fun component(value: Int) = (gray + value - luminosity).coerceIn(0, 255)
                    Color.rgb(
                        component(Color.red(tint)),
                        component(Color.green(tint)),
                        component(Color.blue(tint))
                    )
                }
            }
        }

        private fun ByteBuffer.hueSaturation(): PsdAdjustment {
            require(word() == 2)
            val colorize = word() != 0
            val tint = IntArray(3) { word() }
            val master = IntArray(3) { word() }
            val bands = List(6) { IntArray(7) { word() } }
                .filter { it[4] != 0 || it[5] != 0 || it[6] != 0 }
            val hsl = FloatArray(3)
            return PsdAdjustment { input ->
                ColorUtils.colorToHSL(input, hsl)
                var hue = master[0].toFloat()
                var saturation = 0f
                var lightness = 0f
                for (band in bands) {
                    val t = (hsl[0] - band[0]).mod(360f)
                    val a = (band[1] - band[0]).mod(360)
                    val b = (band[2] - band[0]).mod(360)
                    val c = (band[3] - band[0]).mod(360)
                    val amount = when {
                        t >= c -> 0f
                        t < a -> t / a
                        t <= b -> 1f
                        else -> (c - t) / (c - b)
                    }
                    hue += amount * band[4]
                    saturation += amount * band[5]
                    lightness += amount * band[6]
                }
                fun saturate(amount: Float) {
                    val factor = if (amount > 0) 1 / (1 - amount / 100).coerceAtLeast(0.001f)
                    else 1 + amount / 100
                    hsl[1] = (hsl[1] * factor).coerceIn(0f, 1f)
                }
                if (colorize) {
                    hsl[0] = tint[0].mod(360).toFloat()
                    hsl[1] = tint[1].coerceIn(0, 100) / 100f
                    val amount = tint[2].coerceIn(-100, 100) / 100f
                    hsl[2] = hsl[2] * (1 - abs(amount)) + maxOf(amount, 0f)
                    lightness = 0f
                } else {
                    hsl[0] = (hsl[0] + hue).mod(360f)
                    saturate(saturation)
                    if (lightness != 0f) {
                        val chroma = (1 - abs(2 * hsl[2] - 1)) * hsl[1]
                        hsl[2] = (hsl[2] + chroma * lightness.coerceIn(-100f, 100f) / 200).coerceIn(
                            0f,
                            1f
                        )
                    }
                    saturate(master[1].toFloat())
                    lightness = master[2].toFloat()
                }
                val result = ColorUtils.HSLToColor(hsl)
                val end = if (lightness > 0) Color.WHITE else Color.BLACK
                ColorUtils.blendARGB(result, end, abs(lightness).coerceAtMost(100f) / 100)
            }
        }

        private fun PsdDescriptor.vibrance(): PsdAdjustment {
            val vibrance = number("vibrance") / 100
            val saturation = number("Strt") / 100
            return PsdAdjustment {
                val r = Color.red(it)
                val g = Color.green(it)
                val b = Color.blue(it)
                val gray = gray(it)
                val high = maxOf(r, g, b)
                val chroma = high - minOf(r, g, b)
                val factor = 1 + saturation + vibrance * (1 - chroma / 255.0)
                fun channel(value: Int) =
                    if (value == high && vibrance > 0 && saturation == 0.0) value
                    else (gray + (value - gray) * factor).byte()
                Color.rgb(channel(r), channel(g), channel(b))
            }
        }

        private fun ByteBuffer.selectiveColor(cmyk: Boolean): PsdAdjustment {
            require(word() == 1)
            val relative = word() == 0
            val settings = Array(10) { IntArray(4) { word() } }
            val weights = DoubleArray(10)
            return PsdAdjustment {
                val r = Color.red(it)
                val g = Color.green(it)
                val b = Color.blue(it)
                val low = minOf(r, g, b)
                val high = maxOf(r, g, b)
                val mid = r + g + b - low - high
                weights[1] = if (high == r) (high - mid).toDouble() else 0.0
                weights[2] = if (low == b) (mid - low).toDouble() else 0.0
                weights[3] = if (high == g) (high - mid).toDouble() else 0.0
                weights[4] = if (low == r) (mid - low).toDouble() else 0.0
                weights[5] = if (high == b) (high - mid).toDouble() else 0.0
                weights[6] = if (low == g) (mid - low).toDouble() else 0.0
                weights[7] = maxOf(0.0, 2.0 * low - 255)
                weights[8] = 255 - abs(high + low - 255.0)
                weights[9] = maxOf(0.0, 255 - 2.0 * high)
                fun channel(value: Int, index: Int): Int {
                    val x = value / 255.0
                    var result = value.toDouble()
                    for (i in 1..9) {
                        if (weights[i] == 0.0) continue
                        val k = settings[i][3] / 100.0
                        val change = if (cmyk) -settings[i][index] / 100.0
                        else -(settings[i][index] / 100.0 * (1 + k) + k)
                        val delta = if (relative) change * (1 - x) else change
                        result += weights[i] * delta.coerceIn(-x, 1 - x)
                    }
                    return result.byte()
                }

                val alpha = if (cmyk) channel(Color.alpha(it), 3) else 255
                Color.argb(alpha, channel(r, 0), channel(g, 1), channel(b, 2))
            }
        }

        private fun ByteBuffer.colorBalance(): PsdAdjustment {
            val shifts = Array(3) { IntArray(3) { word() } }
            val preserve = get().toInt() != 0
            val hsl = FloatArray(3)
            return PsdAdjustment {
                ColorUtils.colorToHSL(it, hsl)
                val light = hsl[2]
                val shadows = ((0.42 - light) / 0.25).coerceIn(0.0, 1.0)
                val highlights = ((light - 0.58) / 0.25).coerceIn(0.0, 1.0)
                fun shift(value: Int, index: Int) = (value + 1.785 * (shadows * shifts[0][index] +
                        (1 - shadows - highlights) * shifts[1][index] + highlights * shifts[2][index])).byte()

                val result = Color.rgb(
                    shift(Color.red(it), 0),
                    shift(Color.green(it), 1),
                    shift(Color.blue(it), 2)
                )
                if (!preserve) result else {
                    ColorUtils.colorToHSL(result, hsl)
                    hsl[2] = light
                    ColorUtils.HSLToColor(hsl)
                }
            }
        }

        private fun ByteBuffer.photoFilter(): PsdAdjustment {
            require(word() == 2)
            val color = when (word()) {
                0 -> {
                    fun channel() = (word() and 65535) shr 8
                    Color.rgb(channel(), channel(), channel())
                }

                7 -> ColorUtils.LABToColor(word() / 100.0, word() / 100.0, word() / 100.0)
                else -> throw IllegalArgumentException()
            }
            position(12)
            val density = int.coerceIn(0, 100) / 100f
            val preserve = get().toInt() != 0
            return PsdAdjustment {
                fun filter(channel: Int, tint: Int) =
                    (channel * (1 - density + density * tint / 255)).roundToInt()

                val tinted = Color.rgb(
                    filter(Color.red(it), Color.red(color)),
                    filter(Color.green(it), Color.green(color)),
                    filter(Color.blue(it), Color.blue(color))
                )
                val scale = if (preserve) gray(it).toDouble() / maxOf(1, gray(tinted)) else 1.0
                Color.rgb(
                    (Color.red(tinted) * scale).byte(), (Color.green(tinted) * scale).byte(),
                    (Color.blue(tinted) * scale).byte()
                )
            }
        }

        private fun ByteBuffer.gradientMap(): PsdAdjustment {
            val version = word()
            require(version == 1 || version == 3)
            val reverse = get().toInt() != 0
            get()
            val perceptual = version == 3 && int == 0x50657263
            val length = int
            require(length in 0..remaining() / 2)
            position(position() + length * 2)
            val stops = List(word().also { require(it in 2..256) }) {
                val location = int.coerceIn(0, 4096)
                int
                require(word() == 0)
                fun component() = (word() and 65535) / 257
                val color = Color.rgb(component(), component(), component())
                int
                location to color
            }.sortedBy { it.first }
            val lab = DoubleArray(3)
            val labs =
                stops.map { stop -> DoubleArray(3).also { ColorUtils.colorToLAB(stop.second, it) } }
            val colors = IntArray(256) { i ->
                val x = (if (reverse) 255 - i else i) * 4096 / 255
                val a = stops.lastOrNull { it.first <= x } ?: stops.first()
                val b = stops.firstOrNull { it.first >= x } ?: stops.last()
                val t = (x - a.first).toFloat() / maxOf(1, b.first - a.first)
                val fraction = t.coerceIn(0f, 1f)
                if (perceptual) {
                    val amount = fraction.toDouble()
                    ColorUtils.blendLAB(
                        labs[stops.indexOf(a)],
                        labs[stops.indexOf(b)],
                        amount * amount * (3 - 2 * amount),
                        lab
                    )
                    ColorUtils.LABToColor(lab[0], lab[1], lab[2])
                } else ColorUtils.blendARGB(a.second, b.second, fraction)
            }
            return PsdAdjustment { colors[gray(it)] }
        }
    }
}