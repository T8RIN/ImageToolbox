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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.convert

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.HdrOn
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoEncodingControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.convert.screenLogic.ConvertVideoToolComponent

@Composable
fun ConvertVideoToolContent(
    component: ConvertVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            if (component.hasHdr) {
                VideoSwitch(
                    title = stringResource(R.string.video_convert_to_sdr),
                    subtitle = stringResource(R.string.video_convert_to_sdr_sub),
                    checked = params.settings.toneMapHdr,
                    icon = Icons.Outlined.HdrOn,
                    onChange = {
                        component.updateParams(
                            params.copy(
                                settings = params.settings.copy(
                                    toneMapHdr = it
                                )
                            )
                        )
                    }
                )
            }
            VideoEncodingControls(
                allowProfile = !component.hasHdr || params.settings.toneMapHdr,
                settings = params.settings,
                capabilities = component.videoManager.capabilities,
                showBitrate = true,
                hasAudio = component.audioTrackCount > 0,
                onChange = { component.updateParams(params.copy(settings = it)) }
            )
        }
    )
}