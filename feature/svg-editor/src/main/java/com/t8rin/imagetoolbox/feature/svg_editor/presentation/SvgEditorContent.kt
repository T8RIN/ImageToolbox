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

package com.t8rin.imagetoolbox.feature.svg_editor.presentation

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Code
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.RebaseEdit
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageViewerError
import com.t8rin.imagetoolbox.core.ui.widget.image.SimplePicture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.CodeTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.svg_editor.presentation.screenLogic.SvgEditorComponent

@Composable
fun SvgEditorContent(component: SvgEditorComponent) {
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var editSheetData by remember { mutableStateOf(emptyList<Uri>()) }

    val picker = rememberFilePicker(
        mimeType = MimeType.Svg,
        onSuccess = component::openSvg
    )
    val saver = rememberFileCreator(
        mimeType = MimeType.Svg,
        onSuccess = component::saveSvg
    )
    val isPortrait by isPortraitOrientationAsState()
    val hasDocument = component.hasDocument

    AdaptiveLayoutScreen(
        title = {
            Text(
                text = stringResource(R.string.svg_editor),
                modifier = Modifier.marquee()
            )
        },
        onGoBack = {
            if (component.haveChanges) showExitDialog = true
            else component.onGoBack()
        },
        shouldDisableBackHandler = !component.haveChanges,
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
                enabled = component.canSave,
                onShare = component::shareSvg,
                onEdit = { component.cacheSvg { editSheetData = listOf(it) } }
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
        topAppBarPersistentActions = {
            if (hasDocument) {
                ZoomButton(
                    onClick = { showZoomSheet = true },
                    visible = component.previewBitmap != null
                )
            } else TopAppBarEmoji()
        },
        imagePreview = {
            AnimatedContent(
                targetState = component.previewBitmap to (component.previewError != null),
                contentKey = { (bitmap, isError) -> (bitmap != null) to isError },
                contentAlignment = Alignment.Center,
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { (bitmap, isError) ->
                if (isError) ImageViewerError()
                else SimplePicture(bitmap = bitmap)
            }
        },
        controls = {
            Column(
                modifier = Modifier.container(
                    shape = ShapeDefaults.large,
                    resultPadding = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TitleItem(
                    text = stringResource(R.string.code_preview_code),
                    subtitle = component.filename,
                    icon = Icons.Rounded.Code,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                CodeTextField(
                    value = component.source,
                    onValueChange = component::updateSource,
                    language = "xml",
                    hint = stringResource(R.string.code_preview_code_hint),
                    isError = component.previewError != null,
                    supportingText = component.previewError?.let { message -> { Text(message) } }
                )
            }
        },
        enableNoDataScroll = false,
        noDataControls = {
            val cutout = WindowInsets.displayCutout.asPaddingValues()
            val direction = LocalLayoutDirection.current
            LazyVerticalStaggeredGrid(
                modifier = Modifier.fillMaxHeight(),
                columns = StaggeredGridCells.Adaptive(300.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalItemSpacing = 12.dp,
                contentPadding = PaddingValues(
                    top = 12.dp,
                    bottom = 12.dp + WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding(),
                    start = 12.dp + cutout.calculateStartPadding(direction),
                    end = 12.dp + cutout.calculateEndPadding(direction)
                ),
                flingBehavior = enhancedFlingBehavior()
            ) {
                item {
                    PreferenceItem(
                        onClick = picker::pickFile,
                        startIcon = Icons.Outlined.FileOpen,
                        title = stringResource(R.string.pick_file),
                        subtitle = stringResource(R.string.svg_editor_sub),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    PreferenceItem(
                        onClick = component::createSvg,
                        startIcon = Icons.Outlined.RebaseEdit,
                        title = stringResource(R.string.create_new),
                        subtitle = stringResource(R.string.create_svg_sub),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        buttons = { actions ->
            BottomButtonsBlock(
                isNoData = !hasDocument,
                secondaryButtonIcon = Icons.Rounded.FileOpen,
                secondaryButtonText = stringResource(R.string.pick_file),
                onSecondaryButtonClick = picker::pickFile,
                isPrimaryButtonEnabled = component.canSave,
                onPrimaryButtonClick = { saver.make(component.filename) },
                actions = { if (isPortrait) actions() },
                showNullDataButtonAsContainer = true,
                drawBothStrokes = true
            )
        },
        canShowScreenData = hasDocument,
        isLoading = component.isImageLoading
    )

    ProcessImagesPreferenceSheet(
        uris = editSheetData,
        visible = editSheetData.isNotEmpty(),
        onDismiss = { editSheetData = emptyList() },
        onNavigate = component.onNavigate
    )
    ZoomModalSheet(
        data = component.previewBitmap,
        visible = showZoomSheet,
        onDismiss = { showZoomSheet = false }
    )
    ExitWithoutSavingDialog(
        visible = showExitDialog,
        onDismiss = { showExitDialog = false },
        onExit = component.onGoBack
    )
    LoadingDialog(
        visible = component.isSaving || (hasDocument && component.isImageLoading),
        isForSaving = component.isSaving,
        canCancel = false
    )
}