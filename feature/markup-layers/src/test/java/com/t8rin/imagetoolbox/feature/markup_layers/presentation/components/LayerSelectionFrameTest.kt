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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayerSelectionFrameTest {

    @Test
    fun fontSizeChangeKeepsTheMeasuredTextBox() {
        val text = LayerType.Text.Default
        val state = EditBoxState(
            canvasSize = IntegerSize(400, 800),
            contentSize = IntSize(160, 80),
            scale = 2f
        )
        val resized = text.withFontSize(0.7f, state)
        assertEquals(text.copy(size = 0.7f, widthRatio = 0.4f, heightRatio = 0.1f), resized)
        assertEquals(text, text.withFontSize(text.size, state))

        val wrapped = text.copy(widthRatio = 0.4005f)
        assertEquals(
            resized.copy(widthRatio = wrapped.widthRatio),
            wrapped.withFontSize(0.7f, state)
        )
    }

    @Test
    fun rotatedTextHasScaleCornersSeparateFromFontSizeAndRotation() {
        val layer = UiMarkupLayer(
            type = LayerType.Text.Default,
            state = EditBoxState(
                canvasSize = IntegerSize(100, 100),
                contentSize = IntSize(16, 8),
                rotation = 90f,
                offset = Offset(20f, 30f)
            )
        )
        val frame = requireNotNull(layer.selectionFrame())

        assertEquals(Rect(12f, 26f, 28f, 34f), frame.bounds)
        assertEquals(LayerHandle.Right, frame.handleAt(Offset(20f, 38f), 24f))
        assertEquals(LayerHandle.Left, frame.handleAt(Offset(20f, 22f), 24f))
        assertEquals(LayerHandle.Top, frame.handleAt(Offset(24f, 30f), 24f))
        assertEquals(LayerHandle.Bottom, frame.handleAt(Offset(16f, 30f), 24f))
        assertEquals(8, frame.handles.size)
        assertEquals(LayerHandle.TopLeft, frame.handleAt(Offset(24f, 22f), 2f))
        assertEquals(LayerHandle.BottomRight, frame.handleAt(Offset(16f, 38f), 2f))
        assertEquals(LayerHandle.Rotate, frame.handleAt(Offset(24f, 38f), 24f))
        assertEquals(LayerHandle.FontSize, frame.handleAt(Offset(16f, 22f), 24f))
        assertNull(frame.handleAt(Offset(20f, 30f), 24f))
        assertNull(frame.handleAt(Offset(20f, 68f), 24f))
    }

    @Test
    fun rotatedShapeHasIndependentWidthAndHeightTargets() {
        val shape = LayerType.Shape.Default
        val layer = UiMarkupLayer(
            type = shape,
            state = EditBoxState(
                canvasSize = IntegerSize(100, 100),
                contentSize = IntSize(80, 40),
                rotation = 90f
            )
        )
        val frame = requireNotNull(layer.selectionFrame())
        assertEquals(LayerHandle.Right, frame.handleAt(Offset(0f, 40f), 8f))
        assertEquals(LayerHandle.Bottom, frame.handleAt(Offset(-20f, 0f), 8f))

        assertEquals(LayerHandle.Left, frame.handleAt(Offset(0f, -40f), 8f))
        assertEquals(LayerHandle.Top, frame.handleAt(Offset(20f, 0f), 8f))
    }

    @Test
    fun partiallyClippedCornerCanBeGrabbedFromInsideTheCanvas() {
        val layer = UiMarkupLayer(
            type = LayerType.Shape.Default,
            state = EditBoxState(
                canvasSize = IntegerSize(100, 100),
                contentSize = IntSize(40, 100),
                rotation = 30f
            )
        )
        val frame = requireNotNull(layer.selectionFrame())
        val corner = frame.pointOnCanvas(LayerHandle.TopLeft)
        assertTrue(corner.y < -layer.state.canvasSize.height / 2f)
        assertEquals(LayerHandle.TopLeft, frame.handleAt(Offset(corner.x, -49f), 6f))
        assertEquals(
            LayerHandle.Rotate,
            frame.handleAt(frame.pointOnCanvas(LayerHandle.Rotate), 6f)
        )
        assertEquals(LayerHandle.Top, frame.handleAt(frame.pointOnCanvas(LayerHandle.Top), 6f))

        val atEdge =
            requireNotNull(layer.copy(state = layer.state.copy(rotation = 0f)).selectionFrame())
        assertEquals(LayerHandle.Top, atEdge.handleAt(Offset(0f, -46f), 6f))
    }

    @Test
    fun clippedSideOnlyInterceptsTouchesWhileSomeOfTheGripIsVisible() {
        val state = EditBoxState(
            canvasSize = IntegerSize(100, 100),
            contentSize = IntSize(50, 80),
            offset = Offset(0f, -20f)
        )
        val shape = UiMarkupLayer(type = LayerType.Shape.Default, state = state)
        val touch = Offset(0f, -48f)
        assertNull(requireNotNull(shape.selectionFrame()).handleAt(touch, 24f))
        val partial = shape.copy(state = state.copy(offset = Offset(0f, -12f)))
        assertEquals(LayerHandle.Top, requireNotNull(partial.selectionFrame()).handleAt(touch, 24f))
    }

    @Test
    fun flippedRotatedGroupFramesItsVisibleChildren() {
        val child = UiMarkupLayer(
            type = LayerType.Shape.Default,
            state = EditBoxState(contentSize = IntSize(20, 10), offset = Offset(8f, 0f))
        )
        val group = child.copy(
            state = EditBoxState(
                canvasSize = IntegerSize(100, 100),
                contentSize = IntSize(80, 40),
                scale = 2f,
                isFlippedHorizontally = true,
                rotation = 90f,
                offset = Offset(0f, 16f)
            ),
            groupedLayers = listOf(
                child,
                child.copy(state = child.state.copy(isVisible = false, offset = Offset(60f, 0f)))
            )
        )
        val frame = requireNotNull(group.selectionFrame())

        assertEquals(0f, frame.bounds.center.x, 0.001f)
        assertEquals(0f, frame.bounds.center.y, 0.001f)
        assertEquals(40f, frame.bounds.width, 0.001f)
        assertEquals(20f, frame.bounds.height, 0.001f)
        assertFalse(LayerHandle.Right in frame.handles)
        assertEquals(LayerHandle.Rotate, frame.handleAt(Offset(10f, 20f), 2f))
        assertNull(frame.handleAt(Offset(0f, 20f), 2f))
    }
}
