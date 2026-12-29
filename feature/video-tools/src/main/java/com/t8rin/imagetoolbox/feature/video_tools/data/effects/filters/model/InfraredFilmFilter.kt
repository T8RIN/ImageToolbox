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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.InfraredFilm.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class InfraredFilmFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float foliage = max(color.g - 0.5 * (color.r + color.b), 0.0);
        float sky = max(color.b - color.r, 0.0);
        vec3 infrared = vec3(color.g + foliage * (0.8 + brightness * 0.04), color.r, color.g - foliage);
        infrared *= 1.0 - sky * 0.55;
        color = mix(color, clamp(infrared, 0.0, 1.0), strength * 0.01);
    """
), VideoFilter.InfraredFilm {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_infrared_film,
            help = R.string.video_filter_help_infrared_film
        )

        override val parameters = structuredParameters {
            Value::strength.int(R.string.strength, 80, 0..100)
            Value::brightness.int(R.string.brightness, 55, 0..100)
        }
    }
}