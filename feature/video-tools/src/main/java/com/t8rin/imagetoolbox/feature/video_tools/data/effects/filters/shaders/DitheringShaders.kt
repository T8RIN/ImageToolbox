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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.shaders

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader

private const val DITHER_OUTPUT = """
    vec3 tone = mix(color, vec3(luma), grayscale);
    float pivot = threshold / 256.0;
    vec3 coverage = tone * (1.0 - pivot);
    color = step(vec3(clamp(rank, 0.0001, 0.9999)), coverage / (coverage + (1.0 - tone) * pivot));
"""

private const val BAYER_FOUR = """
    vec2 point = floor(screenUV / pixel);
    vec2 low = mod(point, 2.0);
    vec2 high = mod(floor(point * 0.5), 2.0);
    float index = 8.0 * abs(low.x - low.y) + 4.0 * low.y + 2.0 * abs(high.x - high.y) + high.y;
"""

private const val BAYER_EIGHT = """
    $BAYER_FOUR
    vec2 top = mod(floor(point * 0.25), 2.0);
    float rank = (4.0 * index + 2.0 * abs(top.x - top.y) + top.y + 0.5) / 64.0;
"""

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.BayerFourDithering::class)
internal val BayerFourDitheringFilter = VideoShader(
    body = """
        $BAYER_FOUR
        float rank = (index + 0.5) / 16.0;
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.BayerEightDithering::class)
internal val BayerEightDitheringFilter = VideoShader(
    body = """
        $BAYER_EIGHT
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.RandomDithering::class)
internal val RandomDitheringFilter = VideoShader(
    body = """
        vec3 noise = fract(floor(screenUV.xyx / pixel.xyx) * vec3(0.1031, 0.1030, 0.0973));
        noise += dot(noise, noise.yzx + 33.33);
        float rank = fract((noise.x + noise.y) * noise.z);
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.InterleavedGradientNoiseDithering::class
)
internal val InterleavedGradientNoiseDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        float rank = fract(52.9829189 * fract(dot(point, vec2(0.06711056, 0.00583715))));
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.SpiralHalftoneDithering::class
)
internal val SpiralHalftoneDitheringFilter = VideoShader(
    body = """
        vec2 point = mod(floor(screenUV / pixel), 16.0) - 7.5;
        float phase = 0.25 * length(point) - atan(point.y, point.x) / 6.2831853;
        float rank = abs(2.0 * fract(phase) - 1.0);
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.HexagonalDotDithering::class)
internal val HexagonalDotDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel) + 0.5;
        vec2 repeatSize = vec2(8.0, 13.8564065);
        vec2 a = mod(point, repeatSize) - 0.5 * repeatSize;
        vec2 b = mod(point + 0.5 * repeatSize, repeatSize) - 0.5 * repeatSize;
        float r2 = min(dot(a, a), dot(b, b)) / 16.0;
        float rank = min(r2, 1.0) * 0.9068997;
        rank += 0.0931003 * (1.0 - pow(max(0.0, 4.0 - 3.0 * max(r2, 1.0)), 2.0));
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.WaveLinesDithering::class)
internal val WaveLinesDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        float phase = point.y + 2.5 * sin(point.x * 0.2617994);
        float rank = abs(2.0 * fract((phase + 0.5) / 8.0) - 1.0);
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.ClusteredDotDithering::class)
internal val ClusteredDotDitheringFilter = VideoShader(
    body = """
        vec2 cell = mod(floor(screenUV / pixel), 4.0);
        vec4 row = cell.y < 1.0 ? vec4(12.0, 5.0, 6.0, 13.0)
                 : cell.y < 2.0 ? vec4(4.0, 0.0, 1.0, 7.0)
                 : cell.y < 3.0 ? vec4(11.0, 3.0, 2.0, 8.0)
                 : vec4(15.0, 10.0, 9.0, 14.0);
        vec4 column = 1.0 - step(0.5, abs(vec4(0.0, 1.0, 2.0, 3.0) - cell.x));
        float rank = (dot(row, column) + 0.5) / 16.0;
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.DiamondDithering::class)
internal val DiamondDitheringFilter = VideoShader(
    body = """
        vec2 point = abs(mod(floor(screenUV / pixel), 10.0) - 4.5) * 0.2;
        float d = point.x + point.y;
        float rank = d < 1.0 ? 0.5 * d * d : 1.0 - 0.5 * (2.0 - d) * (2.0 - d);
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.DiagonalLinesDithering::class
)
internal val DiagonalLinesDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        float rank = (mod(point.x + point.y, 8.0) + 0.5) / 8.0;
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.CrosshatchMatrixDithering::class
)
internal val CrosshatchMatrixDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        vec2 grid = (mod(vec2(point.x + point.y, point.x - point.y), 12.0) + 0.5) / 12.0;
        float line = 1.0 - min(grid.x, grid.y);
        float rank = 1.0 - line * line;
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING, filter = Filter.BlueNoiseDithering::class)
internal val BlueNoiseDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        float residual = 0.0;
        for (int i = 0; i < 5; i++) {
            vec2 offset = i == 0 ? vec2(0.0) : i == 1 ? vec2(-1.0, 0.0)
                        : i == 2 ? vec2(1.0, 0.0) : i == 3 ? vec2(0.0, -1.0) : vec2(0.0, 1.0);
            vec3 noise = fract((point + offset).xyx * vec3(0.1031, 0.1030, 0.0973));
            noise += dot(noise, noise.yzx + 33.33);
            float value = fract((noise.x + noise.y) * noise.z);
            residual += i == 0 ? value : -0.25 * value;
        }
        float tail = max(0.0, 0.75 - abs(residual));
        float rank = 0.5 + (abs(residual) < 0.25 ? residual : sign(residual) * (0.5 - tail * tail));
        $DITHER_OUTPUT
    """
)

@VideoFilterDefinition(group = FilterGroups.DITHERING)
internal val PosterizedDitheringFilter = VideoShader(
    info = FilterInfo(
        R.string.gmic_filter_posterized_dithering,
        R.string.video_filter_help_posterized_dithering
    ),
    amountTitle = R.string.color_levels,
    detailTitle = R.string.intensity,
    body = """
        $BAYER_EIGHT
        float intervals = amount - 1.0;
        vec3 scaled = color * intervals;
        color = (floor(scaled) + step(mix(0.5, rank, detail * 0.01), fract(scaled))) / intervals;
    """
)