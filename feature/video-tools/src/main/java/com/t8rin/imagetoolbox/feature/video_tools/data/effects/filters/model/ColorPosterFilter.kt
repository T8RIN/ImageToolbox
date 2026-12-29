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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ColorPoster.Value

@FilterDefinition(group = FilterGroups.COLOR)
internal class ColorPosterFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value, Value::color to "filterColor"),
    shader = """
        float spacing = max(1.0, floor(50.0 * strength + 0.5));
        float peak = max(filterColor.r, max(filterColor.g, filterColor.b));
        vec3 tint = peak > 0.0 ? filterColor.rgb / peak : vec3(1.0);
        float projection = dot(color, tint) / dot(tint, tint);
        float nearest = floor((projection * 100.0 - 2.0) / spacing + 0.5);
        vec3 best = color;
        float distance2 = 4.0;
        for (int i = -1; i <= 1; i++) {
            float index = clamp(nearest + float(i), 0.0, floor(96.0 / spacing));
            float value = (2.0 + spacing * index) * 0.01;
            vec3 shade = floor(tint * value * 255.0 + 0.5) / 255.0;
            vec3 delta = shade - color;
            float d = dot(delta, delta);
            if (d < distance2) {
                best = shade;
                distance2 = d;
            }
        }
        color = mix(color, best, filterColor.a);
    """
), VideoFilter.ColorPoster {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(R.string.color_poster, R.string.filter_help_color_poster)

        override val parameters = structuredParameters {
            Value::strength.float(R.string.strength, 0.5f, 0f..1f)
            Value::color.color(R.string.color, ColorModel(0xFF4DFFE4.toInt()), allowAlpha = true)
        }
    }
}