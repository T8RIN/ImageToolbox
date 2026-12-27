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

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.Dehaze::class
)
internal val DehazeFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        float dark = min(color.r, min(color.g, color.b));
        for (int i = 0; i < 24; ++i) {
            vec3 tap = sampleScreen(screenUV + radius * pixel * diskPoint(float(i), 24.0));
            dark = min(dark, min(tap.r, min(tap.g, tap.b)));
        }
        float transmission = max(0.2, 1.0 - omega * dark);
        color = (color - 1.0) / transmission + 1.0;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.UnderwaterRestoration::class
)
internal val UnderwaterRestorationFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        float prior = min(1.0 - color.r, min(color.g, color.b));
        vec3 average = color;
        for (int i = 0; i < 24; ++i) {
            vec3 tap = sampleScreen(screenUV + radius * pixel * diskPoint(float(i), 24.0));
            prior = min(prior, min(1.0 - tap.r, min(tap.g, tap.b)));
            average += tap;
        }
        average /= 25.0;
        vec3 restored = color;
        restored.r += redRecovery * max(0.0, average.g - average.r) * color.g * (1.0 - color.r);
        vec3 water = vec3(average.r, max(0.65, average.g), max(0.8, average.b));
        restored = water + (restored - water) / max(0.22, 1.0 - restoration * prior);
        color = mix(color, clamp(restored, 0.0, 1.0), strength);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.ColorSpillSuppression::class
)
internal val ColorSpillSuppressionFilter = VideoShader(
    body = """
        vec3 keyed = filterColor == 0.0 ? color : color.rbg;
        float spill = max(0.0, keyed.g - max(keyed.r, keyed.b) - tolerance);
        keyed.g -= spill * strength;
        keyed.rb += vec2(spill * recovery * strength);
        color = filterColor == 0.0 ? keyed : keyed.rbg;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.SpecularHighlightSuppression::class
)
internal val SpecularHighlightSuppressionFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec3 sum = vec3(0.0);
        float total = 0.0;
        if (luma > threshold) {
            for (int i = 0; i < 32; ++i) {
                vec2 d = diskPoint(float(i), 32.0);
                vec3 tap = sampleScreen(screenUV + radius * pixel * d);
                float y = dot(tap, vec3(0.2126, 0.7152, 0.0722));
                float weight = (1.0 - smoothstep(threshold, 1.0, y)) / (0.05 + dot(d, d));
                sum += tap * weight;
                total += weight;
            }
            if (total > 0.0) color = mix(color, sum / total, strength * smoothstep(threshold, 1.0, luma));
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.Kuwahara::class
)
internal val KuwaharaFilter = VideoShader(
    body = """
        float best = 4.0;
        for (int q = 0; q < 4; ++q) {
            vec2 signQ = vec2(mod(float(q), 2.0), floor(float(q) / 2.0)) * 2.0 - 1.0;
            vec3 sum = vec3(0.0);
            vec3 squares = vec3(0.0);
            for (int i = 0; i < 4; ++i) {
                for (int j = 0; j < 4; ++j) {
                    vec2 offset = vec2(float(i), float(j)) * (radius / 3.0);
                    vec3 tap = sampleScreen(screenUV + offset * pixel * signQ);
                    sum += tap;
                    squares += tap * tap;
                }
            }
            vec3 mean = sum / 16.0;
            float variance = dot(abs(squares / 16.0 - mean * mean), vec3(1.0));
            if (variance < best) {
                color = mean;
                best = variance;
            }
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.GuidedSmoothing::class
)
internal val GuidedSmoothingFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec3 mean = color;
        vec3 guideValue = guide == 0.0 ? vec3(luma) : color;
        vec3 meanGuide = guideValue;
        vec3 correlation = color * guideValue;
        vec3 squares = guideValue * guideValue;
        for (int i = 0; i < 32; ++i) {
            vec3 tap = sampleScreen(screenUV + radius * pixel * diskPoint(float(i), 32.0));
            vec3 g = guide == 0.0 ? vec3(dot(tap, vec3(0.2126, 0.7152, 0.0722))) : tap;
            mean += tap;
            meanGuide += g;
            correlation += g * tap;
            squares += g * g;
        }
        mean /= 33.0;
        meanGuide /= 33.0;
        vec3 covariance = correlation / 33.0 - mean * meanGuide;
        vec3 variance = max(squares / 33.0 - meanGuide * meanGuide, vec3(0.0));
        vec3 slope = covariance / (variance + max(epsilon, 0.000001));
        color = mix(color, slope * (guideValue - meanGuide) + mean, strength);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.AdaptiveBinarization::class
)
internal val AdaptiveBinarizationFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        float sum = luma;
        float squares = luma * luma;
        float darkest = luma;
        for (int i = 0; i < 32; ++i) {
            vec3 tap = sampleScreen(screenUV + radius * pixel * diskPoint(float(i), 32.0));
            float y = dot(tap, vec3(0.2126, 0.7152, 0.0722));
            sum += y;
            squares += y * y;
            darkest = min(darkest, y);
        }
        float mean = sum / 33.0;
        float deviation = sqrt(max(0.0, squares / 33.0 - mean * mean));
        float level = mean * (1.0 + coefficient * (deviation / dynamicRange - 1.0));
        if (algorithm == 1.0) level = mean + coefficient * deviation;
        if (algorithm == 2.0) level = mean + coefficient * (deviation / dynamicRange - 1.0) * (mean - darkest);
        if (algorithm == 3.0) level = mean + coefficient * sqrt(squares / 33.0 + deviation * deviation);
        color = mix(ink.rgb, paper.rgb, abs(step(level, luma) - invert));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.ShockSharpening::class
)
internal val ShockSharpeningFilter = VideoShader(
    body = """
        vec2 dx = vec2(pixel.x * smoothing, 0.0);
        vec2 dy = vec2(0.0, pixel.y * smoothing);
        vec3 left = sampleAt(uv - dx), right = sampleAt(uv + dx);
        vec3 up = sampleAt(uv - dy), down = sampleAt(uv + dy);
        vec3 low = min(min(left, right), min(up, down));
        vec3 high = max(max(left, right), max(up, down));
        vec3 laplacian = left + right + up + down - 4.0 * color;
        vec3 gradient = sqrt((right-left)*(right-left) + (up-down)*(up-down)) * 0.5;
        for (int i = 0; i < 40; ++i) {
            if (float(i) >= iterations) break;
            color = clamp(color - sign(laplacian) * gradient * strength * 0.09, low, high);
            laplacian = left + right + up + down - 4.0 * color;
        }
    """
)

private const val NOISE_CHANNELS = """
    mat3 toYuv = mat3(0.299, -0.169, 0.5, 0.587, -0.331, -0.419, 0.114, 0.5, -0.081);
    mat3 toRgb = mat3(1.0, 1.0, 1.0, 0.0, -0.344, 1.772, 1.402, -0.714, 0.0);
    vec3 noise = vec3(luminanceNoise, ntscChromaNoise, ntscChromaNoise);
"""

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.WaveletDenoise::class
)
internal val WaveletDenoiseFilter = VideoShader(
    body = """
        $NOISE_CHANNELS
        vec3 base = toYuv * color;
        vec3 removed = vec3(0.0);
        for (int i = 0; i < 4; ++i) {
            if (float(i) >= levels) break;
            vec2 d = pixel * exp2(float(i));
            vec3 h = toYuv * sampleScreen(screenUV + vec2(d.x, 0.0));
            vec3 v = toYuv * sampleScreen(screenUV + vec2(0.0, d.y));
            vec3 c = toYuv * sampleScreen(screenUV + d);
            vec3 horizontal = (base - h + v - c) * 0.25;
            vec3 vertical = (base + h - v - c) * 0.25;
            vec3 diagonal = (base - h - v + c) * 0.25;
            vec3 threshold = noise * exp2(-float(i));
            removed += clamp(horizontal, -threshold, threshold) + clamp(vertical, -threshold, threshold)
                + clamp(diagonal, -threshold, threshold);
            base = (base + h + v + c) * 0.25;
        }
        color -= toRgb * removed * strength;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.ENHANCEMENT,
    filter = Filter.NonLocalMeans::class
)
internal val NonLocalMeansFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        $NOISE_CHANNELS
        vec3 center = toYuv * color;
        vec3 sum = center;
        vec3 total = vec3(1.0);
        vec3 variance = max(noise * noise / (255.0 * 255.0), vec3(0.000001));
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        vec3 right = toYuv * sampleScreen(screenUV + dx);
        vec3 down = toYuv * sampleScreen(screenUV + dy);
        for (int i = 0; i < 16; ++i) {
            vec2 d = diskPoint(float(i), 16.0);
            vec2 p = screenUV + floor(d * (searchWindow * 0.5) + 0.5) * pixel;
            vec3 tap = toYuv * sampleScreen(p);
            vec3 a = tap - center;
            vec3 b = toYuv * sampleScreen(p + dx) - right;
            vec3 c = toYuv * sampleScreen(p + dy) - down;
            vec3 error = (a*a + b*b + c*c) / 3.0;
            vec3 weight = exp(-max(vec3(0.0), error / variance - 2.0)) * step(vec3(0.00001), noise);
            sum += tap * weight;
            total += weight;
        }
        color += strength * (toRgb * (sum / total - center));
    """
)