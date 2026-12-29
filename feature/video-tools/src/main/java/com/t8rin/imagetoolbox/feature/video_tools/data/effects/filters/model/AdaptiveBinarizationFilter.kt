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

import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.AdaptiveBinarization.Value

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class AdaptiveBinarizationFilter(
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
        float sum = luma;
        float squares = luma * luma;
        float darkest = luma;
        for (int i = 0; i < 32; ++i) {
            vec3 tap = sampleScreen(screenUV + radius * pixel * diskPoint(float(i), 32.0));
            float y = dot(tap, vec3(0.2126, 0.7152, 0.0722));
            sum += y;
            squares += y * y;
            darkest = min(darkest, y);
        }
        float mean = sum / 33.0;
        float deviation = sqrt(max(0.0, squares / 33.0 - mean * mean));
        float level = mean * (1.0 + coefficient * (deviation / dynamicRange - 1.0));
        if (algorithm == 1.0) level = mean + coefficient * deviation;
        if (algorithm == 2.0) level = mean + coefficient * (deviation / dynamicRange - 1.0) * (mean - darkest);
        if (algorithm == 3.0) level = mean + coefficient * sqrt(squares / 33.0 + deviation * deviation);
        color = mix(ink.rgb, paper.rgb, abs(step(level, luma) - invert));
    """
), VideoFilter.AdaptiveBinarization {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.adaptive_binarization, R.string.filter_help_adaptive_binarization)

        override val parameters = structuredParameters {
            Value::algorithm.choice(
                R.string.algorithm, 0,
                R.string.sauvola,
                R.string.niblack,
                R.string.wolf,
                R.string.nick
            )
            Value::radius.float(R.string.radius, 20f, 1f..80f, roundTo = 1)
            Value::coefficient.float(R.string.threshold_coefficient, 0.22f, -1f..1f)
            Value::dynamicRange.float(R.string.dynamic_range, 0.5f, 0.02f..1f)
            Value::ink.color(R.string.ink_color, ColorModel(0xFF151515.toInt()))
            Value::paper.color(R.string.texture_paper_color, ColorModel(0xFFFFFFFF.toInt()))
            Value::invert.toggle(
                R.string.gmic_param_invert,
                false,
                R.string.normal,
                R.string.inverted
            )
        }
    }
}