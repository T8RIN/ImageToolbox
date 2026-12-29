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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.WaterReflection.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class WaterReflectionFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        float waterline = 1.0 - height * 0.01;
        if (screenUV.y > waterline) {
            float depth = (screenUV.y - waterline) / (1.0 - waterline);
            float x = screenUV.x * (pixel.y / pixel.x);
            float z = log(1.0 + 6.0 * depth);
            float a = sin(57.0 * z + 3.0 * sin(7.0 * x + seconds) - 2.0 * seconds);
            float b = sin(93.0 * z - 17.0 * x + 2.0 * sin(12.0 * x - seconds) + 3.0 * seconds);
            float c = sin(241.0 * z + 23.0 * x + 3.0 * a + 4.0 * seconds);
            float ripple = (a + 0.65 * b + 0.3 * c) * amplitude * 0.01;
            vec2 coord = vec2(screenUV.x, waterline - min(waterline, 1.0 - waterline) * depth);
            coord += vec2(0.012 * b * pixel.x / pixel.y, 0.05) * ripple * sqrt(depth);
            vec3 reflected = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
            color = reflected * mix(vec3(0.9), vec3(0.42, 0.55, 0.65), depth);
            color += 0.18 * max(0.0, ripple) * (1.0 - color);
        }
    """
), VideoFilter.WaterReflection {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_water_reflection,
            help = R.string.video_filter_help_water_reflection
        )

        override val parameters = structuredParameters {
            Value::height.int(R.string.gmic_param_height, 35, 1..90)
            Value::amplitude.int(R.string.amplitude, 25, 0..100)
        }
    }
}