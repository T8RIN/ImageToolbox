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

package com.t8rin.imagetoolbox.feature.filters.data.utils.gpu

import com.t8rin.imagetoolbox.core.filters.data.ShaderEffects

internal fun String.toFragmentShader(uniforms: List<ShaderUniform>): String = buildString {
    appendLine("precision highp float;")
    appendLine("varying highp vec2 textureCoordinate;")
    appendLine("uniform sampler2D inputImageTexture;")
    appendLine("uniform vec2 imageAspect;")
    uniforms.forEach {
        val type = when (it) {
            is ShaderUniform.Number -> "float"
            is ShaderUniform.Color -> "vec4"
        }
        appendLine("uniform $type ${it.name};")
    }
    if (uniforms.none { it.name == "offsetX" }) appendLine("const float offsetX = 0.0;")
    if (uniforms.none { it.name == "offsetY" }) appendLine("const float offsetY = 0.0;")
    if (uniforms.none { it.name == "scale" }) appendLine("const float scale = 1.0;")
    if (uniforms.none { it.name == "rotation" }) appendLine("const float rotation = 0.0;")
    appendLine(BITMAP_SAMPLING_SHADER)
    appendLine(ShaderEffects.common)
    appendLine("void main() {")
    appendLine("vec2 sourceUV = textureCoordinate;")
    appendLine("vec2 p = toField(sourceUV);")
    appendLine("vec2 q = p;")
    appendLine("float shade = 1.0;")
    appendLine("{")
    appendLine(this@toFragmentShader)
    appendLine("}")
    appendLine("vec4 color = sampleField(q);")
    appendLine("gl_FragColor = vec4(color.rgb * shade, color.a);")
    appendLine("}")
}