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

internal const val GAUSSIAN_PAIR = """
    vec3 fine = color;
    vec3 coarse = color;
    for (int i = 0; i < 16; i++) {
        vec2 disk = diskPoint(float(i), 16.0);
        vec2 pos = normalize(disk) * sqrt(-2.0 * log(1.0 - dot(disk, disk)));
        fine += sampleScreen(screenUV + pos * fineStep) + sampleScreen(screenUV - pos * fineStep);
        coarse += sampleScreen(screenUV + pos * coarseStep) + sampleScreen(screenUV - pos * coarseStep);
    }
    fine /= 33.0;
    coarse /= 33.0;
"""

private const val STRUCTURE_TENSOR = """
    vec3 tensor = vec3(0.0);
    vec3 weights = vec3(0.2126, 0.7152, 0.0722);
    vec2 dx = vec2(pixel.x, 0.0);
    vec2 dy = vec2(0.0, pixel.y);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 point = screenUV + stride * vec2(float(x), float(y));
            float gx = dot(sampleScreen(point + dx) - sampleScreen(point - dx), weights);
            float gy = dot(sampleScreen(point + dy) - sampleScreen(point - dy), weights);
            float weight = (x == 0 ? 0.5 : 0.25) * (y == 0 ? 0.5 : 0.25);
            tensor += weight * vec3(gx * gx, gy * gy, gx * gy);
        }
    }
    vec2 components = vec2(tensor.x - tensor.y, 2.0 * tensor.z);
    float contrast = length(components);
    vec2 direction = components / max(contrast, 0.0000001);
"""

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.Chrome::class)
internal val ChromeFilter = VideoShader(
    body = """
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        vec3 weights = vec3(0.2126, 0.7152, 0.0722);
        float gx = dot(sampleScreen(screenUV + dx) - sampleScreen(screenUV - dx), weights);
        float gy = dot(sampleScreen(screenUV + dy) - sampleScreen(screenUV - dy), weights);
        vec3 normal = normalize(vec3(-gx * 4.0, -gy * 4.0, 1.0));
        vec3 reflection = reflect(vec3(0.0, 0.0, -1.0), normal);
        float environment = 0.5 + 0.5 * reflection.y;
        float base = 0.72 * luma + 0.28 * environment;
        float metal = base + amount * 0.5 * sin(base * 6.2831853);
        float highlight = pow(max(0.0, dot(reflection, vec3(-0.36, -0.48, 0.8))), 16.0);
        color = vec3(1.0 - exp(-exposure * max(0.0, metal + highlight)));
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.Contour::class)
internal val ContourFilter = VideoShader(
    body = """
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        vec3 weights = vec3(0.2126, 0.7152, 0.0722);
        float a = dot(sampleAt(uv + dx), weights);
        float b = dot(sampleAt(uv - dx), weights);
        float c = dot(sampleAt(uv + dy), weights);
        float d = dot(sampleAt(uv - dy), weights);
        float width = max(max(abs(luma - a), abs(luma - b)), max(abs(luma - c), abs(luma - d))) * levels;
        float distanceToLine = abs(fract(luma * levels + offset / 255.0 + 0.5) - 0.5);
        float line = 1.0 - smoothstep(0.0, max(width, 0.00001), distanceToLine);
        color = mix(color, filterColor.rgb, filterColor.a * scale * line * min(1.0, width * 150.0));
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.LocalBinaryPattern::class)
internal val LocalBinaryPatternFilter = VideoShader(
    body = """
        float code = 0.0;
        for (int i = 0; i < 8; i++) {
            float angle = float(i) * 0.78539816;
            vec2 offset = radius * pixel * vec2(cos(angle), sin(angle));
            float value = dot(sampleScreen(screenUV + offset), vec3(0.2126, 0.7152, 0.0722));
            code += step(luma + tolerance, value) * exp2(float(i));
        }
        color = mix(color, vec3(code / 255.0), strength);
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS)
internal val LocalOrientationFilter = VideoShader(
    info = FilterInfo(
        R.string.gmic_filter_local_orientation,
        R.string.video_filter_help_local_orientation
    ),
    amountTitle = R.string.gmic_param_smoothness,
    detailTitle = R.string.gmic_param_minimum_threshold,
    body = """
        vec2 stride = pixel * (1.0 + amount);
        $STRUCTURE_TENSOR
        vec3 hue = vec3(direction.x, dot(direction, vec2(-0.5, 0.866025)), dot(direction, vec2(-0.5, -0.866025)));
        float level = detail * 0.01;
        float mask = smoothstep(level, level + 0.14, sqrt(contrast));
        color = (0.5 + 0.5 * hue) * mask;
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS)
internal val IsophotesFilter = VideoShader(
    info = FilterInfo(R.string.gmic_filter_isophotes, R.string.video_filter_help_isophotes),
    amountTitle = R.string.levels,
    detailTitle = R.string.gmic_param_smoothness,
    body = """
        vec2 stride = pixel * detail * 0.5;
        float value = 0.0;
        for (int y = -2; y <= 2; y++) {
            for (int x = -2; x <= 2; x++) {
                vec2 pos = vec2(float(x), float(y));
                vec3 rgb = sampleAt(uv + pos * stride);
                value += 0.16210282 * exp(-0.5 * dot(pos, pos)) * dot(rgb, vec3(0.2126, 0.7152, 0.0722));
            }
        }
        float band = (floor(min(0.99999, value) * amount) + 0.5) / amount;
        color = 0.5 + 0.5 * cos(6.2831853 * (vec3(0.60, 0.25, 0.0) + band * 0.8));
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.MorphologicalGradient::class)
internal val MorphologicalGradientFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec3 low = color;
        vec3 high = color;
        float radius = floor(justSize / (useCircleKernel > 0.5 ? 3.0 : 2.0));
        for (int i = 0; i < 48; i++) {
            vec2 d = diskPoint(float(i), 48.0);
            if (i >= 32) d = normalize(d);
            if (useCircleKernel < 0.5) d *= length(d) / max(abs(d.x), abs(d.y));
            vec2 pos = floor(d * radius + 0.5);
            vec2 coord = screenUV + pos * pixel;
            vec3 rgb = sampleScreen(1.0 - abs(mod(coord, 2.0) - 1.0));
            low = min(low, rgb);
            high = max(high, rgb);
        }
        color = high - low;
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.DoG::class)
internal val DoGFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec2 fineStep = pixel * radius;
        vec2 coarseStep = pixel * secondRadius;
        $GAUSSIAN_PAIR
        color = clamp((fine - coarse) * 5.0, 0.0, 1.0);
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.LocalEntropyMap::class)
internal val LocalEntropyMapFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        mat4 dark = mat4(0.0);
        mat4 light = mat4(0.0);
        for (int tap = 0; tap < 32; tap++) {
            vec2 pos = diskPoint(float(tap), 32.0) * radius;
            vec3 rgb = tap == 0 ? color : sampleScreen(screenUV + pixel * pos);
            float bin = min(bins - 1.0, floor(dot(rgb, vec3(0.2126, 0.7152, 0.0722)) * bins));
            vec4 count = 1.0 - step(0.5, abs(vec4(0.0, 1.0, 2.0, 3.0) - mod(bin, 4.0)));
            float row = floor(bin * 0.25);
            for (int i = 0; i < 4; i++) {
                if (row == float(i)) dark[i] += count;
                if (row == float(i + 4)) light[i] += count;
            }
        }
        vec4 entropy = vec4(0.0);
        for (int i = 0; i < 4; i++) {
            vec4 p = dark[i] / 32.0;
            vec4 q = light[i] / 32.0;
            entropy -= p * log2(max(p, vec4(0.03125))) + q * log2(max(q, vec4(0.03125)));
        }
        float value = dot(entropy, vec4(1.0)) / log2(bins);
        color = mix(color, vec3(min(1.0, gain * value)), strength);
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.PhotoelasticStress::class)
internal val PhotoelasticStressFilter = VideoShader(
    body = """
        vec2 stride = pixel * smoothing * 0.5;
        $STRUCTURE_TENSOR
        float polarizer = radians(angle * 2.0);
        float transmission = dot(direction, vec2(-sin(polarizer), cos(polarizer)));
        vec3 retardance = load * sqrt(contrast) * vec3(6.19, 7.45, 8.89);
        vec3 light = transmission * sin(retardance);
        vec3 fringe = light * light + ambient * color;
        color = mix(color, clamp(fringe, 0.0, 1.0), strength);
    """
)