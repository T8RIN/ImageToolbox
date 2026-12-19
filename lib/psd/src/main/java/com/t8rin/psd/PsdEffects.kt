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
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import androidx.core.graphics.BlendModeCompat
import androidx.core.graphics.PaintCompat
import androidx.core.graphics.createBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Dividing by a channel is equivalent to applying Color Dodge to its inverse.
private val inverse by lazy {
    ColorMatrixColorFilter(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

internal fun Paint.setPsdBlend(mode: String?) {
    val blend = when (mode) {
        "scrn", "Scrn", "screen" -> BlendModeCompat.SCREEN
        "dark", "Drkn", "darken" -> BlendModeCompat.DARKEN
        "lite", "Lghn", "lighten" -> BlendModeCompat.LIGHTEN
        "over", "Ovrl", "overlay" -> BlendModeCompat.OVERLAY
        "lddg", "linearDodge" -> BlendModeCompat.PLUS
        "mul ", "Mltp", "multiply" -> when {
            Build.VERSION.SDK_INT >= 29 -> BlendModeCompat.MULTIPLY
            // Legacy PorterDuff multiply clears transparent parts of an effect strip.
            mode == "mul " -> BlendModeCompat.MODULATE
            else -> BlendModeCompat.SRC_OVER
        }

        else -> if (Build.VERSION.SDK_INT >= 29) {
            when (mode) {
                "fdiv", "div ", "CDdg", "colorDodge" -> BlendModeCompat.COLOR_DODGE
                "idiv", "CBrn", "colorBurn" -> BlendModeCompat.COLOR_BURN
                "hLit", "HrdL", "hardLight" -> BlendModeCompat.HARD_LIGHT
                "sLit", "SftL", "softLight" -> BlendModeCompat.SOFT_LIGHT
                "diff", "Dfrn", "difference" -> BlendModeCompat.DIFFERENCE
                "smud", "Xclu", "exclusion" -> BlendModeCompat.EXCLUSION
                "hue ", "H   ", "hue" -> BlendModeCompat.HUE
                "sat ", "Strt", "saturation" -> BlendModeCompat.SATURATION
                "colr", "Clr ", "color" -> BlendModeCompat.COLOR
                "lum ", "Lmns", "luminosity" -> BlendModeCompat.LUMINOSITY
                else -> BlendModeCompat.SRC_OVER
            }
        } else BlendModeCompat.SRC_OVER
    }
    PaintCompat.setBlendMode(this, blend)
    colorFilter = if (mode == "fdiv" && Build.VERSION.SDK_INT >= 29) inverse else null
}

internal class PsdEffects(
    private val canvas: Canvas,
    private val bitmap: Bitmap,
    private val scale: Double,
    private val light: Int,
    private val patterns: Map<String, PsdPattern>,
    private val opacity: Int,
    private val info: PsdLayerInfo,
    private val bounds: Rect = Rect()
) {
    private lateinit var mask: PsdMask
    private val paint = Paint()

    fun draw(style: PsdDescriptor, skipColorOverlay: Boolean = false, drawContent: () -> Unit) {
        fun enabled(key: String, multi: String? = null): List<PsdDescriptor> {
            val list = if (multi == null) emptyList() else style.list(multi)
            return list.ifEmpty { listOfNotNull(style.child(key)) }
                .filter { it.flag("enab") }.asReversed()
        }

        val shadows = enabled("DrSh", "dropShadowMulti")
        val glows = enabled("OrGl")
        val strokes = enabled("FrFX", "frameFXMulti")
        val innerShadows = enabled("IrSh", "innerShadowMulti")
        val innerGlows = enabled("IrGl")
        val bevel = enabled("ebbl")
        val satin = enabled("ChFX")
        val overlays = enabled("patternFill") + enabled("GrFl", "gradientFillMulti") +
                if (skipColorOverlay) emptyList() else enabled("SoFi", "solidFillMulti")
        val edges = shadows + glows + strokes + innerShadows + innerGlows + bevel + satin
        if (!style.flag("masterFXSwitch", true) || edges.isEmpty() && overlays.isEmpty()) {
            drawContent()
            return
        }
        val extent = edges.maxOfOrNull {
            maxOf(it.number("Sz  "), it.number("blur") * 1.5) + abs(it.number("Dstn"))
        } ?: 0.0
        val pad = ceil(extent * scale).toInt().coerceIn(0, 1024)
        if ((bitmap.width + 2L * pad) * (bitmap.height + 2L * pad) > 24L * 1024 * 1024) {
            drawContent()
            return
        }
        mask = PsdMask(bitmap, pad)
        shadows.forEach { shadow(it, inner = false, glow = false) }
        glows.forEach { shadow(it, inner = false, glow = true) }
        strokes.forEach { stroke(it, inside = false) }
        drawContent()
        overlays.forEach { effect ->
            render(effect) { x, y ->
                if (info.transparencyShapesLayer) mask.sample(mask.alpha, x, y)
                else if (x - pad in 0 until bitmap.width && y - pad in 0 until bitmap.height) 255 else 0
            }
        }
        satin.forEach { satin(it) }
        innerGlows.forEach { shadow(it, inner = true, glow = true) }
        innerShadows.forEach { shadow(it, inner = true, glow = false) }
        bevel.forEach { bevel(it) }
        strokes.forEach { stroke(it, inside = true) }
    }

    private fun angle(effect: PsdDescriptor): Double {
        val degrees = if (effect.flag("uglg")) light.toDouble() else effect.number("lagl")
        return degrees * PI / 180
    }

    private fun shadow(effect: PsdDescriptor, inner: Boolean, glow: Boolean) {
        val size = effect.number("blur").coerceIn(0.0, 1000.0) * scale
        val spread = effect.number("Ckmt").coerceIn(0.0, 100.0) / 100
        val distance = if (glow) 0.0 else effect.number("Dstn").coerceIn(-30000.0, 30000.0) * scale
        val dx = (cos(angle(effect)) * distance).roundToInt()
        val dy = (sin(angle(effect)) * distance).roundToInt()
        val precise = glow && effect.text("GlwT") == "PrBL"
        val distances = if (precise) mask.distance(inner) else null
        val values = if (precise) mask.alpha else mask.blurred(size, spread, inner)
        val conceal = glow || effect.flag("layerConceals", true)
        val fill = opacity * info.fillOpacity / 255
        val center = effect.text("glwS") == "SrcC"
        val range = if (glow) 100 / effect.number("Inpr", 50.0).coerceIn(1.0, 100.0) else 1.0
        render(effect) { x, y ->
            val a = mask.sample(values, x + dx, y - dy)
            val coverage = if (inner && !center) 255 - a else a
            val intensity = if (distances != null) {
                val d = distances[y * mask.width + x] / 3.0
                ((size - d) * 255 / (size * (1 - spread) + 1)).roundToInt().coerceIn(0, 255)
            } else (coverage * range).roundToInt().coerceIn(0, 255)
            val alpha = mask.sample(mask.alpha, x, y)
            when {
                inner -> intensity * alpha / 255
                // Cancel the shadow below the original silhouette, even with reduced fill.
                conceal && fill < 255 -> intensity * (255 - alpha) / (255 - alpha * fill / 255)
                else -> intensity
            }
        }
    }

    private fun stroke(effect: PsdDescriptor, inside: Boolean) {
        val position = effect.text("Styl")
        if (inside && position == "OutF" || !inside && position == "InsF") return
        val size = effect.number("Sz  ")
        if (size !in 0.01..1000.0) return
        val width = size * scale * if (position == "CtrF") 0.5 else 1.0
        val path = info.path
        if (path != null && info.mask == null && info.vectorStroke == null && !path.isInverseFillType) {
            val shape = Path(path)
            shape.offset(
                mask.padding - (bounds.left * scale).toFloat(),
                mask.padding - (bounds.top * scale).toFloat()
            )
            val outline = Path()
            val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (width * 2).toFloat()
            }
            if (brush.getFillPath(shape, outline) &&
                outline.op(shape, if (inside) Path.Op.INTERSECT else Path.Op.DIFFERENCE)
            ) {
                val coverage = createBitmap(mask.width, mask.height, Bitmap.Config.ALPHA_8)
                brush.style = Paint.Style.FILL
                Canvas(coverage).drawPath(outline, brush)
                val alpha = PsdMask(coverage, 0).alpha
                coverage.recycle()
                render(effect) { x, y -> alpha[y * mask.width + x].toInt() and 255 }
                return
            }
        }
        val distance = mask.distance(inside)
        render(effect) { x, y ->
            val i = y * mask.width + x
            val a = mask.alpha[i].toInt() and 255
            when {
                inside && a == 0 -> 0
                !inside && a != 0 && (position == "CtrF" || info.path != null) -> 0
                else -> ((width + 1 - distance[i] / 3.0) * 255).roundToInt().coerceIn(0, 255)
            }
        }
    }

    private fun satin(effect: PsdDescriptor) {
        val distance = effect.number("Dstn").coerceIn(0.0, 30000.0) * scale
        val dx = (cos(angle(effect)) * distance).roundToInt()
        val dy = (sin(angle(effect)) * distance).roundToInt()
        val invert = effect.flag("Invr")
        val values = mask.blurred(effect.number("blur").coerceIn(0.0, 1000.0) * scale)
        render(effect) { x, y ->
            val difference =
                abs(mask.sample(values, x + dx, y - dy) - mask.sample(values, x - dx, y + dy))
            val value = if (invert) 255 - difference else difference
            mask.sample(mask.alpha, x, y) * value / 255
        }
    }

    private fun bevel(effect: PsdDescriptor) {
        val size = effect.number("blur").coerceIn(0.0, 1000.0) * scale
        val values = mask.blurred(size * 0.55)
        val strength = effect.number("srgR", 100.0).coerceIn(0.0, 1000.0) / 100
        val direction = if (effect.text("bvlD") == "Out ") -1 else 1
        val dx = cos(angle(effect)) * direction
        val dy = -sin(angle(effect)) * direction
        val step = maxOf(1, (size * 0.25).roundToInt())
        val style = effect.text("bvlS")
        fun shade(prefix: String, sign: Int) {
            val color = effect.color("${prefix}C") ?: return
            render(
                effect = effect,
                fill = { _, _ -> color },
                mode = effect.text("${prefix}M"),
                percent = effect.number("${prefix}O")
            ) { x, y ->
                val a = mask.sample(mask.alpha, x, y)
                val coverage = when (style) {
                    "InrB" -> a
                    "OtrB" -> 255 - a
                    else -> 255
                }
                val horizontal = mask.sample(values, x - step, y) - mask.sample(values, x + step, y)
                val vertical = mask.sample(values, x, y - step) - mask.sample(values, x, y + step)
                val value = ((horizontal * dx + vertical * dy) * sign * strength).roundToInt()
                coverage * value.coerceIn(0, 255) / 255
            }
        }
        shade("sdw", -1)
        shade("hgl", 1)
    }

    // Draw in strips so a gradient or shadow doesn't require another full RGBA bitmap.
    private inline fun render(
        effect: PsdDescriptor,
        fill: PsdFill? = PsdFill.create(effect, bitmap.width, bitmap.height, scale, patterns),
        mode: String? = effect.text("Md  "),
        percent: Double = effect.number("Opct", 100.0),
        coverage: (Int, Int) -> Int
    ) {
        if (fill == null || percent <= 0) return
        paint.alpha = (opacity * percent.coerceAtMost(100.0) / 100).roundToInt()
        paint.setPsdBlend(mode)
        val pad = mask.padding
        fill.draw(
            canvas,
            Rect(-pad, -pad, mask.width - pad, mask.height - pad),
            paint,
            pad,
            coverage
        )
    }
}