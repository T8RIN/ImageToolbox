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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LocalOrientation.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class LocalOrientationFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        float orientation(float x, float y) {
            if (abs(y) < 0.00001) return x < -0.00001 ? 1.0 : 0.5;
            return 0.5 + atan(y, x) / 6.28318530718;
        }
    """,
    shader = """
        vec3 gx = vec3(0.0);
        vec3 gy = vec3(0.0);
        if (smoothness == 0.0) {
            vec2 dx = vec2(pixel.x, 0.0);
            vec2 dy = vec2(0.0, pixel.y);
            gx = sampleScreen(screenUV + dx) - sampleScreen(screenUV - dx);
            gy = sampleScreen(screenUV + dy) - sampleScreen(screenUV - dy);
        } else {
            vec2 stride = pixel * smoothness * 0.01 / min(pixel.x, pixel.y);
            for (int y = -3; y <= 3; y++) {
                for (int x = -3; x <= 3; x++) {
                    vec2 pos = vec2(float(x), float(y)) * 0.75;
                    vec3 tap = sampleScreen(screenUV + pos * stride);
                    vec2 weight = pos * exp(-0.5 * dot(pos, pos));
                    gx += weight.x * tap;
                    gy += weight.y * tap;
                }
            }
        }
        vec3 angle = vec3(orientation(gx.r, gy.r), orientation(gx.g, gy.g), orientation(gx.b, gy.b));
        color = clamp((angle - minimumThreshold * 0.01) / max(0.0001, 1.0 - minimumThreshold * 0.01), 0.0, 1.0);
    """
), VideoFilter.LocalOrientation {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_local_orientation,
            help = R.string.video_filter_help_local_orientation
        )

        override val parameters = structuredParameters {
            Value::smoothness.int(R.string.gmic_param_smoothness, 0, 0..5)
            Value::minimumThreshold.int(R.string.gmic_param_minimum_threshold, 0, 0..100)
        }
    }
}