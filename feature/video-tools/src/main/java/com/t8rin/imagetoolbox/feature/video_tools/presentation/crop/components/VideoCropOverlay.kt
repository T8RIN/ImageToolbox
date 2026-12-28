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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.crop.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import com.t8rin.cropper.CropOverlay
import com.t8rin.cropper.settings.CropDefaults
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams

@Composable
internal fun VideoCropOverlay(
    params: VideoParams.Crop,
    fixedAspectRatio: Boolean = params.aspectRatio != DomainAspectRatio.Free,
    onChange: (VideoParams.Crop) -> Unit
) {
    CropOverlay(
        rect = Rect(params.left, params.top, params.right, params.bottom),
        fixedAspectRatio = fixedAspectRatio,
        cropStyle = CropDefaults.style(
            overlayColor = MaterialTheme.colorScheme.primaryFixed.copy(0.5f),
            handleColor = MaterialTheme.colorScheme.primaryFixed
        ),
        isOverlayDraggable = LocalSettingsState.current.cropOverlayDraggable,
        onRectChange = { rect ->
            onChange(
                params.copy(
                    left = rect.left,
                    top = rect.top,
                    right = rect.right,
                    bottom = rect.bottom
                )
            )
        }
    )
}