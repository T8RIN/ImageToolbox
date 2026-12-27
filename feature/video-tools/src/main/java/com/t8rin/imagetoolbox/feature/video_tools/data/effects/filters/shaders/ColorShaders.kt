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

@VideoFilterDefinition(group = FilterGroups.COLOR, filter = Filter.Saturation::class)
internal val SaturationFilter = VideoShader(
    body = """
        vec3 adjusted = mix(vec3(luma), color, strength);
        if (enableTonemapping > 0.5 && strength > 1.0) {
            float peak = max(max(adjusted.r, adjusted.g), adjusted.b);
            float floorValue = min(min(adjusted.r, adjusted.g), adjusted.b);
            float compression = max(max(peak - 1.0, -floorValue), 0.0);
            adjusted = mix(adjusted, vec3(luma), compression / (compression + 0.5));
        }
        color = adjusted;
    """
)

@VideoFilterDefinition(group = FilterGroups.COLOR, filter = Filter.Vibrance::class, scale = 100)
internal val VibranceFilter = VideoShader(
    body = """
        float peak = max(color.r, max(color.g, color.b));
        float mean = floor(dot(color, vec3(85.0)) + 0.0001) / 255.0;
        color = clamp(color + (peak - mean) * amount, 0.0, 1.0);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.HighlightsAndShadows::class,
    scale = 100
)
internal val HighlightsShadowsFilter = VideoShader(
    body = """
        float light = dot(color, vec3(0.3));
        float adjusted = pow(light, 1.0 / max(amount, 0.001));
        float lift = max(0.0, adjusted * (1.0 - 0.76 * adjusted) - light);
        float black = clamp(1.0 - amount, 0.0, 1.0);
        float weight = 1.0 - (light - 0.5) * 1.5 - 0.5;
        color *= (1.0 + lift / max(light, 0.00001)) * (1.0 - weight * weight * weight * black);
    """
)

@VideoFilterDefinition(group = FilterGroups.EFFECTS, filter = Filter.FilmGrain::class)
internal val FilmGrainFilter = VideoShader(
    animated = true,
    body = """
        vec2 point = gl_FragCoord.xy / size;
        float frame = floor(seconds * 24.0) + seed;
        vec3 grain = vec3(0.0);
        for (int i = 0; i < 3; i++) {
            vec2 grid = point * (1.0 + sizeVariation * float(i)) + frame * vec2(0.67, 0.53);
            vec2 cell = floor(grid);
            vec2 local = smoothstep(0.0, 1.0, fract(grid));
            vec4 corners = vec4(0.0, 1.0, 57.0, 58.0) + dot(cell, vec2(1.0, 57.0));
            vec4 noise = fract(sin(mod(corners, 4096.0) + frame) * 43758.5453);
            vec2 row = mix(noise.xz, noise.yw, local.x);
            grain[i] = mix(row.x, row.y, local.y) - 0.5;
        }
        float response = mix(1.0, 4.0 * luma * (1.0 - luma), exposureDependence);
        float mono = mix(grain.r, dot(grain, vec3(0.55, 0.3, 0.15)), sizeVariation);
        color += mix(vec3(mono), grain, colorGrain) * intensity * response;
    """
)

@VideoFilterDefinition(group = FilterGroups.CINEMA)
internal val TealOrangeFilter = VideoShader(
    info = FilterInfo(R.string.video_filter_teal_orange, R.string.video_filter_help_teal_orange),
    body = """
        vec3 grade = mix(vec3(-0.08, 0.045, 0.085), vec3(0.09, 0.02, -0.08), luma);
        color += grade * (1.0 - abs(2.0 * luma - 1.0)) * amount * 0.01;
    """
)

@VideoFilterDefinition(
    group = FilterGroups.LIGHT,
    filter = Filter.AcesFilmicToneMapping::class,
    scale = 100
)
internal val CinematicFilter = VideoShader(
    body = """
        color = mix(color / 12.92, pow((color + 0.055) / 1.055, vec3(2.4)), step(0.04045, color));
        color *= amount;
        vec3 curve = color * (2.51 * color + 0.03) / (color * (2.43 * color + 0.59) + 0.14);
        curve = clamp(curve, 0.0, 1.0);
        color = mix(12.92 * curve, 1.055 * pow(curve, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, curve));
    """
)

internal const val CHROMA_KEY_SHADER = """
precision highp float;
varying highp vec2 textureCoordinate;
uniform sampler2D inputImageTexture;
uniform vec2 pixel;
uniform vec3 uKey;
uniform vec3 uBackground;
uniform float uTolerance;
uniform float uSoftness;
uniform float uSpill;
uniform float uUseAlpha;

const vec3 luma = vec3(0.2126, 0.7152, 0.0722);

float keyDistance(vec3 source, float saturation) {
    vec3 delta = source - uKey;
    float brightness = dot(luma, delta);
    vec2 chroma = (delta.rb - brightness) * vec2(0.539, 0.635);
    float keyLength = max(length(uKey), 0.001);
    float colored = smoothstep(0.02, 0.20, saturation / keyLength);
    float distanceUV = length(chroma) * max(1.0, 0.5 / max(saturation, 0.1));
    float sourceLength = length(source);
    float hueDistance = length(source / max(sourceLength, 0.001) - uKey / keyLength);
    float shade = smoothstep(0.05, 0.25, sourceLength) * smoothstep(0.0, 0.25, uTolerance);
    float colorDistance = mix(distanceUV, min(distanceUV, hueDistance), shade);
    return mix(length(chroma) + abs(brightness), colorDistance, colored);
}

float coverage(float difference) {
    return smoothstep(uTolerance, uTolerance + max(uSoftness, 0.001), difference);
}

float sampleMask(vec2 offset, float saturation) {
    vec3 sampleColor = texture2D(inputImageTexture, textureCoordinate + offset).rgb;
    return coverage(keyDistance(sampleColor, saturation));
}

void main() {
    vec3 source = texture2D(inputImageTexture, textureCoordinate).rgb;
    vec3 keyTint = uKey - dot(luma, uKey);
    float saturation = length(keyTint.rb * vec2(0.539, 0.635));
    float difference = keyDistance(source, saturation);
    float matte = coverage(difference);
    if (uSoftness > 0.0 && difference > uTolerance - 0.08 && difference < uTolerance + uSoftness + 0.08) {
        vec2 dx = vec2(pixel.x, 0.0);
        vec2 dy = vec2(0.0, pixel.y);
        float neighbors = sampleMask(dx, saturation) + sampleMask(-dx, saturation)
                        + sampleMask(dy, saturation) + sampleMask(-dy, saturation);
        matte = mix(matte, neighbors * 0.25, min(uSoftness * 2.0, 0.4));
    }
    float spill = max(0.0, dot(source - dot(luma, source), keyTint)) / max(dot(keyTint, keyTint), 0.001);
    float fringe = 1.0 - smoothstep(uTolerance, uTolerance + max(uSoftness * 2.0, 0.10), difference);
    vec3 clean = clamp(source - keyTint * spill * uSpill * fringe, 0.0, 1.0);
    vec3 color = mix(uBackground, clean, mix(matte, 1.0, uUseAlpha));
    gl_FragColor = vec4(color, mix(1.0, matte, uUseAlpha));
}
"""