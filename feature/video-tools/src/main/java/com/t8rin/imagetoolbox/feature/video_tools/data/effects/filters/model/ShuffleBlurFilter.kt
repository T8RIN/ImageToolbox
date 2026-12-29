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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ShuffleBlur.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class ShuffleBlurFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 scatter(vec2 p) {
            vec3 h = fract(p.xyx * vec3(0.1031, 0.1030, 0.0973));
            h += dot(h, h.yzx + 33.33);
            return fract((h.xx + h.yz) * h.zy) * 2.0 - 1.0;
        }
    """,
    shader = """
        vec2 p = floor(screenUV / pixel);
        vec3 sum = color;
        float count = 1.0;
        for (int i = 0; i < 16; ++i) {
            vec2 d = scatter(p + float(i) * 17.0);
            vec3 tap = sampleScreen(screenUV + radius * pixel * d);
            float delta = dot(tap - color, vec3(0.2126, 0.7152, 0.0722));
            if (delta <= threshold) {
                sum += tap;
                count += 1.0;
            }
        }
        color = sum / count;
    """
), VideoFilter.ShuffleBlur {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.shuffle_blur, R.string.filter_help_shuffle_blur)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 35f, 0f..70f, roundTo = 0)
            Value::threshold.float(R.string.threshold, 1f, -1f..1f)
        }
    }
}