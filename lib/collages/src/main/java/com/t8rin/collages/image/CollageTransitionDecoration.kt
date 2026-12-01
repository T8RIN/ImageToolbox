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
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.withSave
import com.t8rin.collages.model.CollageTransition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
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