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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Schedule
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VolumeSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.videoPreviewContainer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.merge.screenLogic.MergeVideoToolComponent

@Composable
internal fun ClipSettingsSheet(
    component: MergeVideoToolComponent,
    playback: VideoPlayback?,
    index: Int,
    visible: Boolean,
    onDismiss: (Boolean) -> Unit
) {
    val params = component.params
    val clip = params.clips.getOrNull(index) ?: return

    fun updateClip(value: VideoClip) {
        if (value == clip) return
        component.updateClip(value)
        val timeline = component.params.timeline
        if (index in timeline.cuts.indices) {
            playback?.preview(
                range = timeline.previewRange(index),
                waitForComposition = true
            )
        }
    }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = {
            TitleItem(
                text = stringResource(R.string.params),
                icon = Icons.Rounded.Tune
            )
        },
        confirmButton = {
            EnhancedButton(
                onClick = { onDismiss(false) },
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        val portrait by isPortraitOrientationAsState()
        val preview: @Composable (Modifier) -> Unit = { modifier ->
            if (playback != null && index in params.timeline.cuts.indices) {
                Box(
                    modifier = modifier.padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (visible) {
                        DisposableEffect(playback, index) {
                            playback.preview(params.timeline.previewRange(index))
                            onDispose { playback.cancelPreview() }
                        }
                        VideoPreview(playback = playback)
                    } else {
                        Spacer(Modifier
                            .videoPreviewContainer()
                            .aspectRatio(playback.outputRatio))
                    }
                }
            }
        }
        val controls: @Composable (Modifier) -> Unit = { modifier ->
            Column(
                modifier = modifier
                    .enhancedVerticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (clip.info.isImage) {
                    VideoIntSlider(
                        value = params.timeline.clipDuration(index).toInt(),
                        title = stringResource(R.string.video_slide_duration),
                        icon = Icons.Outlined.Schedule,
                        range = params.timeline.minimumSlideDuration(index).toInt()..60_000,
                        suffix = " ms",
                        onChange = { updateClip(clip.copy(durationMs = it.toLong())) }
                    )
                } else if (clip.info.audioTracks.isNotEmpty()) {
                    VolumeSelector(
                        value = clip.volume,
                        shape = ShapeDefaults.extraLarge,
                        onChange = { updateClip(clip.copy(volume = it)) }
                    )
                }
                TransitionControls(
                    component = component,
                    playback = playback,
                    index = index
                )
            }
        }

        if (portrait) {
            preview(Modifier
                .fillMaxWidth()
                .heightIn(max = LocalScreenSize.current.height * 0.3f))
            controls(Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                preview(Modifier.weight(1.2f))
                controls(Modifier.weight(1f))
            }
        }
    }
}