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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LocalEntropyMap.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class LocalEntropyMapFilter(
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
        mat4 dark = mat4(0.0);
        mat4 light = mat4(0.0);
        for (int tap = 0; tap < 32; tap++) {
            vec2 pos = diskPoint(float(tap), 32.0) * radius;
            vec3 rgb = tap == 0 ? color : sampleScreen(screenUV + pixel * pos);
            float bin = min(bins - 1.0, floor(dot(rgb, vec3(0.2126, 0.7152, 0.0722)) * bins));
            vec4 count = 1.0 - step(0.5, abs(vec4(0.0, 1.0, 2.0, 3.0) - mod(bin, 4.0)));
            float row = floor(bin * 0.25);
            for (int i = 0; i < 4; i++) {
                if (row == float(i)) dark[i] += count;
                if (row == float(i + 4)) light[i] += count;
            }
        }
        vec4 entropy = vec4(0.0);
        for (int i = 0; i < 4; i++) {
            vec4 p = dark[i] / 32.0;
            vec4 q = light[i] / 32.0;
            entropy -= p * log2(max(p, vec4(0.03125))) + q * log2(max(q, vec4(0.03125)));
        }
        float value = dot(entropy, vec4(1.0)) / log2(bins);
        color = mix(color, vec3(min(1.0, gain * value)), strength);
    """
), VideoFilter.LocalEntropyMap {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.local_entropy_map,
            R.string.filter_help_local_entropy_map
        )

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 12f, 1f..64f)
            Value::bins.int(R.string.bins_count, 16, 4..32)
            Value::gain.float(R.string.detail_gain, 1f, 0.25f..3f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}