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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent

@Composable
internal fun AudioAnalysisDialog(
    component: BaseVideoToolComponent<*>,
    track: Int,
    visualize: Boolean,
    onDismiss: (Uri) -> Unit = component::removeUri,
    onReady: (AudioAnalysis) -> Unit
) {
    val uri = component.selectedUri ?: return
    val info = component.info ?: return
    if (component.isImageLoading || !visualize && info.audioTracks.isEmpty()) return
    var progress by remember(uri, track) { mutableFloatStateOf(0f) }
    LaunchedEffect(uri, track) {
        val result = runSuspendCatching {
            component.videoManager.analyzeAudio(
                uri = component.editingUri(uri).toString(),
                durationMs = info.durationMs,
                track = track,
                visualize = visualize,
                onProgress = { progress = it }
            )
        }
        if (component.selectedUri != uri) return@LaunchedEffect
        result.onSuccess(onReady).onFailure {
            AppToastHost.showFailureToast(it)
            onDismiss(uri)
        }
    }
    LoadingDialog(
        visible = true,
        progress = { progress },
        isForSaving = false,
        onCancelLoading = { onDismiss(uri) }
    )
}