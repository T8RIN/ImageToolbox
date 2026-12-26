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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.from_animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Repeat
import com.t8rin.imagetoolbox.core.resources.icons.Timelapse
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.SoundtrackSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoRepeats
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoBitrateSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoFpsSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.from_animation.screenLogic.FromAnimationVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.from_animation.screenLogic.durationMs
import kotlin.math.roundToInt

@Composable
fun FromAnimationVideoToolContent(
    component: FromAnimationVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            Column {
                VideoSwitch(
                    title = stringResource(R.string.video_original_timing),
                    subtitle = stringResource(R.string.video_original_timing_sub),
                    icon = Icons.Outlined.Timelapse,
                    checked = params.fps == 0,
                    onChange = {
                        val fps = if (it) 0 else info.fps.roundToInt().coerceIn(1, 60)
                        component.updateParams(params.copy(fps = fps))
                    }
                )
                AnimatedContent(
                    targetState = params.fps,
                    contentKey = { it > 0 },
                    modifier = Modifier.fillMaxWidth()
                ) { fps ->
                    if (fps > 0) {
                        Box(Modifier.padding(top = 8.dp)) {
                            VideoFpsSelector(
                                fps = fps,
                                isLimit = false,
                                onChange = { component.updateParams(params.copy(fps = it)) }
                            )
                        }
                    }
                }
            }
            VideoSwitch(
                title = stringResource(R.string.boomerang),
                subtitle = stringResource(R.string.boomerang_sub),
                checked = params.boomerang,
                icon = Icons.Rounded.Repeat,
                onChange = { component.updateParams(params.copy(boomerang = it)) }
            )
            VideoRepeats(
                repeats = params.repeats,
                onChange = { component.updateParams(params.copy(repeats = it)) }
            )
            VideoBitrateSelector(
                bitrate = params.bitrate,
                onChange = { component.updateParams(params.copy(bitrate = it)) }
            )
            SoundtrackSelector(
                value = params.soundtrack ?: VideoParams.ReplaceAudio(),
                filename = component.filename,
                durationMs = params.durationMs(info),
                onSelect = component::selectAudio,
                onRemove = component::removeAudio,
                onValueChange = { component.updateParams(params.copy(soundtrack = it)) }
            )
            ColorRowSelector(
                value = Color(params.background),
                onValueChange = { component.updateParams(params.copy(background = it.toArgb())) },
                allowAlpha = false,
                modifier = Modifier.container(shape = ShapeDefaults.extraLarge)
            )
        }
    )
}