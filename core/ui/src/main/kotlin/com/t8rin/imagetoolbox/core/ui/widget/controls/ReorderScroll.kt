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

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.press
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import sh.calvin.reorderable.DragGestureDetector
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState
import sh.calvin.reorderable.rememberScroller

@Composable
fun <T> rememberReorderableRowState(
    listState: LazyListState,
    reorderScroll: ReorderScroll,
    order: MutableState<List<T>>,
    key: (T) -> Any
): ReorderableLazyListState {
    val haptics = LocalHapticFeedback.current
    val state = rememberReorderableLazyListState(
        lazyListState = listState,
        scroller = rememberScroller(
            scrollableState = reorderScroll,
            pixelAmountProvider = { listState.layoutInfo.viewportSize.width * 0.05f }
        ),
        onMove = { from, to ->
            val items = order.value
            val fromIndex = items.indexOfFirst { key(it) == from.key }
            val toIndex = items.indexOfFirst { key(it) == to.key }
            if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
                order.value = items.toMutableList().apply {
                    add(toIndex, removeAt(fromIndex))
                }
                haptics.press()
            }
        }
    )
    reorderScroll.LockWhileDragging(state.isAnyItemDragging)
    return state
}

fun Modifier.consumeReorderGestures(
    state: ReorderableLazyListState
) = pointerInput(state) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var reordering = false
        do {
            val event = awaitPointerEvent()
            reordering = reordering || state.isAnyItemDragging
            if (reordering) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
fun rememberReorderScroll(
    state: LazyListState
): ReorderScroll = remember(state) {
    ReorderScroll(state) { key, delta ->
        with(state.layoutInfo) {
            limitReorderScroll(
                delta = delta,
                key = key,
                items = visibleItemsInfo,
                firstOffset = viewportStartOffset,
                lastOffset = viewportEndOffset,
                contentEnd = viewportEndOffset - afterContentPadding,
                lastIndex = totalItemsCount - 1,
                itemKey = { it.key },
                itemIndex = { it.index },
                itemStart = { it.offset },
                itemEnd = { it.offset + it.size }
            )
        }
    }
}

@Composable
fun rememberReorderScroll(
    state: LazyStaggeredGridState
): ReorderScroll = remember(state) {
    ReorderScroll(state) { key, delta ->
        with(state.layoutInfo) {
            limitReorderScroll(
                delta = delta,
                key = key,
                items = visibleItemsInfo,
                firstOffset = viewportStartOffset,
                lastOffset = viewportEndOffset,
                contentEnd = viewportEndOffset - afterContentPadding,
                lastIndex = totalItemsCount - 1,
                itemKey = { it.key },
                itemIndex = { it.index },
                itemStart = { it.offset.y },
                itemEnd = { it.offset.y + it.size.height }
            )
        }
    }
}

@Composable
fun rememberReorderScroll(
    state: LazyGridState
): ReorderScroll = remember(state) {
    ReorderScroll(state) { key, delta ->
        with(state.layoutInfo) {
            limitReorderScroll(
                delta = delta,
                key = key,
                items = visibleItemsInfo,
                firstOffset = viewportStartOffset,
                lastOffset = viewportEndOffset,
                contentEnd = viewportEndOffset - afterContentPadding,
                lastIndex = totalItemsCount - 1,
                itemKey = { it.key },
                itemIndex = { it.index },
                itemStart = { it.offset.y },
                itemEnd = { it.offset.y + it.size.height }
            )
        }
    }
}

class ReorderScroll internal constructor(
    private val state: ScrollableState,
    private val limitScroll: (Any, Float) -> Float
) : ScrollableState by state {
    private val scrollScope = MutableStateFlow<ScrollScope?>(null)
    private var activeKey: Any? = null
    private var releasedKey: Any? = null

    @Composable
    fun LockWhileDragging(isDragging: Boolean) {
        LaunchedEffect(this, isDragging) {
            if (isDragging) {
                // The reorder scroller owns the list until this gesture finishes.
                state.scroll(MutatePriority.PreventUserInput) {
                    scrollScope.value = this
                    try {
                        awaitCancellation()
                    } finally {
                        scrollScope.value = null
                    }
                }
            }
        }
    }

    override suspend fun scroll(
        scrollPriority: MutatePriority,
        block: suspend ScrollScope.() -> Unit
    ) {
        val scope = scrollScope.filterNotNull().first()
        block(object : ScrollScope {
            override fun scrollBy(pixels: Float): Float {
                val key = activeKey ?: return 0f
                if (scrollScope.value !== scope || !pixels.isFinite()) return 0f
                if (pixels > 0f && !state.canScrollForward ||
                    pixels < 0f && !state.canScrollBackward
                ) return 0f
                val delta = limitScroll(key, pixels)
                return if (delta == 0f) 0f else scope.scrollBy(delta)
            }
        })
    }

    fun detector(key: Any): DragGestureDetector =
        DragGestureDetector { onStart, onEnd, onCancel, onDrag ->
            with(DragGestureDetector.LongPress) {
                detect(
                    onDragStart = { position ->
                        activeKey = key
                        releasedKey = null
                        onStart(position)
                    },
                    onDragEnd = {
                        if (activeKey == key) releasedKey = key
                        onEnd()
                    },
                    onDragCancel = onCancel,
                    onDrag = onDrag
                )
            }
        }

    fun finish(key: Any): Boolean {
        if (activeKey != key) return false
        val released = releasedKey == key
        activeKey = null
        releasedKey = null
        return released
    }
}

private inline fun <T> limitReorderScroll(
    delta: Float,
    key: Any,
    items: List<T>,
    firstOffset: Int,
    lastOffset: Int,
    contentEnd: Int,
    lastIndex: Int,
    itemKey: (T) -> Any,
    itemIndex: (T) -> Int,
    itemStart: (T) -> Int,
    itemEnd: (T) -> Int
): Float {
    val dragged = items.firstOrNull { itemKey(it) == key } ?: return 0f
    return if (delta > 0f) {
        val visibleRoom = itemEnd(dragged) - firstOffset - 1
        val contentRoom = if (items.any { itemIndex(it) == lastIndex }) {
            items.maxOf { itemEnd(it) } - contentEnd
        } else Int.MAX_VALUE
        delta.coerceAtMost(minOf(visibleRoom, contentRoom).coerceAtLeast(0).toFloat())
    } else {
        val visibleRoom = lastOffset - itemStart(dragged) - 1
        val contentRoom = items.firstOrNull { itemIndex(it) == 0 }?.let { -itemStart(it) }
            ?: Int.MAX_VALUE
        delta.coerceAtLeast(-minOf(visibleRoom, contentRoom).coerceAtLeast(0).toFloat())
    }
}