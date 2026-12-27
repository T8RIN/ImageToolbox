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

import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterRegistration
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoShader

internal fun VideoFilterRegistration.fragmentShader(): String {
    val shader = effect as VideoShader
    return """
precision highp float;
varying highp vec2 textureCoordinate;
uniform sampler2D inputImageTexture;
uniform sampler2D previous;
uniform bool hasPrevious;
uniform bool flipY;
uniform vec2 pixel;
uniform float seconds;
uniform float amount;
uniform float detail;
$uniforms

vec3 sampleAt(vec2 uv) {
    return texture2D(inputImageTexture, uv).rgb;
}

vec3 sampleScreen(vec2 p) {
    return sampleAt(vec2(p.x, flipY ? 1.0 - p.y : p.y));
}

${shader.functions}

void main() {
    vec2 uv = textureCoordinate;
    vec2 screenUV = vec2(uv.x, flipY ? 1.0 - uv.y : uv.y);
    vec4 src = texture2D(inputImageTexture, uv);
    vec3 color = src.rgb;
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    ${shader.body}
    gl_FragColor = vec4(color, src.a);
}
    """.trimIndent()
}