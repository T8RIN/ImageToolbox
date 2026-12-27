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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ZoomIn
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.SoundtrackSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoCanvasSize
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoClipList
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoFillSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoMuteSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoFpsSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.videoPreviewContainer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.merge.screenLogic.MergeVideoToolComponent

@Composable
fun MergeVideoToolContent(
    component: MergeVideoToolComponent
) {
    var editedUri by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val params = component.params
    val index = params.clips.indexOfFirst { it.uri == editedUri }

    BaseVideoToolContent(
        component = component,
        videoPreview = { _, playback ->
            if (showSettings && index in params.timeline.cuts.indices) {
                Spacer(Modifier
                    .videoPreviewContainer()
                    .aspectRatio(playback.outputRatio))
            } else {
                VideoPreview(playback = playback)
            }
        },
        controls = { info, playback ->
            val imagesOnly = params.clips.all { it.info.isImage }
            val picker = rememberVideoPicker(
                includeImages = true,
                onSuccess = { uris ->
                    component.setUris(component.uris + uris)
                }
            )
            Column {
                VideoClipList(
                    component = component,
                    onAdd = picker::launch,
                    timeline = params.timeline,
                    onEdit = {
                        editedUri = it
                        showSettings = true
                    },
                    title = stringResource(if (imagesOnly) R.string.images_order else R.string.files_order)
                )
                AnimatedVideoControls(visible = params.clips.size == 2) {
                    TransitionControls(
                        component = component,
                        playback = playback,
                        index = 0
                    )
                }
            }
            ClipSettingsSheet(
                component = component,
                playback = playback,
                index = index,
                visible = showSettings,
                onDismiss = { showSettings = it }
            )
            VideoCanvasSize(
                info = component.firstInfo ?: info,
                width = params.width,
                height = params.height,
                onSizeChange = { width, height ->
                    component.updateParams(
                        params.copy(
                            width = width,
                            height = height
                        )
                    )
                }
            )
            Column {
                VideoFillSwitch(
                    checked = params.crop,
                    onChange = { component.updateParams(params.copy(crop = it)) }
                )
                AnimatedVideoControls(visible = params.clips.any { it.info.isImage }) {
                    VideoIntSlider(
                        value = params.zoom,
                        title = stringResource(R.string.video_slide_zoom),
                        icon = Icons.Outlined.ZoomIn,
                        range = -100..100,
                        suffix = "%",
                        onChange = { component.updateParams(params.copy(zoom = it)) }
                    )
                }
            }
            Column {
                VideoFpsSelector(
                    fps = if (imagesOnly && params.fps == 0) 30 else params.fps,
                    isLimit = !imagesOnly,
                    onChange = { component.updateParams(params.copy(fps = it)) }
                )
                AnimatedVideoControls(visible = component.audioTrackCount > 0) {
                    VideoMuteSwitch(
                        checked = params.mute,
                        onChange = { component.updateParams(params.copy(mute = it)) }
                    )
                }
            }
            SoundtrackSelector(
                value = params.soundtrack,
                filename = component.filename,
                enabled = !component.isImageLoading,
                durationMs = params.durationMs,
                onSelect = component::selectAudio,
                onValueChange = { component.updateParams(params.copy(soundtrack = it)) },
                onRemove = component::removeAudio
            )
        }
    )
}