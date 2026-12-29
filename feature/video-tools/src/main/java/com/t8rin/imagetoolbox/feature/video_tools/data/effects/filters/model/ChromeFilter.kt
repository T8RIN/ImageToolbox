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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Chrome.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class ChromeFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        float brightness(vec2 p) {
            return floor(dot(sampleScreen(p), vec3(85.0)) + 0.001);
        }
    """,
    shader = """
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        float gx = brightness(screenUV - dx) - brightness(screenUV + dx);
        float gy = brightness(screenUV - dy) - brightness(screenUV + dy);
        float bump = clamp(0.5 + (gx + gy) * amount / 255.0, 0.0, 1.0);
        color = vec3(1.0 - exp(-(bump + sin(bump)) * exposure));
    """
), VideoFilter.Chrome {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.chrome, R.string.filter_help_chrome)

        override val parameters = structuredParameters {
            Value::amount.float(R.string.amount, 0.5f, 0f..1f)
            Value::exposure.float(R.string.exposure, 1f, 0f..5f)
        }
    }
}