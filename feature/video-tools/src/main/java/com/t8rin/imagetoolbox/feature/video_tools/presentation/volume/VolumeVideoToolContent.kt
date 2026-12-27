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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.volume

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.AudioChannelsSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VideoFadeControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VolumeAndPitchControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.volume.screenLogic.VolumeVideoToolComponent

@Composable
fun VolumeVideoToolContent(
    component: VolumeVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            if (info.audioTracks.isEmpty()) {
                InfoContainer(text = stringResource(R.string.video_no_audio))
                return@BaseVideoToolContent
            }
            val params = component.params
            VolumeAndPitchControls(
                volume = params.volume,
                pitch = params.pitch,
                onChange = { volume, pitch ->
                    component.updateParams(
                        params.copy(
                            volume = volume,
                            pitch = pitch
                        )
                    )
                }
            )
            AudioChannelsSelector(
                value = params.channels,
                onChange = { component.updateParams(params.copy(channels = it)) }
            )
            VideoFadeControls(
                value = params.fade,
                durationMs = info.durationMs,
                onChange = { component.updateParams(params.copy(fade = it)) }
            )
        }
    )
}