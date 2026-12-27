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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.framing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.utils.trimTrailingZero
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AspectRatio
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.ui.utils.helper.toHex
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.StylePresetSelector
import com.t8rin.imagetoolbox.core.ui.widget.image.AspectRatioSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.palette_selection.GradientBackgroundPreset
import com.t8rin.imagetoolbox.core.ui.widget.palette_selection.GradientBackgroundSelector
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.model.VideoFrameStyle
import com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.model.toStyle
import com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.screenLogic.FramingVideoToolComponent

@Composable
fun FramingVideoToolContent(
    component: FramingVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            StylePresetSelector(
                currentStyle = component.params.toStyle(),
                styles = component.styles,
                listStateKey = "VIDEO_FRAMING_STYLES",
                summary = { it.summary() },
                onApply = component::applyStyle,
                onSave = component::saveStyle,
                onDelete = component::deleteStyle
            )
            FrameBackground(component)
            FrameLayout(component)
        }
    )
}

@Composable
private fun FrameBackground(component: FramingVideoToolComponent) {
    val params = component.params
    val colors = remember(params.colors) { params.colors.map(::Color) }
    val preset = remember(colors) {
        GradientBackgroundPreset.entries.firstOrNull {
            colors.size == 2 && it.startColor == colors.first() && it.endColor == colors.last()
        } ?: GradientBackgroundPreset.Custom
    }

    fun updateColors(value: List<Int>) = component.updateParams(params.copy(colors = value))
    fun updateStartColor(color: Color) = updateColors(listOf(color.toArgb()) + params.colors.drop(1))

    Column(
        modifier = Modifier.container(
            shape = ShapeDefaults.large,
            resultPadding = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TitleItem(
            text = stringResource(R.string.screenshot_framing_background),
            icon = Icons.Rounded.Palette,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        ProvideContainerDefaults(color = MaterialTheme.colorScheme.surface) {
            PreferenceRowSwitch(
                title = stringResource(R.string.gradient),
                subtitle = stringResource(R.string.screenshot_framing_gradient_sub),
                checked = params.gradient,
                startIcon = null,
                shape = ShapeDefaults.top,
                onClick = { component.updateParams(params.copy(gradient = it)) }
            )
            AnimatedVisibility(
                modifier = Modifier.fillMaxWidth(),
                visible = params.gradient
            ) {
                GradientBackgroundSelector(
                    preset = preset,
                    colors = colors,
                    onPresetChange = { value ->
                        updateColors(listOf(value.startColor.toArgb(), value.endColor.toArgb()))
                    },
                    onPaletteChange = { palette ->
                        updateColors(palette.colors.map { it.colorInt })
                    },
                    onStartColorChange = ::updateStartColor,
                    onEndColorChange = { updateColors(params.colors.dropLast(1) + it.toArgb()) },
                    lastShape = ShapeDefaults.bottom
                )
            }
            AnimatedVisibility(
                modifier = Modifier.fillMaxWidth(),
                visible = !params.gradient
            ) {
                ColorRowSelector(
                    value = colors.first(),
                    onValueChange = ::updateStartColor,
                    title = stringResource(R.string.screenshot_framing_background),
                    allowAlpha = false,
                    modifier = Modifier.container(shape = ShapeDefaults.bottom)
                )
            }
        }
    }
}

@Composable
private fun FrameLayout(component: FramingVideoToolComponent) {
    val params = component.params

    Column(
        modifier = Modifier.container(
            shape = ShapeDefaults.large,
            resultPadding = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TitleItem(
            text = stringResource(R.string.screenshot_framing_layout),
            icon = Icons.Outlined.AspectRatio,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        ProvideContainerDefaults(color = MaterialTheme.colorScheme.surface) {
            AspectRatioSelector(
                selectedAspectRatio = params.aspectRatio,
                onAspectRatioChange = { aspectRatio, _ ->
                    component.updateParams(params.copy(aspectRatio = aspectRatio))
                },
                unselectedCardColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentPadding = PaddingValues(8.dp),
                excludedAspectRatios = remember { setOf(DomainAspectRatio.Original) },
                shape = ShapeDefaults.top
            )
            VideoIntSlider(
                value = params.padding,
                title = stringResource(R.string.padding),
                range = 0..40,
                suffix = "%",
                onChange = { component.updateParams(params.copy(padding = it)) },
                shape = ShapeDefaults.center
            )
            VideoIntSlider(
                value = params.cornerRadius,
                title = stringResource(R.string.screenshot_framing_corners),
                range = 0..20,
                suffix = "%",
                onChange = { component.updateParams(params.copy(cornerRadius = it)) },
                shape = ShapeDefaults.center
            )
            PreferenceRowSwitch(
                title = stringResource(R.string.screenshot_framing_shadow),
                subtitle = stringResource(R.string.screenshot_framing_shadow_sub),
                checked = params.showShadow,
                startIcon = null,
                shape = if (params.showShadow) ShapeDefaults.center else ShapeDefaults.bottom,
                onClick = { component.updateParams(params.copy(showShadow = it)) }
            )
            AnimatedVisibility(
                modifier = Modifier.fillMaxWidth(),
                visible = params.showShadow
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VideoIntSlider(
                        value = params.shadowBlur,
                        title = stringResource(R.string.blur_radius),
                        range = 1..12,
                        suffix = "%",
                        onChange = { component.updateParams(params.copy(shadowBlur = it)) },
                        shape = ShapeDefaults.center
                    )
                    VideoIntSlider(
                        value = params.shadowOpacity,
                        title = stringResource(R.string.screenshot_framing_shadow_opacity),
                        range = 0..100,
                        suffix = "%",
                        onChange = { component.updateParams(params.copy(shadowOpacity = it)) },
                        shape = ShapeDefaults.bottom
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoFrameStyle.summary(): String {
    val ratio = if (width == DomainAspectRatio.Free.widthProportion) {
        stringResource(R.string.free)
    } else {
        "${width.toString().trimTrailingZero()}:${height.toString().trimTrailingZero()}"
    }
    return listOfNotNull(
        ratio,
        if (gradient) stringResource(R.string.gradient) else Color(colors.first()).toHex(),
        "${stringResource(R.string.padding)} $padding%",
        "${stringResource(R.string.corners)} $cornerRadius%",
        "${stringResource(R.string.screenshot_framing_shadow)} $shadowOpacity%".takeIf { showShadow }
    ).joinToString(" / ")
}