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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.adjust

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BrightnessHigh
import com.t8rin.imagetoolbox.core.resources.icons.Contrast
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Tonality
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.video_tools.presentation.adjust.screenLogic.AdjustVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider

@Composable
fun AdjustVideoToolContent(
    component: AdjustVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VideoIntSlider(
                    title = stringResource(R.string.brightness),
                    icon = Icons.Outlined.BrightnessHigh,
                    value = params.brightness,
                    range = -100..100,
                    suffix = "%",
                    shape = ShapeDefaults.top,
                    onChange = { component.updateParams(params.copy(brightness = it)) }
                )
                VideoIntSlider(
                    title = stringResource(R.string.contrast),
                    icon = Icons.Rounded.Contrast,
                    value = params.contrast,
                    range = -100..100,
                    suffix = "%",
                    shape = ShapeDefaults.center,
                    onChange = { component.updateParams(params.copy(contrast = it)) }
                )
                VideoIntSlider(
                    title = stringResource(R.string.saturation),
                    icon = Icons.Outlined.Tonality,
                    value = params.saturation,
                    range = -100..100,
                    suffix = "%",
                    shape = ShapeDefaults.center,
                    onChange = { component.updateParams(params.copy(saturation = it)) }
                )
                VideoIntSlider(
                    title = stringResource(R.string.hue),
                    icon = Icons.Outlined.Palette,
                    value = params.hue,
                    range = -180..180,
                    suffix = "°",
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(hue = it)) }
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VideoIntSlider(
                    title = stringResource(R.string.color_red),
                    value = params.red,
                    range = -100..100,
                    suffix = "%",
                    shape = ShapeDefaults.top,
                    onChange = { component.updateParams(params.copy(red = it)) }
                )
                VideoIntSlider(
                    title = stringResource(R.string.color_green),
                    value = params.green,
                    range = -100..100,
                    suffix = "%",
                    shape = ShapeDefaults.center,
                    onChange = { component.updateParams(params.copy(green = it)) }
                )
                VideoIntSlider(
                    title = stringResource(R.string.color_blue),
                    value = params.blue,
                    range = -100..100,
                    suffix = "%",
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(blue = it)) }
                )
            }
        }
    )
}