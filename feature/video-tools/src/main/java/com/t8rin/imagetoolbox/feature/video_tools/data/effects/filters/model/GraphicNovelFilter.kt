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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.GraphicNovel.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class GraphicNovelFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 line = pixel * edgeThickness / (1024.0 * min(pixel.x, pixel.y));
        vec3 gx = sampleAt(uv + vec2(line.x, 0.0)) - sampleAt(uv - vec2(line.x, 0.0));
        vec3 gy = sampleAt(uv + vec2(0.0, line.y)) - sampleAt(uv - vec2(0.0, line.y));
        float edge = sqrt(dot(gx * gx + gy * gy, vec3(0.2126, 0.7152, 0.0722)));
        vec2 blurStep = pixel / (780.0 * min(pixel.x, pixel.y));
        vec2 dx = vec2(blurStep.x, 0.0);
        vec2 dy = vec2(0.0, blurStep.y);
        vec3 softened = 4.0 * color;
        softened += 2.0 * (sampleAt(uv + dx) + sampleAt(uv - dx) + sampleAt(uv + dy) + sampleAt(uv - dy));
        softened += sampleAt(uv + dx + dy) + sampleAt(uv + dx - dy);
        softened += sampleAt(uv - dx + dy) + sampleAt(uv - dx - dy);
        softened *= 0.0625;
        vec3 paint = clamp(mix(vec3(luma), softened, 1.35), 0.0, 1.0);
        if (posterization > 0.0) paint = floor(paint * posterization + 0.5) / posterization;
        vec2 point = screenUV * (min(pixel.x, pixel.y) / pixel) * 160.0;
        vec2 dotCell = fract(vec2(point.x - point.y, point.x + point.y)) - 0.5;
        float dots = 1.0 - smoothstep(0.18, 0.32, length(dotCell));
        float outline = smoothstep(0.09, 0.20, edge);
        float shade = (1.0 - smoothstep(0.18, 0.6, luma)) * dots * 0.7;
        color = mix(paint, vec3(0.045, 0.035, 0.065), max(outline, shade));
    """
), VideoFilter.GraphicNovel {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_graphic_novel,
            help = R.string.video_filter_help_graphic_novel
        )

        override val parameters = structuredParameters {
            Value::edgeThickness.int(R.string.gmic_param_edge_thickness, 1, 0..5)
            Value::posterization.int(R.string.gmic_param_posterization, 7, 0..15)
        }
    }
}