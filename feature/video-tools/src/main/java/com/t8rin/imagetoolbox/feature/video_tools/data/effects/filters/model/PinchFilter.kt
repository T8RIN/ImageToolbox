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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Pinch.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class PinchFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 center = vec2(centreX, centreY) / pixel;
        vec2 point = floor(screenUV / pixel);
        vec2 delta = point - center;
        float limit = radius == 0.0 ? min(center.x, center.y) : radius * 0.5 / min(pixel.x, pixel.y);
        float distancePx = length(delta);
        if (distancePx > 0.0 && distancePx < limit) {
            float ratio = distancePx / limit;
            float factor = pow(sin(1.57079633 * ratio), -amount);
            float a = radians(angle) * (1.0 - ratio) * (1.0 - ratio);
            vec2 pos = mat2(cos(a), sin(a), -sin(a), cos(a)) * delta * factor;
            color = sampleScreen((center + pos + 0.5) * pixel);
        }
    """
), VideoFilter.Pinch {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.whirl_and_pinch, R.string.filter_help_whirl_and_pinch)

        override val parameters = structuredParameters {
            Value::angle.float(R.string.angle, 15f, 0f..360f, roundTo = 0)
            Value::centreX.float(R.string.center_x, 0.5f, 0f..1f)
            Value::centreY.float(R.string.center_y, 0.5f, 0f..1f)
            Value::radius.float(R.string.radius, 1f, 0f..2f)
            Value::amount.float(R.string.amount, 0.5f, -1f..1f)
        }
    }
}