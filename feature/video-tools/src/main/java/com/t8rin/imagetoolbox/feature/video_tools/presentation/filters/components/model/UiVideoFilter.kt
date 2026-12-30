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

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.sortedByTitle
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MotionPhotosAuto
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter

internal abstract class UiVideoFilter<T : Filter.ParameterValue>(
    schema: Filter.Schema<T>,
    serializationKey: String,
    value: T
) : UiFilter<T>(
    schema = schema,
    serializationKey = serializationKey,
    value = value
), VideoFilter<T> {

    abstract override fun recreate(value: Any?): UiVideoFilter<T>

    override fun copy(value: Any): UiVideoFilter<T> = super.copy(value) as UiVideoFilter<T>

    override fun newInstance(): UiVideoFilter<T> = super.newInstance() as UiVideoFilter<T>

    data object Cinema : Group.Custom(
        icon = Icons.Rounded.Movie,
        title = R.string.video_filter_cinema,
        group = FilterGroups.CINEMA
    )

    data object Temporal : Group.Custom(
        icon = Icons.Rounded.MotionPhotosAuto,
        title = R.string.video_filter_temporal,
        group = FilterGroups.TEMPORAL
    )

    companion object {
        val groups by lazy {
            (UiFilter.groups + Cinema + Temporal)
                .associateWith { group ->
                    GeneratedVideoFilterCatalog.filters(requireNotNull(group.group)).sortedByTitle()
                }
                .filterValues { it.isNotEmpty() }
        }
    }
}