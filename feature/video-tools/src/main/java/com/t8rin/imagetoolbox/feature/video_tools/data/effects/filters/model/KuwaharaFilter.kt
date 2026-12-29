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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Kuwahara.Value

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class KuwaharaFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float best = 4.0;
        for (int q = 0; q < 4; ++q) {
            vec2 signQ = vec2(mod(float(q), 2.0), floor(float(q) / 2.0)) * 2.0 - 1.0;
            vec3 sum = vec3(0.0);
            vec3 squares = vec3(0.0);
            for (int i = 0; i < 4; ++i) {
                for (int j = 0; j < 4; ++j) {
                    vec2 offset = vec2(float(i), float(j)) * (radius / 3.0);
                    vec3 tap = sampleScreen(screenUV + offset * pixel * signQ);
                    sum += tap;
                    squares += tap * tap;
                }
            }
            vec3 mean = sum / 16.0;
            float variance = dot(abs(squares / 16.0 - mean * mean), vec3(1.0));
            if (variance < best) {
                color = mean;
                best = variance;
            }
        }
    """
), VideoFilter.Kuwahara {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.kuwahara, R.string.filter_help_kuwahara)

        override val parameters = structuredParameters {
            Value::radius.float(default = 9f, range = 0f..10f, roundTo = 0)
        }
    }
}