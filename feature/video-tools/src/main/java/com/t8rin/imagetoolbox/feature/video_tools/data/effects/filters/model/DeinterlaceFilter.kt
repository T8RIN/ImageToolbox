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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.History
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Deinterlace.Value

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class DeinterlaceFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    history = History.Source,
    animated = false,
    shader = """
        float row = floor(screenUV.y / pixel.y);
        if (mod(row, 2.0) != field) {
            vec2 stepY = vec2(0.0, pixel.y);
            vec2 upper = uv + stepY;
            vec2 lower = uv - stepY;
            if (upper.y >= 1.0) upper = lower;
            if (lower.y <= 0.0) lower = upper;
            vec3 above = sampleAt(upper);
            vec3 below = sampleAt(lower);
            vec3 blend = (above + below) * 0.5;
            float motion = 0.0;
            if (hasPrevious) {
                float a = length(above - texture2D(previous, upper).rgb);
                float b = length(below - texture2D(previous, lower).rgb);
                float c = length(color - texture2D(previous, uv).rgb);
                motion = smoothstep(0.025, 0.12, max(c, max(a, b)));
            }
            if (motion < 1.0 && length(color - blend) > 0.02) {
                vec3 neighbors = 0.5 * (sampleAt(uv + 2.0 * stepY) + sampleAt(uv - 2.0 * stepY));
                float comb = length(color - blend) - length(neighbors - color) - 0.5 * length(above - below);
                float alternating = smoothstep(0.02, 0.09, comb);
                if (alternating > 0.0) {
                    float edge = 0.0;
                    vec2 x = vec2(pixel.x * 2.0, 0.0);
                    for (int i = 0; i < 5; i++) {
                        float left = length(sampleAt(uv - x) - color);
                        float right = length(sampleAt(uv + x) - color);
                        edge = max(edge, min(left, length(sampleAt(upper + x) - above)));
                        edge = max(edge, min(right, length(sampleAt(upper - x) - above)));
                        if (edge >= 0.10) break;
                        x *= 2.0;
                    }
                    alternating *= smoothstep(0.02, 0.10, edge);
                    if (hasPrevious && alternating > 0.0) {
                        float nearby = 0.0;
                        for (int i = 0; i < 2; i++) {
                            vec2 x = vec2(pixel.x * (i == 0 ? 1.5 : 3.5), 0.0);
                            nearby = max(nearby, length(sampleAt(uv - x) - texture2D(previous, uv - x).rgb));
                            nearby = max(nearby, length(sampleAt(uv + x) - texture2D(previous, uv + x).rgb));
                        }
                        alternating *= smoothstep(0.025, 0.12, nearby);
                    }
                    motion = max(motion, alternating);
                }
            }
            if (motion > 0.0) {
                float score = length(above - below);
                for (int x = -2; x <= 2; x++) {
                    if (x == 0) continue;
                    vec2 offset = vec2(float(x) * pixel.x, 0.0);
                    vec3 a = sampleAt(upper + offset);
                    vec3 b = sampleAt(lower - offset);
                    float cost = length(a - b) + 0.04 * abs(float(x));
                    if (cost < score) {
                        score = cost;
                        blend = (a + b) * 0.5;
                    }
                }
                color = mix(color, blend, motion * strength);
            }
        }
    """
), VideoFilter.Deinterlace {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_deinterlace,
            help = R.string.video_filter_help_deinterlace
        )

        override val parameters = structuredParameters {
            Value::field.choice(
                R.string.video_filter_field,
                0,
                R.string.video_filter_top_field,
                R.string.video_filter_bottom_field
            )
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}