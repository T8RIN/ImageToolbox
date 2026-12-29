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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.DayForNight.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class DayForNightFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        float sky = smoothstep(0.25, 0.85, luma) * smoothstep(-0.12, 0.16, color.b - color.r);
        float lights = smoothstep(0.68, 1.0, max(color.r, luma)) * highlights * 0.01;
        vec3 moonlight = mix(vec3(luma), color, 0.34) * vec3(0.30, 0.45, 0.65);
        moonlight *= (0.72 + luma * 0.28) * (1.0 - 0.55 * sky);
        color = mix(color, mix(moonlight, color, lights * (1.0 - sky)), strength * 0.01);
    """
), VideoFilter.DayForNight {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_day_for_night,
            help = R.string.video_filter_help_day_for_night
        )

        override val parameters = structuredParameters {
            Value::strength.int(R.string.strength, 80, 0..100)
            Value::highlights.int(R.string.highlights, 65, 0..100)
        }
    }
}