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

import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterValues
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlin.math.roundToInt
import kotlin.reflect.KClass

internal class VideoFilterUi(
    val group: UiFilter.Group,
    val editor: (VideoFilter) -> UiFilter<*>? = { null },
    val update: (VideoFilter, Any) -> VideoFilter = { layer, value ->
        layer.copy(parameters = value as Filter.ParameterValue)
    }
)

internal fun lookupEditor(layer: VideoFilter): UiFilter<*> = createUiFilter(
    type = Filter.LUT512x512::class,
    value = FilterValues.lut512x512(
        intensity = layer.amount / 100f,
        image = ImageModel(layer.lut?.path ?: R.drawable.lookup)
    )
)

internal fun updateLookup(
    layer: VideoFilter,
    value: Any
): VideoFilter {
    val lookup = value as Filter.LUT512x512.Value
    val path = lookup.image.data as? String
    return layer.copy(
        amount = (lookup.intensity * 100).roundToInt(),
        lut = if (path == layer.lut?.path) layer.lut else path?.let { VideoParams.Filters.Lut(it) }
    )
}

internal inline fun <reified T : Filter.ParameterValue> numberFilter(
    group: UiFilter.Group,
    type: KClass<out Filter<T>>,
    scale: Int = 100,
    offset: Int = 0,
    crossinline create: (Float) -> T,
    crossinline read: (T) -> Float
): VideoFilterUi = VideoFilterUi(
    group = group,
    editor = { layer ->
        createUiFilter(
            type = type,
            value = create((layer.amount + offset) / scale.toFloat())
        )
    },
    update = { layer, value ->
        layer.copy(amount = (read(value as T) * scale).roundToInt() - offset)
    }
)