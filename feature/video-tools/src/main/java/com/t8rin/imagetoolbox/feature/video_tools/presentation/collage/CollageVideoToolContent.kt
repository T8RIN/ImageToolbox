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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.collage

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ViewColumn
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.feature.video_tools.presentation.collage.screenLogic.CollageVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoCanvasSize
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoClipList
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoFillSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoMuteSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoFpsSelector

@Composable
fun CollageVideoToolContent(
    component: CollageVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val picker = rememberVideoPicker(
                onSuccess = { uris ->
                    component.setUris(component.uris + uris)
                }
            )
            VideoClipList(
                component = component,
                onAdd = picker::launch
            )
            val count = component.uris.size
            VideoIntSlider(
                value = params.columns.coerceAtMost(count),
                title = stringResource(R.string.columns_count),
                icon = Icons.Outlined.ViewColumn,
                range = 1..count,
                steps = (count - 2).coerceAtLeast(0),
                onChange = { component.updateParams(params.copy(columns = it)) }
            )
            VideoCanvasSize(
                info = component.firstInfo ?: info,
                width = params.width,
                height = params.height,
                onSizeChange = { width, height ->
                    component.updateParams(
                        params.copy(
                            width = width,
                            height = height
                        )
                    )
                }
            )
            VideoFillSwitch(
                checked = params.crop,
                onChange = { component.updateParams(params.copy(crop = it)) }
            )
            Column {
                VideoFpsSelector(
                    fps = params.fps,
                    onChange = { component.updateParams(params.copy(fps = it)) }
                )
                AnimatedVideoControls(visible = component.audioTrackCount > 0) {
                    VideoMuteSwitch(
                        checked = params.mute,
                        onChange = { component.updateParams(params.copy(mute = it)) }
                    )
                }
            }
        }
    )
}