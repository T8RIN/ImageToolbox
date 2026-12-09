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

package com.t8rin.imagetoolbox.feature.markup_layers

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.ShapeMode
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.EditBoxState
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.LayerHandle
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.dragShapeSide
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import org.junit.Assert.assertEquals
import org.junit.Test

class ShapeSideResizeTest {

    @Test
    fun draggingPastWidthLimitsScalesAroundOppositeSideAndReversesInOneGesture() {
        var shape = LayerType.Shape.Default.copy(
            shapeMode = ShapeMode.Rect(),
            widthRatio = 0.4f,
            heightRatio = 0.3f,
            isPaddingEnabled = false
        )
        val state = EditBoxState(
            canvasSize = IntegerSize(1000, 1000),
            contentSize = IntSize(400, 300),
            rotation = 90f,
            coerceToBounds = false
        )
        val layer = UiMarkupLayer(type = shape, state = state)
        val drag = layer.dragShapeSide(shape, LayerHandle.Right, Offset.Zero, 0f) { shape = it }

        fun checkDrag(distance: Float, widthRatio: Float, scale: Float) {
            drag(Offset(0f, distance))
            assertEquals(widthRatio, shape.widthRatio, 0.0001f)
            assertEquals(0.3f, shape.heightRatio, 0.0001f)
            assertEquals(scale, state.scale, 0.0001f)
            val halfWidth = shape.widthRatio * 500f * state.scale
            assertEquals(-200f, state.offset.y - halfWidth, 0.01f)
            assertEquals(0f, state.offset.x, 0.01f)
        }

        checkDrag(distance = 50f, widthRatio = 0.45f, scale = 1f)
        checkDrag(distance = 100f, widthRatio = 0.5f, scale = 1f)
        checkDrag(distance = 225f, widthRatio = 0.5f, scale = 1.25f)
        checkDrag(distance = 6000f, widthRatio = 0.5f, scale = 10f)
        checkDrag(distance = 225f, widthRatio = 0.5f, scale = 1.25f)
        checkDrag(distance = 50f, widthRatio = 0.45f, scale = 1f)
        checkDrag(distance = -347f, widthRatio = 0.053f, scale = 1f)
        checkDrag(distance = -349f, widthRatio = 0.051f, scale = 1f)
        checkDrag(distance = -350f, widthRatio = 0.05f, scale = 1f)
        checkDrag(distance = -351f, widthRatio = 0.05f, scale = 0.98f)
        checkDrag(distance = -375f, widthRatio = 0.05f, scale = 0.5f)
        checkDrag(distance = -500f, widthRatio = 0.05f, scale = 0.1f)
        checkDrag(distance = -375f, widthRatio = 0.05f, scale = 0.5f)
        checkDrag(distance = -300f, widthRatio = 0.1f, scale = 1f)
        checkDrag(distance = 0f, widthRatio = 0.4f, scale = 1f)
    }

    @Test
    fun topHandleShrinksLineAtMinimumStrokeUsingItsPaddedHeight() {
        var line = LayerType.Shape.Default.copy(
            shapeMode = ShapeMode.Line,
            strokeWidth = 5f,
            widthRatio = 0.3f,
            heightRatio = 0.2f,
            isPaddingEnabled = true
        )
        val state = EditBoxState(
            canvasSize = IntegerSize(1000, 1000),
            contentSize = IntSize(308, 15),
            scale = 2f
        )
        val layer = UiMarkupLayer(type = line, state = state)
        val drag = layer.dragShapeSide(line, LayerHandle.Top, Offset.Zero, 4f) { line = it }

        fun checkDrag(distance: Float, stroke: Float, scale: Float) {
            drag(Offset(0f, distance))
            assertEquals(stroke, line.strokeWidth, 0.001f)
            assertEquals(scale, state.scale, 0.001f)
            val height = stroke + 2f + 2f * 4f
            assertEquals(15f, state.offset.y + height * state.scale / 2f, 0.001f)
        }

        checkDrag(distance = 8f, stroke = 1f, scale = 2f)
        checkDrag(distance = 19f, stroke = 1f, scale = 1f)
        checkDrag(distance = 40f, stroke = 1f, scale = 0.1f)
        checkDrag(distance = 8f, stroke = 1f, scale = 2f)
        checkDrag(distance = 0f, stroke = 5f, scale = 2f)
    }
}