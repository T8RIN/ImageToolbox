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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.CrtCurvature.Value

@FilterDefinition(group = FilterGroups.GLITCH)
internal class CrtCurvatureFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 size = floor(1.0 / pixel + 0.5);
        vec2 center = size * 0.5;
        vec2 point = floor(screenUV * size) - center;
        float curve = curvature * 0.45;
        float scale = 1.0 - curve * 0.2;
        vec2 p = (point / center) * scale;
        vec2 source = center + point * scale / (1.0 - curve * dot(p, p));
        vec2 coord = (clamp(floor(source), vec2(0.0), size - 1.0) + 0.5) * pixel;
        vec2 delta = vec2(floor(chroma * size.x) * pixel.x, 0.0);
        color = vec3(sampleScreen(coord - delta).r, sampleScreen(coord).g, sampleScreen(coord + delta).b);
        float light = 1.0 - vignette * dot(point, point) / dot(center, center);
        color = floor(color * (255.0 * light) + 0.0001) / 255.0;
    """
), VideoFilter.CrtCurvature {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.crt_curvature, R.string.filter_help_crt_curvature)

        override val parameters = structuredParameters {
            Value::curvature.float(R.string.curvature, 0.25f, -1f..1f, roundTo = 3)
            Value::vignette.float(R.string.vignette, 0.65f, 0f..1f, roundTo = 3)
            Value::chroma.float(R.string.chroma, 0.015f, 0f..1f, roundTo = 3)
        }
    }
}