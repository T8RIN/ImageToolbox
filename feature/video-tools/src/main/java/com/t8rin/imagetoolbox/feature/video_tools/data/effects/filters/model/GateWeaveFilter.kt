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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.GateWeave.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class GateWeaveFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        float t = floor(seconds * frequency) + 1.0;
        vec3 jitter = fract(sin(t * vec3(12.9898, 72.19, 96.31)) * 43758.5453) - 0.5;
        vec2 point = (screenUV - 0.5) / pixel;
        point += vec2(-point.y, point.x) * jitter.z * amplitude * 0.0002;
        vec2 shift = jitter.xy + vec2(0.4 * sin(seconds * 3.0), 0.6 * cos(seconds * 1.7));
        vec2 coord = point * pixel + 0.5 + shift * amplitude * 0.00013;
        color = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
    """
), VideoFilter.GateWeave {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_gate_weave,
            help = R.string.video_filter_help_gate_weave
        )

        override val parameters = structuredParameters {
            Value::amplitude.int(R.string.amplitude, 45, 0..100)
            Value::frequency.int(R.string.frequency, 18, 1..30)
        }
    }
}