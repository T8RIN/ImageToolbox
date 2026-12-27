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

@VideoFilterDefinition(group = FilterGroups.LIGHT, filter = Filter.Bloom::class)
internal val BloomFilter = VideoShader(
    body = """
        vec3 blurred = vec3(0.0);
        vec2 dir = vec2(1.0, 0.0);
        float knee = threshold * softKnee + 0.00001;
        for (int i = 0; i < 32; i++) {
            dir = mat2(-0.73737, 0.67549, -0.67549, -0.73737) * dir;
            vec2 offset = dir * pixel * radius * sqrt((float(i) + 0.5) / 32.0);
            vec3 tap = sampleAt(uv + offset);
            float peak = max(tap.r, max(tap.g, tap.b));
            float glow = clamp(peak - threshold + knee, 0.0, 2.0 * knee);
            blurred += tap * max(glow * glow / (4.0 * knee), peak - threshold) / max(peak, 0.00001);
        }
        blurred /= 32.0;
        color = pow((color + blurred * intensity) * exp2(exposure), vec3(1.0 / max(gamma, 0.01)));
    """
)

internal fun sketchShader(flipY: Boolean) = """
precision highp float;
varying highp vec2 textureCoordinate;
uniform sampler2D inputImageTexture;
uniform sampler2D original;
uniform vec2 pixel;
uniform float kernelSize;

$REFLECT_101

vec3 dilate(vec2 uv) {
    vec3 value = vec3(0.0);
    for (int i = 0; i < 9; i++) {
        if (float(i) >= kernelSize) break;
        float dy = (floor(kernelSize * 0.5) - float(i)) * pixel.y;
        value = max(value, texture2D(inputImageTexture, reflect101(uv + vec2(0.0, dy))).rgb);
    }
    return value;
}

vec3 median(vec3 a, vec3 b, vec3 c) {
    return max(min(a, b), min(max(a, b), c));
}

void main() {
    vec2 uv = textureCoordinate;
    vec3 lower = vec3(0.0);
    vec3 upper = vec3(1.0);
    vec3 middle[3];
    vec2 offset = vec2(pixel.x * 12.0, 0.0);
    for (int i = 0; i < 3; i++) {
        vec2 point = uv + vec2(0.0, (float(i) - 1.0) * pixel.y * 12.0);
        vec3 a = dilate(point - offset);
        vec3 b = dilate(point);
        vec3 c = dilate(point + offset);
        lower = max(lower, min(a, min(b, c)));
        upper = min(upper, max(a, max(b, c)));
        middle[i] = median(a, b, c);
    }
    vec3 paper = median(lower, median(middle[0], middle[1], middle[2]), upper);
    ${if (flipY) "uv.y = 1.0 - uv.y;" else ""}
    vec4 src = texture2D(original, uv);
    gl_FragColor = vec4(1.0 - abs(src.rgb - paper), src.a);
}
"""

@VideoFilterDefinition(group = FilterGroups.ENHANCEMENT)
internal val DenoiseFilter = VideoShader(
    info = FilterInfo(R.string.type_denoise, R.string.video_filter_help_type_denoise),
    body = """
        float cutoff = max(amount * 0.006, 0.0001);
        float scale = 1.0 / (cutoff * cutoff);
        vec3 guide = color;
        float support = 1.0;
        vec2 variation = vec2(0.0);
        vec3 ridge = vec3(0.0);
        for (int i = 0; i < 4; i++) {
            vec2 axis = i < 2 ? vec2(pixel.x, 0.0) : vec2(0.0, pixel.y);
            vec3 neighbor = sampleAt(uv + ((i == 0 || i == 2) ? -axis : axis));
            vec3 diff = neighbor - color;
            float distance2 = dot(diff, diff);
            variation += i < 2 ? vec2(distance2, 0.0) : vec2(0.0, distance2);
            ridge += i < 2 ? diff : -diff;
            float d = min(1.0, distance2 * scale);
            float weight = 1.0 - d * d;
            guide += neighbor * weight;
            support += weight;
        }
        guide /= support;
        float line = 0.25 * dot(ridge, ridge) - 24.0 * min(variation.x, variation.y);
        scale *= 1.0 + 8.0 * smoothstep(0.02, 0.16, line * scale);
        vec3 sum = color;
        float total = 1.0;
        for (int r = 1; r <= 5; r++) {
            if (float(r) > detail) break;
            float spatial = exp(-0.32 * float(r * r) / detail);
            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    if (x == 0 && y == 0) continue;
                    vec2 offset = vec2(float(x), float(y)) * float(r);
                    vec3 other = sampleAt(uv + offset * pixel);
                    vec3 diff = other - guide;
                    float d = min(1.0, dot(diff, diff) * scale);
                    float weight = (x == 0 || y == 0 ? spatial : spatial * spatial) * (1.0 - d * d);
                    sum += other * weight;
                    total += weight;
                }
            }
        }
        color = sum / total;
    """
)

@VideoFilterDefinition(group = FilterGroups.ENHANCEMENT)
internal val DeinterlaceFilter = VideoShader(
    info = FilterInfo(R.string.video_filter_deinterlace, R.string.video_filter_help_deinterlace),
    detailTitle = R.string.video_filter_field,
    body = """
        float row = floor((1.0 - uv.y) / pixel.y);
        if (mod(row, 2.0) != detail) {
            vec2 stepY = vec2(0.0, pixel.y);
            vec2 upper = uv + stepY;
            vec2 lower = uv - stepY;
            if (upper.y >= 1.0) upper = lower;
            if (lower.y <= 0.0) lower = upper;
            vec3 above = sampleAt(upper);
            vec3 below = sampleAt(lower);
            vec3 blend = (above + below) * 0.5;
            float motion = 0.0;
            if (hasPrevious) {
                float a = length(above - texture2D(previous, upper).rgb);
                float b = length(below - texture2D(previous, lower).rgb);
                float c = length(color - texture2D(previous, uv).rgb);
                motion = smoothstep(0.025, 0.12, max(c, max(a, b)));
            }
            if (motion < 1.0 && length(color - blend) > 0.02) {
                vec3 field = 0.5 * (sampleAt(uv + 2.0 * stepY) + sampleAt(uv - 2.0 * stepY));
                float comb = length(color - blend) - length(field - color) - 0.5 * length(above - below);
                float alternating = smoothstep(0.02, 0.09, comb);
                if (alternating > 0.0) {
                    float edge = 0.0;
                    vec2 x = vec2(pixel.x * 2.0, 0.0);
                    for (int i = 0; i < 5; i++) {
                        float left = length(sampleAt(uv - x) - color);
                        float right = length(sampleAt(uv + x) - color);
                        edge = max(edge, min(left, length(sampleAt(upper + x) - above)));
                        edge = max(edge, min(right, length(sampleAt(upper - x) - above)));
                        if (edge >= 0.10) break;
                        x *= 2.0;
                    }
                    alternating *= smoothstep(0.02, 0.10, edge);
                    if (hasPrevious && alternating > 0.0) {
                        float nearby = 0.0;
                        for (int i = 0; i < 2; i++) {
                            vec2 x = vec2(pixel.x * (i == 0 ? 1.5 : 3.5), 0.0);
                            nearby = max(nearby, length(sampleAt(uv - x) - texture2D(previous, uv - x).rgb));
                            nearby = max(nearby, length(sampleAt(uv + x) - texture2D(previous, uv + x).rgb));
                        }
                        alternating *= smoothstep(0.025, 0.12, nearby);
                    }
                    motion = max(motion, alternating);
                }
            }
            if (motion > 0.0) {
                float score = length(above - below);
                for (int x = -2; x <= 2; x++) {
                    if (x == 0) continue;
                    vec2 offset = vec2(float(x) * pixel.x, 0.0);
                    vec3 a = sampleAt(upper + offset);
                    vec3 b = sampleAt(lower - offset);
                    float cost = length(a - b) + 0.04 * abs(float(x));
                    if (cost < score) {
                        score = cost;
                        blend = (a + b) * 0.5;
                    }
                }
                color = mix(color, blend, motion * amount * 0.01);
            }
        }
    """
)