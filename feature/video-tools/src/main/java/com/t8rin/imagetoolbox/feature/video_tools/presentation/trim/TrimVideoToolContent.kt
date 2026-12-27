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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.trim

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Scissors
import com.t8rin.imagetoolbox.core.resources.icons.Speed
import com.t8rin.imagetoolbox.core.resources.icons.Timelapse
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoMarkers
import com.t8rin.imagetoolbox.feature.video_tools.presentation.trim.screenLogic.TrimVideoToolComponent
import kotlin.math.abs

@Composable
fun TrimVideoToolContent(
    component: TrimVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, playback ->
            val params = component.params
            val range = params.range
            val selectRange = { interval: VideoRange ->
                playback?.player?.pause()
                playback?.seek(interval.startMs)
                component.updateRange(interval)
            }

            VideoMarkers(
                title = stringResource(R.string.video_add_range),
                icon = Icons.Outlined.Timelapse,
                markers = params.intervals,
                enabled = range !in params.intervals && (range.startMs > 0 || range.endMs < info.durationMs),
                label = { "${it.startMs.videoTime()} – ${it.endMs.videoTime()}" },
                selected = { range == it },
                onAdd = {
                    val intervals = (params.intervals + range).sortedBy { it.startMs }
                    component.updateParams(params.copy(intervals = intervals))
                },
                onSelect = selectRange,
                onRemove = { interval ->
                    val intervals = params.intervals - interval
                    if (interval == range) {
                        val nearest = intervals.minByOrNull { abs(it.startMs - range.startMs) }
                        selectRange(nearest ?: VideoRange())
                    }
                    component.updateParams(params.copy(intervals = intervals))
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VideoSwitch(
                    title = stringResource(R.string.video_remove_range),
                    subtitle = stringResource(R.string.video_remove_range_sub),
                    checked = params.remove,
                    enabled = params.remove || component.canRemove,
                    icon = Icons.Rounded.Scissors,
                    shape = ShapeDefaults.top,
                    onChange = { component.updateParams(params.copy(remove = it)) }
                )
                VideoSwitch(
                    title = stringResource(R.string.video_fast_trim),
                    subtitle = stringResource(R.string.video_fast_trim_sub),
                    checked = params.fast,
                    enabled = info.canPreview,
                    icon = Icons.Outlined.Speed,
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(fast = it)) }
                )
            }
        }
    )
}