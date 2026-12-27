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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Flag
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.core.resources.icons.SplitAlt
import com.t8rin.imagetoolbox.core.resources.icons.Start
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import kotlin.math.roundToInt

@Composable
internal fun ColumnScope.AudioTrackSelector(
    tracks: List<String>,
    value: Int,
    onChange: (Int) -> Unit
) {
    AnimatedVisibility(
        visible = tracks.size > 1,
        modifier = Modifier.fillMaxWidth()
    ) {
        DataSelector(
            value = value,
            modifier = Modifier.padding(bottom = 8.dp),
            entries = tracks.indices.toList(),
            spanCount = if (tracks.size < 8) 1 else 2,
            shape = ShapeDefaults.extraLarge,
            onValueChange = onChange,
            title = stringResource(R.string.video_audio_track),
            titleIcon = Icons.Outlined.GraphicEq,
            itemContentText = { "${it + 1} · ${tracks[it]}" }
        )
    }
}

@Composable
internal fun AudioChannelsSelector(
    value: Int,
    onChange: (Int) -> Unit
) {
    DataSelector(
        value = value,
        entries = listOf(0, 1, 2),
        spanCount = 1,
        shape = ShapeDefaults.extraLarge,
        onValueChange = onChange,
        title = stringResource(R.string.video_audio_channels),
        titleIcon = Icons.Outlined.SplitAlt,
        itemContentText = {
            stringResource(
                when (it) {
                    1 -> R.string.video_mono
                    2 -> R.string.video_stereo
                    else -> R.string.original
                }
            )
        }
    )
}

@Composable
internal fun VideoFadeControls(
    value: VideoFade,
    durationMs: Long,
    onChange: (VideoFade) -> Unit
) {
    val range = 0..durationMs.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
    val total = value.inMs.toLong() + value.outMs
    val fade = if (total > range.last) {
        val start = (value.inMs.toLong() * range.last / total).toInt()
        VideoFade(
            inMs = start,
            outMs = range.last - start
        )
    } else value
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        VideoIntSlider(
            title = stringResource(R.string.video_fade_in),
            icon = Icons.Rounded.Start,
            value = fade.inMs,
            range = range,
            suffix = " ms",
            shape = ShapeDefaults.top,
            onChange = {
                onChange(
                    VideoFade(
                        inMs = it,
                        outMs = minOf(fade.outMs, range.last - it)
                    )
                )
            }
        )
        VideoIntSlider(
            title = stringResource(R.string.video_fade_out),
            icon = Icons.Outlined.Flag,
            value = fade.outMs,
            range = range,
            suffix = " ms",
            shape = ShapeDefaults.bottom,
            onChange = {
                onChange(
                    VideoFade(
                        inMs = minOf(fade.inMs, range.last - it),
                        outMs = it
                    )
                )
            }
        )
    }
}

@Composable
internal fun VolumeAndPitchControls(
    volume: Float,
    pitch: Int,
    original: Boolean = false,
    onChange: (Float, Int) -> Unit
) {
    val showPitch = !original || volume > 0
    Column {
        VolumeSelector(
            value = volume,
            shape = if (showPitch) ShapeDefaults.top else ShapeDefaults.extraLarge,
            original = original,
            onChange = { onChange(it, pitch) }
        )
        AnimatedVideoControls(
            visible = showPitch,
            spacing = 4.dp
        ) {
            VideoIntSlider(
                title = stringResource(
                    if (original) R.string.video_original_semitones else R.string.video_semitones
                ),
                icon = Icons.Rounded.Tune,
                value = pitch,
                range = -12..12,
                steps = 23,
                shape = ShapeDefaults.bottom,
                zeroText = stringResource(R.string.original),
                onChange = { onChange(volume, it) }
            )
        }
    }
}

@Composable
internal fun VolumeSelector(
    value: Float,
    shape: Shape,
    original: Boolean = false,
    onChange: (Float) -> Unit
) {
    VideoIntSlider(
        title = stringResource(if (original) R.string.video_original_volume else R.string.video_volume),
        icon = if (original) Icons.Outlined.Movie else Icons.Outlined.GraphicEq,
        value = (value * 100).roundToInt(),
        range = 0..300,
        suffix = "%",
        shape = shape,
        onChange = { onChange(it / 100f) }
    )
}