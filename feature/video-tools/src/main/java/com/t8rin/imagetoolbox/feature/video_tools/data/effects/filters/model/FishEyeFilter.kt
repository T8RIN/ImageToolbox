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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FishEye.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class FishEyeFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 p = screenUV - 0.5;
        float lensRadius = radius * 0.01 * length(0.5 / pixel);
        float distanceToCenter = length(p / pixel);
        if (distanceToCenter < lensRadius && amplitude > 0.0) {
            float radial = distanceToCenter / lensRadius;
            float angle = amplitude * 0.0065;
            float factor = tan(radial * angle) / (max(radial, 0.00001) * tan(angle));
            color = sampleScreen(0.5 + p * factor);
        }
    """
), VideoFilter.FishEye {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.gmic_filter_fish_eye,
            help = R.string.filter_help_gmic_filter_fish_eye
        )

        override val parameters = structuredParameters {
            Value::radius.int(R.string.radius, 70, 0..100)
            Value::amplitude.int(R.string.amplitude, 100, 0..200)
        }
    }
}