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
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.PolarCoordinatesType
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.label
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.PolarCoordinates.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class PolarCoordinatesFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 p = (screenUV - 0.5) / pixel;
        float radius = 0.5 / min(pixel.x, pixel.y);
        vec2 coord;
        if (type < 0.5) {
            float theta = dot(p, p) > 0.0 ? atan(p.x, -p.y) : 0.0;
            coord = vec2(1.0 - fract(theta / 6.2831853), length(p) / radius);
        } else if (type < 1.5) {
            float theta = screenUV.x * 6.2831853;
            coord = 0.5 - vec2(sin(theta), cos(theta)) * radius * screenUV.y * pixel;
        } else {
            coord = 0.5 + 0.25 * p / (pixel * max(dot(p, p), 0.0001));
        }
        color = sampleScreen(coord);
    """
), VideoFilter.PolarCoordinates {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.polar_coordinates, R.string.filter_help_polar_coordinates)

        override val parameters = structuredParameters {
            Value::type.enum(label = { it.label }) { PolarCoordinatesType.RECT_TO_POLAR }
        }
    }
}