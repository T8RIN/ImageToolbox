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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.watermark

import androidx.compose.runtime.Composable
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolContent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.VideoFadeControls
import com.t8rin.imagetoolbox.feature.video_tools.presentation.watermark.screenLogic.WatermarkVideoToolComponent
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.WatermarkDataSelector
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.WatermarkParamsSelectionGroup
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.WatermarkingTypeSelector

@Composable
fun WatermarkVideoToolContent(
    component: WatermarkVideoToolComponent
) {
    BaseVideoToolContent(
        component = component,
        controls = { info, _ ->
            val params = component.params
            val onChange = { value: WatermarkParams ->
                component.updateParams(params.copy(params = value))
            }
            WatermarkingTypeSelector(
                value = params.params,
                onValueChange = onChange
            )
            WatermarkDataSelector(
                value = params.params,
                onValueChange = onChange
            )
            WatermarkParamsSelectionGroup(
                value = params.params,
                onValueChange = onChange,
                isOverlay = true
            )
            val [start, end] = params.range.resolve(info)
            VideoFadeControls(
                value = params.fade,
                durationMs = end - start,
                onChange = { component.updateParams(params.copy(fade = it)) }
            )
        }
    )
}