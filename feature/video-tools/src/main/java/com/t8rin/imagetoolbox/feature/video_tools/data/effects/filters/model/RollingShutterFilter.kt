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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.History
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.RollingShutter.Value

@FilterDefinition(group = FilterGroups.TEMPORAL)
internal class RollingShutterFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    history = History.Source,
    shader = """
        if (hasPrevious) {
            vec2 direction = vec2(sin(radians(angle)), cos(radians(angle))) / pixel;
            float progress = dot(screenUV - 0.5, direction) / (abs(direction.x) + abs(direction.y));
            color = mix(color, texture2D(previous, uv).rgb, (0.5 - progress) * strength * 0.01);
        }
    """
), VideoFilter.RollingShutter {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_rolling_shutter,
            help = R.string.video_filter_help_rolling_shutter
        )

        override val parameters = structuredParameters {
            Value::strength.int(R.string.strength, 100, 0..100)
            Value::angle.int(R.string.angle, 0, -180..180)
        }
    }
}