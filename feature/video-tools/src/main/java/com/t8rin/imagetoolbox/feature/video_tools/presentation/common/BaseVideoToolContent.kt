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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.model.plus
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenameSelectionData
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AddPhotoAlt
import com.t8rin.imagetoolbox.core.resources.icons.AudioFile
import com.t8rin.imagetoolbox.core.resources.icons.ClosedCaptionAdd
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.Image
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitBackHandler
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.FileNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageCounter
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoTimeline
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.rememberVideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.videoPreviewContainer

@Composable
internal fun BaseVideoToolContent(
    component: BaseVideoToolComponent<*>,
    showImagePreviewAsStickyHeader: Boolean = true,
    videoPreview: @Composable (VideoInfo, VideoPlayback) -> Unit = { _, playback ->
        VideoPreview(playback = playback)
    },
    controls: @Composable (VideoInfo, VideoPlayback?) -> Unit
) {
    val params = component.params
    val isAnimation = params is VideoParams.FromAnimation
    val isImage = params is VideoParams.AudioToVideo || params is VideoParams.MotionPhoto
    val includeImages = params is VideoParams.Merge
    val mode = if (component.multiple) Picker.Multiple else Picker.Single
    val picker = when {
        isAnimation -> rememberFilePicker(
            mimeType = MimeType.Gif + MimeType.Png + MimeType.Webp + MimeType.Jxl,
            onSuccess = component::setUris
        )

        isImage -> rememberImagePicker(picker = mode, onSuccess = component::setUris)
        else -> rememberVideoPicker(
            picker = mode,
            includeImages = includeImages,
            onSuccess = component::setUris
        )
    }
    val isPortrait by isPortraitOrientationAsState()
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showPreviewSheet by rememberSaveable { mutableStateOf(false) }
    var editSheetData by remember { mutableStateOf(emptyList<Uri>()) }
    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }
    val playback = rememberVideoPlayback(component)
    val sticky = showImagePreviewAsStickyHeader && component.info?.canPreview != false
    val count = component.uris.size
    val canShowScreenData = count > 0

    AutoFilePicker(
        onAutoPick = picker::launch,
        isPickedAlready = component.initiallyPicked
    )

    AdaptiveLayoutScreen(
        isLoading = component.isImageLoading,
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = stringResource(component.screen.title),
                input = null,
                isLoading = component.isImageLoading,
                size = null
            )
        },
        onGoBack = onBack,
        actions = {
            ShareButton(
                enabled = component.canSave,
                onShare = component::share,
                onEdit = {
                    component.prepareForSharing(onReady = { editSheetData = it })
                },
                dialogTitle = component.output.extension.uppercase(),
                dialogIcon = when (component.extraDataType) {
                    ExtraDataType.File -> Icons.Outlined.ClosedCaptionAdd
                    ExtraDataType.Audio -> Icons.Outlined.AudioFile
                    ExtraDataType.Video -> Icons.Outlined.Movie
                    else -> Icons.Outlined.Image
                }
            )
        },
        topAppBarPersistentActions = {
            if (!canShowScreenData) TopAppBarEmoji()
        },
        imagePreview = {
            Box(
                modifier = if (!sticky && isPortrait) {
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .heightIn(max = LocalScreenSize.current.height * 0.55f)
                } else {
                    Modifier
                        .fillMaxSize()
                        .then(if (isPortrait) Modifier else Modifier.navigationBarsPadding())
                },
                contentAlignment = Alignment.Center
            ) {
                val info = component.info
                when {
                    playback != null && info != null -> videoPreview(info, playback)
                    params is VideoParams.FromAnimation && info != null -> Picture(
                        model = component.selectedUri,
                        modifier = Modifier
                            .videoPreviewContainer()
                            .aspectRatio(info.width.toFloat() / info.height)
                            .background(Color(params.background)),
                        contentScale = ContentScale.Fit,
                        showTransparencyChecker = false
                    )

                    info?.canPreview == false -> InfoContainer(
                        text = stringResource(R.string.video_unsupported)
                    )

                    else -> Spacer(
                        Modifier
                            .fillMaxSize()
                            .clip(MaterialTheme.shapes.medium)
                            .shimmer(true)
                    )
                }
            }
        },
        showImagePreviewAsStickyHeader = sticky,
        controls = {
            val info = component.info
            if (info != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImageCounter(
                        imageCount = count.takeIf { it > 1 && params !is VideoParams.Sequence },
                        text = if (isAnimation || isImage) R.string.files_count else R.string.videos_count,
                        onRepick = { showPreviewSheet = true }
                    )
                    VideoTimeline(
                        component = component,
                        playback = playback
                    )

                    controls(info, playback)
                }
                AnimatedVideoControls(visible = component.losesTracks) {
                    InfoContainer(
                        text = stringResource(
                            if (component.isMuted) R.string.video_mute_warning
                            else R.string.video_audio_warning
                        )
                    )
                }
            }
        },
        buttons = { actions ->
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }

            BottomButtonsBlock(
                isNoData = !canShowScreenData,
                isPrimaryButtonVisible = component.canSave,
                secondaryButtonIcon = when {
                    isAnimation -> Icons.Rounded.FileOpen
                    isImage -> Icons.Rounded.AddPhotoAlt
                    else -> Icons.Rounded.VideoLibrary
                },
                secondaryButtonText = stringResource(
                    when {
                        isAnimation -> R.string.pick_files
                        includeImages -> R.string.pick_images_and_videos
                        isImage -> R.string.pick_image_alt
                        component.multiple -> R.string.pick_videos
                        else -> R.string.pick_video
                    }
                ),
                onSecondaryButtonClick = picker::launch,
                onPrimaryButtonClick = { component.save(null) },
                onPrimaryButtonLongClick = { showFolderSelectionDialog = true },
                actions = { if (isPortrait) actions() }
            )

            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = component::save,
                filenameSelectionData = if (component.saveMultiple) null else {
                    FilenameSelectionData(
                        mimeType = component.output.mime,
                        extension = component.output.extension
                    )
                },
                hasOriginalUri = false
            )
        },
        noDataControls = {
            FileNotPickedWidget(
                text = stringResource(
                    when {
                        isAnimation -> R.string.pick_files_to_start
                        includeImages -> R.string.pick_images_and_videos_to_start
                        isImage -> R.string.pick_image
                        component.multiple -> R.string.pick_videos_to_start
                        else -> R.string.pick_video_to_start
                    }
                ),
                onPickFile = picker::launch
            )
        },
        portraitTopPadding = 20.dp,
        canShowScreenData = canShowScreenData
    )

    PickImageFromUrisSheet(
        visible = showPreviewSheet,
        onDismiss = { showPreviewSheet = false },
        uris = component.uris,
        previewUri = component::preview,
        selectedUri = component.selectedUri,
        onUriPicked = component::selectUri,
        onUriRemoved = component::removeUri,
        columns = if (isPortrait) 2 else 4
    )

    ProcessImagesPreferenceSheet(
        uris = editSheetData,
        visible = editSheetData.isNotEmpty(),
        onDismiss = { editSheetData = emptyList() },
        extraDataType = component.extraDataType,
        onNavigate = component.onNavigate
    )

    LoadingDialog(
        visible = component.isSaving,
        progress = { component.progress },
        onCancelLoading = component::cancelSaving
    )

    ExitBackHandler(
        enabled = component.haveChanges,
        onBack = onBack
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}