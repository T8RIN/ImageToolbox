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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.resize

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AspectRatio
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Padding
import com.t8rin.imagetoolbox.core.resources.icons.Percent
import com.t8rin.imagetoolbox.core.ui.widget.controls.ResizeImageField
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.image.AspectRatioSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoScale
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.AnimatedVideoControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoBackgroundControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoSwitch
import com.t8rin.imagetoolbox.feature.video_tools.presentation.resize.screenLogic.ResizeVideoToolComponent
import kotlin.math.roundToInt

@Composable
fun ResizeVideoToolContent(
    component: ResizeVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val padding = params.mode == VideoScale.Padding
            val [width, height] = params.outputSize(info)
            VideoSizePresets(
                width = if (padding) width else params.width,
                height = if (padding) height else params.height,
                onSelect = { size ->
                    component.updateParams(
                        params.copy(
                            width = size.width,
                            height = size.height,
                            keepRatio = false,
                            percent = 100,
                            mode = if (padding) VideoScale.Padding else VideoScale.Crop,
                            aspectRatio = DomainAspectRatio.Numeric(
                                widthProportion = size.width.toFloat(),
                                heightProportion = size.height.toFloat()
                            ),
                            lanczos = true
                        )
                    )
                }
            )
            Column {
                EnhancedButtonGroup(
                    items = listOf(
                        stringResource(R.string.fit),
                        stringResource(R.string.crop),
                        stringResource(R.string.stretch),
                        stringResource(R.string.padding)
                    ),
                    title = stringResource(R.string.resize_type),
                    selectedIndex = params.mode.ordinal,
                    onIndexChange = { index ->
                        val mode = VideoScale.entries[index]
                        val unlock = params.keepRatio &&
                                (mode == VideoScale.Crop || mode == VideoScale.Stretch)
                        component.updateParams(
                            if (unlock) {
                                params.copy(
                                    mode = mode,
                                    keepRatio = false,
                                    width = width,
                                    height = height,
                                    percent = 100
                                )
                            } else params.copy(mode = mode)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .container(ShapeDefaults.extraLarge)
                )
                AnimatedContent(
                    targetState = padding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) { showPadding ->
                    if (showPadding) {
                        PaddingControls(
                            params = params,
                            onChange = component::updateParams
                        )
                    } else {
                        SizeControls(
                            info = info,
                            params = params,
                            onChange = component::updateParams
                        )
                    }
                }
                AnimatedVideoControls(visible = padding || params.mode == VideoScale.Fit && !params.keepRatio) {
                    VideoBackgroundControls(
                        blurred = params.blurred,
                        radius = params.radius,
                        color = params.color,
                        onBlurredChange = { component.updateParams(params.copy(blurred = it)) },
                        onRadiusChange = { component.updateParams(params.copy(radius = it)) },
                        onColorChange = { component.updateParams(params.copy(color = it)) }
                    )
                }
            }
            val canResample = params.mode != VideoScale.Stretch
            VideoSwitch(
                title = stringResource(R.string.lanczos),
                subtitle = stringResource(R.string.lanczos_sub),
                checked = params.lanczos && canResample,
                icon = Icons.Outlined.AutoFixHigh,
                enabled = canResample,
                onChange = { component.updateParams(params.copy(lanczos = it)) }
            )
        }
    )
}

@Composable
private fun PaddingControls(
    params: VideoParams.Resize,
    onChange: (VideoParams.Resize) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AspectRatioSelector(
            modifier = Modifier.fillMaxWidth(),
            selectedAspectRatio = params.aspectRatio,
            excludedAspectRatios = setOf(DomainAspectRatio.Free),
            onAspectRatioChange = { aspect, _ -> onChange(params.copy(aspectRatio = aspect)) }
        )
        VideoIntSlider(
            title = stringResource(R.string.padding),
            icon = Icons.Outlined.Padding,
            value = params.padding,
            range = 0..90,
            suffix = "%",
            onChange = { onChange(params.copy(padding = it)) }
        )
    }
}

@Composable
private fun SizeControls(
    info: VideoInfo,
    params: VideoParams.Resize,
    onChange: (VideoParams.Resize) -> Unit
) {
    val [width, height] = params.outputSize(info)
    val showSize =
        params.keepRatio && (params.width > 0 || params.height > 0 || params.percent != 100)
    Column {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ResizeImageField(
                imageInfo = ImageInfo(
                    width = if (showSize) width else params.width,
                    height = if (showSize) height else params.height
                ),
                originalSize = IntegerSize(
                    width = info.width,
                    height = info.height
                ),
                onWidthChange = {
                    onChange(
                        params.copy(
                            width = it,
                            height = if (params.keepRatio) 0 else params.height,
                            percent = 100
                        )
                    )
                },
                onHeightChange = {
                    onChange(
                        params.copy(
                            height = it,
                            width = if (params.keepRatio) 0 else params.width,
                            percent = 100
                        )
                    )
                },
                shape = ShapeDefaults.top
            )
            VideoSwitch(
                title = stringResource(R.string.video_keep_ratio),
                subtitle = stringResource(R.string.video_keep_ratio_sub),
                checked = params.keepRatio,
                icon = Icons.Outlined.AspectRatio,
                shape = ShapeDefaults.bottom,
                onChange = {
                    onChange(
                        params.copy(
                            keepRatio = it,
                            mode = VideoScale.Fit,
                            width = width,
                            height = if (it) 0 else height,
                            percent = 100
                        )
                    )
                }
            )
        }
        AnimatedVideoControls(visible = params.keepRatio) {
            val percent = when {
                params.width > 0 -> 100f * params.width / info.width
                params.height > 0 -> 100f * params.height / info.height
                else -> params.percent.toFloat()
            }.roundToInt().coerceAtLeast(1)
            VideoIntSlider(
                value = percent,
                title = stringResource(R.string.scale),
                icon = Icons.Rounded.Percent,
                range = 1..maxOf(percent, 400),
                suffix = "%",
                onChange = {
                    onChange(
                        params.copy(
                            width = 0,
                            height = 0,
                            percent = it
                        )
                    )
                }
            )
        }
    }
}