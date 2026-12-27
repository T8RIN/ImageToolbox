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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.stabilizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.Timer
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.stabilizer.screenLogic.StabilizerVideoToolComponent

@Composable
fun StabilizerVideoToolContent(
    component: StabilizerVideoToolComponent
) {
    val params = component.params
    BaseVideoToolContent(
        component = component,
        analysis = component,
        controls = { _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VideoIntSlider(
                    value = params.strength,
                    title = stringResource(R.string.strength),
                    range = 0..100,
                    icon = Icons.Outlined.AutoFixHigh,
                    suffix = "%",
                    shape = ShapeDefaults.top,
                    onChange = { component.updateParams(params.copy(strength = it)) }
                )
                VideoIntSlider(
                    value = params.smoothingMs,
                    title = stringResource(R.string.video_camera_smoothing),
                    range = 100..2000,
                    icon = Icons.Outlined.Timer,
                    suffix = " ms",
                    shape = ShapeDefaults.center,
                    onChange = { component.updateParams(params.copy(smoothingMs = it)) }
                )
                VideoSwitch(
                    title = stringResource(R.string.auto_crop),
                    subtitle = stringResource(R.string.video_stabilizer_crop_sub),
                    checked = params.autoCrop,
                    icon = Icons.Rounded.CropSmall,
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(autoCrop = it)) }
                )
            }
        }
    )
}