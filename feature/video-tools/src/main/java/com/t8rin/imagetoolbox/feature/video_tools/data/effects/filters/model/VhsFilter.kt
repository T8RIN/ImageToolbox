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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Vhs.Value
import kotlin.math.PI

@FilterDefinition(group = FilterGroups.GLITCH)
internal class VhsFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        float t = seconds + seed;
        float line = floor(gl_FragCoord.y * 0.5);
        float noise = fract(sin(line * 0.91 + floor(t * 24.0)) * 43758.5453) - 0.5;
        float band = smoothstep(0.87, 1.0, sin(uv.y * 18.0 + t * 2.0));
        vec2 shift = vec2((noise + 4.0 * band) * pixel.x * strength * 0.4, 0.0);
        color = sampleAt(uv + shift);
        color.r = sampleAt(uv + shift - vec2(strength * pixel.x, 0.0)).r;
        color += noise * strength * 0.02;
    """
), VideoFilter.Vhs {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.vhs, R.string.filter_help_vhs)

        override val parameters = structuredParameters {
            Value::seed.seed(R.string.seed, 2f, 0f..PI.toFloat(), roundTo = 3)
            Value::strength.float(R.string.strength, 3f, 0f..10f, roundTo = 3)
        }
    }
}