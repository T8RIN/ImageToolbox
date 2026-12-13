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

package com.t8rin.imagetoolbox.feature.draw.presentation.components.utils

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.pt
import com.t8rin.imagetoolbox.feature.draw.domain.DrawLineStyle
import com.t8rin.imagetoolbox.feature.draw.domain.DrawMode
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@RunWith(AndroidJUnit4::class)
class DrawGradientTest {

    @Test
    fun changingAndClearingAnOutlinedFillPreservesTheShape() {
        val geometry = GradientGeometry(angle = 45f)
        listOf(
            DrawPathMode.OutlinedOval(),
            DrawPathMode.OutlinedTriangle(),
            DrawPathMode.OutlinedRect(cornerRadius = 12f),
            DrawPathMode.OutlinedPolygon(vertices = 6),
            DrawPathMode.OutlinedStar(vertices = 8, innerRadiusRatio = 0.3f)
        ).forEach { mode ->
            val gradient = mode.updateOutlined(fillGradientPalette = GradientPalette.Turbo)
                .updateOutlinedGradientGeometry(geometry)
            assertEquals(GradientPalette.Turbo, gradient.outlinedFillGradientPalette)
            assertEquals(geometry, gradient.outlinedFillGradientGeometry)

            val solid = gradient.updateOutlined(androidx.compose.ui.graphics.Color.Red)
            assertEquals(Color.RED, solid.outlinedFillColor?.colorInt)
            assertEquals(null, solid.outlinedFillGradientPalette)
            assertEquals(geometry, solid.outlinedFillGradientGeometry)
            val cleared = solid.updateOutlined(null)
                .updateOutlinedGradientGeometry(GradientGeometry())
            assertEquals(mode, cleared)
        }
    }

    @Test
    fun gradientIsAvailableOnlyForNativeLineStyles() {
        assertTrue(DrawLineStyle.None.supportsGradient)
        assertTrue(DrawLineStyle.Dashed().supportsGradient)
        assertTrue(DrawLineStyle.DotDashed.supportsGradient)
        assertFalse(DrawLineStyle.ZigZag().supportsGradient)
        assertFalse(DrawLineStyle.Stamped<Any>().supportsGradient)
    }

    @Test
    fun highlighterCrossingsDoNotRecolourUntouchedPartsOfTheStroke() {
        val size = 1000
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val brush = createDrawPaint(
            strokeWidth = 65.pt,
            isEraserOn = false,
            drawColor = androidx.compose.ui.graphics.Color.White.copy(alpha = .4f),
            brushSoftness = 0.pt,
            drawMode = DrawMode.Highlighter,
            canvasSize = IntegerSize(size, size),
            drawPathMode = DrawPathMode.Free,
            drawLineStyle = DrawLineStyle.None,
            context = context
        )
        val path = Path().apply {
            moveTo(100f, 450f)
            lineTo(900f, 450f)
        }
        val continuation = Path().apply {
            moveTo(900f, 450f)
            lineTo(900f, 800f)
            lineTo(100f, 100f)
        }
        val base = bitmap(size)
        val actual = bitmap(size)
        val mask = bitmap(size)
        Canvas(base).drawPathWithGradient(
            path, brush, GradientPalette.Turbo, false, IntegerSize(size, size)
        )
        path.lineTo(900f, 800f)
        path.lineTo(100f, 100f)
        Canvas(actual).drawPathWithGradient(
            path, brush, GradientPalette.Turbo, false, IntegerSize(size, size)
        )
        Canvas(mask).drawPath(continuation, Paint(brush).apply {
            color = Color.WHITE
            alpha = 255
            strokeWidth += 4f
        })
        File(context.getExternalFilesDir(null), "highlighter-crossing.png").outputStream().use {
            actual.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        var recoloured = 0
        var worst = 0
        var alphaBuildUp = 0
        for (y in 0 until size) for (x in 0 until size) {
            val before = base.getPixel(x, y)
            val after = actual.getPixel(x, y)
            if (Color.alpha(after) > brush.alpha) alphaBuildUp++
            if (Color.alpha(before) == brush.alpha && mask.getPixel(x, y) == 0) {
                val difference = listOf(0, 8, 16).maxOf { shift ->
                    abs((before ushr shift and 255) - (after ushr shift and 255))
                }
                if (difference > 3) recoloured++
                worst = maxOf(worst, difference)
            }
        }
        base.recycle()
        actual.recycle()
        mask.recycle()
        assertEquals("Highlighter alpha accumulated at self intersections", 0, alphaBuildUp)
        assertEquals("Crossing recoloured $recoloured untouched pixels (max $worst)", 0, recoloured)
    }

    @Test
    fun highlighterCacheRestoresSquareTipsAndInvalidatesJoinSettings() {
        val size = 512
        val palette = GradientPalette.Custom(
            listOf(0x80336699.toInt(), 0x80996633.toInt()).map(::ColorModel)
        )
        val points = listOf(
            50f to 220f, 230f to 220f, 460f to 220f,
            460f to 410f, 290f to 280f, 50f to 70f
        )
        val cache = GradientStrokeCache()
        try {
            for (join in listOf(
                Paint.Join.MITER,
                Paint.Join.ROUND,
                Paint.Join.BEVEL,
                Paint.Join.MITER
            )) {
                val brush = paint(102).apply {
                    strokeWidth = 64f
                    strokeCap = Paint.Cap.SQUARE
                    strokeJoin = join
                }
                for (count in listOf(2, 3, 4, 5, 6, 4, 6)) {
                    val path = Path().apply {
                        moveTo(points[0].first, points[0].second)
                        for ([x, y] in points.take(count).drop(1)) lineTo(x, y)
                    }
                    val actual = bitmap(size)
                    val expected = bitmap(size)
                    val fresh = GradientStrokeCache()
                    for ([target, renderer] in listOf(actual to cache, expected to fresh)) {
                        Canvas(target).drawPathWithGradient(
                            path, brush, palette, false, IntegerSize(size, size),
                            cache = renderer, gradientLength = .25f, isGradientMirrored = true
                        )
                    }
                    fresh.clear()
                    assertTrue("Stale highlighter tip at $join / $count", expected.sameAs(actual))
                    actual.recycle()
                    expected.recycle()
                }
            }
        } finally {
            cache.clear()
        }
    }

    @Test
    fun tightTurnsAndSelfIntersectionsKeepNativeStrokeCoverage() {
        val path = curl()
        for (softness in listOf(0f, 4f, 16f)) {
            val actual = render(path, softness = softness, alpha = 100)
            val expected = bitmap().also {
                Canvas(it).drawPath(path, paint(255, softness))
            }
            var maxDifference = 0
            var worstPixel = ""
            var expectedCoverage = 0L
            var actualCoverage = 0L
            for (y in 0 until SIZE) for (x in 0 until SIZE) {
                val expectedAlpha = (Color.alpha(expected.getPixel(x, y)) * 100 + 127) / 255
                val actualAlpha = Color.alpha(actual.getPixel(x, y))
                assertTrue("Stroke opacity accumulated at $x,$y", actualAlpha <= 100)
                expectedCoverage += expectedAlpha
                actualCoverage += actualAlpha
                val difference = abs(expectedAlpha - actualAlpha)
                if (difference > maxDifference) {
                    maxDifference = difference
                    worstPixel = "$x,$y: expected $expectedAlpha, actual $actualAlpha"
                }
            }
            val tolerance = if (softness == 0f) 2 else 10
            assertTrue(
                "Coverage differs by $maxDifference at softness $softness ($worstPixel)",
                maxDifference <= tolerance
            )
            assertTrue(
                "Stroke coverage changed",
                abs(actualCoverage - expectedCoverage) < expectedCoverage * 0.03f
            )
            actual.recycle()
            expected.recycle()
        }
    }

    @Test
    fun sharpReversalsKeepThePaletteColourAtTheOuterEdge() {
        val size = 1024
        val palette = GradientPalette.Custom(
            (listOf(Color.RED) + List(8) { Color.CYAN }).map(::ColorModel)
        )
        val path = Path().apply {
            moveTo(200f, 644f)
            lineTo(280f, 330f)
            lineTo(300f, 640f)
        }
        for (width in listOf(12f, 40f)) {
            val brush = paint().apply { strokeWidth = width }
            val coverage = bitmap(size).also { Canvas(it).drawPath(path, brush) }
            for (length in listOf(.5f, 1f)) for (mirror in listOf(false, true)) {
                val image = bitmap(size)
                Canvas(image).drawPathWithGradient(
                    path, brush, palette, false, IntegerSize(size, size),
                    gradientLength = length, isGradientMirrored = mirror
                )
                for (y in 305..350) for (x in 255..305) {
                    val alpha = Color.alpha(coverage.getPixel(x, y)) / 255f
                    if (alpha < .1f) continue
                    val actual = image.getPixel(x, y)
                    for (shift in listOf(0, 8, 16)) {
                        val error = abs(
                            (actual ushr shift and 255) - (Color.CYAN ushr shift and 255)
                        ) * alpha
                        assertTrue(
                            "Turn edge exposes another colour at $x,$y ($width/$length/$mirror): $error",
                            error <= 2f
                        )
                    }
                }
                image.recycle()
            }
            coverage.recycle()
        }
    }

    @Test
    fun roundCapsAndSingleDabsStayRound() {
        val line = Path().apply { moveTo(80f, 128f); lineTo(176f, 128f) }
        val image = render(line)
        assertEquals(255, Color.alpha(image.getPixel(65, 128)))
        assertEquals(0, Color.alpha(image.getPixel(62, 110)))
        val dot = render(Path().apply { moveTo(128f, 128f); lineTo(128f, 128f) })
        assertEquals(255, Color.alpha(dot.getPixel(128, 128)))
        assertEquals(0, Color.alpha(dot.getPixel(110, 110)))
        image.recycle()
        dot.recycle()
    }

    @Test
    fun softDabPreservesItsColourThroughTheTransparentEdge() {
        val dot = render(Path().apply { moveTo(128f, 128f); lineTo(128f, 128f) }, softness = 12f)
        val colour = GradientPalette.SoftRainbow.colors.first().colorInt
        for (y in 80..176) for (x in 80..176) {
            val pixel = dot.getPixel(x, y)
            if (Color.alpha(pixel) >= 32) {
                val alpha = Color.alpha(pixel) / 255f
                for (shift in listOf(0, 8, 16)) {
                    val error =
                        abs(((pixel ushr shift) and 255) - ((colour ushr shift) and 255)) * alpha
                    assertTrue("Premultiplied edge error: $error", error <= 1.5f)
                }
            }
        }
        dot.recycle()
    }

    @Test
    fun squareCapsKeepTheirCorners() {
        val path = Path().apply { moveTo(80f, 128f); lineTo(176f, 128f) }
        val image = bitmap()
        Canvas(image).drawPathWithGradient(
            path, paint().apply { strokeCap = Paint.Cap.SQUARE },
            GradientPalette.SoftRainbow, false, IntegerSize(SIZE, SIZE)
        )
        assertEquals(255, Color.alpha(image.getPixel(61, 109)))
        image.recycle()
    }

    @Test
    fun repairingCoveragePreservesDashedLineGaps() {
        val path = Path().apply { moveTo(20f, 128f); lineTo(236f, 128f) }
        val brush = paint().apply {
            strokeWidth = 12f
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(20f, 40f), 0f)
        }
        val actual = bitmap()
        val expected = bitmap()
        Canvas(actual).drawPathWithGradient(
            path, brush, GradientPalette.SoftRainbow, false, IntegerSize(SIZE, SIZE)
        )
        Canvas(expected).drawPath(path, brush)
        for (y in 0 until SIZE) for (x in 0 until SIZE) {
            assertTrue(
                "Dash coverage changed at $x,$y",
                abs(Color.alpha(actual.getPixel(x, y)) - Color.alpha(expected.getPixel(x, y))) <= 2
            )
        }
        actual.recycle()
        expected.recycle()
    }

    @Test
    fun softnessFeathersTheEdgeWithoutSegmentSeams() {
        val path = Path().apply { moveTo(50f, 128f); lineTo(206f, 128f) }
        val hard = render(path)
        val soft = render(path, softness = 12f)
        assertEquals(0, Color.alpha(hard.getPixel(128, 102)))
        assertTrue(Color.alpha(soft.getPixel(128, 102)) in 1..120)
        val edge = Color.alpha(soft.getPixel(100, 108))
        for (x in 80..175) {
            assertTrue(abs(Color.alpha(soft.getPixel(x, 108)) - edge) <= 2)
        }
        hard.recycle()
        soft.recycle()
    }

    @Test
    fun extendingAStrokeDoesNotRecolourItsExistingBody() {
        val short = render(Path().apply { moveTo(40f, 128f); lineTo(140f, 128f) })
        val long = render(Path().apply { moveTo(40f, 128f); lineTo(220f, 128f) })
        for (x in 45..115) for (y in 112..144) {
            assertEquals("Colour moved at $x,$y", short.getPixel(x, y), long.getPixel(x, y))
        }
        short.recycle()
        long.recycle()
    }

    @Test
    fun mirroredContoursUseTheSameColours() {
        val path = Path().apply {
            moveTo(30f, 60f); lineTo(210f, 60f)
            moveTo(30f, 190f); lineTo(210f, 190f)
        }
        val image = render(path)
        for (x in 35..205) assertEquals(image.getPixel(x, 60), image.getPixel(x, 190))
        image.recycle()
    }

    @Test
    fun closedContoursJoinWithoutAColourSeam() {
        val circle = render(Path().apply { addCircle(128f, 128f, 70f, Path.Direction.CW) })
        val before = circle.getPixel(198, 127)
        val after = circle.getPixel(198, 129)
        val difference = abs(Color.red(before) - Color.red(after)) +
                abs(Color.green(before) - Color.green(after)) +
                abs(Color.blue(before) - Color.blue(after))
        assertTrue("Closed contour colour seam: $difference", difference < 25)
        circle.recycle()
    }

    @Test
    fun exportScalePreservesTheGradient() {
        val path = curl()
        val small = render(path)
        val large = bitmap(SIZE * 3)
        val scaled = Path(path).apply { transform(Matrix().apply { setScale(3f, 3f) }) }
        Canvas(large).drawPathWithGradient(
            scaled, paint().apply { strokeWidth *= 3f }, GradientPalette.SoftRainbow,
            false, IntegerSize(SIZE * 3, SIZE * 3)
        )
        var totalError = 0L
        var samples = 0
        for (y in 1 until SIZE - 1) for (x in 1 until SIZE - 1) {
            val a = small.getPixel(x, y)
            val b = large.getPixel(x * 3 + 1, y * 3 + 1)
            val neighbours = listOf(
                small.getPixel(x - 1, y),
                small.getPixel(x + 1, y),
                small.getPixel(x, y - 1),
                small.getPixel(x, y + 1)
            )
            val smoothInterior = neighbours.all {
                Color.alpha(it) == 255 && abs(Color.red(it) - Color.red(a)) +
                        abs(Color.green(it) - Color.green(a)) + abs(Color.blue(it) - Color.blue(a)) < 30
            }
            if (Color.alpha(a) == 255 && Color.alpha(b) == 255 && smoothInterior) {
                totalError += abs(Color.red(a) - Color.red(b)) +
                        abs(Color.green(a) - Color.green(b)) + abs(Color.blue(a) - Color.blue(b))
                samples++
            }
        }
        assertTrue("Insufficient interior samples", samples > 5000)
        assertTrue(
            "Scale colour error: ${totalError.toFloat() / samples}",
            totalError.toFloat() / samples < 4f
        )
        small.recycle()
        large.recycle()
    }

    @Test
    fun renderVisualSamples() {
        val gallery = Bitmap.createBitmap(768, 768, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(gallery)
        canvas.drawColor(Color.rgb(245, 245, 245))
        for ([row, softness] in listOf(0f, 6f, 16f).withIndex()) {
            for ([column, path] in listOf(curl(), Path().apply {
                moveTo(40f, 60f); lineTo(190f, 60f); lineTo(70f, 190f); lineTo(210f, 190f)
            }, Path().apply {
                moveTo(30f, 130f)
                cubicTo(30f, 10f, 230f, 10f, 200f, 150f)
                cubicTo(170f, 260f, 50f, 240f, 60f, 120f)
                cubicTo(65f, 50f, 185f, 80f, 150f, 165f)
            }).withIndex()) {
                val image = render(path, softness, if (column == 1) 100 else 255)
                canvas.drawBitmap(image, column * 256f, row * 256f, null)
                image.recycle()
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), "gradient-brush-samples.png").outputStream().use {
            gallery.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        gallery.recycle()

        val largePath = curl().apply { transform(Matrix().apply { setScale(4f, 4f) }) }
        val target = bitmap(1024)
        val timings = mutableListOf<Long>()
        for (softness in listOf(0f, 24f)) repeat(3) {
            target.eraseColor(Color.TRANSPARENT)
            val started = System.nanoTime()
            Canvas(target).drawPathWithGradient(
                largePath, paint().apply { strokeWidth = 80f }, GradientPalette.SoftRainbow,
                false, IntegerSize(1024, 1024), softness
            )
            timings += (System.nanoTime() - started) / 1_000_000
        }
        File(
            context.getExternalFilesDir(null),
            "gradient-brush-timings.txt"
        ).writeText(timings.toString())
        target.recycle()
    }

    @Test
    fun wideCrossingsAtFullResolution() {
        val path = Path().apply {
            moveTo(230f, 200f)
            cubicTo(720f, 230f, 260f, 760f, 780f, 800f)
            cubicTo(1130f, 820f, 900f, 190f, 380f, 590f)
            cubicTo(-160f, 1030f, 650f, 1070f, 700f, 150f)
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (width in listOf(40f, 180f, 350f)) {
            val target = bitmap(1200)
            val durations = mutableListOf<Long>()
            repeat(5) {
                target.eraseColor(Color.WHITE)
                val started = System.nanoTime()
                Canvas(target).drawPathWithGradient(
                    path, paint().apply { strokeWidth = width }, GradientPalette.Turbo,
                    false, IntegerSize(1200, 1200)
                )
                durations += (System.nanoTime() - started) / 1_000_000
            }
            File(context.getExternalFilesDir(null), "crossings-${width.toInt()}.png").outputStream()
                .use {
                    target.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            File(context.getExternalFilesDir(null), "crossings-${width.toInt()}.txt").writeText(
                durations.toString()
            )
            target.recycle()
        }
    }

    @Test
    fun incrementalStrokeMatchesFreshRender() {
        val cache = GradientStrokeCache()
        val target = bitmap(1200)
        val path = Path()
        val durations = mutableListOf<Long>()
        val brush = paint(150).apply { strokeWidth = 180f }
        try {
            for (index in 0..160) {
                val t = index * 0.055f
                val x = 600f + 420f * sin(t)
                val y = 600f + 420f * sin(t * 1.8f)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                target.eraseColor(Color.TRANSPARENT)
                val started = System.nanoTime()
                Canvas(target).drawPathWithGradient(
                    path,
                    brush,
                    GradientPalette.SoftRainbow,
                    false,
                    IntegerSize(1200, 1200),
                    cache = cache,
                    gradientLength = .1f,
                    isGradientMirrored = true
                )
                if (index > 20) durations += (System.nanoTime() - started) / 1_000_000
                if (index in listOf(20, 79, 160)) {
                    val expected = bitmap(1200)
                    GradientStrokeCache().let { fresh ->
                        Canvas(expected).drawPathWithGradient(
                            path,
                            brush,
                            GradientPalette.SoftRainbow,
                            false,
                            IntegerSize(1200, 1200),
                            cache = fresh,
                            gradientLength = .1f,
                            isGradientMirrored = true
                        )
                        fresh.clear()
                    }
                    assertTrue(
                        "Incremental rendering changed event $index",
                        expected.sameAs(target)
                    )
                    expected.recycle()
                }
            }
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            File(context.getExternalFilesDir(null), "incremental-timings.txt").writeText(
                "median=${durations.sorted()[durations.size / 2]}, p95=${durations.sorted()[(durations.size * 0.95).toInt()]}, max=${durations.max()} ms"
            )
            File(context.getExternalFilesDir(null), "incremental-crossings.png").outputStream()
                .use {
                    target.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            path.reset()
            path.moveTo(200f, 150f)
            path.quadTo(800f, 1100f, 1000f, 250f)
            for (softness in listOf(0f, 24f)) {
                target.eraseColor(Color.TRANSPARENT)
                Canvas(target).drawPathWithGradient(
                    path,
                    brush,
                    GradientPalette.SoftRainbow,
                    false,
                    IntegerSize(1200, 1200),
                    softness,
                    cache
                )
                val expected = bitmap(1200)
                GradientStrokeCache().let { fresh ->
                    Canvas(expected).drawPathWithGradient(
                        path,
                        brush,
                        GradientPalette.SoftRainbow,
                        false,
                        IntegerSize(1200, 1200),
                        softness,
                        fresh
                    )
                    fresh.clear()
                }
                assertTrue("Old colour remained at softness $softness", expected.sameAs(target))
                expected.recycle()
            }
        } finally {
            cache.clear()
            target.recycle()
        }
    }

    @Test
    fun internalCrossingsHavePixelSizedAntialiasing() {
        val size = 1200
        val width = 180f
        val colours =
            GradientPalette.Turbo.colors.map { it.colorInt }.let { it + it.first() }.toIntArray()
        val base = bitmap(size)
        val over = bitmap(size)
        val actual = bitmap(size)
        val path = Path().apply {
            moveTo(100f, 500f)
            lineTo(1100f, 500f)
        }
        Canvas(base).drawPathWithGradient(
            path,
            paint().apply { strokeWidth = width },
            GradientPalette.Turbo,
            false,
            IntegerSize(size, size)
        )
        path.lineTo(1100f, 1000f)
        path.lineTo(100f, 200f)
        Canvas(actual).drawPathWithGradient(
            path,
            paint().apply { strokeWidth = width },
            GradientPalette.Turbo,
            false,
            IntegerSize(size, size)
        )
        val length = sqrt(1000f * 1000f + 800f * 800f)
        val tx = -1000f / length
        val ty = -800f / length
        val gradient =
            LinearGradient(
                0f,
                0f,
                size.toFloat(),
                0f,
                colours,
                null,
                Shader.TileMode.REPEAT
            ).apply {
                setLocalMatrix(Matrix().apply {
                    setValues(
                        floatArrayOf(
                            tx,
                            -ty,
                            1100f - tx * 1500f,
                            ty,
                            tx,
                            1000f - ty * 1500f,
                            0f,
                            0f,
                            1f
                        )
                    )
                })
            }
        Canvas(over).drawPaint(Paint().apply { shader = gradient })
        var mixedPixels = 0
        var rows = 0
        for (y in 430 until 570) {
            val edge = 1100f + (91f - tx * (y + 0.5f - 1000f)) / -ty
            var mixedInRow = 0
            var contrasted = false
            for (x in edge.toInt() - 30..edge.toInt() + 30) {
                val a = base.getPixel(x, y)
                val b = over.getPixel(x, y)
                val c = actual.getPixel(x, y)
                var norm = 0f
                var projection = 0f
                for (shift in listOf(0, 8, 16)) {
                    val delta = ((b ushr shift) and 255) - ((a ushr shift) and 255)
                    norm += delta * delta
                    projection += (((c ushr shift) and 255) - ((a ushr shift) and 255)) * delta
                }
                if (norm > 4000f) {
                    contrasted = true
                    if (projection / norm in 0.03f..0.97f) mixedInRow++
                }
            }
            assertTrue("Enlarged colour pixels at row $y: $mixedInRow", mixedInRow <= 2)
            if (contrasted) {
                rows++
                mixedPixels += mixedInRow
            }
        }
        assertTrue(
            "Crossing has no subpixel antialiasing ($mixedPixels/$rows)",
            mixedPixels > rows / 10
        )
        base.recycle()
        over.recycle()
        actual.recycle()
    }

    @Test
    fun slowInputDoesNotLeaveCircularColourStamps() {
        val size = 1000
        val path = Path()
        var previousX = 0f
        var previousY = 0f
        for (index in 0..2800) {
            val t = index * 0.002f
            val x = 500f + 260f * cos(t) + 1.2f * sin(index * 1.73f)
            val y = 500f + 330f * sin(t) + 0.9f * cos(index * 2.13f)
            if (index == 0) path.moveTo(x, y) else {
                path.quadTo(previousX, previousY, (previousX + x) / 2f, (previousY + y) / 2f)
            }
            previousX = x
            previousY = y
        }
        val target = bitmap(size)
        Canvas(target).drawPathWithGradient(
            path, paint().apply { strokeWidth = 150f }, GradientPalette.SoftRainbow,
            false, IntegerSize(size, size)
        )
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir(null), "slow-stroke.png").outputStream().use {
            target.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        val interior = bitmap(size)
        val ideal = Path().apply {
            moveTo(760f, 500f)
            for (index in 1..2800) {
                val t = index * 0.002f
                lineTo(500f + 260f * cos(t), 500f + 330f * sin(t))
            }
        }
        Canvas(interior).drawPath(ideal, paint().apply { strokeWidth = 138f })
        var gradientHoles = 0
        for (y in 0 until size) for (x in 0 until size) {
            if (Color.alpha(interior.getPixel(x, y)) == 255) {
                if (Color.alpha(target.getPixel(x, y)) != 255) gradientHoles++
            }
        }
        assertEquals("Dense input left holes inside the brush", 0, gradientHoles)
        interior.recycle()
        var maxJump = 0
        var jumps = 0
        for (index in 80..2660) {
            val t = index * 0.002f
            val dx = -260f * sin(t)
            val dy = 330f * cos(t)
            val length = sqrt(dx * dx + dy * dy)
            for (offset in listOf(-45f, 0f, 45f)) {
                val x = (500f + 260f * cos(t) - dy / length * offset).toInt()
                val y = (500f + 330f * sin(t) + dx / length * offset).toInt()
                val a = target.getPixel(x, y)
                val neighbours = listOf(target.getPixel(x + 1, y), target.getPixel(x, y + 1))
                for (pixel in neighbours) {
                    if (Color.alpha(a) != 255 || Color.alpha(pixel) != 255) continue
                    val jump = abs(Color.red(a) - Color.red(pixel)) +
                            abs(Color.green(a) - Color.green(pixel)) +
                            abs(Color.blue(a) - Color.blue(pixel))
                    maxJump = maxOf(maxJump, jump)
                    if (jump > 20) jumps++
                }
            }
        }
        File(
            context.getExternalFilesDir(null),
            "slow-stroke-jumps.txt"
        ).writeText("max=$maxJump, jumps=$jumps")
        assertTrue(
            "Circular colour seams: maximum pixel jump $maxJump ($jumps jumps)",
            maxJump <= 20
        )
        target.recycle()
    }

    @Test
    fun gradientLengthControlsTheRepeatDistance() {
        val path = Path().apply { moveTo(16f, 128f); lineTo(240f, 128f) }
        for (length in listOf(0.1f, 0.25f, 0.5f, 1f, 2f, 4f)) {
            val image = bitmap()
            Canvas(image).drawPathWithGradient(
                path, paint(), GradientPalette.SoftRainbow, false, IntegerSize(SIZE, SIZE),
                gradientLength = length
            )
            for (x in 36..220 step 7) {
                val expected =
                    GradientPalette.SoftRainbow.colorIntAt((x + 0.5 - 16) / (SIZE * length))
                val actual = image.getPixel(x, 128)
                assertEquals(255, Color.alpha(actual))
                for (shift in listOf(0, 8, 16)) {
                    val error = abs((expected ushr shift and 255) - (actual ushr shift and 255))
                    assertTrue("Wrong repeat distance at $length / $x: $error", error <= 3)
                }
            }
            image.recycle()
        }
    }

    @Test
    fun mirrorRepeatPreservesStopsAndSmoothlyReversesAtEachEndpoint() {
        val path = Path().apply { moveTo(16.5f, 128f); lineTo(240.5f, 128f) }
        for (palette in listOf(
            GradientPalette.Classic,
            GradientPalette.SoftRainbow,
            GradientPalette.Grayscale
        )) {
            val image = bitmap()
            Canvas(image).drawPathWithGradient(
                path, paint(), palette, false, IntegerSize(240, SIZE),
                gradientLength = .25f, isGradientMirrored = true
            )
            for ([index, stop] in palette.colors.withIndex()) {
                val distance = index * 60 / palette.colors.lastIndex
                for (x in listOf(16 + distance, 136 - distance, 136 + distance)) {
                    val actual = image.getPixel(x, 128)
                    for (shift in listOf(0, 8, 16)) {
                        val error = abs(
                            (stop.colorInt ushr shift and 255) -
                                    (actual ushr shift and 255)
                        )
                        assertTrue("Mirror shifted $palette stop $index at $x: $error", error <= 2)
                    }
                }
            }
            for (turn in listOf(76, 136, 196)) {
                for (offset in 1..25) {
                    assertEquals(
                        "Mirror is asymmetric at $turn / $offset",
                        image.getPixel(turn - offset, 128), image.getPixel(turn + offset, 128)
                    )
                }
                val endpoint = image.getPixel(turn, 128)
                val neighbour = image.getPixel(turn + 1, 128)
                for (shift in listOf(0, 8, 16)) {
                    val difference = abs(
                        (endpoint ushr shift and 255) -
                                (neighbour ushr shift and 255)
                    )
                    val adjacentStop = if (turn == 136) palette.colors[1]
                    else palette.colors[palette.colors.lastIndex - 1]
                    val linearStep = abs(
                        (endpoint ushr shift and 255) -
                                (adjacentStop.colorInt ushr shift and 255)
                    ) * palette.colors.lastIndex / 60f
                    assertTrue(
                        "Mirror reversed sharply at $palette / $turn: $difference",
                        difference <= linearStep * .55f + 1f
                    )
                }
            }
            image.recycle()
        }
    }

    @Test
    fun mirrorRepeatAlsoSmoothlyReversesFilledGradients() {
        val path = Path().apply { addRect(0f, 0f, 256f, 256f, Path.Direction.CW) }
        val image = bitmap()
        val palette = GradientPalette.Classic
        Canvas(image).drawPathWithGradient(
            path, paint().apply { style = Paint.Style.FILL }, palette, true,
            IntegerSize(SIZE, SIZE), gradientLength = .25f, isGradientMirrored = true
        )
        for ([turn, expected] in listOf(
            63 to palette.colors.last().colorInt,
            191 to palette.colors.first().colorInt
        )) {
            assertEquals("Mirror missed its endpoint at $turn", expected, image.getPixel(turn, 64))
            // Adjacent pixel centers interpolate the lookup table before 8-bit rounding.
            for (offset in -1..1) {
                val actual = image.getPixel(turn + offset, 64)
                for (shift in listOf(0, 8, 16)) {
                    val error = abs((expected ushr shift and 255) - (actual ushr shift and 255))
                    assertTrue(
                        "Filled mirror reversed sharply at $turn / $offset: channel error $error",
                        error <= 3
                    )
                }
            }
            for (offset in 1..60) {
                val before = image.getPixel(turn - offset, 64)
                val after = image.getPixel(turn + offset, 64)
                for (shift in listOf(0, 8, 16)) {
                    val error = abs((before ushr shift and 255) - (after ushr shift and 255))
                    assertTrue("Filled mirror is asymmetric at $turn / $offset", error <= 1)
                }
            }
        }
        image.recycle()
    }

    @Test
    fun shortMirroredGradientsDoNotLeaveColourRidgesInsideCurves() {
        val size = 480
        val path = Path().apply { addArc(90f, 90f, 390f, 390f, 180f, 210f) }
        val image = bitmap(size)
        val interior = bitmap(size)
        Canvas(image).drawPathWithGradient(
            path, paint().apply { strokeWidth = 76f }, GradientPalette.Classic,
            false, IntegerSize(size, size), gradientLength = .1f, isGradientMirrored = true
        )
        Canvas(interior).drawPath(path, paint().apply { strokeWidth = 60f })
        var maxCurvature = 0
        for (y in 1 until size - 1) for (x in 1 until size - 1) {
            if (Color.alpha(interior.getPixel(x, y)) != 255) continue
            val center = image.getPixel(x, y)
            val left = image.getPixel(x - 1, y)
            val right = image.getPixel(x + 1, y)
            val above = image.getPixel(x, y - 1)
            val below = image.getPixel(x, y + 1)
            for (shift in listOf(0, 8, 16)) {
                val curvature = abs(
                    4 * (center ushr shift and 255) -
                            (left ushr shift and 255) - (right ushr shift and 255) -
                            (above ushr shift and 255) - (below ushr shift and 255)
                )
                maxCurvature = maxOf(maxCurvature, curvature)
            }
        }
        assertTrue("Short gradient left colour ridges: $maxCurvature", maxCurvature <= 32)
        image.recycle()
        interior.recycle()
    }

    @Test
    fun mirroredClosedContoursCompleteBothDirectionsWithoutASeam() {
        val path = Path().apply { addCircle(128f, 128f, 70f, Path.Direction.CW) }
        for (length in listOf(.25f, .5f, 1f)) {
            val image = bitmap()
            Canvas(image).drawPathWithGradient(
                path, paint(), GradientPalette.Grayscale, false, IntegerSize(SIZE, SIZE),
                gradientLength = length, isGradientMirrored = true
            )
            val before = image.getPixel(198, 127)
            val after = image.getPixel(198, 129)
            val difference = abs(Color.red(before) - Color.red(after)) +
                    abs(Color.green(before) - Color.green(after)) +
                    abs(Color.blue(before) - Color.blue(after))
            assertTrue(
                "Mirrored closed contour has a seam at length $length: $difference",
                difference < 25
            )
            image.recycle()
        }
    }

    @Test
    fun changingGradientSettingsInvalidatesOnlyTheLiveColourCache() {
        val cache = GradientStrokeCache()
        try {
            for ([length, mirrored] in listOf(
                .25f to false,
                .25f to true,
                .25f to false,
                4f to true,
                1f to false,
                .1f to true
            )) {
                val cached = bitmap()
                val fresh = bitmap()
                val freshCache = GradientStrokeCache()
                for ([image, renderer] in listOf(cached to cache, fresh to freshCache)) {
                    Canvas(image).drawPathWithGradient(
                        curl(),
                        paint(),
                        GradientPalette.SoftRainbow,
                        false,
                        IntegerSize(SIZE, SIZE),
                        cache = renderer,
                        gradientLength = length,
                        isGradientMirrored = mirrored
                    )
                }
                freshCache.clear()
                assertTrue("Live cache retained the previous length $length", cached.sameAs(fresh))
                cached.recycle()
                fresh.recycle()
            }
        } finally {
            cache.clear()
        }
    }

    @Test
    fun customPaletteAlphaDoesNotBuildUpInsideTheStroke() {
        val palette =
            GradientPalette.Custom(listOf(0x80336699.toInt(), 0x80996633.toInt()).map(::ColorModel))
        for (mirror in listOf(false, true)) {
            val image = bitmap()
            Canvas(image).drawPathWithGradient(
                curl(), paint(), palette, false, IntegerSize(SIZE, SIZE),
                gradientLength = .1f, isGradientMirrored = mirror
            )
            val native = bitmap()
            Canvas(native).drawPath(curl(), paint())
            for (y in 0 until SIZE) for (x in 0 until SIZE) {
                val actual = Color.alpha(image.getPixel(x, y))
                assertTrue("Custom alpha accumulated at $x / $y: $actual", actual <= 128)
                if (Color.alpha(native.getPixel(x, y)) == 255) {
                    assertTrue("Custom alpha left a seam at $x / $y: $actual", actual >= 127)
                }
            }
            image.recycle()
            native.recycle()
        }
    }

    @Test
    fun transparentCustomPalettesKeepCachedAndFreshRendersIdentical() {
        val cache = GradientStrokeCache()
        val palettes = listOf(
            GradientPalette.Custom(
                listOf(
                    0x00442211,
                    0xDDAABBCC.toInt(),
                    0x40223355
                ).map(::ColorModel)
            ),
            GradientPalette.Custom(listOf(0x70123456, 0x00123456).map(::ColorModel))
        )
        try {
            for (palette in palettes) for (mirror in listOf(false, true)) {
                val path = Path().apply { moveTo(30f, 120f) }
                for (index in 1..60) {
                    path.lineTo(30f + index * 3f, 120f + 50f * sin(index * .08f))
                    val actual = bitmap()
                    val expected = bitmap()
                    val fresh = GradientStrokeCache()
                    for ([image, renderer] in listOf(actual to cache, expected to fresh)) {
                        Canvas(image).drawPathWithGradient(
                            path, paint(), palette, false, IntegerSize(SIZE, SIZE),
                            cache = renderer, gradientLength = .1f, isGradientMirrored = mirror
                        )
                    }
                    assertTrue(
                        "Transparent tip changed at $index / $mirror",
                        expected.sameAs(actual)
                    )
                    actual.recycle()
                    expected.recycle()
                    fresh.clear()
                }
            }
        } finally {
            cache.clear()
        }
    }

    @Test
    fun gradientLengthDoesNotChangeStrokeCoverage() {
        for (softness in listOf(0f, 12f)) {
            val original = render(curl(), softness = softness)
            for ([length, mirrored] in listOf(
                .1f to false,
                .1f to true,
                .25f to true,
                4f to true
            )) {
                val image = bitmap()
                Canvas(image).drawPathWithGradient(
                    curl(), paint(), GradientPalette.SoftRainbow, false, IntegerSize(SIZE, SIZE),
                    softnessRadius = softness,
                    gradientLength = length,
                    isGradientMirrored = mirrored
                )
                for (y in 0 until SIZE) for (x in 0 until SIZE) {
                    val difference = abs(
                        Color.alpha(original.getPixel(x, y)) - Color.alpha(
                            image.getPixel(
                                x,
                                y
                            )
                        )
                    )
                    assertTrue(
                        "Changing the period damaged coverage at $x/$y: $length / $softness",
                        difference <= 2
                    )
                }
                image.recycle()
            }
            original.recycle()
        }
    }

    private fun render(path: Path, softness: Float = 0f, alpha: Int = 255): Bitmap = bitmap().also {
        Canvas(it).drawPathWithGradient(
            path,
            paint(alpha),
            GradientPalette.SoftRainbow,
            false,
            IntegerSize(SIZE, SIZE),
            softness
        )
    }

    private fun bitmap(size: Int = SIZE) = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)

    private fun paint(opacity: Int = 255, softness: Float = 0f) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = opacity
            style = Paint.Style.STROKE
            strokeWidth = 40f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            if (softness > 0f) maskFilter = BlurMaskFilter(softness, BlurMaskFilter.Blur.NORMAL)
        }

    private fun curl() = Path().apply {
        moveTo(30f, 180f)
        cubicTo(220f, 0f, 250f, 180f, 130f, 170f)
        cubicTo(20f, 160f, 70f, 25f, 125f, 100f)
        lineTo(125f, 190f)
        lineTo(145f, 110f)
        lineTo(205f, 220f)
    }

    private companion object {
        const val SIZE = 256
    }
}
