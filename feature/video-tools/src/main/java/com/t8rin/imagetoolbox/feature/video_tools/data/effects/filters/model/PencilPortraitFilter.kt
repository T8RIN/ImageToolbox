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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.PencilPortrait.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class PencilPortraitFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float radiansAngle = radians(angle);
        vec2 axis = vec2(cos(radiansAngle), sin(radiansAngle));
        vec2 across = vec2(-axis.y, axis.x);
        vec2 point = screenUV * (min(pixel.x, pixel.y) / pixel) * 1024.0;
        vec2 cell = vec2(dot(point, axis) / max(1.0, strokeLength), dot(point, across) * 0.54);
        vec2 grid = floor(cell);
        vec4 indices = vec4(0.0, 1.0, 73.0, 74.0) + dot(grid, vec2(1.0, 73.0));
        vec4 grain = fract(sin(indices) * 43758.5453);
        vec2 local = smoothstep(0.0, 1.0, fract(cell));
        vec2 row = mix(grain.xz, grain.yw, local.x);
        float graphite = mix(row.x, row.y, local.y);
        vec2 blurStep = pixel / (400.0 * min(pixel.x, pixel.y));
        vec2 dx = vec2(blurStep.x, 0.0);
        vec2 dy = vec2(0.0, blurStep.y);
        vec3 softened = 4.0 * color;
        softened += 2.0 * (sampleAt(uv + dx) + sampleAt(uv - dx) + sampleAt(uv + dy) + sampleAt(uv - dy));
        softened += sampleAt(uv + dx + dy) + sampleAt(uv + dx - dy);
        softened += sampleAt(uv - dx + dy) + sampleAt(uv - dx - dy);
        softened *= 0.0625;
        float average = dot(softened, vec3(0.2126, 0.7152, 0.0722));
        float contour = max(0.0, average - luma);
        float shading = (1.0 - luma) * (1.25 - graphite) + 2.5 * contour;
        color = mix(vec3(0.99, 0.98, 0.955), vec3(0.10, 0.097, 0.099), clamp(shading, 0.0, 1.0));
    """
), VideoFilter.PencilPortrait {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_pencil_portrait,
            help = R.string.video_filter_help_pencil_portrait
        )

        override val parameters = structuredParameters {
            Value::strokeLength.int(R.string.gmic_param_stroke_length, 30, 0..500)
            Value::angle.int(R.string.angle, 120, 0..180)
        }
    }
}