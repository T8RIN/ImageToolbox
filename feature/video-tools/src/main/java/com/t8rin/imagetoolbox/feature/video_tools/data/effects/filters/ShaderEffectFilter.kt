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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import android.graphics.Bitmap
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.filters.data.ShaderEffects
import com.t8rin.imagetoolbox.feature.filters.data.utils.gpu.ShaderUniform
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter

internal enum class History {
    None, Source, Output
}

internal val VideoFilter<*>.history: History
    get() = when (this) {
        is ShaderEffectFilter -> history
        is VideoFilter.MotionHeatmap -> History.Output
        else -> History.None
    }

internal val VideoFilter<*>.needsHistory: Boolean get() = history != History.None

internal val VideoFilter<*>.isAnimatedFilter: Boolean
    get() = this is VideoFilter.MotionHeatmap || this is ShaderEffectFilter && animated

internal abstract class ShaderEffectFilter(
    private val uniforms: List<ShaderUniform>,
    private val shader: String,
    private val functions: String = "",
    val history: History = History.None,
    val animated: Boolean = history != History.None,
    val pattern: (() -> Bitmap)? = null
) : GPUFilterTransformation() {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform sampler2D previous;
        uniform bool hasPrevious;
        uniform bool flipY;
        uniform vec2 pixel;
        uniform float seconds;
        ${uniforms.joinToString("\n") { it.declaration }}

        vec3 sampleAt(vec2 uv) {
            return texture2D(inputImageTexture, uv).rgb;
        }

        vec3 sampleScreen(vec2 p) {
            return sampleAt(vec2(p.x, flipY ? 1.0 - p.y : p.y));
        }

        $functions

        void main() {
            vec2 uv = textureCoordinate;
            vec2 screenUV = vec2(uv.x, flipY ? 1.0 - uv.y : uv.y);
            vec4 src = texture2D(inputImageTexture, uv);
            vec3 color = src.rgb;
            float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
            $shader
            gl_FragColor = vec4(color, src.a);
        }
    """.trimIndent()

    override fun VideoGpuImageFilter.configure() {
        uniforms.forEach { uniform ->
            when (uniform) {
                is ShaderUniform.Number -> set(uniform.name, uniform.value)
                is ShaderUniform.Point -> set(uniform.name, uniform.value)
                is ShaderUniform.Color -> set(uniform.name, ColorModel(uniform.value))
            }
        }
    }
}

private val ShaderUniform.declaration: String
    get() {
        val type = when (this) {
            is ShaderUniform.Number -> "float"
            is ShaderUniform.Color -> "vec4"
            is ShaderUniform.Point -> "vec2"
        }
        return "uniform $type $name;"
    }

internal abstract class FieldEffectFilter(
    uniforms: List<ShaderUniform>,
    body: String
) : ShaderEffectFilter(
    uniforms = uniforms,
    functions = """
        #define imageAspect (max(pixel.x, pixel.y) / pixel)

        vec4 sampleInput(vec2 point) {
            vec2 coord = clamp(point, pixel * 0.5, 1.0 - pixel * 0.5);
            if (flipY) coord.y = 1.0 - coord.y;
            else coord.x /= 1.0 + mod(floor(1.0 / pixel.x + 0.5), 2.0) * pixel.x;
            return texture2D(inputImageTexture, coord);
        }

        ${ShaderEffects.common}
    """,
    shader = """
        vec2 sourceUV = screenUV;
        vec2 p = toField(sourceUV);
        vec2 q = p;
        float shade = 1.0;
        {
            $body
        }
        color = sampleField(q).rgb * shade;
    """
)