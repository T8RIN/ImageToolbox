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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.BlockGlitch.Value

@FilterDefinition(group = FilterGroups.GLITCH)
internal class BlockGlitchFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float side = max(4.0, floor(blockSize / pixel.x));
        vec2 cell = floor(screenUV / pixel / side);
        vec3 h = fract((cell.xyx + 13.37) * vec3(0.1031, 0.1030, 0.0973));
        h += dot(h, h.yzx + 33.33);
        vec3 noise = fract((h.xxy + h.yzz) * h.zyx);
        if (noise.x < strength * 0.4) {
            vec2 limit = vec2(floor(0.15 * strength / pixel.x), side);
            vec2 offset = floor(noise.yz * (2.0 * limit + 1.0)) - limit;
            color = sampleScreen(screenUV + offset * pixel);
        }
    """
), VideoFilter.BlockGlitch {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.block_glitch, R.string.filter_help_block_glitch)

        override val parameters = structuredParameters {
            Value::blockSize.float(R.string.block_size, 0.02f, 0f..1f, roundTo = 3)
            Value::strength.float(R.string.strength, 0.5f, 0f..1f, roundTo = 3)
        }
    }
}