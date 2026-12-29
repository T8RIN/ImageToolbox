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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.CrosshatchMatrixDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class CrosshatchMatrixDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    pattern = {
        createDitheringPattern(
            width = 8,
            ranks = intArrayOf(
                0, 14, 38, 56, 62, 54, 40, 16,
                18, 2, 34, 50, 58, 46, 36, 6,
                42, 26, 10, 22, 44, 28, 12, 24,
                60, 52, 30, 4, 20, 8, 32, 48,
                63, 55, 41, 17, 1, 15, 39, 57,
                59, 47, 37, 7, 19, 3, 35, 51,
                45, 29, 13, 25, 43, 27, 11, 23,
                21, 9, 33, 49, 61, 53, 31, 5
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
), VideoFilter.CrosshatchMatrixDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.crosshatch_matrix_dithering,
            R.string.filter_help_crosshatch_matrix_dithering
        )

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 128f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}