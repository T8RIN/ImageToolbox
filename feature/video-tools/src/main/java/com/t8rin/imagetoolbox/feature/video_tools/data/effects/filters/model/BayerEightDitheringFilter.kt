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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.BayerEightDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class BayerEightDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 point = floor(screenUV / pixel);
        vec2 low = mod(point, 2.0);
        vec2 high = mod(floor(point * 0.5), 2.0);
        float index = 8.0 * abs(low.x - low.y) + 4.0 * low.y + 2.0 * abs(high.x - high.y) + high.y;
        vec2 top = mod(floor(point * 0.25), 2.0);
        float rank = (4.0 * index + 2.0 * abs(top.x - top.y) + top.y + 0.5) / 64.0;
        vec3 tone = mix(color, color.rrr, grayscale);
        float level = rank * 64.0 + 0.5;
        color = step(vec3(threshold * 65.0), floor(tone * 255.0 + 0.5) * (65.0 + level));
    """
), VideoFilter.BayerEightDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.bayer_eight_dithering, R.string.filter_help_bayer_eight_dithering)

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 200f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}