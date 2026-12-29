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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LocalBinaryPattern.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class LocalBinaryPatternFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float sampleRadius = max(0.5, radius / (1024.0 * min(pixel.x, pixel.y)));
        float code = 0.0;
        for (int i = 0; i < 8; i++) {
            float angle = float(i) * 0.78539816;
            vec2 offset = sampleRadius * pixel * vec2(cos(angle), sin(angle));
            float value = dot(sampleScreen(screenUV + offset), vec3(0.2126, 0.7152, 0.0722));
            code += step(luma + tolerance, value) * exp2(float(i));
        }
        color = mix(color, vec3(code / 255.0), strength);
    """
), VideoFilter.LocalBinaryPattern {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.local_binary_pattern,
            R.string.filter_help_local_binary_pattern
        )

        override val parameters = structuredParameters {
            Value::radius.float(R.string.radius, 3f, 1f..16f)
            Value::tolerance.float(R.string.tolerance, 0.02f, 0f..0.2f, roundTo = 3)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}