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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Glitch.Value

@FilterDefinition(group = FilterGroups.GLITCH)
internal class GlitchFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        float t = floor(seconds * 10.0) + seed;
        float row = floor(screenUV.y * (4.0 + repeatCount * 2.0));
        float noise = fract(sin(dot(vec2(row, t), vec2(12.9898,78.233))) * 43758.5453);
        vec2 shift = vec2((noise - 0.5) * step(exp(-0.04 * repeatCount), noise) * amount * 0.002, 0.0);
        color = sampleAt(uv + shift);
        color.r = sampleAt(uv + shift + vec2(amount * pixel.x * 0.1 * (1.0 - exp(-repeatCount)), 0.0)).r;
    """
), VideoFilter.Glitch {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.glitch, R.string.filter_help_glitch)

        override val parameters = structuredParameters {
            Value::amount.float(R.string.amount, 20f, 0f..100f, roundTo = 0)
            Value::seed.seed(R.string.seed, 15f, 0f..100f, roundTo = 0)
            Value::repeatCount.float(R.string.repeat_count, 9f, 0f..100f, roundTo = 0)
        }
    }
}