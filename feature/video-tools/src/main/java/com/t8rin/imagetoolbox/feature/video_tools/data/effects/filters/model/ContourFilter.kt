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

import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Contour.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class ContourFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value, Value::color to "filterColor"),
    functions = """
        float brightness(vec2 p) {
            return floor(dot(sampleScreen(p), vec3(85.0)) + 0.001);
        }
    """,
    shader = """
        if (levels > 1.0 && all(greaterThan(screenUV, pixel)) && all(lessThan(screenUV, 1.0 - pixel))) {
            vec4 tones = vec4(
                brightness(screenUV - pixel),
                brightness(screenUV - vec2(0.0, pixel.y)),
                brightness(screenUV - vec2(pixel.x, 0.0)),
                brightness(screenUV)
            );
            float shift = floor(offset * 256.0 / levels);
            vec4 bins = floor((tones + shift) * levels / 256.0);
            vec4 values = clamp(floor(255.0 * bins / (levels - 1.0) - shift), 0.0, 255.0);
            if (any(notEqual(values.xyz, values.www))) {
                vec4 differences = abs(tones.xxyz - tones.yzww);
                float strength = floor(scale * dot(differences, vec4(1.0)));
                color = mix(color, filterColor.rgb, filterColor.a * min(1.0, strength / 255.0));
            }
        }
    """
), VideoFilter.Contour {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.contour, R.string.filter_help_contour)

        override val parameters = structuredParameters {
            Value::levels.float(R.string.levels, 5f, 0f..50f)
            Value::scale.float(R.string.scale, 1f, 0f..1f, roundTo = 0)
            Value::offset.float(R.string.offset, 0f, 0f..255f, roundTo = 0)
            Value::color.color(R.string.color, ColorModel(0xFF000000.toInt()), allowAlpha = true)
        }
    }
}