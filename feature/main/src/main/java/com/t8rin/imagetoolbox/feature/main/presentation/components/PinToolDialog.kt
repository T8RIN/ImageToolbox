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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MobileArrowUpRight
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.createScreenShortcut
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.color_picker.ColorSelection
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.other.ToastDuration
import com.t8rin.imagetoolbox.core.ui.widget.saver.ColorSaver
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileAddResult
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileSource
import com.t8rin.imagetoolbox.feature.quick_tiles.tiles.addQuickTile
import com.t8rin.imagetoolbox.feature.quick_tiles.tiles.tileSources
import kotlinx.coroutines.launch

@Composable
internal fun PinToolDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onAdded: () -> Unit,
    title: String,
    item: HomeScreenItem,
    screen: Screen,
    screens: List<Screen>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isTile = item == HomeScreenItem.Tile
    val colors = MaterialTheme.colorScheme
    val defaultName = stringResource(screen.title)
    var name by rememberSaveable(screen.id) { mutableStateOf(defaultName) }
    var iconId by rememberSaveable(screen.id) { mutableIntStateOf(screen.id) }
    var source by rememberSaveable(screen.id) { mutableStateOf(TileSource.Tool) }
    var tint by rememberSaveable(screen.id, stateSaver = ColorSaver) {
        mutableStateOf(colors.primaryContainer)
    }

    fun addTile() {
        context.addQuickTile(
            screen = screen,
            label = name.trim().takeUnless { it == defaultName }.orEmpty(),
            iconId = iconId,
            source = source,
            onResult = { result ->
                when (result) {
                    TileAddResult.Added -> onAdded()
                    TileAddResult.Manual, TileAddResult.Cancelled -> {
                        onAdded()
                        AppToastHost.showToast(
                            message = R.string.quick_tile_manual,
                            icon = item.icon,
                            duration = ToastDuration.Long
                        )
                    }

                    TileAddResult.Full -> AppToastHost.showFailureToast(R.string.quick_tile_full)
                    TileAddResult.Failed -> AppToastHost.showFailureToast(R.string.processing_failed)
                }
            }
        )
    }

    EnhancedAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        confirmButton = {
            EnhancedButton(
                onClick = {
                    if (isTile) {
                        addTile()
                    } else {
                        scope.launch {
                            context.createScreenShortcut(
                                screen = screen,
                                tint = tint,
                                onFailure = AppToastHost::showFailureToast
                            )
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            EnhancedButton(
                onClick = onDismiss,
                containerColor = colors.secondaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        },
        icon = {
            Icon(
                imageVector = if (isTile) item.icon else Icons.Rounded.MobileArrowUpRight,
                contentDescription = null
            )
        },
        title = { Text(text = title) },
        text = {
            val state = rememberScrollState()
            Column(
                verticalArrangement = Arrangement.spacedBy(if (isTile) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fadingEdges(
                        scrollableState = state,
                        isVertical = true
                    )
                    .enhancedVerticalScroll(state)
                    .padding(vertical = 4.dp)
            ) {
                if (isTile) {
                    ToolIconSelector(
                        screens = remember(screens, screen) {
                            (listOf(screen) + screens).distinctBy { it.id }
                        },
                        selectedId = iconId,
                        onSelect = { iconId = it }
                    )
                    RoundedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = name,
                        onValueChange = { name = it },
                        hint = {
                            Text(
                                text = stringResource(R.string.name),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            textAlign = TextAlign.Center
                        ),
                        shape = ShapeDefaults.large,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                    )
                    val sources = remember(screen) { screen.tileSources() }
                    if (sources.size > 1) {
                        DataSelector(
                            value = source,
                            onValueChange = { source = it },
                            entries = sources,
                            title = stringResource(R.string.quick_tile_input),
                            titleIcon = Icons.Rounded.Tune,
                            itemContentText = {
                                stringResource(
                                    when (it) {
                                        TileSource.Tool -> R.string.quick_tile_no_input
                                        TileSource.Screenshot -> R.string.screenshot
                                        TileSource.Clipboard -> R.string.clipboard
                                    }
                                )
                            },
                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                            spanCount = 1
                        )
                    }
                } else {
                    Icon(
                        imageVector = screen.icon ?: Icons.Rounded.MobileArrowUpRight,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier
                            .background(
                                color = Color.White,
                                shape = ShapeDefaults.circle
                            )
                            .padding(8.dp)
                            .size(36.dp)
                    )
                    ColorSelection(
                        value = tint,
                        onValueChange = { tint = it }
                    )
                }
            }
        }
    )
}

@Composable
private fun ToolIconSelector(
    screens: List<Screen>,
    selectedId: Int,
    onSelect: (Int) -> Unit
) {
    val state = rememberLazyGridState()
    LazyHorizontalGrid(
        state = state,
        rows = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
            .fadingEdges(
                scrollableState = state,
                spanCount = 2
            ),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        flingBehavior = enhancedFlingBehavior()
    ) {
        items(
            items = screens,
            key = { it.id }
        ) { tool ->
            EnhancedIconButton(
                modifier = Modifier.size(48.dp),
                onClick = { onSelect(tool.id) },
                containerColor = selectableContainerColor(
                    selected = selectedId == tool.id,
                    unselectedColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Icon(
                    imageVector = tool.icon ?: Icons.Rounded.MobileArrowUpRight,
                    contentDescription = null
                )
            }
        }
    }
}