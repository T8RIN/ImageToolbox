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

package com.t8rin.collages.view

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.net.Uri
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.collages.handles.withRectangularHandles
import com.t8rin.collages.image.CollageTransitionMasks
import com.t8rin.collages.model.CollageLayout
import com.t8rin.collages.model.CollageSlotStyle
import com.t8rin.collages.model.CollageState
import com.t8rin.collages.model.CollageTransition
import com.t8rin.collages.model.PhotoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import kotlin.math.abs
import androidx.compose.ui.graphics.Color as ComposeColor

@RunWith(AndroidJUnit4::class)
class CollageTransitionTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val sources = TemporaryFolder(context.cacheDir)

    @Test
    fun materialTransitionsKeepThePhotosSeparateAsTheirDecorationWidens() =
        runBlocking(Dispatchers.Main) {
            val layout = createLayout(sourceSize = 192)
            val plain = layout.createImage(1f)
            val outlines = (0 until layout.childCount).map {
                val frame = layout.getChildAt(it) as FrameImageView
                frame.transitionOutline(frame.left, frame.top)
            }
            val baseline = plain.pixels()
            try {
                for (effect in listOf(
                    CollageTransition.TornPaper, CollageTransition.Zipper,
                    CollageTransition.BarbedWire, CollageTransition.Pearls, CollageTransition.Bamboo
                )) {
                    var previousArea = 0
                    for (width in listOf(15f, 85f)) {
                        val expected = plain.copy(Bitmap.Config.ARGB_8888, true)
                        val masks = CollageTransitionMasks(
                            plain.width,
                            plain.height,
                            outlines,
                            width,
                            effect
                        )
                        try {
                            // Only draw the material on a hard red/blue split. The oracle includes
                            // translucent thread and anti-aliased highlights at their real positions.
                            masks.finish(expected)
                            val ink = expected.pixels()
                            val area = ink.indices.count { ink[it] != baseline[it] }
                            assertTrue(
                                "$effect decoration did not grow at $width%",
                                area > previousArea
                            )
                            previousArea = area
                            layout.setTransition(effect, width)
                            assertMaterialPixels(layout.createImage(1f), ink, "$effect at $width%")
                            if (effect == CollageTransition.Bamboo && width == 85f) {
                                layout.setTransition(CollageTransition.Smooth, 100f)
                                layout.slotStyles = listOf(
                                    CollageSlotStyle(
                                        transition = effect,
                                        transitionWidth = width
                                    )
                                )
                                assertMaterialPixels(
                                    layout.createImage(1f),
                                    ink,
                                    "Per-slot $effect"
                                )
                                layout.slotStyles = emptyList()
                            }
                        } finally {
                            masks.release()
                            expected.recycle()
                        }
                    }
                }
            } finally {
                plain.recycle()
                layout.release()
            }
        }

    @Test
    fun filmstripKeepsTheLastFrameOpenAndBothRailsContinuous() {
        val width = 1920
        val height = 1152
        val center = width / 2
        val slots = listOf(0 to center, center to width).map { (left, right) ->
            Path().apply {
                addRect(left.toFloat(), 0f, right.toFloat(), height.toFloat(), Path.Direction.CW)
            }
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val masks = CollageTransitionMasks(width, height, slots, 80f, CollageTransition.Filmstrip)
        try {
            bitmap.eraseColor(Color.WHITE)
            masks.finish(bitmap)
            val radius = height / 20
            val row = IntArray(radius * 2)
            val window = radius - radius / 3 until radius + radius / 3
            var darkRows = 0
            for (y in 5 until height - 5) {
                bitmap.getPixels(row, 0, row.size, center - radius, y, row.size, 1)
                val leftRail = (0 until window.first).any { Color.red(row[it]) < 128 }
                val rightRail = (window.last + 1 until row.size).any { Color.red(row[it]) < 128 }
                assertTrue("Film rail missing at y=$y", leftRail && rightRail)

                // A crossbar covers the whole opening. A dark patch on only one side is a torn frame.
                val lightest = window.maxOf { Color.red(row[it]) }
                val darkest = window.minOf { Color.red(row[it]) }
                assertTrue("Film window partially filled at y=$y", lightest - darkest < 64)
                darkRows = if (lightest < 128) darkRows + 1 else 0
                assertTrue("Film window closed at y=$y", darkRows < radius / 3)
            }
        } finally {
            masks.release()
            bitmap.recycle()
        }
    }

    @Test
    fun filmTransitionsBlendTheNeighboringPhotoBeneathTheEffect() = runBlocking(Dispatchers.Main) {
        val blue = createLayout(sourceSize = 192)
        val green = createLayout(sourceSize = 192, colors = listOf(Color.RED, Color.GREEN))
        try {
            for (effect in listOf(CollageTransition.Filmstrip, CollageTransition.FilmBurn)) {
                for (perSlot in listOf(false, true)) {
                    for (layout in listOf(blue, green)) {
                        layout.setTransition(if (perSlot) CollageTransition.None else effect, 100f)
                        layout.slotStyles = if (perSlot) {
                            listOf(CollageSlotStyle(transition = effect, transitionWidth = 100f))
                        } else emptyList()
                    }
                    val a = blue.createImage(1f)
                    val b = green.createImage(1f)
                    try {
                        // Only the right photo changes. Its color must reach the red photo under the film.
                        val x = a.width / 2 - 8
                        val mixed = (0 until a.height).count { y ->
                            Color.blue(a.getPixel(x, y)) > Color.blue(b.getPixel(x, y)) + 2
                        }
                        assertTrue(
                            "$effect did not blend at x=$x (perSlot=$perSlot)",
                            mixed > a.height / 3
                        )
                        assertEquals(Color.RED, a.getPixel(0, a.height / 2))
                        assertEquals(Color.RED, b.getPixel(0, b.height / 2))
                    } finally {
                        a.recycle()
                        b.recycle()
                    }
                }
            }
        } finally {
            blue.release()
            green.release()
        }
    }

    private fun Bitmap.pixels() = IntArray(width * height).also {
        getPixels(it, 0, width, 0, 0, width, height)
    }

    private fun assertMaterialPixels(bitmap: Bitmap, expected: IntArray, label: String) {
        try {
            val pixels = bitmap.pixels()
            val middle = bitmap.width / 2
            // The mask sampler can antialias the two pixels touching the split.
            val mismatch = pixels.indices.firstOrNull {
                it % bitmap.width !in middle - 1..middle && pixels[it] != expected[it]
            }
            if (mismatch != null) {
                assertEquals(
                    "$label changed the source beneath the decoration at (${mismatch % bitmap.width}, ${mismatch / bitmap.width})",
                    expected[mismatch], pixels[mismatch]
                )
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun pearlsCoverAllTwelveSharedEdgesOfTheNinePhotoGrid() = runBlocking(Dispatchers.Main) {
        val stops = listOf(0f, .25f, .75f, 1f)
        val bounds = stops.zipWithNext().flatMap { (top, bottom) ->
            stops.zipWithNext().map { (left, right) -> RectF(left, top, right, bottom) }
        }
        val layout =
            createLayout(sourceSize = 192, colors = List(9) { Color.BLACK }, bounds = bounds)
        layout.setTransition(CollageTransition.Pearls, 85f)
        try {
            val bitmap = layout.createImage(1f)
            try {
                for (seam in listOf(48, 144)) {
                    for (span in listOf(6..42, 54..138, 150..186)) {
                        assertTrue("Missing horizontal seam at y=$seam, x=$span", span.any { x ->
                            Color.red(bitmap.getPixel(x, seam)) > 100
                        })
                        assertTrue("Missing vertical seam at x=$seam, y=$span", span.any { y ->
                            Color.red(bitmap.getPixel(seam, y)) > 100
                        })
                    }
                }
                assertEquals(Color.BLACK, bitmap.getPixel(0, 24))
            } finally {
                bitmap.recycle()
            }
        } finally {
            layout.release()
        }
    }

    @Test
    fun smoothBlendsThePhotosWithoutExposingTheBackground() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(sourceSize = 384)
        layout.setTransition(CollageTransition.Smooth, 80f)
        val preview = layout.preview()
        val export = layout.createImage(1f)
        try {
            for (bitmap in listOf(preview, export)) {
                for (y in listOf(0, bitmap.height / 2, bitmap.height - 1)) {
                    assertEquals(Color.RED, bitmap.getPixel(0, y))
                    assertEquals(Color.BLUE, bitmap.getPixel(bitmap.width - 1, y))
                    for (x in 0 until bitmap.width) {
                        val color = bitmap.getPixel(x, y)
                        // Bilinear sampling of the two 8-bit masks can round off one level.
                        assertTrue("Background visible at ($x, $y)", Color.green(color) <= 1)
                        assertEquals(255, Color.alpha(color))
                    }
                }
                val middle = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
                assertTrue("Expected both photos at the seam", Color.red(middle) in 80..175)
                assertTrue(Color.blue(middle) in 80..175)
            }
            assertEquals(preview.width * 2, export.width)
            assertEquals(preview.blendedWidth() * 2f, export.blendedWidth().toFloat(), 3f)

            layout.setTransition(CollageTransition.Smooth, 20f)
            val narrow = layout.preview()
            assertTrue(narrow.blendedWidth() in 1 until preview.blendedWidth())
            narrow.recycle()

            layout.setTransition(CollageTransition.None, 80f)
            val hard = layout.preview()
            assertEquals(Color.RED, hard.getPixel(hard.width / 2 - 1, hard.height / 2))
            assertEquals(Color.BLUE, hard.getPixel(hard.width / 2, hard.height / 2))
            hard.recycle()
        } finally {
            layout.release()
            preview.recycle()
            export.recycle()
        }
    }

    @Test
    fun handleMovesTheVisibleSeamBeforeReleaseAndUndoRestoresTheBlend() =
        runBlocking(Dispatchers.Main) {
            val layout = createLayout(sourceSize = 192, squareSources = true)
            val model = CollageLayout(
                title = "split",
                photoItemList = layout.mPhotoItems
            ).withRectangularHandles()
            layout.setParamsManager(model.paramsManager)
            val undo = mutableListOf<CollageState>()
            layout.setStateListeners(model.title, null) { before, _, _ -> undo.add(before) }
            layout.setTransition(CollageTransition.Smooth, 100f)
            layout.setOutlineStyle(Color.TRANSPARENT, Color.TRANSPARENT, 1f)
            layout.selectImageAt(48f, 96f)
            val down = SystemClock.uptimeMillis()
            fun touch(action: Int, x: Float) {
                val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, 96f, 0)
                try {
                    layout.dispatchTouchEvent(event)
                } finally {
                    event.recycle()
                }
            }

            val initial = layout.preview()
            try {
                assertTrue(Color.blue(initial.getPixel(96, 40)) in 80..175)
                touch(MotionEvent.ACTION_DOWN, 96f)
                touch(MotionEvent.ACTION_MOVE, 128f)
                layout.measurePreview()
                val moving = layout.preview()
                try {
                    assertEquals(Color.RED, moving.getPixel(124, 40))
                    assertEquals(Color.BLUE, moving.getPixel(132, 40))
                    assertTrue(undo.isEmpty())
                } finally {
                    moving.recycle()
                }
                touch(MotionEvent.ACTION_UP, 128f)
                val moved = layout.preview()
                try {
                    assertTrue(Color.blue(moved.getPixel(128, 40)) in 80..175)
                } finally {
                    moved.recycle()
                }
                layout.restoreState(undo.single())
                layout.measurePreview()
                val restored = layout.preview()
                try {
                    assertTrue("Undo changed the original seam", initial.sameAs(restored))
                } finally {
                    restored.recycle()
                }
            } finally {
                initial.recycle()
                layout.release()
            }
        }

    @Test
    fun photoPanHidesTheSlotTransitionUntilReleaseOrCancel() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(sourceSize = 192, squareSources = true, textured = true)
        val plain = layout.preview()
        layout.slotStyles = listOf(
            CollageSlotStyle(transition = CollageTransition.Smooth, transitionWidth = 100f)
        )
        layout.setOutlineStyle(Color.TRANSPARENT, Color.TRANSPARENT, 1f)
        val initial = layout.preview()
        val frame = layout.getChildAt(0) as FrameImageView
        var down = 0L
        fun touch(action: Int, x: Float) {
            val now = SystemClock.uptimeMillis()
            if (action == MotionEvent.ACTION_DOWN) down = now
            val event = MotionEvent.obtain(down, now, action, x, 96f, 0)
            try {
                layout.dispatchTouchEvent(event)
            } finally {
                event.recycle()
            }
        }

        try {
            val y =
                (0 until plain.height).first { plain.getPixel(96, it) != initial.getPixel(96, it) }
            touch(MotionEvent.ACTION_DOWN, 30f)
            touch(MotionEvent.ACTION_MOVE, 31f)
            assertFalse(frame.isTransforming)
            val held = layout.preview()
            assertTrue(initial.sameAs(held))
            held.recycle()
            touch(MotionEvent.ACTION_UP, 31f)

            for ((start, end, action) in listOf(
                Triple(30f, 75f, MotionEvent.ACTION_UP),
                Triple(75f, 30f, MotionEvent.ACTION_CANCEL)
            )) {
                val before = frame.snapshotState()
                touch(MotionEvent.ACTION_DOWN, start)
                touch(MotionEvent.ACTION_MOVE, end)
                assertTrue(frame.isTransforming)
                assertFalse(before == frame.snapshotState())
                val moving = layout.preview()
                assertEquals(plain.getPixel(96, y), moving.getPixel(96, y))
                moving.recycle()

                touch(action, end)
                withTimeout(2000) { while (frame.isTransforming) delay(16) }
                val restored = layout.preview()
                val output = layout.createImage(1f)
                try {
                    assertTrue("Restored seam used a stale photo", output.sameAs(restored))
                    if (action == MotionEvent.ACTION_UP) assertFalse(initial.sameAs(restored))
                    else assertTrue(initial.sameAs(restored))
                } finally {
                    restored.recycle()
                    output.recycle()
                }
            }
        } finally {
            plain.recycle()
            initial.recycle()
            layout.release()
        }
    }

    @Test
    fun snapRemainsEnabledUntilTheLastTransitionIsRemoved() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(sourceSize = 192)
        val view = layout.getChildAt(0) as FrameImageView
        val initial = view.snapshotState()
        val shifted = initial.copy(
            matrixValues = initial.matrixValues.toMutableList().apply { set(2, 60f) },
            userAllowedEmptySpace = true
        )
        try {
            view.restoreState(shifted)
            assertEquals(shifted, view.snapshotState())
            layout.setTransition(CollageTransition.Smooth, 80f)
            assertEquals(initial, view.snapshotState())

            layout.slotStyles = listOf(CollageSlotStyle(transition = CollageTransition.TornPaper))
            layout.setTransition(CollageTransition.None, 80f)
            layout.setEnableSnapToBorders(true)
            layout.setEnableSnapToBorders(false)
            view.restoreState(shifted)
            assertEquals(initial, view.snapshotState())

            val project = layout.snapshotState()
            val replacement = shifted.copy(uri = project.images.last().uri)
            layout.restoreState(project.copy(images = listOf(replacement, project.images.last())))
            assertFalse(layout.imagesReady)
            withTimeout(2000) { while (!layout.imagesReady) delay(16) }
            assertEquals(initial.copy(uri = replacement.uri), view.snapshotState())

            val empty = project.images.last().copy(uri = null)
            layout.restoreState(project.copy(images = listOf(replacement, empty)))
            withTimeout(2000) { while (!layout.imagesReady) delay(16) }
            layout.restoreState(layout.snapshotState())
            assertTrue("An empty slot kept transition restoration waiting", layout.imagesReady)

            layout.slotStyles = emptyList()
            view.restoreState(replacement)
            assertEquals(replacement, view.snapshotState())
        } finally {
            layout.release()
        }
    }

    @Test
    fun resettingPositionsRestoresTheOriginalDividerAndBothPhotoMatrices() =
        runBlocking(Dispatchers.Main) {
            val layout = createLayout(sourceSize = 192, squareSources = true)
            try {
                val model = CollageLayout(title = "split", photoItemList = layout.mPhotoItems)
                    .withRectangularHandles()
                layout.setParamsManager(model.paramsManager)
                layout.setStateListeners(model.title, null, null)
                val initial = layout.snapshotState()
                checkNotNull(model.paramsManager).restoreValues(listOf(0.65f))
                layout.measurePreview()
                val resized = layout.snapshotState()
                layout.restoreState(resized.copy(images = resized.images.map { image ->
                    val matrix = image.matrixValues.toMutableList()
                    matrix[2] -= 18f
                    image.copy(matrixValues = matrix)
                }))
                val moved = layout.snapshotState()
                assertTrue(initial.layoutParams != moved.layoutParams)
                assertTrue(
                    initial.images.zip(moved.images)
                        .all { (a, b) -> a.matrixValues != b.matrixValues })

                val reset = moved.resetPositions()
                layout.restoreState(reset)
                assertEquals(initial, layout.snapshotState())
                layout.restoreState(moved)
                assertEquals(moved, layout.snapshotState())
                layout.restoreState(reset)
                assertEquals(initial, layout.snapshotState())
            } finally {
                layout.release()
            }
        }

    @Test
    fun widthKeepsSmallPhotosReadableBesideALargePhoto() = runBlocking(Dispatchers.Main) {
        val strips = listOf(Color.BLUE, Color.YELLOW, Color.MAGENTA, Color.CYAN)
        val layout = createLayout(
            sourceSize = 384,
            colors = listOf(Color.RED) + strips,
            bounds = listOf(RectF(0f, 0f, .5f, 1f)) +
                    strips.indices.map { RectF(.5f, it / 4f, 1f, (it + 1) / 4f) }
        )
        try {
            for (percent in listOf(40f, 100f)) {
                layout.setTransition(CollageTransition.Smooth, percent)
                val preview = layout.preview()
                val export = layout.createImage(1f)
                try {
                    for (bitmap in listOf(preview, export)) {
                        val x = bitmap.width * 3 / 4
                        val stripHeight = bitmap.height / strips.size
                        strips.forEachIndexed { row, color ->
                            val top = row * stripHeight
                            if (percent == 40f) {
                                for (y in stripHeight / 4 until stripHeight * 3 / 4) {
                                    assertEquals(color, bitmap.getPixel(x, top + y))
                                }
                            } else if (row > 0) {
                                assertTrue(bitmap.getPixel(x, top + stripHeight / 4) != color)
                            }
                        }
                        val join = bitmap.getPixel(bitmap.width / 2, stripHeight / 2)
                        assertTrue(Color.red(join) in 80..175 && Color.blue(join) in 80..175)
                    }
                } finally {
                    preview.recycle()
                    export.recycle()
                }
            }
        } finally {
            layout.release()
        }
    }

    @Test
    fun smoothFollowsADiagonalSeamAndPreservesOuterPadding() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(sourceSize = 192, diagonal = true, padding = 8f)
        layout.setTransition(CollageTransition.Smooth, 60f)
        val export = layout.createImage(1f)
        try {
            for (position in listOf(48, 96, 144)) {
                val color = export.getPixel(position, position)
                assertTrue("Missing diagonal blend at $position", Color.red(color) in 50..205)
                assertTrue(Color.blue(color) in 50..205)
                assertEquals(0, Color.green(color))
            }
            assertEquals(Color.RED, export.getPixel(144, 48))
            assertEquals(Color.BLUE, export.getPixel(48, 144))
            assertEquals(Color.GREEN, export.getPixel(0, 0))
            assertEquals(Color.GREEN, export.getPixel(96, 0))
        } finally {
            export.recycle()
            layout.release()
        }
    }

    @Test
    fun smoothPreservesTextureCoordinatesAwayFromTheJoinAtBothResolutions() =
        runBlocking(Dispatchers.Main) {
            val layout = createLayout(sourceSize = 384, textured = true, squareSources = true)
            val plain = layout.preview()
            val plainExport = layout.createImage(1f)
            layout.setTransition(CollageTransition.Smooth, 16f)
            val blended = layout.preview()
            val blendedExport = layout.createImage(1f)
            try {
                for ((baseline, result) in listOf(plain to blended, plainExport to blendedExport)) {
                    val colors = mutableSetOf<Int>()
                    for (y in 4 until baseline.height - 4 step 7) {
                        for (x in 4 until baseline.width - 4 step 7) {
                            if (x in baseline.width / 3..baseline.width * 2 / 3) continue
                            val expected = baseline.getPixel(x, y)
                            colors.add(expected)
                            assertEquals(
                                "Photo moved at ($x,$y) in ${baseline.width}px collage",
                                expected,
                                result.getPixel(x, y)
                            )
                        }
                    }
                    assertTrue(colors.size >= 3)
                }
                assertEquals(plain.width * 2, plainExport.width)
            } finally {
                plain.recycle()
                plainExport.recycle()
                blended.recycle()
                blendedExport.recycle()
                layout.release()
            }
        }

    @Test
    fun closingAGutterPreservesPhotoFramingInPreviewAndExport() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(
            sourceSize = 384,
            textured = true,
            bounds = listOf(RectF(0f, 0f, .488f, 1f), RectF(.512f, 0f, 1f, 1f))
        )
        val plain = layout.preview()
        val plainExport = layout.createImage(1f)
        layout.setTransition(CollageTransition.Smooth, 100f)
        val blended = layout.preview()
        val blendedExport = layout.createImage(1f)
        try {
            for ((before, after) in listOf(plain to blended, plainExport to blendedExport)) {
                val middle = before.width / 2
                assertEquals(Color.GREEN, before.getPixel(middle, before.height / 2))
                assertTrue(Color.green(after.getPixel(middle, after.height / 2)) < 180)
                var error = 0
                var samples = 0
                for (y in 5 until before.height - 5 step 3) {
                    for (x in 5 until before.width - 5 step 3) {
                        if (x in before.width / 4 until before.width * 3 / 4) continue
                        val expected = before.getPixel(x, y)
                        val actual = after.getPixel(x, y)
                        if (before.getPixel(x - 1, y) == expected && before.getPixel(
                                x + 1,
                                y
                            ) == expected &&
                            before.getPixel(x, y - 1) == expected && before.getPixel(
                                x,
                                y + 1
                            ) == expected
                        ) assertEquals("Checker cell moved at ($x,$y)", expected, actual)
                        error += abs(Color.red(expected) - Color.red(actual)) +
                                abs(Color.green(expected) - Color.green(actual)) +
                                abs(Color.blue(expected) - Color.blue(actual))
                        samples++
                    }
                }
                // drawBitmap and a bilinear BitmapShader round fractional checker edges differently.
                val meanError = error / (3f * samples)
                assertTrue(
                    "Photo moved in ${before.width}px collage (mean RGB error $meanError)",
                    meanError <= 2f
                )
            }
        } finally {
            plain.recycle()
            plainExport.recycle()
            blended.recycle()
            blendedExport.recycle()
            layout.release()
        }
    }

    @Test
    fun fitKeepsThePhotoSizeWhenTheSavedImageAlreadyCoversItsSlot() =
        runBlocking(Dispatchers.Main) {
            val layout = createLayout(sourceSize = 192, textured = true)
            layout.slotStyles = listOf(CollageSlotStyle(fit = true))
            layout.setTransition(CollageTransition.Smooth, 60f)
            val fitted = layout.preview()
            val view = layout.getChildAt(0) as FrameImageView
            view.restoreState(view.snapshotState().copy(userAllowedEmptySpace = false))
            val restored = layout.preview()
            val output = layout.createImage(1f)
            try {
                assertTrue(fitted.sameAs(restored))
                assertTrue(fitted.sameAs(output))
                assertTrue(
                    Color.green(
                        fitted.getPixel(
                            fitted.width / 2 + 1,
                            fitted.height / 2
                        )
                    ) > 0
                )
            } finally {
                fitted.recycle()
                restored.recycle()
                output.recycle()
                layout.release()
            }
        }

    @Test
    fun slotTransitionsAffectBothFacesOfOnlyTheirSharedSeams() = runBlocking(Dispatchers.Main) {
        val colors = listOf(Color.RED, Color.BLUE, Color.RED, Color.BLUE)
        val layout = createLayout(
            sourceSize = 192,
            colors = colors,
            bounds = colors.indices.map { RectF(it / 4f, 0f, (it + 1) / 4f, 1f) }
        )
        try {
            val styles = listOf(
                CollageSlotStyle(transition = CollageTransition.Smooth, transitionWidth = 100f)
            )
            layout.slotStyles = styles
            val smooth = layout.createImage(1f)
            try {
                for (x in listOf(40, 56)) {
                    val color = smooth.getPixel(x, 96)
                    assertTrue(Color.red(color) in 1..254 && Color.blue(color) in 1..254)
                }
                assertEquals(Color.BLUE, smooth.getPixel(95, 96))
                assertEquals(Color.RED, smooth.getPixel(96, 96))
                assertEquals(Color.RED, smooth.getPixel(143, 96))
                assertEquals(Color.BLUE, smooth.getPixel(144, 96))

                for (type in listOf(CollageTransition.Blinds, CollageTransition.TornPaper)) {
                    layout.slotStyles = listOf(styles[0].copy(transition = type))
                    val preview = layout.preview()
                    val export = layout.createImage(1f)
                    try {
                        assertTrue("$type changed on export", preview.sameAs(export))
                        assertFalse("$type missing from selected seam", smooth.sameAs(export))
                        for (y in 0 until export.height step 3) {
                            for (x in 80 until export.width) {
                                assertEquals(smooth.getPixel(x, y), export.getPixel(x, y))
                            }
                        }
                    } finally {
                        preview.recycle()
                        export.recycle()
                    }
                }
            } finally {
                smooth.recycle()
            }

            layout.slotStyles = styles + CollageSlotStyle(transition = CollageTransition.None)
            layout.setTransition(CollageTransition.Smooth, 100f)
            val inherited = layout.createImage(1f)
            try {
                assertTrue(Color.blue(inherited.getPixel(44, 96)) in 1..254)
                assertEquals(Color.BLUE, inherited.getPixel(48, 96))
                assertEquals(Color.BLUE, inherited.getPixel(95, 96))
                assertEquals(Color.RED, inherited.getPixel(96, 96))
                assertTrue(Color.blue(inherited.getPixel(140, 96)) in 1..254)
            } finally {
                inherited.recycle()
            }
        } finally {
            layout.release()
        }
    }

    @Test
    fun twoExplicitStylesStayOnTheirOwnSideOfTheSeam() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(sourceSize = 192)
        try {
            val hard = CollageSlotStyle(transition = CollageTransition.None)
            for (effect in CollageTransition.entries.filter { it != CollageTransition.None }) {
                val right = CollageSlotStyle(transition = effect, transitionWidth = 100f)
                layout.slotStyles = listOf(hard, right)
                val preview = layout.preview()
                val export = layout.createImage(1f)
                try {
                    assertTrue("$effect changed on export", preview.sameAs(export))
                    val middle = export.width / 2
                    val half = IntArray(middle * export.height)
                    export.getPixels(half, 0, middle, 0, 0, middle, export.height)
                    assertTrue("$effect crossed into the first slot", half.all { it == Color.RED })
                    export.getPixels(half, 0, middle, middle, 0, middle, export.height)
                    assertTrue(
                        "$effect missing from the second slot",
                        half.any { it != Color.BLUE })
                    assertTrue("$effect changed opacity", half.all { Color.alpha(it) == 255 })
                    for (y in 0 until export.height) {
                        assertEquals(
                            "$effect changed the outer edge", Color.BLUE, half[(y + 1) * middle - 1]
                        )
                    }
                    if (effect == CollageTransition.Blinds) {
                        layout.slotStyles = listOf(
                            CollageSlotStyle(
                                transition = CollageTransition.Smooth,
                                transitionWidth = 40f
                            ),
                            right
                        )
                        val combined = layout.createImage(1f)
                        try {
                            val actual = IntArray(half.size)
                            combined.getPixels(
                                actual,
                                0,
                                middle,
                                middle,
                                0,
                                middle,
                                combined.height
                            )
                            // Changing the other face resizes the sampled mask. Bilinear rounding
                            // can move an 8-bit channel by one level at the same canvas position.
                            for (i in actual.indices) {
                                val before = half[i]
                                val after = actual[i]
                                assertTrue(
                                    "Right face changed at (${middle + i % middle}, ${i / middle})",
                                    Color.alpha(before) == Color.alpha(after) &&
                                            abs(Color.red(before) - Color.red(after)) <= 1 &&
                                            abs(Color.green(before) - Color.green(after)) <= 1 &&
                                            abs(Color.blue(before) - Color.blue(after)) <= 1
                                )
                            }
                            assertTrue(Color.blue(combined.getPixel(middle - 4, 96)) in 1..254)
                            assertEquals(Color.RED, combined.getPixel(middle - 20, 96))
                        } finally {
                            combined.recycle()
                        }
                    }
                } finally {
                    preview.recycle()
                    export.recycle()
                }
            }
        } finally {
            layout.release()
        }
    }

    @Test
    fun threeTranslucentPhotosRetainTheirOpacityAtAJunction() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(
            sourceSize = 192,
            colors = listOf(0x80ff0000.toInt(), 0x8000ff00.toInt(), 0x800000ff.toInt()),
            bounds = listOf(
                RectF(0f, 0f, .5f, 1f), RectF(.5f, 0f, 1f, .5f), RectF(.5f, .5f, 1f, 1f)
            )
        )
        layout.setBackgroundColor(ComposeColor.Transparent)
        try {
            for (transition in listOf(
                CollageTransition.Smooth, CollageTransition.Dissolve, CollageTransition.Blinds,
                CollageTransition.Brush, CollageTransition.Honeycomb
            )) {
                layout.slotStyles = if (transition == CollageTransition.Blinds) listOf(
                    CollageSlotStyle(
                        transition = CollageTransition.Honeycomb,
                        transitionWidth = 88f
                    )
                ) else emptyList()
                layout.setTransition(transition, 50f)
                val output = layout.createImage(1f)
                try {
                    for (y in 64 until 128 step 3) {
                        for (x in 64 until 128 step 3) {
                            val alpha = Color.alpha(output.getPixel(x, y))
                            assertTrue(
                                "$transition changed opacity at ($x, $y): $alpha",
                                alpha in 126..130
                            )
                        }
                    }
                    if (transition == CollageTransition.Smooth) {
                        val center = output.getPixel(output.width / 2, output.height / 2)
                        assertTrue(Color.red(center) in 115..135)
                        assertTrue(Color.green(center) in 55..75)
                        assertTrue(Color.blue(center) in 55..75)
                    }
                } finally {
                    output.recycle()
                }
            }
        } finally {
            layout.release()
        }
    }

    @Test
    fun transitionsFollowTheCollageWhenExportingAtTwiceTheResolution() =
        runBlocking(Dispatchers.Main) {
            val layout = createLayout(sourceSize = 384)
            try {
                for (transition in CollageTransition.entries.filter { it != CollageTransition.None }) {
                    layout.setTransition(transition, 60f)
                    val preview = layout.preview()
                    val export = layout.createImage(1f)
                    try {
                        assertEquals(preview.width * 2, export.width)
                        var error = 0L
                        var samples = 0
                        // Compare the same patch of the seam at both sizes so subpixel edges are averaged.
                        for (y in 0 until preview.height step 8) {
                            for (x in preview.width / 3 until preview.width * 2 / 3 step 8) {
                                val difference = preview.averageRed(x, y, 8) -
                                        export.averageRed(2 * x, 2 * y, 16)
                                error += abs(difference)
                                samples++
                            }
                        }
                        val meanError = error.toDouble() / samples
                        assertTrue(
                            "$transition changed on export, mean channel error $meanError",
                            meanError < 6
                        )
                    } finally {
                        preview.recycle()
                        export.recycle()
                    }
                }
            } finally {
                layout.release()
            }
        }

    @Test
    fun everyTransitionHasADistinctPreviewThatMatchesExport() = runBlocking(Dispatchers.Main) {
        val layout = createLayout(sourceSize = 192, textured = true)
        val previews = mutableMapOf<CollageTransition, Bitmap>()
        try {
            for (transition in CollageTransition.entries) {
                layout.setTransition(transition, 80f)
                val preview = layout.preview()
                val export = layout.createImage(1f)
                try {
                    assertTrue("$transition differs in export", preview.sameAs(export))
                    previews.forEach { (previous, bitmap) ->
                        assertFalse(
                            "$transition looks identical to $previous",
                            preview.sameAs(bitmap)
                        )
                    }
                } finally {
                    export.recycle()
                    previews[transition] = preview
                }
            }
        } finally {
            previews.values.forEach(Bitmap::recycle)
            layout.release()
        }
    }

    private fun Bitmap.averageRed(x: Int, y: Int, size: Int): Int {
        var sum = 0
        for (row in y until y + size) {
            for (column in x until x + size) sum += Color.red(getPixel(column, row))
        }
        return sum / (size * size)
    }

    private fun Bitmap.blendedWidth(): Int = (0 until width).count { x ->
        val pixel = getPixel(x, height / 2)
        Color.red(pixel) > 4 && Color.blue(pixel) > 4
    }

    private fun FramePhotoLayout.preview(): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { draw(Canvas(it)) }

    private fun FramePhotoLayout.measurePreview() {
        val spec = View.MeasureSpec.makeMeasureSpec(192, View.MeasureSpec.EXACTLY)
        measure(spec, spec)
        layout(0, 0, 192, 192)
    }

    private suspend fun createLayout(
        sourceSize: Int,
        textured: Boolean = false,
        squareSources: Boolean = false,
        diagonal: Boolean = false,
        padding: Float = 0f,
        colors: List<Int> = listOf(Color.RED, Color.BLUE),
        bounds: List<RectF> = emptyList()
    ): FramePhotoLayout {
        val directory = sources.newFolder()
        val items = colors.mapIndexed { index, color ->
            val source = Bitmap.createBitmap(
                if (squareSources) sourceSize else sourceSize / 2,
                sourceSize,
                Bitmap.Config.ARGB_8888
            )
            source.eraseColor(color)
            if (textured) {
                val pixels = IntArray(source.width * source.height) { i ->
                    val x = i % source.width
                    val y = i / source.width
                    if ((x / 8 + y / 8) % 2 == 0) color else Color.rgb(180, 120, 70)
                }
                source.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
            }
            val file = directory.resolve("source$index.png")
            file.outputStream().use { source.compress(Bitmap.CompressFormat.PNG, 100, it) }
            source.recycle()
            PhotoItem(
                index = index,
                imagePath = Uri.fromFile(file),
                bound = bounds.getOrNull(index) ?: if (diagonal) RectF(0f, 0f, 1f, 1f)
                else RectF(index / 2f, 0f, (index + 1) / 2f, 1f),
                pointList = arrayListOf<PointF>().apply {
                    add(PointF(0f, 0f))
                    if (!diagonal || index == 0) add(PointF(1f, 0f))
                    add(PointF(1f, 1f))
                    if (!diagonal || index == 1) add(PointF(0f, 1f))
                }
            )
        }
        val layout = FramePhotoLayout(context, items, maxImageZoom = 16f).apply {
            setBackgroundColor(ComposeColor.Green)
            outerPadding = padding
            build(192, 192)
            measurePreview()
        }
        withTimeout(10_000) {
            while (!layout.imagesReady) delay(20)
        }
        return layout
    }
}