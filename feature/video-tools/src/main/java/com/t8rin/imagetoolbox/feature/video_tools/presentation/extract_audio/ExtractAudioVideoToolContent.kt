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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.extract_audio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileExport
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.InfoContainer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.AudioChannelsSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.AudioBitrateSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.extract_audio.screenLogic.ExtractAudioVideoToolComponent

@Composable
fun ExtractAudioVideoToolContent(
    component: ExtractAudioVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val tracks = info.audioTracks.take(component.audioTrackCount)
            if (tracks.isEmpty()) {
                InfoContainer(text = stringResource(R.string.video_no_audio))
                return@BaseVideoToolContent
            }
            Column {
                AnimatedVisibility(
                    visible = tracks.size > 1,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DataSelector(
                        value = params.track,
                        modifier = Modifier.padding(bottom = 8.dp),
                        entries = tracks.indices.toList(),
                        spanCount = if (tracks.size < 8) 1 else 2,
                        shape = ShapeDefaults.extraLarge,
                        onValueChange = { component.updateParams(params.copy(track = it)) },
                        title = stringResource(R.string.video_audio_track),
                        titleIcon = Icons.Outlined.GraphicEq,
                        itemContentText = { "${it + 1} · ${tracks[it]}" }
                    )
                }
                DataSelector(
                    value = params.format,
                    entries = component.formats,
                    spanCount = 1,
                    shape = ShapeDefaults.extraLarge,
                    onValueChange = { component.updateParams(params.copy(format = it)) },
                    title = stringResource(R.string.svg_output),
                    titleIcon = Icons.Outlined.FileExport,
                    itemContentText = {
                        when (it) {
                            AudioFormat.Original -> stringResource(R.string.original)
                            AudioFormat.Ogg -> "Ogg Opus"
                            else -> it.name.uppercase()
                        }
                    }
                )
                val encoded = params.format != AudioFormat.Original
                AnimatedVideoControls(visible = encoded) {
                    AudioChannelsSelector(
                        value = params.channels,
                        onChange = { component.updateParams(params.copy(channels = it)) }
                    )
                }
                AnimatedVideoControls(
                    visible = encoded && params.format != AudioFormat.Wav && params.format != AudioFormat.Flac
                ) {
                    AudioBitrateSelector(
                        bitrate = params.bitrate,
                        onChange = { component.updateParams(params.copy(bitrate = it)) }
                    )
                }
                AnimatedVideoControls(visible = encoded && params.format != AudioFormat.Ogg) {
                    DataSelector(
                        value = params.sampleRate,
                        entries = listOf(0, 48000, 44100, 32000, 24000, 22050, 16000, 11025, 8000),
                        spanCount = 2,
                        shape = ShapeDefaults.extraLarge,
                        onValueChange = { component.updateParams(params.copy(sampleRate = it)) },
                        title = stringResource(R.string.video_sample_rate),
                        titleIcon = Icons.Rounded.Tune,
                        itemContentText = { if (it == 0) stringResource(R.string.original) else "$it Hz" }
                    )
                }
            }
        }
    )
}