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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.FilterPaletteParamItem
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import kotlin.math.roundToInt

@Composable
internal fun HeatmapParamsItem(
    params: VideoFilter.MotionHeatmap.Value,
    onValueChange: (VideoFilter.MotionHeatmap.Value) -> Unit,
    previewOnly: Boolean
) {
    Column(modifier = Modifier.padding(8.dp)) {
        EnhancedSliderItem(
            value = params.sensitivity,
            title = stringResource(R.string.video_motion_sensitivity),
            valueRange = 0f..100f,
            valueSuffix = "%",
            enabled = !previewOnly,
            behaveAsContainer = false,
            internalStateTransformation = Float::roundToInt,
            onValueChange = { onValueChange(params.copy(sensitivity = it.roundToInt())) }
        )
        EnhancedSliderItem(
            value = params.trailMs,
            title = stringResource(R.string.video_motion_trail),
            valueRange = 0f..3000f,
            valueSuffix = " ms",
            enabled = !previewOnly,
            behaveAsContainer = false,
            internalStateTransformation = Float::roundToInt,
            onValueChange = { onValueChange(params.copy(trailMs = it.roundToInt())) }
        )
        EnhancedSliderItem(
            value = params.opacity,
            title = stringResource(R.string.video_motion_opacity),
            valueRange = 0f..100f,
            valueSuffix = "%",
            enabled = !previewOnly,
            behaveAsContainer = false,
            internalStateTransformation = Float::roundToInt,
            onValueChange = { onValueChange(params.copy(opacity = it.roundToInt())) }
        )
        FilterPaletteParamItem(
            value = params.palette,
            previewOnly = previewOnly,
            onValueChange = { onValueChange(params.copy(palette = it)) }
        )
    }
}