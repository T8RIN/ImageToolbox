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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Saturation.Value

@FilterDefinition(group = FilterGroups.COLOR)
internal class SaturationFilter(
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

        vec3 acesHill(vec3 linearRgb) {
            mat3 inputMatrix = mat3(
                0.59719, 0.07600, 0.02840,
                0.35458, 0.90834, 0.13383,
                0.04823, 0.01566, 0.83777
            );
            mat3 outputMatrix = mat3(
                 1.60475, -0.10208, -0.00327,
                -0.53108,  1.10813, -0.07276,
                -0.07367, -0.00605,  1.07602
            );
            vec3 x = inputMatrix * linearRgb;
            vec3 fitted = (x * (x + 0.0245786) - 0.000090537) / (x * (0.983729 * x + 0.4329510) + 0.238081);
            return outputMatrix * fitted;
        }
    """,
    shader = """
        mat3 rgbToLms = mat3(
            0.41222147, 0.21190350, 0.08830246,
            0.53633254, 0.68069955, 0.28171884,
            0.05144599, 0.10739696, 0.62997870
        );
        mat3 lmsToRgb = mat3(
             4.07674166, -1.26843800, -0.00419609,
            -3.30771159,  2.60975740, -0.70341861,
             0.23096993, -0.34131940,  1.70761470
        );
        vec3 lms = pow(rgbToLms * toLinear(color), vec3(1.0 / 3.0));
        float lightness = dot(lms, vec3(0.21045426, 0.79361779, -0.00407205));
        lms = mix(vec3(lightness), lms, strength);
        vec3 adjusted = lmsToRgb * (lms * lms * lms);
        if (enableTonemapping > 0.5) adjusted = acesHill(adjusted);
        color = toSrgb(clamp(adjusted, 0.0, 1.0));
    """
), VideoFilter.Saturation {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.saturation, R.string.filter_help_saturation)

        override val parameters = structuredParameters {
            Value::strength.float(R.string.strength, 2f, 0f..2f)
            Value::enableTonemapping.boolean(R.string.enable_tonemapping, true)
        }
    }
}