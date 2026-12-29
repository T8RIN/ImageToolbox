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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.WaveletDenoise.Value

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class WaveletDenoiseFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        mat3 toYuv = mat3(0.299, -0.169, 0.5, 0.587, -0.331, -0.419, 0.114, 0.5, -0.081);
        mat3 toRgb = mat3(1.0, 1.0, 1.0, 0.0, -0.344, 1.772, 1.402, -0.714, 0.0);
        vec3 noise = vec3(luminanceNoise, ntscChromaNoise, ntscChromaNoise);
        vec3 base = toYuv * color;
        vec3 removed = vec3(0.0);
        for (int i = 0; i < 4; ++i) {
            if (float(i) >= levels) break;
            vec2 d = pixel * exp2(float(i));
            vec3 h = toYuv * sampleScreen(screenUV + vec2(d.x, 0.0));
            vec3 v = toYuv * sampleScreen(screenUV + vec2(0.0, d.y));
            vec3 c = toYuv * sampleScreen(screenUV + d);
            vec3 horizontal = (base - h + v - c) * 0.25;
            vec3 vertical = (base + h - v - c) * 0.25;
            vec3 diagonal = (base - h - v + c) * 0.25;
            vec3 threshold = noise * exp2(-float(i));
            removed += clamp(horizontal, -threshold, threshold) + clamp(vertical, -threshold, threshold)
                + clamp(diagonal, -threshold, threshold);
            base = (base + h + v + c) * 0.25;
        }
        color -= toRgb * removed * strength;
    """
), VideoFilter.WaveletDenoise {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.wavelet_denoise, R.string.filter_help_wavelet_denoise)

        override val parameters = structuredParameters {
            Value::luminanceNoise.float(R.string.luminance_noise, 0.018f, 0f..0.15f, roundTo = 3)
            Value::ntscChromaNoise.float(R.string.ntsc_chroma_noise, 0.03f, 0f..0.15f, roundTo = 3)
            Value::levels.float(R.string.levels, 3f, 1f..4f, roundTo = 0)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}