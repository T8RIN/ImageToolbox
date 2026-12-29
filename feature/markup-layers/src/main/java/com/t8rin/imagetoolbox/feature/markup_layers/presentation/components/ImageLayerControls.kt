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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.t8rin.cropper.model.AspectRatio
import com.t8rin.cropper.model.OutlineType
import com.t8rin.cropper.model.RectCropShape
import com.t8rin.cropper.settings.CropDefaults
import com.t8rin.cropper.settings.CropOutlineProperty
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.Curve
import com.t8rin.imagetoolbox.core.resources.icons.Draw
import com.t8rin.imagetoolbox.core.resources.icons.Eraser
import com.t8rin.imagetoolbox.core.resources.icons.RestartAlt
import com.t8rin.imagetoolbox.core.ui.theme.mixedContainer
import com.t8rin.imagetoolbox.core.ui.theme.onMixedContainer
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.CropEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.DrawEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.EraseBackgroundEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.FilterEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.ToneCurvesEditOption
import com.t8rin.modalsheet.FullscreenPopup
import kotlinx.coroutines.withContext

@Composable
internal fun ImageLayerControls(
    component: MarkupLayersComponent,
    layer: UiMarkupLayer,
    onImageChange: (Any) -> Unit
) {
    val type = layer.type as? LayerType.Picture.Image ?: return

    val original = type.originalImageData
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
    ) {
        ImageSelector(
            value = type.imageData,
            onValueChange = onImageChange,
            subtitle = null,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = if (original != null) ShapeDefaults.topStart else ShapeDefaults.top,
            color = MaterialTheme.colorScheme.surface
        )
        AnimatedVisibility(visible = original != null) {
            EnhancedIconButton(
                onClick = { original?.let(onImageChange) },
                modifier = Modifier
                    .fillMaxHeight()
                    .width(40.dp),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                shape = ShapeDefaults.topEnd,
                forceMinimumInteractiveComponentSize = false
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .container(
                shape = ShapeDefaults.bottom,
                color = MaterialTheme.colorScheme.surface,
                resultPadding = 8.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val tools = ImageLayerTool.entries
        val center = ShapeDefaults.center
        val edge = ShapeDefaults.mini
        tools.forEachIndexed { index, tool ->
            EnhancedIconButton(
                modifier = Modifier.weight(1f),
                onClick = { component.openImageEditor(layer.id, tool) },
                shape = when (index) {
                    0 -> center.copy(bottomStart = edge.bottomStart)
                    tools.lastIndex -> center.copy(bottomEnd = edge.bottomEnd)
                    else -> center
                },
                containerColor = MaterialTheme.colorScheme.mixedContainer,
                contentColor = MaterialTheme.colorScheme.onMixedContainer,
                forceMinimumInteractiveComponentSize = false
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = null
                )
            }
        }
    }

    val uri = remember(type.imageData) { type.imageData.toString().toUri() }
    val preview = key(uri) {
        produceState<Pair<Bitmap?, IntSize>?>(null) {
            value = withContext(component.ioDispatcher) {
                val bitmap = component.loadImagePreview(uri)
                val size = uri.imageSize()?.let { IntSize(it.width, it.height) }
                    ?: bitmap?.let { IntSize(it.width, it.height) } ?: IntSize.Zero
                bitmap to size
            }
        }
    }
    val editor = component.imageEditor?.takeIf { it.layerId == layer.id }
    val dismiss = component::closeImageEditor
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = editor != null
    if (editor == null && visibility.isIdle && !visibility.currentState) return

    val isPortrait by isPortraitOrientationAsState()
    FullscreenPopup {
        AnimatedVisibility(
            visibleState = visibility,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(400)),
            exit = fadeOut(tween(400))
        ) {
            val state = remember { editor } ?: return@AnimatedVisibility
            val source = remember { uri }
            val image by remember { preview }
            val [bitmap, size] = image ?: run {
                LoadingDialog(
                    visible = editor != null,
                    onCancelLoading = dismiss,
                    isForSaving = false
                )
                return@AnimatedVisibility
            }
            if (bitmap == null) {
                LaunchedEffect(Unit) { dismiss() }
                return@AnimatedVisibility
            }
            when (state.tool) {
                ImageLayerTool.Crop -> ImageLayerCrop(
                    component = component,
                    uri = source,
                    bitmap = bitmap,
                    size = size,
                    isPortrait = isPortrait,
                    onDismiss = dismiss,
                    onCrop = { component.editImageLayer(layer, it) }
                )

                ImageLayerTool.Curves -> ToneCurvesEditOption(
                    visible = true,
                    onDismiss = dismiss,
                    useScaffold = isPortrait,
                    bitmap = bitmap,
                    editorState = state.curves,
                    onStateChange = state::updateCurves,
                    onResetState = state::resetCurves,
                    onApply = { component.applyImageLayerFilters(layer) }
                )

                ImageLayerTool.Filters -> FilterEditOption(
                    visible = true,
                    autoOpenFilterSheet = visibility.currentState,
                    onDismiss = dismiss,
                    useScaffold = isPortrait,
                    bitmap = bitmap,
                    onGetBitmap = { component.applyImageLayerFilters(layer) },
                    onRequestMappingFilters = component::mapFilters,
                    filterList = state.filters,
                    updateOrder = state::updateFilters,
                    updateFilter = state::updateFilter,
                    removeAt = state::removeFilterAt,
                    addFilter = state::addFilter,
                    filterTemplateCreationSheetComponent = component.filterTemplateCreationSheetComponent,
                    addFilterSheetComponent = component.addFiltersSheetComponent
                )

                ImageLayerTool.Draw -> DrawEditOption(
                    visible = true,
                    onDismiss = dismiss,
                    useScaffold = isPortrait,
                    bitmap = bitmap,
                    onGetBitmap = { component.applyImageLayerDrawing(layer) },
                    undo = state::undo,
                    redo = state::redo,
                    paths = state.paths,
                    lastPaths = state.lastPaths,
                    undonePaths = state.undonePaths,
                    addPath = state::addPath,
                    onRemovePath = state::removePath,
                    onApplySpotHeal = state::applySpotHeal,
                    drawMode = state.drawMode,
                    onUpdateDrawMode = state::updateDrawMode,
                    drawPathMode = state.drawPathMode,
                    onUpdateDrawPathMode = state::updateDrawPathMode,
                    drawLineStyle = state.drawLineStyle,
                    onUpdateDrawLineStyle = state::updateDrawLineStyle,
                    renderCache = state.drawRenderCache,
                    isDetectingFaces = state.isDetectingFaces,
                    onDetectFaces = component::detectDrawFaces,
                    helperGridParams = component.helperGridParams,
                    onUpdateHelperGridParams = component::updateHelperGridParams,
                    transparencyCheckerMode = component.transparencyCheckerMode,
                    onUpdateTransparencyCheckerMode = component::updateTransparencyCheckerMode,
                    onRequestFiltering = component::filter,
                    addFiltersSheetComponent = component.addFiltersSheetComponent,
                    filterTemplateCreationSheetComponent = component.filterTemplateCreationSheetComponent
                )

                ImageLayerTool.EraseBackground -> EraseBackgroundEditOption(
                    visible = true,
                    onDismiss = dismiss,
                    useScaffold = isPortrait,
                    bitmap = bitmap,
                    onApply = { component.applyImageLayerErasing(layer, it) },
                    autoErasedBitmap = state.autoErasedBitmap?.let { erased ->
                        produceState<Bitmap?>(null, erased, bitmap) {
                            value = withContext(component.defaultDispatcher) {
                                erased.scale(bitmap.width, bitmap.height)
                            }
                        }.value
                    },
                    isErasing = state.isErasing,
                    onAutoErase = { modelType, refineEdges ->
                        component.autoEraseImageLayer(layer, modelType, refineEdges)
                    },
                    onResetAutoErase = state::resetAutoErasing,
                    clearErasing = state::clearErasing,
                    undo = state::undo,
                    redo = state::redo,
                    paths = state.paths,
                    lastPaths = state.lastPaths,
                    undonePaths = state.undonePaths,
                    drawPathMode = state.drawPathMode,
                    onUpdateDrawPathMode = state::updateDrawPathMode,
                    addPath = state::addPath,
                    autoBackgroundRemover = component.autoBackgroundRemover,
                    helperGridParams = component.helperGridParams,
                    onUpdateHelperGridParams = component::updateHelperGridParams,
                    transparencyCheckerMode = component.transparencyCheckerMode,
                    onUpdateTransparencyCheckerMode = component::updateTransparencyCheckerMode
                )
            }
        }
    }
}

@Composable
private fun ImageLayerCrop(
    component: MarkupLayersComponent,
    uri: Uri,
    bitmap: Bitmap,
    size: IntSize,
    isPortrait: Boolean,
    onDismiss: () -> Unit,
    onCrop: (Uri) -> Unit
) {
    var ratio by remember { mutableStateOf<DomainAspectRatio>(DomainAspectRatio.Free) }
    var properties by remember {
        mutableStateOf(
            CropDefaults.properties(
                cropOutlineProperty = CropOutlineProperty(
                    outlineType = OutlineType.Rect,
                    cropOutline = RectCropShape(id = 0, title = OutlineType.Rect.name)
                )
            )
        )
    }
    CropEditOption(
        visible = true,
        onDismiss = onDismiss,
        useScaffold = isPortrait,
        bitmap = bitmap,
        imageUri = uri,
        imageSize = size,
        onGetImageUri = onCrop,
        cropProperties = properties,
        setCropAspectRatio = { selected, aspectRatio ->
            ratio = selected
            properties = properties.copy(
                aspectRatio = if (selected == DomainAspectRatio.Original) {
                    AspectRatio(size.width.toFloat() / size.height)
                } else aspectRatio,
                fixedAspectRatio = selected != DomainAspectRatio.Free
            )
        },
        setCropMask = { properties = properties.copy(cropOutlineProperty = it) },
        selectedAspectRatio = ratio,
        loadImage = component::loadImage,
        loadImagePreview = component::loadImagePreview
    )
}

internal enum class ImageLayerTool(val icon: ImageVector) {
    Crop(Icons.Rounded.CropSmall),
    Curves(Icons.Outlined.Curve),
    Filters(Icons.Rounded.AutoFixHigh),
    Draw(Icons.Rounded.Draw),
    EraseBackground(Icons.Rounded.Eraser)
}