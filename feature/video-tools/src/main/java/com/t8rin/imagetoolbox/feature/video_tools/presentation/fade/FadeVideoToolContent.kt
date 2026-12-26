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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.fade

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.fadeDurationMs
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VideoFadeControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.fade.screenLogic.FadeVideoToolComponent

@Composable
fun FadeVideoToolContent(
    component: FadeVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            Column {
                VideoFadeControls(
                    value = params.fade,
                    durationMs = info.fadeDurationMs,
                    onChange = { component.updateParams(params.copy(fade = it)) }
                )
                AnimatedVideoControls(visible = component.audioTrackCount > 0) {
                    VideoSwitch(
                        title = stringResource(R.string.video_fade_audio),
                        subtitle = stringResource(R.string.video_fade_audio_sub),
                        checked = params.syncAudio,
                        icon = Icons.Outlined.GraphicEq,
                        enabled = params.fade.isEnabled,
                        onChange = { component.updateParams(params.copy(syncAudio = it)) }
                    )
                }
            }
            ColorRowSelector(
                value = Color(params.color),
                onValueChange = { component.updateParams(params.copy(color = it.toArgb())) },
                title = stringResource(R.string.color),
                allowAlpha = false,
                modifier = Modifier.container(shape = ShapeDefaults.extraLarge)
            )
        }
    )
}