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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SphereLensDistortion.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class SphereLensDistortionFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 center = vec2(centerX, centerY) / pixel;
        vec2 point = floor(screenUV / pixel);
        vec2 delta = point - center;
        float limit = radius * 0.5 / min(pixel.x, pixel.y);
        float z2 = limit * limit - dot(delta, delta);
        if (z2 > 0.0) {
            vec2 incident = clamp(delta / sqrt(delta * delta + z2), -1.0, 1.0);
            vec2 angle = asin(incident) - asin(incident / refractionIndex);
            vec2 pos = point - tan(angle) * sqrt(z2);
            color = sampleScreen((pos + 0.5) * pixel);
        }
    """
), VideoFilter.SphereLensDistortion {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.sphere_lensh_distortion,
            R.string.filter_help_sphere_lensh_distortion
        )

        override val parameters = structuredParameters {
            Value::refractionIndex.float(R.string.refraction_index, 2.5f, 1f..10f)
            Value::radius.float(R.string.radius, 0.5f, 0f..1f)
            Value::centerX.float(R.string.center_x, 0.5f, 0f..1f)
            Value::centerY.float(R.string.center_y, 0.5f, 0f..1f)
        }
    }
}