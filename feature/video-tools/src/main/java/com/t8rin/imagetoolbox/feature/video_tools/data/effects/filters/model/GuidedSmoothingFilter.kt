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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.GuidedSmoothing.Value

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class GuidedSmoothingFilter(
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
        vec3 mean = color;
        vec3 guideValue = guide == 0.0 ? vec3(luma) : color;
        vec3 meanGuide = guideValue;
        vec3 correlation = color * guideValue;
        vec3 squares = guideValue * guideValue;
        for (int i = 0; i < 32; ++i) {
            vec3 tap = sampleScreen(screenUV + radius * pixel * diskPoint(float(i), 32.0));
            vec3 g = guide == 0.0 ? vec3(dot(tap, vec3(0.2126, 0.7152, 0.0722))) : tap;
            mean += tap;
            meanGuide += g;
            correlation += g * tap;
            squares += g * g;
        }
        mean /= 33.0;
        meanGuide /= 33.0;
        vec3 covariance = correlation / 33.0 - mean * meanGuide;
        vec3 variance = max(squares / 33.0 - meanGuide * meanGuide, vec3(0.0));
        vec3 slope = covariance / (variance + max(epsilon, 0.000001));
        color = mix(color, slope * (guideValue - meanGuide) + mean, strength);
    """
), VideoFilter.GuidedSmoothing {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.guided_smoothing, R.string.filter_help_guided_smoothing)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 13f, 1f..80f, roundTo = 1)
            Value::epsilon.float(R.string.epsilon, 0.045f, 0.001f..0.2f, roundTo = 3)
            Value::guide.choice(
                R.string.guide, 0,
                R.string.luminance,
                R.string.per_channel
            )
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}