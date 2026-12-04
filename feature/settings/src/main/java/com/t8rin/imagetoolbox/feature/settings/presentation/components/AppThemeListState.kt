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

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalHapticFeedback
import com.t8rin.imagetoolbox.core.ui.widget.controls.ReorderScroll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.press
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppTheme
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState
import sh.calvin.reorderable.rememberScroller

@Composable
internal fun rememberAppThemeListState(
    themes: List<AppTheme>,
    selectedId: String?
): LazyListState {
    val selectedIndex = themes.indexOfFirst { it.id == selectedId }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex.coerceAtLeast(0))
    var initiallyPositioned by rememberSaveable { mutableStateOf(false) }
    val hasThemes = themes.isNotEmpty()

    LaunchedEffect(hasThemes, selectedIndex) {
        if (hasThemes && !initiallyPositioned) {
            if (selectedIndex >= 0 &&
                state.layoutInfo.visibleItemsInfo.none { it.key == selectedId }
            ) {
                state.scrollToItem(selectedIndex)
            }
            initiallyPositioned = true
        }
    }
    return state
}

@Composable
internal fun rememberAppThemeOrder(
    listState: LazyListState,
    themes: List<AppTheme>,
    reorderScroll: ReorderScroll
): Pair<MutableState<List<AppTheme>>, ReorderableLazyListState> {
    val order = remember { mutableStateOf(themes) }
    remember(themes) {
        if (order.value != themes) {
            order.value = themes
        }
    }

    val haptics = LocalHapticFeedback.current
    val state = rememberReorderableLazyListState(
        lazyListState = listState,
        scroller = rememberScroller(
            scrollableState = reorderScroll,
            pixelAmountProvider = {
                with(listState.layoutInfo) { (viewportEndOffset - viewportStartOffset) * 0.05f }
            }
        ),
        onMove = { from, to ->
            val items = order.value
            val fromIndex = items.indexOfFirst { it.id == from.key }
            val toIndex = items.indexOfFirst { it.id == to.key }
            if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
                order.value = items.toMutableList().apply {
                    add(toIndex, removeAt(fromIndex))
                }
                haptics.press()
            }
        }
    )
    reorderScroll.LockWhileDragging(state.isAnyItemDragging)
    return order to state
}