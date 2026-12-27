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

import android.graphics.Color
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader
import java.io.DataInputStream

private const val DITHER_TONE = """
    vec3 tone = mix(color, color.rrr, grayscale);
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

private const val ORDERED_THRESHOLD = """
    vec3 tone = mix(color, vec3(dot(color, vec3(0.299, 0.587, 0.114))), grayscale);
    float cutoff = clamp(threshold / 255.0 + rank - 0.5, 1.0 / 255.0, 1.0);
    color = step(vec3(cutoff), tone);
"""

private const val LINE_RANK = """
    float across = min(2.0 * cell.x, 15.0 - 2.0 * cell.x);
    float along = 4.0 * mod(cell.y, 2.0) + 2.0 * mod(floor(cell.y / 2.0), 2.0) + floor(cell.y / 4.0);
    float rank = (8.0 * across + along + 0.5) / 64.0;
    $ORDERED_THRESHOLD
"""

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.SimpleThresholdDithering::class
)
internal val SimpleThresholdDitheringFilter = VideoShader(
    body = """
        $DITHER_TONE
        color = step(vec3(threshold - 0.5), tone * 255.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.BayerTwoDithering::class
)
internal val BayerTwoDitheringFilter = VideoShader(
    body = """
        $DITHER_TONE
        vec2 cell = mod(floor(screenUV / pixel), 2.0);
        float level = 1.0 + 2.0 * abs(cell.x - cell.y) + cell.x;
        color = step(vec3(threshold), floor(tone * 255.0 + 0.5) * (1.0 + level / 5.0));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.BayerThreeDithering::class
)
internal val BayerThreeDitheringFilter = VideoShader(
    body = """
        $DITHER_TONE
        vec2 cell = mod(floor(screenUV / pixel), 3.0);
        vec3 row = cell.y < 1.0 ? vec3(3.0, 6.0, 2.0)
                 : cell.y < 2.0 ? vec3(7.0, 1.0, 8.0) : vec3(4.0, 9.0, 5.0);
        float level = cell.x < 1.0 ? row.x : cell.x < 2.0 ? row.y : row.z;
        color = step(vec3(threshold), floor(tone * 255.0 + 0.5) * (1.0 + level / 10.0));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.BayerSixteenDithering::class
)
internal val BayerSixteenDitheringFilter = VideoShader(
    body = """
        $BAYER_FOUR
        vec2 third = mod(floor(point * 0.25), 2.0);
        vec2 fourth = mod(floor(point * 0.125), 2.0);
        float next = 4.0 * index + 2.0 * abs(third.x - third.y) + third.y;
        float rank = (4.0 * next + 2.0 * abs(fourth.x - fourth.y) + fourth.y + 0.5) / 256.0;
        $ORDERED_THRESHOLD
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.Clustered2x2Dithering::class
)
internal val Clustered2x2DitheringFilter = VideoShader(
    body = """
        $DITHER_TONE
        vec2 cell = mod(floor(screenUV / pixel), 2.0);
        float level = 2.0 * abs(cell.x - cell.y) + cell.y;
        color = step(vec3(64.0 * level + 0.5), tone * 255.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.Clustered4x4Dithering::class
)
internal val Clustered4x4DitheringFilter = VideoShader(
    body = """
        $DITHER_TONE
        $BAYER_FOUR
        color = step(vec3(16.0 * index + 0.5), tone * 255.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.Clustered8x8Dithering::class
)
internal val Clustered8x8DitheringFilter = VideoShader(
    body = """
        $DITHER_TONE
        $BAYER_FOUR
        vec2 top = mod(floor(point * 0.25), 2.0);
        float level = 4.0 * (index + 4.0 * (low.x - low.y) + high.x - high.y)
                    + 2.0 * abs(top.x - top.y) + top.x;
        color = step(vec3(4.0 * level + 0.5), tone * 255.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.HorizontalLinesDithering::class
)
internal val HorizontalLinesDitheringFilter = VideoShader(
    body = """
        vec2 cell = mod(floor(screenUV / pixel), 8.0).yx;
        $LINE_RANK
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.VerticalLinesDithering::class
)
internal val VerticalLinesDitheringFilter = VideoShader(
    body = """
        vec2 cell = mod(floor(screenUV / pixel), 8.0);
        $LINE_RANK
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.Crosshatch::class
)
internal val CrosshatchFilter = VideoShader(
    body = """
        float light = dot(color, vec3(0.2125, 0.7154, 0.0721));
        float forward = screenUV.x + screenUV.y;
        float backward = screenUV.x - screenUV.y;
        bool line = (light < 1.0 && mod(forward, spacing) <= lineWidth)
                 || (light < 0.75 && mod(backward, spacing) <= lineWidth)
                 || (light < 0.5 && mod(forward - spacing * 0.5, spacing) <= lineWidth)
                 || (light < 0.3 && mod(backward - spacing * 0.5, spacing) <= lineWidth);
        color = line ? vec3(0.0) : vec3(1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.ColorHalftone::class
)
internal val ColorHalftoneFilter = VideoShader(
    functions = """
        float screenDot(vec2 point, float angle, vec3 channel) {
            float a = radians(angle);
            mat2 rotation = mat2(cos(a), -sin(a), sin(a), cos(a));
            float halfGrid = radius * 1.414;
            float size = 2.0 * halfGrid;
            vec2 rotated = rotation * point;
            vec2 grid = rotated - mod(rotated - halfGrid, size) + halfGrid;
            float factor = 1.0;
            for (int i = 0; i < 5; ++i) {
                vec2 offset = i == 0 ? vec2(0.0) : i == 1 ? vec2(-1.0, 0.0)
                            : i == 2 ? vec2(1.0, 0.0) : i == 3 ? vec2(0.0, -1.0) : vec2(0.0, 1.0);
                vec2 center = (grid + offset * size) * rotation;
                float tone = dot(sampleScreen((floor(center) + 0.5) * pixel), channel);
                float ink = (1.0 - tone * tone) * halfGrid * 1.414;
                float d = distance(point, center);
                factor = min(factor, 1.0 - smoothstep(d, d + 1.0, ink));
            }
            return floor(factor * 255.0) / 255.0;
        }
    """,
    body = """
        if (radius > 0.0) {
            vec2 point = floor(screenUV / pixel);
            color = vec3(
                screenDot(point, cyan, vec3(1.0, 0.0, 0.0)),
                screenDot(point, magenta, vec3(0.0, 1.0, 0.0)),
                screenDot(point, yellow, vec3(0.0, 0.0, 1.0))
            );
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.BayerFourDithering::class
)
internal val BayerFourDitheringFilter = VideoShader(
    body = """
        $BAYER_FOUR
        $DITHER_TONE
        float level = index + 4.0 * (low.x - low.y) + high.x - high.y + 1.0;
        color = step(vec3(threshold * 17.0), floor(tone * 255.0 + 0.5) * (17.0 + level));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.BayerEightDithering::class
)
internal val BayerEightDitheringFilter = VideoShader(
    body = """
        $BAYER_EIGHT
        $DITHER_TONE
        float level = rank * 64.0 + 0.5;
        color = step(vec3(threshold * 65.0), floor(tone * 255.0 + 0.5) * (65.0 + level));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.RandomDithering::class
)
internal val RandomDitheringFilter = VideoShader(
    body = """
        vec3 noise = fract(floor(screenUV.xyx / pixel.xyx) * vec3(0.1031, 0.1030, 0.0973));
        noise += dot(noise, noise.yzx + 33.33);
        float rank = fract((noise.x + noise.y) * noise.z);
        $DITHER_TONE
        float cutoff = clamp(floor(rank * 256.0) + threshold - 200.0, 0.0, 255.0);
        color = step(vec3(cutoff), floor(tone * 255.0 + 0.5));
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
        $ORDERED_THRESHOLD
    """
)

private fun orderedDithering(
    width: Int,
    ranks: () -> IntArray
) = VideoShader(
    pattern = {
        val values = ranks()
        val height = values.size / width
        for (index in values.indices) {
            val rank = values[index]
            values[index] = Color.rgb(rank shr 8, rank and 255, 0)
        }
        createBitmap(
            width = width,
            height = height
        ).apply {
            setPixels(values, 0, width, 0, 0, width, height)
        }
    },
    functions = """
        uniform sampler2D inputImageTexture2;
        uniform vec2 tileSize;
    """,
    body = """
        vec2 cell = mod(floor(screenUV / pixel), tileSize);
        vec2 bytes = texture2D(inputImageTexture2, (cell + 0.5) / tileSize).rg;
        float index = dot(floor(bytes * 255.0 + 0.5), vec2(256.0, 1.0));
        float rank = (index + 0.5) / (tileSize.x * tileSize.y);
        $ORDERED_THRESHOLD
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.SpiralHalftoneDithering::class
)
internal val SpiralHalftoneDitheringFilter = orderedDithering(
    width = 12,
    ranks = {
        intArrayOf(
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
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.HexagonalDotDithering::class
)
internal val HexagonalDotDitheringFilter = orderedDithering(
    width = 8,
    ranks = {
        intArrayOf(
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
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.WaveLinesDithering::class
)
internal val WaveLinesDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        float wave = floor(3.5 + 3.1 * sin(mod(point.x, 24.0) * 0.2617994));
        vec2 cell = mod(vec2(point.y + wave, point.x), 8.0);
        $LINE_RANK
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.ClusteredDotDithering::class
)
internal val ClusteredDotDitheringFilter = orderedDithering(
    width = 8,
    ranks = {
        intArrayOf(
            60, 56, 44, 38, 32, 48, 52, 62,
            58, 35, 30, 18, 22, 26, 41, 54,
            45, 28, 12, 9, 5, 14, 24, 49,
            42, 19, 11, 1, 3, 7, 23, 36,
            33, 20, 4, 2, 0, 8, 16, 39,
            50, 27, 15, 6, 10, 13, 31, 46,
            53, 40, 25, 21, 17, 29, 34, 57,
            63, 55, 51, 37, 43, 47, 59, 61
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.DiamondDithering::class
)
internal val DiamondDitheringFilter = orderedDithering(
    width = 8,
    ranks = {
        intArrayOf(
            60, 56, 41, 32, 24, 46, 52, 62,
            58, 43, 36, 16, 21, 28, 51, 54,
            42, 34, 12, 9, 5, 20, 26, 47,
            38, 17, 11, 1, 3, 7, 22, 30,
            25, 18, 4, 2, 0, 8, 13, 33,
            49, 29, 23, 6, 10, 15, 37, 44,
            53, 48, 27, 19, 14, 35, 40, 57,
            63, 55, 50, 31, 39, 45, 59, 61
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.DiagonalLinesDithering::class
)
internal val DiagonalLinesDitheringFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        vec2 cell = mod(vec2(point.x + point.y, point.x), 8.0);
        $LINE_RANK
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.CrosshatchMatrixDithering::class
)
internal val CrosshatchMatrixDitheringFilter = orderedDithering(
    width = 8,
    ranks = {
        intArrayOf(
            0, 14, 38, 56, 62, 54, 40, 16,
            18, 2, 34, 50, 58, 46, 36, 6,
            42, 26, 10, 22, 44, 28, 12, 24,
            60, 52, 30, 4, 20, 8, 32, 48,
            63, 55, 41, 17, 1, 15, 39, 57,
            59, 47, 37, 7, 19, 3, 35, 51,
            45, 29, 13, 25, 43, 27, 11, 23,
            21, 9, 33, 49, 61, 53, 31, 5
        )
    }
)

@VideoFilterDefinition(
    group = FilterGroups.DITHERING,
    filter = Filter.BlueNoiseDithering::class
)
internal val BlueNoiseDitheringFilter = orderedDithering(
    width = 64,
    ranks = {
        DataInputStream(
            appContext.resources.openRawResource(R.raw.dither_blue_noise).buffered()
        ).use { input ->
            IntArray(64 * 64) { input.readUnsignedShort() }
        }
    }
)

@VideoFilterDefinition(group = FilterGroups.DITHERING)
internal val PosterizedDitheringFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_posterized_dithering,
        help = R.string.video_filter_help_posterized_dithering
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