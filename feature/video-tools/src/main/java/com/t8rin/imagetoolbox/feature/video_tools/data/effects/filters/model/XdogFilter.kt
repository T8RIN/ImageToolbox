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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Xdog.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class XdogFilter(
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
        vec2 fineStep = pixel * sigma / (1024.0 * min(pixel.x, pixel.y));
        vec2 coarseStep = fineStep * ratio;
        vec3 fine = color;
        vec3 coarse = color;
        for (int i = 0; i < 16; i++) {
            vec2 disk = diskPoint(float(i), 16.0);
            vec2 pos = normalize(disk) * sqrt(-2.0 * log(1.0 - dot(disk, disk)));
            fine += sampleScreen(screenUV + pos * fineStep) + sampleScreen(screenUV - pos * fineStep);
            coarse += sampleScreen(screenUV + pos * coarseStep) + sampleScreen(screenUV - pos * coarseStep);
        }
        fine /= 33.0;
        coarse /= 33.0;
        float response = dot(fine + weight * (fine - coarse), vec3(0.2126, 0.7152, 0.0722));
        float density = 2.0 / (1.0 + exp(clamp(2.0 * sharpness * (threshold - response), 0.0, 40.0)));
        color = mix(color, mix(ink.rgb, paper.rgb, density), strength);
    """
), VideoFilter.Xdog {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.xdog, R.string.filter_help_xdog)

        override val parameters = structuredParameters {
            Value::sigma.float(R.string.sigma, 2.5f, 0.5f..12f, roundTo = 1)
            Value::ratio.float(R.string.gmic_param_ratio, 1.6f, 1.1f..4f)
            Value::weight.float(R.string.weight, 12f, 1f..30f, roundTo = 1)
            Value::threshold.float(R.string.threshold, 0.42f, -0.5f..1f)
            Value::sharpness.float(R.string.tag_sharpness, 14f, 1f..60f, roundTo = 1)
            Value::ink.color(R.string.ink_color, ColorModel(0xFF251E1B.toInt()))
            Value::paper.color(R.string.texture_paper_color, ColorModel(0xFFFAF0DF.toInt()))
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}