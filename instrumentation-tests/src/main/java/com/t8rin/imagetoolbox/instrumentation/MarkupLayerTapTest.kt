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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiState
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.EditBox
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.EditBoxState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MarkupLayerTapTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun disabledMotionSkipsTheTapAnimation() {
        val state = EditBoxState(scale = 1.5f)
        runBlocking(object : MotionDurationScale {
            override val scaleFactor = 0f
        }) {
            state.animateTap()
        }
        assertEquals(1f, state.tapScale, 0f)
        assertEquals(1.5f, state.scale, 0f)
    }

    @Test
    fun tappingLayerPulsesAndReturnsToItsOriginalSize() {
        val state = EditBoxState(scale = 1.5f)
        compose.setContent {
            CompositionLocalProvider(LocalSettingsState provides SettingsState.Default.toUiState()) {
                BoxWithConstraints(
                    Modifier.fillMaxSize().background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    EditBox(state = state, onTap = state::activate) {
                        Box(Modifier.size(120.dp).background(Color.Red))
                    }
                }
            }
        }

        val canvas = compose.onRoot()
        fun drawnWidth(): Int {
            val pixels = canvas.captureToImage().toPixelMap()
            return (0 until pixels.width).count { pixels[it, pixels.height / 2] != Color.White }
        }

        val originalWidth = drawnWidth()
        assertTrue(originalWidth > 0)
        compose.mainClock.autoAdvance = false
        canvas.performTouchInput { click() }
        compose.mainClock.advanceTimeUntil { state.tapScale < 0.99f }
        assertTrue(drawnWidth() < originalWidth)
        compose.mainClock.advanceTimeUntil { state.tapScale > 1.01f }
        assertTrue(drawnWidth() > originalWidth)
        compose.mainClock.advanceTimeUntil { state.tapScale == 1f }
        assertEquals(originalWidth, drawnWidth())
        assertEquals(1.5f, state.scale, 0f)
    }

    @Test
    fun selectionTintsOnlyTheTransparentAreaBehindTheContentInSrcOver() {
        val state = EditBoxState()
        var blend by mutableStateOf(BlendingMode.SrcOver)
        compose.setContent {
            CompositionLocalProvider(LocalSettingsState provides SettingsState.Default.toUiState()) {
                MaterialTheme(colorScheme = lightColorScheme(primary = Color.Blue)) {
                    BoxWithConstraints(
                        Modifier.fillMaxSize().background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        EditBox(
                            modifier = Modifier.size(120.dp),
                            state = state,
                            onTap = state::activate,
                            cornerRadiusPercent = 50,
                            blendingMode = blend
                        ) {
                            Box(Modifier.size(24.dp).background(Color.Red))
                        }
                    }
                }
            }
        }

        val canvas = compose.onRoot()
        fun checkColors(background: Color) {
            val pixels = canvas.captureToImage().toPixelMap()
            val x = pixels.width / 2
            val y = pixels.height / 2
            val radius = state.contentSize.width / 2
            assertEquals(Color.Red.toArgb(), pixels[x, y].toArgb())
            assertEquals(background.toArgb(), pixels[x + radius / 2, y].toArgb())
            assertEquals(Color.White.toArgb(), pixels[x - radius + 1, y - radius + 1].toArgb())
        }

        checkColors(Color.White)
        canvas.performTouchInput { click() }
        checkColors(Color.Blue.copy(alpha = 0.2f).compositeOver(Color.White))
        compose.runOnIdle { blend = BlendingMode.Multiply }
        checkColors(Color.White)
        compose.runOnIdle {
            blend = BlendingMode.SrcOver
            state.deactivate()
        }
        checkColors(Color.White)
    }
}
