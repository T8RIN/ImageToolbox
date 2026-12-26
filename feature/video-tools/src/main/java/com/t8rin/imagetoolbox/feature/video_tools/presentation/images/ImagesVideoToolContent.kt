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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.images

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Timelapse
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFrameMode
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.FrameImageFormat
import com.t8rin.imagetoolbox.feature.video_tools.presentation.images.components.VideoFrameSelection
import com.t8rin.imagetoolbox.feature.video_tools.presentation.images.screenLogic.ImagesVideoToolComponent
import kotlin.math.roundToLong

@Composable
fun ImagesVideoToolContent(
    component: ImagesVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, playback ->
            val params = component.params
            val uri = component.selectedUri ?: return@BaseVideoToolContent
            val times by key(uri) {
                produceState<List<Long>?>(null, params.mode) {
                    if (params.mode != VideoFrameMode.Selected || !value.isNullOrEmpty()) {
                        return@produceState
                    }
                    value = runSuspendCatching {
                        component.videoManager.frameTimes(uri.toString())
                    }.onFailure(AppToastHost::showFailureToast).getOrDefault(emptyList())
                }
            }
            Column {
                EnhancedButtonGroup(
                    items = listOf(
                        stringResource(R.string.video_selected_frames),
                        stringResource(R.string.video_frame_interval),
                        stringResource(R.string.video_all_frames),
                        stringResource(R.string.video_keyframes)
                    ),
                    selectedIndex = params.mode.ordinal,
                    onIndexChange = {
                        component.updateParams(params.copy(mode = VideoFrameMode.entries[it]))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .container(ShapeDefaults.extraLarge)
                )
                AnimatedContent(
                    targetState = params.mode,
                    modifier = Modifier.fillMaxWidth()
                ) { mode ->
                    if (mode == VideoFrameMode.All || mode == VideoFrameMode.Keyframes) {
                        return@AnimatedContent
                    }
                    Box(Modifier.padding(top = 8.dp)) {
                        if (mode == VideoFrameMode.Selected) {
                            VideoFrameSelection(
                                component = component,
                                playback = playback,
                                times = times,
                                positions = params.positions,
                                onChange = { component.updateParams(params.copy(positions = it)) },
                                onSeek = {
                                    playback?.player?.pause()
                                    playback?.seek(it)
                                }
                            )
                        } else {
                            EnhancedSliderItem(
                                value = params.intervalMs,
                                title = stringResource(R.string.video_frame_interval),
                                icon = Icons.Outlined.Timelapse,
                                valueRange = 1f..maxOf(1000f, info.durationMs.toFloat()),
                                valueSuffix = " ms",
                                internalStateTransformation = Float::roundToLong,
                                onValueChange = { component.updateParams(params.copy(intervalMs = it.roundToLong())) },
                                shape = ShapeDefaults.extraLarge
                            )
                        }
                    }
                }
            }
            FrameImageFormat(
                info = component.imageInfo,
                onChange = component::updateImageInfo
            )
        }
    )
}