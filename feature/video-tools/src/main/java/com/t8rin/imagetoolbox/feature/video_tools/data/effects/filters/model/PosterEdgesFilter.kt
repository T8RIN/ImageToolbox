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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.PosterEdges.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class PosterEdgesFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 line = pixel / (860.0 * min(pixel.x, pixel.y));
        vec3 gx = sampleAt(uv + vec2(line.x, 0.0)) - sampleAt(uv - vec2(line.x, 0.0));
        vec3 gy = sampleAt(uv + vec2(0.0, line.y)) - sampleAt(uv - vec2(0.0, line.y));
        float edge = sqrt(dot(gx * gx + gy * gy, vec3(0.2126, 0.7152, 0.0722)));
        float limit = threshold * threshold * 0.00004;
        float contour = smoothstep(limit, limit + 0.08, edge);
        vec3 stepped = color * max(levels, 1.0);
        vec3 bands = floor(stepped) + smoothstep(0.42, 0.58, fract(stepped));
        vec3 paint = levels > 0.0 ? bands / max(levels, 1.0) : color;
        color = paint * (1.0 - 0.75 * contour);
    """
), VideoFilter.PosterEdges {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_poster_edges,
            help = R.string.video_filter_help_poster_edges
        )

        override val parameters = structuredParameters {
            Value::threshold.int(R.string.threshold, 60, 0..100)
            Value::levels.int(R.string.levels, 5, 0..15)
        }
    }
}