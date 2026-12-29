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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Ripple.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class RippleFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 point = floor(screenUV / pixel);
        vec2 shift = sin(point.yx / vec2(xWavelength, yWavelength)) * vec2(xAmplitude, yAmplitude);
        color = sampleScreen((point + shift + 0.5) * pixel);
    """
), VideoFilter.Ripple {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.ripple, R.string.filter_help_ripple)

        override val parameters = structuredParameters {
            Value::xAmplitude.float(R.string.x_amplitude, 5f, 0f..100f, roundTo = 1)
            Value::xWavelength.float(R.string.x_wavelength, 16f, 1f..200f, roundTo = 1)
            Value::yAmplitude.float(R.string.y_amplitude, 5f, 0f..100f, roundTo = 1)
            Value::yWavelength.float(R.string.y_wavelength, 16f, 1f..200f, roundTo = 1)
        }
    }
}