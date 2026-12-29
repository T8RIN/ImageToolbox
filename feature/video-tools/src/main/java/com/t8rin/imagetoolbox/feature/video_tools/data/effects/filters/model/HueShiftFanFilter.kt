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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.HueShiftFan.Value

@FilterDefinition(group = FilterGroups.COLOR)
internal class HueShiftFanFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        vec2 rotatePoint(vec2 point, float angle) {
            float c = cos(angle), s = sin(angle);
            return mat2(c, s, -s, c) * point;
        }

        vec2 toField(vec2 uv) {
            vec2 point = (floor(uv / pixel) + 0.5) * pixel;
            vec2 aspect = max(pixel.x, pixel.y) / pixel;
            return rotatePoint((point - 0.5 - vec2(offsetX, offsetY)) * aspect, -radians(rotation)) / scale;
        }

        float angleOf(vec2 point) {
            return dot(point, point) < 0.00000001 ? 0.0 : atan(point.y, point.x);
        }

        vec3 shiftedHue(vec3 color, float offset) {
            float high = max(max(color.r, color.g), color.b);
            float low = min(min(color.r, color.g), color.b);
            float delta = high - low;
            if (delta < 0.00001) return color;
            float hue;
            if (high == color.r) hue = (color.g - color.b) / delta;
            else if (high == color.g) hue = (color.b - color.r) / delta + 2.0;
            else hue = (color.r - color.g) / delta + 4.0;
            hue = hue / 6.0 + offset * intensity + hueOffset;
            vec3 wave = abs(fract(hue + vec3(0.0, 0.6666667, 0.3333333)) * 6.0 - 3.0);
            return high * mix(vec3(1.0), clamp(wave - 1.0, 0.0, 1.0), min(1.0, delta / high * saturation));
        }
    """,
    shader = """
        color = shiftedHue(color, angleOf(toField(screenUV)) / 6.2831853);
    """
), VideoFilter.HueShiftFan {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.hue_shift_fan, R.string.filter_help_hue_shift_fan)

        override val parameters = structuredParameters {
            Value::intensity.float(R.string.texture_intensity, 2f, -10f..10f, roundTo = 3)
            Value::saturation.float(R.string.saturation, 1f, 0f..2f, roundTo = 3)
            Value::hueOffset.float(R.string.hue, 0f, -1f..1f, roundTo = 3)
            Value::offsetX.float(R.string.offset_x, 0f, -1f..1f, roundTo = 3)
            Value::offsetY.float(R.string.offset_y, 0f, -1f..1f, roundTo = 3)
            Value::scale.float(R.string.scale, 1f, 0.05f..8f, roundTo = 3)
            Value::rotation.float(R.string.rotation, 0f, -180f..180f, roundTo = 3)
        }
    }
}