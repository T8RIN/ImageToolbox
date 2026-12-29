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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SpinFeedback.Value

@FilterDefinition(group = FilterGroups.TEMPORAL)
internal class SpinFeedbackFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    history = History.Output,
    shader = """
        if (hasPrevious) {
            float rotation = radians(flipY ? angle : -angle);
            float c = cos(rotation), s = sin(rotation);
            vec2 point = mat2(c, s, -s, c) * ((uv - 0.5) / pixel) * pixel + 0.5;
            point = 1.0 - abs(mod(point, 2.0) - 1.0);
            color = mix(color, texture2D(previous, point).rgb, trailPersistence * 0.01);
        }
    """
), VideoFilter.SpinFeedback {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_spin_feedback,
            help = R.string.video_filter_help_spin_feedback
        )

        override val parameters = structuredParameters {
            Value::trailPersistence.int(R.string.trail_persistence, 72, 0..98)
            Value::angle.int(R.string.angle, 4, -45..45)
        }
    }
}