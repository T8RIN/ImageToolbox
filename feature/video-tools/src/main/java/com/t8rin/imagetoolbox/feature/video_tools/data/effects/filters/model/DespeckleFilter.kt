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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Despeckle.Value

@FilterDefinition(group = FilterGroups.SIMPLE)
internal class DespeckleFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec3 adjust(vec3 center, vec2 point, vec2 offset) {
            vec3 a = floor(sampleScreen(point - offset) * 255.0 + 0.5);
            vec3 b = floor(sampleScreen(point + offset) * 255.0 + 0.5);
            center += step(center + 1.0, a);
            center += step(center + 1.0, b);
            center -= step(a + 1.0, center);
            center -= step(b + 1.0, center);
            return center;
        }
    """,
    shader = """
        vec2 edge = min(screenUV, 1.0 - screenUV);
        vec3 result = floor(color * 255.0 + 0.5);
        if (edge.y > pixel.y) result = adjust(result, screenUV, vec2(0.0, pixel.y));
        if (edge.x > pixel.x) result = adjust(result, screenUV, vec2(pixel.x, 0.0));
        if (all(greaterThan(edge, pixel))) {
            result = adjust(result, screenUV, pixel);
            result = adjust(result, screenUV, vec2(pixel.x, -pixel.y));
        }
        color = mix(color, result / 255.0, strength * 0.01);
    """
), VideoFilter.Despeckle {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.despeckle,
            help = R.string.filter_help_despeckle
        )

        override val parameters = structuredParameters {
            Value::strength.int(default = 100, range = 0..100)
        }
    }
}