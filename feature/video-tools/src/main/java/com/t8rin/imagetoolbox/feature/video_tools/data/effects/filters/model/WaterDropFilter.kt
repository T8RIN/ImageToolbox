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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.WaterDrop.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class WaterDropFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        vec2 center = vec2(centreX, centreY);
        vec2 p = screenUV - center;
        float distanceToCenter = length(p / pixel) * 2.0 * min(pixel.x, pixel.y);
        if (distanceToCenter < radius) {
            float wave = sin(6.2831853 * (distanceToCenter / wavelength - seconds) - radians(phase));
            float fade = smoothstep(0.0, wavelength * 0.25, distanceToCenter) * (1.0 - distanceToCenter / radius);
            float displacement = amplitude * wave * fade / max(distanceToCenter, 0.00001);
            color = sampleScreen(screenUV + p * displacement);
        }
    """
), VideoFilter.WaterDrop {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.water_drop, R.string.filter_help_water_drop)

        override val parameters = structuredParameters {
            Value::wavelength.float(R.string.wavelength, 0.1f, 0.01f..1f)
            Value::amplitude.float(R.string.amplitude, 0.05f, 0f..0.5f)
            Value::phase.float(R.string.phase, 0f, 0f..360f, roundTo = 0)
            Value::centreX.float(R.string.center_x, 0.5f, 0f..1f)
            Value::centreY.float(R.string.center_y, 0.5f, 0f..1f)
            Value::radius.float(R.string.radius, 0.5f, 0.01f..1f)
        }
    }
}