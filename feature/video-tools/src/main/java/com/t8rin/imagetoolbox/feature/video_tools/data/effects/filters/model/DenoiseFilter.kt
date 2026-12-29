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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Denoise.Value

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class DenoiseFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 direction(int i) {
            if (i == 0) return vec2(pixel.x, 0.0);
            if (i == 1) return vec2(0.0, pixel.y);
            return vec2(pixel.x, i == 2 ? pixel.y : -pixel.y);
        }

        float squared(vec3 v) {
            return dot(v, v);
        }

        vec2 rangeWeights(vec2 distances, float scale) {
            vec2 d = min(vec2(1.0), distances * scale);
            return 1.0 - d * d;
        }
    """,
    shader = """
        float cutoff = max(strength * 0.6, 0.0001);
        float scale = 1.0 / (cutoff * cutoff);
        vec3 guide = color;
        float support = 1.0;
        vec3 left[4], right[4], mean[4];
        vec4 variation;
        float closest = 0.0;
        vec3 along = color;
        for (int i = 0; i < 4; i++) {
            vec2 offset = direction(i);
            left[i] = sampleAt(uv - offset);
            right[i] = sampleAt(uv + offset);
            mean[i] = (left[i] + right[i]) * 0.5;
            vec2 distances = vec2(squared(left[i] - color), squared(right[i] - color));
            variation[i] = distances.x + distances.y;
            if (i == 0 || variation[i] < closest) {
                closest = variation[i];
                along = mean[i];
            }
            vec2 weights = rangeWeights(distances, scale);
            guide += left[i] * weights.x + right[i] * weights.y;
            support += weights.x + weights.y;
        }
        float axial = squared(mean[0] - mean[1]) - 24.0 * min(variation.x, variation.y);
        float diagonal = squared(mean[2] - mean[3]) - 24.0 * min(variation.z, variation.w);
        vec3 axes = (mean[0] + mean[1]) * 0.5;
        vec3 corners = (mean[2] + mean[3]) * 0.5;
        vec3 across = (2.0 * (axes + corners) - along) / 3.0;
        float error = dot(variation, vec4(1.0));
        float stripe = squared(along - across) + 6.0 * squared(across - color) - error;
        float pattern = squared(axes - corners) + max(
            4.0 * max(squared(axes - color), squared(corners - color)) - error,
            -24.0 * min(variation.x + variation.y, variation.z + variation.w)
        );
        float contrast = max(max(axial, diagonal), max(stripe, pattern)) * scale;
        float line = smoothstep(0.02, 0.16, contrast) * (1.0 - smoothstep(0.9, 1.6, contrast));
        guide = mix(guide / support, color, line);
        scale *= 1.0 + 8.0 * line;
        vec3 sum = color;
        float total = 1.0;
        for (int r = 1; r <= 5; r++) {
            if (float(r) > radius) break;
            float spatial = exp(-0.32 * float(r * r) / radius);
            for (int i = 0; i < 4; i++) {
                vec2 offset = direction(i) * float(r);
                vec3 a = r == 1 ? left[i] : sampleAt(uv - offset);
                vec3 b = r == 1 ? right[i] : sampleAt(uv + offset);
                vec2 distances = vec2(squared(a - guide), squared(b - guide));
                vec2 weights = rangeWeights(distances, scale) * (i < 2 ? spatial : spatial * spatial);
                sum += a * weights.x + b * weights.y;
                total += weights.x + weights.y;
            }
        }
        color = sum / total;
    """
), VideoFilter.Denoise {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.type_denoise,
            help = R.string.video_filter_help_type_denoise
        )

        override val parameters = structuredParameters {
            Value::radius.int(R.string.radius, 2, 1..5)
            Value::strength.float(R.string.strength, 0.45f, 0f..1f)
        }
    }
}