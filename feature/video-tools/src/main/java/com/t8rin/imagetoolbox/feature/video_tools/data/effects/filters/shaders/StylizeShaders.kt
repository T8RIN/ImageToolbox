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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuEffect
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

private const val BRIGHTNESS = """
    float brightness(vec2 p) {
        return floor(dot(sampleScreen(p), vec3(85.0)) + 0.001);
    }
"""

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Chrome::class
)
internal val ChromeFilter = VideoShader(
    functions = BRIGHTNESS,
    body = """
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        float gx = brightness(screenUV - dx) - brightness(screenUV + dx);
        float gy = brightness(screenUV - dy) - brightness(screenUV + dy);
        float bump = clamp(0.5 + (gx + gy) * amount / 255.0, 0.0, 1.0);
        color = vec3(1.0 - exp(-(bump + sin(bump)) * exposure));
    """
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.Contour::class
)
internal val ContourFilter = VideoShader(
    functions = BRIGHTNESS,
    body = """
        if (levels > 1.0 && all(greaterThan(screenUV, pixel)) && all(lessThan(screenUV, 1.0 - pixel))) {
            vec4 tones = vec4(
                brightness(screenUV - pixel),
                brightness(screenUV - vec2(0.0, pixel.y)),
                brightness(screenUV - vec2(pixel.x, 0.0)),
                brightness(screenUV)
            );
            float shift = floor(offset * 256.0 / levels);
            vec4 bins = floor((tones + shift) * levels / 256.0);
            vec4 values = clamp(floor(255.0 * bins / (levels - 1.0) - shift), 0.0, 255.0);
            if (any(notEqual(values.xyz, values.www))) {
                vec4 differences = abs(tones.xxyz - tones.yzww);
                float strength = floor(scale * dot(differences, vec4(1.0)));
                color = mix(color, filterColor.rgb, filterColor.a * min(1.0, strength / 255.0));
            }
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.LocalBinaryPattern::class
)
internal val LocalBinaryPatternFilter = VideoShader(
    body = """
        float sampleRadius = max(0.5, radius / (1024.0 * min(pixel.x, pixel.y)));
        float code = 0.0;
        for (int i = 0; i < 8; i++) {
            float angle = float(i) * 0.78539816;
            vec2 offset = sampleRadius * pixel * vec2(cos(angle), sin(angle));
            float value = dot(sampleScreen(screenUV + offset), vec3(0.2126, 0.7152, 0.0722));
            code += step(luma + tolerance, value) * exp2(float(i));
        }
        color = mix(color, vec3(code / 255.0), strength);
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS)
internal val LocalOrientationFilter = VideoShader(
    info = FilterInfo(
        title = R.string.gmic_filter_local_orientation,
        help = R.string.video_filter_help_local_orientation
    ),
    amountTitle = R.string.gmic_param_smoothness,
    detailTitle = R.string.gmic_param_minimum_threshold,
    functions = """
        float orientation(float x, float y) {
            if (abs(y) < 0.00001) return x < -0.00001 ? 1.0 : 0.5;
            return 0.5 + atan(y, x) / 6.28318530718;
        }
    """,
    body = """
        vec3 gx = vec3(0.0);
        vec3 gy = vec3(0.0);
        if (amount == 0.0) {
            vec2 dx = vec2(pixel.x, 0.0);
            vec2 dy = vec2(0.0, pixel.y);
            gx = sampleScreen(screenUV + dx) - sampleScreen(screenUV - dx);
            gy = sampleScreen(screenUV + dy) - sampleScreen(screenUV - dy);
        } else {
            vec2 stride = pixel * amount * 0.01 / min(pixel.x, pixel.y);
            for (int y = -3; y <= 3; y++) {
                for (int x = -3; x <= 3; x++) {
                    vec2 pos = vec2(float(x), float(y)) * 0.75;
                    vec3 tap = sampleScreen(screenUV + pos * stride);
                    vec2 weight = pos * exp(-0.5 * dot(pos, pos));
                    gx += weight.x * tap;
                    gy += weight.y * tap;
                }
            }
        }
        vec3 angle = vec3(orientation(gx.r, gy.r), orientation(gx.g, gy.g), orientation(gx.b, gy.b));
        color = clamp((angle - detail * 0.01) / max(0.0001, 1.0 - detail * 0.01), 0.0, 1.0);
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS)
internal val IsophotesFilter = VideoGpuEffect(
    info = FilterInfo(
        title = R.string.gmic_filter_isophotes,
        help = R.string.video_filter_help_isophotes
    ),
    amountTitle = R.string.levels,
    detailTitle = R.string.gmic_param_smoothness,
    multiPass = true,
    fragment = {
        """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform vec2 pixel;
        uniform float levels;
        uniform float smoothness;

        float luminance(vec3 value) {
            vec3 rgb = mix(value / 12.92, pow((value + 0.055) / 1.055, vec3(2.4)), step(0.04045, value));
            float y = dot(rgb, vec3(0.2224884, 0.71690369, 0.06060791));
            return y < 0.0031308 ? 12.92 * y : 1.055 * pow(y, 1.0 / 2.4) - 0.055;
        }

        void main() {
            vec2 uv = textureCoordinate;
            vec3 source = texture2D(inputImageTexture, uv).rgb;
            $ISOPHOTE_FILL
        }
        """
    },
    configure = {
        set(
            name = "smoothness",
            value = it.detail.toFloat()
        )
        set(
            name = "levels",
            value = it.amount.toFloat()
        )
    }
)

private const val ISOPHOTE_FILL = """
    float bands = levels - 1.0;
    float value = luminance(source) * bands;
    float band = floor(value);
    float low = value;
    float high = value;
    vec3 total = source;
    float sum = 1.0;
    for (int i = 0; i < 8; i++) {
        float angle = float(i) * 0.7853981634;
        vec2 dir = vec2(cos(angle), sin(angle)) * pixel;
        for (int j = 0; j < 4; j++) {
            float radius = j == 0 ? 1.0 : (1.0 + smoothness) * float(j);
            vec3 tap = texture2D(inputImageTexture, uv + dir * radius).rgb;
            float sampleValue = luminance(tap) * bands;
            if (j == 0) {
                low = min(low, sampleValue);
                high = max(high, sampleValue);
            }
            if (floor(sampleValue) != band) break;
            total += tap * radius;
            sum += radius;
        }
    }
    float width = min(0.48, (high - low) * 0.20);
    float distanceToLine = abs(value - floor(value + 0.5));
    float ink = width < 0.0001 ? 0.0 : 1.0 - smoothstep(width * 0.5, width * 1.5, distanceToLine);
    gl_FragColor = vec4((total / sum) * (1.0 - ink), 1.0);
"""

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.DoG::class
)
internal val DoGFilter = VideoShader(
    functions = DISK_SAMPLING,
    body = """
        vec2 fineStep = pixel * radius;
        vec2 coarseStep = pixel * secondRadius;
        $GAUSSIAN_PAIR
        color = clamp((fine - coarse) * 5.0, 0.0, 1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.LocalEntropyMap::class
)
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

@VideoFilterDefinition(
    group = FilterGroups.EFFECTS,
    filter = Filter.PhotoelasticStress::class
)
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
