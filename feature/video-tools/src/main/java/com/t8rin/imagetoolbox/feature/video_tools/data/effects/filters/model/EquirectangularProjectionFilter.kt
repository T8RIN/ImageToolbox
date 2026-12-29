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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.EquirectangularProjection.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class EquirectangularProjectionFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 plane = (screenUV * 2.0 - 1.0) * (pixel.x / pixel) * tan(radians(fov) * 0.5);
        float longitude = atan(plane.x) + radians(angle);
        float latitude = atan(plane.y, sqrt(1.0 + plane.x * plane.x));
        color = sampleScreen(vec2(fract(0.5 + longitude / 6.2831853), 0.5 + latitude / 3.1415927));
    """
), VideoFilter.EquirectangularProjection {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.panorama,
            help = R.string.video_filter_help_equirectangular_projection
        )

        override val parameters = structuredParameters {
            Value::fov.int(R.string.gmic_param_fov, 95, 30..160)
            Value::angle.int(R.string.angle, 0, -180..180)
        }
    }
}