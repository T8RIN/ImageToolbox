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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AspectRatio
import com.t8rin.imagetoolbox.core.resources.icons.DataThresholding
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.core.resources.icons.Timer
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.resources.icons.VideoSettings
import com.t8rin.imagetoolbox.core.resources.icons.VolumeOff
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.Mp4Mode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoBitrateMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCapabilities
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoContainer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoExportParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch

@Composable
internal fun VideoEncodingControls(
    settings: VideoExportParams,
    capabilities: VideoCapabilities,
    showBitrate: Boolean,
    hasAudio: Boolean,
    allowProfile: Boolean = true,
    onChange: (VideoExportParams) -> Unit
) {
    val containers = capabilities.codecs.map { it.container }.distinct()
    val container = settings.codec.container
    EnhancedButtonGroup(
        items = containers.map { it.title },
        selectedIndex = containers.indexOf(container),
        onIndexChange = { index ->
            val selected = containers[index]
            if (selected != container) {
                val codec = capabilities.codecs.first { it.container == selected }
                onChange(
                    settings.withCodec(
                        codec = codec,
                        audioSupported = capabilities.supportsAudio(codec)
                    )
                )
            }
        },
        isScrollable = false,
        modifier = Modifier
            .fillMaxWidth()
            .container(ShapeDefaults.extraLarge)
    )
    val codecs = capabilities.codecs.filter { it.container == container }
    DataSelector(
        value = settings.codec,
        entries = codecs,
        spanCount = if (codecs.size < 8) 1 else 2,
        shape = ShapeDefaults.extraLarge,
        onValueChange = {
            if (it != settings.codec) {
                onChange(
                    settings.withCodec(
                        codec = it,
                        audioSupported = capabilities.supportsAudio(it)
                    )
                )
            }
        },
        title = stringResource(R.string.video_codec),
        titleIcon = Icons.Outlined.Movie,
        itemContentText = { it.title },
        key = { it.name }
    )
    val profiles = remember(capabilities, settings.codec) { capabilities.profiles(settings.codec) }
    val modes = remember(capabilities, settings.codec) { capabilities.bitrateModes(settings.codec) }
    Column {
        VideoIntSlider(
            value = settings.keyframeInterval,
            title = stringResource(R.string.video_keyframe_interval),
            icon = Icons.Outlined.Timer,
            range = 0..30,
            suffix = " s",
            zeroText = stringResource(R.string.auto),
            onChange = { onChange(settings.copy(keyframeInterval = it)) }
        )
        AnimatedVideoControls(visible = container == VideoContainer.Mp4) {
            DataSelector(
                value = settings.mp4Mode,
                entries = Mp4Mode.entries,
                spanCount = 1,
                shape = ShapeDefaults.extraLarge,
                onValueChange = { onChange(settings.copy(mp4Mode = it)) },
                title = stringResource(R.string.video_mp4_layout),
                titleIcon = Icons.Outlined.VideoSettings,
                itemContentText = { it.title() }
            )
        }
        AnimatedVideoControls(visible = allowProfile && profiles.isNotEmpty()) {
            DataSelector(
                value = profiles.indexOfFirst { it == settings.profile } + 1,
                entries = (0..profiles.size).toList(),
                spanCount = 1,
                shape = ShapeDefaults.extraLarge,
                onValueChange = { onChange(settings.copy(profile = profiles.getOrNull(it - 1))) },
                title = stringResource(R.string.video_profile),
                titleIcon = Icons.Rounded.Tune,
                itemContentText = {
                    profiles.getOrNull(it - 1)?.name ?: stringResource(R.string.auto)
                }
            )
        }
        AnimatedVideoControls(visible = modes.size > 1) {
            DataSelector(
                value = settings.bitrateMode,
                entries = modes,
                spanCount = 1,
                shape = ShapeDefaults.extraLarge,
                onValueChange = { onChange(settings.copy(bitrateMode = it)) },
                title = stringResource(R.string.video_bitrate_mode),
                titleIcon = Icons.Outlined.DataThresholding,
                itemContentText = {
                    if (it == VideoBitrateMode.Auto) stringResource(R.string.auto)
                    else it.name.uppercase()
                }
            )
        }
    }
    if (showBitrate) {
        VideoBitrateSelector(
            bitrate = settings.bitrate,
            onChange = { onChange(settings.copy(bitrate = it)) }
        )
    }
    val sizes = capabilities.frameSizes(settings.codec)
    val heights = sizes.map { it.second }
    val resolutions = listOf(0) + heights.ifEmpty {
        val presets = listOf(2160, 1440, 1080, 720, 480, 360, 240, 144)
        if (settings.height == 0 || settings.height in presets) presets
        else (presets + settings.height).sortedDescending()
    }
    DataSelector(
        value = if (heights.isEmpty() || settings.height == 0) settings.height else {
            heights.firstOrNull { it <= settings.height } ?: heights.last()
        },
        entries = resolutions,
        spanCount = if (resolutions.size < 8) 1 else 2,
        shape = ShapeDefaults.extraLarge,
        onValueChange = { onChange(settings.copy(height = it)) },
        title = stringResource(R.string.resolution),
        titleIcon = Icons.Outlined.AspectRatio,
        key = { it },
        itemContentText = { height ->
            when {
                height == 0 && sizes.isNotEmpty() -> stringResource(R.string.auto)
                sizes.isNotEmpty() -> "${sizes.first { it.second == height }.first} × $height"
                height == 0 -> stringResource(R.string.original)
                else -> "${height}p"
            }
        }
    )
    Column {
        VideoFpsSelector(
            fps = settings.fps,
            onChange = { onChange(settings.copy(fps = it)) }
        )
        AnimatedVideoControls(visible = hasAudio) {
            VideoSwitch(
                checked = settings.mute,
                enabled = settings.audioSupported,
                title = stringResource(R.string.mute_video),
                subtitle = stringResource(R.string.mute_video_sub),
                icon = Icons.Outlined.VolumeOff,
                onChange = { onChange(settings.copy(removeAudio = it)) }
            )
        }
        AnimatedVideoControls(
            visible = hasAudio && !settings.mute && container == VideoContainer.Mp4 &&
                    AudioFormat.Ogg in capabilities.audioFormats
        ) {
            DataSelector(
                value = settings.useOpus,
                entries = listOf(false, true),
                spanCount = 1,
                shape = ShapeDefaults.extraLarge,
                onValueChange = { onChange(settings.copy(useOpus = it)) },
                title = stringResource(R.string.video_audio_codec),
                titleIcon = Icons.Outlined.GraphicEq,
                itemContentText = { if (it) "Opus" else "AAC" }
            )
        }
        AnimatedVideoControls(visible = hasAudio && !settings.mute) {
            AudioBitrateSelector(
                bitrate = settings.audioBitrate,
                onChange = { onChange(settings.copy(audioBitrate = it)) }
            )
        }
    }
}

@Composable
private fun Mp4Mode.title(): String = when (this) {
    Mp4Mode.Standard -> stringResource(R.string.standard)
    Mp4Mode.FastStart -> "Fast Start"
    Mp4Mode.Fragmented -> stringResource(R.string.video_fragmented)
}