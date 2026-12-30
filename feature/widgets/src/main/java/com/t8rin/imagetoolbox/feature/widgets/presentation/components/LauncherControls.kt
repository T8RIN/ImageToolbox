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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.center
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Apps
import com.t8rin.imagetoolbox.core.resources.icons.DashboardCustomize
import com.t8rin.imagetoolbox.core.resources.icons.RestartAlt
import com.t8rin.imagetoolbox.core.resources.icons.TableRows
import com.t8rin.imagetoolbox.core.resources.icons.ViewColumn
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberPrevious
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.widgets.domain.model.RandomShape
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetTool
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.layoutVariants
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.toolLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.toolShapeSelection
import kotlin.math.roundToInt

@Composable
internal fun LauncherControls(
    config: WidgetConfig,
    canChangeLayout: Boolean,
    onChange: (WidgetConfig) -> Unit,
    selectedTool: Int?,
    onSelectTool: (Int?) -> Unit
) {
    val screens = remember { Screen.entries.associateBy { it.id } }
    val single = config.layout == WidgetLayout.Single

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedVisibility(visible = canChangeLayout) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val hasVariants = config.toolLayout != null
                DataSelector(
                    value = config.layout,
                    entries = remember { launcherLayouts.keys.toList() },
                    onValueChange = { onChange(config.copy(layout = it)) },
                    title = stringResource(R.string.layout),
                    titleIcon = Icons.Outlined.DashboardCustomize,
                    itemContentText = { stringResource(launcherLayouts.getValue(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = if (hasVariants) ShapeDefaults.top else ShapeDefaults.large,
                    spanCount = 1
                )
                AnimatedVisibility(visible = hasVariants) {
                    val last = rememberPrevious(config) { _, value -> value.toolLayout != null }
                    val current = if (hasVariants) config else last
                    if (current != null) {
                        AnimatedContent(
                            targetState = current,
                            contentKey = { it.layout },
                            transitionSpec = { fadeIn() togetherWith fadeOut() using null }
                        ) {
                            LauncherLayoutSelector(
                                config = it,
                                onChange = onChange
                            )
                        }
                    }
                }
            }
        }
        LauncherToolSelector(
            config = config,
            screens = screens,
            onChange = { onChange(config.copy(tools = it)) },
            onSelectTool = onSelectTool
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AnimatedVisibility(
                visible = config.layout == WidgetLayout.Grid
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EnhancedSliderItem(
                        value = config.columns,
                        title = stringResource(R.string.columns),
                        icon = Icons.Outlined.ViewColumn,
                        valueRange = 1f..6f,
                        steps = 4,
                        internalStateTransformation = Float::roundToInt,
                        onValueChange = { onChange(config.copy(columns = it.roundToInt())) },
                        shape = ShapeDefaults.top
                    )
                    EnhancedSliderItem(
                        value = config.rows,
                        title = stringResource(R.string.rows),
                        icon = Icons.Outlined.TableRows,
                        valueRange = 1f..6f,
                        steps = 4,
                        internalStateTransformation = Float::roundToInt,
                        onValueChange = { onChange(config.copy(rows = it.roundToInt())) },
                        shape = ShapeDefaults.center
                    )
                }
            }
            WidgetSlider(
                visible = !single,
                value = config.spacing,
                title = R.string.spacing,
                range = 0f..2f,
                shape = if (config.layout == WidgetLayout.Grid) ShapeDefaults.center else ShapeDefaults.top,
                onChange = { onChange(config.copy(spacing = it)) }
            )
            WidgetSlider(
                value = config.iconScale,
                title = R.string.widget_icon_size,
                range = 0.5f..1.5f,
                shape = if (single) ShapeDefaults.large else ShapeDefaults.bottom,
                onChange = { onChange(config.copy(iconScale = it)) }
            )
        }
    }

    val lastTool = rememberPrevious(selectedTool) { _, index -> index != null }
    val index = selectedTool ?: lastTool ?: return
    val tool = config.tools.getOrNull(index) ?: return
    val screen = screens[tool.id] ?: return

    fun updateTool(value: WidgetTool, shuffle: Boolean = false) {
        val tools = config.tools.toMutableList().apply { this[index] = value }
        val updated = config.copy(tools = tools)
        onChange(if (shuffle) updated.shuffleShape(RandomShape) else updated)
    }

    EnhancedModalBottomSheet(
        visible = selectedTool != null,
        onDismiss = { if (!it) onSelectTool(null) },
        title = {
            TitleItem(
                icon = screen.icon,
                text = stringResource(screen.title)
            )
        },
        confirmButton = {
            EnhancedIconButton(
                onClick = { updateTool(WidgetTool(tool.id)) },
                containerColor = MaterialTheme.colorScheme.errorContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null
                )
            }
            EnhancedButton(
                onClick = { onSelectTool(null) },
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .verticalScroll(
                    state = rememberScrollState(),
                    flingBehavior = enhancedFlingBehavior()
                )
                .padding(12.dp)
        ) {
            WidgetShapeSelector(
                shape = config.toolShapeSelection(index),
                onChange = {
                    val reset = it != RandomShape && it == tool.shape
                    updateTool(
                        value = tool.copy(shape = if (reset) null else it),
                        shuffle = it == RandomShape
                    )
                }
            )
            WidgetColorSelector(
                value = tool.background,
                title = R.string.background_color,
                shape = ShapeDefaults.top,
                onChange = { updateTool(tool.copy(background = it)) }
            )
            WidgetColorSelector(
                value = tool.tint,
                title = R.string.widget_icon_color,
                icon = Icons.Outlined.Apps,
                shape = ShapeDefaults.center,
                onChange = { updateTool(tool.copy(tint = it)) }
            )
            WidgetSlider(
                value = tool.iconScale,
                title = R.string.widget_icon_size,
                range = 0.5f..1.5f,
                shape = ShapeDefaults.bottom,
                onChange = { updateTool(tool.copy(iconScale = it)) }
            )
        }
    }
}

@Composable
private fun LauncherLayoutSelector(
    config: WidgetConfig,
    onChange: (WidgetConfig) -> Unit
) {
    val entries = remember(config) { config.layoutVariants }
    EnhancedButtonGroup(
        itemCount = entries.size,
        selectedIndices = setOf(entries.indexOf(config)),
        onIndexChange = { onChange(entries[it]) },
        modifier = Modifier.container(
            shape = ShapeDefaults.bottom,
            resultPadding = 0.dp
        ),
        isScrollable = false,
        outerCornerSize = CornerSize(8.dp),
        buttonContentPadding = PaddingValues(vertical = 8.dp),
        contentPadding = PaddingValues(8.dp),
        itemContent = { index ->
            val item = entries[index]
            val layout = requireNotNull(item.toolLayout)
            val oval = item.layout == WidgetLayout.Oval
            val color = LocalContentColor.current
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier.height(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(
                                width = if (oval) 40.dp else 32.dp,
                                height = if (oval) 20.dp else 32.dp
                            )
                            .rotate(layout.angle)
                            .background(
                                color = color.copy(alpha = 0.2f),
                                shape = layout.shape
                            )
                    ) {
                        layout.positions(0f).forEachIndexed { position, point ->
                            if (position != layout.more) {
                                drawCircle(
                                    color = color,
                                    radius = size.width * layout.diameter / 2,
                                    center = size.center + point * size.width
                                )
                            }
                        }
                    }
                }
                Text(
                    text = layout.capacity.toString(),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    )
}

private val launcherLayouts = mapOf(
    WidgetLayout.Flower to R.string.widget_flower,
    WidgetLayout.Triangle to R.string.triangle,
    WidgetLayout.Star to R.string.star,
    WidgetLayout.Oval to R.string.oval,
    WidgetLayout.Polygon to R.string.polygon,
    WidgetLayout.Capsule to R.string.widget_capsule,
    WidgetLayout.Featured to R.string.widget_featured,
    WidgetLayout.Grid to R.string.widget_grid,
    WidgetLayout.Single to R.string.widget_single_tool,
    WidgetLayout.Honeycomb to R.string.texture_honeycomb,
    WidgetLayout.Mosaic to R.string.app_icon_mosaic,
    WidgetLayout.Arc to R.string.arc,
    WidgetLayout.Line to R.string.line,
    WidgetLayout.Zigzag to R.string.zigzag
)