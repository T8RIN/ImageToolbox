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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LensBlur.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class LensBlurFilter(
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
        float sector = 6.2831853 / sides;
        vec3 sum = vec3(0.0);
        float weight = 0.0;
        for (int i = 0; i < 40; ++i) {
            float phase = mod(float(i) * 2.39996323, sector) - 0.5 * sector;
            vec2 offset = diskPoint(float(i), 40.0) * cos(0.5 * sector) / cos(phase);
            vec3 tap = sampleScreen(screenUV + offset * radius * pixel);
            float gain = 1.0 + bloom * max(0.0, max(max(tap.r, tap.g), tap.b) - threshold / 255.0);
            sum += tap * tap * gain;
            weight += gain;
        }
        color = sqrt(sum / weight);
    """
), VideoFilter.LensBlur {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.lens_blur, R.string.filter_help_lens_blur)

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 10f, 0f..50f, roundTo = 0)
            Value::sides.float(R.string.sides, 5f, 3f..12f, roundTo = 0)
            Value::bloom.float(R.string.bloom, 2f, 0f..10f)
            Value::threshold.float(R.string.threshold, 255f, 0f..255f, roundTo = 0)
        }
    }
}