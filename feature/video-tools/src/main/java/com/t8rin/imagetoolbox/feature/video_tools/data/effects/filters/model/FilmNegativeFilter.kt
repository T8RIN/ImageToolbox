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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FilmNegative.Value

@FilterDefinition(group = FilterGroups.COLOR)
internal class FilmNegativeFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec3 toLinear(vec3 c) {
            return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(0.04045, c));
        }

        vec3 toSrgb(vec3 c) {
            return mix(12.92 * c, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c));
        }
    """,
    shader = """
        vec3 base = toLinear(filmBase.rgb);
        vec3 transmission = max(toLinear(color), base * exp(-densityRange));
        vec3 density = log(max(base, vec3(0.0001)) / max(transmission, vec3(0.0001)));
        vec3 positive = pow(clamp(density * exp2(exposure) / densityRange, 0.0, 1.0), vec3(contrast));
        positive = mix(positive, smoothstep(vec3(0.0), vec3(1.0), positive), toneCurve);
        color = mix(color, toSrgb(positive), strength);
    """
), VideoFilter.FilmNegative {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.film_negative, R.string.filter_help_film_negative)

        override val parameters = structuredParameters {
            Value::exposure.float(R.string.exposure, 0.65f, -3f..3f)
            Value::densityRange.float(R.string.density_range, 3f, 0.2f..6f)
            Value::contrast.float(R.string.contrast, 1f, 0.4f..2.4f)
            Value::toneCurve.float(R.string.tone_curve, 0.35f, 0f..1f)
            Value::filmBase.color(R.string.film_base_color, ColorModel(0xFFFFA352.toInt()))
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}