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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Diffuse.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class DiffuseFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 scatter(vec2 p) {
            vec3 h = fract(p.xyx * vec3(0.1031, 0.1030, 0.0973));
            h += dot(h, h.yzx + 33.33);
            return fract((h.xx + h.yz) * h.zy) * 2.0 - 1.0;
        }
    """,
    shader = """
        vec2 offset = scatter(floor(screenUV / pixel));
        color = sampleScreen(screenUV + offset * scale * pixel);
    """
), VideoFilter.Diffuse {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.diffuse, R.string.filter_help_diffuse)

        override val parameters = structuredParameters {
            Value::scale.float(R.string.scale, 50f, 0f..500f)
        }
    }
}