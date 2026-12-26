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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.model.plus
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AccessTime
import com.t8rin.imagetoolbox.core.resources.icons.Animation
import com.t8rin.imagetoolbox.core.resources.icons.AspectRatio
import com.t8rin.imagetoolbox.core.resources.icons.BorderHorizontal
import com.t8rin.imagetoolbox.core.resources.icons.BorderVertical
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.Opacity
import com.t8rin.imagetoolbox.core.resources.icons.Timelapse
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberVideoPicker
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VolumeSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.overlay.screenLogic.OverlayVideoToolComponent

@Composable
fun OverlayVideoToolContent(
    component: OverlayVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val picker = if (params.animation) {
                rememberFilePicker(
                    mimeType = MimeType.Gif + MimeType.Png + MimeType.Webp + MimeType.Jxl,
                    onSuccess = component::selectVideo
                )
            } else {
                rememberVideoPicker(
                    picker = Picker.Single,
                    onSuccess = { it.firstOrNull()?.let(component::selectVideo) }
                )
            }
            Column {
                EnhancedButtonGroup(
                    items = listOf(
                        stringResource(R.string.video),
                        stringResource(R.string.video_sticker)
                    ),
                    selectedIndex = if (params.animation) 1 else 0,
                    onIndexChange = { component.updateAnimation(it == 1) },
                    isScrollable = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .container(ShapeDefaults.top)
                )
                PreferenceItem(
                    title = stringResource(
                        if (params.animation) R.string.video_pick_sticker else R.string.pick_video
                    ),
                    subtitle = component.filename
                        ?: if (params.animation) "GIF, APNG, WebP, JXL" else null,
                    startIcon = if (params.animation) Icons.Outlined.Animation else Icons.Outlined.VideoLibrary,
                    endIcon = Icons.Rounded.MiniEdit,
                    onClick = picker::launch,
                    shape = ShapeDefaults.bottom,
                    modifier = Modifier.fillMaxWidth()
                )
                AnimatedContent(
                    modifier = Modifier.fillMaxWidth(),
                    targetState = params.info
                ) { source ->
                    if (source != null) {
                        OverlayControls(
                            info = info,
                            source = source,
                            params = params,
                            onChange = component::updateParams
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun OverlayControls(
    info: VideoInfo,
    source: VideoInfo,
    params: VideoParams.Overlay,
    onChange: (VideoParams.Overlay) -> Unit
) {
    Column(
        modifier = Modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OverlayPosition(
            params = params,
            onChange = onChange
        )
        val total = info.durationMs.coerceAtMost(Int.MAX_VALUE.toLong())
        val remaining = total - params.startMs
        val length = if (params.animation) remaining.toInt()
        else minOf(source.durationMs, remaining).toInt()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            VideoIntSlider(
                value = params.startMs.toInt(),
                title = stringResource(R.string.video_overlay_start),
                range = 0 until total.toInt(),
                icon = Icons.Outlined.AccessTime,
                suffix = " ms",
                shape = ShapeDefaults.top,
                onChange = { onChange(params.copy(startMs = it.toLong())) }
            )
            VideoIntSlider(
                value = params.durationMs.takeIf { it > 0 }?.toInt()?.coerceAtMost(length)
                    ?: length,
                title = stringResource(R.string.video_overlay_duration),
                range = 1..length,
                icon = Icons.Outlined.Timelapse,
                suffix = " ms",
                shape = ShapeDefaults.bottom,
                onChange = { onChange(params.copy(durationMs = it.toLong())) }
            )
        }
        val hasAudio = source.audioTracks.isNotEmpty()
        val hasOriginal = info.audioTracks.isNotEmpty()
        if (hasAudio || hasOriginal) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasAudio) {
                    VolumeSelector(
                        value = params.volume,
                        shape = if (hasOriginal) ShapeDefaults.top else ShapeDefaults.extraLarge,
                        onChange = { onChange(params.copy(volume = it)) }
                    )
                }
                if (hasOriginal) {
                    VolumeSelector(
                        value = params.originalVolume,
                        original = true,
                        shape = if (hasAudio) ShapeDefaults.bottom else ShapeDefaults.extraLarge,
                        onChange = { onChange(params.copy(originalVolume = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayPosition(
    params: VideoParams.Overlay,
    onChange: (VideoParams.Overlay) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        VideoIntSlider(
            value = params.scale,
            title = stringResource(R.string.scale),
            range = 5..100,
            icon = Icons.Outlined.AspectRatio,
            suffix = "%",
            shape = ShapeDefaults.top,
            onChange = { onChange(params.copy(scale = it)) }
        )
        VideoIntSlider(
            value = params.opacity,
            title = stringResource(R.string.opacity),
            range = 0..100,
            icon = Icons.Rounded.Opacity,
            suffix = "%",
            shape = ShapeDefaults.center,
            onChange = { onChange(params.copy(opacity = it)) }
        )
        VideoIntSlider(
            value = params.x,
            title = stringResource(R.string.offset_x),
            range = -100..100,
            icon = Icons.Rounded.BorderVertical,
            suffix = "%",
            shape = ShapeDefaults.center,
            onChange = { onChange(params.copy(x = it)) }
        )
        VideoIntSlider(
            value = params.y,
            title = stringResource(R.string.offset_y),
            range = -100..100,
            icon = Icons.Rounded.BorderHorizontal,
            suffix = "%",
            shape = ShapeDefaults.bottom,
            onChange = { onChange(params.copy(y = it)) }
        )
    }
}