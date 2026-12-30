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

package com.t8rin.imagetoolbox.feature.widgets.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Add
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.LauncherControls
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.PhotoCollectionControls
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.PhotoShapeSheet
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.WidgetPreview
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.WidgetStyleControls
import com.t8rin.imagetoolbox.feature.widgets.presentation.screenLogic.WidgetComponent
import kotlinx.coroutines.delay

@Composable
internal fun WidgetConfigurationContent(
    component: WidgetComponent,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTool by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedPhoto by rememberSaveable { mutableStateOf<Int?>(null) }
    var append by rememberSaveable { mutableStateOf(false) }

    val isPortrait by isPortraitOrientationAsState()
    val config = component.config
    val isPhoto = config.layout.hasPhoto
    val isLoading = component.isLoading || component.isImageLoading
    val canShowScreenData = if (isPhoto) component.photos.isNotEmpty() else !component.isLoading
    val picker = if (config.layout.multiplePhotos) Picker.Multiple else Picker.Single

    val imagePicker = if (isPhoto) {
        rememberImagePicker(picker = picker) {
            component.selectPhotos(
                uris = it,
                append = append
            )
        }
    } else null

    val pickImage: () -> Unit = {
        append = false
        imagePicker?.pickImage()
    }

    val selectPhoto: (Int) -> Unit = {
        if (config.layout == WidgetLayout.Slideshow) component.selectSlide(it)
        else selectedPhoto = it
    }

    if (isPhoto && !component.isLoading) {
        AutoFilePicker(
            onAutoPick = pickImage,
            isPickedAlready = canShowScreenData
        )
    }

    AdaptiveLayoutScreen(
        isLoading = isLoading,
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = stringResource(component.type.title),
                input = canShowScreenData,
                isLoading = isLoading,
                size = null
            )
        },
        onGoBack = {
            if (component.haveChanges) showExitDialog = true
            else onBack()
        },
        actions = {
            UndoRedoButtons(
                canUndo = component.canUndo && !isLoading && !component.isSaving,
                canRedo = component.canRedo && !isLoading && !component.isSaving,
                onUndo = component::undo,
                onRedo = component::redo,
                modifier = Modifier.padding(2.dp)
            )
        },
        topAppBarPersistentActions = { TopAppBarEmoji() },
        imagePreview = {
            WidgetPreview(
                config = config,
                photos = component.photos,
                slide = component.slide,
                onSelectPhoto = selectPhoto,
                onSelectTool = { selectedTool = it }
            )
        },
        controls = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (config.layout.hasTools) {
                    LauncherControls(
                        config = config,
                        canChangeLayout = component.canChangeLayout,
                        onChange = component::updateConfig,
                        selectedTool = selectedTool,
                        onSelectTool = { selectedTool = it }
                    )
                }
                if (config.layout.multiplePhotos) {
                    PhotoCollectionControls(
                        config = config,
                        photos = component.photos,
                        onChange = component::updateConfig,
                        onSelectPhoto = selectPhoto,
                        onReorder = {
                            component.selectPhotos(
                                uris = it,
                                append = false
                            )
                        },
                        onAdd = {
                            append = true
                            imagePicker?.pickImage()
                        }
                    )
                }
                WidgetStyleControls(
                    config = config,
                    onChange = component::updateConfig
                )
            }
        },
        noDataControls = {
            if (isPhoto) ImageNotPickedWidget(onPickImage = pickImage)
        },
        buttons = { actions ->
            BottomButtonsBlock(
                isNoData = !canShowScreenData,
                isSecondaryButtonVisible = isPhoto,
                onSecondaryButtonClick = pickImage,
                onSecondaryButtonLongClick = {
                    append = false
                    showOneTimeImagePickingDialog = true
                },
                onPrimaryButtonClick = onSave,
                primaryButtonIcon = if (component.isPinning) Icons.Rounded.Add else Icons.Rounded.Save,
                primaryButtonText = if (component.isPinning) stringResource(R.string.add) else "",
                isPrimaryButtonEnabled = !isLoading && !component.isSaving &&
                        (canShowScreenData && (!config.layout.hasTools || config.tools.isNotEmpty())),
                actions = { if (isPortrait) actions() }
            )
        },
        canShowScreenData = canShowScreenData
    )

    if (config.layout == WidgetLayout.PhotoGrid || config.layout == WidgetLayout.PhotoTools) {
        PhotoShapeSheet(
            config = config,
            selectedPhoto = selectedPhoto,
            onChange = component::updateConfig,
            onDismiss = { selectedPhoto = null }
        )
    }

    if (imagePicker != null) {
        OneTimeImagePickingDialog(
            onDismiss = { showOneTimeImagePickingDialog = false },
            picker = picker,
            imagePicker = imagePicker,
            visible = showOneTimeImagePickingDialog
        )
    }

    ExitWithoutSavingDialog(
        onExit = onBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    val isSaving = component.isSaving
    val showLoading by produceState(false, isSaving) {
        if (isSaving) delay(300)
        value = isSaving
    }
    LoadingDialog(
        visible = showLoading,
        onCancelLoading = component::cancelSaving
    )
}