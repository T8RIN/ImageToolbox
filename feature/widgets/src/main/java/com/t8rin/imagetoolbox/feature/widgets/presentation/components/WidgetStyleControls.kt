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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.colors.util.roundToTwoDigits
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Apps
import com.t8rin.imagetoolbox.core.resources.icons.BorderColor
import com.t8rin.imagetoolbox.core.resources.icons.FormatColorFill
import com.t8rin.imagetoolbox.core.resources.icons.FormatShapes
import com.t8rin.imagetoolbox.core.resources.icons.Image
import com.t8rin.imagetoolbox.core.resources.icons.Layers
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Shuffle
import com.t8rin.imagetoolbox.core.resources.icons.TouchApp
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.resources.shapes.CloverShape
import com.t8rin.imagetoolbox.core.ui.theme.toColor
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerBorderColor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.other.ExpandableItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.widgets.domain.model.RandomShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.widgetShapes
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
internal fun WidgetStyleControls(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit
) {
    val isPhoto = config.layout.hasPhoto
    val autoShape = when (config.layout) {
        WidgetLayout.Featured, WidgetLayout.Honeycomb, WidgetLayout.Mosaic,
        WidgetLayout.Zigzag, WidgetLayout.PhotoTools -> true

        WidgetLayout.Grid -> config.columns == 2 && config.rows == 2
        else -> false
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WidgetShapeSelector(
            shape = if (config.shape == -1 && !autoShape) 0 else config.shape,
            title = if (config.layout == WidgetLayout.PhotoTools) R.string.tools else R.string.shape,
            onChange = {
                val reset = autoShape && it == config.shape && it != RandomShape
                onChange(config.copy(shape = if (reset) -1 else it).shuffleShape(it))
            }
        )
        AnimatedVisibility(visible = config.layout == WidgetLayout.PhotoTools) {
            WidgetShapeSelector(
                title = R.string.image,
                shape = config.photoShape,
                onChange = { onChange(config.copy(photoShape = it).shuffleShape(it)) }
            )
        }
        AnimatedVisibility(visible = isPhoto) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoControls(
                    config = config,
                    onChange = onChange
                )
            }
        }
        WidgetStyleGroup(
            title = R.string.appearance,
            icon = Icons.Outlined.Palette,
            initialState = !isPhoto
        ) {
            WidgetColorSelector(
                value = config.background,
                title = R.string.background_color,
                shape = ShapeDefaults.top,
                onChange = { onChange(config.copy(background = it)) }
            )
            AnimatedVisibility(visible = config.layout.hasTools) {
                WidgetColorSelector(
                    value = config.tint,
                    title = R.string.widget_icon_color,
                    icon = Icons.Outlined.Apps,
                    shape = ShapeDefaults.center,
                    onChange = { onChange(config.copy(tint = it)) }
                )
            }
            AnimatedVisibility(visible = config.layout.hasContainer) {
                WidgetColorSelector(
                    value = config.container,
                    title = R.string.widget_container_color,
                    icon = Icons.Outlined.Layers,
                    shape = ShapeDefaults.center,
                    onChange = { onChange(config.copy(container = it)) }
                )
            }
            WidgetSlider(
                visible = isPhoto || config.layout.hasContainer,
                value = config.opacity,
                title = if (config.layout.hasContainer) R.string.widget_container_opacity
                else R.string.opacity,
                range = 0f..1f,
                shape = ShapeDefaults.center,
                onChange = { onChange(config.copy(opacity = it)) }
            )
            WidgetSlider(
                visible = config.layout.hasTools,
                value = config.buttonOpacity,
                title = R.string.widget_button_opacity,
                range = 0f..1f,
                shape = ShapeDefaults.center,
                onChange = { onChange(config.copy(buttonOpacity = it)) }
            )
            WidgetSlider(
                value = config.scale,
                title = R.string.just_size,
                range = 0.5f..1f,
                shape = ShapeDefaults.center,
                onChange = { onChange(config.copy(scale = it)) }
            )
            WidgetSlider(
                value = config.rotation,
                title = R.string.rotation,
                range = -180f..180f,
                suffix = "°",
                shape = ShapeDefaults.center,
                onChange = { onChange(config.copy(rotation = it)) }
            )
            val hasBorder = config.borderWidth > 0f
            EnhancedSliderItem(
                value = config.borderWidth,
                title = stringResource(R.string.border_thickness),
                valueRange = 0f..12f,
                valueSuffix = " dp",
                internalStateTransformation = { it.roundToTwoDigits() },
                shape = if (hasBorder) ShapeDefaults.center else ShapeDefaults.bottom,
                onValueChange = { onChange(config.copy(borderWidth = it.roundToTwoDigits())) }
            )
            AnimatedVisibility(visible = hasBorder) {
                WidgetColorSelector(
                    value = config.borderColor,
                    title = R.string.border_color,
                    icon = Icons.Outlined.BorderColor,
                    shape = ShapeDefaults.bottom,
                    onChange = { onChange(config.copy(borderColor = it)) }
                )
            }
        }
        AnimatedVisibility(visible = isPhoto) {
            PreferenceRowSwitch(
                title = stringResource(R.string.widget_open_photo),
                startIcon = Icons.Outlined.TouchApp,
                checked = config.openPhoto,
                shape = ShapeDefaults.large,
                onClick = { onChange(config.copy(openPhoto = it)) }
            )
        }
    }
}

@Composable
private fun PhotoControls(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit
) {
    WidgetStyleGroup(
        title = R.string.image,
        icon = Icons.Outlined.Image,
        initialState = true
    ) {
        EnhancedButtonGroup(
            items = listOf(stringResource(R.string.fill), stringResource(R.string.fit)),
            selectedIndex = if (config.fit) 1 else 0,
            onIndexChange = { onChange(config.copy(fit = it == 1)) },
            isScrollable = false,
            modifier = Modifier.container(shape = ShapeDefaults.top),
            inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
        WidgetSlider(
            value = config.zoom,
            title = R.string.zoom,
            range = 1f..5f,
            shape = ShapeDefaults.center,
            onChange = { onChange(config.copy(zoom = it)) }
        )
        WidgetSlider(
            value = config.offsetX,
            title = R.string.offset_x,
            range = -1f..1f,
            shape = ShapeDefaults.center,
            onChange = { onChange(config.copy(offsetX = it)) }
        )
        WidgetSlider(
            value = config.offsetY,
            title = R.string.offset_y,
            range = -1f..1f,
            shape = ShapeDefaults.center,
            onChange = { onChange(config.copy(offsetY = it)) }
        )
        WidgetSlider(
            value = config.photoRotation,
            title = R.string.widget_photo_rotation,
            range = -180f..180f,
            suffix = "°",
            shape = ShapeDefaults.bottom,
            onChange = { onChange(config.copy(photoRotation = it)) }
        )
    }
    WidgetStyleGroup(
        title = R.string.filters,
        icon = Icons.Rounded.Tune
    ) {
        WidgetSlider(
            value = config.saturation,
            title = R.string.saturation,
            range = 0f..2f,
            shape = ShapeDefaults.top,
            onChange = { onChange(config.copy(saturation = it)) }
        )
        WidgetSlider(
            value = config.brightness,
            title = R.string.brightness,
            range = -1f..1f,
            shape = ShapeDefaults.center,
            onChange = { onChange(config.copy(brightness = it)) }
        )
        WidgetSlider(
            value = config.contrast,
            title = R.string.contrast,
            range = 0f..2f,
            shape = ShapeDefaults.bottom,
            onChange = { onChange(config.copy(contrast = it)) }
        )
    }
}

@Composable
private fun WidgetStyleGroup(
    @StringRes title: Int,
    icon: ImageVector,
    initialState: Boolean = false,
    content: @Composable () -> Unit
) {
    ExpandableItem(
        visibleContent = {
            TitleItem(
                text = stringResource(title),
                icon = icon,
                modifier = Modifier.padding(start = 8.dp)
            )
        },
        expandableContent = {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ProvideContainerDefaults(
                    color = MaterialTheme.colorScheme.surface,
                    isNested = true,
                    content = content
                )
            }
        },
        initialState = initialState
    )
}

internal fun WidgetConfig.shuffleShape(value: Int) = if (value == RandomShape) {
    copy(shapeSeed = Random.nextInt())
} else this

@Composable
internal fun WidgetShapeSelector(
    shape: Int,
    @StringRes title: Int = R.string.shape,
    onChange: (Int) -> Unit
) {
    val state = rememberLazyGridState(initialFirstVisibleItemIndex = shape.coerceAtLeast(0))

    Column(
        modifier = Modifier.container(
            shape = ShapeDefaults.large,
            resultPadding = 0.dp
        )
    ) {
        TitleItem(
            icon = Icons.Outlined.FormatShapes,
            text = stringResource(title),
            modifier = Modifier.padding(
                start = 16.dp,
                top = 8.dp,
                end = 12.dp
            ),
            endContent = {
                EnhancedIconButton(
                    onClick = { onChange(RandomShape) },
                    containerColor = selectableContainerColor(
                        selected = shape == RandomShape,
                        unselectedColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null
                    )
                }
            }
        )
        LazyHorizontalGrid(
            state = state,
            rows = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .fadingEdges(
                    scrollableState = state,
                    spanCount = 2
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(12.dp),
            flingBehavior = enhancedFlingBehavior()
        ) {
            itemsIndexed(widgetShapes) { index, item ->
                val selected = index == shape
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .container(
                            shape = CloverShape,
                            color = selectableContainerColor(
                                selected = selected,
                                unselectedColor = MaterialTheme.colorScheme.surface
                            ),
                            borderColor = selectableContainerBorderColor(selected),
                            resultPadding = 0.dp
                        )
                        .hapticsClickable { onChange(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .container(
                                borderWidth = 2.dp,
                                borderColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                color = Color.Transparent,
                                shape = item.shape
                            )
                    )
                }
            }
        }
    }
}

@Composable
internal fun WidgetColorSelector(
    value: Int?,
    @StringRes title: Int,
    shape: Shape = ShapeDefaults.large,
    icon: ImageVector = Icons.Rounded.FormatColorFill,
    onChange: (Int?) -> Unit
) {
    ColorRowSelector(
        value = value?.toColor(),
        title = stringResource(title),
        icon = icon,
        onValueChange = { onChange(it.toArgb()) },
        onNullClick = { onChange(null) },
        modifier = Modifier.container(shape = shape)
    )
}

@Composable
internal fun WidgetSlider(
    value: Float,
    @StringRes title: Int,
    range: ClosedFloatingPointRange<Float>,
    shape: Shape = ShapeDefaults.large,
    suffix: String = "%",
    visible: Boolean = true,
    onChange: (Float) -> Unit
) {
    val multiplier = if (suffix == "%") 100f else 1f
    EnhancedSliderItem(
        visible = visible,
        value = (value * multiplier).roundToInt(),
        title = stringResource(title),
        valueRange = range.start * multiplier..range.endInclusive * multiplier,
        valueSuffix = suffix,
        internalStateTransformation = Float::roundToInt,
        shape = shape,
        onValueChange = { onChange(it.roundToInt() / multiplier) }
    )
}