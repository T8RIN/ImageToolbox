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
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.bind
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewProgram
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageTwoInputFilter
import jp.co.cyberagent.android.gpuimage.util.OpenGlUtils
import java.nio.ByteBuffer
import kotlin.math.exp

@OptIn(UnstableApi::class)
internal class MotionHeatmap(
    hdr: Boolean,
    preview: Boolean,
    private val at: (Long) -> VideoFilter<*>?
) : BaseGlShaderProgram(hdr, 1) {
    private val accumulate = previewProgram(ACCUMULATE_SHADER)
    private val composite = previewProgram(HEATMAP_SHADER)
    private val history = VideoFrameHistory(
        preview = preview,
        exportSize = 2
    )
    private val textures = IntArray(history.size)
    private val buffers = IntArray(history.size)
    private val target = IntArray(1)
    private val paletteTexture = GlUtil.createTexture(PALETTE_SIZE, 1, false)
    private val colors = ByteBuffer.allocateDirect(PALETTE_SIZE * 4)
    private var palette: GradientPalette? = null
    private var width = 0
    private var height = 0
    private var mapWidth = 0
    private var mapHeight = 0

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        releaseFrameBuffers(
            buffers = buffers,
            textures = textures
        )
        width = inputWidth
        height = inputHeight
        val scale = minOf(0.25f, 640f / maxOf(width, height))
        mapWidth = (width * scale).toInt().coerceAtLeast(1)
        mapHeight = (height * scale).toInt().coerceAtLeast(1)
        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, target, 0)
        for (i in textures.indices) {
            textures[i] = GlUtil.createTexture(mapWidth, mapHeight, false)
            buffers[i] = GlUtil.createFboForTexture(textures[i])
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, target[0])
        accumulate.setFloatsUniform("pixel", floatArrayOf(0.25f / mapWidth, 0.25f / mapHeight))
        composite.setSamplerTexIdUniform("palette", paletteTexture, 2)
        history.clear()
        return Size(width, height)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val params = (at(presentationTimeUs) as? VideoFilter.MotionHeatmap)?.value
        if (params == null) {
            history.bypass(presentationTimeUs)
            composite.setFloatUniform("opacity", 0f)
        } else {
            history.advance(presentationTimeUs)
            val previousUs = history.previousUs
            val reset = previousUs < 0
            val decay = if (reset || params.trailMs == 0) 0f else {
                exp(-(presentationTimeUs - previousUs).toFloat() / (params.trailMs * 1000))
            }
            GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, target, 0)
            GlUtil.focusFramebufferUsingCurrentContext(buffers[history.index], mapWidth, mapHeight)
            try {
                accumulate.setFloatUniform("valid", if (reset) 0f else 1f)
                accumulate.setFloatUniform("decay", decay)
                accumulate.draw(inputTexId, textures[history.previousIndex])
            } finally {
                GlUtil.focusFramebufferUsingCurrentContext(target[0], width, height)
            }
            if (params.palette != palette) {
                params.palette.writeColors(colors)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, paletteTexture)
                GLES20.glTexSubImage2D(
                    GLES20.GL_TEXTURE_2D, 0, 0, 0, PALETTE_SIZE, 1,
                    GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, colors
                )
                palette = params.palette
            }
            composite.setFloatUniform("gain", params.gain)
            composite.setFloatUniform("opacity", params.opacity / 100f)
        }
        composite.draw(inputTexId, textures[history.index])
    }

    private fun GlProgram.draw(source: Int, history: Int) {
        setSamplerTexIdUniform("history", history, 1)
        bind(source)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GlUtil.checkGlError()
    }

    override fun flush() {
        super.flush()
        history.clear()
    }

    override fun release() {
        releaseFrameBuffers(
            buffers = buffers,
            textures = textures
        )
        GlUtil.deleteTexture(paletteTexture)
        accumulate.delete()
        composite.delete()
        super.release()
    }
}

private const val PALETTE_SIZE = 256

private val VideoFilter.MotionHeatmap.Value.gain get() = 1f + sensitivity * 0.14f

private fun GradientPalette.writeColors(colors: ByteBuffer) {
    colors.clear()
    sampleColors(PALETTE_SIZE).forEach {
        val color = it.colorInt
        colors.put((color ushr 16).toByte())
        colors.put((color ushr 8).toByte())
        colors.put(color.toByte())
        colors.put((color ushr 24).toByte())
    }
    colors.flip()
}

internal class MotionHeatmapThumbnail(
    private val params: VideoFilter.MotionHeatmap.Value,
    previous: Bitmap
) : GPUImageTwoInputFilter(THUMBNAIL_SHADER) {
    private var paletteTexture = OpenGlUtils.NO_TEXTURE

    init {
        bitmap = previous
    }

    override fun onInit() {
        super.onInit()
        val colors = ByteBuffer.allocateDirect(PALETTE_SIZE * 4)
        params.palette.writeColors(colors)
        paletteTexture = OpenGlUtils.loadTexture(
            colors.asIntBuffer(), PALETTE_SIZE, 1, OpenGlUtils.NO_TEXTURE
        )
    }

    override fun onDrawArraysPre() {
        super.onDrawArraysPre()
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, paletteTexture)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "palette"), 2)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "gain"), params.gain)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "opacity"), params.opacity / 100f)
        GLES20.glUniform2f(
            GLES20.glGetUniformLocation(program, "pixel"),
            0.5f / outputWidth,
            0.5f / outputHeight
        )
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    }

    override fun onDestroy() {
        GLES20.glDeleteTextures(1, intArrayOf(paletteTexture), 0)
        paletteTexture = OpenGlUtils.NO_TEXTURE
        super.onDestroy()
    }
}

private const val LUMA = """
    uniform vec2 pixel;
    float lumaAt(sampler2D frame, vec2 uv) {
        vec3 average = 0.25 * (
            texture2D(frame, uv + pixel).rgb +
            texture2D(frame, uv - pixel).rgb +
            texture2D(frame, uv + vec2(pixel.x, -pixel.y)).rgb +
            texture2D(frame, uv + vec2(-pixel.x, pixel.y)).rgb
        );
        return sqrt(max(0.0, dot(average, vec3(0.2126, 0.7152, 0.0722))));
    }
"""

private const val COMPOSITE = """
    uniform sampler2D palette;
    uniform float gain, opacity;
    vec4 heatmap(vec4 color, float movement) {
        float response = max(0.0, movement - 0.008) * gain;
        float intensity = smoothstep(0.04, 1.0, response / (1.0 + response));
        vec4 heat = texture2D(palette, vec2(intensity, 0.5));
        float alpha = heat.a * opacity * smoothstep(0.0, 0.25, intensity);
        return vec4(mix(color.rgb, heat.rgb, alpha), color.a);
    }
"""

private const val THUMBNAIL_SHADER = """
    precision highp float;
    varying highp vec2 textureCoordinate, textureCoordinate2;
    uniform sampler2D inputImageTexture, inputImageTexture2;
    $LUMA
    $COMPOSITE
    void main() {
        vec4 color = texture2D(inputImageTexture, textureCoordinate);
        float last = lumaAt(inputImageTexture2, textureCoordinate2);
        gl_FragColor = heatmap(color, abs(lumaAt(inputImageTexture, textureCoordinate) - last));
    }
"""

private const val ACCUMULATE_SHADER = """
    precision highp float;
    varying vec2 vTexSamplingCoord;
    uniform sampler2D uTexSampler, history;
    uniform float valid, decay;
    $LUMA
    void main() {
        float luma = lumaAt(uTexSampler, vTexSamplingCoord);
        vec3 previous = texture2D(history, vTexSamplingCoord).rgb;
        float trail = previous.g + previous.b / 255.0;
        float motion = valid * max(abs(luma - previous.r), trail * decay);
        gl_FragColor = vec4(luma, floor(motion * 255.0) / 255.0, fract(motion * 255.0), 1.0);
    }
"""

private const val HEATMAP_SHADER = """
    precision highp float;
    varying vec2 vTexSamplingCoord;
    uniform sampler2D uTexSampler, history;
    $COMPOSITE
    void main() {
        vec4 color = texture2D(uTexSampler, vTexSamplingCoord);
        if (opacity == 0.0) {
            gl_FragColor = color;
            return;
        }
        vec2 trail = texture2D(history, vTexSamplingCoord).gb;
        gl_FragColor = heatmap(color, trail.x + trail.y / 255.0);
    }
"""