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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SimpleSketch.Value

@FilterDefinition(group = FilterGroups.SIMPLE)
internal class SimpleSketchFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        float sketchGray(vec3 rgb) {
            vec3 channels = floor(rgb * 255.0 + 0.5);
            return floor(dot(channels.bgr, vec3(30.0, 59.0, 11.0)) / 100.0);
        }
    """,
    shader = """
        float gray = sketchGray(color);
        float result = gray / 255.0;
        if (all(greaterThan(min(screenUV, 1.0 - screenUV), pixel))) {
            float diagonal = sketchGray(sampleScreen(screenUV + pixel));
            result = 1.0 - step(7.0, abs(gray - diagonal));
        }
        color = mix(color, vec3(result), strength * 0.01);
    """
), VideoFilter.SimpleSketch {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.simple_sketch,
            help = R.string.filter_help_simple_sketch
        )

        override val parameters = structuredParameters {
            Value::strength.int(default = 100, range = 0..100)
        }
    }
}