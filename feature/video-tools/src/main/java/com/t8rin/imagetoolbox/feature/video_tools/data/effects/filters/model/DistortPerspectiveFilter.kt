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

import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.control
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.DistortPerspective.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class DistortPerspectiveFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 p = screenUV;
        if (clip < 0.5) {
            vec2 first = min(min(topLeft, topRight), min(bottomLeft, bottomRight));
            vec2 last = max(max(topLeft, topRight), max(bottomLeft, bottomRight));
            p = mix(first, last, p);
        }
        vec2 x = topRight - bottomRight;
        vec2 y = bottomLeft - bottomRight;
        vec2 delta = topLeft - topRight + bottomRight - bottomLeft;
        vec3 weights = cross(vec3(x.x, y.x, -delta.x), vec3(x.y, y.y, -delta.y));
        vec2 u = (topRight - topLeft) * weights.z + (topRight - p) * weights.x;
        vec2 v = (bottomLeft - topLeft) * weights.z + (bottomLeft - p) * weights.y;
        vec2 w = (topLeft - p) * weights.z;
        vec3 inversePoint = cross(vec3(u.x, v.x, w.x), vec3(u.y, v.y, w.y));
        if (abs(inversePoint.z) > 0.0000001) {
            vec2 coord = inversePoint.xy / inversePoint.z;
            color = all(lessThanEqual(abs(coord - 0.5), vec2(0.5))) ? sampleScreen(coord) : vec3(0.0);
        }
    """
), VideoFilter.DistortPerspective {

    companion object : Filter.Schema.Custom<Value> {
        override val info =
            FilterInfo(R.string.distort_perspective, R.string.filter_help_distort_perspective)

        override val parameters = structuredParameters {
            Value::topLeft.point(control(R.string.top_left, 0f..1f)) { OffsetModel(0.2f, 0f) }
            Value::topRight.point(control(R.string.top_right, 0f..1f)) { OffsetModel(0.8f, 0f) }
            Value::bottomLeft.point(control(R.string.bottom_left, 0f..1f)) { OffsetModel(0f, 1f) }
            Value::bottomRight.point(control(R.string.bottom_right, 0f..1f)) { OffsetModel(1f, 1f) }
            Value::clip.boolean(R.string.clip, false)
        }
    }
}