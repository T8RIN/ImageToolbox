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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.BilateralBlur.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class BilateralBlurFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.BilateralBlur {

    override val multiPass get() = true

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = blurShader(
        declarations = "uniform float rangeScale;",
        kernel = """
            float spatial = 1.0;
            float ratio = decay;
            for (int i = 1; i <= 50; i++) {
                if (float(i) > radius) break;
                spatial *= ratio;
                ratio *= decay * decay;
                vec2 offset = stepSize * float(i);
                vec3 a = sampleAt(uv + offset);
                vec3 b = sampleAt(uv - offset);
                vec3 da = a - src.rgb;
                vec3 db = b - src.rgb;
                vec2 weights = spatial * exp(rangeScale * vec2(dot(da, da), dot(db, db)));
                sum += weights.x * a + weights.y * b;
                total += weights.x + weights.y;
            }
            vec3 color = sum / total;
        """
    )

    override fun VideoGpuImageFilter.configure() {
        bindBlurKernel(
            radius = value.radius.toFloat(),
            sigma = value.spatialSigma
        )
        set(
            name = "rangeScale",
            value = -0.5f * 255f * 255f / (value.rangeSigma * value.rangeSigma)
        )
        bindEdgeMode(value.edgeMode)
    }

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.bilaterial_blur, R.string.filter_help_bilaterial_blur)

        override val parameters = structuredParameters {
            Value::radius.int(R.string.radius, 12, 1..50)
            Value::spatialSigma.float(R.string.sigma, 10f, 1f..100f, 1)
            Value::rangeSigma.float(R.string.spatial_sigma, 3f, 1f..100f, 1)
            Value::edgeMode.enum(
                R.string.edge_mode,
                label = { it.label }) { BlurEdgeMode.Reflect101 }
        }
    }
}