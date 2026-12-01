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
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal class GlassBand(val path: Path, val width: Float, val clip: Path? = null)

// Keep slot boundaries at output resolution when the optical map is downsampled.
internal fun glassClip(bands: List<GlassBand>): Path? {
    val common = bands.first().clip
    if (bands.all { it.clip === common }) return common
    val stroke = Paint().apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val area = Path()
    return Path().apply {
        for (band in bands) {
            if (band.clip != null) op(band.clip, Path.Op.UNION) else {
                stroke.strokeWidth = band.width
                stroke.getFillPath(band.path, area)
                op(area, Path.Op.UNION)
            }
        }
    }
}

// A single field bends the photo across every branch. Its phase stays in collage coordinates
// so a short edge, a curved edge and the start of a closed path all meet without a phase jump.
internal fun drawLiquidGlassSurface(
    canvas: Canvas, bitmap: Bitmap, bands: List<GlassBand>, width: Float, bounds: RectF,
    scale: Float, photoWidth: Int, photoHeight: Int
) {
    val centerX = photoWidth / 2f
    val centerY = photoHeight / 2f
    val wavelength = max(width, min(photoWidth, photoHeight) * .24f)
    val w = bitmap.width
    val h = bitmap.height
    val coverage = if (bands.any { it.clip !== bands.first().clip }) createBitmap(w, h) else null
    val coverageCanvas = coverage?.let { Canvas(it) }?.apply {
        scale(w / bounds.width(), h / bounds.height())
        translate(-bounds.left, -bounds.top)
    }
    val paint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.LIGHTEN) }
    val matrix = Matrix()
    val pos = FloatArray(2)
    val stops = FloatArray(33) { it / 32f }
    val profiles = mutableMapOf<Float, RadialGradient>()
    val pixels = IntArray(w * h)
    val clipped = try {
        for (band in bands) {
            val radius = band.width * .445f
            val profile = profiles.getOrPut(band.width) {
                val colors = IntArray(stops.size) { i ->
                    val t = 1f - stops[i]
                    val level = (255f * (band.width / width) * t * t * (3f - 2f * t)).roundToInt()
                    Color.rgb(level, level, level)
                }
                RadialGradient(0f, 0f, 1f, colors, stops, Shader.TileMode.CLAMP)
            }
            paint.shader = profile
            val measure = PathMeasure(band.path, false)
            coverageCanvas?.save()
            band.clip?.let { coverageCanvas?.clipPath(it) }
            do {
                val length = measure.length
                if (length <= 0f) continue
                val steps =
                    ceil(length / max(1f / scale, band.width * .05f)).toInt().coerceAtLeast(1)
                for (i in 0..steps) {
                    if (!measure.getPosTan(length * i / steps, pos, null)) continue
                    val u = (pos[0] - centerX) / wavelength
                    val v = (pos[1] - centerY) / wavelength
                    val x = pos[0] + band.width * .054f * sin(4.12f * v + 1.5f * u + .4f)
                    val y = pos[1] + band.width * .038f * sin(3.2f * u - 2.1f * v + .2f)
                    matrix.setScale(radius, radius)
                    matrix.postTranslate(x, y)
                    profile.setLocalMatrix(matrix)
                    canvas.drawCircle(x, y, radius, paint)
                    coverageCanvas?.drawCircle(x, y, radius, paint)
                }
            } while (measure.nextContour())
            coverageCanvas?.restore()
        }
        coverage?.let {
            it.getPixels(pixels, 0, w, 0, 0, w, h)
            ByteArray(pixels.size) { i -> pixels[i].toByte() }
        }
    } finally {
        coverage?.recycle()
    }

    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val column =
        FloatArray(w) { (bounds.left + (it + .5f) * bounds.width() / w - centerX) / wavelength }
    for (y in 0 until h) {
        val v = (bounds.top + (y + .5f) * bounds.height() / h - centerY) / wavelength
        for (x in 0 until w) {
            val i = y * w + x
            val height = pixels[i] and 255
            if (height == 0) {
                pixels[i] = 0x00808000
                continue
            }
            val u = column[x]
            val phase = 3.45f * v + 1.6f * u + .48f * waveSin(2.25f * u - 1.42f * v + .9f)
            val drift = .75f + .25f * waveCos(3.2f * u - 1.3f * v)
            val envelope = height / 255f
            val dx = .64f * envelope * waveSin(phase + .7f) * drift
            val dy = .91f * envelope * waveCos(phase + 2.6f * u + 1.1f)
            val light = (.45f + .55f * waveCos(6f * v - 4.1f * u - .1f)).coerceAtLeast(.03f)
            val opacity = clipped?.let { it[i].toInt() and 255 } ?: height
            pixels[i] = Color.argb(
                min(255, opacity * 16), 128 + (127f * dx).roundToInt(),
                128 + (127f * dy).roundToInt(), (light * 255f).roundToInt()
            )
        }
    }

    // Light concentrates where the displaced image squeezes together. Measure across the
    // unclipped surface so a slot's hard clip never creates a bright outline of its own.
    val sample = (width * scale * .025f).roundToInt().coerceIn(1, 12)
    val derivative = width * scale * .18f / (2 * sample * 127f)
    for (y in 0 until h) {
        val above = max(0, y - sample) * w
        val below = min(h - 1, y + sample) * w
        for (x in 0 until w) {
            val i = y * w + x
            val color = pixels[i]
            if (Color.alpha(color) == 0) continue
            val left = Color.red(pixels[y * w + max(0, x - sample)])
            val right = Color.red(pixels[y * w + min(w - 1, x + sample)])
            val top = Color.green(pixels[above + x])
            val bottom = Color.green(pixels[below + x])
            val compression = (left - right + top - bottom) * derivative
            val glint = ((compression - .18f) * .9f).coerceIn(0f, .32f)
            pixels[i] = (color and -256) or (Color.blue(color) * glint).roundToInt()
        }
    }
    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
}

private const val WaveSize = 2048
private val waveScale = (WaveSize / (2.0 * Math.PI)).toFloat()
private val waveValues = FloatArray(WaveSize) { sin(it * (2.0 * Math.PI / WaveSize)).toFloat() }

private fun waveSin(phase: Float) = waveValues[(phase * waveScale).roundToInt() and (WaveSize - 1)]

private fun waveCos(phase: Float) =
    waveValues[((phase * waveScale).roundToInt() + WaveSize / 4) and (WaveSize - 1)]