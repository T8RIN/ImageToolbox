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

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.withSave
import com.t8rin.collages.model.CollageTransition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal fun drawCollageTransitionDecoration(
    canvas: Canvas,
    transition: CollageTransition,
    edges: Path,
    width: Float
) {
    val shortSide = min(canvas.width, canvas.height).toFloat()
    if (width <= 0f || shortSide <= 0f || edges.isEmpty) return
    val shape = when (transition) {
        CollageTransition.Hearts -> heart
        CollageTransition.Sparkles -> sparkle
        CollageTransition.Stars -> star
        CollageTransition.Constellations -> return canvas.drawConstellations(
            edges,
            width,
            shortSide
        )
        CollageTransition.Butterflies -> butterfly
        else -> return
    }

    val measure = PathMeasure(edges, false)
    val position = FloatArray(2)
    val tangent = FloatArray(2)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }
    val spacing = (width * 0.38f).coerceIn(shortSide * 0.026f, shortSide * 0.09f)
    val size = min(width * 0.15f, shortSide * 0.055f)
    val random = Random(7824)
    do {
        val length = measure.length
        var distance = spacing * (0.15f + random.nextFloat() * 0.7f)
        while (distance < length) {
            if (measure.getPosTan(distance, position, tangent)) {
                val offset = (random.nextFloat() - 0.5f) * width * 0.8f
                val radius = size * (0.25f + random.nextFloat() * 0.75f)
                val angle = (random.nextFloat() - 0.5f) * 50f
                val opacity = 125 + random.nextInt(131)
                canvas.withSave {
                    translate(position[0] - tangent[1] * offset, position[1] + tangent[0] * offset)
                    scale(radius, radius)
                    rotate(angle)
                    paint.style = Paint.Style.FILL
                    paint.color = Color.WHITE
                    paint.alpha = opacity
                    paint.shader = glow
                    drawCircle(0f, 0f, 2f, paint)
                    paint.shader = null

                    val outlined = transition == CollageTransition.Hearts ||
                            transition == CollageTransition.Butterflies
                    paint.alpha = if (outlined) opacity / 4 else opacity
                    drawPath(shape, paint)
                    if (outlined) {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 0.3f
                        paint.color = if (transition == CollageTransition.Hearts) 0xffffaeda.toInt()
                        else 0xffc7eeff.toInt()
                        paint.alpha = opacity / 2
                        drawPath(shape, paint)
                        paint.strokeWidth = 0.14f
                        paint.color = Color.WHITE
                        paint.alpha = opacity
                        drawPath(shape, paint)
                    }
                }
            }
            distance += spacing * (0.6f + random.nextFloat() * 0.8f)
        }
    } while (measure.nextContour())
}

private class Asterism(val stars: List<PointF>, val route: IntArray, val brightest: Int)

private val asterisms = listOf(
    // Big Dipper, with the bowl closing at Megrez.
    Asterism(
        listOf(
            PointF(0f, -.26f), PointF(.2f, -.09f), PointF(.39f, -.13f), PointF(.58f, -.06f),
            PointF(.66f, .22f), PointF(.93f, .29f), PointF(1f, -.02f)
        ),
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 3), 6
    ),
    // Orion, with the three closely spaced belt stars across the waist.
    Asterism(
        listOf(
            PointF(.08f, -.33f), PointF(.17f, .25f), PointF(.54f, -.1f), PointF(.5f, 0f),
            PointF(.46f, .1f), PointF(.98f, -.22f), PointF(.85f, .31f)
        ),
        intArrayOf(2, 0, 1, 4, 6, 5, 2, 3, 4), 6
    ),
    // Cassiopeia.
    Asterism(
        listOf(
            PointF(0f, -.22f), PointF(.24f, .21f), PointF(.49f, -.09f),
            PointF(.71f, .27f), PointF(1f, -.25f)
        ),
        intArrayOf(0, 1, 2, 3, 4), 1
    )
)

private val starlight = RadialGradient(
    0f, 0f, 1f, intArrayOf(0xfffff8e6.toInt(), 0xcbbde6ff.toInt(), 0x66749fe3, 0x00749fe3),
    floatArrayOf(0f, .17f, .43f, 1f), Shader.TileMode.CLAMP
)

private fun Canvas.drawConstellations(edges: Path, width: Float, shortSide: Float) {
    val measure = PathMeasure(edges, false)
    val pos = FloatArray(2)
    val tangent = FloatArray(2)
    val points = FloatArray(asterisms.maxOf { it.stars.size } * 2)
    val route = Path()
    val random = Random(217)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }
    var group = 0
    do {
        val length = measure.length
        if (length <= 0f) continue
        val count = (length / (shortSide * .39f)).roundToInt().coerceAtLeast(1)
        val spacing = length / count
        val span = min(spacing * .84f, sqrt(width * shortSide) * .85f)
        val breadth = min(span, width * 2f)
        repeat(count) { index ->
            val chart = asterisms[group++ % asterisms.size]
            val start = spacing * (index + .5f) - span / 2f
            fun locate(along: Float, across: Float) {
                measure.getPosTan(start + span * along, pos, tangent)
                pos[0] -= tangent[1] * breadth * across
                pos[1] += tangent[0] * breadth * across
            }

            paint.style = Paint.Style.FILL
            repeat(8) {
                locate(random.nextFloat(), random.nextFloat() - .5f)
                val radius = span * (.008f + random.nextFloat() * .008f)
                paint.color = 0x95dceaff.toInt()
                drawCircle(pos[0], pos[1], radius, paint)
            }
            for ((i, star) in chart.stars.withIndex()) {
                locate(star.x, star.y)
                points[i * 2] = pos[0]
                points[i * 2 + 1] = pos[1]
            }
            route.rewind()
            for ((i, node) in chart.route.withIndex()) {
                if (i == 0) route.moveTo(points[node * 2], points[node * 2 + 1])
                else route.lineTo(points[node * 2], points[node * 2 + 1])
            }
            paint.style = Paint.Style.STROKE
            paint.color = 0x8a263857.toInt()
            paint.strokeWidth = span * .035f
            drawPath(route, paint)
            paint.color = 0xe9deedff.toInt()
            paint.strokeWidth = span * .016f
            drawPath(route, paint)
            paint.style = Paint.Style.FILL
            for (i in chart.stars.indices) {
                val x = points[i * 2]
                val y = points[i * 2 + 1]
                val bright = i == chart.brightest
                val radius = span * if (bright) .042f else .018f + .004f * (i % 3)
                paint.color = 0xbb283555.toInt()
                drawCircle(x, y, radius * 1.4f, paint)
                if (bright) withSave {
                    translate(x, y)
                    scale(radius * 4f, radius * 4f)
                    paint.color = Color.WHITE
                    paint.shader = starlight
                    drawCircle(0f, 0f, 1f, paint)
                    paint.shader = null
                    scale(.72f, .72f)
                    rotate(12f)
                    paint.color = 0xffffe8b6.toInt()
                    drawPath(sparkle, paint)
                }
                paint.color = if (bright) Color.WHITE else 0xffe6f4ff.toInt()
                drawCircle(x, y, radius, paint)
            }
        }
    } while (measure.nextContour())
}

private val glow = RadialGradient(
    0f, 0f, 2f, 0x80fff5e3.toInt(), 0x00fff5e3, Shader.TileMode.CLAMP
)

private val heart = Path().apply {
    moveTo(0f, 0.95f)
    cubicTo(-0.22f, 0.69f, -1f, 0.16f, -1f, -0.32f)
    cubicTo(-1f, -0.9f, -0.38f, -1.03f, 0f, -0.52f)
    cubicTo(0.38f, -1.03f, 1f, -0.9f, 1f, -0.32f)
    cubicTo(1f, 0.16f, 0.22f, 0.69f, 0f, 0.95f)
    close()
}

private val sparkle = Path().apply {
    moveTo(0f, -1.4f)
    quadTo(0.1f, -0.12f, 1f, 0f)
    quadTo(0.1f, 0.12f, 0f, 1.4f)
    quadTo(-0.1f, 0.12f, -1f, 0f)
    quadTo(-0.1f, -0.12f, 0f, -1.4f)
    close()
}

private val star = Path().apply {
    repeat(10) { index ->
        val angle = PI * (index / 5.0 - 0.5)
        val radius = if (index % 2 == 0) 1f else 0.44f
        val x = cos(angle).toFloat() * radius
        val y = sin(angle).toFloat() * radius
        if (index == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val butterfly = Path().apply {
    moveTo(0f, -0.14f)
    cubicTo(-0.43f, -0.92f, -1.22f, -1.1f, -1.05f, -0.47f)
    quadTo(-0.9f, 0f, -0.53f, 0.15f)
    cubicTo(-0.97f, 0.18f, -0.87f, 0.93f, -0.47f, 0.76f)
    quadTo(-0.12f, 0.52f, 0f, 0.11f)
    quadTo(0.12f, 0.52f, 0.47f, 0.76f)
    cubicTo(0.87f, 0.93f, 0.97f, 0.18f, 0.53f, 0.15f)
    quadTo(0.9f, 0f, 1.05f, -0.47f)
    cubicTo(1.22f, -1.1f, 0.43f, -0.92f, 0f, -0.14f)
    close()
}