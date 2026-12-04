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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRow
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppThemeList

@Composable
internal fun AppThemesSettingItem(
    themes: AppThemeList,
    onThemeSelected: (String) -> Unit,
    onClick: () -> Unit,
    shape: Shape = ShapeDefaults.default,
    modifier: Modifier = Modifier.padding(horizontal = 8.dp)
) {
    val items = themes.themes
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
                        .padding(
                            top = 12.dp,
                            end = 16.dp,
                            bottom = 8.dp
                        )
                ) {
                    val density = LocalDensity.current
                    val spacing = 4.dp
                    val available = with(density) {
                        constraints.maxWidth - items.lastIndex * spacing.roundToPx()
                    }
                    val width = maxOf(with(density) { 64.dp.roundToPx() }, available / items.size)
                    val remainder = (available - width * items.size).coerceAtLeast(0)
                    val selectedIndex = items.indexOfFirst { it.id == themes.selectedId }
                    val state = rememberLazyListState(
                        initialFirstVisibleItemIndex = selectedIndex.coerceAtLeast(0)
                    )
                    LaunchedEffect(themes.selectedId, selectedIndex) {
                        if (selectedIndex >= 0 &&
                            state.layoutInfo.visibleItemsInfo.none { it.key == themes.selectedId }
                        ) {
                            state.animateScrollToItem(selectedIndex)
                        }
                    }

                    LazyRow(
                        state = state,
                        modifier = Modifier
                            .fillMaxWidth()
                            .fadingEdges(state),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        flingBehavior = enhancedFlingBehavior()
                    ) {
                        itemsIndexed(items, key = { _, theme -> theme.id }) { index, theme ->
                            val tileWidth = with(density) {
                                (width + if (index < remainder) 1 else 0).toDp()
                            }
                            AppThemePreview(
                                appearance = theme.appearance,
                                modifier = Modifier.size(width = tileWidth, height = 48.dp),
                                selected = theme.id == themes.selectedId,
                                onClick = { onThemeSelected(theme.id) }
                            )
                        }
                    }
                }
            }
        } else null
    )
}