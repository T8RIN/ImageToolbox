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
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

// Approximate the global develop settings on the embedded RGB rendition. Local masks and
// camera-specific profiles require Adobe's raw processor, so prefer the saved raster when present.
internal fun PsdDescriptor.cameraRaw(pixels: IntArray, w: Int, h: Int, scale: Double) {
    fun percent(key: String) = number(key).coerceIn(-100.0, 100.0) / 100
    val exposure = 2.0.pow(number("Ex12").coerceIn(-5.0, 5.0) / 2.2)
    val contrast = percent("Cr12")
    val blacks = percent("Bk12")
    val shadows = percent("Sh12")
    val highlights = percent("Hi12")
    val whites = percent("Wh12")
    val haze = percent("Dhze")
    val temperature = percent("Temp")
    val tint = percent("Tint")
    val splits = listOf("PC_1", "PC_2", "PC_3").mapIndexed { i, key ->
        number(key, 25.0 * (i + 1)).coerceIn(0.0, 100.0) / 100
    }.sorted()
    val bands = listOf("PC_S", "PC_D", "PC_L", "PC_H").map(::percent)
    val tone = IntArray(256) { i ->
        val x = i / 255.0
        val y = 1 - x
        var parametric = bands.first()
        for (j in splits.indices) {
            val t = ((x - splits[j]) * 4 + 0.5).coerceIn(0.0, 1.0)
            parametric += (bands[j + 1] - bands[j]) * t * t * (3 - 2 * t)
        }
        // Keep shadow and highlight adjustments off the endpoints of the tone curve.
        val mid = 2 * x * y
        val value = x * exposure + parametric * x * y + contrast * mid * (2 * x - 1) / 3 +
                blacks * y * y * y / 2 + whites * x * x * x * x * (2 - exposure).coerceIn(
            0.5,
            1.5
        ) +
                mid * mid * (shadows * y * y + highlights * x * x) +
                haze * (x - 0.65) * 0.5
        (value * 255).roundToInt().coerceIn(0, 255)
    }
    val curves = arrayOf("Crv ", "CrvR", "CrvG", "CrvB").map { key ->
        val values = numbers(key)
        val points = if (values.size in 4..512 && values.size % 2 == 0 &&
            values.all { it in 0.0..255.0 }
        ) values.chunked(2).map { it[0].roundToInt() to it[1].roundToInt() } else emptyList()
        if (points.distinctBy { it.first }.size >= 2) PsdAdjustment.curve(points)
        else IntArray(256) { it }
    }
    val balance = doubleArrayOf(temperature + tint / 2, -tint, -temperature + tint / 2)
    val grading = listOf(
        Triple("STSH", "STSS", "CgSL"),
        Triple("CgMH", "CgMS", "CgML"),
        Triple("STHH", "STHS", "CgHL"),
        Triple("CgGH", "CgGS", "CgGL")
    ).map { [hue, saturation, luminance] ->
        val color = ColorUtils.HSLToColor(floatArrayOf(number(hue).mod(360.0).toFloat(), 1f, 0.5f))
        val amount = percent(saturation)
        val light = percent(luminance)
        DoubleArray(3) {
            val value = color ushr (16 - it * 8) and 255
            amount * (value - gray(color)) / 255 + light
        }
    }
    val pivot = percent("STB ") * 0.25
    val blend = number("CgBl", 50.0).coerceIn(0.0, 100.0) / 100
    val lut = Array(3) { channel ->
        IntArray(256) {
            val x = tone[it] / 255.0
            val t = (x + pivot).coerceIn(0.0, 1.0)
            val mid = (1 - abs(2 * t - 1)).pow(1 + 2 * blend)
            val color = grading[3][channel] + mid * grading[1][channel] +
                    (1 - mid) * ((1 - t) * grading[0][channel] + t * grading[2][channel])
            val value = x * (1 + balance[channel] * 0.3) + color * x * (1 - x)
            val index = (255 * value).roundToInt().coerceIn(0, 255)
            curves[0][curves[channel + 1][index]]
        }
    }
    val saturation = percent("Strt")
    val vibrance = percent("Vibr")
    val colors = "ROYGABPM"
    val centers = intArrayOf(0, 30, 60, 120, 180, 240, 270, 300, 360)
    val mixer = listOf("HA_", "SA_", "LA_").map { prefix ->
        val amounts = colors.map { percent(prefix + it) }
        FloatArray(360) { hue ->
            val i = centers.indexOfLast { it <= hue }
            val t = (hue - centers[i]).toDouble() / (centers[i + 1] - centers[i])
            (amounts[i] * (1 - t) + amounts[(i + 1) % amounts.size] * t).toFloat()
        }
    }
    val mix = saturation != 0.0 || vibrance != 0.0 || mixer.any { band -> band.any { it != 0f } }
    val hsl = FloatArray(3)
    val grain = percent("GRNA").coerceAtLeast(0.0)
    val random = Random(0)
    val vignette = percent("PCVA")
    for (i in pixels.indices) {
        if (i % w == 0 && Thread.interrupted()) throw InterruptedException()
        val input = pixels[i]
        val alpha = Color.alpha(input)
        if (alpha == 0) continue
        val x = (i % w + 0.5) * 2 / w - 1
        val y = (i / w + 0.5) * 2 / h - 1
        val amount = 1 + (x * x + y * y) * vignette / 2
        val noise = if (grain > 0) (random.nextDouble() - random.nextDouble()) * grain * 64 else 0.0
        val luminance = gray(input)
        fun channel(index: Int, value: Int): Int {
            val chroma = (value - luminance) * contrast / 4
            return ((lut[index][value] + chroma) * amount + noise).roundToInt().coerceIn(0, 255)
        }

        var rgb = Color.argb(
            alpha,
            channel(0, Color.red(input)),
            channel(1, Color.green(input)),
            channel(2, Color.blue(input))
        )
        if (mix) {
            ColorUtils.colorToHSL(rgb, hsl)
            val hue = hsl[0].toInt().mod(360)
            hsl[0] = (hsl[0] + mixer[0][hue] * 30).mod(360f)
            val boost = saturation + vibrance * (1 - hsl[1]) + mixer[1][hue]
            hsl[2] = (hsl[2] + mixer[2][hue] * hsl[1] * 0.5f).coerceIn(0f, 1f)
            hsl[1] = (hsl[1] * (1 + boost)).toFloat().coerceIn(0f, 1f)
            rgb = ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), alpha)
        }
        pixels[i] = rgb
    }
    fun detail(radius: Double, strength: Double) {
        if (strength == 0.0) return
        val size = (radius * scale).roundToInt().coerceIn(1, 128)
        val gray = ByteArray(pixels.size) {
            val c = pixels[it]
            ((Color.red(c) * 77 + Color.green(c) * 150 + Color.blue(c) * 29) shr 8).toByte()
        }
        val blurred = gray.copyOf().blur(w, h, size, 3)
        val mask = percent("ShpM") * 32
        for (i in pixels.indices) {
            val diff = (gray[i].toInt() and 255) - (blurred[i].toInt() and 255)
            if (abs(diff) < mask) continue
            val delta = (diff * strength).roundToInt()
            val c = pixels[i]
            pixels[i] = Color.argb(
                Color.alpha(c), (Color.red(c) + delta).coerceIn(0, 255),
                (Color.green(c) + delta).coerceIn(0, 255), (Color.blue(c) + delta).coerceIn(0, 255)
            )
        }
    }
    detail(number("ShpR", 1.0), percent("Shrp") - percent("LNR "))
    detail(3.0, percent("CrTx"))
    detail(15.0, percent("Cl12"))
}