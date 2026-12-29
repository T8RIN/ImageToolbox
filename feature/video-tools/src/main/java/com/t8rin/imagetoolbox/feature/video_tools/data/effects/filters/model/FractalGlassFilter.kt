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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FractalGlass.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class FractalGlassFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 aspect = max(pixel.x, pixel.y) / pixel;
        vec2 point = (screenUV - 0.5) * aspect / max(strength, 0.0001);
        vec2 displacement = vec2(0.0);
        float gain = 0.5;
        for (int i = 0; i < 4; ++i) {
            vec2 cell = floor(point);
            vec2 f = fract(point);
            f = f * f * (3.0 - 2.0 * f);
            vec4 x = mod(cell.x + vec4(0.0, 1.0, 0.0, 1.0), 289.0);
            vec4 y = mod(cell.y + vec4(0.0, 0.0, 1.0, 1.0), 289.0);
            vec4 h = mod(x * (34.0 * x + 1.0) + y, 289.0);
            h = mod(h * (34.0 * h + 1.0), 289.0);
            vec4 blend = vec4(1.0 - f.x, f.x, 1.0 - f.x, f.x) * vec4(1.0 - f.y, 1.0 - f.y, f.y, f.y);
            vec4 dx = fract(h * 0.618034) * 2.0 - 1.0;
            vec4 dy = fract(h * 0.414214) * 2.0 - 1.0;
            displacement += gain * vec2(dot(dx, blend), dot(dy, blend));
            point = mat2(1.6, 1.2, -1.2, 1.6) * point;
            gain *= 0.5;
        }
        vec2 coord = screenUV + amplitude * displacement / aspect;
        color = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
    """
), VideoFilter.FractalGlass {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.fractal_glass, R.string.filter_help_fractal_glass)

        override val parameters = structuredParameters {
            Value::strength.float(R.string.strength, 0.02f, 0f..1f)
            Value::amplitude.float(R.string.amplitude, 0.02f, 0f..1f)
        }
    }
}