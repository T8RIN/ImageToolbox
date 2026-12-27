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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterReorderSheet
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AccessTime
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.theme.mixedContainer
import com.t8rin.imagetoolbox.core.ui.utils.animation.toolboxPredictiveBackAnimation
import com.t8rin.imagetoolbox.core.ui.utils.helper.LocalFilterPreviewModelProvider
import com.t8rin.imagetoolbox.core.ui.utils.helper.ProvideFilterPreview
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberFilterPreviewProvider
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShowOriginalButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.videoPreviewContainer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.CaptureHistogramFrame
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.FilterControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.VideoFilterCompareButton
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.VideoFilterFrameActions
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.VideoFilterHistogram
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.VideoFilterPreviewSheet
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.VideoFilterTemplateManager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.VideoFiltersSheet
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.VideoFiltersStart
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.layer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.VideoFiltersDestination

@Composable
fun FiltersVideoToolContent(
    component: FiltersVideoToolComponent
) {
    val childStack by component.childStack.subscribeAsState()
    Children(
        stack = childStack,
        modifier = Modifier.fillMaxSize(),
        animation = remember(component) {
            toolboxPredictiveBackAnimation(
                backHandler = component.backHandler,
                onBack = component::hideTemplateManager
            )
        },
        content = { child ->
            VideoFiltersContent(
                component = component,
                destination = child.instance
            )
        }
    )
}

@Composable
private fun VideoFiltersContent(
    component: FiltersVideoToolComponent,
    destination: VideoFiltersDestination
) {
    var showOriginal by remember { mutableStateOf(false) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showReorder by rememberSaveable { mutableStateOf(false) }
    val isPortrait by isPortraitOrientationAsState()
    val library by component.library.collectAsStateWithLifecycle()
    val params = component.params
    val previewParams = if (showOriginal) params.copy(showOriginal = true) else params
    val previewing = component.creatingTemplate || component.previewLayers.isNotEmpty()
    var previewUri by rememberSaveable(component.creatingTemplate) { mutableStateOf<Uri?>(null) }
    val editorLayers =
        if (component.creatingTemplate) component.templateLayers else component.layers
    var lastFrame by remember(component.selectedUri) { mutableStateOf<Bitmap?>(null) }
    val reorder: (() -> Unit)? = if (editorLayers.size > 1) {
        { showReorder = true }
    } else null
    val addFilter = { showPicker = true }
    val undoRedo = @Composable {
        UndoRedoButtons(
            canUndo = component.history.canUndo,
            canRedo = component.history.canRedo,
            onUndo = component.history::undo,
            onRedo = component.history::redo,
            modifier = Modifier.padding(if (isPortrait) 2.dp else 0.dp)
        )
    }

    val picker = @Composable {
        VideoFiltersSheet(
            component = component,
            library = library,
            visible = showPicker,
            onVisibleChange = { showPicker = it }
        )
    }
    val previewSheet: @Composable (VideoPlayback?) -> Unit = { playback ->
        VideoFilterPreviewSheet(
            component = component,
            playback = playback,
            onPreviewChange = { previewUri = it },
            templateNames = library.templates.keys,
            onAddFilter = addFilter,
            onReorder = reorder,
            onApply = {
                component.applyPreview()
                showPicker = false
            }
        )
    }

    if (destination == VideoFiltersDestination.TemplateManager) {
        VideoFilterTemplateManager(
            component = component,
            templates = library.templates
        )
        val provider = LocalFilterPreviewModelProvider.current
        CompositionLocalProvider(
            LocalFilterPreviewModelProvider provides rememberFilterPreviewProvider(
                preview = previewUri?.let(::ImageModel) ?: provider.preview,
                canSetDynamicFilterPreview = provider.canSetDynamicFilterPreview
            )
        ) {
            previewSheet(null)
        }
        if (showPicker) ProvideFilterPreview(previewUri)
        picker()
    } else BaseVideoToolContent(
        component = component,
        previewParams = previewParams,
        forceImagePreviewToMax = showOriginal,
        titleBadgeCount = VideoFilter.Type.entries.size,
        noDataControls = { onPickVideo ->
            VideoFiltersStart(
                onPickVideo = onPickVideo,
                onManageTemplates = component::showTemplateManager
            )
        },
        middleFab = {
            EnhancedFloatingActionButton(
                containerColor = MaterialTheme.colorScheme.mixedContainer,
                onClick = addFilter
            ) {
                Icon(Icons.Rounded.AutoFixHigh, null)
            }
        },
        topAppBarActions = { playback ->
            if (!isPortrait) undoRedo()
            if (playback != null) VideoFilterFrameActions(playback)
            if (isPortrait) {
                EnhancedIconButton(
                    containerColor = MaterialTheme.colorScheme.mixedContainer,
                    onClick = addFilter
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, null)
                }
            }
        },
        extraActions = { playback ->
            val scrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fadingEdges(scrollState)
                    .enhancedHorizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (playback != null) {
                    DisposableEffect(Unit) {
                        onDispose { showOriginal = false }
                    }
                    ShowOriginalButton(onStateChange = { showOriginal = it })
                    VideoFilterCompareButton(
                        component = component,
                        playback = playback
                    )
                }
                AnimatedVisibility(visible = reorder != null) {
                    EnhancedIconButton(onClick = { reorder?.invoke() }) {
                        Icon(Icons.Rounded.Tune, null)
                    }
                }
                if (isPortrait) undoRedo()
            }
        },
        videoPreview = { _, playback ->
            val swipes = if (component.uris.size > 1) {
                Modifier.detectSwipes(
                    key = component.selectedUri,
                    onSwipeLeft = component::selectRightUri,
                    onSwipeRight = component::selectLeftUri
                )
            } else Modifier
            if (!previewing) {
                VideoPreview(
                    playback = playback,
                    modifier = swipes
                        .videoPreviewContainer()
                        .transparencyChecker()
                )
            } else {
                Picture(
                    model = lastFrame,
                    modifier = Modifier
                        .videoPreviewContainer()
                        .aspectRatio(playback.outputRatio),
                    crossfadeEnabled = false
                )
            }
        },
        controls = { _, playback ->
            if (playback != null && !previewing && (!showPicker || !playback.playing)) {
                CaptureHistogramFrame(
                    playback = playback,
                    params = previewParams,
                    onFrame = { lastFrame = it }
                )
            }
            AnimatedVisibility(
                modifier = Modifier.fillMaxWidth(),
                visible = component.layers.isNotEmpty()
            ) {
                VideoSwitch(
                    title = stringResource(R.string.video_filter_selection),
                    subtitle = stringResource(R.string.video_filter_edit_interval),
                    checked = params.range != null,
                    icon = Icons.Outlined.AccessTime,
                    onChange = component::setInterval
                )
            }
            FilterControls(
                component = component,
                playback = playback,
                layers = component.layers,
                histogram = {
                    if (playback != null) VideoFilterHistogram(lastFrame)
                },
                onAddFilter = addFilter,
                onReorder = reorder
            )
            if (showPicker && !component.creatingTemplate) {
                ProvideFilterPreview(lastFrame?.let(::ImageModel))
            }
            picker()
            previewSheet(playback)
        }
    )

    val reorderItems = remember(showReorder) {
        if (showReorder) editorLayers.map(::UiVideoFilter) else emptyList()
    }
    FilterReorderSheet(
        filterList = reorderItems,
        visible = showReorder,
        onDismiss = { showReorder = false },
        onReorder = { filters ->
            component.reorder(filters.map { it.layer.id })
        }
    )
}