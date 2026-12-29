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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.FilmScratches.Value

@FilterDefinition(group = FilterGroups.CINEMA)
internal class FilmScratchesFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    animated = true,
    shader = """
        float frame = floor(seconds * 18.0);
        float x = screenUV.x * (2.0 + density * 0.12);
        float lane = floor(x);
        float phase = fract(sin(lane * 22.27 + floor(frame * 0.12)) * 951.135);
        float offset = phase * 0.8 + 0.1 + 0.016 * sin(frame + 7.0 * lane);
        float line = abs(fract(x) - offset) / (2.0 + density * 0.12);
        float scratch = 1.0 - smoothstep(0.0, max(pixel.x, 0.0013), line);
        scratch *= smoothstep(-0.4, 0.3, sin(screenUV.y * 4.0 + lane * 5.0 + frame * 0.3));
        vec2 grid = screenUV / pixel * max(pixel.x, pixel.y) * 76.0;
        float dust = fract(sin(dot(floor(grid), vec2(22.71, 89.83)) + frame) * 43758.5453);
        float speck = (1.0 - smoothstep(0.0, 0.15, length(fract(grid) - 0.5))) * step(1.0 - density * 0.0002, dust);
        float target = phase > 0.35 ? 1.0 : 0.0;
        color = mix(color, vec3(target), max(scratch * 0.62, speck) * opacity * 0.01);
    """
), VideoFilter.FilmScratches {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            title = R.string.video_filter_film_scratches,
            help = R.string.video_filter_help_film_scratches
        )

        override val parameters = structuredParameters {
            Value::opacity.int(R.string.opacity, 65, 0..100)
            Value::density.int(R.string.density, 32, 1..100)
        }
    }
}