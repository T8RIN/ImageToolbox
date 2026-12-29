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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.StereographicProjection.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class StereographicProjectionFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 p = (screenUV - 0.5) * max(pixel.x, pixel.y) / pixel;
        float theta = dot(p, p) > 0.0 ? atan(p.x, -p.y) : 0.0;
        float longitude = fract(0.5 + (theta + radians(angle)) / 6.2831853);
        float latitude = 1.0 - 2.0 * atan(length(p) / (radius * 0.005)) / 3.1415927;
        color = sampleScreen(vec2(longitude, latitude));
    """
), VideoFilter.StereographicProjection {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_stereographic_projection,
            help = R.string.video_filter_help_stereographic_projection
        )

        override val parameters = structuredParameters {
            Value::radius.int(R.string.radius, 60, 10..150)
            Value::angle.int(R.string.angle, 0, -180..180)
        }
    }
}