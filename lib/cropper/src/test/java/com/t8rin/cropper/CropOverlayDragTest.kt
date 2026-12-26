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

package com.t8rin.cropper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.t8rin.cropper.state.CropOverlayDrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropOverlayDragTest {

    private val bounds = Rect(0f, 0f, 320f, 240f)
    private val selection = Rect(60f, 70f, 260f, 170f)

    @Test
    fun allHandlesKeepFixedRatioInsideBounds() {
        val handles = listOf(
            selection.topLeft, selection.topCenter, selection.topRight,
            selection.centerLeft, selection.centerRight,
            selection.bottomLeft, selection.bottomCenter, selection.bottomRight
        )
        handles.forEach { handle ->
            val area = move(handle, handle + (handle - selection.center), fixed = true)
            assertTrue(area.width > selection.width)
            assertEquals(2f, area.width / area.height, 0.001f)
            assertEquals(area, area.intersect(bounds))
        }
    }

    @Test
    fun freeCornerKeepsInitialTouchOffset() {
        assertEquals(
            Rect(90f, 80f, 260f, 170f),
            move(Offset(65f, 75f), Offset(95f, 85f))
        )
    }

    @Test
    fun movingInsidePreservesSizeAndRespectsDraggableSetting() {
        val destination = Offset(350f, 300f)
        assertEquals(Rect(120f, 140f, 320f, 240f), move(selection.center, destination))
        assertEquals(selection, move(selection.center, destination, draggable = false))
    }

    private fun move(
        from: Offset,
        to: Offset,
        fixed: Boolean = false,
        draggable: Boolean = true
    ) = CropOverlayDrag(selection, from, 16f, draggable).updateOverlayRect(
        bounds = bounds,
        minDimension = IntSize(20, 20),
        overlayRect = selection,
        position = to,
        drag = to - from,
        aspectRatio = 2f,
        fixedAspectRatio = fixed
    )

}