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
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathDashPathEffect
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.withSave
import com.t8rin.collages.model.CollageTransition
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal fun drawCollageTransitionTrim(
    canvas: Canvas,
    transition: CollageTransition,
    edges: Path,
    width: Float
) {
    val shortSide = min(canvas.width, canvas.height).toFloat()
    val size = min(width * .43f, shortSide * .046f)
    if (size <= 0f || edges.isEmpty) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }
    when (transition) {
        CollageTransition.Zipper -> canvas.zipper(edges, paint, size, shortSide)
        CollageTransition.Filmstrip -> canvas.filmstrip(edges, paint, size, shortSide)
        CollageTransition.Embroidery -> canvas.embroidery(edges, paint, size, shortSide)
        CollageTransition.NeonArc -> canvas.neonArc(edges, paint, size, shortSide)
        CollageTransition.Wildflowers -> canvas.wildflowers(edges, paint, size, shortSide)
        CollageTransition.Lace -> canvas.lace(edges, paint, size, shortSide)
        CollageTransition.BarbedWire -> canvas.barbedWire(edges, paint, size, shortSide)
        CollageTransition.Pearls -> canvas.pearls(edges, paint, size, shortSide)
        CollageTransition.Bamboo -> canvas.bamboo(edges, paint, size, shortSide)
        CollageTransition.Soundwave -> canvas.soundwave(edges, paint, size, shortSide)
        else -> Unit
    }
}

private fun Canvas.stroke(path: Path, paint: Paint, color: Int, width: Float) {
    paint.style = Paint.Style.STROKE
    paint.color = color
    paint.strokeWidth = width
    drawPath(path, paint)
}

private fun Canvas.stamp(
    edge: Path, paint: Paint, shape: Path, color: Int, size: Float, spacing: Float
) {
    val scaled = Path()
    shape.transform(Matrix().apply { setScale(size, size) }, scaled)
    paint.pathEffect = PathDashPathEffect(scaled, spacing, 0f, PathDashPathEffect.Style.MORPH)
    stroke(edge, paint, color, size)
    paint.pathEffect = null
}

private fun Canvas.zipper(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    stroke(edge, paint, 0xc83b3a3c.toInt(), size * 1.65f)
    stroke(edge, paint, 0xff39302d.toInt(), size * .98f)
    val teeth = Path().apply {
        moveTo(0f, -.63f)
        lineTo(.28f, -.63f)
        lineTo(.24f, -.2f)
        quadTo(.34f, .08f, .18f, .12f)
        quadTo(.04f, .13f, .07f, -.1f)
        close()
        addPath(Path(this), Matrix().apply {
            setScale(1f, -1f)
            postTranslate(.21f, 0f)
        })
    }
    val pitch = max(size * .43f, shortSide * .004f)
    stamp(edge, paint, teeth, 0xffc3b39d.toInt(), size, pitch)
    val glints = Path().apply {
        addRoundRect(.035f, -.56f, .10f, -.19f, .03f, .03f, Path.Direction.CW)
        addRoundRect(.25f, .2f, .315f, .55f, .03f, .03f, Path.Direction.CW)
    }
    stamp(edge, paint, glints, 0xffffe8c4.toInt(), size, pitch)

    val measure = PathMeasure(edge, false)
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    do {
        if (measure.length < size * 4 || !measure.getPosTan(
                measure.length * .43f,
                pos,
                tan
            )
        ) continue
        withSave {
            translate(pos[0], pos[1])
            rotate(Math.toDegrees(atan2(tan[1], tan[0]).toDouble()).toFloat())
            scale(size, size)
            paint.style = Paint.Style.FILL
            paint.color = 0xff67605c.toInt()
            drawPath(zipSlider, paint)
            stroke(zipSlider, paint, 0xffe5d8bf.toInt(), .095f)
            paint.style = Paint.Style.FILL
            paint.color = 0xffd4c7b2.toInt()
            rotate(-17f)
            drawPath(zipPull, paint)
            stroke(zipPull, paint, 0xff68625f.toInt(), .07f)
        }
    } while (measure.nextContour())
}

private val zipSlider = Path().apply {
    moveTo(-.67f, -.62f)
    quadTo(-.95f, 0f, -.67f, .62f)
    cubicTo(-.27f, .82f, .24f, .44f, .64f, .4f)
    quadTo(.91f, 0f, .64f, -.4f)
    cubicTo(.24f, -.44f, -.27f, -.82f, -.67f, -.62f)
    close()
}

private val zipPull = Path().apply {
    addRoundRect(-.17f, -.28f, 1.45f, .28f, .2f, .2f, Path.Direction.CW)
    addRoundRect(.66f, -.14f, 1.2f, .14f, .08f, .08f, Path.Direction.CCW)
}

private fun Canvas.filmstrip(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    val pitch = max(size * 2.35f, shortSide * .008f)
    val sprocketPitch = pitch / 4f
    val windows = DashPathEffect(floatArrayOf(pitch * .94f, pitch * .06f), pitch * .97f)
    val perforations = DashPathEffect(
        floatArrayOf(sprocketPitch * .53f, sprocketPitch * .47f), sprocketPitch * .78f
    )
    paint.style = Paint.Style.STROKE
    paint.strokeCap = Paint.Cap.BUTT

    fun ribbon(width: Float, dash: DashPathEffect? = null): Path {
        paint.strokeWidth = width
        paint.pathEffect = dash
        return Path().also { paint.getFillPath(edge, it) }
    }

    // Dash the seam before widening it so the last window ends cleanly at the edge.
    val film = ribbon(size * 2)
    val holes = ribbon(size * 1.82f, perforations)
    holes.op(ribbon(size * 1.46f), Path.Op.DIFFERENCE)
    film.op(holes, Path.Op.DIFFERENCE)
    film.op(ribbon(size * 1.22f, windows), Path.Op.DIFFERENCE)
    paint.pathEffect = null
    stroke(edge, paint, 0x30f6bc72, size * 2)
    paint.style = Paint.Style.FILL
    paint.color = 0xf3261e1b.toInt()
    drawPath(film, paint)
}

private fun Canvas.embroidery(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    // Two strands catch the fabric at opposite edges and meet in a chain down the seam.
    val thread = Path().apply {
        moveTo(0f, 0f)
        cubicTo(.12f, -.32f, .16f, -.55f, .54f, -.69f)
        cubicTo(.91f, -.53f, .62f, -.04f, 0f, 0f)
        moveTo(.5f, 0f)
        cubicTo(.67f, .31f, .71f, .54f, 1.04f, .69f)
        cubicTo(1.4f, .48f, 1.14f, .04f, .5f, 0f)
    }
    val stitch = Path()
    val spacing = max(size, shortSide * .006f)
    fun strand(thickness: Float, color: Int) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = thickness
        paint.getFillPath(thread, stitch)
        stamp(edge, paint, stitch, color, size, spacing)
    }
    stroke(edge, paint, 0x914d2637.toInt(), size * .14f)
    strand(.23f, 0xe2732c46.toInt())
    strand(.15f, 0xffffa99c.toInt())
    val glint = Path().apply {
        moveTo(.09f, -.10f)
        quadTo(.29f, -.52f, .47f, -.57f)
        moveTo(.57f, .10f)
        quadTo(.76f, .46f, .95f, .56f)
    }
    paint.strokeWidth = .047f
    paint.getFillPath(glint, stitch)
    stamp(edge, paint, stitch, 0xffffe6b7.toInt(), size, spacing)
}

private fun Canvas.neonArc(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    val measure = PathMeasure(edge, false)
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    val random = Random(157)
    val arc = Path()
    val forks = Path()
    do {
        val count =
            (measure.length / max(size * .32f, shortSide * .004f)).roundToInt().coerceAtLeast(1)
        for (i in 0..count) {
            if (!measure.getPosTan(measure.length * i / count, pos, tan)) continue
            val offset = if (i == 0 || i == count) 0f else (random.nextFloat() - .5f) * size * .84f
            val x = pos[0] - tan[1] * offset
            val y = pos[1] + tan[0] * offset
            if (i == 0) arc.moveTo(x, y) else arc.lineTo(x, y)
            if (i % 5 == 2) {
                val side = if (random.nextBoolean()) 1f else -1f
                val dx = -tan[1] * size * side
                val dy = tan[0] * size * side
                val tx = tan[0] * size
                val ty = tan[1] * size
                forks.moveTo(x, y)
                forks.lineTo(x + .4f * dx + .16f * tx, y + .4f * dy + .16f * ty)
                forks.rLineTo(.14f * dx - .24f * tx, .14f * dy - .24f * ty)
                forks.rLineTo(.52f * dx + .34f * tx, .52f * dy + .34f * ty)
            }
        }
    } while (measure.nextContour())
    stroke(arc, paint, 0x347139ff, size * .88f)
    stroke(arc, paint, 0x757b58ff, size * .44f)
    stroke(forks, paint, 0x9a427dfc.toInt(), size * .23f)
    stroke(arc, paint, 0xed74baff.toInt(), size * .21f)
    stroke(forks, paint, 0xffa2eaff.toInt(), size * .073f)
    stroke(arc, paint, Color.WHITE, size * .076f)
}

private fun Canvas.wildflowers(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    val measure = PathMeasure(edge, false)
    val random = Random(631)
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    val spacing = max(size * 1.34f, shortSide * .013f)
    stroke(edge, paint, 0xc8678048.toInt(), size * .09f)
    do {
        var distance = spacing * .46f
        var side = 1f
        while (distance < measure.length) {
            measure.getPosTan(distance, pos, tan)
            withSave {
                translate(pos[0], pos[1])
                rotate(Math.toDegrees(atan2(tan[1], tan[0]).toDouble()).toFloat())
                val radius = size * (.72f + .28f * random.nextFloat())
                scale(radius, side * radius)
                stroke(flowerStem, paint, 0xff698348.toInt(), .078f)
                paint.style = Paint.Style.FILL
                paint.color = 0xff8fa854.toInt()
                drawPath(flowerLeaf, paint)
                translate(.48f, -.68f)
                rotate(random.nextFloat() * 60f)
                val species = random.nextInt(3)
                val petals = if (species == 0) 8 else 5
                paint.color = when (species) {
                    0 -> 0xfffff7cf.toInt()
                    1 -> 0xffa4b6ff.toInt()
                    else -> 0xfffa8279.toInt()
                }
                repeat(petals) {
                    drawOval(-.14f, -.44f, .14f, -.035f, paint)
                    rotate(360f / petals)
                }
                paint.color = if (species == 2) 0xff654733.toInt() else 0xffffc64d.toInt()
                drawCircle(0f, 0f, .117f, paint)
            }
            side = -side
            distance += spacing * (.85f + .30f * random.nextFloat())
        }
    } while (measure.nextContour())
}

private val flowerStem = Path().apply {
    moveTo(0f, 0f)
    quadTo(.31f, -.14f, .48f, -.68f)
}

private val flowerLeaf = Path().apply {
    moveTo(.28f, -.30f)
    quadTo(-.02f, -.28f, -.08f, -.59f)
    quadTo(.23f, -.62f, .28f, -.30f)
    moveTo(.36f, -.43f)
    quadTo(.48f, -.68f, .76f, -.52f)
    quadTo(.61f, -.32f, .36f, -.43f)
}

private fun Canvas.lace(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    val spacing = max(size * 1.6f, shortSide * .009f)
    stamp(edge, paint, laceScallop, 0xf8fff4db.toInt(), size, spacing)
    stamp(edge, paint, laceKnots, Color.WHITE, size, spacing)
}

private val laceScallop = Path().apply {
    moveTo(0f, -.57f)
    lineTo(1.6f, -.57f)
    lineTo(1.6f, .09f)
    cubicTo(1.55f, .39f, 1.27f, .59f, 1.11f, .56f)
    cubicTo(.96f, 1.05f, .64f, 1.05f, .49f, .56f)
    cubicTo(.33f, .59f, .05f, .39f, 0f, .09f)
    close()
    repeat(4) {
        val x = it * .4f
        addOval(x + .06f, -.47f, x + .34f, -.26f, Path.Direction.CCW)
    }
    for (i in -1..1) {
        val petal = Path().apply {
            addOval(.65f, .00f, .95f, .74f, Path.Direction.CCW)
        }
        addPath(petal, Matrix().apply { setRotate(i * 51f, .8f, -.06f) })
    }
}

private val laceKnots = Path().apply {
    for (i in 0..3) addCircle(.2f + i * .4f, -.59f, .082f, Path.Direction.CW)
    addCircle(.8f, .92f, .11f, Path.Direction.CW)
    addCircle(.4f, .55f, .076f, Path.Direction.CW)
    addCircle(1.2f, .55f, .076f, Path.Direction.CW)
}

private fun Canvas.barbedWire(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    val pitch = max(size, shortSide * .007f)
    stroke(edge, paint, 0xfa394046.toInt(), size * .32f)
    stamp(edge, paint, wireTwist, 0xffa6b0ad.toInt(), size, pitch)
    stamp(edge, paint, wireBarbs, 0xff41494c.toInt(), size, pitch * 3)
    stamp(edge, paint, wireHighlights, 0xffdce3d9.toInt(), size, pitch * 3)
}

private val wireTwist = Path().apply {
    moveTo(0f, -.15f)
    cubicTo(.35f, -.27f, .43f, .11f, .77f, .14f)
    lineTo(1f, .08f)
    cubicTo(.6f, .37f, .36f, -.03f, .16f, -.02f)
    close()
}

private val wireBarbs = Path().apply {
    moveTo(.14f, .03f)
    lineTo(-.30f, -.92f)
    lineTo(.43f, -.18f)
    lineTo(.66f, .16f)
    lineTo(1.02f, .90f)
    lineTo(.37f, .31f)
    close()
    for (i in 0..2) {
        val x = .04f + i * .16f
        moveTo(x, -.22f)
        quadTo(x + .14f, -.30f, x + .2f, -.18f)
        lineTo(x + .33f, .24f)
        quadTo(x + .22f, .31f, x + .15f, .22f)
        close()
    }
}

private val wireHighlights = Path().apply {
    for (i in 0..2) {
        val x = .1f + i * .16f
        moveTo(x, -.18f)
        lineTo(x + .08f, -.20f)
        lineTo(x + .18f, .11f)
        close()
    }
}

private inline fun Canvas.alongTrim(
    edge: Path, spacing: Float, size: Float, orient: Boolean, mark: Canvas.(Int) -> Unit
) {
    val measure = PathMeasure(edge, false)
    val pos = FloatArray(2)
    val tangent = if (orient) FloatArray(2) else null
    do {
        val count = (measure.length / spacing).roundToInt().coerceAtLeast(1)
        for (i in 0 until count) {
            if (!measure.getPosTan(measure.length * (i + .5f) / count, pos, tangent)) continue
            withSave {
                translate(pos[0], pos[1])
                if (tangent != null) {
                    rotate(Math.toDegrees(atan2(tangent[1], tangent[0]).toDouble()).toFloat())
                }
                scale(size, size)
                mark(i)
            }
        }
    } while (measure.nextContour())
}

private fun Canvas.pearls(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    stroke(edge, paint, 0xffa47853.toInt(), size * .1f)
    paint.style = Paint.Style.FILL
    alongTrim(edge, max(size * 1.02f, shortSide * .007f), size, orient = false) { i ->
        val radius = if (i % 2 == 0) .65f else .34f
        scale(radius, radius)
        paint.color = 0x603b2841
        drawOval(-.86f, -.72f, 1.08f, 1.12f, paint)
        paint.color = Color.WHITE
        paint.shader = nacre
        drawCircle(0f, 0f, 1f, paint)
        paint.shader = null
        drawOval(-.46f, -.59f, -.10f, -.38f, paint)
    }
}

private val nacre = RadialGradient(
    -.30f, -.43f, 1.57f,
    intArrayOf(
        0xfffffef3.toInt(), 0xfff4e9dd.toInt(), 0xffdfc7c3.toInt(),
        0xff9895a6.toInt(), 0xffcec5c1.toInt()
    ),
    floatArrayOf(0f, .29f, .56f, .83f, 1f),
    Shader.TileMode.CLAMP
)

private fun Canvas.bamboo(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    stroke(edge, paint, 0xff58683a.toInt(), size * .48f)
    stroke(edge, paint, 0xff92a84f.toInt(), size * .35f)
    alongTrim(edge, max(size * 2.9f, shortSide * .017f), size, orient = true) { i ->
        scale(1f, if (i % 2 == 0) 1f else -1f)
        paint.style = Paint.Style.FILL
        paint.color = 0xff59663d.toInt()
        drawRoundRect(-.09f, -.30f, .14f, .3f, .05f, .05f, paint)
        paint.color = 0xffd1d887.toInt()
        drawRoundRect(-.10f, -.29f, -.02f, .29f, .04f, .04f, paint)
        stroke(bambooTwig, paint, 0xff6f733d.toInt(), .085f)
        paint.style = Paint.Style.FILL
        paint.color = if (i % 3 == 0) 0xff809b45.toInt() else 0xff557e41.toInt()
        drawPath(bambooLeaves, paint)
    }
}

private val bambooTwig = Path().apply {
    moveTo(.02f, -.18f)
    quadTo(.3f, -.69f, 1.27f, -.78f)
}

private val bambooLeaves = Path().apply {
    moveTo(.48f, -.60f)
    quadTo(.22f, -.86f, .24f, -1.24f)
    quadTo(.69f, -.94f, .48f, -.60f)
    moveTo(.85f, -.72f)
    quadTo(.72f, -.39f, 1.22f, -.28f)
    quadTo(1.14f, -.62f, .85f, -.72f)
    moveTo(1.02f, -.75f)
    quadTo(1.19f, -1.07f, 1.65f, -1.16f)
    quadTo(1.43f, -.71f, 1.02f, -.75f)
}

private fun Canvas.soundwave(edge: Path, paint: Paint, size: Float, shortSide: Float) {
    val measure = PathMeasure(edge, false)
    val period = max(size * 1.3f, shortSide * .012f)
    val pos = FloatArray(2)
    val tan = FloatArray(2)
    val wave = Path()
    do {
        val count = (measure.length / period * 10).roundToInt().coerceAtLeast(1)
        for (i in 0..count) {
            val distance = measure.length * i / count
            if (!measure.getPosTan(distance, pos, tan)) continue
            val t = distance / period
            val envelope = .12f + .88f * abs(sin(t * .48f) * sin(t * .17f + 1.3f))
            val offset = size * envelope * (sin(t * 6.28f) + .22f * sin(t * 12.56f))
            val x = pos[0] - tan[1] * offset
            val y = pos[1] + tan[0] * offset
            if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
        }
    } while (measure.nextContour())
    stroke(edge, paint, 0x7d2f3154, size * .065f)
    stroke(wave, paint, 0x9b302e4f.toInt(), size * .23f)
    paint.shader = LinearGradient(
        0f, 0f, width * .67f, height * .8f,
        intArrayOf(0xff8afccb.toInt(), 0xff61dfff.toInt(), 0xffc599ff.toInt(), 0xffff95a2.toInt()),
        null, Shader.TileMode.MIRROR
    )
    stroke(wave, paint, Color.WHITE, size * .13f)
    paint.shader = null
}