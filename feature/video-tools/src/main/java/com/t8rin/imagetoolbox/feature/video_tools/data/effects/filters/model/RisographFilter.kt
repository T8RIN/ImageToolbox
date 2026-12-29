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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Risograph.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class RisographFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float grainSeed = seed;
        vec3 grain = fract((floor(screenUV.xyx / pixel.xyx) + grainSeed) * vec3(0.1031, 0.1030, 0.0973));
        grain += dot(grain, grain.yzx + 33.33);
        float fiber = fract((grain.x + grain.y) * grain.z) - 0.5;
        vec2 point = screenUV / pixel;
        vec2 shift = vec2(0.866025, 0.5) * misregistration * 0.5;
        vec3 first = sampleScreen(screenUV - pixel * shift);
        vec3 second = sampleScreen(screenUV + pixel * shift);
        vec3 blue = vec3(0.07, 0.29, 0.81);
        vec3 pink = vec3(0.98, 0.16, 0.49);
        vec3 green = vec3(0.035, 0.61, 0.45);
        vec3 inkA = inks < 1.5 ? blue : green;
        vec3 inkB = inks < 0.5 || inks > 1.5 ? pink : green;
        float densityA = 1.0 - dot(first, inks < 0.5 ? vec3(0.77, 0.18, 0.05) :
            inks < 1.5 ? vec3(0.20, 0.75, 0.05) : vec3(0.87, 0.07, 0.06));
        float densityB = 1.0 - dot(second, inks < 0.5 ? vec3(0.08, 0.62, 0.30) :
            inks < 1.5 ? vec3(0.32, 0.08, 0.60) : vec3(0.06, 0.84, 0.10));
        vec2 tones = vec2(densityA, densityB);
        tones += dotGain * tones * (1.0 - tones);
        vec2 a = mat2(0.966, 0.259, -0.259, 0.966) * (point - shift);
        vec2 b = mat2(0.7071, 0.7071, -0.7071, 0.7071) * (point + shift);
        vec4 dots = cos(vec4(a, b) * (6.2831853 / spacing));
        vec2 screen = 0.5 + 0.25 * (dots.xz + dots.yw);
        vec2 coverage = smoothstep(screen - 0.6 / spacing, screen + 0.6 / spacing, tones);
        coverage = mix(coverage, tones, 0.32);
        vec3 printed = mix(vec3(1.0), inkA, coverage.x) * mix(vec3(1.0), inkB, coverage.y);
        printed *= vec3(0.995, 0.972, 0.901) + 0.22 * fiber * paperGrain;
        color = mix(color, printed, strength);
    """
), VideoFilter.Risograph {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.risograph, R.string.filter_help_risograph)

        override val parameters = structuredParameters {
            Value::spacing.int(R.string.spacing, 8, 2..30)
            Value::misregistration.float(R.string.misregistration, 2.5f, 0f..20f, roundTo = 1)
            Value::dotGain.float(R.string.dot_gain, 0.32f, 0f..1f)
            Value::inks.choice(
                R.string.inks, 0,
                R.string.blue_and_pink,
                R.string.blue_and_green,
                R.string.green_and_pink
            )
            Value::paperGrain.float(R.string.paper_grain, 0.4f, 0f..1f)
            Value::seed.seed(R.string.seed, 0, 0..10000)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}