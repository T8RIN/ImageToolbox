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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.Done
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.LocalFilterPreviewModelProvider
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberPrevious
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalSheetDragHandle
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.ScrollAnchoredLazyColumn
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.scrollAnchoredItem
import com.t8rin.imagetoolbox.core.ui.widget.image.imageStickyHeader
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.core.ui.widget.utils.rememberAvailableHeight
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.isAnimatedFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.PlaybackControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterPreviewSheet(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback?,
    onPreviewChange: (Uri) -> Unit,
    onAddFilter: () -> Unit,
    onReorder: (() -> Unit)?,
    onApply: () -> Unit
) {
    val filters = component.previewFilters
    val visible = filters.isNotEmpty()
    val previewImage = if (playback == null && (component.creatingTemplate || visible)) {
        LocalFilterPreviewModelProvider.current.preview
    } else null

    VideoFilterTemplateEditor(
        component = component,
        playback = playback.takeUnless { visible },
        previewImage = previewImage,
        onPreviewChange = onPreviewChange,
        onAddFilter = onAddFilter,
        onReorder = onReorder
    )

    val position = remember(visible, playback) {
        playback?.positionMs?.takeIf { visible && !playback.playing }
    }
    val dismiss = {
        component.setPreviewData(null)
        if (playback != null && position != null) {
            playback.pause()
            playback.seek(position)
        }
    }
    val compositionKey = component.params.compositionKey
    val previousKey = rememberPrevious(compositionKey)
    val temporal = filters.any { it.isVisible && it.isAnimatedFilter }
    DisposableEffect(visible, playback, temporal) {
        if (playback != null && position != null) {
            val range = component.params.range
            val first = range?.startMs ?: 0L
            val end = range?.endMs?.takeIf { it > 0 } ?: playback.durationMs
            if (temporal) {
                val start = position.takeIf { it in first..end - 1000 } ?: first
                playback.preview(
                    range = start..minOf(start + 3000, end),
                    waitForComposition = previousKey != compositionKey
                )
            } else if (position !in first until end) {
                playback.seek(first)
            }
        }
        onDispose {
            if (temporal) playback?.cancelPreview()
        }
    }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = { if (!it) dismiss() },
        dragHandle = {
            EnhancedModalSheetDragHandle(showDragHandle = false) {
                EnhancedTopAppBar(
                    type = EnhancedTopAppBarType.Center,
                    drawHorizontalStroke = false,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        EnhancedIconButton(onClick = dismiss) {
                            Icon(Icons.Rounded.Close, null)
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(
                                filters.singleOrNull()?.title
                                    ?: R.string.filter_preview
                            ),
                            modifier = Modifier.marquee()
                        )
                    },
                    actions = {
                        EnhancedIconButton(
                            enabled = component.previewReady,
                            onClick = onApply
                        ) {
                            Icon(Icons.Rounded.Done, null)
                        }
                    }
                )
            }
        }
    ) {
        VideoFilterPreviewContent(
            component = component,
            playback = playback.takeIf { visible },
            previewImage = previewImage.takeIf { visible },
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            val single = filters.singleOrNull()
            if (single?.value is Filter.EmptyValue && single.isVisible) return@VideoFilterPreviewContent
            filters.forEachIndexed { index, filter ->
                key(index, filter::class) {
                    VideoFilterItem(
                        component = component,
                        filter = filter,
                        index = index,
                        playback = playback,
                        onRemove = {
                            if (filters.size == 1) dismiss()
                            else component.removeFilterAtIndex(index)
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun VideoFilterPreviewContent(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback?,
    previewImage: ImageModel?,
    modifier: Modifier,
    isTemplateEditor: Boolean = false,
    controls: @Composable ColumnScope.() -> Unit
) {
    val portrait by isPortraitOrientationAsState()
    val imageState = LocalSettingsState.current.imageHeaderState
    val height = rememberAvailableHeight(imageState = imageState)
    val color = MaterialTheme.colorScheme.surfaceContainerLow
    val showPreview = playback != null || previewImage != null
    val showTemplateImage = isTemplateEditor && previewImage != null
    val preview = @Composable {
        if (playback != null) {
            VideoPreview(playback = playback)
        } else if (previewImage != null) {
            VideoTemplatePreview(
                component = component,
                image = previewImage,
                portrait = portrait,
                isTemplateEditor = isTemplateEditor
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!portrait && showPreview) {
            Box(
                modifier = if (showTemplateImage) Modifier.weight(1.3f)
                else Modifier
                    .container(RectangleShape)
                    .weight(1.2f)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                preview()
            }
        }
        ScrollAnchoredLazyColumn(
            modifier = Modifier
                .weight(1f)
                .clipToBounds(),
            horizontalAlignment = Alignment.CenterHorizontally,
            flingBehavior = enhancedFlingBehavior()
        ) {
            imageStickyHeader(
                visible = portrait && showPreview,
                isBlocked = imageState.isBlocked,
                internalHeight = height,
                padding = if (showTemplateImage) 0.dp else 20.dp,
                imageBlock = preview,
                backgroundColor = color
            )
            scrollAnchoredItem(
                key = "controls",
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (playback != null) {
                        PlaybackControls(
                            component = component,
                            playback = playback
                        )
                    }
                    controls()
                }
            }
        }
    }
}