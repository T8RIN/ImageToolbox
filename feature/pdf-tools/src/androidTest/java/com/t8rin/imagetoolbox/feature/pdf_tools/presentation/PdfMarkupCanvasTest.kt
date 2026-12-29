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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation

import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.test.filters.SdkSuppress
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeForPreview
import com.t8rin.imagetoolbox.core.ui.widget.buttons.PagerScrollPanel
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupPage
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageEdits
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.components.PdfMarkupCanvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PdfMarkupCanvasTest {

    @get:Rule
    val compose = createComposeRule()

    private val updates = mutableListOf<PdfPageEdits>()
    private val panEnabled = mutableStateOf(false)
    private val strokeWidth = mutableFloatStateOf(2f)

    @Test
    fun smallClosedPenStrokeKeepsItsIntermediatePoints() {
        setPreview()
        compose.onRoot().performTouchInput {
            down(center)
            moveTo(center + Offset(3f, 0f))
            moveTo(center + Offset(1f, 3f))
            moveTo(center)
            up()
        }

        compose.runOnIdle {
            val stroke = updates.single().added.single()
            assertEquals(stroke.points.first(), stroke.points.last())
            assertTrue(stroke.bounds.width > 0f)
            assertTrue(stroke.bounds.height > 0f)
        }
    }

    @Test
    fun tappingWithThePenLeavesADot() {
        setPreview()
        compose.onRoot().performTouchInput { click() }
        compose.runOnIdle {
            val dot = updates.single().added.single()
            assertEquals(128f, dot.points.first().x, 0.5f)
            assertEquals(128f, dot.points.first().y, 0.5f)
            assertEquals(dot.points.first(), dot.points.last())
        }
    }

    @Test
    fun startingAnotherStrokeBeforeThePreviousFrameKeepsBoth() {
        setPreview()
        compose.onRoot().performTouchInput {
            down(center)
            moveTo(center + Offset(48f, 0f))
            up()
            down(center + Offset(0f, 32f))
        }
        compose.onRoot().performTouchInput {
            moveTo(center + Offset(48f, 32f))
            up()
        }
        compose.runOnIdle {
            assertEquals(listOf(1, 2), updates.map { it.added.size })
            assertTrue(updates.last().added.last().bounds.top > updates.first().added.single().bounds.top)
        }
    }

    @Test
    fun pageSelectorHandlesRapidTapsAndTheEdgeOfThePanel() {
        val pages = mutableListOf(0)
        var pageClicks = 0
        compose.setContent {
            ImageToolboxThemeForPreview(isDarkTheme = false) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    PagerScrollPanel(
                        modifier = Modifier.width(208.dp),
                        currentPage = { pages.last() },
                        pageCount = 4,
                        onPageChange = { pages.add(it) },
                        onPageClick = { pageClicks++ }
                    )
                }
            }
        }
        compose.onRoot().performTouchInput {
            val arrow = Offset(76.dp.toPx(), 0f)
            repeat(4) { click(center + arrow) }
            click(center - arrow)
            click(center - Offset(0f, 26.dp.toPx()))
        }
        compose.runOnIdle {
            assertEquals(listOf(0, 1, 2, 3, 0, 3), pages)
            assertEquals(1, pageClicks)
        }
    }

    @Test
    fun secondFingerCancelsTheStrokeUntilBothFingersAreUp() {
        setPreview()
        compose.onRoot().performTouchInput {
            down(0, center)
            moveTo(0, center - Offset(40f, 0f))
            down(1, center + Offset(40f, 0f))
            moveTo(1, center + Offset(70f, 0f))
            up(1)
            moveTo(0, center)
            up(0)
        }

        compose.runOnIdle { assertTrue(updates.isEmpty()) }
    }

    @Test
    fun pinchingOnThePageZoomsWithoutDrawing() {
        setPreview()
        compose.onRoot().performTouchInput {
            val offset = Offset(minOf(width, height) / 8f, 0f)
            down(0, center - offset - Offset(2f, 0f))
            moveTo(0, center - offset)
            down(1, center + offset)
        }
        compose.onRoot().performTouchInput {
            val offset = Offset(minOf(width, height) / 4f, 0f)
            updatePointerTo(0, center - offset)
            moveTo(1, center + offset)
            up(1)
            up(0)
        }

        assertZoomWithoutStroke(2f)
    }

    @Test
    fun doubleTapInPanModeZoomsWithoutDrawing() {
        setPreview()
        compose.runOnIdle { panEnabled.value = true }
        compose.onRoot().performTouchInput { doubleClick() }

        assertZoomWithoutStroke(5f)
    }

    private fun assertZoomWithoutStroke(scale: Float) {
        compose.runOnIdle {
            assertTrue(updates.isEmpty())
            panEnabled.value = false
        }
        compose.onRoot().performTouchInput {
            val offset = Offset(minOf(width, height) / 8f, 0f)
            down(center - offset)
            moveTo(center + offset)
            up()
        }
        compose.runOnIdle {
            val stroke = updates.single().added.single()
            assertEquals(64f / scale, stroke.bounds.width, 0.5f)
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun eraserShowsItsPathOnlyWhileTouchingThePage() {
        setPreview(erasing = true)
        val canvas = compose.onRoot()
        fun centerColor() = canvas.captureToImage().toPixelMap().let {
            it[it.width / 2, it.height / 2]
        }

        val background = centerColor()
        canvas.performTouchInput {
            down(centerLeft + Offset(width / 4f, 0f))
            moveTo(centerRight - Offset(width / 4f, 0f))
        }
        val color = centerColor()
        assertTrue(color.red > color.green)
        assertEquals(background.green * 0.5f, color.green, 0.02f)
        canvas.performTouchInput { up() }
        assertEquals(background, centerColor())
        assertTrue(updates.isEmpty())
    }

    @Test
    fun eraserUsesBrushWidthForTapsAndSwipesAtZoom() {
        val strokes = listOf(132f, 138f, 144f).map { x ->
            PdfMarkup(
                mode = PdfMarkupMode.Draw,
                color = Color.BLACK,
                size = 2f,
                points = listOf(OffsetModel(x, 80f), OffsetModel(x, 180f))
            )
        }
        setPreview(
            edits = PdfPageEdits(added = strokes),
            erasing = true
        )
        val canvas = compose.onRoot()
        canvas.performTouchInput { click() }
        compose.runOnIdle {
            assertTrue(updates.isEmpty())
            panEnabled.value = true
        }
        canvas.performTouchInput { doubleClick() }
        compose.runOnIdle {
            panEnabled.value = false
            strokeWidth.floatValue = 12f
        }
        canvas.performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(strokes.drop(1), updates.single().added)
            strokeWidth.floatValue = 24f
        }
        canvas.performTouchInput {
            val offset = Offset(0f, minOf(width, height) / 4f)
            down(center - offset)
            moveTo(center + offset)
            up()
        }
        compose.runOnIdle {
            assertEquals(strokes.drop(2), updates.last().added)
        }
    }

    @Test
    fun consecutiveEraserTapsRemoveBothStrokes() {
        val strokes = listOf(64f, 192f).map { x ->
            PdfMarkup(
                mode = PdfMarkupMode.Draw,
                color = Color.BLACK,
                size = 2f,
                points = listOf(OffsetModel(x, 80f), OffsetModel(x, 180f))
            )
        }
        setPreview(
            edits = PdfPageEdits(added = strokes),
            erasing = true
        )
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput {
            val offset = Offset(minOf(width, height) / 4f, 0f)
            click(center - offset)
            click(center + offset)
        }
        compose.mainClock.autoAdvance = true
        compose.runOnIdle {
            assertEquals(listOf(1, 0), updates.map { it.added.size })
        }
    }

    @Test
    fun oneEraserSwipeRemovesNewAndExistingMarksBetweenEventsInOneChange() {
        val frame = PdfMarkup(
            pathMode = DrawPathMode.OutlinedRect(),
            color = Color.RED,
            size = 2f,
            points = listOf(OffsetModel(10f, 10f), OffsetModel(246f, 246f))
        )
        val line = frame.copy(
            pathMode = DrawPathMode.Free,
            points = listOf(OffsetModel(72f, 80f), OffsetModel(72f, 180f))
        )
        val text = line.copy(
            mode = PdfMarkupMode.Text,
            text = "Hi",
            points = listOf(OffsetModel(108f, 118f), OffsetModel(128f, 138f))
        )
        val ink = PdfMarkupPage.Annotation(
            index = 3,
            bounds = RectModel(164f, 80f, 168f, 180f),
            mode = PdfMarkupMode.Draw,
            text = "",
            size = 2f,
            color = Color.RED,
            paths = listOf(listOf(OffsetModel(166f, 80f), OffsetModel(166f, 180f))),
            regions = emptyList()
        )
        val highlight = ink.copy(
            index = 4,
            mode = PdfMarkupMode.Highlight,
            bounds = RectModel(180f, 80f, 192f, 180f),
            paths = emptyList(),
            regions = listOf(
                PdfMarkupPage.Word(
                    topLeft = OffsetModel(180f, 80f),
                    topRight = OffsetModel(192f, 80f),
                    bottomLeft = OffsetModel(180f, 100f),
                    bottomRight = OffsetModel(192f, 100f)
                ),
                PdfMarkupPage.Word(
                    topLeft = OffsetModel(180f, 156f),
                    topRight = OffsetModel(192f, 156f),
                    bottomLeft = OffsetModel(180f, 180f),
                    bottomRight = OffsetModel(192f, 180f)
                )
            )
        )
        setPreview(
            edits = PdfPageEdits(
                added = listOf(line, frame, text),
                removed = setOf(1)
            ),
            annotations = listOf(ink, highlight),
            erasing = true
        )
        compose.onRoot().performTouchInput {
            val offset = Offset(minOf(width, height) * 0.35f, 0f)
            down(center - offset)
            moveTo(center + offset)
            up()
        }

        compose.runOnIdle {
            val result = updates.single()
            assertEquals(listOf(frame), result.added)
            assertEquals(setOf(1, 3), result.removed)
        }
    }

    @Test
    fun eraserFollowsTheDiagonalOfNewAndReopenedHighlights() {
        val region = PdfMarkupPage.Word(
            topLeft = OffsetModel(64f, 56f),
            topRight = OffsetModel(192f, 184f),
            bottomLeft = OffsetModel(64f, 72f),
            bottomRight = OffsetModel(192f, 200f)
        )
        val mark = PdfMarkup(
            mode = PdfMarkupMode.Highlight,
            color = Color.YELLOW,
            size = 16f,
            points = listOf(region.topLeft, region.bottomRight),
            selection = listOf(region)
        )
        val original = PdfMarkupPage.Annotation(
            index = 1,
            bounds = mark.bounds,
            mode = mark.mode,
            text = "",
            size = mark.size,
            color = mark.color,
            paths = emptyList(),
            regions = mark.selection
        )
        setPreview(
            edits = PdfPageEdits(added = listOf(mark)),
            annotations = listOf(original),
            erasing = true
        )
        compose.onRoot().performTouchInput {
            click(center + Offset(0f, minOf(width, height) / 8f))
        }
        compose.runOnIdle { assertTrue(updates.isEmpty()) }
        compose.onRoot().performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(PdfPageEdits(removed = setOf(1)), updates.single())
        }
    }

    @Test
    fun tappingWithEraserHitsArrowheadAndLineButNotTheInsideOfAnOval() {
        val oval = PdfMarkup(
            pathMode = DrawPathMode.OutlinedOval(),
            color = Color.RED,
            size = 2f,
            points = listOf(OffsetModel(60f, 60f), OffsetModel(196f, 196f))
        )
        val line = oval.copy(pathMode = DrawPathMode.Line)
        val arrow = oval.copy(
            pathMode = DrawPathMode.LinePointingArrow(
                sizeScale = 6f,
                angle = 150f
            ),
            size = 8f,
            points = listOf(OffsetModel(40f, 104f), OffsetModel(170f, 104f))
        )
        setPreview(
            edits = PdfPageEdits(added = listOf(oval, line, arrow)),
            erasing = true
        )
        compose.onRoot().performTouchInput { click() }

        compose.runOnIdle {
            assertEquals(listOf(oval), updates.single().added)
        }
    }

    @Test
    fun eraserInsidePolygonHitsOnlyFilledShapesBeforeAndAfterSaving() {
        val polygon = PdfMarkup(
            pathMode = DrawPathMode.OutlinedPolygon(),
            color = Color.BLUE,
            size = 2f,
            points = listOf(
                OffsetModel(64f, 180f),
                OffsetModel(128f, 60f),
                OffsetModel(192f, 180f)
            )
        )
        val filled = polygon.copy(pathMode = DrawPathMode.Polygon())
        val tinted = polygon.copy(
            pathMode = DrawPathMode.OutlinedPolygon(fillColor = ColorModel(Color.RED))
        )
        val gradient = polygon.copy(
            pathMode = DrawPathMode.OutlinedPolygon(fillGradientPalette = GradientPalette.Fire)
        )
        val original = PdfMarkupPage.Annotation(
            index = 0,
            bounds = polygon.bounds,
            pathMode = polygon.pathMode,
            text = "",
            size = polygon.size,
            color = polygon.color,
            paths = listOf(polygon.points),
            regions = emptyList()
        )
        setPreview(
            edits = PdfPageEdits(added = listOf(polygon, filled, tinted, gradient)),
            annotations = listOf(
                original,
                original.copy(
                    index = 1,
                    pathMode = filled.pathMode
                )
            ),
            erasing = true
        )
        compose.onRoot().performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(listOf(polygon), updates.single().added)
            assertEquals(setOf(1), updates.single().removed)
        }
    }

    @Test
    fun starUsesAlternatingOuterAndInnerVertices() {
        setPreview(pathMode = DrawPathMode.OutlinedStar())
        compose.onRoot().performTouchInput {
            val delta = minOf(width, height) / 4f
            down(center - Offset(delta, delta))
            moveTo(center + Offset(delta, delta))
            up()
        }
        compose.runOnIdle {
            val points = updates.single().added.single().points
            assertEquals(10, points.size)
            points.forEachIndexed { index, point ->
                val distance = Offset(point.x - 128f, point.y - 128f).getDistance()
                assertEquals(if (index % 2 == 0) 64f else 32f, distance, 0.5f)
            }
        }
    }

    @Test
    fun starKeepsItsRotationAndInnerRadiusWhenDrawnOffSquare() {
        val mode = DrawPathMode.OutlinedStar(
            vertices = 6,
            rotationDegrees = 90,
            innerRadiusRatio = 0.25f,
            isRegular = true
        )
        setPreview(pathMode = mode)
        compose.onRoot().performTouchInput {
            val delta = minOf(width, height) / 8f
            down(center - Offset(2 * delta, delta))
            moveTo(center + Offset(2 * delta, delta))
            up()
        }
        compose.runOnIdle {
            val star = updates.single().added.single()
            assertEquals(mode, star.pathMode)
            assertEquals(12, star.points.size)
            assertEquals(96f, star.points.first().x, 0.5f)
            assertEquals(128f, star.points.first().y, 0.5f)
            star.points.forEachIndexed { index, point ->
                val radius = Offset(point.x - 128f, point.y - 128f).getDistance()
                assertEquals(if (index % 2 == 0) 32f else 8f, radius, 0.5f)
            }
        }
    }

    @Test
    fun tapEditsAndDragMovesNewText() = assertTextGestures(existing = false)

    @Test
    fun tapEditsAndDragMovesOriginalText() = assertTextGestures(existing = true)

    private fun assertTextGestures(existing: Boolean) {
        val mark = PdfMarkup(
            mode = PdfMarkupMode.Text,
            color = Color.RED,
            size = 12f,
            points = listOf(OffsetModel(118f, 118f), OffsetModel(138f, 138f)),
            text = "Hi"
        )
        val original = PdfMarkupPage.Annotation(
            index = 3,
            bounds = mark.bounds,
            mode = PdfMarkupMode.Text,
            text = mark.text,
            size = mark.size,
            color = mark.color,
            paths = emptyList(),
            regions = emptyList()
        )
        val inputs = mutableListOf<Offset>()
        setPreview(
            edits = PdfPageEdits(
                added = if (existing) emptyList() else listOf(mark),
                removed = setOf(1)
            ),
            annotations = if (existing) listOf(original) else emptyList(),
            mode = PdfMarkupMode.Text,
            onTextInput = { inputs.add(it) }
        )
        compose.onRoot().performTouchInput { click() }
        compose.runOnIdle {
            assertTrue(updates.isEmpty())
            val position = inputs.single()
            assertEquals(128f, position.x, 0.5f)
            assertEquals(128f, position.y, 0.5f)
        }

        compose.onRoot().performTouchInput {
            val step = minOf(width, height) / 16f
            down(center)
            moveTo(center + Offset(step, step))
            moveTo(center + Offset(2 * step, step))
            up()
        }
        compose.runOnIdle {
            assertEquals(1, inputs.size)
            val result = updates.single()
            val moved = result.added.single()
            assertEquals(mark.mode, moved.mode)
            assertEquals(mark.text, moved.text)
            assertEquals(mark.color, moved.color)
            assertEquals(mark.bounds.left + 32f, moved.bounds.left, 0.5f)
            assertEquals(mark.bounds.top + 16f, moved.bounds.top, 0.5f)
            assertEquals(if (existing) original.index else null, moved.sourceIndex)
            assertEquals(if (existing) setOf(1, 3) else setOf(1), result.removed)
        }
    }

    @Test
    fun highlightOnScannedPage() = assertFreeSelection(PdfMarkupMode.Highlight)

    @Test
    fun underlineOnScannedPage() = assertFreeSelection(PdfMarkupMode.Underline)

    @Test
    fun strikeoutOnScannedPage() = assertFreeSelection(PdfMarkupMode.Strikeout)

    private fun assertFreeSelection(mode: PdfMarkupMode) {
        setPreview(mode = mode)
        compose.onRoot().performTouchInput { click() }
        compose.runOnIdle { assertTrue(updates.isEmpty()) }

        compose.onRoot().performTouchInput {
            val offset = Offset(minOf(width, height) / 8f, 0f)
            down(center - offset)
            moveTo(center + offset)
            up()
        }

        compose.runOnIdle {
            val mark = updates.single().added.single()
            assertEquals(mode, mark.mode)
            val word = mark.selection.single()
            if (mode == PdfMarkupMode.Strikeout) {
                assertEquals(128f, word.centerLeft.y, 0.5f)
                assertEquals(128f, word.centerRight.y, 0.5f)
            }
            assertTrue(mark.bounds.width > 0f && mark.bounds.height > 0f)
        }
    }

    private fun setPreview(
        edits: PdfPageEdits = PdfPageEdits(),
        annotations: List<PdfMarkupPage.Annotation> = emptyList(),
        erasing: Boolean = false,
        mode: PdfMarkupMode = PdfMarkupMode.Draw,
        pathMode: DrawPathMode = DrawPathMode.Free,
        onTextInput: (Offset) -> Unit = {}
    ) {
        val page = PdfMarkupPage(
            index = 0,
            removed = edits.removed,
            image = createBitmap(256, 256),
            width = 256f,
            height = 256f,
            pageCount = 1,
            words = emptyList(),
            annotations = annotations
        )
        val current = mutableStateOf(edits)
        fun update(value: PdfPageEdits) {
            current.value = value
            updates.add(value)
        }

        compose.setContent {
            ImageToolboxThemeForPreview(isDarkTheme = false) {
                PdfMarkupCanvas(
                    modifier = Modifier,
                    page = page,
                    edits = { current.value },
                    mode = mode,
                    pathMode = pathMode,
                    color = Color.BLACK,
                    width = strokeWidth.floatValue,
                    panEnabled = panEnabled.value,
                    erasing = erasing,
                    onTextInput = onTextInput,
                    onAddMark = { mark ->
                        val previous = current.value
                        update(previous.copy(added = previous.added + mark))
                    },
                    onUpdate = ::update
                )
            }
        }
    }
}