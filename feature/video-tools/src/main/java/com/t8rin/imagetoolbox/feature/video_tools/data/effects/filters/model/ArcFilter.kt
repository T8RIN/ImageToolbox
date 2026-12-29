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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Arc.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class ArcFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 p = (screenUV - vec2(centreX, centreY)) / pixel;
        float theta = dot(p, p) > 0.0 ? atan(-p.y, -p.x) : 0.0;
        float unit = 2.0 * min(pixel.x, pixel.y);
        float distanceToCenter = length(p) * unit;
        float arc = mod(theta + radians(angle), 6.2831853);
        vec2 coord = vec2(arc / max(radians(spreadAngle), 0.00001),
            1.0 - (distanceToCenter - radius) / max(height, 0.00001));
        float edge = min(distanceToCenter - radius, radius + height - distanceToCenter);
        float coverage = clamp(edge / unit + 0.5, 0.0, 1.0);
        color = coord.x <= 1.0 ? sampleScreen(coord) * coverage : vec3(0.0);
    """
), VideoFilter.Arc {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.arc, R.string.filter_help_arc)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 0.2f, 0f..1f)
            Value::height.float(R.string.just_size, 0.3f, 0f..1f)
            Value::angle.float(R.string.angle, 0f, 0f..360f)
            Value::spreadAngle.float(R.string.spread_angle, 360f, 0f..360f)
            Value::centreX.float(R.string.center_x, 0.5f, 0f..1f)
            Value::centreY.float(R.string.center_y, 0.5f, 0f..1f)
        }
    }
}