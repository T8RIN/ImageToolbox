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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.preview

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.FolderOpen
import com.t8rin.imagetoolbox.core.resources.icons.ImageEdit
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.resources.icons.Share
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.FolderImagePickerLoadingDialog
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFolderPicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.controls.SortButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitBackHandler
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBadge
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButtonType
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.scaleOnTap
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.components.VideoPager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.components.VideoPreviewGrid
import com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.screenLogic.PreviewVideoToolComponent

@Composable
fun PreviewVideoToolContent(component: PreviewVideoToolComponent) {
    val title = stringResource(R.string.video_preview)
    val settingsState = LocalSettingsState.current
    val selectedUris = component.selectedUris
    val isSelecting = selectedUris.isNotEmpty()

    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var wantToEdit by rememberSaveable(isSelecting) { mutableStateOf(false) }
    var previewUri by rememberSaveable { mutableStateOf(component.screen.uris?.firstOrNull()) }

    val picker = rememberVideoPicker(onSuccess = component::updateUris)
    var previousFolder by rememberSaveable { mutableStateOf<Uri?>(null) }
    val folderPicker = rememberFolderPicker(
        onSuccess = {
            previousFolder = it
            component.updateUrisFromTree(it)
        }
    )

    Surface(
        color = MaterialTheme.colorScheme.background
    ) {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    EnhancedTopAppBar(
                        type = EnhancedTopAppBarType.Large,
                        scrollBehavior = scrollBehavior,
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.marquee()
                            ) {
                                Text(
                                    text = title
                                )
                                AnimatedVisibility(component.uris.isNotEmpty()) {
                                    EnhancedBadge(
                                        content = {
                                            val count = component.folderLoadingCount
                                            Text(
                                                text = if (component.isImageLoading && count != null) {
                                                    "~$count"
                                                } else component.uris.size.toString()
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
                        },
                        navigationIcon = {
                            EnhancedIconButton(
                                onClick = component.onGoBack
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = null
                                )
                            }
                        },
                        actions = {
                            AnimatedContent(
                                targetState = component.uris.isEmpty() to isSelecting,
                                modifier = Modifier.size(40.dp)
                            ) { [empty, selecting] ->
                                if (empty) TopAppBarEmoji()
                                else if (!selecting) {
                                    SortButton(
                                        modifier = Modifier.size(40.dp),
                                        iconSize = 24.dp,
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        onSortTypeSelected = component::sortUris
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = isSelecting && selectedUris.size < component.uris.size,
                                enter = fadeIn() + scaleIn() + expandHorizontally(),
                                exit = fadeOut() + scaleOut() + shrinkHorizontally()
                            ) {
                                EnhancedIconButton(
                                    onClick = {
                                        component.updateSelection(ImageFrames.All)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SelectAll,
                                        contentDescription = null
                                    )
                                }
                            }

                            AnimatedVisibility(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .container(
                                        shape = ShapeDefaults.circle,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        resultPadding = 0.dp
                                    ),
                                visible = isSelecting
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = selectedUris.size.toString(),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    EnhancedIconButton(
                                        onClick = {
                                            component.updateSelection(
                                                ImageFrames.ManualSelection(emptyList())
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                contentWindowInsets = WindowInsets()
            ) { contentPadding ->
                AnimatedContent(
                    targetState = component.uris.isNotEmpty() || component.isImageLoading,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                ) { canShowGrid ->
                    if (canShowGrid) {
                        VideoPreviewGrid(
                            component = component,
                            onPreview = { previewUri = it }
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .enhancedVerticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ImageNotPickedWidget(
                                onPickImage = picker::launch,
                                text = stringResource(R.string.pick_videos_to_start),
                                modifier = Modifier.padding(
                                    PaddingValues(
                                        bottom = 88.dp + WindowInsets
                                            .navigationBars
                                            .asPaddingValues()
                                            .calculateBottomPadding(),
                                        top = 12.dp,
                                        end = 12.dp,
                                        start = 12.dp
                                    )
                                )
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .align(settingsState.fabAlignment)
            ) {
                AnimatedContent(isSelecting) { selecting ->
                    EnhancedFloatingActionButton(
                        onClick = {
                            if (selecting) wantToEdit = true
                            else picker.launch()
                        }
                    ) {
                        Spacer(Modifier.width(16.dp))
                        Icon(
                            imageVector = if (selecting) Icons.Outlined.ImageEdit
                            else Icons.Rounded.VideoLibrary,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(stringResource(if (selecting) R.string.edit else R.string.pick_videos))
                        Spacer(Modifier.width(16.dp))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                AnimatedContent(isSelecting) { selecting ->
                    EnhancedFloatingActionButton(
                        onClick = {
                            if (selecting) component.shareVideos()
                            else folderPicker.pickFolder(previousFolder)
                        },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        type = EnhancedFloatingActionButtonType.SecondaryHorizontal
                    ) {
                        Icon(
                            imageVector = if (selecting) Icons.Rounded.Share else Icons.Rounded.FolderOpen,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }

    ExitBackHandler(
        enabled = component.uris.isNotEmpty() && previewUri == null,
        onBack = { showExitDialog = true }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog,
        title = title,
        text = stringResource(R.string.video_preview_closing),
        icon = Icons.Rounded.VideoLibrary
    )

    FolderImagePickerLoadingDialog(
        visible = component.isImageLoading,
        count = component.folderLoadingCount ?: 0,
        onCancelLoading = component::cancelImageLoading
    )

    ProcessImagesPreferenceSheet(
        uris = selectedUris,
        extraDataType = ExtraDataType.Video,
        visible = wantToEdit,
        onDismiss = { wantToEdit = false },
        onNavigate = component.onNavigate
    )

    VideoPager(
        uris = component.uris,
        selectedUri = previewUri,
        onDismiss = { previewUri = null },
        onShare = { component.shareVideos(listOf(it)) },
        onNavigate = {
            previewUri = null
            component.onNavigate(it)
        }
    )
}