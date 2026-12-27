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
    group = FilterGroups.DISTORTION,
    filter = Filter.LenticularPrint::class
)
internal val LenticularPrintFilter = VideoShader(
    body = """
        vec2 axis = vec2(cos(radians(rotation)), sin(radians(rotation)));
        float pitch = lensWidth / (720.0 * max(pixel.x, pixel.y));
        float position = dot((screenUV - 0.5) / pixel, axis) / pitch;
        float local = 2.0 * fract(position + 0.5) - 1.0;
        float normal = asin(local * 0.95);
        float incidence = radians(viewAngle) - normal;
        float bend = incidence - asin(clamp(sin(incidence) / refraction, -1.0, 1.0));
        vec2 coord = screenUV + axis * pixel * (sin(bend) * 0.75 * pitch);
        float light = normal * 2.0 - radians(viewAngle) + 0.65;
        float highlight = exp(-light * light * 9.0);
        vec3 lens = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
        lens *= 1.0 - gloss * 0.35 * local * local;
        lens += (1.0 - lens) * highlight * gloss;
        color = mix(color, lens, strength);
    """
)

@VideoFilterDefinition(group = FilterGroups.DISTORTION)
internal val FishEyeFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_fish_eye,
        help = R.string.filter_help_gmic_filter_fish_eye
    ),
    amountTitle = R.string.radius,
    detailTitle = R.string.amplitude,
    body = """
        vec2 p = screenUV - 0.5;
        float radius = amount * 0.01 * length(0.5 / pixel);
        float distanceToCenter = length(p / pixel);
        if (distanceToCenter < radius && detail > 0.0) {
            float radial = distanceToCenter / radius;
            float angle = detail * 0.0065;
            float factor = tan(radial * angle) / (max(radial, 0.00001) * tan(angle));
            color = sampleScreen(0.5 + p * factor);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.WaterDrop::class
)
internal val WaterDropFilter = VideoShader(
    animated = true,
    body = """
        vec2 center = vec2(centreX, centreY);
        vec2 p = screenUV - center;
        float distanceToCenter = length(p / pixel) * 2.0 * min(pixel.x, pixel.y);
        if (distanceToCenter < radius) {
            float wave = sin(6.2831853 * (distanceToCenter / wavelength - seconds) - radians(phase));
            float fade = smoothstep(0.0, wavelength * 0.25, distanceToCenter) * (1.0 - distanceToCenter / radius);
            float displacement = amplitude * wave * fade / max(distanceToCenter, 0.00001);
            color = sampleScreen(screenUV + p * displacement);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.DISTORTION)
internal val WarpByIntensityFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_warp_by_intensity,
        help = R.string.video_filter_help_warp_by_intensity
    ),
    amountTitle = R.string.horizontal,
    detailTitle = R.string.vertical,
    body = """
        vec2 shift = vec2(amount, detail) * 0.01 * (luma - 0.5);
        vec2 coord = screenUV + shift;
        color = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.GlassRectTiles::class
)
internal val GlassRectTilesFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        vec2 local = fract(p * frequency + 0.5) - 0.5;
        vec2 q = p + local * (intensity + distortion * dot(local, local) * 4.0) / frequency;
        color = sampleField(q);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.SpiralArms::class
)
internal val SpiralArmsFilter = VideoShader(
    functions = FIELD_TRANSFORM,
    body = """
        vec2 p = toField(screenUV);
        float r = length(p);
        float angle = angleOf(p) / 6.2831853;
        color = sampleScreen(fract(vec2(angle * count + r * intensity, r)));
    """
)

@VideoFilterDefinition(group = FilterGroups.DISTORTION)
internal val WaterReflectionFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_water_reflection,
        help = R.string.video_filter_help_water_reflection
    ),
    amountTitle = R.string.gmic_param_height,
    detailTitle = R.string.amplitude,
    animated = true,
    body = """
        float waterline = 1.0 - amount * 0.01;
        if (screenUV.y > waterline) {
            float depth = (screenUV.y - waterline) / (1.0 - waterline);
            float x = screenUV.x * (pixel.y / pixel.x);
            float z = log(1.0 + 6.0 * depth);
            float a = sin(57.0 * z + 3.0 * sin(7.0 * x + seconds) - 2.0 * seconds);
            float b = sin(93.0 * z - 17.0 * x + 2.0 * sin(12.0 * x - seconds) + 3.0 * seconds);
            float c = sin(241.0 * z + 23.0 * x + 3.0 * a + 4.0 * seconds);
            float ripple = (a + 0.65 * b + 0.3 * c) * detail * 0.01;
            vec2 coord = vec2(screenUV.x, waterline - min(waterline, 1.0 - waterline) * depth);
            coord += vec2(0.012 * b * pixel.x / pixel.y, 0.05) * ripple * sqrt(depth);
            vec3 reflected = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
            color = reflected * mix(vec3(0.9), vec3(0.42, 0.55, 0.65), depth);
            color += 0.18 * max(0.0, ripple) * (1.0 - color);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.FractalGlass::class
)
internal val FractalGlassFilter = VideoShader(
    body = """
        vec2 aspect = max(pixel.x, pixel.y) / pixel;
        vec2 point = (screenUV - 0.5) * aspect / max(strength, 0.0001);
        vec2 displacement = vec2(0.0);
        float gain = 0.5;
        for (int i = 0; i < 4; ++i) {
            vec2 cell = floor(point);
            vec2 f = fract(point);
            f = f * f * (3.0 - 2.0 * f);
            vec4 x = mod(cell.x + vec4(0.0, 1.0, 0.0, 1.0), 289.0);
            vec4 y = mod(cell.y + vec4(0.0, 0.0, 1.0, 1.0), 289.0);
            vec4 h = mod(x * (34.0 * x + 1.0) + y, 289.0);
            h = mod(h * (34.0 * h + 1.0), 289.0);
            vec4 blend = vec4(1.0 - f.x, f.x, 1.0 - f.x, f.x) * vec4(1.0 - f.y, 1.0 - f.y, f.y, f.y);
            vec4 dx = fract(h * 0.618034) * 2.0 - 1.0;
            vec4 dy = fract(h * 0.414214) * 2.0 - 1.0;
            displacement += gain * vec2(dot(dx, blend), dot(dy, blend));
            point = mat2(1.6, 1.2, -1.2, 1.6) * point;
            gain *= 0.5;
        }
        vec2 coord = screenUV + amplitude * displacement / aspect;
        color = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
    """
)