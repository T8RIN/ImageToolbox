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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.images.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagesPreviewWithSelection
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.images.screenLogic.ImagesVideoToolComponent
import kotlinx.coroutines.flow.collectLatest

@Composable
internal fun VideoFrameSelection(
    component: ImagesVideoToolComponent,
    playback: VideoPlayback?,
    times: List<Long>?,
    positions: List<Long>,
    onChange: (List<Long>) -> Unit,
    onSeek: (Long) -> Unit
) {
    val uri = component.selectedUri ?: return
    val frames = times.orEmpty()
    val state = key(uri) { rememberLazyGridState() }
    val previews = remember(uri) { mutableStateMapOf<Int, ImageBitmap>() }

    LaunchedEffect(uri, frames) {
        snapshotFlow {
            state.layoutInfo.visibleItemsInfo.map { it.index }.filter { it in frames.indices }
        }.collectLatest { visible ->
            previews.keys.retainAll(visible.toSet())
            val missing = visible.filterNot(previews::containsKey)
            if (missing.isNotEmpty()) {
                runSuspendCatching {
                    component.frames(
                        uri = uri,
                        positions = missing.map(frames::get),
                        width = 240,
                        timestamps = frames,
                        onFrame = { index, image ->
                            previews[missing[index]] = image.asImageBitmap()
                        }
                    )
                }.onFailure(AppToastHost::showFailureToast)
            }
        }
    }
    LaunchedEffect(playback, frames) {
        if (frames.isEmpty() || playback == null) return@LaunchedEffect
        snapshotFlow { playback.positionMs }.collect { position ->
            if (state.isScrollInProgress) return@collect
            val index = frames.binarySearch(position).let {
                if (it < 0) (-it - 2).coerceAtLeast(0) else it
            }
            if (state.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                state.scrollToItem(index)
            }
        }
    }

    ImagesPreviewWithSelection(
        imageUris = frames,
        imageFrames = remember(frames, positions) {
            ImageFrames.ManualSelection(
                positions.mapNotNull { time ->
                    frames.binarySearch(time).takeIf { it >= 0 }?.plus(1)
                }
            )
        },
        onFrameSelectionChange = { selection ->
            onChange(selection.getFramePositions(frames.size).sorted().map { frames[it - 1] })
        },
        onItemClick = { onSeek(frames[it]) },
        onItemLongClick = { onSeek(frames[it]) },
        isPortrait = true,
        isLoadingImages = times == null,
        state = state,
        imageModel = { previews[it] },
        showExtension = false,
        modifier = Modifier
            .fillMaxWidth()
            .height(244.dp)
            .container(ShapeDefaults.extraLarge)
            .fadingEdges(state),
        horizontalCellSize = 100.dp,
        aboveImageContent = {
            AutoSizeText(
                text = frames[it].videoTime(),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    )
}