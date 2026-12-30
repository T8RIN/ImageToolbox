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

package com.t8rin.imagetoolbox.core.ui.widget.dialogs

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeForPreview
import org.junit.Test

class LoadingDialogTest {

    @Test
    fun finishingWithoutPlayingDoesNotShowReturn() = runAndroidComposeUiTest<ComponentActivity> {
        val visible = mutableStateOf(true)
        val returnText = checkNotNull(activity).getString(R.string.arcade_return)
        setContent {
            ImageToolboxThemeForPreview(false) {
                LoadingDialog(
                    visible = visible.value,
                    progress = { 0.5f },
                    additionalContent = { Text("50%") }
                )
            }
        }
        onNodeWithText("50%").assertExists()
        mainClock.autoAdvance = false
        runOnIdle { visible.value = false }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithText("50%").assertExists()
        onNodeWithText(returnText).assertDoesNotExist()
        mainClock.autoAdvance = true
        onNodeWithText("50%").assertDoesNotExist()
    }

    @Test
    fun closingAtFullProgressDoesNotBringBackTheCounter() = runAndroidComposeUiTest<ComponentActivity> {
        val visible = mutableStateOf(true)
        val progress = mutableFloatStateOf(0.5f)
        setContent {
            ImageToolboxThemeForPreview(
                isDarkTheme = false,
                mapSettings = { it.copy(showLoadingGameButton = false) }
            ) {
                LoadingDialog(
                    visible = visible.value,
                    progress = { progress.floatValue },
                    additionalContent = { Text("Progress") }
                )
            }
        }
        onNodeWithText("Progress").assertExists()
        runOnIdle { progress.floatValue = 1f }
        onNodeWithText("Progress").assertDoesNotExist()
        mainClock.autoAdvance = false
        runOnIdle { visible.value = false }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithText("Progress").assertDoesNotExist()
        runOnIdle {
            progress.floatValue = 0f
            visible.value = true
        }
        mainClock.autoAdvance = true
        onNodeWithText("Progress").assertExists()
    }
}