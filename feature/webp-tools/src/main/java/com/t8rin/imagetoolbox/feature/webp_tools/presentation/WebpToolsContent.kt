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

package com.t8rin.imagetoolbox.feature.webp_tools.presentation

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.resources.icons.Webp
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.AnimationMergeControls
import com.t8rin.imagetoolbox.core.ui.widget.controls.ImageReorderCarousel
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagesPreviewWithSelection
import com.t8rin.imagetoolbox.core.ui.widget.image.UrisPreview
import com.t8rin.imagetoolbox.core.ui.widget.image.urisPreview
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.withModifier
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.isWebp
import com.t8rin.imagetoolbox.feature.webp_tools.presentation.components.WebpParamsSelector
import com.t8rin.imagetoolbox.feature.webp_tools.presentation.screenLogic.WebpToolsComponent

@Composable
fun WebpToolsContent(
    component: WebpToolsComponent
) {
    val imagePicker = rememberImagePicker(onSuccess = component::setImageUris)

    val pickSingleWebpLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { uri: Uri ->
            if (uri.isWebp()) {
                component.setWebpUri(uri)
            } else {
                AppToastHost.showToast(
                    message = getString(R.string.select_webp_image_to_start),
                    icon = Icons.Rounded.Webp
                )
            }
        }
    )

    val pickMultipleWebpToGifLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { list: List<Uri> ->
            list.filter(Uri::isWebp).let { uris ->
                if (uris.isEmpty()) {
                    AppToastHost.showToast(
                        message = getString(R.string.select_webp_image_to_start),
                        icon = Icons.Rounded.Webp
                    )
                } else {
                    component.setType(Screen.WebpTools.Type.WebpToGif(uris.distinct()))
                }
            }
        }
    )

    val addWebpsToGifLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { list: List<Uri> ->
            list.filter(Uri::isWebp).let { uris ->
                if (uris.isEmpty()) {
                    AppToastHost.showToast(
                        message = getString(R.string.select_webp_image_to_start),
                        icon = Icons.Rounded.Webp
                    )
                } else {
                    component.setType(
                        Screen.WebpTools.Type.WebpToGif(
                            (component.type as? Screen.WebpTools.Type.WebpToGif)
                                ?.webpUris
                                ?.plus(uris)
                                ?.distinct()
                        )
                    )
                }
            }
        }
    )

    val pickMultipleWebpToApngLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { list: List<Uri> ->
            list.filter(Uri::isWebp).let { uris ->
                if (uris.isEmpty()) {
                    AppToastHost.showToast(
                        message = getString(R.string.select_webp_image_to_start),
                        icon = Icons.Rounded.Webp
                    )
                } else {
                    component.setType(Screen.WebpTools.Type.WebpToApng(uris.distinct()))
                }
            }
        }
    )

    val addWebpsToApngLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { list: List<Uri> ->
            list.filter(Uri::isWebp).let { uris ->
                if (uris.isEmpty()) {
                    AppToastHost.showToast(
                        message = getString(R.string.select_webp_image_to_start),
                        icon = Icons.Rounded.Webp
                    )
                } else {
                    component.setType(
                        Screen.WebpTools.Type.WebpToApng(
                            (component.type as? Screen.WebpTools.Type.WebpToApng)
                                ?.webpUris
                                ?.plus(uris)
                                ?.distinct()
                        )
                    )
                }
            }
        }
    )

    val pickMultipleWebpToJxlLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { list: List<Uri> ->
            list.filter(Uri::isWebp).let { uris ->
                if (uris.isEmpty()) {
                    AppToastHost.showToast(
                        message = getString(R.string.select_webp_image_to_start),
                        icon = Icons.Rounded.Webp
                    )
                } else {
                    component.setType(Screen.WebpTools.Type.WebpToJxl(uris.distinct()))
                }
            }
        }
    )

    val addWebpsToJxlLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { list: List<Uri> ->
            list.filter(Uri::isWebp).let { uris ->
                if (uris.isEmpty()) {
                    AppToastHost.showToast(
                        message = getString(R.string.select_webp_image_to_start),
                        icon = Icons.Rounded.Webp
                    )
                } else {
                    component.setType(
                        Screen.WebpTools.Type.WebpToJxl(
                            (component.type as? Screen.WebpTools.Type.WebpToJxl)
                                ?.webpUris
                                ?.plus(uris)
                                ?.distinct()
                        )
                    )
                }
            }
        }
    )

    val pickMultipleWebpToMergeLauncher = rememberFilePicker(
        mimeType = MimeType.Webp,
        onSuccess = { list: List<Uri> ->
            list.filter(Uri::isWebp).let { uris ->
                if (uris.isNotEmpty()) {
                    component.setType(Screen.WebpTools.Type.MergeWebp(uris.distinct()))
                }
            }
        }
    )

    val saveWebpLauncher = rememberFileCreator(
        mimeType = MimeType.Webp,
        onSuccess = component::saveWebpTo
    )

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    val isPortrait by isPortraitOrientationAsState()

    AdaptiveLayoutScreen(
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = when (val type = component.type) {
                    null -> stringResource(R.string.webp_tools)
                    else -> stringResource(type.title)
                },
                input = component.type,
                isLoading = component.isLoading,
                size = null
            )
        },
        onGoBack = onBack,
        topAppBarPersistentActions = {
            if (component.type == null) TopAppBarEmoji()
            val pagesSize by remember(component.imageFrames, component.convertedImageUris) {
                derivedStateOf {
                    component.imageFrames.getFramePositions(component.convertedImageUris.size).size
                }
            }
            val isWebpToImage = component.type is Screen.WebpTools.Type.WebpToImage
            AnimatedVisibility(
                visible = isWebpToImage && pagesSize != component.convertedImageUris.size,
                enter = fadeIn() + scaleIn() + expandHorizontally(),
                exit = fadeOut() + scaleOut() + shrinkHorizontally()
            ) {
                EnhancedIconButton(
                    onClick = component::selectAllConvertedImages
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SelectAll,
                        contentDescription = "Select All"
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
                visible = isWebpToImage && pagesSize != 0
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    pagesSize.takeIf { it != 0 }?.let {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = it.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    EnhancedIconButton(
                        onClick = component::clearConvertedImagesSelection
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                }
            }
        },
        actions = {
            var editSheetData by remember {
                mutableStateOf(listOf<Uri>())
            }
            ShareButton(
                enabled = !component.isLoading && component.canSave,
                onShare = component::performSharing,
                onEdit = {
                    component.cacheImages {
                        editSheetData = it
                    }
                }
            )
            ProcessImagesPreferenceSheet(
                uris = editSheetData,
                visible = editSheetData.isNotEmpty(),
                onDismiss = {
                    editSheetData = emptyList()
                },
                onNavigate = component.onNavigate
            )
        },
        imagePreview = {
            AnimatedContent(
                targetState = component.isLoading to component.type
            ) { (loading, type) ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (loading) {
                        Modifier.padding(32.dp)
                    } else Modifier
                ) {
                    if (loading || type == null) {
                        EnhancedLoadingIndicator()
                    } else {
                        when (type) {
                            is Screen.WebpTools.Type.WebpToImage -> {
                                ImagesPreviewWithSelection(
                                    imageUris = component.convertedImageUris,
                                    imageFrames = component.imageFrames,
                                    onFrameSelectionChange = component::updateWebpFrames,
                                    isPortrait = isPortrait,
                                    isLoadingImages = component.isLoadingWebpImages
                                )
                            }

                            is Screen.WebpTools.Type.WebpToGif -> {
                                UrisPreview(
                                    modifier = Modifier.urisPreview(isPortrait = isPortrait),
                                    uris = type.webpUris.orEmpty(),
                                    isPortrait = true,
                                    onRemoveUri = {
                                        component.setType(
                                            Screen.WebpTools.Type.WebpToGif(
                                                type.webpUris?.minus(it)
                                            )
                                        )
                                    },
                                    onAddUris = addWebpsToGifLauncher::pickFile
                                )
                            }

                            is Screen.WebpTools.Type.WebpToApng -> {
                                UrisPreview(
                                    modifier = Modifier.urisPreview(isPortrait = isPortrait),
                                    uris = type.webpUris.orEmpty(),
                                    isPortrait = true,
                                    onRemoveUri = {
                                        component.setType(
                                            Screen.WebpTools.Type.WebpToApng(
                                                type.webpUris?.minus(it)
                                            )
                                        )
                                    },
                                    onAddUris = addWebpsToApngLauncher::pickFile
                                )
                            }

                            is Screen.WebpTools.Type.WebpToJxl -> {
                                UrisPreview(
                                    modifier = Modifier.urisPreview(isPortrait = isPortrait),
                                    uris = type.webpUris.orEmpty(),
                                    isPortrait = true,
                                    onRemoveUri = {
                                        component.setType(
                                            Screen.WebpTools.Type.WebpToJxl(
                                                type.webpUris?.minus(it)
                                            )
                                        )
                                    },
                                    onAddUris = addWebpsToJxlLauncher::pickFile
                                )
                            }

                            is Screen.WebpTools.Type.ImageToWebp -> Unit
                            is Screen.WebpTools.Type.MergeWebp -> Unit
                        }
                    }
                }
            }
        },
        placeImagePreview = component.type !is Screen.WebpTools.Type.ImageToWebp &&
                component.type !is Screen.WebpTools.Type.MergeWebp,
        showImagePreviewAsStickyHeader = false,
        autoClearFocus = false,
        controls = {
            when (val type = component.type) {
                is Screen.WebpTools.Type.WebpToImage -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    ImageFormatSelector(
                        value = component.imageFormat,
                        onValueChange = component::setImageFormat,
                        entries = ImageFormatGroup.alphaContainedEntries
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QualitySelector(
                        imageFormat = component.imageFormat,
                        quality = component.params.quality,
                        onQualityChange = component::setQuality
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                is Screen.WebpTools.Type.ImageToWebp -> {
                    val addImagesToPdfPicker =
                        rememberImagePicker(onSuccess = component::addImageToUris)

                    Spacer(modifier = Modifier.height(16.dp))
                    ImageReorderCarousel(
                        images = type.imageUris,
                        onReorder = component::reorderImageUris,
                        onNeedToAddImage = addImagesToPdfPicker::pickImage,
                        onNeedToRemoveImageAt = component::removeImageAt,
                        onNavigate = component.onNavigate
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    WebpParamsSelector(
                        value = component.params,
                        onValueChange = component::updateParams
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                is Screen.WebpTools.Type.WebpToGif -> {
                    QualitySelector(
                        imageFormat = ImageFormat.Gif,
                        quality = component.gifQuality,
                        onQualityChange = component::setGifQuality
                    )
                }

                is Screen.WebpTools.Type.WebpToApng -> Unit

                is Screen.WebpTools.Type.WebpToJxl -> {
                    QualitySelector(
                        imageFormat = ImageFormat.Jxl.Lossy,
                        quality = component.jxlQuality,
                        onQualityChange = component::setJxlQuality
                    )
                }

                is Screen.WebpTools.Type.MergeWebp -> {
                    AnimationMergeControls(
                        uris = type.webpUris.orEmpty(),
                        mimeType = MimeType.Webp,
                        clipsOrderTitle = stringResource(R.string.animation_clips_order),
                        outputFormat = ImageFormat.Webp.Lossy,
                        params = component.mergeParams,
                        itemFor = component::mergeItem,
                        isValidUri = Uri::isWebp,
                        onAddUris = component::addMergeUris,
                        onReorder = component::reorderMergeUris,
                        onRemoveAt = component::removeMergeUriAt,
                        onUpdateItem = component::updateMergeItem,
                        onUpdateParams = component::updateMergeParams,
                        onNavigate = component.onNavigate,
                        rifeModel = component.rifeModel
                    )
                }

                null -> Unit
            }
        },
        contentPadding = animateDpAsState(
            if (component.type == null) 12.dp
            else 20.dp
        ).value,
        buttons = { actions ->
            val filenameSelectionData = remember(
                component.type,
                component.imageFormat,
                component.imageFrames,
                component.convertedImageUris
            ) {
                component.getFilenameSelectionData()
            }
            val saveBitmaps: (oneTimeSaveLocationUri: String?) -> Unit = {
                component.saveBitmaps(
                    oneTimeSaveLocationUri = it,
                    onWebpSaveResult = saveWebpLauncher::make
                )
            }
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }
            var showOneTimeImagePickingDialog by rememberSaveable {
                mutableStateOf(false)
            }
            BottomButtonsBlock(
                isNoData = component.type == null,
                onSecondaryButtonClick = {
                    when (component.type) {
                        is Screen.WebpTools.Type.WebpToImage -> pickSingleWebpLauncher.pickFile()
                        is Screen.WebpTools.Type.WebpToGif -> pickMultipleWebpToGifLauncher.pickFile()
                        is Screen.WebpTools.Type.WebpToApng -> pickMultipleWebpToApngLauncher.pickFile()
                        is Screen.WebpTools.Type.WebpToJxl -> pickMultipleWebpToJxlLauncher.pickFile()
                        is Screen.WebpTools.Type.MergeWebp -> pickMultipleWebpToMergeLauncher.pickFile()
                        else -> imagePicker.pickImage()
                    }
                },
                isPrimaryButtonVisible = component.canSave,
                onPrimaryButtonClick = {
                    saveBitmaps(null)
                },
                onPrimaryButtonLongClick = {
                    if (component.type is Screen.WebpTools.Type.ImageToWebp) {
                        saveBitmaps(null)
                    } else showFolderSelectionDialog = true
                },
                actions = {
                    if (isPortrait) actions()
                },
                showNullDataButtonAsContainer = true,
                onSecondaryButtonLongClick = if (component.type is Screen.WebpTools.Type.ImageToWebp || component.type == null) {
                    {
                        showOneTimeImagePickingDialog = true
                    }
                } else null
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = saveBitmaps,
                filenameSelectionData = filenameSelectionData
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Multiple,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        insetsForNoData = WindowInsets(0),
        noDataControls = {
            val types = remember {
                Screen.WebpTools.Type.entries
            }
            val preference1 = @Composable {
                PreferenceItem(
                    title = stringResource(types[0].title),
                    subtitle = stringResource(types[0].subtitle),
                    startIcon = types[0].icon,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = imagePicker::pickImage
                )
            }
            val preference2 = @Composable {
                PreferenceItem(
                    title = stringResource(types[1].title),
                    subtitle = stringResource(types[1].subtitle),
                    startIcon = types[1].icon,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = pickSingleWebpLauncher::pickFile
                )
            }
            val preference3 = @Composable {
                PreferenceItem(
                    title = stringResource(types[2].title),
                    subtitle = stringResource(types[2].subtitle),
                    startIcon = types[2].icon,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = pickMultipleWebpToGifLauncher::pickFile
                )
            }
            val preference4 = @Composable {
                PreferenceItem(
                    title = stringResource(types[3].title),
                    subtitle = stringResource(types[3].subtitle),
                    startIcon = types[3].icon,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = pickMultipleWebpToApngLauncher::pickFile
                )
            }
            val preference5 = @Composable {
                PreferenceItem(
                    title = stringResource(types[4].title),
                    subtitle = stringResource(types[4].subtitle),
                    startIcon = types[4].icon,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = pickMultipleWebpToJxlLauncher::pickFile
                )
            }
            val preference6 = @Composable {
                PreferenceItem(
                    title = stringResource(types[5].title),
                    subtitle = stringResource(types[5].subtitle),
                    startIcon = types[5].icon,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = pickMultipleWebpToMergeLauncher::pickFile
                )
            }

            if (isPortrait) {
                Column {
                    preference1()
                    Spacer(modifier = Modifier.height(8.dp))
                    preference2()
                    Spacer(modifier = Modifier.height(8.dp))
                    preference3()
                    Spacer(modifier = Modifier.height(8.dp))
                    preference4()
                    Spacer(modifier = Modifier.height(8.dp))
                    preference5()
                    Spacer(modifier = Modifier.height(8.dp))
                    preference6()
                }
            } else {
                val direction = LocalLayoutDirection.current
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.padding(
                            WindowInsets.displayCutout.asPaddingValues().let {
                                PaddingValues(
                                    start = it.calculateStartPadding(direction),
                                    end = it.calculateEndPadding(direction)
                                )
                            }
                        )
                    ) {
                        preference1.withModifier(modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        preference2.withModifier(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        preference3.withModifier(modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        preference4.withModifier(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        preference5.withModifier(modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        preference6.withModifier(modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        canShowScreenData = component.type != null
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.left,
        onCancelLoading = component::cancelSaving
    )

    ExitWithoutSavingDialog(
        onExit = component::clearAll,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}
