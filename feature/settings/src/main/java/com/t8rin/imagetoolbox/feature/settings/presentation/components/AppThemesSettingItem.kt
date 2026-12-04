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

package com.t8rin.imagetoolbox.feature.settings.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.ui.widget.controls.rememberReorderScroll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.longPress
import com.t8rin.imagetoolbox.core.ui.widget.modifier.LocalDrawerGestureModifier
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRow
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppTheme
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppThemeList
import sh.calvin.reorderable.ReorderableItem

@Composable
internal fun AppThemesSettingItem(
    themes: AppThemeList,
    onThemeSelected: (String) -> Unit,
    onThemeReorder: (List<String>) -> Unit,
    onClick: () -> Unit,
    shape: Shape = ShapeDefaults.default,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val haptics = LocalHapticFeedback.current
    val state = rememberAppThemeListState(themes.themes, themes.selectedId)
    val reorderScroll = rememberReorderScroll(state)
    val (order, reorderableState) = rememberAppThemeOrder(state, themes.themes, reorderScroll)
    val items by order
    var dragStartOrder by remember { mutableStateOf(items) }
    PreferenceRow(
        modifier = modifier,
        shape = shape,
        title = stringResource(R.string.app_themes),
        subtitle = stringResource(R.string.app_themes_sub),
        startIcon = Icons.Outlined.Palette,
        endContent = {
            Icon(
                imageVector = Icons.Rounded.MiniEdit,
                contentDescription = null,
                modifier = Modifier.padding(end = 16.dp)
            )
        },
        onClick = onClick,
        additionalContent = if (items.isNotEmpty()) {
            {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(LocalDrawerGestureModifier.current)
                        .padding(end = 16.dp)
                        .pointerInput(reorderableState) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var reordering = false
                                do {
                                    val event = awaitPointerEvent()
                                    reordering = reordering || reorderableState.isAnyItemDragging
                                    if (reordering) event.changes.forEach { it.consume() }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                ) {
                    val density = LocalDensity.current
                    val spacing = 4.dp
                    val available = with(density) {
                        constraints.maxWidth - items.lastIndex * spacing.roundToPx()
                    }
                    val width = maxOf(with(density) { 64.dp.roundToPx() }, available / items.size)
                    val remainder = (available - width * items.size).coerceAtLeast(0)
                    LazyRow(
                        state = state,
                        userScrollEnabled = !reorderableState.isAnyItemDragging,
                        modifier = Modifier
                            .fillMaxWidth()
                            .fadingEdges(state),
                        contentPadding = PaddingValues(
                            top = 12.dp,
                            bottom = 8.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        flingBehavior = enhancedFlingBehavior()
                    ) {
                        itemsIndexed(
                            items = items,
                            key = { _, theme -> theme.id }
                        ) { index, theme ->
                            val tileWidth = with(density) {
                                (width + if (index < remainder) 1 else 0).toDp()
                            }
                            ReorderableItem(
                                state = reorderableState,
                                key = theme.id
                            ) { isDragging ->
                                AppThemePreview(
                                    appearance = theme.appearance,
                                    modifier = Modifier
                                        .size(width = tileWidth, height = 48.dp)
                                        .draggableHandle(
                                            enabled = items.size > 1,
                                            dragGestureDetector = reorderScroll.detector(theme.id),
                                            onDragStarted = {
                                                dragStartOrder = items
                                                haptics.longPress()
                                            },
                                            onDragStopped = {
                                                val released = reorderScroll.finish(theme.id)
                                                if (!released) {
                                                    order.value = dragStartOrder
                                                } else if (items != dragStartOrder) {
                                                    onThemeReorder(items.map(AppTheme::id))
                                                }
                                            }
                                        )
                                        .scale(
                                            animateFloatAsState(if (isDragging) 1.05f else 1f).value
                                        ),
                                    selected = theme.id == themes.selectedId,
                                    onClick = { onThemeSelected(theme.id) }
                                )
                            }
                        }
                    }
                }
            }
        } else null
    )
}