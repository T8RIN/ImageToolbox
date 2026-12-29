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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.MorphologicalGradient.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class MorphologicalGradientFilter(
    override val value: Value
) : MorphologyTransformation(
    justSize = value.justSize,
    useCircleKernel = value.useCircleKernel,
    gradient = true
), VideoFilter.MorphologicalGradient {

    override fun createPasses(isThumbnail: Boolean) = buildList<VideoGpuImageFilter> {
        addPair(isThumbnail, pass(erode = true))
        addPair(isThumbnail, source = first())
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.morphological_gradient, R.string.filter_help_morphological_gradient)

        override val parameters = structuredParameters {
            Value::justSize.float(R.string.just_size, 25f, 1f..150f, roundTo = 0)
            Value::useCircleKernel.boolean(R.string.use_circle_kernel, true)
        }
    }
}