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

package com.t8rin.imagetoolbox.core.filters.presentation.widget

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.roundTo
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.shader.ShaderPreset
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ContentCopy
import com.t8rin.imagetoolbox.core.resources.icons.DragHandle
import com.t8rin.imagetoolbox.core.resources.icons.Extension
import com.t8rin.imagetoolbox.core.resources.icons.Info
import com.t8rin.imagetoolbox.core.resources.icons.KeyboardArrowDown
import com.t8rin.imagetoolbox.core.resources.icons.MoreVert
import com.t8rin.imagetoolbox.core.resources.icons.RemoveCircle
import com.t8rin.imagetoolbox.core.resources.icons.Visibility
import com.t8rin.imagetoolbox.core.resources.icons.VisibilityOff
import com.t8rin.imagetoolbox.core.resources.packedStringResource
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.theme.outlineVariant
import com.t8rin.imagetoolbox.core.ui.theme.takeColorFromScheme
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.HelpDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedDropdownMenu
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.value.ValueDialog
import com.t8rin.imagetoolbox.core.ui.widget.value.ValueText

@Composable
fun <T : Any> FilterItem(
    filter: UiFilter<T>,
    showDragHandle: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    previewOnly: Boolean = false,
    onFilterChange: (value: Any) -> Unit,
    onCreateTemplate: (() -> Unit)?,
    onDuplicate: (() -> Unit)? = null,
    backgroundColor: Color = Color.Unspecified,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    canHide: Boolean = true,
    shaderPresets: List<ShaderPreset> = emptyList(),
    onImportShaderPreset: (suspend (Uri) -> ShaderPreset?)? = null,
    additionalContent: @Composable (() -> Unit)? = null
) {
    var showHelp by rememberSaveable(filter.title) { mutableStateOf(false) }
    HelpDialog(
        title = filter.title,
        description = filter.helpDescription,
        visible = showHelp,
        onDismiss = { showHelp = false }
    )

    var isControlsExpanded by rememberSaveable {
        mutableStateOf(true)
    }

    val controls = filter.schema.parameters?.controls.orEmpty()
    val hasSeedSelector = remember(filter) {
        controls.any { it.isSeed }
    }
    val keepSeedSelector =
        !previewOnly && LocalSettingsState.current.randomizeSeedAfterSave && hasSeedSelector

    val onCreateTemplateSafe = onCreateTemplate?.takeIf { filter.canUseTemplate }

    val isVisible = filter.isVisible

    if (!canHide && !isVisible) {
        SideEffect {
            filter.isVisible = true
        }
    }

    Box(
        modifier = Modifier.then(
            onLongPress?.let {
                Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { it() }
                    )
                }
            } ?: Modifier
        )
    ) {
        Row(
            modifier = modifier
                .container(color = backgroundColor, shape = shape)
                .animateContentSizeNoClip(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (previewOnly) 0.5f else 1f)
                    .then(
                        if (previewOnly) {
                            Modifier
                                .heightIn(max = 120.dp)
                                .fadingEdges(
                                    scrollableState = null,
                                    isVertical = true,
                                    length = 12.dp
                                )
                                .enhancedVerticalScroll(rememberScrollState())
                        } else Modifier
                    )
            ) {
                val hasInlineControls =
                    filter.singleNumber != null || filter.value is Filter.EmptyValue
                var sliderValue by remember(filter) {
                    mutableFloatStateOf(
                        filter.singleNumber ?: 0f
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!previewOnly) {
                        if (canHide) {
                            Box {
                                var showPopup by remember {
                                    mutableStateOf(false)
                                }

                                EnhancedIconButton(
                                    onClick = {
                                        showPopup = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "more"
                                    )
                                }

                                EnhancedDropdownMenu(
                                    expanded = showPopup,
                                    onDismissRequest = { showPopup = false },
                                    shape = ShapeDefaults.large
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .width(IntrinsicSize.Max)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        EnhancedButton(
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                showPopup = false
                                                showHelp = true
                                            },
                                            shape = ShapeDefaults.top,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(stringResource(R.string.help_tips))
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        EnhancedButton(
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                onRemove()
                                                showPopup = false
                                            },
                                            shape = ShapeDefaults.center,
                                            containerColor = MaterialTheme.colorScheme.secondary
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.RemoveCircle,
                                                contentDescription = stringResource(R.string.create_template)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(stringResource(R.string.remove))
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        onDuplicate?.let {
                                            EnhancedButton(
                                                modifier = Modifier.fillMaxWidth(),
                                                onClick = {
                                                    onDuplicate()
                                                    showPopup = false
                                                },
                                                shape = ShapeDefaults.center,
                                                containerColor = takeColorFromScheme {
                                                    secondary.blend(primary)
                                                },
                                                contentColor = takeColorFromScheme {
                                                    onSecondary.blend(onPrimary)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = stringResource(R.string.duplicate)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(stringResource(R.string.duplicate))
                                            }
                                            Spacer(Modifier.height(4.dp))
                                        }
                                        EnhancedButton(
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                filter.isVisible = !isVisible
                                                onFilterChange(filter.value as Any)
                                                showPopup = false
                                            },
                                            shape = onCreateTemplateSafe?.let {
                                                ShapeDefaults.center
                                            } ?: ShapeDefaults.bottom,
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ) {
                                            Icon(
                                                imageVector = if (isVisible) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = stringResource(R.string.remove)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                stringResource(
                                                    if (isVisible) R.string.hide
                                                    else R.string.show
                                                )
                                            )
                                        }
                                        onCreateTemplateSafe?.let {
                                            Spacer(Modifier.height(4.dp))
                                            EnhancedButton(
                                                modifier = Modifier.fillMaxWidth(),
                                                onClick = {
                                                    onCreateTemplateSafe()
                                                    showPopup = false
                                                },
                                                shape = ShapeDefaults.bottom,
                                                containerColor = MaterialTheme.colorScheme.tertiary
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Extension,
                                                    contentDescription = stringResource(R.string.remove)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(stringResource(R.string.create_template))
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            EnhancedIconButton(onClick = { showHelp = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = stringResource(R.string.help_tips)
                                )
                            }
                            EnhancedIconButton(
                                onClick = onRemove
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RemoveCircle,
                                    contentDescription = stringResource(R.string.remove)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = packedStringResource(filter.title),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .alpha(
                                    animateFloatAsState(if (isVisible) 1f else 0.5f).value
                                )
                                .padding(
                                    top = 8.dp,
                                    end = 8.dp,
                                    start = 16.dp,
                                    bottom = 8.dp
                                )
                                .fillMaxWidth(),
                            textDecoration = if (!isVisible) {
                                TextDecoration.LineThrough
                            } else null
                        )
                    }
                    if (!hasInlineControls && !previewOnly) {
                        EnhancedIconButton(
                            onClick = {
                                isControlsExpanded = !isControlsExpanded
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Expand",
                                modifier = Modifier.rotate(
                                    animateFloatAsState(
                                        if (isControlsExpanded) 180f
                                        else 0f
                                    ).value
                                )
                            )
                        }
                    }
                    if (filter.singleNumber != null) {
                        var showValueDialog by remember { mutableStateOf(false) }
                        val initialValue = rememberSaveable { sliderValue }
                        ValueText(
                            value = sliderValue,
                            onClick = { showValueDialog = true },
                            onLongClick = {
                                sliderValue = initialValue
                                onFilterChange(filter.withSingleNumber(initialValue))
                            }
                        )
                        ValueDialog(
                            title = controls.single().title?.let { packedStringResource(it) }
                                ?: packedStringResource(filter.title),
                            valueRange = controls.single().valueRange,
                            valueState = sliderValue.toString(),
                            expanded = showValueDialog && !previewOnly,
                            onDismiss = { showValueDialog = false },
                            onValueUpdate = {
                                sliderValue = it
                                onFilterChange(filter.withSingleNumber(it))
                            },
                            valueTransformation = {
                                it.roundTo(controls.single().roundTo)
                            }
                        )
                    }
                }
                BoxAnimatedVisibility(
                    visible = isControlsExpanded || hasInlineControls || previewOnly,
                    keepContentOnCollapse = keepSeedSelector,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        FilterItemContent(
                            filter = filter,
                            onFilterChange = onFilterChange,
                            shaderPresets = shaderPresets,
                            onImportShaderPreset = onImportShaderPreset,
                            previewOnly = previewOnly
                        )
                        additionalContent?.invoke()
                    }
                }
            }
            if (showDragHandle) {
                Box(
                    modifier = Modifier
                        .height(if (filter.value is Filter.EmptyValue) 32.dp else 64.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant())
                        .padding(start = 20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = stringResource(R.string.drag_handle_width),
                    modifier = Modifier
                        .size(48.dp)
                        .padding(12.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
        }
        if (previewOnly) {
            Surface(
                color = Color.Transparent,
                modifier = modifier.matchParentSize()
            ) {}
        }
    }
}
