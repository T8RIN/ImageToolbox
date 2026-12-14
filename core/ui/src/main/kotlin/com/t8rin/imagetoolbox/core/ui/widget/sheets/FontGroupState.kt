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

package com.t8rin.imagetoolbox.core.ui.widget.sheets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.settings.presentation.model.UiFontFamily

@Composable
internal fun rememberFontGroupState(
    listState: LazyListState,
    openCount: Int
): FontGroupState {
    val expanded = rememberSaveable(openCount) { mutableStateOf(emptyMap<String, String?>()) }
    val previewHeight = with(LocalDensity.current) { 144.dp.roundToPx() }
    return remember(listState, expanded, previewHeight) {
        FontGroupState(listState, expanded, previewHeight)
    }
}

internal class FontGroupState(
    private val listState: LazyListState,
    expanded: MutableState<Map<String, String?>>,
    private val previewHeight: Int
) {
    var expanded by expanded
        private set
    val collapsing = mutableStateMapOf<String, Collapse>()

    suspend fun toggle(
        key: String,
        headerKey: String,
        entries: List<UiFontFamily>,
        selectedKey: String?
    ) {
        val layout = listState.layoutInfo
        val header = layout.visibleItemsInfo.firstOrNull { it.key == headerKey }
        if (key !in expanded) {
            expanded = expanded + (key to selectedKey)
            if (header == null) return
            val spaceBelow = layout.viewportEndOffset - header.offset - header.size
            val available = layout.viewportEndOffset - layout.viewportStartOffset - header.size
            val scroll = minOf(previewHeight, available) - spaceBelow
            if (scroll > 0) listState.animateScrollBy(scroll.toFloat())
            return
        }

        val collapse = collapsing[key] ?: run {
            val rows = layout.visibleItemsInfo.filter {
                header != null && it.index > header.index && it.index <= header.index + entries.size
            }
            val first = rows.firstOrNull()
            if (first == null || header == null) {
                expanded = expanded - key
                return
            }
            if (first.index > header.index + 1) {
                listState.requestScrollToItem(header.index + 1, -first.offset)
            }
            Collapse(rows.mapTo(mutableSetOf()) { it.key }).also { collapsing[key] = it }
        }

        val closing = collapse.progress.targetValue != 0f
        collapse.progress.animateTo(if (closing) 0f else 1f, tween(220))
        if (closing) {
            expanded = expanded - key
            withFrameNanos { }
        } else {
            val visible = listState.layoutInfo.visibleItemsInfo
            val group = visible.firstOrNull { it.key == headerKey }
            val anchor = visible.firstOrNull {
                it.index == listState.firstVisibleItemIndex && it.key in collapse.visibleKeys
            }
            if (group != null && anchor != null) {
                val index = entries.indexOfFirst { it.key == anchor.key }
                if (index >= 0) {
                    listState.requestScrollToItem(group.index + 1 + index, -anchor.offset)
                }
            }
        }
        collapsing.remove(key)
    }

    class Collapse(val visibleKeys: Set<Any>) {
        val progress = Animatable(1f)
    }
}