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

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.Kaleidoscope::class
)
internal val KaleidoscopeFilter = VideoShader(
    functions = """
        float triangle(float t) {
            return 1.0 - abs(fract(t) * 2.0 - 1.0);
        }
    """,
    body = """
        vec2 center = vec2(centreX, centreY) + pixel * 0.5;
        vec2 pos = (screenUV - center) / pixel;
        float dist = length(pos);
        float theta = dist > 0.0 ? atan(pos.y, pos.x) : 0.0;
        float fold = triangle((theta - radians(angle + angle2)) * sides / 6.2831853);
        if (radius > 0.0) {
            float edge = radius / cos(fold);
            dist = edge * triangle(dist / edge);
        }
        fold += radians(angle);
        color = sampleScreen(vec2(cos(fold), sin(fold)) * dist * pixel + center);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.CrtCurvature::class
)
internal val CrtCurvatureFilter = VideoShader(
    body = """
        vec2 size = floor(1.0 / pixel + 0.5);
        vec2 center = size * 0.5;
        vec2 point = floor(screenUV * size) - center;
        float curve = curvature * 0.45;
        float scale = 1.0 - curve * 0.2;
        vec2 p = (point / center) * scale;
        vec2 source = center + point * scale / (1.0 - curve * dot(p, p));
        vec2 coord = (clamp(floor(source), vec2(0.0), size - 1.0) + 0.5) * pixel;
        vec2 delta = vec2(floor(chroma * size.x) * pixel.x, 0.0);
        color = vec3(sampleScreen(coord - delta).r, sampleScreen(coord).g, sampleScreen(coord + delta).b);
        float light = 1.0 - vignette * dot(point, point) / dot(center, center);
        color = floor(color * (255.0 * light) + 0.0001) / 255.0;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.PIXELATION,
    filter = Filter.Pixelation::class,
    scale = 100
)
internal val PixelationFilter = VideoShader(
    body = """
        vec2 point = screenUV / pixel;
        float spacing = amount - 4.0;
        vec2 cell = min(floor((point + 2.0) / spacing), floor(1.0 / (pixel * spacing)));
        vec2 center = (floor((cell + 0.5) * spacing) + 0.5) * pixel;
        color = sampleScreen(center);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.Anaglyph::class,
    scale = 1
)
internal val AnaglyphFilter = VideoShader(
    body = """
        vec2 delta = vec2(amount * pixel.x, 0.0);
        color.r = sampleAt(fract(uv + delta)).r;
        color.gb = sampleAt(fract(uv - delta)).gb;
    """
)

@VideoFilterDefinition(group = FilterGroups.DISTORTION)
internal val ChromaticAberrationFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_chromatic_aberration,
        help = R.string.video_filter_help_chromatic_aberration
    ),
    body = """
        vec2 delta = (uv - 0.5) * pixel * amount;
        color.r = sampleAt(uv + delta).r;
        color.b = sampleAt(uv - delta).b;
    """
)

@VideoFilterDefinition(group = FilterGroups.DISTORTION)
internal val WavesFilter = VideoShader(
    info = FilterInfo(
        title = R.string.video_filter_waves,
        help = R.string.video_filter_help_waves
    ),
    amountTitle = R.string.amplitude,
    detailTitle = R.string.frequency,
    animated = true,
    body = """
        float phase = 6.283185 * (uv.y * detail - seconds);
        color = sampleAt(uv + vec2(sin(phase) * amount * pixel.x, 0.0));
    """
)
