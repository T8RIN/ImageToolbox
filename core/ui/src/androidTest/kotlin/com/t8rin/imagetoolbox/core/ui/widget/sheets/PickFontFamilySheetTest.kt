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

package com.t8rin.imagetoolbox.core.ui.widget.sheets

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.presentation.model.UiFontFamily
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeForPreview
import org.junit.Assert.assertEquals
import org.junit.Test

class PickFontFamilySheetTest {

    @Test
    fun reopeningCollapsesGroupsAndKeepsTheSelectedFont() =
        runAndroidComposeUiTest<ComponentActivity> {
            val visible = mutableStateOf(true)
            val selected = mutableStateOf<UiFontFamily>(UiFontFamily.System)
            val group = checkNotNull(activity).getString(R.string.fonts_preinstalled)
            val font = UiFontFamily.Montserrat
            val name = checkNotNull(font.name)
            setContent {
                ImageToolboxThemeForPreview(false) {
                    PickFontFamilySheet(
                        visible = visible.value,
                        onDismiss = { visible.value = false },
                        selectedFont = selected.value,
                        onFontSelected = { selected.value = it }
                    )
                }
            }
            onNodeWithText(group).performScrollTo().performClick()
            onNode(hasScrollToIndexAction()).performScrollToNode(hasText(name))
            onNodeWithText(name).performClick()
            runOnIdle { assertEquals(font, selected.value) }

            runOnIdle { visible.value = false }
            waitForIdle()
            runOnIdle { visible.value = true }
            onNodeWithText(group).performScrollTo().assertExists()
            onNodeWithText(name).assertDoesNotExist()
            onNodeWithText(group).performClick()
            onNodeWithText(name).assertExists()
            onNodeWithText(group).performClick()
            onNodeWithText(name).assertDoesNotExist()
            runOnIdle { assertEquals(font, selected.value) }
        }
}