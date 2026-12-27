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

package com.t8rin.imagetoolbox.core.ui.widget

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.controls.ReorderableScreenGrid
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBadge
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.scaleOnTap
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee

@Composable
fun FileToolsContent(
    title: String,
    mimeType: MimeType,
    options: List<Screen>,
    selectedOptions: (List<Uri>) -> List<Screen>,
    onReorder: (List<Screen>) -> Unit,
    onGoBack: () -> Unit,
    onNavigate: (Screen) -> Unit
) {
    var selection by rememberSaveable { mutableStateOf(emptyList<Uri>()) }
    var showSelection by rememberSaveable { mutableStateOf(false) }

    val order = LocalSettingsState.current.groupedScreenOrder
    val tools = remember(options, order) {
        val positions = order.withIndex().associate { it.value to it.index }
        options.sortedBy { positions[it.id] ?: Int.MAX_VALUE }
    }

    val isVideo = mimeType == MimeType.Video
    val pickText = stringResource(if (isVideo) R.string.pick_videos else R.string.pick_files)
    val pickIcon = if (isVideo) Icons.Rounded.VideoLibrary else Icons.Rounded.FileOpen

    fun onPicked(uris: List<Uri>) {
        selection = uris
        showSelection = true
    }

    val picker = if (isVideo) {
        rememberVideoPicker(onSuccess = ::onPicked)
    } else {
        rememberFilePicker(mimeType = mimeType, onSuccess = ::onPicked)
    }

    AdaptiveLayoutScreen(
        title = {
            FileToolsTitle(
                title = title,
                count = options.size
            )
        },
        topAppBarPersistentActions = {
            TopAppBarEmoji()
        },
        onGoBack = onGoBack,
        shouldDisableBackHandler = true,
        buttons = {},
        controls = {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    BottomButtonsBlock(
                        isNoData = true,
                        showNullDataButtonAsContainer = true,
                        isPrimaryButtonVisible = false,
                        onSecondaryButtonClick = picker::launch,
                        onPrimaryButtonClick = { },
                        actions = { },
                        secondaryButtonIcon = pickIcon,
                        secondaryButtonText = pickText
                    )
                },
                contentWindowInsets = WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Start)
            ) { contentPadding ->
                ReorderableScreenGrid(
                    screens = tools,
                    onReorder = onReorder,
                    columns = StaggeredGridCells.Adaptive(300.dp),
                    contentPadding = contentPadding + PaddingValues(16.dp),
                    modifier = Modifier.fillMaxHeight()
                ) { screen, modifier ->
                    PreferenceItem(
                        title = stringResource(screen.title),
                        subtitle = stringResource(screen.subtitle),
                        startIcon = screen.icon,
                        modifier = modifier,
                        onClick = { onNavigate(screen) }
                    )
                }
            }
        },
        imagePreview = {},
        placeImagePreview = false,
        showImagePreviewAsStickyHeader = false,
        placeControlsSeparately = true,
        canShowScreenData = true,
        noDataControls = {},
        actions = {}
    )

    EnhancedModalBottomSheet(
        visible = showSelection,
        onDismiss = {
            showSelection = it
        },
        confirmButton = {
            EnhancedButton(
                onClick = {
                    showSelection = false
                },
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(id = R.string.close))
            }
        },
        sheetContent = {
            if (selection.isEmpty()) showSelection = false
            DisposableEffect(Unit) {
                onDispose { selection = emptyList() }
            }

            val availableTools = remember(selection, tools) {
                val available = selectedOptions(selection).associateBy { it.id }
                tools.mapNotNull { available[it.id] }
            }

            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(250.dp),
                horizontalArrangement = Arrangement.spacedBy(
                    space = 12.dp,
                    alignment = Alignment.CenterHorizontally
                ),
                verticalItemSpacing = 12.dp,
                contentPadding = PaddingValues(12.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                items(availableTools) { screen ->
                    PreferenceItem(
                        title = stringResource(screen.title),
                        subtitle = stringResource(screen.subtitle),
                        startIcon = screen.icon,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showSelection = false
                            onNavigate(screen)
                        }
                    )
                }
            }
        },
        title = {
            TitleItem(
                text = pickText,
                icon = pickIcon
            )
        }
    )
}

@Composable
fun FileToolsTitle(
    title: String,
    count: Int
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.marquee()
    ) {
        Text(
            text = title,
            textAlign = TextAlign.Center
        )
        EnhancedBadge(
            content = {
                Text(
                    text = count.toString()
                )
            },
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .padding(bottom = 12.dp)
                .scaleOnTap {
                    AppToastHost.showConfetti()
                }
        )
    }
}