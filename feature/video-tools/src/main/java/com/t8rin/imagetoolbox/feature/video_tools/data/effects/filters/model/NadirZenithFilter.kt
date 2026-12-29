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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.NadirZenith.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class NadirZenithFilter(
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
        const float PI = 3.14159265359;
        vec2 p = (screenUV - 0.5 * pixel) / max(1.0 - pixel, pixel) - 0.5;
        p.x *= 2.0;
        if (mode == 0.0) {
            float pole = p.x < 0.0 ? 1.0 : -1.0;
            p.x += 0.5 * pole;
            float r = length(p);
            float longitude = r > 0.0 ? atan(p.x, -p.y * pole) : 0.0;
            float latitude = r > 0.0 ? pole * atan(1.0, 2.0 * r) : 0.0;
            vec2 coord = 0.5 + vec2(longitude * 0.5, latitude) / PI;
            color = sampleScreen((floor(coord / pixel) + 0.5) * pixel);
        } else {
            color = vec3(0.0);
            if (abs(p.y) > 0.125) {
                float pole = sign(p.y);
                float r = 0.5 / tan(abs(p.y) * PI);
                vec2 polar = vec2(sin(p.x * PI), -pole * cos(p.x * PI)) * r;
                if (abs(polar.x) <= 0.5) {
                    vec2 coord = 0.5 + vec2(0.5 * polar.x - 0.25 * pole, polar.y);
                    color = sampleFrame((floor(coord / pixel) + 0.5) * pixel);
                }
            }
        }
    """
), VideoFilter.NadirZenith {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_equirectangular_projection,
            help = R.string.filter_help_gmic_filter_equirectangular_projection
        )

        override val parameters = structuredParameters {
            Value::mode.int(default = 0, range = 0..1)
        }
    }
}