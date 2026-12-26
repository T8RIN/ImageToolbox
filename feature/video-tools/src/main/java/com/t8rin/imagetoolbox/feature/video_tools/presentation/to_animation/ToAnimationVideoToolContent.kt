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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.to_animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Stream
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AnimationFormat
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.FrameWidth
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoIntSlider
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.controls.VideoRepeats
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.encoding.VideoFpsSelector
import com.t8rin.imagetoolbox.feature.video_tools.presentation.to_animation.screenLogic.ToAnimationVideoToolComponent
import kotlin.math.roundToInt

@Composable
fun ToAnimationVideoToolContent(
    component: ToAnimationVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { _, _ ->
            val params = component.params
            EnhancedButtonGroup(
                entries = AnimationFormat.entries,
                value = params.format,
                title = stringResource(R.string.image_format),
                onValueChange = { component.updateParams(params.copy(format = it)) },
                itemContent = { Text(if (it == AnimationFormat.Webp) "WebP" else it.name.uppercase()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .container(ShapeDefaults.extraLarge)
            )
            FrameWidth(
                width = params.width,
                allowOriginal = true,
                onChange = { component.updateParams(params.copy(width = it)) }
            )
            AnimatedContent(
                targetState = params.format == AnimationFormat.Apng,
                modifier = Modifier.fillMaxWidth()
            ) { isApng ->
                if (isApng) {
                    VideoIntSlider(
                        value = (params.quality * 9f / 100).roundToInt(),
                        title = stringResource(R.string.effort),
                        icon = Icons.Rounded.Stream,
                        range = 0..9,
                        steps = 8,
                        onChange = {
                            component.updateParams(params.copy(quality = (it * 100f / 9).roundToInt()))
                        }
                    )
                } else {
                    QualitySelector(
                        imageFormat = ImageFormat.Jpeg,
                        quality = Quality.Base(params.quality),
                        onQualityChange = { component.updateParams(params.copy(quality = it.qualityValue)) },
                        autoCoerce = false
                    )
                }
            }
            VideoRepeats(
                repeats = params.repeats,
                allowInfinite = true,
                onChange = { component.updateParams(params.copy(repeats = it)) }
            )
            VideoFpsSelector(
                fps = params.fps,
                isLimit = false,
                onChange = { component.updateParams(params.copy(fps = it)) }
            )
        }
    )
}