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
    group = FilterGroups.COLOR,
    filter = Filter.ChannelMix::class
)
internal val ChannelMixFilter = VideoShader(
    body = """
        vec3 channels = floor(color * 255.0 + 0.5);
        vec3 weights = vec3(blueGreen, redBlue, greenRed);
        vec3 targets = vec3(intoR, intoG, intoB);
        vec3 mixed = weights * channels.gbr + (255.0 - weights) * channels.brg;
        vec3 result = floor(targets * mixed / 255.0) + (255.0 - targets) * channels;
        color = floor(result / 255.0) / 255.0;
    """
)

private const val RADIAL_DISTORTION = """
    vec2 point = floor(screenUV / pixel);
    vec2 delta = point - center;
    float limit = radius == 0.0 ? min(center.x, center.y) : radius * 0.5 / min(pixel.x, pixel.y);
    float distancePx = length(delta);
"""

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.Pinch::class
)
internal val PinchFilter = VideoShader(
    body = """
        vec2 center = vec2(centreX, centreY) / pixel;
        $RADIAL_DISTORTION
        if (distancePx > 0.0 && distancePx < limit) {
            float ratio = distancePx / limit;
            float factor = pow(sin(1.57079633 * ratio), -amount);
            float a = radians(angle) * (1.0 - ratio) * (1.0 - ratio);
            vec2 pos = mat2(cos(a), sin(a), -sin(a), cos(a)) * delta * factor;
            color = sampleScreen((center + pos + 0.5) * pixel);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.Twirl::class
)
internal val TwirlFilter = VideoShader(
    body = """
        vec2 center = vec2(centerX, centerY) / pixel;
        $RADIAL_DISTORTION
        if (distancePx < limit) {
            float a = radians(angle) * (1.0 - distancePx / limit);
            vec2 pos = mat2(cos(a), sin(a), -sin(a), cos(a)) * delta;
            color = sampleScreen((center + pos + 0.5) * pixel);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.SphereLensDistortion::class
)
internal val SphereLensDistortionFilter = VideoShader(
    body = """
        vec2 center = vec2(centerX, centerY) / pixel;
        vec2 point = floor(screenUV / pixel);
        vec2 delta = point - center;
        float limit = radius * 0.5 / min(pixel.x, pixel.y);
        float z2 = limit * limit - dot(delta, delta);
        if (z2 > 0.0) {
            vec2 incident = clamp(delta / sqrt(delta * delta + z2), -1.0, 1.0);
            vec2 angle = asin(incident) - asin(incident / refractionIndex);
            vec2 pos = point - tan(angle) * sqrt(z2);
            color = sampleScreen((pos + 0.5) * pixel);
        }
    """
)

@VideoFilterDefinition(
    group = FilterGroups.DISTORTION,
    filter = Filter.Ripple::class
)
internal val RippleFilter = VideoShader(
    body = """
        vec2 point = floor(screenUV / pixel);
        vec2 shift = sin(point.yx / vec2(xWavelength, yWavelength)) * vec2(xAmplitude, yAmplitude);
        color = sampleScreen((point + shift + 0.5) * pixel);
    """
)

@VideoFilterDefinition(
    group = FilterGroups.GEOMETRY,
    filter = Filter.Feedback::class
)
internal val FeedbackFilter = VideoShader(
    body = """
        vec2 size = floor(1.0 / pixel + 0.5);
        vec2 center = size * 0.5;
        vec2 delta = floor(screenUV * size) - center;
        vec2 shift = distance * vec2(cos(radians(angle)), -sin(radians(angle)));
        vec3 result = floor(color * 255.0 + 0.5);
        for (int i = 1; i <= 3; ++i) {
            float n = float(i);
            float scale = 1.0 + zoom * n;
            if (scale == 0.0) continue;
            float theta = radians(rotation) * n;
            mat2 inverseRotation = mat2(cos(theta), -sin(theta), sin(theta), cos(theta));
            vec2 point = center + inverseRotation * ((delta - shift * n) / scale);
            vec2 edge = clamp(min(point + 1.0, size - point), 0.0, 1.0);
            float coverage = edge.x * edge.y;
            if (coverage == 0.0) continue;
            vec3 copy = floor(sampleScreen((point + 0.5) * pixel) * coverage * 255.0 + 0.001);
            float alpha = floor(floor(coverage * 255.0) * floor(255.0 / (n + 1.0)) / 255.0);
            result = floor((copy * alpha + result * (255.0 - alpha)) / 255.0);
        }
        color = result / 255.0;
    """
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val JavaLookAndFeelFilter = VideoShader(
    info = FilterInfo(
        title = R.string.java_look_and_feel,
        help = R.string.filter_help_java_look_and_feel
    ),
    body = """
        vec2 point = floor(screenUV / pixel);
        if (mod(point.x + point.y, 2.0) == 1.0) {
            vec3 channels = floor(color * 255.0 + 0.5);
            vec3 muted = floor((3.0 * 153.0 + channels) * 0.25);
            color = mix(color, muted / 255.0, amount * 0.01);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val SimpleSolarizeFilter = VideoShader(
    info = FilterInfo(
        title = R.string.simple_solarize,
        help = R.string.filter_help_simple_solarize
    ),
    body = """
        color = mix(color, abs(color * 2.0 - 1.0), amount * 0.01);
    """
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val ReduceNoiseFilter = VideoShader(
    info = FilterInfo(
        title = R.string.reduce_noise,
        help = R.string.filter_help_reduce_noise
    ),
    body = """
        vec2 edge = min(screenUV, 1.0 - screenUV);
        if (all(greaterThan(edge, pixel))) {
            vec3 low = vec3(1.0);
            vec3 high = vec3(0.0);
            for (int y = -1; y <= 1; y++) {
                for (int x = -1; x <= 1; x++) {
                    if (x == 0 && y == 0) continue;
                    vec3 tap = sampleAt(uv + vec2(float(x), float(y)) * pixel);
                    low = min(low, tap);
                    high = max(high, tap);
                }
            }
            color = mix(color, clamp(color, low, high), amount * 0.01);
        }
    """
)

@VideoFilterDefinition(group = FilterGroups.SIMPLE)
internal val DespeckleFilter = VideoShader(
    info = FilterInfo(
        title = R.string.despeckle,
        help = R.string.filter_help_despeckle
    ),
    functions = """
        vec3 adjust(vec3 center, vec2 point, vec2 offset) {
            vec3 a = floor(sampleScreen(point - offset) * 255.0 + 0.5);
            vec3 b = floor(sampleScreen(point + offset) * 255.0 + 0.5);
            center += step(center + 1.0, a);
            center += step(center + 1.0, b);
            center -= step(a + 1.0, center);
            center -= step(b + 1.0, center);
            return center;
        }
    """,
    body = """
        vec2 edge = min(screenUV, 1.0 - screenUV);
        vec3 result = floor(color * 255.0 + 0.5);
        if (edge.y > pixel.y) result = adjust(result, screenUV, vec2(0.0, pixel.y));
        if (edge.x > pixel.x) result = adjust(result, screenUV, vec2(pixel.x, 0.0));
        if (all(greaterThan(edge, pixel))) {
            result = adjust(result, screenUV, pixel);
            result = adjust(result, screenUV, vec2(pixel.x, -pixel.y));
        }
        color = mix(color, result / 255.0, amount * 0.01);
    """
)