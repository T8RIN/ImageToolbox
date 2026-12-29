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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.PixelMelt.Value

@FilterDefinition(group = FilterGroups.GLITCH)
internal class PixelMeltFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 point = floor(screenUV / pixel);
        vec2 band = vec2(point.x, floor((point.y + mod(point.x * 17.0, 23.0)) / max(1.0, maxDrop * 0.5)));
        vec3 h = fract((band.xyx + 1.0) * vec3(0.1031, 0.1030, 0.0973));
        h += dot(h, h.yzx + 33.33);
        float drop = floor(fract((h.x + h.y) * h.z) * maxDrop * strength + 0.5);
        color = sampleScreen(screenUV - vec2(0.0, drop * pixel.y));
    """
), VideoFilter.PixelMelt {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.pixel_melt, R.string.filter_help_pixel_melt)

        override val parameters = structuredParameters {
            Value::maxDrop.float(R.string.max_drop, 20f, 0f..250f, roundTo = 0)
            Value::strength.float(R.string.strength, 0.5f, 0f..1f, roundTo = 3)
        }
    }
}