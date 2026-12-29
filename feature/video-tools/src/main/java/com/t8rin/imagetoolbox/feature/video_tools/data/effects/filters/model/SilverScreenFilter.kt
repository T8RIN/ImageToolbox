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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SilverScreen.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class SilverScreenFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec3 warm = vec3(0.55, 0.39, 0.06);
        vec3 cool = vec3(0.1, 0.42, 0.48);
        float gray = dot(color, mix(cool, warm, 0.5 + balance * 0.005));
        float printTone = mix(gray, smoothstep(0.04, 0.96, gray), 0.68);
        color = mix(color, vec3(printTone), strength * 0.01);
    """
), VideoFilter.SilverScreen {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_silver_screen,
            help = R.string.video_filter_help_silver_screen
        )

        override val parameters = structuredParameters {
            Value::strength.int(R.string.strength, 85, 0..100)
            Value::balance.int(R.string.balance, 30, -100..100)
        }
    }
}