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
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.label
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.GaussianBlur.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class GaussianBlurFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.GaussianBlur {

    override val multiPass get() = true

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = blurShader()

    override fun VideoGpuImageFilter.configure() {
        bindBlurKernel(
            radius = value.radius.toInt().toFloat(),
            sigma = value.sigma
        )
        bindEdgeMode(value.edgeMode)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.gaussian_blur, R.string.filter_help_gaussian_blur)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 25f, 0f..100f, roundTo = 0)
            Value::sigma.float(R.string.sigma, 10f, 1f..100f)
            Value::edgeMode.enum(
                R.string.edge_mode,
                label = { it.label }) { BlurEdgeMode.Reflect101 }
        }
    }
}