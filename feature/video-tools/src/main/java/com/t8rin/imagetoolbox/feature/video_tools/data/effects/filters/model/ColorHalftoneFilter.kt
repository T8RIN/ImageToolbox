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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ColorHalftone.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class ColorHalftoneFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        float screenDot(vec2 point, float angle, vec3 channel) {
            float a = radians(angle);
            mat2 rotation = mat2(cos(a), -sin(a), sin(a), cos(a));
            float halfGrid = radius * 1.414;
            float size = 2.0 * halfGrid;
            vec2 rotated = rotation * point;
            vec2 grid = rotated - mod(rotated - halfGrid, size) + halfGrid;
            float factor = 1.0;
            for (int i = 0; i < 5; ++i) {
                vec2 offset = i == 0 ? vec2(0.0) : i == 1 ? vec2(-1.0, 0.0)
                            : i == 2 ? vec2(1.0, 0.0) : i == 3 ? vec2(0.0, -1.0) : vec2(0.0, 1.0);
                vec2 center = (grid + offset * size) * rotation;
                float tone = dot(sampleScreen((floor(center) + 0.5) * pixel), channel);
                float ink = (1.0 - tone * tone) * halfGrid * 1.414;
                float d = distance(point, center);
                factor = min(factor, 1.0 - smoothstep(d, d + 1.0, ink));
            }
            return floor(factor * 255.0) / 255.0;
        }
    """,
    shader = """
        if (radius > 0.0) {
            vec2 point = floor(screenUV / pixel);
            color = vec3(
                screenDot(point, cyan, vec3(1.0, 0.0, 0.0)),
                screenDot(point, magenta, vec3(0.0, 1.0, 0.0)),
                screenDot(point, yellow, vec3(0.0, 0.0, 1.0))
            );
        }
    """
), VideoFilter.ColorHalftone {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.color_halftone, R.string.filter_help_color_halftone)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 2f, 0f..50f)
            Value::cyan.float(R.string.cyan, 108f, 0f..360f, roundTo = 0)
            Value::magenta.float(R.string.magenta, 162f, 0f..360f, roundTo = 0)
            Value::yellow.float(R.string.yellow, 90f, 0f..360f, roundTo = 0)
        }
    }
}