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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FadedPrint.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class FadedPrintFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec3 faded = mix(vec3(luma), color, 0.68);
        vec3 black = mix(vec3(0.10, 0.12, 0.16), vec3(0.17, 0.13, 0.10), warmth * 0.01);
        vec3 white = mix(vec3(0.88, 0.92, 0.98), vec3(1.0, 0.88, 0.71), warmth * 0.01);
        faded = mix(black, white, 1.0 - pow(max(1.0 - faded, 0.0), vec3(1.18)));
        color = mix(color, faded, strength * 0.01);
    """
), VideoFilter.FadedPrint {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_faded_print,
            help = R.string.video_filter_help_faded_print
        )

        override val parameters = structuredParameters {
            Value::strength.int(R.string.strength, 75, 0..100)
            Value::warmth.int(R.string.warmth, 55, 0..100)
        }
    }
}