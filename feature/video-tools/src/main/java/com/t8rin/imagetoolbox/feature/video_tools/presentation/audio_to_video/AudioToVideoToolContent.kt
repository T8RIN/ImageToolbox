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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.audio_to_video

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.t8rin.imagetoolbox.feature.video_tools.presentation.audio_to_video.screenLogic.AudioToVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.AudioPicker
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VideoFadeControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VolumeAndPitchControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoCanvasSize
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoFpsSelector

@Composable
fun AudioToVideoToolContent(
    component: AudioToVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val soundtrack = params.soundtrack
            Column {
                AudioPicker(
                    filename = component.filename,
                    onSelect = component::selectAudio
                )
                AnimatedVideoControls(visible = soundtrack.audio != null) {
                    VolumeAndPitchControls(
                        volume = soundtrack.volume,
                        pitch = soundtrack.pitch,
                        onChange = { volume, pitch ->
                            component.updateParams(
                                params.copy(
                                    soundtrack = soundtrack.copy(
                                        volume = volume,
                                        pitch = pitch
                                    )
                                )
                            )
                        }
                    )
                    VideoFadeControls(
                        value = soundtrack.fade,
                        durationMs = params.durationMs,
                        onChange = {
                            component.updateParams(params.copy(soundtrack = soundtrack.copy(fade = it)))
                        }
                    )
                }
            }
            VideoCanvasSize(
                info = info,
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
            VideoFpsSelector(
                fps = params.fps,
                isLimit = false,
                onChange = { component.updateParams(params.copy(fps = it)) }
            )
        }
    )
}