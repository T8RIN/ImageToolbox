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

@VideoFilterDefinition(group = FilterGroups.GEOMETRY, filter = Filter.Kaleidoscope::class)
internal val KaleidoscopeFilter = VideoShader(
    body = """
        vec2 center = vec2(centreX, centreY);
        vec2 pos = (screenUV - center) / pixel;
        float sector = 6.283185 / sides;
        float theta = mod(atan(pos.y, pos.x) - radians(angle), 2.0 * sector);
        float fold = abs(theta - sector) + radians(angle2 + angle);
        float dist = length(pos);
        if (radius > 0.0) {
            float edge = radius * 0.01 / max(pixel.x, pixel.y);
            dist = edge - abs(mod(dist, 2.0 * edge) - edge);
        }
        vec2 coord = vec2(cos(fold), sin(fold)) * dist * pixel + center;
        color = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
    """
)

@VideoFilterDefinition(group = FilterGroups.GLITCH, filter = Filter.CrtCurvature::class)
internal val CrtCurvatureFilter = VideoShader(
    body = """
        vec2 p = 2.0 * uv - 1.0;
        p *= 1.0 + p.yx * p.yx * curvature;
        float edge = max(abs(p.x), abs(p.y));
        vec2 coord = p * 0.5 + 0.5;
        vec2 delta = p * dot(p, p) * chroma * 0.5;
        color = vec3(sampleAt(coord + delta).r, sampleAt(coord).g, sampleAt(coord - delta).b);
        color *= (1.0 - smoothstep(0.995, 1.0, edge)) * (1.0 - smoothstep(0.5, 1.0, edge) * vignette);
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

@VideoFilterDefinition(group = FilterGroups.DISTORTION, filter = Filter.Anaglyph::class, scale = 1)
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
        R.string.video_filter_chromatic_aberration,
        R.string.video_filter_help_chromatic_aberration
    ),
    body = """
        vec2 delta = (uv - 0.5) * pixel * amount;
        color.r = sampleAt(uv + delta).r;
        color.b = sampleAt(uv - delta).b;
    """
)

@VideoFilterDefinition(group = FilterGroups.DISTORTION)
internal val WavesFilter = VideoShader(
    info = FilterInfo(R.string.video_filter_waves, R.string.video_filter_help_waves),
    amountTitle = R.string.amplitude,
    detailTitle = R.string.frequency,
    animated = true,
    body = """
        float phase = 6.283185 * (uv.y * detail - seconds);
        color = sampleAt(uv + vec2(sin(phase) * amount * pixel.x, 0.0));
    """
)