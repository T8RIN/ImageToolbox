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

package com.t8rin.imagetoolbox.feature.assistant.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Add
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.KeyboardArrowDown
import com.t8rin.imagetoolbox.core.resources.icons.Square
import com.t8rin.imagetoolbox.core.resources.icons.StadiaController
import com.t8rin.imagetoolbox.core.ui.theme.DisabledAlpha
import com.t8rin.imagetoolbox.core.ui.theme.surfaceBackground
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.feature.assistant.presentation.screenLogic.AssistantComponent

@Composable
internal fun AssistantComposer(
    component: AssistantComponent,
    input: TextFieldState,
    onSend: () -> Unit,
    onPickImages: () -> Unit,
    onShowModels: () -> Unit,
    showGameButton: Boolean,
    showGame: Boolean,
    onToggleGame: () -> Unit,
    compact: Boolean
) {
    val busy = component.isGenerating
    val inputScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .surfaceBackground(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(
                WindowInsets.navigationBars
                    .union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .union(WindowInsets.ime)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .container(
                shape = ShapeDefaults.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                resultPadding = 0.dp
            )
    ) {
        if (component.selectedUris.isNotEmpty()) {
            AssistantSelection(
                uris = component.selectedUris,
                onRemove = { component.updateSelectedUris(component.selectedUris - it) },
                enabled = !busy,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        BasicTextField(
            state = input,
            inputTransformation = InputTransformation.maxLengthReject(AssistantComponent.MAX_QUERY_LENGTH),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .heightIn(min = 28.dp)
                .fadingEdges(
                    scrollableState = inputScrollState,
                    enabled = compact
                ),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            lineLimits = if (compact) {
                TextFieldLineLimits.SingleLine
            } else {
                TextFieldLineLimits.MultiLine(maxHeightInLines = 3)
            },
            scrollState = inputScrollState,
            enabled = component.enabled && !component.isLoading,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            onKeyboardAction = { onSend() },
            decorator = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (input.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.assistant_prompt_placeholder),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = if (compact) 1 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EnhancedIconButton(
                onClick = onPickImages,
                enabled = component.enabled && !component.isLoading && !busy &&
                        (!component.selectedModel.supportsVision || component.selectedUris.isEmpty())
            ) {
                Icon(Icons.Rounded.Add, stringResource(R.string.add_image))
            }
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(
                visible = showGameButton
            ) {
                EnhancedIconButton(
                    onClick = onToggleGame,
                    containerColor = if (showGame) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Icon(
                        imageVector = if (showGame) {
                            Icons.Rounded.StadiaController
                        } else {
                            Icons.Outlined.StadiaController
                        },
                        contentDescription = null
                    )
                }
            }
            EnhancedButton(
                onClick = onShowModels,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(assistantModelTitle(component.selectedModel))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.models),
                    modifier = Modifier.size(18.dp)
                )
            }
            EnhancedIconButton(
                onClick = { if (busy) component.stop() else onSend() },
                enabled = busy || ((input.text.isNotBlank() || component.selectedUris.isNotEmpty()) &&
                        component.enabled && !component.isLoading),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(DisabledAlpha),
                disabledContainerColor = MaterialTheme.colorScheme.surface.copy(DisabledAlpha)
            ) {
                Icon(
                    imageVector = if (busy) Icons.Rounded.Square else Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(
                        if (busy) R.string.assistant_stop else R.string.assistant_send
                    ),
                    modifier = if (busy) Modifier.size(18.dp) else Modifier.rotate(90f)
                )
            }
        }
    }
}