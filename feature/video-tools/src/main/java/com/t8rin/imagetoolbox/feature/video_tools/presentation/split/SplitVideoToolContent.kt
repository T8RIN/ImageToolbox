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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.split

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Counter
import com.t8rin.imagetoolbox.core.resources.icons.Scissors
import com.t8rin.imagetoolbox.core.resources.icons.Storage
import com.t8rin.imagetoolbox.core.resources.icons.Timelapse
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoSplitMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.canAddPoint
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.interval
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.maxSplitParts
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.maxSplitSizeMb
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.splitIntervals
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.targetSizeMb
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoMarkers
import com.t8rin.imagetoolbox.feature.video_tools.presentation.split.screenLogic.SplitVideoToolComponent

@Composable
fun SplitVideoToolContent(
    component: SplitVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, playback ->
            val params = component.params
            val maxSize = info.maxSplitSizeMb
            val modes = VideoSplitMode.entries.filter { it != VideoSplitMode.Size || maxSize > 0 }
            EnhancedButtonGroup(
                items = modes.map { stringResource(it.title) },
                selectedIndex = modes.indexOf(params.mode),
                onIndexChange = { component.updateParams(params.copy(mode = modes[it])) },
                modifier = Modifier
                    .fillMaxWidth()
                    .container(ShapeDefaults.extraLarge)
            )
            AnimatedContent(
                targetState = params.mode,
                modifier = Modifier.fillMaxWidth()
            ) { mode ->
                when (mode) {
                    VideoSplitMode.Parts -> VideoIntSlider(
                        value = params.parts,
                        title = stringResource(R.string.video_parts),
                        icon = Icons.Outlined.Counter,
                        range = 2..info.maxSplitParts.coerceIn(2, 100),
                        onChange = { component.updateParams(params.copy(parts = it)) }
                    )

                    VideoSplitMode.Interval -> VideoIntSlider(
                        value = params.interval(info).toInt(),
                        title = stringResource(R.string.interval),
                        icon = Icons.Outlined.Timelapse,
                        range = info.splitIntervals,
                        suffix = " ms",
                        onChange = { component.updateParams(params.copy(intervalMs = it.toLong())) }
                    )

                    VideoSplitMode.Size -> VideoIntSlider(
                        value = params.targetSizeMb(info),
                        title = stringResource(R.string.video_target_size),
                        icon = Icons.Rounded.Storage,
                        range = ((maxSize / 1000) + 1)..maxSize,
                        suffix = " MB",
                        onChange = { component.updateParams(params.copy(sizeMb = it)) }
                    )

                    VideoSplitMode.Points -> {
                        val positionMs = playback?.positionMs ?: 0L
                        VideoMarkers(
                            title = stringResource(R.string.video_add_point),
                            icon = Icons.Rounded.Scissors,
                            markers = params.points,
                            label = { it.videoTime() },
                            selected = { positionMs == it },
                            enabled = params.canAddPoint(
                                info = info,
                                positionMs = positionMs
                            ),
                            onAdd = {
                                val points = (params.points + positionMs).sorted()
                                component.updateParams(params.copy(points = points))
                            },
                            onSelect = {
                                playback?.player?.pause()
                                playback?.seek(it)
                            },
                            onRemove = {
                                component.updateParams(params.copy(points = params.points - it))
                            }
                        )
                    }
                }
            }
        }
    )
}

private val VideoSplitMode.title: Int
    get() = when (this) {
        VideoSplitMode.Parts -> R.string.video_parts
        VideoSplitMode.Interval -> R.string.interval
        VideoSplitMode.Size -> R.string.video_target_size
        VideoSplitMode.Points -> R.string.video_split_points
    }