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
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Build
import androidx.core.graphics.BlendModeCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PaintCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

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

internal fun PsdDescriptor.overlayFill(
    bitmap: Bitmap,
    scale: Double,
    patterns: Map<String, PsdPattern>,
    info: PsdLayerInfo,
    bounds: Rect,
    srgb: Boolean
): PsdFill? {
    val fill = PsdFill.create(this, bitmap.width, bitmap.height, scale, patterns, srgb = srgb)
        ?: return null
    if (child("Ptrn") == null) return fill
    val left = if (flag("Algn", true)) info.referenceX else 0.0
    val top = if (flag("Algn", true)) info.referenceY else 0.0
    val x0 = ((bounds.left - left) * scale).roundToInt()
    val y0 = ((bounds.top - top) * scale).roundToInt()
    return PsdFill { x, y -> fill.color(x + x0, y + y0) }
}

internal class PsdEffects(
    private val canvas: Canvas,
    private val bitmap: Bitmap,
    private val scale: Double,
    private val light: Int,
    private val patterns: Map<String, PsdPattern>,
    private val opacity: Int,
    private val info: PsdLayerInfo,
    private val srgb: Boolean,
    private val bounds: Rect = Rect(),
    private val rasterMask: ByteArray? = null
) {
    private lateinit var mask: PsdMask
    private val paint = Paint()
    private var interior = false

    fun draw(
        style: PsdDescriptor,
        skipColorOverlay: Boolean = false,
        skipGradient: Boolean = false,
        backdrop: Canvas? = null,
        deferShadow: Boolean = false,
        drawContent: () -> Unit
    ): (() -> Unit)? {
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
        val gradients = if (skipGradient) emptyList() else enabled("GrFl", "gradientFillMulti")
        val overlays = enabled("patternFill") + gradients +
                if (skipColorOverlay) emptyList() else enabled("SoFi", "solidFillMulti")
        val edges = shadows + glows + strokes + innerShadows + innerGlows + bevel + satin
        if (!style.flag("masterFXSwitch", true) || edges.isEmpty() && overlays.isEmpty()) {
            drawContent()
            return null
        }
        val extent = edges.maxOfOrNull {
            maxOf(it.number("Sz  "), it.number("blur") * 1.5) + abs(it.number("Dstn"))
        } ?: 0.0
        val pad = ceil(extent * scale).toInt().coerceIn(0, 1024)
        if ((bitmap.width + 2L * pad) * (bitmap.height + 2L * pad) > 24L * 1024 * 1024) {
            drawContent()
            return null
        }
        mask = PsdMask(bitmap, pad)
        // The drop shadow sits below the clipping group and must not extend its alpha.
        if (backdrop != null && shadows.isNotEmpty()) {
            backdrop.withTranslation(
                (bounds.left * scale).toFloat(),
                (bounds.top * scale).toFloat()
            ) {
                shadows.forEach { shadow(it, inner = false, glow = false, target = this) }
            }
        } else shadows.forEach { shadow(it, inner = false, glow = false) }
        glows.forEach { shadow(it, inner = false, glow = true) }
        strokes.forEach {
            stroke(it, inside = false, blendText = info.isText && it === strokes.last())
        }
        if (info.path == null && bitmap.isMutable) {
            strokes.firstOrNull { it.tintEdge() }?.let { stroke ->
                stroke.color()?.let { color ->
                    // Keep the mask alpha on translucent edges. Opaque parts are
                    // painted by the normal inner stroke pass below.
                    val tint = Paint().apply {
                        alpha = (stroke.number("Opct", 100.0)
                            .coerceIn(0.0, 100.0) * 255 / 100).roundToInt()
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                    }
                    PsdFill { _, _ -> color }.draw(
                        Canvas(bitmap), Rect(0, 0, bitmap.width, bitmap.height), tint
                    ) { x, y ->
                        val i = (y + pad) * mask.width + x + pad
                        if (mask.alpha[i].toInt() != -1) 255 else 0
                    }
                }
            }
        }
        // Tint the source before compositing so layer opacity and edge coverage apply once.
        val gradient = overlays.singleOrNull()?.takeIf {
            val ramp = it.child("Grad") ?: return@takeIf false
            (info.path != null || satin.isNotEmpty() || it.text("Type") == "Rdl " ||
                    ramp.text("GrdF") == "ClNs") &&
                    info.fillOpacity == 255 && info.transparencyShapesLayer &&
                    bitmap.isMutable && it.text("Md  ") == "Nrml"
        }
        if (gradient != null) {
            val tint = Paint().apply {
                alpha =
                    (gradient.number("Opct", 100.0).coerceIn(0.0, 100.0) * 255 / 100).roundToInt()
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            }
            val area = if (info.path != null && gradient.flag(
                    "Algn",
                    true
                ) && gradient.text("Type") == "Lnr "
            ) {
                mask.contentBounds().apply {
                    if (!gradient.contains("gradientsInterpolationMethod")) offset(-1, -1)
                }
            } else if (gradient.flag("Algn", true) && gradient.text("Type") == "Rdl ") {
                mask.contentBounds(128)
            } else if (gradient.flag("Algn", true) && gradient.text("Type") == "Lnr " &&
                gradient.child("Grad")?.text("GrdF") == "ClNs"
            ) {
                // Ignore the faint antialiasing fringe when aligning a linear noise overlay.
                mask.contentBounds(8)
            } else null
            PsdFill.create(
                gradient,
                bitmap.width,
                bitmap.height,
                scale,
                patterns,
                alignment = area,
                srgb = srgb
            )
                ?.draw(Canvas(bitmap), Rect(0, 0, bitmap.width, bitmap.height), tint)
        }
        // Inner styles change the colour within the layer. Blending the same edge
        // onto the parent a second time would also increase its opacity.
        val shadeSource = bitmap.isMutable && info.path == null && info.fillOpacity == 255 &&
                bitmap.config == Bitmap.Config.ARGB_8888 && info.transparencyShapesLayer &&
                !deferShadow && strokes.isEmpty() && (overlays.isEmpty() || gradient != null) &&
                satin.all { it.canShade() } && innerGlows.all { it.canShade() } &&
                innerShadows.all { it.canShade() } && bevel.all {
            it.text("bvlS") == "InrB" && it.canShade("hglM") && it.canShade("sdwM")
        }

        fun shade() {
            satin.forEach { satin(it) }
            innerGlows.forEach { shadow(it, inner = true, glow = true) }
            if (!deferShadow) innerShadows.forEach { shadow(it, inner = true, glow = false) }
            bevel.forEach { bevel(it) }
        }
        if (shadeSource) {
            interior = true
            shade()
            interior = false
        }
        drawContent()
        overlays.forEach { effect ->
            if (effect == gradient) return@forEach
            val aligned = effect.overlayFill(bitmap, scale, patterns, info, bounds, srgb)
                ?: return@forEach
            render(effect, aligned) { x, y ->
                if (info.transparencyShapesLayer) mask.sample(mask.alpha, x, y)
                else if (x - pad in 0 until bitmap.width && y - pad in 0 until bitmap.height) 255 else 0
            }
        }
        if (!shadeSource) shade()
        strokes.forEach { stroke(it, inside = true) }
        if (!deferShadow || innerShadows.isEmpty()) return null
        return {
            canvas.withTranslation(
                (bounds.left * scale).toFloat(),
                (bounds.top * scale).toFloat()
            ) {
                innerShadows.forEach { shadow(it, inner = true, glow = false) }
            }
        }
    }

    private fun PsdDescriptor.canShade(key: String = "Md  ") = when (text(key)) {
        "Nrml", "normal", "Mltp", "Scrn" -> true
        else -> false
    }

    private fun angle(effect: PsdDescriptor): Double {
        val degrees = if (effect.flag("uglg")) light.toDouble() else effect.number("lagl")
        return degrees * PI / 180
    }

    private fun shadow(
        effect: PsdDescriptor,
        inner: Boolean,
        glow: Boolean,
        target: Canvas = canvas
    ) {
        val size = effect.number("blur").coerceIn(0.0, 1000.0) * scale
        val spread = effect.number("Ckmt").coerceIn(0.0, 100.0) / 100
        val distance = if (glow) 0.0 else effect.number("Dstn").coerceIn(-30000.0, 30000.0) * scale
        val dx = (cos(angle(effect)) * distance).roundToInt()
        val dy = (sin(angle(effect)) * distance).roundToInt()
        val precise = glow && effect.text("GlwT") == "PrBL"
        val distances = if (precise) mask.distance(inner) else null
        val pairedBlur = glow || interior || inner && effect.flag("AntA") ||
                spread > 0 && size * spread < 0.5
        val values = if (precise) mask.alpha else mask.blurred(size, spread, inner, pairedBlur)
        val conceal = glow || effect.flag("layerConceals", true)
        val fill = opacity * info.fillOpacity / 255
        val center = effect.text("glwS") == "SrcC"
        val range = if (glow) 100 / effect.number("Inpr", 50.0).coerceIn(1.0, 100.0) else 1.0
        val contour = if (glow) effect.child("TrnS")?.contour() else null

        fun level(x: Int, y: Int): Int {
            val a = mask.sample(values, x + dx, y - dy)
            val coverage = if (inner && !center) 255 - a else a
            val intensity = if (distances != null) {
                val d = distances[y * mask.width + x] / 3.0
                ((size - d + if (spread > 0) 1 else 0) * 255 / (size * (1 - spread) + 1)).roundToInt()
                    .coerceIn(0, 255)
            } else (coverage * range).roundToInt().coerceIn(0, 255)
            return contour?.get(intensity) ?: intensity
        }

        val fillColor = PsdFill.create(
            effect, mask.width - mask.padding * 2, mask.height - mask.padding * 2, scale, patterns,
            srgb = srgb
        ) ?: return
        val gradient = glow && effect.child("Grad") != null
        val color = if (gradient) PsdFill { x, y ->
            fillColor.color(level(x + mask.padding, y + mask.padding), 0)
        } else fillColor
        render(effect, color, target = target) { x, y ->
            val intensity = if (gradient) {
                if (mask.sample(values, x, y) == (if (inner) 255 else 0)) 0 else 255
            } else level(x, y)
            val alpha = mask.sample(mask.alpha, x, y)
            when {
                interior -> intensity
                inner -> intensity * alpha / 255
                // Cancel the shadow below the original silhouette, even with reduced fill.
                conceal && fill < 255 -> intensity * (255 - alpha) / (255 - alpha * fill / 255)
                else -> intensity
            }
        }
    }

    private fun PsdDescriptor.tintEdge() = text("Styl") == "InsF" && text("PntT") == "SClr" &&
            number("Sz  ") in 0.01..1000.0 && (text("Md  ") == "normal" || text("Md  ") == "Nrml")

    private fun rasterize(path: Path, samples: Int): PsdMask {
        val coverage = createBitmap(
            mask.width * samples, mask.height * samples, Bitmap.Config.ALPHA_8
        )
        return try {
            Canvas(coverage).apply {
                scale(samples.toFloat(), samples.toFloat())
                drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG))
            }
            PsdMask(coverage, 0, samples)
        } finally {
            coverage.recycle()
        }
    }

    private fun stroke(effect: PsdDescriptor, inside: Boolean, blendText: Boolean = false) {
        val position = effect.text("Styl")
        if (inside && position == "OutF" || !inside && position == "InsF") return
        val size = effect.number("Sz  ")
        if (size !in 0.01..1000.0) return
        val width = size * scale * if (position == "CtrF") 0.5 else 1.0
        // Reserve a full byte of subpixel precision when the distance fits in a Short.
        val precision = minOf(255, (29000 / (width + 1)).toInt())
        val path = info.path
        if (path != null && info.mask == null && info.vectorStroke == null && !path.isInverseFillType) {
            val shape = Path(path)
            shape.offset(
                mask.padding - (bounds.left * scale).toFloat(),
                mask.padding - (bounds.top * scale).toFloat()
            )
            val gradientFill = info.fillStyle?.child("Grad") != null &&
                    info.fillOpacity == 255 && position != "CtrF"
            val fill = if (effect.child("Grad") != null &&
                !effect.contains("gradientsInterpolationMethod")
            ) {
                val pad = if (gradientFill && inside) 0 else width.roundToInt()
                val area = Rect(-pad, -pad, bitmap.width + pad, bitmap.height + pad)
                PsdFill.create(
                    effect,
                    bitmap.width,
                    bitmap.height,
                    scale,
                    patterns,
                    alignment = area,
                    srgb = srgb
                )
            } else effect.overlayFill(bitmap, scale, patterns, info, bounds, srgb)
            // Stroke the vector silhouette independently of the alpha of the gradient stops.
            if (gradientFill) {
                val samples = if (mask.width * mask.height <= 256 * 1024) 4 else 1
                val vector = rasterize(shape, samples)
                val distance = vector.distance(inside, precision = precision)
                render(effect, fill) { x, y ->
                    val i = y * mask.width + x
                    val shapeAlpha = vector.alpha[i].toInt() and 255
                    val a = mask.alpha[i].toInt() and 255
                    val value = ((width + 1 - distance[i].toDouble() / precision) * 255)
                        .roundToInt().coerceIn(0, 255)
                    if (inside) (value + shapeAlpha - 255).coerceAtLeast(0)
                    else if (a == 255) 0 else ((value - shapeAlpha) * 255 / (255 - a)).coerceIn(
                        0,
                        255
                    )
                }
                return
            }
            // With a transparent fill, keep the cached outside coverage and sample
            // only the inner edge. Approximate the subpixel inset on slanted edges.
            val inset = inside && info.fillOpacity == 0 && !shape.isRect(null) && width >= 1
            if (inset) shape.offset(0.22f, 0.22f)
            val outline = Path()
            val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (width * 2).toFloat()
                if (inset) strokeWidth -= 0.375f
            }
            if (brush.getFillPath(shape, outline) &&
                (inset || outline.op(shape, if (inside) Path.Op.INTERSECT else Path.Op.DIFFERENCE))
            ) {
                val samples = if (inset && mask.width * mask.height <= 256 * 1024) 4 else 1
                val alpha = rasterize(outline, samples).alpha
                render(effect, fill) { x, y ->
                    val i = y * mask.width + x
                    val value = alpha[i].toInt() and 255
                    val original = mask.alpha[i].toInt() and 255
                    when {
                        inside && info.fillOpacity == 0 && original < 255 -> original
                        !inside && original in 1..254 ->
                            (value * 255 / (255 - original)).coerceAtMost(255)

                        else -> value
                    }
                }
                return
            }
        }
        val soft = info.path == null && (info.mask != null || position != "OutF")
        val tinted = soft && inside && bitmap.isMutable && effect.tintEdge()
        // Keep the compact 3×3 stencil for narrow outer strokes. A centred
        // stroke can have a fractional half-width even at the original scale.
        val unit = when {
            inside || path != null -> null
            position == "OutF" && width < sqrt(5.0) -> 3
            else -> precision
        }
        val threshold = if (tinted || soft && position == "CtrF" && inside) 255 else 1
        val distance = mask.distance(inside, threshold, unit)
        val pad = when {
            inside || effect.child("Grad") == null -> 0
            effect.contains("gradientsInterpolationMethod") -> width.roundToInt()
            else -> (width.roundToInt() - 1).coerceAtLeast(0)
        }
        val fill =
            PsdFill.create(
                effect,
                bitmap.width + 2 * pad,
                bitmap.height + 2 * pad,
                scale,
                patterns,
                srgb = srgb
            ) ?: return
        if (blendText && position == "OutF" && width >= 1 && opacity == 255 &&
            info.fillOpacity == 255 && effect.number("Opct", 100.0) == 100.0 &&
            effect.text("Md  ") == "Nrml" && bitmap.isMutable &&
            bitmap.config == Bitmap.Config.ARGB_8888
        ) {
            blendTextEdges(fill, pad)
        }
        render(effect, { x, y -> fill.color(x + pad, y + pad) }) { x, y ->
            val i = y * mask.width + x
            val a = mask.alpha[i].toInt() and 255
            when {
                inside && a == 0 -> 0
                tinted && a < 255 -> 0
                soft && inside && position == "CtrF" && a < 255 -> 255
                !inside && a != 0 && info.maskDensity < 255 && rasterMask != null -> {
                    val index = (y - mask.padding) * bitmap.width + x - mask.padding
                    val coverage = rasterMask[index].toInt() and 255
                    if (a == 255) 0 else (255 - coverage) * 255 / (255 - a)
                }
                !inside && a != 0 && (position == "CtrF" || info.path != null) -> 0
                else -> ((width + 1 - distance[i].toDouble() / (unit ?: 3)) * 255).roundToInt()
                    .coerceIn(0, 255)
            }
        }
    }

    // Photoshop blends type against its stroke at gamma 1.45. Keep the glyph coverage
    // and compensate for the source-over blend that Canvas will apply to it.
    private fun blendTextEdges(fill: PsdFill, pad: Int) {
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height) {
            if (Thread.interrupted()) throw InterruptedException()
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            for (x in row.indices) {
                val text = row[x]
                val alpha = Color.alpha(text)
                if (alpha == 0 || alpha == 255) continue
                val stroke = fill.color(x + pad, y + pad)
                val coverage = Color.alpha(stroke) / 255f
                if (coverage == 0f) continue
                val t = alpha / 255f
                fun channel(a: Int, b: Int): Int {
                    val value = linear(a).pow(1 / 1.45f) * t + linear(b).pow(1 / 1.45f) * (1 - t)
                    val mixed = srgb(value.pow(1.45f)) * 255
                    val corrected = (mixed - b * (1 - t)) / t
                    return (a + coverage * (corrected - a)).roundToInt().coerceIn(0, 255)
                }
                row[x] = Color.argb(
                    alpha,
                    channel(Color.red(text), Color.red(stroke)),
                    channel(Color.green(text), Color.green(stroke)),
                    channel(Color.blue(text), Color.blue(stroke))
                )
            }
            bitmap.setPixels(row, 0, row.size, 0, y, row.size, 1)
        }
    }

    private fun PsdDescriptor.contour(): IntArray? {
        val points = list("Crv ").sortedBy { it.number("Hrzn") }.distinctBy { it.number("Hrzn") }
        if (points.size < 2) return null
        val curve = PsdAdjustment.spline(
            points.map { it.number("Hrzn") }, points.map { it.number("Vrtc") }, 256, 1.0
        )
        return IntArray(256) { curve[it].roundToInt().coerceIn(0, 255) }
    }

    private fun satin(effect: PsdDescriptor) {
        val distance = effect.number("Dstn").coerceIn(0.0, 30000.0) * scale
        val dx = (cos(angle(effect)) * distance).roundToInt()
        val dy = (sin(angle(effect)) * distance).roundToInt()
        val invert = effect.flag("Invr")
        val values =
            mask.blurred(effect.number("blur").coerceIn(0.0, 1000.0) * scale, paired = true)
        val contour = effect.child("MpgS")?.contour()
        fun sample(x: Int, y: Int): Int {
            val value = mask.sample(values, x, y)
            return contour?.get(value) ?: value
        }
        render(effect) { x, y ->
            val difference = abs(sample(x + dx, y - dy) - sample(x - dx, y + dy))
            val value = if (invert) 255 - difference else difference
            if (interior) value else mask.sample(mask.alpha, x, y) * value / 255
        }
    }

    private fun bevel(effect: PsdDescriptor) {
        val size = effect.number("blur").coerceIn(0.0, 1000.0) * scale
        val style = effect.text("bvlS")
        val smooth = (style == "InrB" || style == "Embs") && effect.text("bvlT") == "SfBL"
        val inner = smooth && style == "InrB"
        val values = when {
            inner && interior -> mask.blurred(size, paired = true)
            inner -> mask.blurred(size * 0.9)
            else -> mask.blurred(size * 0.55)
        }
        val strength = effect.number("srgR", 100.0).coerceIn(0.0, 1000.0) / 100
        val direction = if (effect.text("bvlD") == "Out ") -1 else 1
        val dx = cos(angle(effect)) * direction
        val dy = -sin(angle(effect)) * direction
        val step = maxOf(1, (size * 0.25).roundToInt())
        val elevation = effect.number("Lald", 30.0).coerceIn(0.0, 90.0) * PI / 180
        val height = size * strength / (2 * step * 255) * if (style == "Embs") 0.5 else 1.0
        val verticalLight = sin(elevation)
        val horizontalLight = cos(elevation)
        fun slope(x: Int, y: Int, dx: Int, dy: Int): Int {
            fun diff(x: Int, y: Int) =
                mask.sample(values, x - dx, y - dy) - mask.sample(values, x + dx, y + dy)

            val center = diff(x, y)
            return if (inner && interior) {
                (diff(x - dy, y - dx) + 2 * center + diff(x + dy, y + dx)) / 4
            } else center
        }

        fun shade(prefix: String, sign: Int) {
            val color = effect.color("${prefix}C") ?: return
            val mode = effect.text("${prefix}M")
            val burn = mode == "linearBurn" && style == "InrB"
            val base = if (burn) info.fillStyle?.color() else null
            val percent = effect.number("${prefix}O")
            fun intensity(x: Int, y: Int): Int {
                val horizontal = slope(x, y, step, 0)
                val vertical = slope(x, y, 0, step)
                if (smooth) {
                    // A flat surface receives the ambient light. Only the change caused
                    // by the tilted surface contributes to the highlight or shadow.
                    val nx = horizontal * height
                    val ny = vertical * height
                    val light = ((nx * dx + ny * dy) * horizontalLight + verticalLight) /
                            sqrt(1 + nx * nx + ny * ny)
                    val range = if (sign > 0) 1 - verticalLight else verticalLight
                    return ((light - verticalLight) * sign * 255 / maxOf(range, 1e-6))
                        .roundToInt().coerceIn(0, 255)
                }
                val gain = if (burn || mode == "linearDodge") 2.0 else 1.0
                return ((horizontal * dx + vertical * dy) * sign * strength * gain)
                    .roundToInt().coerceIn(0, 255)
            }

            val fill = if (base == null) PsdFill { _, _ -> color } else PsdFill { x, y ->
                val factor = intensity(x + mask.padding, y + mask.padding) * percent / 25500
                fun channel(value: Int, ink: Int) =
                    (value - (255 - ink) * factor).roundToInt().coerceIn(0, 255)
                Color.rgb(
                    channel(Color.red(base), Color.red(color)),
                    channel(Color.green(base), Color.green(color)),
                    channel(Color.blue(base), Color.blue(color))
                )
            }
            render(effect, fill, mode, if (base != null) 100.0 else percent) { x, y ->
                val a = mask.sample(mask.alpha, x, y)
                val coverage = when (style) {
                    "InrB" -> if (interior) 255 else a
                    "OtrB" -> 255 - a
                    else -> 255
                }
                val value = intensity(x, y)
                if (base != null && value > 0) coverage else coverage * value / 255
            }
        }
        shade("sdw", -1)
        shade("hgl", 1)
    }

    // Draw in strips so a gradient or shadow doesn't require another full RGBA bitmap.
    private inline fun render(
        effect: PsdDescriptor,
        fill: PsdFill? = PsdFill.create(
            effect, bitmap.width, bitmap.height, scale, patterns, srgb = srgb
        ),
        mode: String? = effect.text("Md  "),
        percent: Double = effect.number("Opct", 100.0),
        target: Canvas = canvas,
        coverage: (Int, Int) -> Int
    ) {
        if (fill == null || percent <= 0) return
        if (interior) {
            val blend = when (mode) {
                "Mltp" -> "mul "
                "Scrn" -> "scrn"
                else -> "norm"
            }
            val strength = percent.coerceAtMost(100.0) / (100 * 255 * 255)
            val row = IntArray(bitmap.width)
            for (y in 0 until bitmap.height) {
                if (Thread.interrupted()) throw InterruptedException()
                bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
                for (x in row.indices) {
                    val alpha = Color.alpha(row[x])
                    if (alpha == 0) continue
                    val amount = coverage(x + mask.padding, y + mask.padding)
                    if (amount == 0) continue
                    val color = fill.color(x, y)
                    val weight = (amount * Color.alpha(color) * strength).toFloat()
                    val output = PsdAdjustment.blendColor(row[x], color, blend)
                    val result = ColorUtils.blendARGB(row[x], output, weight)
                    row[x] = ColorUtils.setAlphaComponent(result, alpha)
                }
                bitmap.setPixels(row, 0, row.size, 0, y, row.size, 1)
            }
            return
        }
        paint.alpha = (opacity * percent.coerceAtMost(100.0) / 100).roundToInt()
        paint.setPsdBlend(mode)
        val pad = mask.padding
        fill.draw(
            target,
            Rect(-pad, -pad, mask.width - pad, mask.height - pad),
            paint,
            pad,
            coverage
        )
    }
}