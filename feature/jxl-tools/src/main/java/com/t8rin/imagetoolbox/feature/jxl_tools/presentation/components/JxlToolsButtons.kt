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

package com.t8rin.imagetoolbox.feature.jxl_tools.presentation.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.ImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedChip
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.JxlToolsScreen
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.screenLogic.JxlToolsComponent

@Composable
internal fun JxlToolsButtons(
    component: JxlToolsComponent,
    actions: @Composable RowScope.() -> Unit,
    onPickImage: () -> Unit,
    imagePicker: ImagePicker
) {
    val settingsState = LocalSettingsState.current
    val uris = when (val type = component.type) {
        is JxlToolsScreen.Type.JpegToJxl -> type.jpegImageUris
        is JxlToolsScreen.Type.JxlToJpeg -> type.jxlImageUris
        is JxlToolsScreen.Type.ImageToJxl -> type.imageUris
        is JxlToolsScreen.Type.JxlToImage -> listOfNotNull(type.jxlUri)
        is JxlToolsScreen.Type.JxlToGif -> type.jxlUris
        is JxlToolsScreen.Type.JxlToApng -> type.jxlUris
        is JxlToolsScreen.Type.JxlToWebp -> type.jxlUris
        is JxlToolsScreen.Type.MergeJxl -> type.jxlUris
        null -> null
    } ?: emptyList()
    val filenameSelectionData = remember(component.type) {
        component.getFilenameSelectionData()
    }

    val save: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.save(
            oneTimeSaveLocationUri = it
        )
    }
    var showFolderSelectionDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showOneTimeImagePickingDialog by rememberSaveable {
        mutableStateOf(false)
    }
    val isOverwriteBlocked =
        component.type?.isAvailableWith(settingsState.filenameBehavior) == false

    BottomButtonsBlock(
        isNoData = component.type == null,
        onSecondaryButtonClick = onPickImage,
        isPrimaryButtonVisible = component.canSave,
        onPrimaryButtonClick = {
            save(null)
        },
        onPrimaryButtonLongClick = {
            showFolderSelectionDialog = true
        },
        isPrimaryButtonEnabled = !isOverwriteBlocked,
        onDisabledPrimaryButtonClick = ::showOverwriteFormatWarning,
        actions = {
            if (component.type is JxlToolsScreen.Type.JxlToImage) {
                actions()
            } else {
                EnhancedChip(
                    selected = true,
                    onClick = null,
                    selectedColor = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Text(uris.size.toString())
                }
            }
        },
        showNullDataButtonAsContainer = true,
        onSecondaryButtonLongClick = if (component.type is JxlToolsScreen.Type.ImageToJxl || component.type == null) {
            {
                showOneTimeImagePickingDialog = true
            }
        } else null
    )
    OneTimeSaveLocationSelectionDialog(
        visible = showFolderSelectionDialog,
        onDismiss = { showFolderSelectionDialog = false },
        onSaveRequest = save,
        filenameSelectionData = filenameSelectionData,
        hasOriginalUri = component.type !is JxlToolsScreen.Type.ImageToJxl
    )
    OneTimeImagePickingDialog(
        onDismiss = { showOneTimeImagePickingDialog = false },
        picker = Picker.Multiple,
        imagePicker = imagePicker,
        visible = showOneTimeImagePickingDialog
    )
}
