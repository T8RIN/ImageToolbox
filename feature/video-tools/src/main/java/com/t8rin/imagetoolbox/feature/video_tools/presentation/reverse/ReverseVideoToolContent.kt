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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.reverse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.Pause
import com.t8rin.imagetoolbox.core.resources.icons.Repeat
import com.t8rin.imagetoolbox.core.resources.icons.RotateLeft
import com.t8rin.imagetoolbox.core.resources.icons.Timer
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoRepeats
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.reverse.screenLogic.ReverseVideoToolComponent

@Composable
fun ReverseVideoToolContent(
    component: ReverseVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            val hasAudio = component.audioTrackCount > 0
            Column {
                VideoSwitch(
                    title = stringResource(R.string.reverse),
                    subtitle = stringResource(R.string.reverse_sub),
                    checked = params.reverse && !params.boomerang,
                    icon = Icons.Rounded.RotateLeft,
                    shape = ShapeDefaults.top,
                    onChange = {
                        component.updateParams(
                            params.copy(
                                reverse = it,
                                boomerang = false
                            )
                        )
                    }
                )
                Spacer(Modifier.height(4.dp))
                VideoSwitch(
                    title = stringResource(R.string.boomerang),
                    subtitle = stringResource(R.string.boomerang_sub),
                    checked = params.boomerang,
                    icon = Icons.Rounded.Repeat,
                    shape = if (hasAudio) ShapeDefaults.center else ShapeDefaults.bottom,
                    onChange = {
                        component.updateParams(
                            params.copy(
                                boomerang = it,
                                reverse = false
                            )
                        )
                    }
                )
                AnimatedVideoControls(
                    visible = hasAudio,
                    spacing = 4.dp
                ) {
                    VideoSwitch(
                        title = stringResource(R.string.video_reverse_audio),
                        subtitle = stringResource(R.string.video_reverse_audio_sub),
                        checked = params.reverseAudio,
                        icon = Icons.Outlined.GraphicEq,
                        shape = ShapeDefaults.bottom,
                        enabled = params.reverse || params.boomerang,
                        onChange = { component.updateParams(params.copy(reverseAudio = it)) }
                    )
                }
            }
            Column {
                VideoRepeats(
                    repeats = params.repeats,
                    onChange = { component.updateParams(params.copy(repeats = it)) }
                )
                AnimatedVideoControls(visible = params.repeats > 1) {
                    VideoIntSlider(
                        title = stringResource(R.string.video_loop_pause),
                        icon = Icons.Outlined.Pause,
                        value = params.loopPauseMs,
                        range = 0..10_000,
                        suffix = " ms",
                        onChange = { component.updateParams(params.copy(loopPauseMs = it)) }
                    )
                }
            }
            VideoIntSlider(
                title = stringResource(R.string.video_hold_end),
                icon = Icons.Outlined.Timer,
                value = params.holdEndMs,
                range = 0..10_000,
                suffix = " ms",
                onChange = { component.updateParams(params.copy(holdEndMs = it)) }
            )
        }
    )
}