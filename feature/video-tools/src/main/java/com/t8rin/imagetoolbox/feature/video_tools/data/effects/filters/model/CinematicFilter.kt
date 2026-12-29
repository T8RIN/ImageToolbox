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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Cinematic.Value

@FilterDefinition(group = FilterGroups.LIGHT)
internal class CinematicFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        color = mix(color / 12.92, pow((color + 0.055) / 1.055, vec3(2.4)), step(0.04045, color));
        color *= exposure;
        vec3 curve = color * (2.51 * color + 0.03) / (color * (2.43 * color + 0.59) + 0.14);
        curve = clamp(curve, 0.0, 1.0);
        color = mix(12.92 * curve, 1.055 * pow(curve, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, curve));
    """
), VideoFilter.Cinematic {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.aces_filmic_tone_mapping,
            R.string.filter_help_aces_filmic_tone_mapping
        )

        override val parameters = structuredParameters {
            Value::exposure.float(default = 1f, range = -4f..4f)
        }
    }
}