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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.NonLocalMeans.Value

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class NonLocalMeansFilter(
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
        mat3 toYuv = mat3(0.299, -0.169, 0.5, 0.587, -0.331, -0.419, 0.114, 0.5, -0.081);
        mat3 toRgb = mat3(1.0, 1.0, 1.0, 0.0, -0.344, 1.772, 1.402, -0.714, 0.0);
        vec3 noise = vec3(luminanceNoise, ntscChromaNoise, ntscChromaNoise);
        vec3 center = toYuv * color;
        vec3 sum = center;
        vec3 total = vec3(1.0);
        vec3 variance = max(noise * noise / (255.0 * 255.0), vec3(0.000001));
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        vec3 right = toYuv * sampleScreen(screenUV + dx);
        vec3 down = toYuv * sampleScreen(screenUV + dy);
        for (int i = 0; i < 16; ++i) {
            vec2 d = diskPoint(float(i), 16.0);
            vec2 p = screenUV + floor(d * (searchWindow * 0.5) + 0.5) * pixel;
            vec3 tap = toYuv * sampleScreen(p);
            vec3 a = tap - center;
            vec3 b = toYuv * sampleScreen(p + dx) - right;
            vec3 c = toYuv * sampleScreen(p + dy) - down;
            vec3 error = (a*a + b*b + c*c) / 3.0;
            vec3 weight = exp(-max(vec3(0.0), error / variance - 2.0)) * step(vec3(0.00001), noise);
            sum += tap * weight;
            total += weight;
        }
        color += strength * (toRgb * (sum / total - center));
    """
), VideoFilter.NonLocalMeans {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.non_local_means, R.string.filter_help_non_local_means)

        override val parameters = structuredParameters {
            Value::luminanceNoise.float(R.string.luminance_noise, 7f, 0f..25f, roundTo = 1)
            Value::ntscChromaNoise.float(R.string.ntsc_chroma_noise, 9f, 0f..25f, roundTo = 1)
            Value::searchWindow.float(R.string.search_window, 15f, 7f..23f, roundTo = 0)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}