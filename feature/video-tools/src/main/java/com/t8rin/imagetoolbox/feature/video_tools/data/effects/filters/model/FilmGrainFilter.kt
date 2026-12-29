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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FilmGrain.Value

@FilterDefinition(group = FilterGroups.EFFECTS)
internal class FilmGrainFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        vec2 point = gl_FragCoord.xy / size;
        float frame = floor(seconds * 24.0) + seed;
        vec3 grain = vec3(0.0);
        for (int i = 0; i < 3; i++) {
            vec2 grid = point * (1.0 + sizeVariation * float(i)) + frame * vec2(0.67, 0.53);
            vec2 cell = floor(grid);
            vec2 local = smoothstep(0.0, 1.0, fract(grid));
            vec4 corners = vec4(0.0, 1.0, 57.0, 58.0) + dot(cell, vec2(1.0, 57.0));
            vec4 noise = fract(sin(mod(corners, 4096.0) + frame) * 43758.5453);
            vec2 row = mix(noise.xz, noise.yw, local.x);
            grain[i] = mix(row.x, row.y, local.y) - 0.5;
        }
        float response = mix(1.0, 4.0 * luma * (1.0 - luma), exposureDependence);
        float mono = mix(grain.r, dot(grain, vec3(0.55, 0.3, 0.15)), sizeVariation);
        color += mix(vec3(mono), grain, colorGrain) * intensity * response;
    """
), VideoFilter.FilmGrain {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.film_grain, R.string.filter_help_film_grain)

        override val parameters = structuredParameters {
            Value::size.float(R.string.just_size, 2.1f, 0.65f..12f)
            Value::intensity.float(R.string.texture_intensity, 0.23f, 0f..0.7f)
            Value::sizeVariation.float(R.string.size_variation, 0.6f, 0f..1f)
            Value::exposureDependence.float(R.string.exposure_dependence, 0.72f, 0f..1f)
            Value::colorGrain.float(R.string.color_grain, 0.13f, 0f..1f)
            Value::seed.seed(R.string.seed, 0, 0..10000)
        }
    }
}