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

import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.uniforms
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.ShaderEffectFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.RubberStamp.Value

@FilterDefinition(group = FilterGroups.ARTISTIC)
internal class RubberStampFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 blurStep = pixel * radius / (64.0 * min(pixel.x, pixel.y));
        vec2 dx = vec2(blurStep.x, 0.0);
        vec2 dy = vec2(0.0, blurStep.y);
        vec3 softened = 4.0 * color;
        softened += 2.0 * (sampleAt(uv + dx) + sampleAt(uv - dx) + sampleAt(uv + dy) + sampleAt(uv - dy));
        softened += sampleAt(uv + dx + dy) + sampleAt(uv + dx - dy);
        softened += sampleAt(uv - dx + dy) + sampleAt(uv - dx - dy);
        softened *= 0.0625;
        float width = max(0.0001, softness * 0.5);
        float value = dot(softened, vec3(0.2126, 0.7152, 0.0722));
        color = mix(secondColor.rgb, firstColor.rgb, smoothstep(threshold - width, threshold + width, value));
    """
), VideoFilter.RubberStamp {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.rubber_stmp, R.string.filter_help_rubber_stmp)

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 0.3f, 0f..1f)
            Value::softness.float(R.string.brush_softness, 0.1f, 0f..1f)
            Value::radius.float(R.string.radius, 0.05f, 0f..2f)
            Value::firstColor.color(R.string.first_color, ColorModel(0xFF3FA08F.toInt()))
            Value::secondColor.color(R.string.second_color, ColorModel(0xFF003027.toInt()))
        }
    }
}