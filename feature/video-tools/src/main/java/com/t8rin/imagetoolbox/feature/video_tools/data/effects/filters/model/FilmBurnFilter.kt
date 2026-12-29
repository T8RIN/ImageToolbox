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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FilmBurn.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class FilmBurnFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        float t = seconds * 1.4;
        float y = screenUV.y;
        float burnWidth = width * 0.01 * (0.82 + 0.18 * sin(t + y * 4.0));
        float left = screenUV.x + 0.06 * sin(5.0 * y + t) + 0.12 * cos(1.7 * t);
        float right = 1.0 - screenUV.x + 0.04 * sin(8.0 * y - t) - 0.08 * cos(t);
        float leak = exp(-max(left, 0.0) * 3.0 / burnWidth) * (0.8 + 0.5 * sin(t));
        leak += exp(-max(right, 0.0) * 4.0 / burnWidth) * (0.9 + 0.6 * cos(t * 1.3));
        vec3 glow = vec3(1.8, 0.6 * leak, 0.22 * leak * leak) * leak;
        color += (1.0 - color) * (1.0 - exp(-glow * intensity * 0.02));
    """
), VideoFilter.FilmBurn {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_film_burn,
            help = R.string.video_filter_help_film_burn
        )

        override val parameters = structuredParameters {
            Value::intensity.int(R.string.intensity, 68, 0..100)
            Value::width.int(R.string.gmic_param_width, 34, 2..90)
        }
    }
}