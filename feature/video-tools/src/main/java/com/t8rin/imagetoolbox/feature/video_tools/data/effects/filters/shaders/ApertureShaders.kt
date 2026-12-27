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

internal const val DISK_SAMPLING = """
    vec2 diskPoint(float index, float count) {
        float angle = index * 2.39996323;
        return vec2(cos(angle), sin(angle)) * sqrt((index + 0.5) / count);
    }
"""

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.Bokeh::class
)
internal val BokehFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        float sector = 6.2831853 / amount;
        float extent = 0.5 * max(3.0, size);
        for (int i = 0; i < 40; ++i) {
            float phase = mod(float(i) * 2.39996323, sector) - 0.5 * sector;
            vec2 offset = diskPoint(float(i), 40.0) * cos(0.5 * sector) / cos(phase);
            color = max(color, sampleScreen(screenUV + pixel * floor(offset * extent + 0.5)));
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.LensBlur::class
)
internal val LensBlurFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        float sector = 6.2831853 / sides;
        vec3 sum = vec3(0.0);
        float weight = 0.0;
        for (int i = 0; i < 40; ++i) {
            float phase = mod(float(i) * 2.39996323, sector) - 0.5 * sector;
            vec2 offset = diskPoint(float(i), 40.0) * cos(0.5 * sector) / cos(phase);
            vec3 tap = sampleScreen(screenUV + offset * radius * pixel);
            float gain = 1.0 + bloom * max(0.0, max(max(tap.r, tap.g), tap.b) - threshold / 255.0);
            sum += tap * tap * gain;
            weight += gain;
        }
        color = sqrt(sum / weight);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.CircleBlur::class
)
internal val CircleBlurFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec3 sum = color;
        for (int i = 0; i < 32; ++i) {
            vec2 offset = diskPoint(float(i), 32.0) * floor(size * 0.5);
            sum += sampleScreen(screenUV + offset * pixel);
        }
        color = sum / 33.0;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.RingBlur::class
)
internal val RingBlurFilter = VideoShader(
    body = """
        vec3 sum = vec3(0.0);
        for (int i = 0; i < 32; ++i) {
            float angle = float(i) * 0.19634954;
            sum += sampleAt(uv + pixel * vec2(cos(angle), sin(angle)) * floor(size * 0.5));
        }
        color = sum / 32.0;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.CrossBlur::class
)
internal val CrossBlurFilter = VideoShader(
    body = """
        vec3 sum = color;
        for (int i = 1; i <= 8; ++i) {
            vec2 d = pixel * (float(i) * floor(size * 0.5) / 8.0);
            sum += sampleAt(uv + vec2(d.x, 0.0)) + sampleAt(uv - vec2(d.x, 0.0));
            sum += sampleAt(uv + vec2(0.0, d.y)) + sampleAt(uv - vec2(0.0, d.y));
        }
        color = sum / 33.0;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.StarBlur::class
)
internal val StarBlurFilter = VideoShader(
    body = """
        vec3 sum = color;
        for (int ray = 0; ray < 8; ++ray) {
            float angle = float(ray) * 0.78539816;
            vec2 dir = vec2(cos(angle), sin(angle)) * pixel * floor(size * 0.5);
            for (int i = 1; i <= 5; ++i) {
                sum += sampleAt(uv + dir * (float(i) / 5.0));
            }
        }
        color = sum / 41.0;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.PoissonBlur::class
)
internal val PoissonBlurFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec3 sum = color;
        float total = 1.0;
        for (int i = 0; i < 32; ++i) {
            vec2 d = diskPoint(float(i), 32.0);
            float weight = pow(1.0 + dot(d,d) * 9.0, -1.5);
            sum += sampleScreen(screenUV + pixel * d * kernelSize * 0.5) * weight;
            total += weight;
        }
        color = sum / total;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.LinearTiltShift::class
)
internal val LinearTiltShiftFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec2 delta = (screenUV - vec2(anchorX, anchorY)) * max(pixel.x, pixel.y) / pixel;
        float height = abs(dot(delta, vec2(-sin(radians(angle)), cos(radians(angle)))));
        float defocus = smoothstep(holeRadius, holeRadius + 0.2, height);
        if (defocus > 0.0) {
            vec3 sum = color;
            for (int i = 0; i < 32; ++i) {
                vec2 d = diskPoint(float(i), 32.0);
                float edge = 1.0 - exp(-0.5 * blurRadius * blurRadius / (sigma * sigma));
                float r = sqrt(-2.0 * log(max(0.0001, 1.0 - dot(d, d) * edge)));
                sum += sampleScreen(screenUV + pixel * normalize(d) * (defocus * sigma * r));
            }
            color = sum / 33.0;
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.EnhancedZoomBlur::class
)
internal val EnhancedZoomBlurFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec2 delta = screenUV - vec2(centerX, centerY);
        float a = radians(angle);
        vec2 dir = mat2(cos(a), sin(a), -sin(a), cos(a)) * (delta / pixel);
        vec2 stepSize = dir * pixel * strength * max(pixel.x, pixel.y);
        vec3 sum = color;
        float total = 1.0;
        for (int i = 1; i <= 16; ++i) {
            float t = float(i) * min(radius, 3.0 * sigma) / 16.0;
            float weight = exp(-0.5 * t * t / (sigma * sigma));
            sum += (sampleScreen(screenUV + t * stepSize) + sampleScreen(screenUV - t * stepSize)) * weight;
            total += 2.0 * weight;
        }
        color = sum / total;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.AdaptiveBlur::class
)
internal val AdaptiveBlurFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec3 sum = color;
        float total = 1.0;
        for (int i = 0; i < 24; ++i) {
            vec2 d = diskPoint(float(i), 24.0);
            vec3 tap = sampleScreen(screenUV + d * pixel * radius);
            vec3 diff = (tap - color) * 255.0 / max(threshold, 0.01);
            float weight = exp(-0.5 * dot(diff, diff) - dot(d, d));
            sum += tap * weight;
            total += weight;
        }
        color = sum / total;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.MedianBlur::class
)
internal val MedianBlurFilter = VideoShader(
    body = """
        vec3 samples[9];
        for (int i = 0; i < 9; ++i) {
            vec2 d = vec2(mod(float(i), 3.0), floor(float(i) / 3.0)) - 1.0;
            samples[i] = sampleAt(uv + pixel * radius * d);
        }
        for (int i = 0; i < 5; ++i) {
            for (int j = 8; j > 0; --j) {
                if (j <= i) break;
                vec3 lower = min(samples[j - 1], samples[j]);
                samples[j] = max(samples[j - 1], samples[j]);
                samples[j - 1] = lower;
            }
        }
        color = samples[4];
    """
)

internal const val BLUR_NOISE = """
    vec2 scatter(vec2 p) {
        vec3 h = fract(p.xyx * vec3(0.1031, 0.1030, 0.0973));
        h += dot(h, h.yzx + 33.33);
        return fract((h.xx + h.yz) * h.zy) * 2.0 - 1.0;
    }
"""

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.Diffuse::class
)
internal val DiffuseFilter = VideoShader(
    functions = BLUR_NOISE,
    body = """
        vec2 offset = scatter(floor(screenUV / pixel));
        color = sampleScreen(screenUV + offset * scale * pixel);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.BLUR,
    filter = Filter.ShuffleBlur::class
)
internal val ShuffleBlurFilter = VideoShader(
    functions = BLUR_NOISE,
    body = """
        vec2 p = floor(screenUV / pixel);
        vec3 sum = color;
        float count = 1.0;
        for (int i = 0; i < 16; ++i) {
            vec2 d = scatter(p + float(i) * 17.0);
            vec3 tap = sampleScreen(screenUV + radius * pixel * d);
            float delta = dot(tap - color, vec3(0.2126, 0.7152, 0.0722));
            if (delta <= threshold) {
                sum += tap;
                count += 1.0;
            }
        }
        color = sum / count;
    """
)