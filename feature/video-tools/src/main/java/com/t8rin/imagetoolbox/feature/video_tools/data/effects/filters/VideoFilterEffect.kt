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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type

internal fun VideoFilter.gpuEffect(
    at: ((Long) -> VideoFilter?)? = null
) = GlEffect { _, hdr ->
    val active = at ?: { _: Long -> this }
    when {
        type.multiPass -> VideoMultiPassProgram(
            type = type,
            hdr = hdr,
            at = active
        )

        type == Type.ToneCurves -> VideoCurvesProgram(
            hdr = hdr,
            at = active
        )

        type == Type.MotionHeatmap -> MotionHeatmap(
            hdr = hdr,
            preview = at != null,
            at = active
        )
        else -> VideoFilterProgram(
            type = type,
            hdr = hdr,
            preview = at != null,
            at = active
        )
    }
}

private class VideoFilterProgram(
    private val type: Type,
    private val hdr: Boolean,
    preview: Boolean,
    private val at: (Long) -> VideoFilter?
) : BaseGlShaderProgram(hdr, 1) {
    private val filter = VideoGpuImageFilter(type)
    private val positions = GlUtil.createBuffer(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
    private val coordinates = GlUtil.createBuffer(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f))
    private val history = if (type.needsHistory) VideoFrameHistory(preview) else null
    private val textures = IntArray(history?.size ?: 0)
    private var source = 0
    private val target = IntArray(1)

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        filter.ifNeedInit()
        filter.onOutputSizeChanged(inputWidth, inputHeight)
        releaseHistory()
        history?.clear()
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val layer = at(presentationTimeUs)
        filter.layer = layer
        filter.timeUs = presentationTimeUs
        if (history == null || layer == null) {
            history?.bypass(presentationTimeUs)
            filter.previousTexture = 0
        } else {
            history.advance(presentationTimeUs)
            val previousUs = history.previousUs
            val usePrevious = previousUs >= 0 && (type != Type.Strobe ||
                    presentationTimeUs * layer.amount / 1_000_000L == previousUs * layer.amount / 1_000_000L)
            filter.previousTexture = if (usePrevious) textures[history.previousIndex] else 0
        }
        filter.onDraw(inputTexId, positions, coordinates)
        if (history != null && layer != null) {
            val index = history.index
            if (textures[index] == 0) {
                textures[index] = GlUtil.createTexture(filter.outputWidth, filter.outputHeight, hdr)
            }
            val texture = textures[index]
            if (type != Type.Strobe || filter.previousTexture != texture) {
                storeFrame(
                    input = inputTexId,
                    texture = texture
                )
            }
        }
        GlUtil.checkGlError()
    }

    private fun storeFrame(input: Int, texture: Int) {
        if (type.history == VideoFilter.History.Source) {
            GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, target, 0)
            if (source == 0) {
                source = GlUtil.createFboForTexture(input)
            } else {
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, source)
                GLES20.glFramebufferTexture2D(
                    GLES20.GL_FRAMEBUFFER,
                    GLES20.GL_COLOR_ATTACHMENT0,
                    GLES20.GL_TEXTURE_2D,
                    input,
                    0
                )
            }
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glCopyTexSubImage2D(
            GLES20.GL_TEXTURE_2D, 0, 0, 0, 0, 0, filter.outputWidth, filter.outputHeight
        )
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        if (source != 0) GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, target[0])
    }

    override fun flush() {
        history?.clear()
        super.flush()
    }

    private fun releaseHistory() {
        if (source != 0) GlUtil.deleteFbo(source)
        source = 0
        textures.forEach { if (it != 0) GlUtil.deleteTexture(it) }
        textures.fill(0)
    }

    override fun release() {
        filter.destroy()
        releaseHistory()
        super.release()
    }
}