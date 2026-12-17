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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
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
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.ImageReset
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ResetDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.FileNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.UrisPreview
import com.t8rin.imagetoolbox.core.ui.widget.image.urisPreview
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.components.SvgOptimizerParamsSelector
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.screenLogic.SvgOptimizerComponent

@Composable
fun SvgOptimizerContent(
    component: SvgOptimizerComponent
) {
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    val picker = rememberFilePicker(
        mimeType = MimeType.Svg,
        onSuccess = component::setUris
    )
    val addFilesPicker = rememberFilePicker(
        mimeType = MimeType.Svg,
        onSuccess = component::addUris
    )
    var editSheetData by remember { mutableStateOf(emptyList<Uri>()) }

    AutoFilePicker(
        onAutoPick = picker::pickFile,
        isPickedAlready = !component.initialUris.isNullOrEmpty()
    )

    val isPortrait by isPortraitOrientationAsState()

    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    AdaptiveLayoutScreen(
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            Text(
                text = stringResource(R.string.svg_optimizer),
                modifier = Modifier.marquee()
            )
        },
        topAppBarPersistentActions = {
            if (component.uris.isEmpty()) {
                TopAppBarEmoji()
            } else {
                EnhancedIconButton(
                    enabled = component.params != SvgOptimizerParams.Default,
                    onClick = { showResetDialog = true }
                ) {
                    Icon(Icons.Rounded.ImageReset, null)
                }
            }
        },
        onGoBack = onBack,
        actions = {
            if (!isPortrait) {
                UndoRedoButtons(
                    canUndo = component.canUndo,
                    canRedo = component.canRedo,
                    onUndo = component::undo,
                    onRedo = component::redo,
                    modifier = Modifier.padding(2.dp)
                )
            }
            ShareButton(
                onShare = component::performSharing,
                onEdit = if (component.params.output == SvgOptimizerParams.Output.Svg) {
                    { component.prepareForSharing { editSheetData = it } }
                } else null,
                enabled = component.params.isValid && !component.isSaving && component.uris.isNotEmpty()
            )
            if (isPortrait) {
                UndoRedoButtons(
                    canUndo = component.canUndo,
                    canRedo = component.canRedo,
                    onUndo = component::undo,
                    onRedo = component::redo,
                    modifier = Modifier.padding(2.dp)
                )
            }
        },
        imagePreview = {
            UrisPreview(
                modifier = Modifier.urisPreview(isPortrait = isPortrait),
                uris = component.uris,
                isPortrait = true,
                onRemoveUri = component::removeUri,
                onAddUris = addFilesPicker::pickFile,
                onNavigate = component.onNavigate
            )
        },
        showImagePreviewAsStickyHeader = false,
        noDataControls = {
            FileNotPickedWidget(
                onPickFile = picker::pickFile,
                text = stringResource(R.string.pick_files_to_start)
            )
        },
        controls = {
            SvgOptimizerParamsSelector(
                value = component.params,
                onValueChange = component::updateParams
            )
        },
        buttons = { actions ->
            var showFolderSelectionDialog by rememberSaveable { mutableStateOf(false) }
            BottomButtonsBlock(
                isNoData = component.uris.isEmpty(),
                showNullDataButtonAsContainer = true,
                secondaryButtonIcon = Icons.Rounded.FileOpen,
                secondaryButtonText = stringResource(R.string.pick_files),
                onSecondaryButtonClick = picker::pickFile,
                isPrimaryButtonVisible = component.uris.isNotEmpty(),
                isPrimaryButtonEnabled = component.params.isValid && !component.isSaving,
                onPrimaryButtonClick = { component.save(null) },
                onPrimaryButtonLongClick = { showFolderSelectionDialog = true },
                actions = { if (isPortrait) actions() }
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = component::save,
                filenameSelectionData = component.getFilenameSelectionData()
            )
        },
        canShowScreenData = component.uris.isNotEmpty()
    )

    ProcessImagesPreferenceSheet(
        uris = editSheetData,
        visible = editSheetData.isNotEmpty(),
        onDismiss = { editSheetData = emptyList() },
        onNavigate = component.onNavigate
    )

    ResetDialog(
        visible = showResetDialog,
        onDismiss = { showResetDialog = false },
        title = stringResource(R.string.reset_properties),
        text = stringResource(R.string.reset_properties_sub),
        onReset = {
            component.updateParams(SvgOptimizerParams.Default)
        }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.uris.size,
        onCancelLoading = component::cancelSaving
    )
}