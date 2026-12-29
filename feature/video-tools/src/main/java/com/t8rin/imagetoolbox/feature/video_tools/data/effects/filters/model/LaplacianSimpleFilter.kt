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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LaplacianSimple.Value

@FilterDefinition(group = FilterGroups.SIMPLE)
internal class LaplacianSimpleFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 reflect101(vec2 uv) {
            vec2 span = max(1.0 - pixel, pixel);
            vec2 p = mod(uv - 0.5 * pixel, 2.0 * span);
            return 0.5 * pixel + span - abs(p - span);
        }

        float brightness(vec2 p) {
            vec3 rgb = floor(255.0 * sampleAt(reflect101(p)) + 0.5);
            return floor(dot(rgb, vec3(218.0, 733.0, 74.0)) / 1024.0) / 255.0;
        }
    """,
    shader = """
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        float edge = 8.0 * brightness(uv)
            - brightness(uv + dx) - brightness(uv - dx)
            - brightness(uv + dy) - brightness(uv - dy)
            - brightness(uv + dx + dy) - brightness(uv - dx - dy)
            - brightness(uv + dx - dy) - brightness(uv - dx + dy);
        color = mix(color, vec3(clamp(edge, 0.0, 1.0)), strength * 0.01);
    """
), VideoFilter.LaplacianSimple {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.laplacian_simple,
            help = R.string.filter_help_laplacian_simple
        )

        override val parameters = structuredParameters {
            Value::strength.int(default = 100, range = 0..100)
        }
    }
}