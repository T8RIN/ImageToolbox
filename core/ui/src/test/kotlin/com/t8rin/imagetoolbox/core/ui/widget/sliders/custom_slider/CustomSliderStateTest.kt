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

package com.t8rin.imagetoolbox.core.ui.widget.sliders.custom_slider

import androidx.compose.foundation.MutatePriority
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomSliderStateTest {

    @Test
    fun steppedDragCanReturnToTheStartingValueBeforeRecomposition() = runBlocking {
        val state = CustomSliderState(value = 1f, steps = 3, valueRange = 0f..4f)
        val changes = mutableListOf<Float>()
        state.onValueChange = { changes.add(it) }
        state.updateDimensions(newThumbWidth = 20f, newTotalWidth = 120)
        state.onPress(Offset(35f, 0f))

        state.drag(MutatePriority.UserInput) {
            dragBy(25f)
            dragBy(1f)
            dragBy(-26f)
        }
        assertEquals(listOf(2f, 1f), changes)

        state.value = 3f
        state.onPress(Offset(35f, 0f))
        state.dispatchRawDelta(0f)
        assertEquals(listOf(2f, 1f, 1f), changes)
    }

    @Test
    fun cancelledDragAllowsNextTapToFinish() = runBlocking {
        val state = CustomSliderState()
        var finished = false
        state.onValueChangeFinished = { finished = true }

        val drag = launch(start = CoroutineStart.UNDISPATCHED) {
            state.drag(MutatePriority.UserInput) { awaitCancellation() }
        }
        assertTrue(state.isDragging)
        drag.cancelAndJoin()

        assertFalse(state.isDragging)
        state.gestureEndAction()
        assertTrue(finished)
    }
}