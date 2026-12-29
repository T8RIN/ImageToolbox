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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.PosterizedDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class PosterizedDitheringFilter(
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
        float intervals = colorLevels - 1.0;
        vec3 scaled = color * intervals;
        color = (floor(scaled) + step(mix(0.5, rank, intensity * 0.01), fract(scaled))) / intervals;
    """
), VideoFilter.PosterizedDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_posterized_dithering,
            help = R.string.video_filter_help_posterized_dithering
        )

        override val parameters = structuredParameters {
            Value::colorLevels.int(R.string.color_levels, 5, 2..255)
            Value::intensity.int(R.string.intensity, 100, 0..100)
        }
    }
}