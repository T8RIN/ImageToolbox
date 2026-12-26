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

import android.content.Context
import android.graphics.Color
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.GlTextureInfo
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.ConvolutionFunction1D
import androidx.media3.effect.GaussianFunction
import androidx.media3.effect.GlEffect
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.SeparableConvolution
import androidx.media3.effect.SeparableConvolutionShaderProgram
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Filter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.contains
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.fadeDurationMs
import androidx.media3.effect.R as MediaResources

internal fun VideoParams.Visual.previewEffects(
    info: VideoInfo,
    frame: () -> VideoPreviewFrame
): List<Effect> = when (this) {
    is VideoParams.Adjust -> {
        val current = { frame().params as VideoParams.Adjust }
        listOf(
            dynamicMatrix(current) { Brightness(it.brightness / 100f) },
            dynamicMatrix(current) { Contrast(it.contrast / 100f) },
            hslEffect(current),
            dynamicMatrix(current) { it.rgbAdjustment() }
        )
    }

    is VideoParams.Filters -> if (useLut) {
        listOfNotNull(lut?.table?.previewEffect { (frame().params as VideoParams.Filters).strength })
    } else listOf(filterEffect(frame))

    is VideoParams.Blur -> listOf(
        object : SeparableConvolution() {
            private val identity = GaussianFunction(0.25f, 2f)

            override fun getConvolution(presentationTimeUs: Long): GaussianFunction {
                val current = frame()
                val blur = current.params as VideoParams.Blur
                val time = current.pausedPositionMs ?: (presentationTimeUs / 1000)
                return if (time in blur.range) {
                    GaussianFunction(blur.radius.toFloat(), 2f)
                } else identity
            }
        }
    )

    is VideoParams.Fade -> listOf(
        fadeEffect(info.fadeDurationMs) { frame().params as VideoParams.Fade }
    )
}

private fun dynamicMatrix(
    params: () -> VideoParams.Adjust,
    transform: (VideoParams.Adjust) -> RgbMatrix
): RgbMatrix {
    var previous = params()
    var effect = transform(previous)
    return RgbMatrix { timeUs, hdr ->
        val current = params()
        if (current !== previous) {
            effect = transform(current)
            previous = current
        }
        effect.getMatrix(timeUs, hdr)
    }
}

private fun filterEffect(frame: () -> VideoPreviewFrame): RgbMatrix {
    val filters = Filter.entries.associateWith { it.matrix(100) }
    val identity = GlUtil.create4x4IdentityMatrix()
    val matrix = FloatArray(16)
    return RgbMatrix { _, _ ->
        val current = frame()
        val value = current.params as VideoParams.Filters
        identity.copyInto(matrix)
        current.filterWeights.forEach { [filter, weight] ->
            if (weight != 0f) {
                val target = filters.getValue(filter)
                val fraction = weight * value.strength / 100f
                for (i in matrix.indices) matrix[i] += (target[i] - identity[i]) * fraction
            }
        }
        matrix
    }
}

private fun Context.previewProgram(shader: Int) = GlProgram(
    this,
    MediaResources.raw.vertex_shader_transformation_es2,
    shader
).apply {
    setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), 4)
    val identity = GlUtil.create4x4IdentityMatrix()
    setFloatsUniform("uTransformationMatrix", identity)
    setFloatsUniform("uTexTransformationMatrix", identity)
}

private fun GlProgram.bind(texture: Int) {
    use()
    setSamplerTexIdUniform("uTexSampler", texture, 0)
    bindAttributesAndUniforms()
}

private fun hslEffect(params: () -> VideoParams.Adjust) = GlEffect { context, useHdr ->
    object : BaseGlShaderProgram(useHdr, 1) {
        private val program = context.previewProgram(MediaResources.raw.fragment_shader_hsl_es2)
            .apply { setFloatUniform("uLightnessAdjustment", 0f) }

        override fun configure(inputWidth: Int, inputHeight: Int) = Size(inputWidth, inputHeight)

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val value = params()
            program.setFloatUniform("uHueAdjustmentDegrees", value.hue / 360f)
            program.setFloatUniform("uSaturationAdjustment", value.saturation / 100f)
            program.bind(inputTexId)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        }

        override fun release() {
            super.release()
            program.delete()
        }
    }
}

internal fun VideoInfo.previewBackground(
    targetWidth: Int,
    targetHeight: Int,
    frame: () -> VideoPreviewFrame
): GlEffect = GlEffect { context, useHdr ->
    val scaleX = targetWidth.toFloat() / width
    val scaleY = targetHeight.toFloat() / height
    val blur = object : ConvolutionFunction1D.Provider {
        override fun configure(inputSize: Size) = Size(targetWidth, targetHeight)

        override fun getConvolution(presentationTimeUs: Long): GaussianFunction {
            val params = frame().params as VideoParams.Resize
            return GaussianFunction(if (params.blurred) params.radius.toFloat() else 0.25f, 2f)
        }
    }
    object : SeparableConvolutionShaderProgram(context, useHdr, blur) {
        private val program = context.previewProgram(MediaResources.raw.fragment_shader_copy_es2)
        private val matrix = GlUtil.create4x4IdentityMatrix()

        override fun onBlurRendered(inputTexture: GlTextureInfo) {
            val params = frame().params as VideoParams.Resize
            if (!params.blurred) {
                val color = params.color
                GLES20.glClearColor(
                    Color.red(color) / 255f,
                    Color.green(color) / 255f,
                    Color.blue(color) / 255f,
                    1f
                )
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
                GLES20.glClearColor(0f, 0f, 0f, 0f)
            }
            val fit = minOf(scaleX, scaleY) * (1f - params.paddingPercent / 100f)
            matrix[0] = fit / scaleX
            matrix[5] = fit / scaleY
            program.setFloatsUniform("uTransformationMatrix", matrix)
            program.bind(inputTexture.texId)
        }

        override fun release() {
            super.release()
            program.delete()
        }
    }
}