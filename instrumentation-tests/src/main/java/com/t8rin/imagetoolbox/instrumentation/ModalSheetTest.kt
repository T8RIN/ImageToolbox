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

package com.t8rin.imagetoolbox.instrumentation

import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import com.t8rin.modalsheet.ModalBottomSheetValue.Expanded
import com.t8rin.modalsheet.ModalBottomSheetValue.Hidden
import com.t8rin.modalsheet.ModalSheet
import com.t8rin.modalsheet.ModalSheetState
import com.t8rin.modalsheet.rememberModalBottomSheetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalMaterial3Api::class)
class ModalSheetTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun outsideTapDuringOpeningAnimatesBackToHidden() {
        var open by mutableStateOf(false)
        lateinit var sheetState: ModalSheetState
        compose.setContent {
            val state = rememberModalBottomSheetState(
                initialValue = Hidden,
                animationSpec = tween(400),
                skipHalfExpanded = true
            )
            SideEffect { sheetState = state }
            LaunchedEffect(open) {
                if (open) state.show()
            }
            ModalSheet(sheetState = state, onDismiss = null) {
                Text("What's Changed")
            }
        }

        compose.mainClock.autoAdvance = false
        compose.runOnIdle { open = true }
        compose.mainClock.advanceTimeBy(160)
        val openingOffset = compose.runOnIdle {
            assertEquals(Hidden, sheetState.currentValue)
            assertEquals(Expanded, sheetState.targetValue)
            sheetState.requireOffset()
        }

        val popup = compose.onNode(isPopup())
        popup.performTouchInput { click(Offset(centerX, height * 0.1f)) }
        compose.mainClock.advanceTimeBy(160)
        compose.runOnIdle {
            assertEquals(Hidden, sheetState.currentValue)
            assertEquals(Hidden, sheetState.targetValue)
            assertFalse(sheetState.isSettledAtHidden)
            assertTrue(sheetState.requireOffset() > openingOffset)
        }

        compose.mainClock.advanceTimeBy(500)
        compose.runOnIdle { assertTrue(sheetState.isSettledAtHidden) }
    }
}