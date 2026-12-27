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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.merge

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MotionPlay
import com.t8rin.imagetoolbox.core.resources.icons.Timelapse
import com.t8rin.imagetoolbox.core.resources.icons.Timer
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoTransition
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoTransition.Type
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.merge.screenLogic.MergeVideoToolComponent

@Composable
internal fun TransitionControls(
    component: MergeVideoToolComponent,
    playback: VideoPlayback?,
    index: Int
) {
    val params = component.params
    val timeline = params.timeline
    val value = timeline.cuts.getOrNull(index) ?: return
    val after = params.clips[index].uri
    val maxDuration = timeline.maximumDuration(index)
    val showSettings = value.type != Type.None && maxDuration > 0

    fun update(transform: VideoTransition.() -> VideoTransition) {
        val previous = component.params
        component.updateTransition(
            after = after,
            transform = transform
        )
        val updated = component.params
        playback?.preview(
            range = updated.timeline.previewRange(index),
            waitForComposition = previous != updated
        )
    }

    Column {
        DataSelector(
            value = value.type,
            entries = Type.entries,
            spanCount = 2,
            title = stringResource(R.string.transition),
            titleIcon = Icons.Outlined.MotionPlay,
            itemContentText = {
                stringResource(
                    when (it) {
                        Type.None -> R.string.none
                        Type.Crossfade -> R.string.crossfade
                        Type.PushLeft -> R.string.video_transition_push_left
                        Type.PushUp -> R.string.video_transition_push_up
                        Type.SlideLeft -> R.string.video_transition_slide_left
                        Type.SlideUp -> R.string.video_transition_slide_up
                        Type.Zoom -> R.string.video_transition_zoom
                        Type.Spin -> R.string.video_transition_spin
                        Type.FadeBlack -> R.string.video_transition_fade_black
                    }
                )
            },
            shape = if (showSettings) ShapeDefaults.top else ShapeDefaults.extraLarge,
            onValueChange = { update { copy(type = it) } }
        )
        AnimatedVideoControls(
            visible = showSettings,
            spacing = 4.dp
        ) {
            VideoIntSlider(
                value = value.durationMs.coerceAtMost(maxDuration),
                title = stringResource(R.string.video_transition_duration),
                icon = Icons.Outlined.Timer,
                range = 1..maxDuration,
                suffix = " ms",
                shape = ShapeDefaults.center,
                onChange = { update { copy(durationMs = it) } }
            )
            VideoSwitch(
                title = stringResource(R.string.smoothing),
                subtitle = stringResource(R.string.video_transition_smooth_sub),
                checked = value.smooth,
                icon = Icons.Outlined.Timelapse,
                shape = ShapeDefaults.bottom,
                onChange = { update { copy(smooth = it) } }
            )
        }
    }
}