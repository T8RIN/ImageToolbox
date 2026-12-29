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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LensGhosts.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class LensGhostsFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 p = screenUV - 0.5;
        vec3 flare = vec3(0.0);
        float limit = threshold * 0.01;
        for (int i = 0; i < 6; i++) {
            float stepIndex = float(i);
            vec2 point = -p * (0.45 + stepIndex * 0.31);
            float fade = 1.0 - smoothstep(0.32, 0.5, max(abs(point.x), abs(point.y)));
            vec3 reflection = sampleScreen(0.5 + point);
            float light = dot(reflection, vec3(0.2126, 0.7152, 0.0722));
            vec3 tint = 0.64 + 0.36 * cos(stepIndex * 2.3 + vec3(0.0, 2.1, 4.2));
            flare += reflection * tint * fade * smoothstep(limit, limit + 0.18, light);
        }
        color += (1.0 - color) * (1.0 - exp(-flare * intensity * 0.004));
    """
), VideoFilter.LensGhosts {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_lens_ghosts,
            help = R.string.video_filter_help_lens_ghosts
        )

        override val parameters = structuredParameters {
            Value::intensity.int(R.string.intensity, 60, 0..100)
            Value::threshold.int(R.string.threshold, 55, 5..95)
        }
    }
}