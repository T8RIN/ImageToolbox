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
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SquareToCircle.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class SquareToCircleFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec3 sampleFrame(vec2 p) {
            vec2 coverage = clamp(min(p, 1.0 - p) / pixel + 0.5, 0.0, 1.0);
            return sampleScreen(p) * coverage.x * coverage.y;
        }
    """,
    shader = """
        vec2 center = 0.5 + pixel * 0.5;
        vec2 p = (screenUV - center) * (100.0 / zoom);
        float axis = max(abs(p.x), abs(p.y));
        float ratio = axis > 0.0 ? length(p) / axis : 1.0;
        float factor = strength < 0.0 ? 1.0 / ratio : ratio;
        color = sampleFrame(center + p * mix(1.0, factor, abs(strength) * 0.01));
    """
), VideoFilter.SquareToCircle {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_square_to_circle,
            help = R.string.video_filter_help_square_to_circle
        )

        override val parameters = structuredParameters {
            Value::strength.int(R.string.strength, 100, -100..100)
            Value::zoom.int(R.string.gmic_param_zoom, 100, 50..200)
        }
    }
}