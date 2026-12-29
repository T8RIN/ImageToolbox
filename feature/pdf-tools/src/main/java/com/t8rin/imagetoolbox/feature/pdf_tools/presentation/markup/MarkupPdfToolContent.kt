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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.model.pt
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.Pdf
import com.t8rin.imagetoolbox.core.resources.icons.Redo
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.resources.icons.Undo
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveBottomScaffoldLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.EraseModeButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.PagerScrollPanel
import com.t8rin.imagetoolbox.core.ui.widget.buttons.PanModeButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.AlphaSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.MagnifierEnabledSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.PasswordRequestDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.FileNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.saver.ColorSaver
import com.t8rin.imagetoolbox.core.ui.widget.saver.GradientGeometrySaver
import com.t8rin.imagetoolbox.core.ui.widget.saver.GradientPaletteSaver
import com.t8rin.imagetoolbox.core.ui.widget.saver.OffsetSaver
import com.t8rin.imagetoolbox.core.ui.widget.saver.PtSaver
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.ui.widget.value.ValueDialog
import com.t8rin.imagetoolbox.feature.draw.domain.DrawMode
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawColorSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawPathModeSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.LineWidthSelector
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageEdits
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.components.PdfMarkupCanvas
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.components.PdfMarkupModeSelector
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.components.PdfMarkupTextDialog
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.screenLogic.MarkupPdfToolComponent
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MarkupPdfToolContent(
    component: MarkupPdfToolComponent
) {
    val settings = LocalSettingsState.current
    val isPortrait by isPortraitOrientationAsState()
    val scope = rememberCoroutineScope()
    val page = component.page
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var replacement by rememberSaveable { mutableStateOf<Uri?>(null) }
    var input by rememberSaveable(
        component.uri,
        component.pageIndex,
        stateSaver = OffsetSaver
    ) {
        mutableStateOf(null)
    }

    var panEnabled by rememberSaveable { mutableStateOf(false) }
    var erasing by rememberSaveable { mutableStateOf(false) }
    var strokeWidth by rememberSaveable(stateSaver = PtSaver) {
        mutableStateOf(settings.defaultDrawLineWidth.pt)
    }
    var drawColor by rememberSaveable(stateSaver = ColorSaver) {
        mutableStateOf(settings.defaultDrawColor)
    }
    var gradientPalette by rememberSaveable(stateSaver = GradientPaletteSaver) {
        mutableStateOf(GradientPalette.SoftRainbow)
    }
    var gradientGeometry by rememberSaveable(stateSaver = GradientGeometrySaver) {
        mutableStateOf(GradientGeometry())
    }
    var gradientLength by rememberSaveable { mutableFloatStateOf(1f) }
    var isGradientMirrored by rememberSaveable { mutableStateOf(false) }
    var isGradientEnabled by rememberSaveable { mutableStateOf(false) }
    var alpha by rememberSaveable { mutableStateOf<Float?>(null) }

    val drawMode = component.drawMode
    val drawPathMode = component.drawPathMode
    val isText = drawMode == PdfMarkupMode.Text && !erasing
    val opacity = alpha ?: drawMode.initialAlpha(settings.defaultDrawAlpha)
    val color = drawColor.copy(alpha = opacity).toArgb()

    val filePicker = rememberFilePicker(
        mimeType = MimeType.Pdf,
        onSuccess = { uri: Uri ->
            if (component.haveChanges && uri != component.uri) replacement = uri
            else component.setUri(uri)
        }
    )
    val saveLauncher = rememberFileCreator(
        mimeType = component.mimeType,
        onSuccess = component::saveTo
    )

    AutoFilePicker(
        onAutoPick = filePicker::launch,
        isPickedAlready = component.initialUri != null
    )

    val secondaryControls = @Composable {
        PanModeButton(
            selected = panEnabled,
            onClick = { panEnabled = !panEnabled }
        )
        if (isPortrait) {
            UndoRedoButtons(
                canUndo = component.canUndo,
                canRedo = component.canRedo,
                onUndo = component::undo,
                onRedo = component::redo
            )
        } else {
            EnhancedIconButton(
                onClick = component::undo,
                enabled = component.canUndo
            ) {
                Icon(Icons.Rounded.Undo, null)
            }
            EnhancedIconButton(
                onClick = component::redo,
                enabled = component.canRedo
            ) {
                Icon(Icons.Rounded.Redo, null)
            }
        }
        EraseModeButton(
            selected = erasing,
            enabled = !panEnabled,
            onClick = { erasing = !erasing }
        )
    }

    AdaptiveBottomScaffoldLayoutScreen(
        isLoading = component.isImageLoading,
        autoClearFocus = false,
        title = {
            TopAppBarTitle(
                title = stringResource(R.string.pdf_markup),
                input = component.uri,
                isLoading = component.isImageLoading,
                size = null
            )
        },
        onGoBack = {
            if (component.haveChanges) showExitDialog = true
            else component.onGoBack()
        },
        shouldDisableBackHandler = !component.haveChanges,
        actions = { secondaryControls() },
        topAppBarPersistentActions = { scaffoldState ->
            if (page == null) TopAppBarEmoji()
            else {
                if (isPortrait) {
                    EnhancedIconButton(
                        onClick = {
                            scope.launch {
                                val sheet = scaffoldState.bottomSheetState
                                if (sheet.currentValue == SheetValue.Expanded) sheet.partialExpand()
                                else sheet.expand()
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Tune, null)
                    }
                }
                var editSheetData by remember { mutableStateOf(emptyList<Uri>()) }
                ShareButton(
                    onShare = {
                        component.performSharing(
                            onSuccess = AppToastHost::showConfetti,
                            onFailure = AppToastHost::showFailureToast
                        )
                    },
                    onEdit = {
                        component.prepareForSharing(
                            onSuccess = { editSheetData = it },
                            onFailure = AppToastHost::showFailureToast
                        )
                    },
                    dialogTitle = "PDF",
                    dialogIcon = Icons.Outlined.Pdf
                )
                ProcessImagesPreferenceSheet(
                    uris = editSheetData,
                    visible = editSheetData.isNotEmpty(),
                    onDismiss = { editSheetData = emptyList() },
                    extraDataType = component.extraDataType,
                    onNavigate = component.onNavigate
                )
                EnhancedIconButton(
                    enabled = !component.isImageLoading && component.pageIndex in component.edits,
                    onClick = component::clearPage
                ) {
                    Icon(Icons.Outlined.Delete, null)
                }
            }
        },
        mainContent = {
            if (page != null) {
                val density = LocalDensity.current
                val cutout = WindowInsets.displayCutout.only(WindowInsetsSides.Start)
                var selectorHeight by remember { mutableStateOf(0.dp) }

                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = component.uri to page,
                        contentKey = { it.first to it.second.index },
                        transitionSpec = { fadeIn() togetherWith fadeOut() }
                    ) { [_, current] ->
                        PdfMarkupCanvas(
                            modifier = Modifier
                                .windowInsetsPadding(cutout)
                                .padding(bottom = if (current.pageCount > 1) selectorHeight else 0.dp)
                                .padding(16.dp),
                            page = current,
                            edits = { component.edits[current.index] ?: PdfPageEdits() },
                            mode = drawMode,
                            pathMode = if (drawMode.supportsPath) drawPathMode else DrawPathMode.Free,
                            gradientPalette = gradientPalette.takeIf {
                                drawMode.supportsPath && isGradientEnabled && !erasing
                            },
                            gradientGeometry = gradientGeometry,
                            gradientLength = gradientLength,
                            isGradientMirrored = isGradientMirrored,
                            color = color,
                            width = strokeWidth.value,
                            panEnabled = panEnabled || component.isImageLoading,
                            erasing = erasing,
                            onTextInput = { input = it },
                            onAddMark = component::addMark,
                            onUpdate = component::updatePage
                        )
                    }
                    AnimatedVisibility(
                        visible = page.pageCount > 1,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(cutout)
                            .onSizeChanged {
                                selectorHeight = with(density) { it.height.toDp() }
                            },
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        ProvideContainerDefaults(
                            color = if (isPortrait) null else MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            PdfMarkupPageSelector(
                                currentPage = { component.targetPage },
                                pageCount = page.pageCount,
                                onPageChange = component::selectPage
                            )
                        }
                    }
                }
            }
        },
        controls = {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isPortrait) {
                    Row(
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .container(shape = ShapeDefaults.circle)
                    ) {
                        secondaryControls()
                    }
                }
                DrawColorSelector(
                    modifier = Modifier.fillMaxWidth(),
                    value = drawColor,
                    onValueChange = { drawColor = it },
                    allowGradient = drawMode.supportsPath,
                    gradientPalette = gradientPalette,
                    onGradientPaletteChange = { gradientPalette = it },
                    gradientGeometry = gradientGeometry,
                    onGradientGeometryChange = { gradientGeometry = it },
                    showFillGradientGeometry = drawMode.supportsPath && drawPathMode.isFilled,
                    gradientLength = gradientLength,
                    onGradientLengthChange = { gradientLength = it },
                    isGradientMirrored = isGradientMirrored,
                    onGradientMirroredChange = { isGradientMirrored = it },
                    isGradientEnabled = isGradientEnabled && drawMode.supportsPath,
                    onGradientEnabledChange = { isGradientEnabled = it }
                )
                AnimatedVisibility(
                    visible = erasing || when (drawMode) {
                        PdfMarkupMode.Highlight -> page?.words?.isEmpty() == true
                        PdfMarkupMode.Underline, PdfMarkupMode.Strikeout -> false
                        else -> isText || drawPathMode.canChangeStrokeWidth
                    },
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LineWidthSelector(
                        modifier = Modifier.fillMaxWidth(),
                        title = stringResource(if (isText) R.string.font_size else R.string.line_width),
                        value = strokeWidth.value,
                        onValueChange = { strokeWidth = it.pt }
                    )
                }
                AlphaSelector(
                    value = opacity,
                    onValueChange = { alpha = it },
                    modifier = Modifier.fillMaxWidth()
                )
                PdfMarkupModeSelector(
                    value = drawMode,
                    onValueChange = {
                        panEnabled = false
                        erasing = false
                        component.updateDrawMode(it)
                    }
                )
                AnimatedVisibility(
                    visible = drawMode.supportsPath,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DrawPathModeSelector(
                        modifier = Modifier.fillMaxWidth(),
                        value = drawPathMode,
                        onValueChange = {
                            panEnabled = false
                            erasing = false
                            component.updateDrawPathMode(it)
                        },
                        values = remember {
                            DrawPathMode.entries.filterNot {
                                it is DrawPathMode.FloodFill || it is DrawPathMode.Spray
                            }
                        },
                        drawMode = if (drawMode == PdfMarkupMode.Marker) {
                            DrawMode.Highlighter
                        } else DrawMode.Pen
                    )
                }
                MagnifierEnabledSelector(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    shape = ShapeDefaults.extraLarge
                )
            }
        },
        buttons = { actions ->
            BottomButtonsBlock(
                isNoData = page == null,
                secondaryButtonIcon = Icons.Rounded.FileOpen,
                secondaryButtonText = stringResource(R.string.pick_file),
                onSecondaryButtonClick = filePicker::launch,
                onPrimaryButtonClick = { saveLauncher.make(component.createTargetFilename()) },
                actions = { if (isPortrait) actions() },
                drawBothStrokes = true
            )
        },
        noDataControls = {
            FileNotPickedWidget(
                text = stringResource(R.string.pick_file_to_start),
                onPickFile = filePicker::launch
            )
        },
        canShowScreenData = page != null,
        showActionsInTopAppBar = false,
        mainContentWeight = 0.65f
    )

    if (page != null && isText) {
        PdfMarkupTextDialog(
            page = page,
            edits = component.pageEdits,
            color = color,
            width = strokeWidth.value,
            position = input,
            onUpdate = component::updatePage,
            onDismiss = { input = null }
        )
    }

    LoadingDialog(
        visible = component.isSaving,
        onCancelLoading = component::cancelSaving
    )

    PasswordRequestDialog(
        isVisible = component.showPasswordRequestDialog,
        onDismiss = component::dismissPassword,
        onFillPassword = {
            component.setPassword(it)
            component.setUri(component.uri)
        }
    )

    val nextUri = replacement
    ExitWithoutSavingDialog(
        visible = showExitDialog || nextUri != null,
        onDismiss = {
            showExitDialog = false
            replacement = null
        },
        onExit = {
            if (nextUri == null) component.onGoBack()
            else {
                replacement = null
                component.setUri(nextUri)
            }
        }
    )
}

@Composable
private fun PdfMarkupPageSelector(
    currentPage: () -> Int,
    pageCount: Int,
    onPageChange: (Int) -> Unit
) {
    var showPageDialog by rememberSaveable { mutableStateOf(false) }

    PagerScrollPanel(
        modifier = Modifier
            .padding(bottom = 16.dp)
            .width(208.dp),
        currentPage = currentPage,
        pageCount = pageCount,
        onPageChange = onPageChange,
        onPageClick = { showPageDialog = true }
    )
    ValueDialog(
        title = stringResource(R.string.page),
        valueRange = 1f..pageCount.toFloat(),
        valueState = (currentPage() + 1).toString(),
        expanded = showPageDialog,
        onDismiss = { showPageDialog = false },
        onValueUpdate = { onPageChange(it.toInt() - 1) },
        valueTransformation = { it.roundToInt() }
    )
}