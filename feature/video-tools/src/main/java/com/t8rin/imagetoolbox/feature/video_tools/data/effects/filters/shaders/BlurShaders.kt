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

import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type

internal fun Type.blurShader(
    vertical: Boolean,
    flipY: Boolean
) = """
precision highp float;
varying highp vec2 textureCoordinate;
uniform sampler2D inputImageTexture;
uniform sampler2D original;
uniform float strength;
uniform vec2 pixel;
uniform vec2 stepSize;
uniform float radius;
uniform float decay;
uniform float rangeScale;
uniform vec2 blurCenter;
uniform float holeRadius;
uniform int edgeMode;

vec3 readColor(vec2 uv) {
    return texture2D(inputImageTexture, uv).rgb;
}

$REFLECT_101

vec3 sampleAt(vec2 uv) {
    if (edgeMode == ${BlurEdgeMode.Clamp.ordinal} ||
        all(lessThanEqual(abs(uv - 0.5), 0.5 - 0.5 * pixel))) {
        return readColor(uv);
    }
    if (edgeMode == ${BlurEdgeMode.Wrap.ordinal}) {
        vec2 p = fract(uv);
        vec2 w = max(0.5 - min(p, 1.0 - p) / pixel, 0.0);
        vec3 a = readColor(p);
        if (w.x > 0.0) a = mix(a, readColor(vec2(1.0 - p.x, p.y)), w.x);
        if (w.y > 0.0) {
            vec3 b = readColor(vec2(p.x, 1.0 - p.y));
            if (w.x > 0.0) b = mix(b, readColor(1.0 - p), w.x);
            a = mix(a, b, w.y);
        }
        return a;
    }
    if (edgeMode == ${BlurEdgeMode.Reflect.ordinal}) {
        return readColor(1.0 - abs(mod(uv, 2.0) - 1.0));
    }
    return readColor(reflect101(uv));
}

void main() {
    vec2 uv = textureCoordinate;
    vec4 src = texture2D(inputImageTexture, uv);
    vec3 sum = src.rgb;
    float total = 1.0;
    ${
    when (this) {
        Type.BilateralBlur -> BILATERAL
        Type.MotionBlur -> MOTION
        else -> SEPARABLE
    }
}
    vec3 color = sum / total;
    ${if (this == Type.TiltShift) TILT_SHIFT else ""}
    ${if (vertical) combineBlur(flipY) else ""}
    gl_FragColor = vec4(color, src.a);
}
"""

private fun Type.combineBlur(flipY: Boolean): String {
    val uv = if (flipY) "vec2(uv.x, 1.0 - uv.y)" else "uv"
    val source = "texture2D(original, $uv).rgb"
    return when (this) {
        Type.HighPass -> "color = (1.0 + $source - color) * 0.5;"
        Type.Glow -> "color = $source + color * 4.0 * strength;"
        Type.Unsharp -> "color = mix($source, color, -strength);"
        else -> ""
    }
}

private const val SEPARABLE = """
    float weight = 1.0;
    float ratio = decay;
    float increment = decay * decay;
    for (int i = 1; i <= 100; i += 2) {
        if (float(i) > radius) break;
        weight *= ratio;
        ratio *= increment;
        float pair = float(i) < radius ? ratio : 0.0;
        vec2 offset = stepSize * (float(i) + pair / (1.0 + pair));
        float combined = weight * (1.0 + pair);
        sum += (sampleAt(uv + offset) + sampleAt(uv - offset)) * combined;
        total += 2.0 * combined;
        weight *= ratio;
        ratio *= increment;
    }
"""

private const val BILATERAL = """
    float spatial = 1.0;
    float ratio = decay;
    for (int i = 1; i <= 50; i++) {
        if (float(i) > radius) break;
        spatial *= ratio;
        ratio *= decay * decay;
        vec2 offset = stepSize * float(i);
        vec3 a = sampleAt(uv + offset);
        vec3 b = sampleAt(uv - offset);
        vec3 da = a - src.rgb;
        vec3 db = b - src.rgb;
        vec2 weights = spatial * exp(rangeScale * vec2(dot(da, da), dot(db, db)));
        sum += weights.x * a + weights.y * b;
        total += weights.x + weights.y;
    }
"""

private const val MOTION = """
    for (int i = 1; i <= 100; i++) {
        if (float(i) > radius) break;
        vec2 offset = stepSize * float(i);
        sum += sampleAt(uv + offset) + sampleAt(uv - offset);
    }
    total = radius * 2.0 + 1.0;
"""

private const val TILT_SHIFT = """
    float distanceToCenter = length((uv - blurCenter) / pixel) * max(pixel.x, pixel.y);
    color = mix(src.rgb, color, smoothstep(holeRadius, holeRadius + 0.2, distanceToCenter));
"""

internal const val REFLECT_101 = """
vec2 reflect101(vec2 uv) {
    vec2 span = max(1.0 - pixel, pixel);
    vec2 p = mod(uv - 0.5 * pixel, 2.0 * span);
    return 0.5 * pixel + span - abs(p - span);
}
"""