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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.silence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Padding
import com.t8rin.imagetoolbox.core.resources.icons.Preview
import com.t8rin.imagetoolbox.core.resources.icons.Timer
import com.t8rin.imagetoolbox.core.resources.icons.VolumeOff
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.AudioTrackSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.silence.screenLogic.SilenceVideoToolComponent

@Composable
fun SilenceVideoToolContent(
    component: SilenceVideoToolComponent
) {
    val params = component.params
    BaseVideoToolContent(
        component = component,
        analysis = component,
        controls = { info, _ ->
            Column {
                AudioTrackSelector(
                    tracks = info.audioTracks.take(component.audioTrackCount),
                    value = params.track,
                    onChange = { component.updateParams(params.copy(track = it)) }
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VideoIntSlider(
                        value = params.thresholdDb,
                        title = stringResource(R.string.threshold),
                        icon = Icons.Outlined.VolumeOff,
                        suffix = " dB",
                        range = -80..-5,
                        shape = ShapeDefaults.top,
                        onChange = { component.updateParams(params.copy(thresholdDb = it)) }
                    )
                    VideoIntSlider(
                        value = params.minimumMs,
                        title = stringResource(R.string.video_silence_minimum),
                        icon = Icons.Outlined.Timer,
                        suffix = " ms",
                        range = 50..5000,
                        shape = ShapeDefaults.center,
                        onChange = { component.updateParams(params.copy(minimumMs = it)) }
                    )
                    VideoIntSlider(
                        value = params.paddingMs,
                        title = stringResource(R.string.video_silence_padding),
                        icon = Icons.Outlined.Padding,
                        suffix = " ms",
                        range = 0..1000,
                        shape = ShapeDefaults.bottom,
                        onChange = { component.updateParams(params.copy(paddingMs = it)) }
                    )
                }
            }
            Column {
                VideoSwitch(
                    title = stringResource(R.string.video_skip_silence),
                    subtitle = stringResource(R.string.video_skip_silence_sub),
                    icon = Icons.Outlined.Preview,
                    checked = params.skipInPreview,
                    enabled = params.canCut,
                    onChange = { component.updateParams(params.copy(skipInPreview = it)) }
                )
                AnimatedVideoControls(visible = params.analysis != null) {
                    InfoContainer(
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = when (params.removedMs) {
                            0L -> stringResource(R.string.video_silence_none)
                            info.durationMs -> stringResource(R.string.video_silence_all)
                            else -> stringResource(
                                R.string.video_silence_result,
                                params.removedMs.videoTime(),
                                (info.durationMs - params.removedMs).videoTime()
                            )
                        }
                    )
                }
            }
        }
    )
}