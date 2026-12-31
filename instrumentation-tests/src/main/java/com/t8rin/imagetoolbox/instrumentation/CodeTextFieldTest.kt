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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiState
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.widget.text.CodeTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.rememberTextFieldState
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodeLanguage
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodePreviewParams
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CodeTextFieldTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun editingTextPreservesTheCursorAndOnlyReportsUserChanges() {
        var value by mutableStateOf("ac")
        val edits = mutableListOf<String>()
        compose.setContent {
            BasicTextField(
                state = rememberTextFieldState(value) {
                    value = it
                    edits += it
                }
            )
        }

        val field = compose.onNode(hasSetTextAction())
        field.performTextInputSelection(TextRange(1))
        field.performTextInput("b")
        field.performTextInput("d")
        field.assertTextEquals("abdc")
        compose.runOnIdle { value = "новый текст" }
        field.assertTextEquals("новый текст")
        field.performTextInput("!")
        compose.runOnIdle {
            assertEquals(listOf("abc", "abdc", "новый текст!"), edits)
        }
    }

    @Test
    fun nextEditIsKeptWhileThePreviousValueIsBeingApplied() {
        var value by mutableStateOf("")
        lateinit var state: TextFieldState
        compose.setContent {
            state = rememberTextFieldState(value) { value = it }
            if (value == "lo") {
                SideEffect { state.setTextAndPlaceCursorAtEnd("logs") }
            }
        }

        compose.runOnIdle { state.setTextAndPlaceCursorAtEnd("lo") }
        compose.runOnIdle {
            assertEquals("logs", state.text.toString())
            assertEquals("logs", value)
        }
    }

    @Test
    fun longPasteInScrollableEditorKeepsAllTextEditable() {
        var code by mutableStateOf("")
        compose.setContent {
            CompositionLocalProvider(LocalSettingsState provides SettingsState.Default.toUiState()) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    CodeTextField(
                        modifier = Modifier.width(120.dp),
                        value = code,
                        onValueChange = { code = it },
                        language = CodeLanguage.Kotlin.highlightKey,
                        hint = ""
                    )
                }
            }
        }

        val field = compose.onNode(hasSetTextAction())
        val zeros = "0".repeat(40_960)
        repeat(4) { field.performTextInput(zeros) }
        field.performTextInput("!")
        val expected = "${zeros.repeat(4)}!"
        compose.runOnIdle { assertEquals(expected, code) }

        val middle = expected.length / 2
        field.performTextInputSelection(TextRange(middle - 1, middle + 1))
        field.performTextInput("x")
        compose.runOnIdle { assertEquals(expected.replaceRange(middle - 1, middle + 1, "x"), code) }

        field.performTextReplacement("short")
        field.assertTextEquals("short")
    }

    @Test
    fun changingHighlightLanguageKeepsTheSourceAndSelection() {
        var code by mutableStateOf(CodePreviewParams.Default.code)
        var language by mutableStateOf(CodeLanguage.Kotlin)
        compose.setContent {
            CompositionLocalProvider(LocalSettingsState provides SettingsState.Default.toUiState()) {
                CodeTextField(
                    value = code,
                    onValueChange = { code = it },
                    language = language.highlightKey,
                    hint = ""
                )
            }
        }

        val field = compose.onNode(hasSetTextAction())
        val source = "<svg>\n    <!-- 🌿 -->\n    <rect fill=\"red\"/>\n</svg>"
        field.performTextReplacement(source)
        val start = source.indexOf("red")
        field.performTextInputSelection(TextRange(start, start + "red".length))
        compose.runOnIdle {
            language = CodeLanguage.entries.first { it.highlightKey == "xml" }
        }
        field.assertTextEquals(source)

        field.performTextInput("blue")
        val edited = source.replace("red", "blue")
        field.assertTextEquals(edited)
        compose.runOnIdle { assertEquals(edited, code) }
    }
}