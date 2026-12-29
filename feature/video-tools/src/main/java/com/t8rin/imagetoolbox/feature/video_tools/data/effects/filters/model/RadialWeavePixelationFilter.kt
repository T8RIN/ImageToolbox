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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.RadialWeavePixelation.Value

@FilterDefinition(group = FilterGroups.PIXELATION)
internal class RadialWeavePixelationFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    functions = """
        const int SQUARE = 0;
        const int CIRCLE = 1;
        const int DIAMOND = 2;

        vec3 blockColor(vec2 point, float spacing) {
            vec2 center = (floor(point / spacing) + 0.5) * spacing;
            return sampleScreen((floor(center) + 0.5) * pixel);
        }

        void overlayCell(
            inout vec3 base, vec2 point, int shape,
            float spacing, float size, float offset, float alpha
        ) {
            vec2 center = (floor((point - offset) / spacing) + 0.5) * spacing + offset;
            vec2 delta = abs(point - center);
            float edge = 0.5 * size;
            if (shape == CIRCLE) edge -= length(delta);
            if (shape == DIAMOND) edge = (edge - delta.x - delta.y) * 0.70710678;
            if (shape == SQUARE) edge -= max(delta.x, delta.y);
            vec3 tile = sampleScreen((floor(center) + 0.5) * pixel);
            base = mix(base, tile, alpha * clamp(edge + 0.5, 0.0, 1.0));
        }
    """,
    shader = """
        vec2 point = floor(screenUV / pixel) + 0.5;
        float size = layers / (720.0 * max(pixel.x, pixel.y));
        color = blockColor(point, size);
        overlayCell(color, point, CIRCLE, size, size * 0.9, size / 3.0, 1.0);
        overlayCell(color, point, CIRCLE, size, size * 0.6, size / 1.5, 1.0);
        overlayCell(color, point, CIRCLE, size * 0.5, size / 3.0, size * 0.25, 1.0);
        overlayCell(color, point, DIAMOND, size / 3.0, size * 0.2, size / 6.0, 0.35);
        color = mix(color, blockColor(point, size * 0.25), 0.25);
    """
), VideoFilter.RadialWeavePixelation {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.radial_weave_pixelization,
            R.string.filter_help_radial_weave_pixelization
        )

        override val parameters = structuredParameters {
            Value::layers.float(default = 25f, range = 5f..200f)
        }
    }
}