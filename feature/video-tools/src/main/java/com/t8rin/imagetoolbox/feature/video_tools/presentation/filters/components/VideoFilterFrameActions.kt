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

import android.graphics.Bitmap
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.Eyedropper
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.buttons.CompareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareSheet
import com.t8rin.imagetoolbox.feature.pick_color.presentation.components.PickColorFromImageSheet
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent
import kotlinx.coroutines.launch

@Composable
internal fun VideoFilterFrameActions(playback: VideoPlayback) = key(playback) {
    val scope = rememberCoroutineScope()
    val size = LocalScreenSize.current.run { minOf(widthPx, heightPx) }
    var zoom by remember { mutableStateOf<Bitmap?>(null) }
    var picker by remember { mutableStateOf<Bitmap?>(null) }
    var color by remember(picker) { mutableStateOf(Color.Black) }

    EnhancedIconButton(
        enabled = !playback.loading,
        onClick = {
            scope.launch { picker = playback.pausedFrame(size) }
        }
    ) {
        Icon(Icons.Outlined.Eyedropper, null)
    }
    PickColorFromImageSheet(
        visible = picker != null,
        onDismiss = { picker = null },
        bitmap = picker,
        onColorChange = { color = it },
        color = color
    )
    ZoomButton(
        visible = !playback.loading,
        onClick = {
            scope.launch { zoom = playback.pausedFrame(size) }
        }
    )
    ZoomModalSheet(
        data = zoom,
        visible = zoom != null,
        onDismiss = { zoom = null }
    )
}

@Composable
internal fun VideoFilterCompareButton(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback
) = key(playback) {
    val scope = rememberCoroutineScope()
    val size = LocalScreenSize.current.run { minOf(widthPx, heightPx) }
    var frames by remember { mutableStateOf<Pair<Bitmap, Bitmap>?>(null) }

    CompareButton(
        visible = !playback.loading,
        onClick = {
            val uri = component.selectedUri ?: return@CompareButton
            scope.launch {
                val filtered = playback.pausedFrame(size) ?: return@launch
                val position = playback.positionMs
                runSuspendCatching {
                    frames = component.originalFrame(
                        uri = uri,
                        position = position,
                        width = size
                    ) to filtered
                }.onFailure(AppToastHost::showFailureToast)
            }
        }
    )
    CompareSheet(
        data = frames,
        visible = frames != null,
        onDismiss = { frames = null }
    )
}

private suspend fun VideoPlayback.pausedFrame(size: Int): Bitmap? {
    if (player.playWhenReady) toggle()
    return surface?.filterFrame(
        ratio = ratio,
        size = size
    )
}