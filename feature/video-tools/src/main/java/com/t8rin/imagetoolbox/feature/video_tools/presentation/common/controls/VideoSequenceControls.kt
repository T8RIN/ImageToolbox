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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.VolumeOff
import com.t8rin.imagetoolbox.core.ui.widget.controls.FileReorderVerticalList
import com.t8rin.imagetoolbox.core.ui.widget.controls.ResizeImageField
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.value.ValueDialog
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.TransitionTimeline
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.canvasSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoSequenceComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.resize.VideoSizePresets
import kotlin.math.roundToInt

@Composable
internal fun VideoClipList(
    component: VideoSequenceComponent<*>,
    onAdd: () -> Unit,
    title: String = stringResource(R.string.files_order),
    timeline: TransitionTimeline? = null,
    onEdit: ((String) -> Unit)? = null
) {
    val clips = timeline?.clips ?: component.params.clips
    val byUri = remember(clips) { clips.indices.associateBy { clips[it].uri } }

    FileReorderVerticalList(
        files = component.uris,
        title = title,
        previewUri = component::preview,
        additionalInfo = { uri ->
            byUri[uri.toString()]?.let { index ->
                val duration = timeline?.clipDuration(index) ?: clips[index].durationMs
                duration.videoTime(withMillis = duration % 1000 != 0L)
            }.orEmpty()
        },
        onReorder = component::setUris,
        onNeedToAddFile = onAdd,
        onNeedToRemoveFileAt = component::removeAt,
        fileActions = { uri ->
            val index = byUri[uri.toString()] ?: return@FileReorderVerticalList
            val clip = clips[index]
            val hasTransition = timeline != null && index < timeline.cuts.size
            if (clip.info.isImage || clip.info.audioTracks.isNotEmpty() || hasTransition) {
                var expanded by rememberSaveable { mutableStateOf(false) }
                EnhancedIconButton(
                    modifier = Modifier.size(32.dp),
                    forceMinimumInteractiveComponentSize = false,
                    onClick = {
                        if (onEdit != null) onEdit(clip.uri)
                        else expanded = true
                    }
                ) {
                    Icon(Icons.Rounded.MiniEdit, null)
                }
                if (onEdit == null) {
                    ValueDialog(
                        title = "${stringResource(R.string.video_volume)} (%)",
                        valueRange = 0f..300f,
                        valueState = (clip.volume * 100).roundToInt().toString(),
                        expanded = expanded,
                        onDismiss = { expanded = false },
                        onValueUpdate = { component.updateClip(clip.copy(volume = it / 100f)) },
                        valueTransformation = Float::roundToInt
                    )
                }
            }
        }
    )
}

@Composable
internal fun VideoCanvasSize(
    info: VideoInfo,
    width: Int,
    height: Int,
    onSizeChange: (Int, Int) -> Unit
) {
    val [originalWidth, originalHeight] = info.canvasSize()
    VideoSizePresets(
        width = width,
        height = height,
        onSelect = { onSizeChange(it.width, it.height) }
    )
    ResizeImageField(
        imageInfo = ImageInfo(
            width = width,
            height = height
        ),
        originalSize = IntegerSize(
            width = originalWidth,
            height = originalHeight
        ),
        onWidthChange = { onSizeChange(it, height) },
        onHeightChange = { onSizeChange(width, it) }
    )
}

@Composable
internal fun VideoFillSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    VideoSwitch(
        title = stringResource(R.string.video_fill_frame),
        subtitle = stringResource(R.string.video_fill_frame_sub),
        checked = checked,
        icon = Icons.Rounded.CropSmall,
        onChange = onChange
    )
}

@Composable
internal fun VideoMuteSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    VideoSwitch(
        title = stringResource(R.string.mute_video),
        subtitle = stringResource(R.string.mute_video_sub),
        checked = checked,
        icon = Icons.Outlined.VolumeOff,
        onChange = onChange
    )
}