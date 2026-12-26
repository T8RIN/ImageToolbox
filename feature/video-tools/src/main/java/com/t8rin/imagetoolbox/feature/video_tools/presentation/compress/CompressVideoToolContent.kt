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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.compress

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.File
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoBitrateSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoEncodingControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.compress.screenLogic.CompressVideoToolComponent

@Composable
fun CompressVideoToolContent(
    component: CompressVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val bySize = params.targetSizeMb > 0
            val minimum = params.minimumSizeMb(info)
            val bitrate = info.bitrate.takeIf { it > 0 } ?: params.targetBitrate(info)
            val estimatedMb = (info.durationMs * bitrate / (8 * 1024 * 1024)).toInt()
            EnhancedButtonGroup(
                items = listOf(
                    stringResource(R.string.video_bitrate),
                    stringResource(R.string.video_target_size)
                ),
                selectedIndex = if (bySize) 1 else 0,
                onIndexChange = {
                    val useSize = it == 1
                    if (useSize != bySize) {
                        val size = if (useSize) (estimatedMb / 2).coerceAtLeast(minimum) else 0
                        component.updateParams(params.copy(targetSizeMb = size))
                    }
                },
                isScrollable = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .container(ShapeDefaults.extraLarge)
            )
            AnimatedContent(
                modifier = Modifier.fillMaxWidth(),
                targetState = params.targetSizeMb,
                contentKey = { it > 0 }
            ) { targetSizeMb ->
                if (targetSizeMb > 0) {
                    VideoIntSlider(
                        title = stringResource(R.string.video_target_size),
                        icon = Icons.Outlined.File,
                        value = targetSizeMb,
                        range = minimum..maxOf(100, estimatedMb, targetSizeMb),
                        suffix = " MB",
                        onChange = { component.updateParams(params.copy(targetSizeMb = it)) }
                    )
                } else {
                    VideoBitrateSelector(
                        bitrate = params.targetBitrate(info),
                        allowAuto = false,
                        onChange = {
                            component.updateParams(
                                params.copy(settings = params.settings.copy(bitrate = it))
                            )
                        }
                    )
                }
            }
            VideoEncodingControls(
                allowProfile = !info.isHdr,
                settings = params.settings,
                capabilities = component.videoManager.capabilities,
                showBitrate = false,
                hasAudio = component.audioTrackCount > 0,
                onChange = { component.updateParams(params.copy(settings = it)) }
            )
        }
    )
}