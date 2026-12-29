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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.HexagonalDotDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class HexagonalDotDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    pattern = {
        createDitheringPattern(
            width = 8,
            ranks = intArrayOf(
                68, 56, 52, 72, 90, 108, 102, 94,
                38, 24, 28, 33, 66, 100, 110, 62,
                16, 8, 4, 20, 46, 86, 82, 50,
                14, 0, 2, 12, 41, 77, 79, 37,
                17, 9, 5, 21, 47, 87, 83, 51,
                39, 25, 29, 34, 67, 101, 111, 63,
                69, 57, 53, 73, 91, 109, 103, 95,
                92, 96, 106, 88, 74, 54, 58, 70,
                60, 104, 98, 64, 35, 30, 26, 42,
                48, 80, 84, 44, 22, 6, 10, 18,
                32, 78, 76, 40, 13, 3, 1, 15,
                49, 81, 85, 45, 23, 7, 11, 19,
                61, 105, 99, 65, 36, 31, 27, 43,
                93, 97, 107, 89, 75, 55, 59, 71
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
), VideoFilter.HexagonalDotDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.hexagonal_dot_dithering,
            R.string.filter_help_hexagonal_dot_dithering
        )

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 128f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}