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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ClusteredDotDithering.Value

@FilterDefinition(group = FilterGroups.DITHERING)
internal class ClusteredDotDitheringFilter(
    override val value: Value
) : ShaderEffectFilter(
    uniforms = parameters.uniforms(value),
    pattern = {
        createDitheringPattern(
            width = 8,
            ranks = intArrayOf(
                60, 56, 44, 38, 32, 48, 52, 62,
                58, 35, 30, 18, 22, 26, 41, 54,
                45, 28, 12, 9, 5, 14, 24, 49,
                42, 19, 11, 1, 3, 7, 23, 36,
                33, 20, 4, 2, 0, 8, 16, 39,
                50, 27, 15, 6, 10, 13, 31, 46,
                53, 40, 25, 21, 17, 29, 34, 57,
                63, 55, 51, 37, 43, 47, 59, 61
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
), VideoFilter.ClusteredDotDithering {

    companion object : Filter.Schema.Structured<Value> {
        override val info = FilterInfo(
            R.string.clustered_dot_dithering,
            R.string.filter_help_clustered_dot_dithering
        )

        override val parameters = structuredParameters {
            Value::threshold.float(R.string.threshold, 128f, 1f..255f, roundTo = 0)
            Value::grayscale.boolean(R.string.gray_scale, false)
        }
    }
}