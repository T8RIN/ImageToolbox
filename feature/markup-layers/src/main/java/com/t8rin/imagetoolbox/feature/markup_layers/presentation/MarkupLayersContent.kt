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

@file:Suppress("COMPOSE_APPLIER_CALL_MISMATCH")

package com.t8rin.imagetoolbox.feature.markup_layers.presentation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.zIndex
import com.t8rin.colors.util.roundToTwoDigits
import com.t8rin.dynamic.theme.LocalDynamicThemeState
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Archive
import com.t8rin.imagetoolbox.core.resources.icons.BackgroundColor
import com.t8rin.imagetoolbox.core.resources.icons.GridOn
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.resources.icons.Opacity
import com.t8rin.imagetoolbox.core.settings.presentation.provider.rememberAppColorTuple
import com.t8rin.imagetoolbox.core.ui.theme.outlineVariant
import com.t8rin.imagetoolbox.core.ui.theme.toColor
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.toBrush
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveBottomScaffoldLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.BackgroundColorSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.clearFocusOnTap
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.modifier.tappable
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.BackgroundCanvasSizeControls
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.Layer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.LayerResizeHandles
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.LayerSnapGuides
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.LayerSnapResult
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.MarkupLayersActions
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.MarkupLayersNoDataControls
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.MarkupLayersSideMenu
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.MarkupLayersTopAppBarActions
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.MarkupLayersUndoRedo
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.activeLayerGestures
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.BackgroundBehavior
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable

@Composable
fun MarkupLayersContent(
    component: MarkupLayersComponent
) {
    AutoContentBasedColors(component.bitmap)

    val themeState = LocalDynamicThemeState.current

    val appColorTuple = rememberAppColorTuple()
    val density = LocalDensity.current

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        when (component.backgroundBehavior) {
            !is BackgroundBehavior.None if component.haveChanges -> showExitDialog = true

            !is BackgroundBehavior.None -> {
                component.resetState()
                themeState.updateColorTuple(appColorTuple)
            }

            else -> component.onGoBack()
        }
    }

    AutoContentBasedColors(component.bitmap)

    val imagePicker = rememberImagePicker { uri: Uri ->
        component.setUri(
            uri = uri
        )
    }

    val pickImage = imagePicker::pickImage

    val saveBitmap: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmap(
            oneTimeSaveLocationUri = it,
            fontScale = density.fontScale
        )
    }
    val projectOpener = rememberFilePicker(
        mimeType = MimeType.MarkupProjectList,
        onSuccess = component::setUri
    )
    val activeLayer by remember(component) {
        derivedStateOf {
            component.layers.firstOrNull { it.state.isActive }
        }
    }
    val projectSaver = rememberFileCreator(
        mimeType = MimeType.MarkupProject,
        onSuccess = component::saveProject
    )

    val screenSize = LocalScreenSize.current
    val isPortrait by isPortraitOrientationAsState()

    val colorBackground = component.backgroundBehavior as? BackgroundBehavior.Color
    val imageBitmap = component.bitmap
    val canvasAspectRatio = remember(
        imageBitmap,
        colorBackground,
        screenSize.widthPx,
        screenSize.heightPx
    ) {
        when {
            imageBitmap != null -> imageBitmap.width / imageBitmap.height.toFloat()
            colorBackground != null -> colorBackground.width / colorBackground.height.toFloat()
            else -> screenSize.widthPx / screenSize.heightPx.toFloat()
        }
    }

    var showOneTimeImagePickingDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var snappingEnabled by rememberSaveable { mutableStateOf(true) }
    var snapResult by remember(activeLayer, snappingEnabled) {
        mutableStateOf<LayerSnapResult?>(null)
    }

    var showLayersSelection by rememberSaveable {
        mutableStateOf(false)
    }

    var isContextOptionsVisible by rememberSaveable {
        mutableStateOf(false)
    }
    var shouldOpenContextOptions by rememberSaveable {
        mutableStateOf(false)
    }

    val closeLayersSelection = {
        showLayersSelection = false
        isContextOptionsVisible = false
        shouldOpenContextOptions = false
        component.cancelGroupingSelection()
    }
    val toggleLayersSelection = {
        if (showLayersSelection) {
            closeLayersSelection()
        } else {
            showLayersSelection = true
        }
    }
    val requestContextOptions = { waitForActiveLayer: Boolean ->
        showLayersSelection = true
        if (waitForActiveLayer || activeLayer != null) {
            shouldOpenContextOptions = true
        }
    }

    LaunchedEffect(showLayersSelection, activeLayer, shouldOpenContextOptions) {
        if (showLayersSelection && shouldOpenContextOptions && activeLayer != null) {
            withFrameNanos { }
            isContextOptionsVisible = true
            shouldOpenContextOptions = false
        }
    }

    val canShowScreenData = component.backgroundBehavior !is BackgroundBehavior.None

    AdaptiveBottomScaffoldLayoutScreen(
        isLoading = component.isImageLoading,
        autoClearFocus = false,
        modifier = Modifier
            .clearFocusOnTap()
            .tappable {
                component.deactivateAllLayers()
            },
        title = {
            TopAppBarTitle(
                title = stringResource(R.string.markup_layers),
                input = component.backgroundBehavior.takeIf { it !is BackgroundBehavior.None },
                isLoading = component.isImageLoading,
                size = null
            )
        },
        onGoBack = onBack,
        shouldDisableBackHandler = component.backgroundBehavior is BackgroundBehavior.None,
        actions = {
            MarkupLayersActions(
                component = component,
                showLayersSelection = showLayersSelection,
                onToggleLayersSection = toggleLayersSelection,
                onToggleLayersSectionQuick = {
                    requestContextOptions(false)
                }
            )
        },
        topAppBarPersistentActions = { scaffoldState ->
            MarkupLayersTopAppBarActions(
                component = component,
                scaffoldState = scaffoldState
            )
        },
        mainContent = {
            val direction = LocalLayoutDirection.current
            val zoomState = rememberZoomState()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .zoomable(
                        zoomState = zoomState,
                        zoomEnabled = !component.layers.fastAny { it.state.isActive }
                    ),
                contentAlignment = Alignment.Center
            ) {
                LayerResizeHandles(
                    component = component,
                    activeLayer = activeLayer,
                    canvasScale = zoomState.scale,
                    modifier = Modifier
                        .padding(
                            start = WindowInsets
                                .displayCutout
                                .asPaddingValues()
                                .calculateStartPadding(direction)
                        )
                        .padding(16.dp)
                        .aspectRatio(canvasAspectRatio, isPortrait)
                        .fillMaxSize()
                        .clip(ShapeDefaults.extremeSmall)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant(),
                                shape = ShapeDefaults.extremeSmall
                            )
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .shimmer(component.isImageLoading),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .zIndex(-1f)
                                .matchParentSize()
                                .clipToBounds()
                                .transparencyChecker()
                        )
                        BoxWithConstraints(
                            modifier = Modifier
                                .matchParentSize()
                                .activeLayerGestures(
                                    component = component,
                                    activeLayer = activeLayer,
                                    snappingEnabled = snappingEnabled,
                                    canvasScale = zoomState.scale,
                                    onSnap = { snapResult = it }
                                )
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorBackground != null) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clipToBounds()
                                        .drawWithCache {
                                            val brush = colorBackground.gradient?.toBrush()
                                            onDrawBehind {
                                                if (brush != null) drawRect(brush)
                                                else drawRect(colorBackground.color.toColor())
                                            }
                                        }
                                )
                            }

                            component.layers.forEachIndexed { index, layer ->
                                if (layer.isBackground) {
                                    if (layer.state.isVisible) {
                                        Picture(
                                            model = imageBitmap,
                                            contentDescription = null,
                                            contentScale = ContentScale.FillBounds,
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clipToBounds()
                                                .graphicsLayer {
                                                    alpha = layer.state.alpha
                                                },
                                            showTransparencyChecker = false
                                        )
                                    }
                                    return@forEachIndexed
                                }
                                Layer(
                                    component = component,
                                    layer = layer,
                                    onActivate = {
                                        component.activateLayer(layer)
                                    },
                                    onUpdateLayer = { updatedLayer, commitToHistory ->
                                        component.updateLayerAt(
                                            index = index,
                                            layer = updatedLayer,
                                            commitToHistory = commitToHistory
                                        )
                                    },
                                    onShowContextOptions = {
                                        requestContextOptions(true)
                                    }
                                )
                            }
                            LayerSnapGuides(snapResult)
                        }
                    }
                }
            }
        },
        controls = {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isPortrait) {
                    MarkupLayersUndoRedo(
                        component = component,
                        color = Color.Unspecified,
                        removePadding = false
                    )
                    Spacer(Modifier.height(4.dp))
                }
                val behavior = component.backgroundBehavior
                if (behavior is BackgroundBehavior.Color) {
                    BackgroundColorSelector(
                        value = behavior.color.toColor(),
                        gradient = behavior.gradient,
                        onGradientChange = component::updateBackgroundGradient,
                        onValueChange = component::updateBackgroundColor,
                        icon = Icons.Outlined.BackgroundColor,
                        modifier = Modifier.fillMaxWidth(),
                        shape = ShapeDefaults.extraLarge
                    )
                    BackgroundCanvasSizeControls(
                        behavior = behavior,
                        imageFormat = component.imageFormat,
                        onApply = component::resizeBackgroundCanvas
                    )
                }
                PreferenceRowSwitch(
                    title = stringResource(R.string.snap_to_grid),
                    subtitle = stringResource(R.string.snap_to_grid_sub),
                    startIcon = Icons.Outlined.GridOn,
                    checked = snappingEnabled,
                    onClick = { snappingEnabled = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ShapeDefaults.large
                )
                SaveExifWidget(
                    modifier = Modifier.fillMaxWidth(),
                    checked = component.saveExif,
                    imageFormat = component.imageFormat,
                    onCheckedChange = component::setSaveExif
                )
                PreferenceItem(
                    onClick = {
                        projectSaver.make(component.createProjectFilename())
                    },
                    startIcon = Icons.Outlined.Archive,
                    title = stringResource(R.string.save_markup_project),
                    subtitle = stringResource(R.string.save_markup_project_sub),
                    modifier = Modifier.fillMaxWidth(),
                    shape = ShapeDefaults.large,
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EnhancedSliderItem(
                        value = component.sideMenuScale,
                        title = stringResource(R.string.markup_layers_side_menu_scale),
                        valueRange = 0.5f..1f,
                        internalStateTransformation = { it.roundToTwoDigits() },
                        onValueChange = component::updateSideMenuScale,
                        shape = ShapeDefaults.top,
                        icon = Icons.Outlined.ImageResize,
                        modifier = Modifier.fillMaxWidth()
                    )
                    EnhancedSliderItem(
                        value = component.sideMenuAlpha,
                        title = stringResource(R.string.markup_layers_side_menu_alpha),
                        valueRange = 0.5f..1f,
                        internalStateTransformation = { it.roundToTwoDigits() },
                        onValueChange = component::updateSideMenuAlpha,
                        shape = ShapeDefaults.bottom,
                        icon = Icons.Rounded.Opacity,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ImageFormatSelector(
                    forceEnabled = component.backgroundBehavior is BackgroundBehavior.Color,
                    value = component.imageFormat,
                    onValueChange = component::setImageFormat
                )
            }
        },
        buttons = {
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }
            BottomButtonsBlock(
                isNoData = component.backgroundBehavior is BackgroundBehavior.None,
                onSecondaryButtonClick = pickImage,
                onSecondaryButtonLongClick = {
                    showOneTimeImagePickingDialog = true
                },
                isSecondaryButtonVisible = component.backgroundBehavior !is BackgroundBehavior.Color,
                onPrimaryButtonClick = {
                    saveBitmap(null)
                },
                isPrimaryButtonVisible = component.backgroundBehavior !is BackgroundBehavior.None,
                onPrimaryButtonLongClick = {
                    showFolderSelectionDialog = true
                },
                actions = {
                    if (isPortrait) it()
                },
                showNullDataButtonAsContainer = true,
                drawBothStrokes = true
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = saveBitmap,
                formatForFilenameSelection = component.getFormatForFilenameSelection()
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Single,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        enableNoDataScroll = false,
        noDataControls = {
            MarkupLayersNoDataControls(
                component = component,
                onPickImage = pickImage,
                onOpenProject = projectOpener::pickFile
            )
        },
        canShowScreenData = canShowScreenData,
        mainContentWeight = 0.65f
    )

    MarkupLayersSideMenu(
        component = component,
        visible = showLayersSelection,
        onDismiss = closeLayersSelection,
        isContextOptionsVisible = isContextOptionsVisible,
        onContextOptionsVisibleChange = { isContextOptionsVisible = it }
    )

    LoadingDialog(
        visible = component.isSaving || (component.isImageLoading && canShowScreenData),
        onCancelLoading = component::cancelSaving,
        canCancel = component.isSaving
    )

    ExitWithoutSavingDialog(
        onExit = {
            if (component.backgroundBehavior !is BackgroundBehavior.None) {
                component.resetState()
                themeState.updateColorTuple(appColorTuple)
            } else component.onGoBack()
        },
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}
