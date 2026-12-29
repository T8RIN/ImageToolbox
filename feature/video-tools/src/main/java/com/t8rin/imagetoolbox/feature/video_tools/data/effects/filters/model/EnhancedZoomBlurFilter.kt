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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.EnhancedZoomBlur.Value

@FilterDefinition(group = FilterGroups.BLUR)
internal class EnhancedZoomBlurFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 delta = screenUV - vec2(centerX, centerY);
        float a = radians(angle);
        vec2 dir = mat2(cos(a), sin(a), -sin(a), cos(a)) * (delta / pixel);
        vec2 stepSize = dir * pixel * strength * max(pixel.x, pixel.y);
        vec3 sum = color;
        float total = 1.0;
        for (int i = 1; i <= 16; ++i) {
            float t = float(i) * min(radius, 3.0 * sigma) / 16.0;
            float weight = exp(-0.5 * t * t / (sigma * sigma));
            sum += (sampleScreen(screenUV + t * stepSize) + sampleScreen(screenUV - t * stepSize)) * weight;
            total += 2.0 * weight;
        }
        color = sum / total;
    """
), VideoFilter.EnhancedZoomBlur {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.enhanced_zoom_blur, R.string.filter_help_enhanced_zoom_blur)

        override val parameters = structuredParameters {
            Value::radius.int(R.string.radius, 25, 1..100)
            Value::sigma.float(R.string.sigma, 5f, 1f..100f)
            Value::centerX.float(R.string.blur_center_x, 0.5f, 0f..1f)
            Value::centerY.float(R.string.blur_center_y, 0.5f, 0f..1f)
            Value::strength.float(R.string.strength, 1f, 0f..3f)
            Value::angle.float(R.string.angle, 135f, 0f..360f, 0)
        }
    }
}