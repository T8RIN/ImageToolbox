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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.effects

import android.graphics.Color
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.crops
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.dualCropSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize

internal abstract class CompositingProgram(
    useHdr: Boolean,
    shader: String
) : BaseGlShaderProgram(useHdr, 1) {

    private val program = previewProgram(shader)

    override fun configure(inputWidth: Int, inputHeight: Int) = Size(inputWidth, inputHeight)

    abstract fun GlProgram.update(timeUs: Long)

    final override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        program.update(presentationTimeUs)
        program.bind(inputTexId)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GlUtil.checkGlError()
    }

    override fun release() {
        super.release()
        program.delete()
    }
}

internal fun Int.rgb() = floatArrayOf(
    Color.red(this) / 255f,
    Color.green(this) / 255f,
    Color.blue(this) / 255f
)

internal fun VideoParams.DualCrop.dualCropEffect(
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)?
): GlEffect {
    val [width, height] = info.dualCropSize()
    return GlEffect { _, hdr ->
        object : CompositingProgram(hdr, DUAL_CROP_SHADER) {
            private var previous: VideoParams.DualCrop? = null

            override fun configure(inputWidth: Int, inputHeight: Int) = Size(width, height)

            override fun GlProgram.update(timeUs: Long) {
                val params =
                    preview?.invoke()?.params as? VideoParams.DualCrop ?: this@dualCropEffect
                if (params === previous) return
                previous = params
                val [top, bottom] = params.crops(info)
                setFloatsUniform("uTop", top.coordinates())
                setFloatsUniform("uBottom", bottom.coordinates())
                setFloatUniform("uSplit", params.topHeight / 100f)
            }

            private fun VideoParams.Crop.coordinates() = floatArrayOf(left, top, right, bottom)
        }
    }
}

private const val DUAL_CROP_SHADER = """
precision highp float;
uniform sampler2D uTexSampler;
varying vec2 vTexSamplingCoord;
uniform vec4 uTop;
uniform vec4 uBottom;
uniform float uSplit;

void main() {
    vec2 p = vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y);
    bool upper = p.y < uSplit;
    vec4 rect = upper ? uTop : uBottom;
    p.y = upper ? p.y / uSplit : (p.y - uSplit) / (1.0 - uSplit);
    vec2 uv = mix(rect.xy, rect.zw, p);
    gl_FragColor = texture2D(uTexSampler, vec2(uv.x, 1.0 - uv.y));
}
"""

internal fun VideoParams.Framing.framingEffect(
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)?
): GlEffect {
    val [width, height] = outputSize(info)
    return GlEffect { _, hdr ->
        object : CompositingProgram(hdr, FRAMING_SHADER) {
            private var texture = 0
            private var previous: VideoParams.Framing? = null

            override fun configure(inputWidth: Int, inputHeight: Int) = Size(width, height)

            override fun GlProgram.update(timeUs: Long) {
                val params = (preview?.invoke()?.params as? VideoParams.Framing) ?: this@framingEffect
                if (params === previous) return
                if (params.colors != previous?.colors) {
                    val colors = params.colors
                    val ramp = createBitmap(colors.size, 1)
                    colors.forEachIndexed { i, color -> ramp[i, 0] = color or Color.BLACK }
                    if (texture == 0) texture = GlUtil.createTexture(ramp)
                    else GlUtil.setTexture(texture, ramp)
                    ramp.recycle()
                    setSamplerTexIdUniform("uPalette", texture, 1)
                    setFloatUniform("uCount", colors.size.toFloat())
                }
                previous = params
                val unit = minOf(info.width, info.height) / 100f
                val blur = if (params.showShadow) params.shadowBlur * unit else 0f
                val inset = params.padding * unit + 2.5f * blur
                val fit = minOf(width / (info.width + inset * 2), height / (info.height + inset * 2))
                setFloatsUniform("uCanvas", floatArrayOf(width.toFloat(), height.toFloat()))
                setFloatsUniform("uFrame", floatArrayOf(info.width * fit, info.height * fit))
                setFloatUniform("uRadius", params.cornerRadius * unit * fit)
                setFloatUniform("uShadow", blur * fit)
                setFloatUniform("uOpacity", params.shadowOpacity / 100f)
                setFloatUniform("uGradient", if (params.gradient) 1f else 0f)
            }

            override fun release() {
                super.release()
                if (texture != 0) GlUtil.deleteTexture(texture)
            }
        }
    }
}

private const val FRAMING_SHADER = """
precision highp float;
uniform sampler2D uTexSampler;
varying vec2 vTexSamplingCoord;
uniform sampler2D uPalette;
uniform float uCount;
uniform vec2 uCanvas;
uniform vec2 uFrame;
uniform float uGradient;
uniform float uRadius;
uniform float uShadow;
uniform float uOpacity;

float roundedRect(vec2 point) {
    vec2 q = abs(point) - 0.5 * uFrame + uRadius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - uRadius;
}

void main() {
    vec2 p = (vTexSamplingCoord - 0.5) * uCanvas;
    float mask = 1.0 - smoothstep(-0.5, 0.5, roundedRect(p));
    vec2 xy = vec2(p.x, -p.y) + 0.5 * uCanvas;
    float t = dot(xy, uCanvas) / dot(uCanvas, uCanvas) * uGradient;
    vec3 background = texture2D(uPalette, vec2((t * (uCount - 1.0) + 0.5) / uCount, 0.5)).rgb;
    if (uShadow > 0.0) {
        float shadow = roundedRect(p + vec2(0.0, uShadow * 0.5)) / uShadow;
        background *= 1.0 - uOpacity * (1.0 - smoothstep(-1.5, 1.5, shadow));
    }
    vec3 foreground = texture2D(uTexSampler, clamp(p / uFrame + 0.5, 0.0, 1.0)).rgb;
    gl_FragColor = vec4(mix(background, foreground, mask), 1.0);
}
"""