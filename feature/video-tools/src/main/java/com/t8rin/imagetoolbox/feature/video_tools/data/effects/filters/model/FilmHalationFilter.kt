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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FilmHalation.Value

@FilterDefinition(group = FilterGroups.LIGHT)
internal class FilmHalationFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 stepSize = pixel * (radius / (1024.0 * min(pixel.x, pixel.y)));
        vec2 direction = vec2(1.0, 0.0);
        vec2 halo = vec2(0.0), weights = vec2(0.0);
        for (int i = 0; i < 32; i++) {
            float r = (float(i) + 0.5) / 12.0;
            vec3 sampleColor = sampleScreen(screenUV + direction * stepSize * r);
            float value = pow(max(max(sampleColor.r, sampleColor.g), sampleColor.b), 2.2);
            vec2 weight = r * exp(-0.5 * r * r * vec2(1.0, 1.0 / (0.43 * 0.43)));
            halo += weight * value * smoothstep(threshold - knee, threshold + knee, value);
            weights += weight;
            direction = mat2(-0.737369, 0.675490, -0.675490, -0.737369) * direction;
        }
        halo /= weights;
        vec3 tint = vec3(1.0, 0.55 - warmth * 0.35, 0.3 - warmth * 0.28);
        vec3 linear = pow(max(color, 0.0), vec3(2.2));
        linear += halo.xyy * tint * intensity * max(1.0 - linear * 0.83, 0.0);
        color = pow(linear, vec3(1.0 / 2.2));
    """
), VideoFilter.FilmHalation {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.film_halation, R.string.filter_help_film_halation)

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 0.58f, 0.08f..1f)
            Value::knee.float(R.string.soft_knee, 0.2f, 0.01f..0.5f)
            Value::radius.float(R.string.radius, 15f, 1f..40f, roundTo = 1)
            Value::warmth.float(R.string.warmth, 0.75f, 0f..1f)
            Value::intensity.float(R.string.texture_intensity, 1.35f, 0f..5f)
        }
    }
}