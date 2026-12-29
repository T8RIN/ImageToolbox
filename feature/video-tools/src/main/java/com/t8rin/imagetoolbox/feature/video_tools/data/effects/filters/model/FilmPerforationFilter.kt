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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FilmPerforation.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class FilmPerforationFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 size = 1.0 / pixel;
        float border = width * 0.01 * size.x;
        float pitch = size.y / count;
        float edge = min(screenUV.x, 1.0 - screenUV.x) * size.x;
        vec2 p = vec2(edge - border * 0.5, (fract(screenUV.y * count) - 0.5) * pitch);
        vec2 hole = vec2(min(border * 0.32, pitch * 0.36), min(border * 0.245, pitch * 0.275));
        float radius = hole.y * 0.27;
        vec2 d = abs(p) - hole + radius;
        float distanceToHole = length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - radius;
        vec3 film = mix(vec3(0.055, 0.042, 0.032), vec3(0.99, 0.95, 0.85), clamp(0.5 - distanceToHole, 0.0, 1.0));
        color = mix(color, film, clamp(border - edge + 0.5, 0.0, 1.0));
    """
), VideoFilter.FilmPerforation {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_film_perforation,
            help = R.string.video_filter_help_film_perforation
        )

        override val parameters = structuredParameters {
            Value::width.int(R.string.gmic_param_width, 7, 2..20)
            Value::count.int(R.string.procedural_count, 16, 5..48)
        }
    }
}