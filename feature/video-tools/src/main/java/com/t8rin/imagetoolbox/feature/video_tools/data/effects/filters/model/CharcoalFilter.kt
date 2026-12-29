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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Charcoal.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class CharcoalFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float grainSeed = 0.0;
        vec3 grain = fract((floor(screenUV.xyx / pixel.xyx) + grainSeed) * vec3(0.1031, 0.1030, 0.0973));
        grain += dot(grain, grain.yzx + 33.33);
        float fiber = fract((grain.x + grain.y) * grain.z) - 0.5;
        vec2 blurStep = pixel / (384.0 * min(pixel.x, pixel.y));
        vec2 dx = vec2(blurStep.x, 0.0);
        vec2 dy = vec2(0.0, blurStep.y);
        vec3 softened = 4.0 * color;
        softened += 2.0 * (sampleAt(uv + dx) + sampleAt(uv - dx) + sampleAt(uv + dy) + sampleAt(uv - dy));
        softened += sampleAt(uv + dx + dy) + sampleAt(uv + dx - dy);
        softened += sampleAt(uv - dx + dy) + sampleAt(uv - dx - dy);
        softened *= 0.0625;
        float stroke = max(0.0, dot(softened, vec3(0.2126, 0.7152, 0.0722)) - luma);
        float tone = smoothstep(lowlightCrossover / 255.0, 1.001, luma - 2.8 * stroke);
        float chalk = clamp(tone + fiber * sqrt(granularity / 800.0) * (0.35 + 2.0 * tone * (1.0 - tone)), 0.0, 1.0);
        color = mix(vec3(0.07, 0.065, 0.06), vec3(0.98, 0.97, 0.93), chalk);
    """
), VideoFilter.Charcoal {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_charcoal,
            help = R.string.video_filter_help_charcoal
        )

        override val parameters = structuredParameters {
            Value::granularity.int(R.string.gmic_param_granularity, 65, 0..800)
            Value::lowlightCrossover.int(R.string.gmic_param_lowlight_crossover, 70, 0..255)
        }
    }
}