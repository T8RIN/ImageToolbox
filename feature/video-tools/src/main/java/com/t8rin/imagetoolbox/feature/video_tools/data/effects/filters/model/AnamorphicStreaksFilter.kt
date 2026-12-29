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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.AnamorphicStreaks.Value

@FilterDefinition(group = FilterGroups.LIGHT)
internal class AnamorphicStreaksFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value, Value::length to "streakLength"),
    shader = """
        vec2 direction = vec2(cos(radians(angle)), sin(radians(angle)));
        vec2 normal = vec2(-direction.y, direction.x);
        vec2 unit = pixel / (1024.0 * min(pixel.x, pixel.y));
        float decay = 1.0 - exp(-falloff);
        float light = 0.0;
        for (int i = 0; i < 16; i++) {
            float t = (float(i) + 0.5) / 16.0;
            float along = -log(1.0 - t * decay) * streakLength / falloff;
            float across = fract(t * 7.0) - 0.5;
            float spread = across * (2.4 + 5.0 * across * across) * width;
            vec2 delta = unit * (direction * along + normal * spread);
            vec3 a = sampleScreen(screenUV + delta);
            vec3 b = sampleScreen(screenUV - delta);
            vec2 peaks = max(max(vec2(a.r, b.r), vec2(a.g, b.g)), vec2(a.b, b.b));
            peaks = pow(peaks, vec2(2.2));
            light += dot(peaks, smoothstep(threshold - 0.15, threshold + 0.15, peaks));
        }
        vec3 linear = pow(max(color, 0.0), vec3(2.2));
        linear += vec3(0.33, 0.67, 1.0) * (light * intensity / 32.0);
        color = pow(linear, vec3(1.0 / 2.2));
    """
), VideoFilter.AnamorphicStreaks {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.anamorphic_streaks, R.string.filter_help_anamorphic_streaks)

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 0.58f, 0.08f..1f)
            Value::angle.float(R.string.angle, 0f, -90f..90f, roundTo = 1)
            Value::length.float(R.string.gmic_param_length, 85f, 2f..180f, roundTo = 1)
            Value::width.float(R.string.gmic_param_width, 1.4f, 0.5f..16f, roundTo = 1)
            Value::falloff.float(R.string.falloff, 2.4f, 0.5f..8f, roundTo = 1)
            Value::intensity.float(R.string.texture_intensity, 2.4f, 0f..5f)
        }
    }
}