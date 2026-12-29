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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SplitDiopter.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class SplitDiopterFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float distanceToSeam = abs(screenUV.x - position * 0.01);
        float edge = 1.0 - smoothstep(0.0, 0.11, distanceToSeam);
        if (edge > 0.0) {
            vec2 radius = pixel * (blurRadius * edge / (1024.0 * min(pixel.x, pixel.y)));
            vec2 direction = vec2(1.0, 0.0);
            vec3 blurred = vec3(0.0);
            for (int i = 0; i < 24; i++) {
                float r = sqrt((float(i) + 0.5) / 24.0);
                blurred += sampleScreen(screenUV + radius * direction * r);
                direction = mat2(-0.737369, 0.675490, -0.675490, -0.737369) * direction;
            }
            color = mix(color, blurred / 24.0, edge);
        }
    """
), VideoFilter.SplitDiopter {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_split_diopter,
            help = R.string.video_filter_help_split_diopter
        )

        override val parameters = structuredParameters {
            Value::blurRadius.int(R.string.blur_radius, 16, 1..64)
            Value::position.int(R.string.position, 50, 0..100)
        }
    }
}