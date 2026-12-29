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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.InkWash.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class InkWashFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 stride = pixel * localNormalizationSize / (2048.0 * min(pixel.x, pixel.y));
        float total = 0.0;
        float tone = 0.0;
        float darkness = 0.0;
        for (int y = -2; y <= 2; y++) {
            for (int x = -2; x <= 2; x++) {
                vec2 pos = vec2(float(x), float(y));
                vec3 rgb = sampleAt(uv + pos * stride);
                float value = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
                float delta = value - luma;
                float weight = exp(-0.21 * dot(pos, pos) - edgeProtection * delta * delta);
                total += weight;
                tone += weight * value;
                darkness += max(0.0, delta);
            }
        }
        float grainSeed = 19.0;
        vec3 grain = fract((floor(screenUV.xyx / pixel.xyx) + grainSeed) * vec3(0.1031, 0.1030, 0.0973));
        grain += dot(grain, grain.yzx + 33.33);
        float fiber = fract((grain.x + grain.y) * grain.z) - 0.5;
        float shade = clamp(tone / total - darkness * 0.075 + 0.038 * fiber, 0.0, 1.0);
        color = mix(vec3(0.02, 0.032, 0.04), vec3(0.986, 0.971, 0.917), sqrt(shade));
    """
), VideoFilter.InkWash {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_ink_wash,
            help = R.string.video_filter_help_ink_wash
        )

        override val parameters = structuredParameters {
            Value::localNormalizationSize.int(R.string.gmic_param_local_normalization_size, 6, 0..64)
            Value::edgeProtection.int(R.string.gmic_param_edge_protection, 54, 0..100)
        }
    }
}