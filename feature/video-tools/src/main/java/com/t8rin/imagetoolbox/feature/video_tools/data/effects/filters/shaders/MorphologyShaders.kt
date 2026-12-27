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

import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type

internal fun Type.morphologyShader(
    vertical: Boolean,
    flipY: Boolean
) = """
precision highp float;
varying highp vec2 textureCoordinate;
uniform sampler2D inputImageTexture;
uniform sampler2D original;
uniform sampler2D eroded;
uniform vec2 pixel;
uniform float kernelSize;
uniform bool circle;
#define combine ${if (this == Type.Erode) "min" else "max"}

$REFLECT_101

vec3 sampleAt(vec2 uv) {
    return texture2D(inputImageTexture, reflect101(uv)).rgb;
}

${if (vertical) circleRows(flipY) else ""}

vec3 morphology(vec2 uv, vec3 color) {
    float bar = floor((kernelSize + 3.0) / 9.0);
    ${if (vertical) CIRCLE else ""}
    vec2 stepSize = ${if (vertical) "vec2(0.0, -pixel.y)" else "vec2(pixel.x, 0.0)"};
    float width = circle ? 2.0 * bar + 1.0 : kernelSize;
    for (int i = 1; i <= 75; i++) {
        if (2.0 * float(i) > width) break;
        vec2 delta = stepSize * float(i);
        color = combine(color, sampleAt(uv - delta));
        if (2.0 * float(i) < width) color = combine(color, sampleAt(uv + delta));
    }
    return color;
}

void main() {
    vec2 uv = textureCoordinate;
    vec4 src = texture2D(inputImageTexture, uv);
    vec3 color = morphology(uv, src.rgb);
    ${if (vertical && this == Type.MorphologicalGradient) "color -= texture2D(eroded, sourceUV(uv)).rgb;" else ""}
    gl_FragColor = vec4(color, src.a);
}
"""

private fun circleRows(flipY: Boolean) = """
vec2 sourceUV(vec2 uv) {
    return ${if (flipY) "vec2(uv.x, 1.0 - uv.y)" else "uv"};
}

vec3 readOriginal(vec2 uv) {
    return texture2D(original, reflect101(sourceUV(uv))).rgb;
}

vec3 row(vec2 uv, float extent, float bar) {
    if (extent < bar) {
        vec3 color = readOriginal(uv);
        for (int i = 1; i <= 16; i++) {
            if (float(i) > extent) break;
            vec2 offset = vec2(pixel.x * float(i), 0.0);
            color = combine(color, readOriginal(uv - offset));
            color = combine(color, readOriginal(uv + offset));
        }
        return color;
    }
    float shift = extent - bar;
    if (shift == 0.0) return sampleAt(uv);
    vec2 offset = vec2(shift * pixel.x, 0.0);
    vec3 color = combine(sampleAt(uv - offset), sampleAt(uv + offset));
    return shift > bar ? combine(color, sampleAt(uv)) : color;
}
"""

private const val CIRCLE = """
    if (circle) {
        float radius2 = floor(kernelSize * kernelSize / 9.0);
        color = row(uv, floor(kernelSize / 3.0), bar);
        for (int i = 1; i <= 50; i++) {
            float y = float(i);
            if (y * y > radius2) break;
            float extent = floor(sqrt(radius2 - y * y) + 0.0001);
            vec2 offset = vec2(0.0, y * pixel.y);
            color = combine(color, row(uv - offset, extent, bar));
            color = combine(color, row(uv + offset, extent, bar));
        }
        return color;
    }
"""