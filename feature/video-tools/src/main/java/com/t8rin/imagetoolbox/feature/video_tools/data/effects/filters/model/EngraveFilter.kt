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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Engrave.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class EngraveFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 line = pixel / (900.0 * min(pixel.x, pixel.y));
        vec3 gx = sampleAt(uv + vec2(line.x, 0.0)) - sampleAt(uv - vec2(line.x, 0.0));
        vec3 gy = sampleAt(uv + vec2(0.0, line.y)) - sampleAt(uv - vec2(0.0, line.y));
        float edge = sqrt(dot(gx * gx + gy * gy, vec3(0.2126, 0.7152, 0.0722)));
        vec2 point = screenUV * (min(pixel.x, pixel.y) / pixel);
        float phase = dot(point, vec2(0.42, 0.9075)) * density * 3.0 + 0.9 * luma;
        float groove = abs(2.0 * fract(phase) - 1.0);
        float width = min(0.48, 0.02 + 3.0 * density * min(pixel.x, pixel.y));
        float ink = smoothstep(luma - width, luma + width, groove);
        float shade = clamp(mix(1.0 - luma, ink, 0.86) + edge * edges * 0.36, 0.0, 1.0);
        vec3 paper = mix(vec3(1.0, 0.962, 0.85), color, 0.24);
        color = mix(paper, vec3(0.085, 0.058, 0.042), shade);
    """
), VideoFilter.Engrave {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_engrave,
            help = R.string.video_filter_help_engrave
        )

        override val parameters = structuredParameters {
            Value::density.int(R.string.density, 50, 0..200)
            Value::edges.int(R.string.texture_edges, 2, 0..10)
        }
    }
}