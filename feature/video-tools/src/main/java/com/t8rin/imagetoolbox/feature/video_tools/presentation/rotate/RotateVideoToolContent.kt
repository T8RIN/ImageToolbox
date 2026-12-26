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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.rotate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.roundTo
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.Flip
import com.t8rin.imagetoolbox.core.resources.icons.FlipVertical
import com.t8rin.imagetoolbox.core.resources.icons.ScreenRotationAlt
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.rotate.screenLogic.RotateVideoToolComponent

@Composable
fun RotateVideoToolContent(
    component: RotateVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EnhancedSliderItem(
                    value = params.degrees,
                    title = stringResource(R.string.rotation),
                    icon = Icons.Rounded.ScreenRotationAlt,
                    valueRange = -180f..180f,
                    valueSuffix = "°",
                    internalStateTransformation = { it.roundTo(1) },
                    onValueChange = { component.updateParams(params.copy(degrees = it.roundTo(1))) },
                    shape = ShapeDefaults.top
                )
                VideoSwitch(
                    title = stringResource(R.string.auto_crop),
                    subtitle = stringResource(R.string.video_auto_crop_sub),
                    checked = params.autoCrop,
                    icon = Icons.Rounded.CropSmall,
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(autoCrop = it)) }
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VideoSwitch(
                    title = stringResource(R.string.video_flip_h),
                    subtitle = stringResource(R.string.video_flip_h_sub),
                    checked = params.flipHorizontal,
                    icon = Icons.Outlined.Flip,
                    shape = ShapeDefaults.top,
                    onChange = { component.updateParams(params.copy(flipHorizontal = it)) }
                )
                VideoSwitch(
                    title = stringResource(R.string.video_flip_v),
                    subtitle = stringResource(R.string.video_flip_v_sub),
                    checked = params.flipVertical,
                    icon = Icons.Outlined.FlipVertical,
                    shape = ShapeDefaults.bottom,
                    onChange = { component.updateParams(params.copy(flipVertical = it)) }
                )
            }
        }
    )
}