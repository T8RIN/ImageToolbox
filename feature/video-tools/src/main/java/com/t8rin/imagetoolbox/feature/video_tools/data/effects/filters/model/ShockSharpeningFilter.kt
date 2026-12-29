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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ShockSharpening.Value
import com.t8rin.opencv_tools.photo_filters.ShockSharpening

@FilterDefinition(group = FilterGroups.ENHANCEMENT)
internal class ShockSharpeningFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 dx = vec2(pixel.x * smoothing, 0.0);
        vec2 dy = vec2(0.0, pixel.y * smoothing);
        vec3 left = sampleAt(uv - dx), right = sampleAt(uv + dx);
        vec3 up = sampleAt(uv - dy), down = sampleAt(uv + dy);
        vec3 low = min(min(left, right), min(up, down));
        vec3 high = max(max(left, right), max(up, down));
        vec3 laplacian = left + right + up + down - 4.0 * color;
        vec3 gradient = sqrt((right-left)*(right-left) + (up-down)*(up-down)) * 0.5;
        for (int i = 0; i < 40; ++i) {
            if (float(i) >= iterations) break;
            color = clamp(color - sign(laplacian) * gradient * strength * 0.09, low, high);
            laplacian = left + right + up + down - 4.0 * color;
        }
    """
), VideoFilter.ShockSharpening {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.shock_sharpening,
            R.string.filter_help_shock_sharpening
        )

        override val parameters = structuredParameters {
            Value::iterations.int(R.string.iterations, 12, 1..40)
            Value::smoothing.float(R.string.smoothing, 1f, 0.3f..3f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}