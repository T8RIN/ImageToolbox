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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.LayersSearchOutline
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.SearchOff
import com.t8rin.imagetoolbox.core.resources.icons.ServiceToolbox
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.matchesSearchQuery
import com.t8rin.imagetoolbox.core.ui.widget.controls.consumeReorderGestures
import com.t8rin.imagetoolbox.core.ui.widget.controls.rememberReorderScroll
import com.t8rin.imagetoolbox.core.ui.widget.controls.rememberReorderableRowState
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedCheckbox
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedRadioButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.longPress
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetTool
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.WidgetColors
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.toolBackground
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.toolTint
import sh.calvin.reorderable.ReorderableItem

@Composable
internal fun LauncherToolSelector(
    config: WidgetConfig,
    screens: Map<Int, Screen>,
    onChange: (List<WidgetTool>) -> Unit,
    onSelectTool: (Int) -> Unit
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val single = config.layout == WidgetLayout.Single
    val first = if (single) config.tools.firstOrNull()?.let { screens[it.id] } else null

    PreferenceItem(
        title = first?.let { stringResource(it.title) }
            ?: "${stringResource(R.string.tools)} (${config.tools.size})",
        startIcon = first?.icon ?: Icons.Outlined.ServiceToolbox,
        endIcon = Icons.Rounded.MiniEdit,
        onClick = { showPicker = true },
        modifier = Modifier.fillMaxWidth(),
        shape = ShapeDefaults.large,
        bottomContent = {
            AnimatedVisibility(visible = !single) {
                LauncherToolOrder(
                    config = config,
                    screens = screens,
                    onChange = onChange,
                    onSelectTool = onSelectTool
                )
            }
        }
    )

    LauncherToolPicker(
        visible = showPicker,
        onDismiss = { showPicker = false },
        tools = config.tools,
        screens = screens,
        single = single,
        onChange = onChange
    )
}

@Composable
private fun LauncherToolOrder(
    config: WidgetConfig,
    screens: Map<Int, Screen>,
    onChange: (List<WidgetTool>) -> Unit,
    onSelectTool: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val reorderScroll = rememberReorderScroll(listState)
    val order = remember(config.tools) { mutableStateOf(config.tools) }
    val items by order
    val state = rememberReorderableRowState(
        listState = listState,
        reorderScroll = reorderScroll,
        order = order,
        key = WidgetTool::id
    )

    val finishReorder by rememberUpdatedState { id: Int ->
        if (!reorderScroll.finish(id)) {
            order.value = config.tools
        } else if (items != config.tools) {
            onChange(items)
        }
    }

    val colors = WidgetColors(LocalContext.current)
    val preview = config.copy(tools = items)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .consumeReorderGestures(state)
    ) {
        val density = LocalDensity.current
        val spacing = 8.dp
        val padding = 12.dp
        val count = items.size.coerceAtLeast(1)
        val available = with(density) {
            constraints.maxWidth - 2 * padding.roundToPx() - (count - 1) * spacing.roundToPx()
        }
        val width = maxOf(with(density) { 48.dp.roundToPx() }, available / count)
        val remainder = (available - width * count).coerceAtLeast(0)

        LazyRow(
            state = listState,
            userScrollEnabled = !state.isAnyItemDragging,
            modifier = Modifier
                .fillMaxWidth()
                .fadingEdges(listState),
            contentPadding = PaddingValues(
                start = padding,
                top = 4.dp,
                end = padding,
                bottom = 8.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            flingBehavior = enhancedFlingBehavior()
        ) {
            itemsIndexed(
                items = items,
                key = { _, tool -> tool.id }
            ) { index, tool ->
                val icon = screens[tool.id]?.icon ?: return@itemsIndexed
                val itemWidth = with(density) {
                    (width + if (index < remainder) 1 else 0).toDp()
                }
                ReorderableItem(
                    state = state,
                    key = tool.id
                ) { isDragging ->
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = preview.toolTint(
                            index = index,
                            colors = colors
                        ),
                        modifier = Modifier
                            .size(
                                width = itemWidth,
                                height = 48.dp
                            )
                            .draggableHandle(
                                enabled = items.size > 1,
                                dragGestureDetector = reorderScroll.detector(tool.id),
                                onDragStarted = { haptics.longPress() },
                                onDragStopped = { finishReorder(tool.id) }
                            )
                            .scale(animateFloatAsState(if (isDragging) 1.05f else 1f).value)
                            .container(
                                shape = ShapeDefaults.circle,
                                color = preview.toolBackground(
                                    index = index,
                                    colors = colors
                                ),
                                resultPadding = 0.dp
                            )
                            .hapticsClickable { onSelectTool(index) }
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherToolPicker(
    visible: Boolean,
    onDismiss: () -> Unit,
    tools: List<WidgetTool>,
    screens: Map<Int, Screen>,
    single: Boolean,
    onChange: (List<WidgetTool>) -> Unit
) {
    var isSearching by rememberSaveable(visible) { mutableStateOf(false) }
    var query by rememberSaveable(isSearching) { mutableStateOf("") }

    fun closeSearch() {
        query = ""
        isSearching = false
    }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = { if (!it) onDismiss() },
        confirmButton = {},
        enableBottomContentWeight = false,
        title = {
            AnimatedContent(
                targetState = isSearching,
                modifier = Modifier.imePadding()
            ) { searching ->
                if (searching) {
                    BackHandler(onBack = ::closeSearch)
                    ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
                        RoundedTextField(
                            maxLines = 1,
                            hint = { Text(stringResource(R.string.search_here)) },
                            keyboardOptions = KeyboardOptions.Default.copy(
                                imeAction = ImeAction.Search,
                                autoCorrectEnabled = null
                            ),
                            value = query,
                            onValueChange = { query = it },
                            startIcon = {
                                EnhancedIconButton(
                                    onClick = ::closeSearch,
                                    modifier = Modifier.padding(start = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowBack,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            endIcon = {
                                AnimatedVisibility(
                                    visible = query.isNotEmpty(),
                                    enter = fadeIn() + scaleIn(),
                                    exit = fadeOut() + scaleOut()
                                ) {
                                    EnhancedIconButton(
                                        onClick = { query = "" },
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            },
                            shape = ShapeDefaults.circle
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TitleItem(
                            text = stringResource(R.string.tools),
                            icon = Icons.Outlined.ServiceToolbox
                        )
                        Spacer(Modifier.weight(1f))
                        EnhancedIconButton(
                            onClick = { isSearching = true },
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LayersSearchOutline,
                                contentDescription = null
                            )
                        }
                        EnhancedButton(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            onClick = onDismiss
                        ) {
                            AutoSizeText(stringResource(R.string.close))
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }
        }
    ) {
        val settings = LocalSettingsState.current
        val catalog = remember(settings.favoriteScreenList, settings.screenList) {
            val ids = tools.map { it.id } + settings.favoriteScreenList + settings.screenList
            (ids.mapNotNull(screens::get) + Screen.entries).distinctBy { it.id }
        }
        val results = remember(catalog, query) {
            if (query.isBlank()) catalog else catalog.filter { it.matchesSearchQuery(query) }
        }

        AnimatedContent(targetState = results.isNotEmpty()) { hasResults ->
            if (hasResults) {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    flingBehavior = enhancedFlingBehavior()
                ) {
                    itemsIndexed(
                        items = results,
                        key = { _, screen -> screen.id }
                    ) { index, screen ->
                        val selected = tools.find { it.id == screen.id }
                        val checked = if (single) screen.id == tools.firstOrNull()?.id
                        else selected != null

                        PreferenceItemOverload(
                            modifier = Modifier.fillMaxWidth(),
                            title = stringResource(screen.title),
                            subtitle = stringResource(screen.subtitle),
                            startIcon = {
                                screen.icon?.let {
                                    Icon(
                                        imageVector = it,
                                        contentDescription = null
                                    )
                                }
                            },
                            endIcon = {
                                if (single) {
                                    EnhancedRadioButton(
                                        selected = checked,
                                        onClick = null
                                    )
                                } else {
                                    EnhancedCheckbox(
                                        checked = checked,
                                        onCheckedChange = null
                                    )
                                }
                            },
                            shape = ShapeDefaults.byIndex(
                                index = index,
                                size = results.size
                            ),
                            enabled = single || !checked || tools.size > 1,
                            onClick = {
                                if (single) {
                                    val rest = if (selected == null) tools.drop(1)
                                    else tools - selected
                                    onChange(listOf(selected ?: WidgetTool(screen.id)) + rest)
                                    onDismiss()
                                } else if (selected == null) {
                                    onChange(tools + WidgetTool(screen.id))
                                } else {
                                    onChange(tools - selected)
                                }
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.5f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.nothing_found_by_search))
                    Icon(
                        imageVector = Icons.Outlined.SearchOff,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(96.dp)
                    )
                }
            }
        }
    }
}