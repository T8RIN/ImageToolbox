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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.crop

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.ui.widget.image.AspectRatioSelector
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.presentation.crop.components.VideoCropOverlay
import com.t8rin.imagetoolbox.feature.video_tools.presentation.crop.screenLogic.CropVideoToolComponent

@Composable
fun CropVideoToolContent(
    component: CropVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        showImagePreviewAsStickyHeader = false,
        videoPreview = { _, playback ->
            VideoPreview(
                playback = playback,
                modifier = Modifier,
                overlay = {
                    VideoCropOverlay(
                        params = component.params,
                        onChange = component::updateParams
                    )
                }
            )
        },
        controls = { info, _ ->
            val params = component.params
            AspectRatioSelector(
                modifier = Modifier.fillMaxWidth(),
                selectedAspectRatio = params.aspectRatio,
                onAspectRatioChange = { aspect, ratio ->
                    val crop = when (aspect) {
                        DomainAspectRatio.Free -> params.copy(aspectRatio = aspect)
                        DomainAspectRatio.Original -> VideoParams.Crop(aspectRatio = aspect)
                        else -> {
                            val normalized = (ratio.value * info.height / info.width)
                                .coerceIn(2f / info.width, info.height / 2f)
                            val horizontal = (1f - minOf(1f, normalized)) / 2f
                            val vertical = (1f - minOf(1f, 1f / normalized)) / 2f
                            VideoParams.Crop(
                                left = horizontal,
                                top = vertical,
                                right = 1f - horizontal,
                                bottom = 1f - vertical,
                                aspectRatio = aspect
                            )
                        }
                    }
                    component.updateParams(crop)
                }
            )
        }
    )
}