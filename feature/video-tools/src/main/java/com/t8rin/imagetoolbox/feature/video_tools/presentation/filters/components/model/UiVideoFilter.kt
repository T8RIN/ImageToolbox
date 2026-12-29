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
import androidx.compose.runtime.remember
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.presentation.model.FilterParameterEditor
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.DistortPerspectiveParamsItem
import com.t8rin.imagetoolbox.core.filters.presentation.widget.filterItem.ToneCurvesParamsItem
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.filters.data.model.StructuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.HeatmapParamsItem

internal abstract class UiVideoFilter<T : Filter.ParameterValue>(
    schema: Filter.Schema<T>,
    val parameters: StructuredParameters<T>,
    serializationKey: String,
    value: T
) : UiFilter<T>(
    schema = schema,
    serializationKey = serializationKey,
    value = value
), VideoFilter<T>, FilterParameterEditor {

    abstract val transformation: VideoFilter<T>

    abstract override fun recreate(value: Any?): UiVideoFilter<T>

    override fun copy(value: Any): UiVideoFilter<T> = recreate(value).also {
        it.isVisible = isVisible
    }

    @Composable
    override fun ParamsItem(
        onFilterChange: (Any) -> Unit,
        previewOnly: Boolean
    ) {
        when (val params = value) {
            is VideoFilter.MotionHeatmap.Value -> HeatmapParamsItem(
                params = params,
                onValueChange = onFilterChange,
                previewOnly = previewOnly
            )

            is VideoFilter.ToneCurves.Value -> ToneCurvesParamsItem(
                value = params,
                onFilterChange = onFilterChange,
                previewOnly = previewOnly
            )

            is VideoFilter.DistortPerspective.Value -> DistortPerspectiveParamsItem(
                value = params,
                filter = remember {
                    createUiFilter(Filter.DistortPerspective::class)
                },
                onFilterChange = onFilterChange,
                previewOnly = previewOnly
            )
        }
    }

    companion object {
        val groups by lazy {
            val grouped = GeneratedVideoFilterCatalog.registrations
                .groupBy({ it.group }) { it.create(null) }

            (UiFilter.groups + Cinema + Temporal)
                .filter(grouped::containsKey)
                .associateWith { group ->
                    grouped.getValue(group)
                        .map { it to getString(it.title) }
                        .sortedBy { it.second }
                        .map { it.first }
                }
        }
    }
}