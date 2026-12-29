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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.BayerThreeDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class BayerThreeDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec3 tone = mix(color, color.rrr, grayscale);
        vec2 cell = mod(floor(screenUV / pixel), 3.0);
        vec3 row = cell.y < 1.0 ? vec3(3.0, 6.0, 2.0)
                 : cell.y < 2.0 ? vec3(7.0, 1.0, 8.0) : vec3(4.0, 9.0, 5.0);
        float level = cell.x < 1.0 ? row.x : cell.x < 2.0 ? row.y : row.z;
        color = step(vec3(threshold), floor(tone * 255.0 + 0.5) * (1.0 + level / 10.0));
    """
), VideoFilter.BayerThreeDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.bayer_three_dithering, R.string.filter_help_bayer_three_dithering)

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 200f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}