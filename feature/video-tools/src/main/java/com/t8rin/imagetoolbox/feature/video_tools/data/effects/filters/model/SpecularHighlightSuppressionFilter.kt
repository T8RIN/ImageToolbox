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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SpecularHighlightSuppression.Value
import com.t8rin.opencv_tools.photo_filters.SpecularHighlightSuppression

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class SpecularHighlightSuppressionFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 diskPoint(float index, float count) {
            float angle = index * 2.39996323;
            return vec2(cos(angle), sin(angle)) * sqrt((index + 0.5) / count);
        }
    """,
    shader = """
        vec3 sum = vec3(0.0);
        float total = 0.0;
        if (luma > threshold) {
            for (int i = 0; i < 32; ++i) {
                vec2 d = diskPoint(float(i), 32.0);
                vec3 tap = sampleScreen(screenUV + radius * pixel * d);
                float y = dot(tap, vec3(0.2126, 0.7152, 0.0722));
                float weight = (1.0 - smoothstep(threshold, 1.0, y)) / (0.05 + dot(d, d));
                sum += tap * weight;
                total += weight;
            }
            if (total > 0.0) color = mix(color, sum / total, strength * smoothstep(threshold, 1.0, luma));
        }
    """
), VideoFilter.SpecularHighlightSuppression {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.specular_highlight_suppression,
            R.string.filter_help_specular_highlight_suppression
        )

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 24f, 2f..80f)
            Value::threshold.float(R.string.threshold, 0.65f, 0.3f..0.95f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}