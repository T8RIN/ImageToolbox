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

package com.t8rin.collages.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PointF
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.t8rin.collages.model.CollageTransition
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal fun applyCollageTransitionEffect(
    bitmap: Bitmap,
    transition: CollageTransition,
    edges: Path,
    width: Float,
    clip: Path? = null
) {
    if (edges.isEmpty || width <= 0f || transition.usesPatternMask) return
    fun canvas() = Canvas(bitmap).apply { if (clip != null) clipPath(clip) }
    when (transition) {
        CollageTransition.None, CollageTransition.Smooth -> Unit
        CollageTransition.Hearts, CollageTransition.Sparkles,
        CollageTransition.Stars, CollageTransition.Butterflies ->
            drawCollageTransitionDecoration(canvas(), transition, edges, width)

        CollageTransition.TornPaper, CollageTransition.LightLeak ->
            drawPaperOrLightTransition(canvas(), transition, edges, width)

        CollageTransition.Zipper, CollageTransition.Filmstrip, CollageTransition.Embroidery,
        CollageTransition.NeonArc, CollageTransition.Wildflowers, CollageTransition.Lace,
        CollageTransition.BarbedWire, CollageTransition.Pearls, CollageTransition.Bamboo,
        CollageTransition.Soundwave ->
            drawCollageTransitionTrim(canvas(), transition, edges, width)

        else -> applyPhotoEffect(bitmap, transition, edges, width, clip)
    }
}

private fun applyPhotoEffect(
    bitmap: Bitmap,
    transition: CollageTransition,
    edges: Path,
    width: Float,
    clip: Path?
) {
    val bounds = RectF().also { edges.computeBounds(it, true) }
    bounds.inset(-width / 2 - 1, -width / 2 - 1)
    if (!bounds.intersect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())) return

    val left = floor(bounds.left).toInt()
    val top = floor(bounds.top).toInt()
    val right = ceil(bounds.right).toInt()
    val bottom = ceil(bounds.bottom).toInt()
    val columns = right - left
    val unit = min(width * .14f, min(bitmap.width, bitmap.height) / 58f).coerceAtLeast(1f)
    val reach = when (transition) {
        CollageTransition.Tusche -> (unit * .46f).roundToInt()
        CollageTransition.StainedGlass -> ceil(unit * 4).toInt() + 2
        else -> ceil(unit * 2).toInt() + 2
    }
    val rows = max(64, reach).coerceAtMost(bottom - top)
    val sourceLeft = (left - reach).coerceAtLeast(0)
    val sourceRight = (right + reach).coerceAtMost(bitmap.width)
    val flare =
        if (transition == CollageTransition.AnamorphicFlare) findFlare(bitmap, edges) else null
    val source = PixelStrip(
        bitmap, sourceLeft, sourceRight - sourceLeft, rows + reach * 2, flare,
        tuscheUnit = unit.takeIf { transition == CollageTransition.Tusche }
    )

    val mask = transitionMask(edges, width, bounds)
    val strip = createBitmap(columns, rows)
    val canvas = Canvas(strip)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    var output = EffectRows(columns, rows)
    var previous = EffectRows(columns, rows)
    try {
        for (y in top until bottom step rows) {
            val count = min(rows, bottom - y)
            strip.eraseColor(Color.BLACK)
            canvas.withSave {
                translate(-left.toFloat(), -y.toFloat())
                if (clip != null) clipPath(clip)
                drawBitmap(mask, null, bounds, paint)
            }
            output.readMask(strip, y, count)
            output.forEachRun { start, end ->
                source.read(left + start - reach, left + end + reach, y - reach, y + count + reach)
            }
            // Read all original neighbours before writing the preceding rows back to the image.
            previous.write(bitmap, left)
            output.forEachRun { start, end ->
                for (row in 0 until count) {
                    val py = y + row
                    var i = row * columns + start
                    for (px in left + start until left + end) {
                        val strength = output.pixels[i] and 255
                        val color = source[px, py]
                        output.pixels[i++] =
                            if (strength == 0 || Color.alpha(color) == 0) color else {
                                val effect =
                                    source.effect(transition, px, py, color, unit, strength / 255f)
                                mix(color, effect, strength)
                            }
                    }
                }
            }
            val swap = previous
            previous = output
            output = swap
        }
        previous.write(bitmap, left)
    } finally {
        mask.recycle()
        strip.recycle()
    }
}

private class EffectRows(private val width: Int, rows: Int) {
    val pixels = IntArray(width * rows)
    private val blockWidth = 32
    private val covered = BooleanArray((width + blockWidth - 1) / blockWidth)
    private var y = 0
    private var height = 0

    fun readMask(strip: Bitmap, top: Int, count: Int) {
        y = top
        height = count
        strip.getPixels(pixels, 0, width, 0, 0, width, count)
        for (block in covered.indices) {
            val start = block * blockWidth
            val end = min(start + blockWidth, width)
            covered[block] = hasCoverage(start, end, count)
        }
    }

    private fun hasCoverage(start: Int, end: Int, rows: Int): Boolean {
        for (row in 0 until rows) {
            val offset = row * width
            for (i in offset + start until offset + end) {
                if (pixels[i] != Color.BLACK) return true
            }
        }
        return false
    }

    inline fun forEachRun(action: (start: Int, end: Int) -> Unit) {
        var block = 0
        while (block < covered.size) {
            if (!covered[block]) {
                block++
                continue
            }
            val start = block++ * blockWidth
            while (block < covered.size && covered[block]) block++
            action(start, min(block * blockWidth, width))
        }
    }

    fun write(bitmap: Bitmap, left: Int) = forEachRun { start, end ->
        bitmap.setPixels(pixels, start, width, left + start, y, end - start, height)
    }
}

private fun transitionMask(edges: Path, width: Float, bounds: RectF): Bitmap {
    val scale = min(1f, 1024f / max(bounds.width(), bounds.height()))
    val bitmap = Bitmap.createBitmap(
        ceil(bounds.width() * scale).toInt().coerceAtLeast(1),
        ceil(bounds.height() * scale).toInt().coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.BLACK)
    canvas.scale(bitmap.width / bounds.width(), bitmap.height / bounds.height())
    canvas.translate(-bounds.left, -bounds.top)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    for (i in 0 until 32) {
        val t = (i + 1) / 32f
        val value = (255 * t * t * (3 - 2 * t)).roundToInt()
        paint.color = Color.rgb(value, value, value)
        paint.strokeWidth = width * (1f - i / 32f)
        canvas.drawPath(edges, paint)
    }
    return bitmap
}

private class PixelStrip(
    private val bitmap: Bitmap,
    private val left: Int,
    private val width: Int,
    capacity: Int,
    private val flare: PointF?,
    tuscheUnit: Float?
) {
    private val pixels = IntArray(width * min(capacity, bitmap.height))
    private val tusche = tuscheUnit?.let { TuscheStrip(it, width, pixels.size) }
    private var top = 0
    private var height = 0

    fun read(x0: Int, x1: Int, y0: Int, y1: Int) {
        val start = max(left, x0)
        val end = min(left + width, x1)
        top = max(0, y0)
        height = min(bitmap.height, y1) - top
        bitmap.getPixels(pixels, start - left, width, start, top, end - start, height)
        tusche?.read(pixels, start - left, end - left, height)
    }

    operator fun get(x: Int, y: Int): Int =
        pixels[(y - top).coerceIn(0, height - 1) * width + (x - left).coerceIn(0, width - 1)]

    fun effect(
        type: CollageTransition,
        x: Int,
        y: Int,
        color: Int,
        unit: Float,
        strength: Float
    ): Int {
        fun sample(dx: Float, dy: Float): Int {
            val pixel = get(x + dx.roundToInt(), y + dy.roundToInt())
            return if (Color.alpha(pixel) == 0) color else pixel
        }
        return when (type) {
            CollageTransition.Rgb -> Color.rgb(
                Color.red(sample(-unit, unit * .28f)),
                Color.green(color),
                Color.blue(sample(unit, -unit * .28f))
            )

            CollageTransition.Comic -> {
                val step = max(1f, unit * .22f)
                val contrast = abs(luma(sample(step, 0f)) - luma(sample(-step, 0f))) +
                        abs(luma(sample(0f, step)) - luma(sample(0f, -step)))

                fun posterize(channel: Int) = (channel / 32 * 32 + 15).coerceAtMost(255)
                val paper = Color.rgb(
                    posterize(Color.red(color)),
                    posterize(Color.green(color)),
                    posterize(Color.blue(color))
                )
                mix(paper, 0xff211d24.toInt(), ((contrast - 8) * 5).coerceIn(0, 232))
            }

            CollageTransition.Frosted -> {
                val grain = max(1f, unit * .12f)
                val hash = transitionNoise((x / grain).toInt(), (y / grain).toInt())
                sample(
                    ((hash and 255) / 127.5f - 1) * unit,
                    ((hash ushr 8 and 255) / 127.5f - 1) * unit
                )
            }

            CollageTransition.Ripple -> {
                val phase = (1f - strength) * 18f + sin(y / unit * .21f) + cos(x / unit * .16f)
                sample(sin(phase) * unit * .76f, cos(phase + x / unit * .3f) * unit * .55f)
            }

            CollageTransition.Halftone -> {
                val pitch = unit * 1.65f
                val u = (x * .94f + y * .342f) / pitch
                val v = (y * .94f - x * .342f) / pitch
                val du = u - floor(u) - .5f
                val dv = v - floor(v) - .5f
                val radius = sqrt(1f - luma(color) / 255f) * .61f
                val ink = ((radius - sqrt(du * du + dv * dv)) * pitch + .5f).coerceIn(0f, 1f)
                mix(
                    mix(color, 0xfffff2da.toInt(), 138),
                    mix(color, Color.BLACK, 122),
                    (ink * 255).roundToInt()
                )
            }

            CollageTransition.FilmBurn -> {
                val scorch = smoothNoise(x / (unit * 2.8f), y / (unit * 2.8f))
                val grain = grain(x, y, unit)
                val depth = strength + (scorch - .5f) * .44f + grain * .04f
                val amber = mix(color, 0xffea6629.toInt(), 160)
                val charred = mix(color, 0xff221519.toInt(), 225)
                val burned = mix(amber, charred, ((depth - .60f) * 1500).toInt().coerceIn(0, 255))
                val ember = (1f - abs(depth - .62f) * 12).coerceAtLeast(0f)
                mix(burned, 0xffffdf88.toInt(), (ember * (205 + grain * 40)).toInt())
            }

            CollageTransition.Watercolor -> {
                val tide = smoothNoise(x / (unit * 1.6f), y / (unit * 1.6f))
                val drift = (tide - .5f) * unit * 1.6f
                val wash = mix(
                    mix(
                        sample(drift - unit * .55f, drift),
                        sample(drift + unit * .55f, drift),
                        128
                    ),
                    mix(
                        sample(drift, drift - unit * .55f),
                        sample(drift, drift + unit * .55f),
                        128
                    ),
                    128
                )
                val paper = mix(wash, 0xfffff5e6.toInt(), (40 + 65 * tide).toInt())
                val edge = (1f - abs(strength + .48f * (tide - .5f) - .64f) * 8).coerceAtLeast(0f)
                val pigment = mix(wash, 0xff392d46.toInt(), 142)
                mix(paper, pigment, (150 * edge + 38 * grain(x, y, unit)).toInt().coerceIn(0, 255))
            }

            CollageTransition.LiquidGlass -> {
                val flow = sin(x / unit * .32f + sin(y / unit * .28f))
                val bulge = sin(strength * 3.141593f) * unit
                val dx = (1.05f + flow * .65f) * bulge
                val dy = (.85f - flow * .5f) * bulge
                val glass = Color.rgb(
                    Color.red(sample(dx + unit * .25f, dy)),
                    Color.green(sample(dx, dy)),
                    Color.blue(sample(dx - unit * .25f, dy))
                )
                val rim = strength + flow * .09f
                val shadow = (1f - abs(rim - .76f) * 10).coerceAtLeast(0f)
                val glint = (1f - abs(rim - .60f) * 12).coerceAtLeast(0f)
                mix(
                    mix(glass, 0xff153a55.toInt(), (100 * shadow).toInt()),
                    0xffedffff.toInt(), (205 * glint).toInt()
                )
            }

            CollageTransition.Glitch -> {
                val line = (y / (unit * .6f)).toInt()
                val signal = transitionNoise(line, 19)
                if (signal and 3 == 0) color else {
                    val drift = ((signal ushr 8 and 255) / 127.5f - 1f) * unit * 1.5f
                    val split = unit * .48f
                    val shifted = Color.rgb(
                        Color.red(sample(drift + split, 0f)),
                        Color.green(sample(drift, 0f)),
                        Color.blue(sample(drift - split, 0f))
                    )
                    val block = transitionNoise((x / (unit * 5f)).toInt(), line)
                    when (block and 7) {
                        0 -> mix(shifted, 0xff27efd9.toInt(), 140)
                        1 -> mix(shifted, 0xffe83d86.toInt(), 104)
                        else -> shifted
                    }
                }
            }

            CollageTransition.Cyanotype -> {
                val exposure = luma(color) / 255f + grain(x, y, unit) * .07f
                val ink = mix(
                    0xff102846.toInt(), 0xff267aa7.toInt(),
                    (exposure * 410).toInt().coerceIn(0, 255)
                )
                val developed = ((exposure - .43f) * 1.95f).coerceIn(0f, 1f)
                mix(ink, 0xfff3f5e6.toInt(), (255 * developed * developed).toInt())
            }

            CollageTransition.Thermal -> {
                val heat = (luma(color) + (Color.red(color) - Color.blue(color)) / 5)
                    .coerceIn(0, 255)
                val index = heat ushr 6
                mix(thermalColors[index], thermalColors[index + 1], (heat and 63) * 4)
            }

            CollageTransition.Lenticular -> {
                val u = (x + .16f * y) / (unit * 1.4f)
                val facet = u - floor(u)
                val angle = 2f * facet - 1f
                val first = sample(unit * (angle * .5f - 1.3f), unit * .33f)
                val second = sample(unit * (angle * .5f + 1.3f), -unit * .33f)
                val print = mix(first, second, ((facet - .43f) * 1800).toInt().coerceIn(0, 255))
                val tint = mix(0xff71deed.toInt(), 0xffdf85ca.toInt(), (facet * 255).toInt())
                val glint = (1f - abs(facet - .28f) * 8).coerceAtLeast(0f)
                mix(
                    mix(print, tint, (25 + 72 * abs(angle)).toInt()),
                    Color.WHITE,
                    (glint * 112).toInt()
                )
            }

            CollageTransition.PhotoNegative -> {
                val grain = grain(x, y, unit)
                val fog = (grain * 9).toInt()
                val negative = Color.rgb(
                    (250 - Color.red(color) * 188 / 255 + fog).coerceIn(0, 255),
                    (218 - Color.green(color) * 184 / 255 + fog).coerceIn(0, 255),
                    (191 - Color.blue(color) * 175 / 255 + fog).coerceIn(0, 255)
                )
                val tide = smoothNoise(x / (unit * 3f), y / (unit * 3f))
                val edge = (1f - abs(strength + tide * .19f - .73f) * 14).coerceAtLeast(0f)
                mix(negative, 0xff593b4c.toInt(), (edge * 184).toInt())
            }

            CollageTransition.Tusche -> checkNotNull(tusche).effect(x, y, x - left, y - top, height)

            CollageTransition.AnamorphicFlare -> {
                val center = flare ?: return color
                val dx = (x + .5f - center.x) / unit
                val dy = (y + .5f - center.y) / unit
                val beam = 1f / (1f + dx * dx * .022f + dy * dy * 8f)
                val bloom = 1f / (1f + (dx * dx + dy * dy) * .68f)
                val ghostX = dx - 2.3f
                val ghostY = dy + .8f
                val ring = abs(ghostX * ghostX + ghostY * ghostY * 1.8f - .95f)
                val ghost = (1f - ring * 2.3f).coerceAtLeast(0f)
                val light = maxOf(
                    luma(sample(-unit * 1.9f, 0f)),
                    luma(color),
                    luma(sample(unit * 1.9f, 0f))
                )
                val streak = mix(color, 0xff6ab9ff.toInt(), (beam * 190 + light * .15f).toInt())
                val reflection = mix(streak, 0xffd2a7e9.toInt(), (ghost * 100).toInt())
                mix(reflection, 0xfffff1c8.toInt(), (bloom * 245).toInt())
            }

            CollageTransition.StainedGlass -> stainedGlass(x, y, unit * 2.3f, color)
            else -> color
        }
    }

    private fun stainedGlass(x: Int, y: Int, cellSize: Float, color: Int): Int {
        val u = x / cellSize
        val v = y / cellSize
        val column = u.toInt()
        val row = v.toInt()
        var nearest = Float.MAX_VALUE
        var second = Float.MAX_VALUE
        var glass = color
        for (cy in row - 1..row + 1) {
            for (cx in column - 1..column + 1) {
                val seed = transitionNoise(cx, cy)
                val centerX = cx + .15f + (seed and 255) * (.7f / 255)
                val centerY = cy + .15f + (seed ushr 8 and 255) * (.7f / 255)
                val dx = centerX - u
                val dy = centerY - v
                val distance = dx * dx + dy * dy
                if (distance < nearest) {
                    second = nearest
                    nearest = distance
                    glass =
                        get((centerX * cellSize).roundToInt(), (centerY * cellSize).roundToInt())
                } else if (distance < second) second = distance
            }
        }
        if (Color.alpha(glass) == 0) glass = color
        val border = (1f - (sqrt(second) - sqrt(nearest)) * 10).coerceIn(0f, 1f)
        return mix(glass, 0xff18232a.toInt(), (border * 150).roundToInt())
    }
}

private class TuscheStrip(private val unit: Float, private val width: Int, capacity: Int) {
    private val tones = ShortArray(capacity)

    // Positive and negative half-pixel offsets round in different directions.
    private val forward = (unit * .46f).roundToInt()
    private val backward = (-unit * .46f).roundToInt()

    fun read(colors: IntArray, start: Int, end: Int, rows: Int) {
        for (row in 0 until rows) {
            val offset = row * width
            for (i in offset + start until offset + end) {
                val color = colors[i]
                tones[i] = if (Color.alpha(color) == 0) -1 else luma(color).toShort()
            }
        }
    }

    fun effect(x: Int, y: Int, column: Int, row: Int, height: Int): Int {
        val offset = row * width
        val tone = tones[offset + column].toInt()
        fun sample(at: Int): Int = tones[at].toInt().let { if (it < 0) tone else it }
        val dx = sample(offset + min(column + forward, width - 1)) -
                sample(offset + max(column + backward, 0))
        val dy = sample(min(row + forward, height - 1) * width + column) -
                sample(max(row + backward, 0) * width + column)
        val shade = 1f - tone / 255f
        val warp = grain(x, y, unit) * .08f
        val along = if (abs(dx) > abs(dy)) x + .43f * y else y - .58f * x
        fun stroke(u: Float, thickness: Float): Float {
            val dist = abs(u - floor(u) - .5f) * 2
            return ((thickness - dist) * 4 + .5f).coerceIn(0f, 1f)
        }

        val hatch = stroke(along / (unit * 1.28f) + warp, shade * .95f)
        val cross = stroke((x + .7f * y) / (unit * 1.02f) - warp, max(0f, shade - .52f) * 1.6f)
        val contour = ((abs(dx) + abs(dy) - 14) / 54f).coerceIn(0f, 1f)
        return inkColors[(255 * maxOf(hatch, cross * shade, contour)).toInt()]
    }

    private companion object {
        val inkColors = IntArray(256) { mix(0xfff4e7c8.toInt(), 0xff211c22.toInt(), it) }
    }
}

internal fun transitionNoise(x: Int, y: Int): Int {
    var hash = x * 0x1f1f1f1f + y * 0x3d3d3d3d
    hash = (hash xor (hash ushr 16)) * 0x45d9f3b
    return hash xor (hash ushr 16)
}

private val thermalColors = intArrayOf(
    0xff11143e.toInt(), 0xff662391.toInt(), 0xffdc344d.toInt(),
    0xffff9d24.toInt(), 0xfffff9c9.toInt()
)

private fun findFlare(bitmap: Bitmap, edges: Path): PointF {
    val measure = PathMeasure(edges, false)
    val pos = FloatArray(2)
    val center = PointF()
    var best = -1f
    do {
        for (i in 1..31) {
            val t = i / 32f
            if (!measure.getPosTan(measure.length * t, pos, null)) continue
            val pixel = bitmap.getPixel(
                pos[0].toInt().coerceIn(0, bitmap.width - 1),
                pos[1].toInt().coerceIn(0, bitmap.height - 1)
            )
            if (Color.alpha(pixel) == 0) continue
            val score = luma(pixel) + 16f * (1f - abs(2f * t - 1f))
            if (score > best) {
                best = score
                center.set(pos[0], pos[1])
            }
        }
    } while (measure.nextContour())
    return center
}

private fun smoothNoise(x: Float, y: Float): Float {
    val column = x.toInt()
    val row = y.toInt()
    val dx = x - column
    val dy = y - row
    val tx = dx * dx * (3 - 2 * dx)
    val ty = dy * dy * (3 - 2 * dy)
    fun noise(cx: Int, cy: Int) = (transitionNoise(cx, cy) and 255) / 255f
    val topLeft = noise(column, row)
    val bottomLeft = noise(column, row + 1)
    val top = topLeft + tx * (noise(column + 1, row) - topLeft)
    val bottom = bottomLeft + tx * (noise(column + 1, row + 1) - bottomLeft)
    return top + ty * (bottom - top)
}

private fun grain(x: Int, y: Int, unit: Float): Float {
    val size = max(1f, unit * .16f)
    return (transitionNoise((x / size).toInt(), (y / size).toInt()) and 255) / 127.5f - 1f
}

private fun luma(color: Int): Int =
    (54 * Color.red(color) + 183 * Color.green(color) + 19 * Color.blue(color)) ushr 8

private fun mix(color: Int, other: Int, weight: Int): Int {
    fun channel(a: Int, b: Int) = (a * (255 - weight) + b * weight + 127) / 255
    return Color.argb(
        Color.alpha(color),
        channel(Color.red(color), Color.red(other)),
        channel(Color.green(color), Color.green(other)),
        channel(Color.blue(color), Color.blue(other))
    )
}