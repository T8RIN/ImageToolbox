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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.filters.presentation.model.parameterInfo
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.FilterPaletteParamItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.MotionHeatmap.Value
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy

@Composable
internal fun HeatmapParamsItem(
    filter: VideoFilter.MotionHeatmap,
    onValueChange: (Value) -> Unit,
    previewOnly: Boolean
) {
    val params = filter.value
    Column(modifier = Modifier.padding(8.dp)) {
        VideoFilterParamSlider(
            value = params.sensitivity,
            info = filter.parameterInfo(Value::sensitivity),
            previewOnly = previewOnly,
            onValueChange = { onValueChange(params.copy(sensitivity = it)) }
        )
        VideoFilterParamSlider(
            value = params.trailMs,
            info = filter.parameterInfo(Value::trailMs),
            valueSuffix = " ms",
            previewOnly = previewOnly,
            onValueChange = { onValueChange(params.copy(trailMs = it)) }
        )
        VideoFilterParamSlider(
            value = params.opacity,
            info = filter.parameterInfo(Value::opacity),
            previewOnly = previewOnly,
            onValueChange = { onValueChange(params.copy(opacity = it)) }
        )
        FilterPaletteParamItem(
            value = params.palette,
            previewOnly = previewOnly,
            onValueChange = { onValueChange(params.copy(palette = it)) }
        )
    }
}