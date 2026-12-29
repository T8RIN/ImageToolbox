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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.CrossProcess.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class CrossProcessFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec3 curves;
        curves.r = smoothstep(0.07, 0.91, color.r);
        curves.g = mix(color.g, smoothstep(0.0, 0.81, color.g), 0.65);
        curves.b = 0.16 + color.b * 0.68;
        curves += vec3(0.65, -0.5, 0.4) * luma * (1.0 - luma) * tint * 0.01;
        color = mix(color, clamp(curves, 0.0, 1.0), strength * 0.01);
    """
), VideoFilter.CrossProcess {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_cross_process,
            help = R.string.video_filter_help_cross_process
        )

        override val parameters = structuredParameters {
            Value::strength.int(R.string.strength, 75, 0..100)
            Value::tint.int(R.string.tint, 45, -100..100)
        }
    }
}