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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.RandomDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class RandomDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec3 noise = fract(floor(screenUV.xyx / pixel.xyx) * vec3(0.1031, 0.1030, 0.0973));
        noise += dot(noise, noise.yzx + 33.33);
        float rank = fract((noise.x + noise.y) * noise.z);
        vec3 tone = mix(color, color.rrr, grayscale);
        float cutoff = clamp(floor(rank * 256.0) + threshold - 200.0, 0.0, 255.0);
        color = step(vec3(cutoff), floor(tone * 255.0 + 0.5));
    """
), VideoFilter.RandomDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.random_dithering, R.string.filter_help_random_dithering)

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 200f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}