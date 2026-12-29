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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.PhotoelasticStress.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class PhotoelasticStressFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    shader = """
        vec2 stride = pixel * smoothing * 0.5;
        vec3 tensor = vec3(0.0);
        vec3 weights = vec3(0.2126, 0.7152, 0.0722);
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                vec2 point = screenUV + stride * vec2(float(x), float(y));
                float gx = dot(sampleScreen(point + dx) - sampleScreen(point - dx), weights);
                float gy = dot(sampleScreen(point + dy) - sampleScreen(point - dy), weights);
                float weight = (x == 0 ? 0.5 : 0.25) * (y == 0 ? 0.5 : 0.25);
                tensor += weight * vec3(gx * gx, gy * gy, gx * gy);
            }
        }
        vec2 components = vec2(tensor.x - tensor.y, 2.0 * tensor.z);
        float contrast = length(components);
        vec2 direction = components / max(contrast, 0.0000001);
        float polarizer = radians(angle * 2.0);
        float transmission = dot(direction, vec2(-sin(polarizer), cos(polarizer)));
        vec3 retardance = load * sqrt(contrast) * vec3(6.19, 7.45, 8.89);
        vec3 light = transmission * sin(retardance);
        vec3 fringe = light * light + ambient * color;
        color = mix(color, clamp(fringe, 0.0, 1.0), strength);
    """
), VideoFilter.PhotoelasticStress {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.photoelastic_stress,
            R.string.filter_help_photoelastic_stress
        )

        override val parameters = structuredParameters {
            Value::load.float(R.string.load, 2.4f, 0.2f..8f)
            Value::smoothing.float(R.string.smoothing, 8f, 1f..24f)
            Value::angle.float(R.string.angle, 25f, 0f..180f)
            Value::ambient.float(R.string.ambient, 0.22f, 0f..1f)
            Value::strength.float(R.string.strength, 1f, 0f..1f)
        }
    }
}