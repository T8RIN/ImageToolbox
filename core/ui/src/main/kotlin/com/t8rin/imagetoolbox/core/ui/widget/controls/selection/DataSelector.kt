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

package com.t8rin.imagetoolbox.core.ui.widget.controls.selection

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.KeyboardArrowDown
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBadge
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedChip
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.rememberScrollAnchor
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.scrollAnchor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.modifier.scaleOnTap
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlinx.coroutines.delay

@Composable
fun <T : Any> DataSelector(
    value: T,
    onValueChange: (T) -> Unit,
    entries: List<T>,
    title: String?,
    titleIcon: ImageVector?,
    itemContentText: @Composable (T) -> String?,
    itemContentIcon: ((T, Boolean) -> ImageVector?)? = null,
    itemEqualityDelegate: (T, T) -> Boolean = { t, o -> t == o },
    minSpanCount: Int = 1,
    spanCount: Int = 3,
    modifier: Modifier = Modifier,
    badgeContent: (@Composable RowScope.() -> Unit)? = null,
    shape: Shape = ShapeDefaults.large,
    containerColor: Color = Color.Unspecified,
    selectedItemColor: Color = MaterialTheme.colorScheme.tertiary,
    initialExpanded: Boolean = false,
    canExpand: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    behaveAsContainer: Boolean = true,
    titlePadding: PaddingValues = PaddingValues(
        top = 12.dp,
        start = 12.dp,
        bottom = 8.dp
    ),
    key: ((item: T) -> Any)? = null,
    beforeExpandAction: (@Composable RowScope.() -> Unit)? = null,
    chipHeight: Dp = 36.dp,
    enabled: Boolean = true
) {
    val scrollAnchor = rememberScrollAnchor()
    val updateValue: (T) -> Unit = {
        scrollAnchor?.activate()
        onValueChange(it)
    }
    val realSpanCount = spanCount.coerceAtLeast(1)

    Column(
        modifier = modifier
            .scrollAnchor(scrollAnchor)
            .then(
                if (behaveAsContainer) {
                    Modifier.container(
                        shape = shape,
                        color = containerColor
                    )
                } else Modifier
            )
            .alpha(
                animateFloatAsState(if (enabled) 1f else 0.5f).value
            )
    ) {
        var expanded by rememberSaveable(initialExpanded, realSpanCount, canExpand) {
            mutableStateOf(
                !canExpand || initialExpanded && realSpanCount > 1
            )
        }

        val showExpand = realSpanCount > 1 && canExpand
        val showTitle = badgeContent != null || title != null

        if (showExpand || showTitle) {
            Row {
                if (showTitle) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        title?.let {
                            TitleItem(
                                text = title,
                                icon = titleIcon,
                                modifier = Modifier
                                    .padding(
                                        top = titlePadding.calculateTopPadding(),
                                        start = titlePadding.calculateStartPadding(
                                            LocalLayoutDirection.current
                                        ),
                                        bottom = titlePadding.calculateBottomPadding()
                                    )
                                    .weight(1f, false)
                            )
                        }
                        badgeContent?.let {
                            EnhancedBadge(
                                content = badgeContent,
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .padding(bottom = titlePadding.calculateBottomPadding() + 4.dp)
                                    .scaleOnTap {
                                        AppToastHost.showConfetti()
                                    }
                            )
                        }
                    }
                }

                beforeExpandAction?.invoke(this)

                if (showExpand) {
                    val rotation by animateFloatAsState(if (expanded) 180f else 0f)

                    EnhancedIconButton(
                        enabled = enabled,
                        containerColor = Color.Transparent,
                        onClick = {
                            scrollAnchor?.activate()
                            expanded = !expanded
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Expand",
                            modifier = Modifier.rotate(rotation)
                        )
                    }
                }
            }
        }

        if (canExpand) {
            val state = rememberLazyStaggeredGridState()

            LaunchedEffect(value) {
                delay(300)
                val targetIndex = entries.indexOfFirst {
                    itemEqualityDelegate(value, it)
                }.takeIf { it >= 0 } ?: 0
                val layout = state.layoutInfo
                val item = layout.visibleItemsInfo.find { it.index == targetIndex }
                if (item == null) {
                    state.scrollToItem(targetIndex)
                } else if (realSpanCount == 1) {
                    val start = layout.viewportStartOffset + layout.beforeContentPadding
                    val end = layout.viewportEndOffset - layout.afterContentPadding
                    val left = item.offset.x
                    val right = left + item.size.width
                    when {
                        left < start -> state.animateScrollBy((left - start).toFloat())
                        right > end -> state.animateScrollBy((right - end).toFloat())
                    }
                }
            }

            LazyHorizontalStaggeredGrid(
                verticalArrangement = Arrangement.spacedBy(
                    space = 8.dp,
                    alignment = Alignment.CenterVertically
                ),
                state = state,
                horizontalItemSpacing = 8.dp,
                rows = StaggeredGridCells.Adaptive(chipHeight - 6.dp),
                modifier = Modifier
                    .heightIn(
                        max = animateDpAsState(
                            if (expanded) {
                                (chipHeight + 16.dp) * realSpanCount - 8.dp * (realSpanCount - 1)
                            } else {
                                (chipHeight + 16.dp) * minSpanCount - 8.dp * (minSpanCount - 1)
                            }
                        ).value
                    )
                    .fadingEdges(
                        scrollableState = state,
                        isVertical = false,
                        spanCount = realSpanCount
                    ),
                contentPadding = contentPadding,
                flingBehavior = enhancedFlingBehavior()
            ) {
                items(
                    items = entries,
                    key = key
                ) { item ->
                    ChipItem(
                        item = item,
                        value = value,
                        onValueChange = updateValue,
                        itemContentText = itemContentText,
                        itemContentIcon = itemContentIcon,
                        itemEqualityDelegate = itemEqualityDelegate,
                        selectedItemColor = selectedItemColor,
                        chipHeight = chipHeight,
                        enabled = enabled,
                        modifier = if (key != null) Modifier.animateItem() else Modifier
                    )
                }
            }
        } else {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(
                    space = 8.dp,
                    alignment = Alignment.CenterVertically
                ),
                horizontalArrangement = Arrangement.spacedBy(
                    space = 8.dp,
                    alignment = Alignment.Start
                ),
                modifier = Modifier.padding(contentPadding)
            ) {
                entries.forEach { item ->
                    ChipItem(
                        item = item,
                        value = value,
                        onValueChange = updateValue,
                        itemContentText = itemContentText,
                        itemContentIcon = itemContentIcon,
                        itemEqualityDelegate = itemEqualityDelegate,
                        selectedItemColor = selectedItemColor,
                        chipHeight = chipHeight,
                        enabled = enabled
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> ChipItem(
    item: T,
    value: T,
    onValueChange: (T) -> Unit,
    itemContentText: @Composable (T) -> String?,
    itemContentIcon: ((T, Boolean) -> ImageVector?)?,
    itemEqualityDelegate: (T, T) -> Boolean,
    selectedItemColor: Color,
    chipHeight: Dp = 36.dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val selected by remember(item, value) {
        derivedStateOf {
            itemEqualityDelegate(value, item)
        }
    }
    EnhancedChip(
        selected = selected,
        onClick = if (enabled) {
            { onValueChange(item) }
        } else null,
        selectedColor = selectedItemColor,
        contentPadding = PaddingValues(
            horizontal = 12.dp,
            vertical = 8.dp
        ),
        modifier = modifier.height(chipHeight),
        defaultMinSize = chipHeight
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = itemContentIcon?.invoke(item, selected),
                contentKey = { it == null }
            ) { icon ->
                icon?.let {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp)
                    )
                }
            }
            itemContentText(item)?.let { text ->
                Text(
                    text = text
                )
            }
        }
    }
}