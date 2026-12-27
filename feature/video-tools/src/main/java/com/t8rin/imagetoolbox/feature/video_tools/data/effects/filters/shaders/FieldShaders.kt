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

import com.t8rin.imagetoolbox.core.filters.data.ShaderEffects
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader

private fun fieldEffect(body: String) = VideoShader(
    functions = """
        #define imageAspect (max(pixel.x, pixel.y) / pixel)

        vec4 sampleInput(vec2 point) {
            vec2 coord = clamp(point, pixel * 0.5, 1.0 - pixel * 0.5);
            if (flipY) coord.y = 1.0 - coord.y;
            else coord.x /= 1.0 + mod(floor(1.0 / pixel.x + 0.5), 2.0) * pixel.x;
            return texture2D(inputImageTexture, coord);
        }

        ${ShaderEffects.common}
    """,
    body = """
        vec2 sourceUV = screenUV;
        vec2 p = toField(sourceUV);
        vec2 q = p;
        float shade = 1.0;
        {
            $body
        }
        color = sampleField(q).rgb * shade;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.BokehLights::class
)
internal val BokehLightsFilter = fieldEffect(ShaderEffects.bokehLights)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.BrokenCells::class
)
internal val BrokenCellsFilter = fieldEffect(ShaderEffects.brokenCells)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.BrokenGlass::class
)
internal val BrokenGlassFilter = fieldEffect(ShaderEffects.brokenGlass)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.Fireworks::class
)
internal val FireworksFilter = fieldEffect(ShaderEffects.fireworks)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.Gallium::class
)
internal val GalliumFilter = fieldEffect(ShaderEffects.gallium)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.GlassHexTiles::class
)
internal val GlassHexTilesFilter = fieldEffect(ShaderEffects.glassHexTiles)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.GlassTriangleTiles::class
)
internal val GlassTriangleTilesFilter = fieldEffect(ShaderEffects.glassTriangleTiles)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.GridSineDistortion2::class
)
internal val GridSineDistortion2Filter = fieldEffect(ShaderEffects.gridSineDistortion2)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.HelixWaves::class
)
internal val HelixWavesFilter = fieldEffect(ShaderEffects.helixWaves)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.HexKaleidoscope::class
)
internal val HexKaleidoscopeFilter = fieldEffect(ShaderEffects.hexKaleidoscope)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.LogarithmicSpiral::class
)
internal val LogarithmicSpiralFilter = fieldEffect(ShaderEffects.logarithmicSpiral)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.ProgressiveScaling::class
)
internal val ProgressiveScalingFilter = fieldEffect(ShaderEffects.progressiveScaling)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.Quicksilver::class
)
internal val QuicksilverFilter = fieldEffect(ShaderEffects.quicksilver)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.RadialInterpolate::class
)
internal val RadialInterpolateFilter = fieldEffect(ShaderEffects.radialInterpolate)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.RadialShimmer::class
)
internal val RadialShimmerFilter = fieldEffect(ShaderEffects.radialShimmer)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.RandomKaleidoscopeGrid::class
)
internal val RandomKaleidoscopeGridFilter = fieldEffect(ShaderEffects.randomKaleidoscopeGrid)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.Rubidium::class
)
internal val RubidiumFilter = fieldEffect(ShaderEffects.rubidium)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.SmoothKaleidoscope::class
)
internal val SmoothKaleidoscopeFilter = fieldEffect(ShaderEffects.smoothKaleidoscope)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.SpiralDroste::class
)
internal val SpiralDrosteFilter = fieldEffect(ShaderEffects.spiralDroste)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.SquareFresnel::class
)
internal val SquareFresnelFilter = fieldEffect(ShaderEffects.squareFresnel)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.SquareSpiralDroste::class
)
internal val SquareSpiralDrosteFilter = fieldEffect(ShaderEffects.squareSpiralDroste)