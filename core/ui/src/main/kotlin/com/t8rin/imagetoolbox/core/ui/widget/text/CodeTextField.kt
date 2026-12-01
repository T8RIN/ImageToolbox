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

package com.t8rin.imagetoolbox.core.ui.widget.text

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import dev.hossain.highlight.ui.ExperimentalHighlightApi
import dev.hossain.highlight.ui.rememberSyntaxHighlightedEditorValue
import dev.hossain.highlight.ui.rememberTomorrowLightTheme
import dev.hossain.highlight.ui.rememberTomorrowNightTheme

@Suppress("DEPRECATION")
@Composable
fun CodeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    language: String,
    hint: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    textStyle: TextStyle = TextStyle.Default,
    highlightSyntax: Boolean = true,
    isError: Boolean = false,
    supportingText: (@Composable (Boolean) -> Unit)? = null
) {
    RoundedTextField(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        hint = hint,
        shape = ShapeDefaults.large,
        singleLine = false,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = textStyle.copy(
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Start,
            textDirection = TextDirection.Ltr
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Default
        ),
        visualTransformation = if (highlightSyntax) {
            rememberCodeHighlight(value, language)
        } else {
            VisualTransformation.None
        },
        isError = isError,
        supportingText = supportingText
    )
}

@OptIn(ExperimentalHighlightApi::class)
@Suppress("DEPRECATION")
@Composable
private fun rememberCodeHighlight(value: String, language: String): VisualTransformation {
    val highlighted = rememberSyntaxHighlightedEditorValue(
        value = remember(value) { TextFieldValue(value) },
        language = language,
        theme = if (LocalSettingsState.current.isNightMode) {
            rememberTomorrowNightTheme()
        } else rememberTomorrowLightTheme()
    ).annotatedString

    return remember(highlighted) {
        VisualTransformation { text ->
            TransformedText(
                text = highlighted.takeIf { it.text == text.text } ?: text,
                offsetMapping = OffsetMapping.Identity
            )
        }
    }
}