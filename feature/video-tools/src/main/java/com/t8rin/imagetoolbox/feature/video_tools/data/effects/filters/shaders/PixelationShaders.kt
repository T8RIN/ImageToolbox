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
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterDefinition
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader

internal const val PIXELATION_FUNCTIONS = """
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
"""

private const val CELL_GRID = """
    vec2 point = floor(screenUV / pixel) + 0.5;
    float size = layers / (720.0 * max(pixel.x, pixel.y));
"""

private const val SQUARE_GRID = """
    $CELL_GRID
    color = blockColor(point, size);
"""

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.CirclePixelation::class
)
internal val CirclePixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $CELL_GRID
        color = vec3(0.0);
        overlayCell(color, point, CIRCLE, size, size, 0.0, 1.0);
        overlayCell(color, point, CIRCLE, size, size / 3.0, size * 0.5, 1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.DiamondPixelation::class
)
internal val DiamondPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, DIAMOND, size, size, size * 0.5, 0.4);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.CrossPixelation::class
)
internal val CrossPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, SQUARE, size * 0.5, size / 3.0, 0.0, 0.45);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.StaggeredPixelation::class
)
internal val StaggeredPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, SQUARE, size, size * 0.85, size * 0.5, 1.0);
        color = mix(color, blockColor(point, 2.0 * size), 0.35);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.SimpleWeavePixelation::class
)
internal val SimpleWeavePixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, SQUARE, size, size * 0.5, size * 0.5, 0.5);
        overlayCell(color, point, DIAMOND, size, size / 3.0, size * 0.25, 0.4);
    """
)

private const val ORBITAL = """
    $SQUARE_GRID
    overlayCell(color, point, CIRCLE, size, size * 0.9, size / 3.0, 1.0);
    overlayCell(color, point, CIRCLE, size, size * 0.6, size / 1.5, 1.0);
"""

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.OrbitalPixelation::class
)
internal val OrbitalPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = ORBITAL
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.RadialWeavePixelation::class
)
internal val RadialWeavePixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $ORBITAL
        overlayCell(color, point, CIRCLE, size * 0.5, size / 3.0, size * 0.25, 1.0);
        overlayCell(color, point, DIAMOND, size / 3.0, size * 0.2, size / 6.0, 0.35);
        color = mix(color, blockColor(point, size * 0.25), 0.25);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.VortexPixelation::class
)
internal val VortexPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, CIRCLE, size, size * 0.85, size / 3.0, 1.0);
        overlayCell(color, point, CIRCLE, size * 1.4, size * 0.6, size / 1.1, 1.0);
        overlayCell(color, point, CIRCLE, size * 0.5, size / 3.0, 0.0, 1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.MicroMacroPixelation::class
)
internal val MicroMacroPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $CELL_GRID
        color = blockColor(point, 2.0 * size);
        overlayCell(color, point, SQUARE, size * 0.5, size / 3.0, 0.0, 1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.NucleusPixelation::class
)
internal val NucleusPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $CELL_GRID
        color = vec3(0.0);
        overlayCell(color, point, CIRCLE, size, size, 0.0, 1.0);
        overlayCell(color, point, CIRCLE, size, size * 0.6, size * 0.5, 1.0);
        overlayCell(color, point, CIRCLE, size * 0.5, size / 3.0, 0.0, 1.0);
        color = mix(color, blockColor(point, 2.0 * size), 0.25);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.PulseGridPixelation::class
)
internal val PulseGridPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $CELL_GRID
        color = blockColor(point, size * 1.5);
        overlayCell(color, point, CIRCLE, size, size * 0.7, 0.0, 1.0);
        overlayCell(color, point, CIRCLE, size / 1.8, size / 2.8, size * 0.5, 1.0);
        color = mix(color, blockColor(point, size / 2.5), 0.35);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.EnhancedPixelation::class
)
internal val EnhancedPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, DIAMOND, size * 0.25, size / 6.0, 0.0, 1.0);
        overlayCell(color, point, DIAMOND, size * 0.25, size / 6.0, size / 8.0, 1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.EnhancedDiamondPixelation::class
)
internal val EnhancedDiamondPixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, DIAMOND, size, size, size * 0.25, 0.5);
        overlayCell(color, point, DIAMOND, size, size, size, 0.5);
        overlayCell(color, point, CIRCLE, size / 3.0, size / 6.0, size / 12.0, 1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.EnhancedCirclePixelation::class
)
internal val EnhancedCirclePixelationFilter = VideoShader(
    functions = PIXELATION_FUNCTIONS,
    body = """
        $SQUARE_GRID
        overlayCell(color, point, CIRCLE, size, size, size * 0.5, 1.0);
        overlayCell(color, point, CIRCLE, size, size / 1.2, size / 2.5, 1.0);
        overlayCell(color, point, CIRCLE, size, size / 1.8, size / 3.0, 1.0);
        overlayCell(color, point, CIRCLE, size, size / 2.7, size * 0.25, 1.0);
    """
)