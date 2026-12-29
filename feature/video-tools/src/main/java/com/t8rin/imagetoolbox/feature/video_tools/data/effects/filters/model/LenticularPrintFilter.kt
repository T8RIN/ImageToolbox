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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.LenticularPrint.Value

@FilterDefinition(group = FilterGroups.DISTORTION)
internal class LenticularPrintFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 axis = vec2(cos(radians(rotation)), sin(radians(rotation)));
        float pitch = lensWidth / (720.0 * max(pixel.x, pixel.y));
        float position = dot((screenUV - 0.5) / pixel, axis) / pitch;
        float local = 2.0 * fract(position + 0.5) - 1.0;
        float normal = asin(local * 0.95);
        float incidence = radians(viewAngle) - normal;
        float bend = incidence - asin(clamp(sin(incidence) / refraction, -1.0, 1.0));
        vec2 coord = screenUV + axis * pixel * (sin(bend) * 0.75 * pitch);
        float light = normal * 2.0 - radians(viewAngle) + 0.65;
        float highlight = exp(-light * light * 9.0);
        vec3 lens = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
        lens *= 1.0 - gloss * 0.35 * local * local;
        lens += (1.0 - lens) * highlight * gloss;
        color = mix(color, lens, strength);
    """
), VideoFilter.LenticularPrint {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.lenticular_print,
            R.string.filter_help_lenticular_print
        )

        override val parameters = structuredParameters {
            Value::lensWidth.float(R.string.lens_width, 16f, 4f..64f)
            Value::viewAngle.float(R.string.view_angle, 0f, -50f..50f)
            Value::refraction.float(R.string.refraction_index, 1.5f, 1f..2.2f)
            Value::gloss.float(R.string.gloss, 0.45f, 0f..1f)
            Value::rotation.float(R.string.rotation, 0f, -90f..90f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}