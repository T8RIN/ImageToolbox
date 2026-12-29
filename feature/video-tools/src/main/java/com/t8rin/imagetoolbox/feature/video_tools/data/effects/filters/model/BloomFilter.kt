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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Bloom.Value

@FilterDefinition(group = FilterGroups.LIGHT)
internal class BloomFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec3 blurred = vec3(0.0);
        vec2 dir = vec2(1.0, 0.0);
        float knee = threshold * softKnee + 0.00001;
        for (int i = 0; i < 32; i++) {
            dir = mat2(-0.73737, 0.67549, -0.67549, -0.73737) * dir;
            vec2 offset = dir * pixel * radius * sqrt((float(i) + 0.5) / 32.0);
            vec3 tap = sampleAt(uv + offset);
            float peak = max(tap.r, max(tap.g, tap.b));
            float glow = clamp(peak - threshold + knee, 0.0, 2.0 * knee);
            blurred += tap * max(glow * glow / (4.0 * knee), peak - threshold) / max(peak, 0.00001);
        }
        blurred /= 32.0;
        color = pow((color + blurred * intensity) * exp2(exposure), vec3(1.0 / max(gamma, 0.01)));
    """
), VideoFilter.Bloom {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.bloom, R.string.filter_help_bloom)

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 0.6f, 0f..1f)
            Value::intensity.float(R.string.strength, 1.5f, 0f..3f)
            Value::radius.int(R.string.radius, 25, 1..100)
            Value::softKnee.float(R.string.soft_knee, 0.5f, 0f..1f)
            Value::exposure.float(R.string.exposure, 0.02f, 0f..1f)
            Value::gamma.float(R.string.gamma, 1.1f, 0f..2f)
        }
    }
}