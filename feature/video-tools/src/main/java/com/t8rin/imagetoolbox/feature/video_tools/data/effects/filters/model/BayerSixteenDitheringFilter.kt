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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.BayerSixteenDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class BayerSixteenDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 point = floor(screenUV / pixel);
        vec2 low = mod(point, 2.0);
        vec2 high = mod(floor(point * 0.5), 2.0);
        float index = 8.0 * abs(low.x - low.y) + 4.0 * low.y + 2.0 * abs(high.x - high.y) + high.y;
        vec2 third = mod(floor(point * 0.25), 2.0);
        vec2 fourth = mod(floor(point * 0.125), 2.0);
        float next = 4.0 * index + 2.0 * abs(third.x - third.y) + third.y;
        float rank = (4.0 * next + 2.0 * abs(fourth.x - fourth.y) + fourth.y + 0.5) / 256.0;
        vec3 tone = mix(color, vec3(dot(color, vec3(0.299, 0.587, 0.114))), grayscale);
        float cutoff = clamp(threshold / 255.0 + rank - 0.5, 1.0 / 255.0, 1.0);
        color = step(vec3(cutoff), tone);
    """
), VideoFilter.BayerSixteenDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.bayer_sixteen_dithering,
            R.string.filter_help_bayer_sixteen_dithering
        )

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 128f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}