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

import com.t8rin.imagetoolbox.core.domain.utils.NEAREST_ODD_ROUNDING
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.StarBlur.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class StarBlurFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec3 sum = color;
        for (int ray = 0; ray < 8; ++ray) {
            float angle = float(ray) * 0.78539816;
            vec2 dir = vec2(cos(angle), sin(angle)) * pixel * floor(size * 0.5);
            for (int i = 1; i <= 5; ++i) {
                sum += sampleAt(uv + dir * (float(i) / 5.0));
            }
        }
        color = sum / 41.0;
    """
), VideoFilter.StarBlur {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.star_blur, R.string.filter_help_star_blur)

        override val parameters = structuredParameters {
            Value::size.float(default = 25f, range = 3f..200f, roundTo = NEAREST_ODD_ROUNDING)
        }
    }
}