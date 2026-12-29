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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.CircularMirror.Value

@FilterDefinition(group = FilterGroups.GEOMETRY)
internal class CircularMirrorFilter(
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

        vec3 sampleField(vec2 point) {
            vec2 aspect = max(pixel.x, pixel.y) / pixel;
            vec2 coord = rotatePoint(point * scale, radians(rotation)) / aspect + 0.5 + vec2(offsetX, offsetY);
            return sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
        }
    """,
    shader = """
        vec2 p = toField(screenUV);
        float r = length(p);
        float target = mode < 0.5 ? radius + abs(r - radius) : max(0.0, radius - abs(r - radius));
        vec2 q = p * mix(1.0, target / max(r, 0.00001), intensity);
        color = sampleField(q);
    """
), VideoFilter.CircularMirror {

    companion object : Filter.Schema.Structured<Value> {
        override val info =
            FilterInfo(R.string.circular_mirror, R.string.filter_help_circular_mirror)

        override val parameters = structuredParameters {
            Value::intensity.float(R.string.texture_intensity, 1f, 0f..1f, roundTo = 3)
            Value::radius.float(R.string.radius, 0.3f, 0.01f..1f, roundTo = 3)
            Value::mode.int(R.string.gmic_param_mode, 0, 0..1)
            Value::offsetX.float(R.string.offset_x, 0f, -1f..1f, roundTo = 3)
            Value::offsetY.float(R.string.offset_y, 0f, -1f..1f, roundTo = 3)
            Value::scale.float(R.string.scale, 1f, 0.05f..8f, roundTo = 3)
            Value::rotation.float(R.string.rotation, 0f, -180f..180f, roundTo = 3)
        }
    }
}