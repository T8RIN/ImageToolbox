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

package com.t8rin.imagetoolbox.feature.main.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MobileArrowUpRight
import com.t8rin.imagetoolbox.core.resources.icons.PushPin
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberPrevious
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem

@Composable
internal fun PinToolSheet(
    item: HomeScreenItem?,
    onDismiss: () -> Unit
) {
    val previous = rememberPrevious(item) { _, current -> current != null }
    val target = item ?: previous ?: return
    val isTile = target == HomeScreenItem.Tile
    val title = stringResource(if (isTile) R.string.add_quick_tile else R.string.create_shortcut)
    val icon = if (isTile) target.icon else Icons.Rounded.MobileArrowUpRight

    EnhancedModalBottomSheet(
        visible = item != null,
        onDismiss = { if (!it) onDismiss() },
        confirmButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.close))
            }
        },
        title = {
            TitleItem(
                text = title,
                icon = icon
            )
        }
    ) {
        val order = LocalSettingsState.current.screenList
        val screens = remember(order, isTile) {
            val tools = Screen.entries.associateBy { it.id }
            val ordered = order.mapNotNull(tools::get)
            if (isTile || ordered.isEmpty()) {
                (ordered + Screen.entries).distinctBy { it.id }
            } else {
                ordered.distinctBy { it.id }
            }
        }
        var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }
        val screen = screens.find { it.id == selectedId }
        val previousScreen = rememberPrevious(screen) { _, current -> current != null }

        (screen ?: previousScreen)?.let { selected ->
            PinToolDialog(
                visible = screen != null,
                onDismiss = { selectedId = null },
                onAdded = {
                    selectedId = null
                    onDismiss()
                },
                item = target,
                title = title,
                screen = selected,
                screens = screens
            )
        }

        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(250.dp),
            contentPadding = PaddingValues(16.dp),
            verticalItemSpacing = 8.dp,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            flingBehavior = enhancedFlingBehavior()
        ) {
            item(
                span = StaggeredGridItemSpan.FullLine
            ) {
                PreferenceItem(
                    title = stringResource(R.string.create_shortcut_title),
                    subtitle = stringResource(
                        if (isTile) {
                            R.string.quick_tile_sub
                        } else {
                            R.string.create_shortcut_subtitle
                        }
                    ),
                    startIcon = Icons.Rounded.PushPin,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(bottom = 8.dp),
                    shape = ShapeDefaults.extremeLarge
                )
            }

            items(
                items = screens,
                key = { it.id }
            ) { screen ->
                PreferenceItem(
                    onClick = { selectedId = screen.id },
                    startIcon = screen.icon,
                    title = stringResource(screen.title),
                    subtitle = stringResource(screen.subtitle),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}