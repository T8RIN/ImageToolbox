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

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.graphics.Bitmap
import com.t8rin.imagetoolbox.core.domain.model.ifVisible
import com.t8rin.imagetoolbox.core.domain.transformation.EmptyTransformation
import com.t8rin.imagetoolbox.core.domain.transformation.Transformation
import com.t8rin.imagetoolbox.core.filters.domain.FilterProvider
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import javax.inject.Inject

internal class AndroidVideoFilterProvider @Inject constructor(
    private val filterProvider: FilterProvider<Bitmap>
) : VideoFilterProvider<Bitmap> {

    override fun filterToTransformation(
        filter: Filter<*>
    ): Transformation<Bitmap> = filter.ifVisible {
        when (filter) {
            is VideoFilter.CubeLut -> filterProvider.filterToTransformation(
                object : Filter.CubeLut {
                    override val value = filter.value
                }
            )

            is VideoFilter.LUT512x512 -> filterProvider.filterToTransformation(
                object : Filter.LUT512x512 {
                    override val value = filter.value
                }
            )

            is VideoFilter<*> -> VideoFilterThumbnail(filter)
            else -> filterProvider.filterToTransformation(filter)
        }
    } ?: EmptyTransformation()
}