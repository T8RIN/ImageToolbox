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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.visualizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BackgroundColor
import com.t8rin.imagetoolbox.core.resources.icons.BarChart
import com.t8rin.imagetoolbox.core.resources.icons.BlurLinear
import com.t8rin.imagetoolbox.core.resources.icons.Flare
import com.t8rin.imagetoolbox.core.resources.icons.FormatPaintVariant
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.LineWeight
import com.t8rin.imagetoolbox.core.resources.icons.Waves
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Visualizer.Mode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Visualizer.Style
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.AudioAnalysisDialog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoCanvasSize
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoFpsSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.visualizer.screenLogic.VisualizerVideoToolComponent

@Composable
fun VisualizerVideoToolContent(
    component: VisualizerVideoToolComponent
) {
    if (component.params.analysis == null) {
        AudioAnalysisDialog(
            component = component,
            track = 0,
            visualize = true,
            onReady = { component.updateParams(component.params.copy(analysis = it)) }
        )
    }
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val waveform = params.mode == Mode.Waveform
            val classic = params.style == Style.Classic
            DataSelector(
                value = params.mode,
                entries = Mode.entries,
                spanCount = 1,
                shape = ShapeDefaults.extraLarge,
                title = stringResource(R.string.mode),
                titleIcon = Icons.Outlined.GraphicEq,
                onValueChange = { component.updateParams(params.copy(mode = it)) },
                itemContentText = {
                    stringResource(
                        when (it) {
                            Mode.Spectrum -> R.string.texture_spectrum
                            Mode.Waveform -> R.string.waveform
                            Mode.Circle -> R.string.video_radial_spectrum
                        }
                    )
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DataSelector(
                    value = params.style,
                    entries = Style.entries,
                    spanCount = 1,
                    shape = if (classic) ShapeDefaults.extraLarge else ShapeDefaults.top,
                    title = stringResource(R.string.appearance),
                    titleIcon = Icons.Outlined.FormatPaintVariant,
                    onValueChange = { component.updateParams(params.copy(style = it)) },
                    itemContentText = {
                        stringResource(
                            when (it) {
                                Style.Aurora -> R.string.texture_aurora
                                Style.Neon -> R.string.neon
                                Style.Classic -> R.string.classic
                            }
                        )
                    }
                )
                AnimatedVideoControls(
                    visible = !classic,
                    spacing = 0.dp
                ) {
                    VideoIntSlider(
                        value = params.glow,
                        title = stringResource(R.string.glow),
                        icon = Icons.Outlined.Flare,
                        suffix = "%",
                        range = 0..100,
                        shape = ShapeDefaults.bottom,
                        onChange = { component.updateParams(params.copy(glow = it)) }
                    )
                }
            }
            Column {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VideoIntSlider(
                        value = params.amplitude,
                        title = stringResource(R.string.amplitude),
                        icon = Icons.Rounded.Waves,
                        suffix = "%",
                        range = 1..300,
                        shape = ShapeDefaults.top,
                        onChange = { component.updateParams(params.copy(amplitude = it)) }
                    )
                    VideoIntSlider(
                        value = params.thickness,
                        title = stringResource(R.string.line_width),
                        icon = Icons.Rounded.LineWeight,
                        suffix = "%",
                        range = 10..100,
                        shape = if (waveform) ShapeDefaults.bottom else ShapeDefaults.center,
                        onChange = { component.updateParams(params.copy(thickness = it)) }
                    )
                }
                AnimatedVideoControls(
                    visible = !waveform,
                    spacing = 4.dp
                ) {
                    VideoIntSlider(
                        value = params.bands,
                        title = stringResource(R.string.video_spectrum_bands),
                        icon = Icons.Rounded.BarChart,
                        range = 8..64,
                        shape = ShapeDefaults.center,
                        onChange = { component.updateParams(params.copy(bands = it)) }
                    )
                    VideoIntSlider(
                        value = params.smoothing,
                        title = stringResource(R.string.smoothing),
                        icon = Icons.Outlined.BlurLinear,
                        suffix = "%",
                        range = 0..100,
                        shape = ShapeDefaults.bottom,
                        onChange = { component.updateParams(params.copy(smoothing = it)) }
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ColorRowSelector(
                    value = Color(params.color),
                    onValueChange = { component.updateParams(params.copy(color = it.toArgb())) },
                    title = stringResource(if (classic) R.string.color else R.string.first_color),
                    allowAlpha = false,
                    modifier = Modifier.container(shape = ShapeDefaults.top)
                )
                AnimatedVideoControls(
                    visible = !classic,
                    spacing = 0.dp
                ) {
                    ColorRowSelector(
                        value = Color(params.secondColor),
                        onValueChange = { component.updateParams(params.copy(secondColor = it.toArgb())) },
                        title = stringResource(R.string.second_color),
                        icon = Icons.Outlined.Gradient,
                        allowAlpha = false,
                        modifier = Modifier.container(shape = ShapeDefaults.center)
                    )
                }
                ColorRowSelector(
                    value = Color(params.background),
                    onValueChange = { component.updateParams(params.copy(background = it.toArgb())) },
                    title = stringResource(R.string.background_color),
                    icon = Icons.Outlined.BackgroundColor,
                    allowAlpha = false,
                    modifier = Modifier.container(shape = ShapeDefaults.bottom)
                )
            }
            VideoCanvasSize(
                info = info,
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
            VideoFpsSelector(
                fps = params.fps,
                isLimit = false,
                onChange = { component.updateParams(params.copy(fps = it)) }
            )
        }
    )
}