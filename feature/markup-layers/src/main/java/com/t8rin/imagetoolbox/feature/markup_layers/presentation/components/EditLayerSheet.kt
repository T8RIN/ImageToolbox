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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.t8rin.colors.util.roundToTwoDigits
import com.t8rin.imagetoolbox.core.domain.model.Outline
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.emoji.Emoji
import com.t8rin.imagetoolbox.core.resources.icons.AddPhotoAlt
import com.t8rin.imagetoolbox.core.resources.icons.BackgroundColor
import com.t8rin.imagetoolbox.core.resources.icons.BorderColor
import com.t8rin.imagetoolbox.core.resources.icons.BorderStyle
import com.t8rin.imagetoolbox.core.resources.icons.FormatAlignCenter
import com.t8rin.imagetoolbox.core.resources.icons.FormatAlignJustify
import com.t8rin.imagetoolbox.core.resources.icons.FormatAlignLeft
import com.t8rin.imagetoolbox.core.resources.icons.FormatAlignRight
import com.t8rin.imagetoolbox.core.resources.icons.FormatLineSpacing
import com.t8rin.imagetoolbox.core.resources.icons.Highlighter
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.MiniEditLarge
import com.t8rin.imagetoolbox.core.resources.icons.Percent
import com.t8rin.imagetoolbox.core.resources.icons.Rectangle
import com.t8rin.imagetoolbox.core.resources.icons.SkewMore
import com.t8rin.imagetoolbox.core.resources.icons.StackSticky
import com.t8rin.imagetoolbox.core.resources.shapes.MaterialStarShape
import com.t8rin.imagetoolbox.core.resources.utils.compositeOverSafe
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiFont
import com.t8rin.imagetoolbox.core.ui.theme.inverseByLuma
import com.t8rin.imagetoolbox.core.ui.theme.takeColorFromScheme
import com.t8rin.imagetoolbox.core.ui.theme.toColor
import com.t8rin.imagetoolbox.core.ui.utils.provider.SafeLocalContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.AlphaSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.BlendingModeSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorAndGradientSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.FontSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.ScrollAnchoredColumn
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.other.ExpandableItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.sheets.EmojiSelectionSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextFieldColors
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.drawTextHighlights
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.drawTextLines
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.letterSpacing
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.styledText
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.updateSpanGradients
import com.t8rin.imagetoolbox.feature.markup_layers.domain.DomainTextDecoration
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType.Text.Alignment
import com.t8rin.imagetoolbox.feature.markup_layers.domain.TextGeometricTransform
import com.t8rin.imagetoolbox.feature.markup_layers.domain.replaceText
import com.t8rin.imagetoolbox.feature.markup_layers.domain.spanAtCursor
import com.t8rin.imagetoolbox.feature.markup_layers.domain.styleSelection
import com.t8rin.imagetoolbox.feature.markup_layers.domain.styledRanges
import com.t8rin.imagetoolbox.feature.markup_layers.domain.toggleDecoration
import com.t8rin.imagetoolbox.feature.markup_layers.domain.withSpans
import com.t8rin.imagetoolbox.feature.markup_layers.domain.withTextColor
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.icon
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.titleRes
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.withCoerceToBoundsRecursively
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent
import kotlin.math.roundToInt

@Composable
internal fun EditLayerSheet(
    component: MarkupLayersComponent,
    visible: Boolean,
    onDismiss: (Boolean) -> Unit,
    onUpdateLayer: (UiMarkupLayer, Boolean) -> Unit,
    layer: UiMarkupLayer
) {
    val updateLayerWithHistory: (UiMarkupLayer) -> Unit = {
        onUpdateLayer(it, true)
    }
    val updateLayerContinuously: (UiMarkupLayer) -> Unit = {
        component.beginHistoryTransaction()
        onUpdateLayer(it, false)
    }
    val finishContinuousEdit = component::commitHistoryTransaction
    val textSpacingExpanded = rememberSaveable(layer.id) { mutableStateOf(false) }

    var selection by remember(layer.id, visible) {
        mutableStateOf(TextRange((layer.type as? LayerType.Text)?.text?.length ?: 0))
    }
    val text = layer.type as? LayerType.Text
    var typingStyle by remember(layer.id, visible, selection, text?.text) {
        mutableStateOf<LayerType.Text.Span?>(null)
    }
    val selectedSpans = remember(text, selection, typingStyle) {
        when {
            text == null -> emptyList()
            selection.collapsed -> listOfNotNull(typingStyle ?: text.spanAtCursor(selection.start))
            else -> text.styledRanges()
                .filter { it.start < selection.max && it.end > selection.min }
        }
    }

    fun updateSpan(
        continuous: Boolean = false,
        transform: (LayerType.Text.Span) -> LayerType.Text.Span
    ) {
        if (selection.collapsed) {
            selectedSpans.firstOrNull()?.let { typingStyle = transform(it) }
        } else if (text != null) {
            val updated = layer.copy(type = text.styleSelection(selection, transform))
            if (continuous) updateLayerContinuously(updated) else updateLayerWithHistory(updated)
        }
    }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = {
            if (layer.isGroup) {
                TitleItem(
                    icon = Icons.Outlined.StackSticky,
                    text = stringResource(R.string.edit_layer)
                )
            } else when (val type = layer.type) {
                is LayerType.Picture -> {
                    TitleItem(
                        icon = Icons.Rounded.MiniEditLarge,
                        text = stringResource(R.string.edit_layer)
                    )
                }

                is LayerType.Text -> {
                    val state = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .fadingEdges(state)
                            .enhancedHorizontalScroll(state)
                    ) {
                        DomainTextDecoration.entries.forEach { decoration ->
                            val active = if (selectedSpans.isEmpty()) decoration in type.decorations
                            else selectedSpans.all { decoration in it.decorations }
                            EnhancedIconButton(
                                onClick = {
                                    if (selection.collapsed && selectedSpans.isNotEmpty()) {
                                        updateSpan { it.toggleDecoration(decoration, !active) }
                                    } else {
                                        val updated =
                                            type.toggleDecoration(selection, decoration, !active)
                                        updateLayerWithHistory(layer.copy(type = updated))
                                    }
                                },
                                containerColor = takeColorFromScheme {
                                    if (active) secondaryContainer else surface
                                },
                                contentColor = takeColorFromScheme {
                                    if (active) onSecondaryContainer else onSurface
                                }
                            ) {
                                Icon(
                                    imageVector = decoration.icon,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }

                is LayerType.Shape -> {
                    TitleItem(
                        icon = type.shapeMode.kind.icon,
                        text = stringResource(type.shapeMode.kind.titleRes)
                    )
                }
            }
        },
        confirmButton = {
            EnhancedButton(
                onClick = {
                    onDismiss(false)
                }
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        ScrollAnchoredColumn(
            contentPadding = PaddingValues(16.dp)
        ) {
            if (!layer.isGroup) {
                when (val type = layer.type) {
                    is LayerType.Text -> {
                        val previousSelection = selection
                        val density = LocalDensity.current
                        val fieldStyle = MaterialTheme.typography.bodyLarge
                        val fieldColor = SafeLocalContainerColor
                        val fieldColors = RoundedTextFieldColors(
                            isError = false,
                            containerColor = fieldColor
                        )
                        RoundedTextField(
                            value = type.text,
                            selection = selection,
                            onSelectionChange = { selection = it },
                            styledText = remember(type) { type.styledText(inEditor = true) },
                            textStyle = fieldStyle.copy(
                                letterSpacing = type.letterSpacing(
                                    fontSizePx = with(density) { fieldStyle.fontSize.toPx() },
                                    density = density,
                                    defaultSpacing = fieldStyle.letterSpacing
                                )
                            ),
                            onTextLayout = { it.updateSpanGradients() },
                            drawTextDecoration = { layout ->
                                drawTextHighlights(type, layout)
                                if (!previousSelection.collapsed && layout.layoutInput.text.text == type.text) {
                                    selectedSpans.forEach { span ->
                                        val background = span.highlight?.toColor()
                                            ?.compositeOverSafe(fieldColor)
                                        drawPath(
                                            path = layout.getPathForRange(
                                                maxOf(span.start, previousSelection.min),
                                                minOf(span.end, previousSelection.max)
                                            ),
                                            color = background?.inverseByLuma { 0.35f }
                                                ?: fieldColors.textSelectionColors.backgroundColor
                                        )
                                    }
                                }
                                drawContent()
                                drawTextLines(type, layout, inEditor = true)
                            },
                            onValueChange = {
                                if (it != type.text) {
                                    updateLayerWithHistory(
                                        layer.copy(
                                            type = type.replaceText(
                                                it,
                                                previousSelection,
                                                selection.end,
                                                typingStyle
                                            )
                                        )
                                    )
                                }
                            },
                            hint = { Text(stringResource(R.string.text)) },
                            colors = fieldColors.copy(
                                textSelectionColors = TextSelectionColors(
                                    handleColor = fieldColors.textSelectionColors.handleColor,
                                    backgroundColor = Color.Transparent
                                )
                            ),
                            modifier = Modifier.container(
                                shape = ShapeDefaults.top,
                                color = MaterialTheme.colorScheme.surface,
                                resultPadding = 8.dp
                            ),
                            keyboardOptions = KeyboardOptions(),
                            singleLine = false
                        )
                        AnimatedVisibility(selectedSpans.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val modifier = Modifier.container(
                                    shape = ShapeDefaults.center,
                                    color = MaterialTheme.colorScheme.surface
                                )
                                val setColor: (Color?) -> Unit = { color ->
                                    updateSpan {
                                        it.copy(color = color?.toArgb(), gradientPalette = null)
                                    }
                                }
                                val setHighlight: (Color?) -> Unit = { color ->
                                    updateSpan {
                                        it.copy(highlight = color?.toArgb())
                                    }
                                }
                                ColorAndGradientSelector(
                                    selectionKey = selection,
                                    value = selectedSpans.map { it.color }.distinct().singleOrNull()
                                        ?.toColor(),
                                    gradientPalette = selectedSpans.map { it.gradientPalette }
                                        .distinct().singleOrNull(),
                                    onGradientPaletteChange = { palette ->
                                        updateSpan {
                                            it.copy(color = null, gradientPalette = palette)
                                        }
                                    },
                                    title = stringResource(R.string.text_color),
                                    onValueChange = setColor,
                                    onNullClick = { setColor(null) },
                                    shape = ShapeDefaults.center,
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                                ColorRowSelector(
                                    modifier = modifier,
                                    value = selectedSpans.map { it.highlight }.distinct()
                                        .singleOrNull()?.toColor(),
                                    title = stringResource(R.string.highlight_color),
                                    icon = Icons.Outlined.Highlighter,
                                    onValueChange = setHighlight,
                                    onNullClick = { setHighlight(null) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        EnhancedButtonGroup(
                            modifier = Modifier
                                .container(
                                    shape = ShapeDefaults.bottom,
                                    color = MaterialTheme.colorScheme.surface
                                ),
                            title = stringResource(id = R.string.alignment),
                            entries = Alignment.entries,
                            value = type.alignment,
                            onValueChange = {
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(alignment = it)
                                    )
                                )
                            },
                            itemContent = {
                                Icon(
                                    imageVector = when (it) {
                                        Alignment.Start -> Icons.Rounded.FormatAlignLeft
                                        Alignment.Center -> Icons.Rounded.FormatAlignCenter
                                        Alignment.End -> Icons.Rounded.FormatAlignRight
                                        Alignment.Justify -> Icons.Rounded.FormatAlignJustify
                                    },
                                    contentDescription = null
                                )
                            },
                            activeButtonColor = MaterialTheme.colorScheme.secondaryContainer,
                            inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            isScrollable = false
                        )
                        Spacer(Modifier.height(8.dp))
                        val selected = selectedSpans.firstOrNull()
                        FontSelector(
                            value = (if (selected == null) type.font else selected.font).toUiFont(),
                            onValueChange = { font ->
                                if (selected != null) {
                                    updateSpan { it.copy(font = font.type) }
                                } else {
                                    val updated = type.copy(font = font.type).withSpans(
                                        type.spans.map { it.copy(font = font.type) }
                                    )
                                    updateLayerWithHistory(layer.copy(type = updated))
                                }
                            },
                            shape = ShapeDefaults.top,
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        EnhancedSliderItem(
                            value = selected?.size ?: type.size,
                            title = stringResource(R.string.font_scale),
                            internalStateTransformation = {
                                it.roundToTwoDigits()
                            },
                            onValueChange = { size ->
                                if (selected != null) {
                                    updateSpan(continuous = true) { span ->
                                        span.copy(size = size.takeUnless { it == type.size })
                                    }
                                } else {
                                    updateLayerContinuously(
                                        layer.copy(
                                            type = type.withFontSize(
                                                size,
                                                layer.state
                                            )
                                        )
                                    )
                                }
                            },
                            onValueChangeFinished = { _ -> finishContinuousEdit() },
                            valueRange = LayerType.Text.FontScaleRange,
                            shape = ShapeDefaults.center,
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        TextSpacingControls(
                            type = type,
                            expandedState = textSpacingExpanded,
                            letterSpacing = selected?.letterSpacing ?: type.letterSpacing,
                            onLetterSpacingChange = { value ->
                                if (selected != null) {
                                    updateSpan(continuous = true) { span ->
                                        span.copy(letterSpacing = value.takeUnless { it == type.letterSpacing })
                                    }
                                } else {
                                    val updated = type.copy(letterSpacing = value).withSpans(
                                        type.spans.map { it.copy(letterSpacing = null) }
                                    )
                                    updateLayerContinuously(layer.copy(type = updated))
                                }
                            },
                            onValueChange = { updateLayerContinuously(layer.copy(type = it)) },
                            onValueChangeFinished = { finishContinuousEdit() }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ColorAndGradientSelector(
                            selectionKey = layer.id,
                            gradientPalette = type.backgroundGradientPalette,
                            onGradientPaletteChange = {
                                updateLayerWithHistory(
                                    layer.copy(type = type.copy(backgroundGradientPalette = it))
                                )
                            },
                            gradientGeometry = type.backgroundGradientGeometry,
                            onGradientGeometryChange = {
                                updateLayerWithHistory(
                                    layer.copy(type = type.copy(backgroundGradientGeometry = it))
                                )
                            },
                            value = type.backgroundColor.toColor(),
                            onValueChange = {
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            backgroundColor = it.toArgb(),
                                            backgroundGradientPalette = null
                                        )
                                    )
                                )
                            },
                            title = stringResource(R.string.background_color),
                            icon = Icons.Outlined.BackgroundColor,
                            shape = ShapeDefaults.center,
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (selected == null) {
                            ColorAndGradientSelector(
                                selectionKey = layer.id,
                                value = type.color.toColor(),
                                gradientPalette = type.gradientPalette,
                                onValueChange = {
                                    updateLayerWithHistory(layer.copy(type = type.withTextColor(it.toArgb())))
                                },
                                title = stringResource(R.string.text_color),
                                onGradientPaletteChange = {
                                    val updated =
                                        type.withTextColor(type.color).copy(gradientPalette = it)
                                    updateLayerWithHistory(layer.copy(type = updated))
                                },
                                shape = ShapeDefaults.center,
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        var haveTextGeometry by remember {
                            mutableStateOf(type.geometricTransform != null)
                        }
                        LaunchedEffect(haveTextGeometry, type.geometricTransform) {
                            val desiredGeometricTransform = if (haveTextGeometry) {
                                type.geometricTransform ?: TextGeometricTransform()
                            } else null

                            if (type.geometricTransform != desiredGeometricTransform) {
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            geometricTransform = desiredGeometricTransform
                                        )
                                    )
                                )
                            }
                        }

                        PreferenceRowSwitch(
                            title = stringResource(R.string.text_geometry),
                            subtitle = stringResource(R.string.text_geometry_sub),
                            shape = ShapeDefaults.center,
                            containerColor = MaterialTheme.colorScheme.surface,
                            startIcon = Icons.Outlined.SkewMore,
                            checked = haveTextGeometry,
                            onClick = {
                                haveTextGeometry = it
                            },
                            additionalContent = {
                                AnimatedVisibility(
                                    visible = type.geometricTransform != null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 16.dp)
                                    ) {
                                        EnhancedSliderItem(
                                            value = type.geometricTransform?.scaleX ?: 1f,
                                            title = stringResource(R.string.scale_x),
                                            internalStateTransformation = {
                                                it.roundToTwoDigits()
                                            },
                                            onValueChange = {
                                                updateLayerContinuously(
                                                    layer.copy(
                                                        type = type.copy(
                                                            geometricTransform = type.geometricTransform?.copy(
                                                                scaleX = it
                                                            )
                                                        )
                                                    )
                                                )
                                            },
                                            onValueChangeFinished = { _ -> finishContinuousEdit() },
                                            valueRange = 0.25f..3f,
                                            shape = ShapeDefaults.top,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        EnhancedSliderItem(
                                            value = type.geometricTransform?.skewX ?: 0f,
                                            title = stringResource(R.string.skew_x),
                                            internalStateTransformation = {
                                                it.roundToTwoDigits()
                                            },
                                            onValueChange = {
                                                updateLayerContinuously(
                                                    layer.copy(
                                                        type = type.copy(
                                                            geometricTransform = type.geometricTransform?.copy(
                                                                skewX = it
                                                            )
                                                        )
                                                    )
                                                )
                                            },
                                            onValueChangeFinished = { _ -> finishContinuousEdit() },
                                            valueRange = -1.5f..1.5f,
                                            shape = ShapeDefaults.bottom,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        DropShadowSection(
                            shadow = type.shadow,
                            onShadowChange = { shadow ->
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            shadow = shadow
                                        )
                                    )
                                )
                            },
                            onShadowChangeContinuously = { shadow ->
                                updateLayerContinuously(
                                    layer.copy(
                                        type = type.copy(
                                            shadow = shadow
                                        )
                                    )
                                )
                            },
                            onContinuousEditFinished = finishContinuousEdit,
                            shape = ShapeDefaults.center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        var haveOutline by remember {
                            mutableStateOf(type.outline != null)
                        }
                        LaunchedEffect(haveOutline, type.outline, type.color) {
                            val desiredOutline = if (haveOutline) {
                                type.outline ?: Outline(
                                    color = type.color.toColor()
                                        .inverseByLuma()
                                        .toArgb(),
                                    width = 4f
                                )
                            } else null

                            if (type.outline != desiredOutline) {
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            outline = desiredOutline
                                        )
                                    )
                                )
                            }
                        }

                        PreferenceRowSwitch(
                            title = stringResource(R.string.add_outline),
                            subtitle = stringResource(R.string.add_outline_sub),
                            shape = ShapeDefaults.bottom,
                            containerColor = MaterialTheme.colorScheme.surface,
                            startIcon = Icons.Rounded.BorderStyle,
                            checked = haveOutline,
                            onClick = {
                                haveOutline = it
                            },
                            additionalContent = {
                                AnimatedVisibility(
                                    visible = type.outline != null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 16.dp)
                                    ) {
                                        ColorAndGradientSelector(
                                            selectionKey = layer.id,
                                            gradientPalette = type.outlineGradientPalette,
                                            onGradientPaletteChange = {
                                                updateLayerWithHistory(
                                                    layer.copy(
                                                        type = type.copy(
                                                            outlineGradientPalette = it
                                                        )
                                                    )
                                                )
                                            },
                                            value = type.outline?.color?.toColor()
                                                ?: Color.Transparent,
                                            onValueChange = {
                                                updateLayerWithHistory(
                                                    layer.copy(
                                                        type = type.copy(
                                                            outline = type.outline?.copy(
                                                                color = it.toArgb()
                                                            ),
                                                            outlineGradientPalette = null
                                                        )
                                                    )
                                                )
                                            },
                                            title = stringResource(R.string.outline_color),
                                            shape = ShapeDefaults.top,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            icon = Icons.Outlined.BorderColor
                                        )
                                        EnhancedSliderItem(
                                            value = type.outline?.width ?: 0.2f,
                                            title = stringResource(R.string.outline_size),
                                            internalStateTransformation = {
                                                it.roundToTwoDigits()
                                            },
                                            onValueChange = {
                                                updateLayerContinuously(
                                                    layer.copy(
                                                        type = type.copy(
                                                            outline = type.outline?.copy(
                                                                width = it
                                                            )
                                                        )
                                                    )
                                                )
                                            },
                                            onValueChangeFinished = { _ -> finishContinuousEdit() },
                                            valueRange = 0.01f..10f,
                                            shape = ShapeDefaults.bottom,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    }
                                }
                            }
                        )
                    }

                    is LayerType.Shape -> {
                        ShapeLayerParamsSelector(
                            layer = layer,
                            type = type,
                            onUpdateLayer = updateLayerWithHistory,
                            onUpdateLayerContinuously = updateLayerContinuously,
                            onContinuousEditFinished = finishContinuousEdit
                        )
                    }

                    is LayerType.Picture.Image -> {
                        ImageLayerControls(
                            component = component,
                            layer = layer,
                            onImageChange = {
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            imageData = it,
                                            originalImageData = null
                                        )
                                    )
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        DropShadowSection(
                            shadow = type.shadow,
                            onShadowChange = { shadow ->
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            shadow = shadow
                                        )
                                    )
                                )
                            },
                            onShadowChangeContinuously = { shadow ->
                                updateLayerContinuously(
                                    layer.copy(
                                        type = type.copy(
                                            shadow = shadow
                                        )
                                    )
                                )
                            },
                            onContinuousEditFinished = finishContinuousEdit
                        )
                    }

                    is LayerType.Picture.Sticker -> {
                        var showEmojiPicker by rememberSaveable {
                            mutableStateOf(false)
                        }

                        PreferenceItemOverload(
                            title = stringResource(R.string.change_sticker),
                            subtitle = null,
                            onClick = {
                                showEmojiPicker = true
                            },
                            startIcon = {
                                Picture(
                                    model = type.imageData,
                                    contentPadding = PaddingValues(8.dp),
                                    shape = MaterialStarShape,
                                    modifier = Modifier.size(48.dp),
                                    error = {
                                        Icon(
                                            imageVector = Icons.Outlined.AddPhotoAlt,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(MaterialStarShape)
                                                .background(
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(
                                                        0.5f
                                                    )
                                                )
                                                .padding(8.dp)
                                        )
                                    }
                                )
                            },
                            endIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.MiniEdit,
                                    contentDescription = stringResource(R.string.edit)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = ShapeDefaults.large,
                            containerColor = MaterialTheme.colorScheme.surface,
                            drawStartIconContainer = false
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        DropShadowSection(
                            shadow = type.shadow,
                            onShadowChange = { shadow ->
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            shadow = shadow
                                        )
                                    )
                                )
                            },
                            onShadowChangeContinuously = { shadow ->
                                updateLayerContinuously(
                                    layer.copy(
                                        type = type.copy(
                                            shadow = shadow
                                        )
                                    )
                                )
                            },
                            onContinuousEditFinished = finishContinuousEdit
                        )

                        EmojiSelectionSheet(
                            selectedEmojiIndex = null,
                            onEmojiPicked = {
                                updateLayerWithHistory(
                                    layer.copy(
                                        type = type.copy(
                                            imageData = Emoji.allIcons[it]
                                        )
                                    )
                                )
                                showEmojiPicker = false
                            },
                            visible = showEmojiPicker,
                            onDismiss = {
                                showEmojiPicker = false
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            PreferenceRowSwitch(
                title = stringResource(R.string.coerce_points_to_image_bounds),
                subtitle = stringResource(R.string.coerce_points_to_image_bounds_sub),
                startIcon = Icons.Outlined.Rectangle,
                checked = layer.state.coerceToBounds,
                onClick = {
                    updateLayerWithHistory(
                        layer.withCoerceToBoundsRecursively(it)
                    )
                },
                shape = ShapeDefaults.top,
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface
            )
            Spacer(modifier = Modifier.height(4.dp))
            AlphaSelector(
                value = layer.state.alpha,
                onValueChange = {
                    component.beginHistoryTransaction()
                    component.updateLayerState(
                        layer = layer,
                        commitToHistory = false
                    ) {
                        alpha = it
                    }
                },
                onValueChangeFinished = { _ ->
                    finishContinuousEdit()
                },
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.layer_alpha),
                color = MaterialTheme.colorScheme.surface,
                shape = if (layer.isGroup) ShapeDefaults.bottom else ShapeDefaults.center
            )
            if (!layer.isGroup) {
                Spacer(modifier = Modifier.height(4.dp))
                BlendingModeSelector(
                    value = layer.blendingMode,
                    onValueChange = {
                        updateLayerWithHistory(
                            layer.copy(blendingMode = it)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = if (layer.type is LayerType.Shape) {
                        ShapeDefaults.bottom
                    } else {
                        ShapeDefaults.center
                    }
                )
                if (layer.type !is LayerType.Shape) {
                    Spacer(modifier = Modifier.height(4.dp))
                    EnhancedSliderItem(
                        value = layer.cornerRadiusPercent,
                        title = stringResource(R.string.corners_size),
                        icon = Icons.Rounded.Percent,
                        internalStateTransformation = {
                            it.roundToInt()
                        },
                        onValueChange = {
                            updateLayerContinuously(
                                layer.copy(
                                    cornerRadiusPercent = it.roundToInt().coerceIn(0, 50)
                                )
                            )
                        },
                        onValueChangeFinished = { _ -> finishContinuousEdit() },
                        valueRange = 0f..50f,
                        steps = 49,
                        shape = ShapeDefaults.bottom,
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }
    }
}

@Composable
private fun TextSpacingControls(
    type: LayerType.Text,
    expandedState: MutableState<Boolean>,
    letterSpacing: Float,
    onLetterSpacingChange: (Float) -> Unit,
    onValueChange: (LayerType.Text) -> Unit,
    onValueChangeFinished: (Float) -> Unit
) {
    ExpandableItem(
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeDefaults.center,
        color = MaterialTheme.colorScheme.surface,
        expandedState = expandedState,
        visibleContent = {
            TitleItem(
                text = stringResource(R.string.text_spacing),
                icon = Icons.Rounded.FormatLineSpacing,
                modifier = Modifier.padding(8.dp)
            )
        },
        expandableContent = {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                EnhancedSliderItem(
                    value = type.lineSpacing * 100f,
                    title = stringResource(R.string.line_spacing),
                    valueRange = 50f..300f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onValueChange(type.copy(lineSpacing = it.roundToInt() / 100f)) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.top,
                    containerColor = containerColor
                )
                EnhancedSliderItem(
                    value = type.wordSpacing * 100f,
                    title = stringResource(R.string.word_spacing),
                    valueRange = 50f..300f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onValueChange(type.copy(wordSpacing = it.roundToInt() / 100f)) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.center,
                    containerColor = containerColor
                )
                EnhancedSliderItem(
                    value = letterSpacing * 100f,
                    title = stringResource(R.string.letter_spacing),
                    valueRange = -10f..50f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onLetterSpacingChange(it.roundToInt() / 100f) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.center,
                    containerColor = containerColor
                )
                EnhancedSliderItem(
                    value = type.textPadding * 100f,
                    title = stringResource(R.string.text_padding),
                    valueRange = 0f..100f,
                    valueSuffix = "%",
                    internalStateTransformation = { it.roundToInt() },
                    onValueChange = { onValueChange(type.copy(textPadding = it.roundToInt() / 100f)) },
                    onValueChangeFinished = onValueChangeFinished,
                    shape = ShapeDefaults.bottom,
                    containerColor = containerColor
                )
            }
        }
    )
}
