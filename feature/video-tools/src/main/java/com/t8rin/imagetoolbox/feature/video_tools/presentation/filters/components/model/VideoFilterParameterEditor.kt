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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model

import androidx.compose.runtime.Composable
import com.t8rin.imagetoolbox.core.filters.presentation.model.FilterParameterEditor
import com.t8rin.imagetoolbox.core.filters.presentation.model.parameterInfo
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.DistortPerspectiveParamsItem
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.ToneCurvesParamsItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.DistortPerspective.Value
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.HeatmapParamsItem

internal interface VideoFilterParameterEditor : FilterParameterEditor {

    @Composable
    override fun ParamsItem(
        onFilterChange: (Any) -> Unit,
        previewOnly: Boolean
    ) {
        when (this) {
            is VideoFilter.MotionHeatmap -> HeatmapParamsItem(
                filter = this,
                onValueChange = onFilterChange,
                previewOnly = previewOnly
            )

            is VideoFilter.ToneCurves -> ToneCurvesParamsItem(
                value = value,
                onFilterChange = onFilterChange,
                previewOnly = previewOnly
            )

            is VideoFilter.DistortPerspective -> DistortPerspectiveParamsItem(
                value = value,
                topLeft = parameterInfo(Value::topLeft),
                topRight = parameterInfo(Value::topRight),
                bottomLeft = parameterInfo(Value::bottomLeft),
                bottomRight = parameterInfo(Value::bottomRight),
                clip = parameterInfo(Value::clip),
                onFilterChange = onFilterChange,
                previewOnly = previewOnly
            )
        }
    }
}