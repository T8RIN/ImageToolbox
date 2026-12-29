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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.CmykPress.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class CmykPressFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float grainSeed = seed;
        vec3 grain = fract((floor(screenUV.xyx / pixel.xyx) + grainSeed) * vec3(0.1031, 0.1030, 0.0973));
        grain += dot(grain, grain.yzx + 33.33);
        float fiber = fract((grain.x + grain.y) * grain.z) - 0.5;
        vec2 point = screenUV / pixel;
        vec4 shiftX = misregistration * vec4(1.0, -0.5, -0.5, 0.0);
        vec4 shiftY = misregistration * vec4(0.0, 0.866, -0.866, 0.0);
        vec3 c = sampleScreen(screenUV - pixel * vec2(shiftX.x, shiftY.x));
        vec3 m = sampleScreen(screenUV - pixel * vec2(shiftX.y, shiftY.y));
        vec3 y = sampleScreen(screenUV - pixel * vec2(shiftX.z, shiftY.z));
        vec4 black = 1.0 - max(max(vec4(c.r, m.r, y.r, color.r), vec4(c.g, m.g, y.g, color.g)),
            vec4(c.b, m.b, y.b, color.b));
        black *= blackGeneration;
        vec3 cmy = (1.0 - vec3(c.r, m.g, y.b) - black.rgb) / max(1.0 - black.rgb, vec3(0.0001));
        float total = dot(cmy, vec3(1.0));
        cmy *= clamp((inkLimit - black.a) / max(0.0001, total), 0.0, 1.0);
        vec4 ink = vec4(cmy, min(black.a, inkLimit));
        ink += dotGain * ink * (1.0 - ink);
        vec4 cosine = vec4(0.965926, 0.258819, 1.0, 0.707107);
        vec4 sine = vec4(0.258819, 0.965926, 0.0, 0.707107);
        vec4 px = (point.x - shiftX) * (6.2831853 / spacing);
        vec4 py = (point.y - shiftY) * (6.2831853 / spacing);
        vec4 grid = 0.5 + 0.25 * (cos(px * cosine - py * sine) + cos(px * sine + py * cosine));
        vec4 dots = smoothstep(grid - 0.6 / spacing, grid + 0.6 / spacing, ink);
        vec4 coverage = mix(dots, ink, 0.28);
        vec3 printed = (1.0 - coverage.rgb) * (1.0 - coverage.a);
        printed = printed * 0.947 + 0.038 + 0.22 * fiber * paperGrain;
        color = mix(color, printed, strength);
    """
), VideoFilter.CmykPress {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.cmyk_press, R.string.filter_help_cmyk_press)

        override val parameters = structuredParameters {
            Value::spacing.int(R.string.spacing, 8, 2..30)
            Value::blackGeneration.float(R.string.black_generation, 0.68f, 0f..1f)
            Value::dotGain.float(R.string.dot_gain, 0.22f, 0f..1f)
            Value::misregistration.float(R.string.misregistration, 1.2f, 0f..18f, roundTo = 1)
            Value::inkLimit.float(R.string.ink_limit, 2.6f, 0.75f..4f)
            Value::paperGrain.float(R.string.paper_grain, 0.4f, 0f..1f)
            Value::seed.seed(R.string.seed, 0, 0..10000)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}