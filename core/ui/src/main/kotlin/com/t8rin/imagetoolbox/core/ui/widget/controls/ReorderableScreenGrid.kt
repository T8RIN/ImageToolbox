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

package com.t8rin.imagetoolbox.core.ui.widget.controls

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.longPress
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.press
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyStaggeredGridState
import sh.calvin.reorderable.rememberScroller

@Composable
fun ReorderableScreenGrid(
    screens: List<Screen>,
    onReorder: (List<Screen>) -> Unit,
    columns: StaggeredGridCells,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    reverseLayout: Boolean = false,
    onDragStateChange: (Boolean) -> Unit = {},
    header: LazyStaggeredGridScope.() -> Unit = {},
    itemContent: @Composable (Screen, Modifier) -> Unit
) {
    val data = rememberReorderableScreenList(screens)
    var dragStartOrder by remember { mutableStateOf(data.value) }
    val gridState = rememberLazyStaggeredGridState()
    val reorderScroll = rememberReorderScroll(gridState)
    val haptics = LocalHapticFeedback.current
    val state = rememberReorderableLazyStaggeredGridState(
        lazyStaggeredGridState = gridState,
        scroller = rememberScroller(
            scrollableState = reorderScroll,
            pixelAmountProvider = { gridState.layoutInfo.viewportSize.height * 0.05f }
        ),
        onMove = { from, to ->
            val fromIndex = data.value.indexOfFirst { it.first == from.key }
            val toIndex = data.value.indexOfFirst { it.first == to.key }
            if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
                data.value = data.value.toMutableList().apply {
                    add(toIndex, removeAt(fromIndex))
                }
                haptics.press()
            }
        }
    )
    reorderScroll.LockWhileDragging(state.isAnyItemDragging)
    LazyVerticalStaggeredGrid(
        state = gridState,
        userScrollEnabled = !state.isAnyItemDragging,
        reverseLayout = reverseLayout,
        modifier = modifier,
        columns = columns,
        verticalItemSpacing = 12.dp,
        horizontalArrangement = Arrangement.spacedBy(
            space = 12.dp,
            alignment = Alignment.CenterHorizontally
        ),
        contentPadding = contentPadding,
        flingBehavior = enhancedFlingBehavior()
    ) {
        header()
        items(
            items = data.value,
            key = { it.first }
        ) { [key, screen] ->
            ReorderableItem(
                state = state,
                key = key,
                enabled = enabled
            ) { isDragging ->
                itemContent(
                    screen,
                    Modifier
                        .widthIn(min = 1.dp)
                        .fillMaxWidth()
                        .draggableHandle(
                            enabled = enabled,
                            dragGestureDetector = reorderScroll.detector(key),
                            onDragStarted = {
                                dragStartOrder = data.value
                                onDragStateChange(true)
                                haptics.longPress()
                            },
                            onDragStopped = {
                                val released = reorderScroll.finish(key)
                                onDragStateChange(false)
                                if (!released) {
                                    data.value = dragStartOrder
                                } else if (data.value != dragStartOrder) {
                                    onReorder(data.value.map { it.second })
                                }
                            }
                        )
                        .scale(
                            animateFloatAsState(
                                if (isDragging) 1.05f else 1f
                            ).value
                        )
                )
            }
        }
    }
}

@Composable
fun rememberReorderableScreenList(
    screens: List<Screen>
): MutableState<List<Pair<Int, Screen>>> {
    var nextKey by remember { mutableIntStateOf(screens.size) }
    val data = remember {
        mutableStateOf(screens.mapIndexed { index, screen -> index to screen })
    }

    LaunchedEffect(screens) {
        if (data.value.map { it.second } != screens) {
            data.value = screens.mapIndexed { index, screen ->
                (data.value.getOrNull(index)?.first ?: nextKey++) to screen
            }
        }
    }

    return data
}