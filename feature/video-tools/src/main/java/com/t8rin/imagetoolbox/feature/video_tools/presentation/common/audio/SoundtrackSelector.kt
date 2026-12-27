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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.model.plus
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.Repeat
import com.t8rin.imagetoolbox.core.resources.icons.ReplaceAudio
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.OffsetSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun VideoToolManager.loadAudio(
    uri: Uri,
    previous: VideoParams.ReplaceAudio? = null
): Pair<String?, VideoParams.ReplaceAudio> = withContext(Dispatchers.IO) {
    val audio = uri.toString()
    uri.filename() to (previous ?: VideoParams.ReplaceAudio()).copy(
        audio = audio,
        audioDurationMs = audioDuration(audio),
        offsetMs = 0
    )
}

@Composable
internal fun AudioPicker(
    filename: String?,
    onSelect: (Uri) -> Unit,
    enabled: Boolean = true,
    onRemove: (() -> Unit)? = null
) {
    val picker = rememberFilePicker(
        mimeType = MimeType.Audio + MimeType.Video,
        onSuccess = onSelect
    )
    PreferenceItemOverload(
        title = stringResource(R.string.video_pick_audio),
        enabled = enabled,
        subtitle = filename ?: "MP3, AAC, M4A, WAV, FLAC, OGG, Opus, AMR, MP4, MOV, MKV, WebM, 3GP",
        startIcon = { Icon(Icons.Rounded.ReplaceAudio, null) },
        endIcon = {
            if (onRemove != null) {
                EnhancedIconButton(
                    onClick = onRemove,
                    enabled = enabled,
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(0.4f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Icon(Icons.Outlined.Delete, null)
                }
            } else Icon(Icons.Rounded.MiniEdit, null)
        },
        onClick = picker::pickFile,
        shape = ShapeDefaults.extraLarge,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun SoundtrackSelector(
    value: VideoParams.ReplaceAudio,
    filename: String?,
    durationMs: Long,
    onSelect: (Uri) -> Unit,
    onValueChange: (VideoParams.ReplaceAudio) -> Unit,
    enabled: Boolean = true,
    onRemove: (() -> Unit)? = null,
    withOriginal: Boolean = false
) {
    Column {
        AudioPicker(
            filename = filename,
            onSelect = onSelect,
            enabled = enabled,
            onRemove = onRemove.takeIf { value.audio != null }
        )
        AnimatedVideoControls(visible = value.audio != null) {
            VolumeAndPitchControls(
                volume = value.volume,
                pitch = value.pitch,
                onChange = { volume, pitch ->
                    onValueChange(
                        value.copy(
                            volume = volume,
                            pitch = pitch
                        )
                    )
                }
            )
            if (withOriginal) {
                VolumeAndPitchControls(
                    volume = value.originalVolume,
                    pitch = value.originalPitch,
                    original = true,
                    onChange = { volume, pitch ->
                        onValueChange(
                            value.copy(
                                originalVolume = volume,
                                originalPitch = pitch
                            )
                        )
                    }
                )
            }
            val limit = Int.MAX_VALUE.toLong()
            val range = (1 - value.audioDurationMs).coerceIn(-limit, 0).toInt() until
                    durationMs.coerceAtMost(limit).toInt()
            OffsetSelector(
                value = value.offsetMs,
                range = range,
                onChange = { onValueChange(value.copy(offsetMs = it)) }
            )
            VideoSwitch(
                checked = value.loop,
                title = stringResource(R.string.video_loop_audio),
                subtitle = stringResource(R.string.video_loop_audio_sub),
                icon = Icons.Rounded.Repeat,
                onChange = { onValueChange(value.copy(loop = it)) }
            )
            val available = durationMs - value.offsetMs.coerceAtLeast(0)
            val audio = value.audioDurationMs + value.offsetMs.coerceAtMost(0)
            VideoFadeControls(
                value = value.fade,
                durationMs = if (value.loop) available else minOf(available, audio),
                onChange = { onValueChange(value.copy(fade = it)) }
            )
        }
    }
}