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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.SpiralHalftoneDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class SpiralHalftoneDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    pattern = {
        createDitheringPattern(
            width = 12,
            ranks = intArrayOf(
                77, 46, 22, 142, 126, 116, 111, 114, 122, 135, 15, 41,
                51, 20, 132, 109, 88, 76, 67, 74, 84, 101, 128, 10,
                27, 137, 107, 79, 53, 36, 25, 33, 47, 71, 96, 130,
                14, 120, 83, 49, 21, 138, 131, 136, 13, 43, 73, 106,
                6, 110, 69, 28, 134, 104, 91, 98, 129, 17, 52, 90,
                3, 103, 61, 23, 127, 81, 45, 68, 102, 0, 40, 80,
                8, 112, 72, 30, 140, 117, 9, 55, 95, 133, 31, 75,
                18, 124, 89, 57, 26, 19, 32, 62, 100, 141, 38, 78,
                34, 1, 115, 85, 64, 59, 66, 93, 121, 11, 48, 86,
                58, 24, 143, 119, 105, 97, 108, 125, 7, 35, 65, 99,
                82, 56, 29, 12, 2, 139, 4, 16, 37, 60, 92, 123,
                113, 87, 63, 50, 42, 39, 44, 54, 70, 94, 118, 5
            )
        )
    },
    functions = """
        uniform sampler2D inputImageTexture2;
        uniform vec2 tileSize;
    """,
    shader = """
        vec2 cell = mod(floor(screenUV / pixel), tileSize);
        vec2 bytes = texture2D(inputImageTexture2, (cell + 0.5) / tileSize).rg;
        float index = dot(floor(bytes * 255.0 + 0.5), vec2(256.0, 1.0));
        float rank = (index + 0.5) / (tileSize.x * tileSize.y);
        vec3 tone = mix(color, vec3(dot(color, vec3(0.299, 0.587, 0.114))), grayscale);
        float cutoff = clamp(threshold / 255.0 + rank - 0.5, 1.0 / 255.0, 1.0);
        color = step(vec3(cutoff), tone);
    """
), VideoFilter.SpiralHalftoneDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.spiral_halftone_dithering,
            R.string.filter_help_spiral_halftone_dithering
        )

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 128f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}