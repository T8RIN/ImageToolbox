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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.speed

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.roundTo
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Flag
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.Speed
import com.t8rin.imagetoolbox.core.resources.icons.Start
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.speed.screenLogic.SpeedVideoToolComponent

@Composable
fun SpeedVideoToolContent(
    component: SpeedVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            Column {
                val single = component.uris.size == 1
                if (single) {
                    EnhancedButtonGroup(
                        items = listOf(
                            stringResource(R.string.video_constant_speed),
                            stringResource(R.string.video_variable_speed)
                        ),
                        selectedIndex = if (params.variable) 1 else 0,
                        onIndexChange = { component.updateParams(params.copy(variable = it == 1)) },
                        isScrollable = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .container(ShapeDefaults.top)
                    )
                }
                AnimatedContent(
                    targetState = params.variable,
                    modifier = Modifier.fillMaxWidth()
                ) { variable ->
                    if (variable) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SpeedSlider(
                                value = params.startSpeed,
                                title = stringResource(R.string.video_start_speed),
                                icon = Icons.Rounded.Start,
                                shape = ShapeDefaults.center,
                                onValueChange = { component.updateParams(params.copy(startSpeed = it)) }
                            )
                            SpeedSlider(
                                value = params.endSpeed,
                                title = stringResource(R.string.video_end_speed),
                                icon = Icons.Outlined.Flag,
                                shape = ShapeDefaults.bottom,
                                onValueChange = { component.updateParams(params.copy(endSpeed = it)) }
                            )
                        }
                    } else {
                        SpeedSlider(
                            value = params.speed,
                            title = stringResource(R.string.speed),
                            icon = Icons.Outlined.Speed,
                            shape = if (single) ShapeDefaults.bottom else ShapeDefaults.extraLarge,
                            onValueChange = { component.updateParams(params.copy(speed = it)) }
                        )
                    }
                }
                AnimatedVideoControls(visible = component.audioTrackCount > 0) {
                    VideoSwitch(
                        title = stringResource(R.string.video_pitch),
                        subtitle = stringResource(R.string.video_pitch_sub),
                        checked = params.keepPitch,
                        icon = Icons.Outlined.GraphicEq,
                        onChange = { component.updateParams(params.copy(keepPitch = it)) }
                    )
                }
            }
        }
    )
}

@Composable
private fun SpeedSlider(
    value: Float,
    title: String,
    icon: ImageVector,
    shape: Shape,
    onValueChange: (Float) -> Unit
) {
    EnhancedSliderItem(
        value = value,
        title = title,
        icon = icon,
        valueRange = 0.1f..8f,
        valueSuffix = "×",
        internalStateTransformation = { it.roundTo(2) },
        onValueChange = { onValueChange(it.roundTo(2)) },
        shape = shape
    )
}