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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Cutout.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class CutoutFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 stride = pixel * edgeSimplicity / (2560.0 * min(pixel.x, pixel.y));
        vec3 paint = vec3(0.0);
        float total = 0.0;
        for (int y = -2; y <= 2; y++) {
            for (int x = -2; x <= 2; x++) {
                vec3 rgb = sampleAt(uv + vec2(float(x), float(y)) * stride);
                vec3 delta = rgb - color;
                float weight = 1.0 / (1.0 + 12.0 * dot(delta, delta));
                paint += weight * rgb;
                total += weight;
            }
        }
        paint /= total;
        float tone = dot(paint, vec3(0.2126, 0.7152, 0.0722));
        float layer = (floor(min(0.9999, tone) * levels) + 0.5) / levels;
        vec3 tint = floor((paint - tone) * levels + 0.5) / levels;
        color = layer + tint;
    """
), VideoFilter.Cutout {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_cutout,
            help = R.string.video_filter_help_cutout
        )

        override val parameters = structuredParameters {
            Value::levels.int(R.string.levels, 4, 2..32)
            Value::edgeSimplicity.int(R.string.gmic_param_edge_simplicity, 5, 0..30)
        }
    }
}