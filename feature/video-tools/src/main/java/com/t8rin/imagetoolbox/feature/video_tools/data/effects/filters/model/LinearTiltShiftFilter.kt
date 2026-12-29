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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LinearTiltShift.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class LinearTiltShiftFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 diskPoint(float index, float count) {
            float angle = index * 2.39996323;
            return vec2(cos(angle), sin(angle)) * sqrt((index + 0.5) / count);
        }
    """,
    shader = """
        vec2 delta = (screenUV - vec2(anchorX, anchorY)) * max(pixel.x, pixel.y) / pixel;
        float height = abs(dot(delta, vec2(-sin(radians(angle)), cos(radians(angle)))));
        float defocus = smoothstep(holeRadius, holeRadius + 0.2, height);
        if (defocus > 0.0) {
            vec3 sum = color;
            for (int i = 0; i < 32; ++i) {
                vec2 d = diskPoint(float(i), 32.0);
                float edge = 1.0 - exp(-0.5 * blurRadius * blurRadius / (sigma * sigma));
                float r = sqrt(-2.0 * log(max(0.0001, 1.0 - dot(d, d) * edge)));
                sum += sampleScreen(screenUV + pixel * normalize(d) * (defocus * sigma * r));
            }
            color = sum / 33.0;
        }
    """
), VideoFilter.LinearTiltShift {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.linear_tilt_shift, R.string.filter_help_linear_tilt_shift)

        override val parameters = structuredParameters {
            Value::blurRadius.float(R.string.blur_radius, 25f, 1f..100f, roundTo = 0)
            Value::sigma.float(R.string.sigma, 10f, 1f..50f)
            Value::anchorX.float(R.string.center_x, 0.5f, 0f..1f)
            Value::anchorY.float(R.string.center_y, 0.5f, 0f..1f)
            Value::holeRadius.float(R.string.size, 0.2f, 0f..1f)
            Value::angle.float(R.string.angle, 45f, 0f..360f, roundTo = 0)
        }
    }
}