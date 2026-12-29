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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LuminanceGradientMap.Value

@FilterDefinition(group = FilterGroups.SIMPLE)
internal class LuminanceGradientMapFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 reflect101(vec2 uv) {
            vec2 span = max(1.0 - pixel, pixel);
            vec2 p = mod(uv - 0.5 * pixel, 2.0 * span);
            return 0.5 * pixel + span - abs(p - span);
        }

        float gray(vec2 p) {
            return floor(dot(sampleScreen(reflect101(p)), vec3(0.299, 0.587, 0.114)) * 255.0 + 0.5);
        }
    """,
    shader = """
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        float a = gray(screenUV + dx + dy) - gray(screenUV - dx - dy);
        float b = gray(screenUV + dx - dy) - gray(screenUV - dx + dy);
        vec2 gradient = vec2(
            a + b + 2.0 * (gray(screenUV + dx) - gray(screenUV - dx)),
            a - b + 2.0 * (gray(screenUV + dy) - gray(screenUV - dy))
        );
        float magnitude = length(gradient);
        vec2 axis = magnitude > 0.0 ? gradient.yx / magnitude : vec2(1.0, 0.0);
        vec3 mapped = vec3(0.5 - 0.5 * axis, min(magnitude / 1020.0, 1.0));
        color = mix(color, mapped, strength * 0.01);
    """
), VideoFilter.LuminanceGradientMap {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.luminance_gradient,
            help = R.string.filter_help_luminance_gradient
        )

        override val parameters = structuredParameters {
            Value::strength.int(default = 100, range = 0..100)
        }
    }
}