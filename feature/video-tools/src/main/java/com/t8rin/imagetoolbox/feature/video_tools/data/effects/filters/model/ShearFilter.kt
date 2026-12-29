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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Shear.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class ShearFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec3 sampleFrame(vec2 p) {
            vec2 coverage = clamp(min(p, 1.0 - p) / pixel + 0.5, 0.0, 1.0);
            return sampleScreen(p) * coverage.x * coverage.y;
        }
    """,
    shader = """
        vec2 extent = 1.0 / pixel;
        vec2 angles = radians(vec2(xAngle, yAngle));
        vec2 p = screenUV * extent - 0.5;
        vec2 origin = extent.yx * sin(angles) * 0.5;
        if (resize > 0.5) {
            vec2 shift = tan(angles);
            float width = extent.x + extent.y * abs(shift.x);
            origin = shift * vec2(extent.y, width);
            origin = clamp(origin, -extent * 0.5, extent * 0.5);
        }
        color = sampleFrame(screenUV + (p.yx * sin(angles) - origin) * pixel);
    """
), VideoFilter.Shear {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.shear, R.string.filter_help_shear)

        override val parameters = structuredParameters {
            Value::xAngle.float(R.string.x_angle, 15f, -89f..89f, 0)
            Value::yAngle.float(R.string.y_angle, 0f, -89f..89f, 0)
            Value::resize.boolean(R.string.resize, true)
        }
    }
}