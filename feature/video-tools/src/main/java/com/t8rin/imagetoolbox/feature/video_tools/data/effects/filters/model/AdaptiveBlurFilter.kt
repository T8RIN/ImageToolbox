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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.AdaptiveBlur.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class AdaptiveBlurFilter(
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
        vec3 sum = color;
        float total = 1.0;
        for (int i = 0; i < 24; ++i) {
            vec2 d = diskPoint(float(i), 24.0);
            vec3 tap = sampleScreen(screenUV + d * pixel * radius);
            vec3 diff = (tap - color) * 255.0 / max(threshold, 0.01);
            float weight = exp(-0.5 * dot(diff, diff) - dot(d, d));
            sum += tap * weight;
            total += weight;
        }
        color = sum / total;
    """
), VideoFilter.AdaptiveBlur {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.adaptive_blur, R.string.filter_help_adaptive_blur)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 15f, 1f..100f, roundTo = 0)
            Value::threshold.float(R.string.threshold, 35f, 0f..255f, roundTo = 0)
        }
    }
}