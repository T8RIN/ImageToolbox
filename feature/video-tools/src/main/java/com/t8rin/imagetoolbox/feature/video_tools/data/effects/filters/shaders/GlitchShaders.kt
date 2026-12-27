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

internal const val FIELD_TRANSFORM = """
    vec2 rotatePoint(vec2 point, float angle) {
        float c = cos(angle), s = sin(angle);
        return mat2(c, s, -s, c) * point;
    }

    vec2 toField(vec2 uv) {
        vec2 point = (floor(uv / pixel) + 0.5) * pixel;
        vec2 aspect = max(pixel.x, pixel.y) / pixel;
        return rotatePoint((point - 0.5 - vec2(offsetX, offsetY)) * aspect, -radians(rotation)) / scale;
    }

    vec3 sampleField(vec2 point) {
        vec2 aspect = max(pixel.x, pixel.y) / pixel;
        vec2 coord = rotatePoint(point * scale, radians(rotation)) / aspect + 0.5 + vec2(offsetX, offsetY);
        return sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
    }

    float angleOf(vec2 point) {
        return dot(point, point) < 0.00000001 ? 0.0 : atan(point.y, point.x);
    }

    float hash(vec2 point) {
        vec3 h = fract(point.xyx * vec3(0.1031, 0.1030, 0.0973));
        h += dot(h, h.yzx + 33.33);
        return fract((h.x + h.y) * h.z);
    }

    vec2 hash2(vec2 point) {
        return vec2(hash(point), hash(point + vec2(17.17, 47.23)));
    }
"""

private const val CONCENTRIC_BREAKS = """
    float band = floor(r * frequency);
    vec2 offset = hash2(vec2(band, 17.0)) - 0.5;
    float strength = intensity * exp(-r * dampening);
    color = sampleField(rotatePoint(p, offset.x * distortion * strength) + offset * strength / frequency);
"""

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.ColumnStreak::class
)
internal val ColumnStreakFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float column = floor(p.x * count);
        float levels = mix(4.0, 64.0, hash(vec2(column, 1.0)) * variability);
        p.y = mix(p.y, (floor(p.y * levels) + 0.5) / levels, intensity);
        color = sampleField(p);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.ConcentricCircleBreaks::class
)
internal val ConcentricCircleBreaksFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float r = length(p);
        $CONCENTRIC_BREAKS
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.ConcentricSquareBreaks::class
)
internal val ConcentricSquareBreaksFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float r = max(abs(p.x), abs(p.y));
        $CONCENTRIC_BREAKS
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.InlineBreaks::class
)
internal val InlineBreaksFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float line = floor(p.y * frequency);
        float shift = hash(vec2(line, 13.0)) - 0.5;
        p.y += sin(p.x * 12.0 + line) * intensity * distortion / frequency;
        p.x += shift * intensity * 0.4;
        color = sampleField(p);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.RadialStreak::class
)
internal val RadialStreakFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float segment = floor(angleOf(p) / 6.2831853 * count);
        float target = radius * (0.7 + 0.3 * hash(vec2(segment, 3.0)));
        color = sampleField(p * mix(1.0, target / max(length(p), 0.00001), intensity));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.RandomColorDispersion::class
)
internal val RandomColorDispersionFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        vec2 delta = (hash2(floor(p * 24.0) + seed) - 0.5) * intensity * 0.15;
        color.r = sampleField(p + delta).r;
        color.b = sampleField(p - delta).b;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.SpiralBreaks::class
)
internal val SpiralBreaksFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float segment = floor((angleOf(p) + length(p) * 8.0) / 6.2831853 * count);
        vec2 offset = hash2(vec2(segment, 3.0)) - 0.5;
        color = sampleField(rotatePoint(p, offset.x * intensity * distortion) + offset * intensity * 0.15);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.StreakCircles::class
)
internal val StreakCirclesFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        vec2 aspect = max(pixel.x, pixel.y) / pixel;
        for (int i = 0; i < 64; i++) {
            if (float(i) >= count) break;
            vec2 center = (hash2(vec2(float(i), seed)) - 0.5) * aspect;
            float r = length(p - center);
            float limit = radius * (0.3 + hash(vec2(float(i), seed + 7.0)));
            if (r < limit) {
                float ring = floor(r / limit * layers) / layers;
                color = mix(color, sampleField(center + vec2(ring * limit, 0.0)), intensity);
            }
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.StreakExpand::class
)
internal val StreakExpandFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float mapped = sign(p.y) * max(abs(p.y) - size * 0.5, 0.0);
        p.y = mix(p.y, mapped, intensity);
        color = sampleField(p);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.TiledStreak::class
)
internal val TiledStreakFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        vec2 cell = floor(p * frequency);
        vec2 local = fract(p * frequency) - 0.5;
        vec2 center = (cell + 0.5) / frequency;
        vec2 mapped = center + vec2(length(local), sin(angleOf(local)) * (1.0 - balance) * 0.2) / frequency;
        mapped += (hash2(cell + seed) - 0.5) * variability / frequency;
        color = sampleField(mix(p, mapped, intensity));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.BlockGlitch::class
)
internal val BlockGlitchFilter = VideoShader(
    body = """
        float side = max(4.0, floor(blockSize / pixel.x));
        vec2 cell = floor(screenUV / pixel / side);
        vec3 h = fract((cell.xyx + 13.37) * vec3(0.1031, 0.1030, 0.0973));
        h += dot(h, h.yzx + 33.33);
        vec3 noise = fract((h.xxy + h.yzz) * h.zyx);
        if (noise.x < strength * 0.4) {
            vec2 limit = vec2(floor(0.15 * strength / pixel.x), side);
            vec2 offset = floor(noise.yz * (2.0 * limit + 1.0)) - limit;
            color = sampleScreen(screenUV + offset * pixel);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GLITCH,
    filter = Filter.PixelMelt::class
)
internal val PixelMeltFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        vec2 band = vec2(point.x, floor((point.y + mod(point.x * 17.0, 23.0)) / max(1.0, maxDrop * 0.5)));
        vec3 h = fract((band.xyx + 1.0) * vec3(0.1031, 0.1030, 0.0973));
        h += dot(h, h.yzx + 33.33);
        float drop = floor(fract((h.x + h.y) * h.z) * maxDrop * strength + 0.5);
        color = sampleScreen(screenUV - vec2(0.0, drop * pixel.y));
    """
)