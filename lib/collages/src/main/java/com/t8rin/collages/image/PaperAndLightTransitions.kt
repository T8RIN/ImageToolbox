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
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.withSave
import com.t8rin.collages.model.CollageTransition
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal fun drawPaperOrLightTransition(
    canvas: Canvas,
    transition: CollageTransition,
    edges: Path,
    width: Float
) {
    val shortSide = min(canvas.width, canvas.height).toFloat()
    if (width <= 0f || shortSide <= 0f || edges.isEmpty) return
    val measure = PathMeasure(edges, false)
    val random = Random(9317)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    do {
        if (measure.length <= 0f) continue
        when (transition) {
            CollageTransition.TornPaper ->
                drawTornEdge(
                    canvas,
                    measure,
                    paint,
                    random,
                    min(width, shortSide * .48f),
                    shortSide
                )

            CollageTransition.LightLeak ->
                drawLightLeak(canvas, measure, paint, random, width, shortSide)

            else -> return
        }
    } while (measure.nextContour())
}

private fun drawTornEdge(
    canvas: Canvas,
    edge: PathMeasure,
    paint: Paint,
    random: Random,
    width: Float,
    shortSide: Float
) {
    val steps = (edge.length / max(width * .027f, shortSide * .0024f)).roundToInt().coerceAtLeast(1)
    val farSide = FloatArray((steps + 1) * 2)
    val position = FloatArray(2)
    val tangent = FloatArray(2)
    val paper = Path()
    val fibers = Path()
    val phase = random.nextFloat() * 6.28f
    for (i in 0..steps) {
        val distance = edge.length * i / steps
        edge.getPosTan(distance, position, tangent)
        val drift = .017f * sin(distance / width * 4.3f + phase) +
                .008f * cos(distance / width * 13f + phase)
        val near = width * (drift - .04f - random.nextFloat() * .045f)
        val far = width * (drift + .026f + random.nextFloat() * .035f)
        val x = position[0] - tangent[1] * near
        val y = position[1] + tangent[0] * near
        if (i == 0) paper.moveTo(x, y) else paper.lineTo(x, y)
        farSide[i * 2] = position[0] - tangent[1] * far
        farSide[i * 2 + 1] = position[1] + tangent[0] * far
        val fiber = (far - near) * (.18f + random.nextFloat() * .53f)
        val slant = width * (.02f + random.nextFloat() * .07f)
        fibers.moveTo(x, y)
        fibers.lineTo(
            x - tangent[1] * fiber + tangent[0] * slant,
            y + tangent[0] * fiber + tangent[1] * slant
        )
    }
    for (i in steps downTo 0) paper.lineTo(farSide[i * 2], farSide[i * 2 + 1])
    paper.close()
    canvas.withSave {
        translate(width * .014f, width * .03f)
        paint.style = Paint.Style.FILL_AND_STROKE
        paint.strokeWidth = width * .021f
        paint.color = 0x35291e19
        drawPath(paper, paint)
    }
    paint.style = Paint.Style.FILL
    paint.color = 0xfff5efdf.toInt()
    canvas.drawPath(paper, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = width * .008f
    paint.color = 0x527d654f
    canvas.drawPath(fibers, paint)
}

private fun drawLightLeak(
    canvas: Canvas,
    edge: PathMeasure,
    paint: Paint,
    random: Random,
    width: Float,
    shortSide: Float
) {
    val spacing = max(shortSide * .04f, width * .58f)
    val count = (edge.length / spacing).roundToInt().coerceAtLeast(1)
    val position = FloatArray(2)
    val tangent = FloatArray(2)
    paint.shader = filmGlow
    paint.style = Paint.Style.FILL
    for (i in 0 until count) {
        val distance = edge.length * (i + .25f + random.nextFloat() * .5f) / count
        edge.getPosTan(distance, position, tangent)
        val offset = width * (random.nextFloat() - .37f) * .42f
        val radius = width * (.32f + random.nextFloat() * .36f)
        val length = spacing * (1.2f + random.nextFloat() * 1.1f)
        canvas.withSave {
            translate(position[0] - tangent[1] * offset, position[1] + tangent[0] * offset)
            rotate(Math.toDegrees(atan2(tangent[1], tangent[0]).toDouble()).toFloat())
            scale(length, radius)
            paint.alpha = 100 + random.nextInt(125)
            drawCircle(0f, 0f, 1f, paint)
        }
    }
}

private val filmGlow = RadialGradient(
    0f, 0f, 1f,
    intArrayOf(
        0xfffef2be.toInt(), 0xddffc273.toInt(), 0x9dff702d.toInt(), 0x51ec3527, 0x00dd3027
    ),
    floatArrayOf(0f, .16f, .42f, .70f, 1f),
    Shader.TileMode.CLAMP
)