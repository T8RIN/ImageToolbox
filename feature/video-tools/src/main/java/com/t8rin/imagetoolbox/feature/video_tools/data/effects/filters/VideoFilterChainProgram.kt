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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilter

internal class VideoFilterBatchProgram(
    hdr: Boolean,
    private val passes: List<Pass>
) : VideoFilterChainProgram(hdr) {

    class Pass(
        val filter: VideoFilter<*>,
        val at: (Long) -> VideoFilter<*>?
    )

    override val filters = passes.map { VideoGpuImageFilter(it.filter) }
    private val active = ArrayList<GPUImageFilter>(passes.size)

    override fun activeFilters(timeUs: Long): List<GPUImageFilter> {
        active.clear()
        passes.forEachIndexed { index, pass ->
            val filter = pass.at(timeUs) ?: return@forEachIndexed
            val gpuFilter = filters[index]
            gpuFilter.currentFilter = filter
            gpuFilter.timeUs = timeUs
            active.add(gpuFilter)
        }
        return active
    }
}

internal abstract class VideoFilterChainProgram(
    private val hdr: Boolean
) : BaseGlShaderProgram(hdr, 1) {
    protected abstract val filters: List<GPUImageFilter>
    protected abstract fun activeFilters(timeUs: Long): List<GPUImageFilter>

    private val positions = GlUtil.createBuffer(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
    private val coordinates = GlUtil.createBuffer(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f))
    private val original = GPUImageFilter()
    private val target = IntArray(1)
    private val textures = IntArray(2)
    private val buffers = IntArray(2)

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        releaseFrameBuffers(
            buffers = buffers,
            textures = textures
        )
        original.ifNeedInit()
        original.onOutputSizeChanged(inputWidth, inputHeight)
        configureFilters()
        return Size(inputWidth, inputHeight)
    }

    protected fun configureFilters() {
        filters.forEach {
            it.ifNeedInit()
            it.onOutputSizeChanged(original.outputWidth, original.outputHeight)
        }
        releaseFrameBuffers(
            buffers = buffers,
            textures = textures,
            from = filters.lastIndex.coerceAtLeast(0)
        )
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val active = activeFilters(presentationTimeUs)
        when (active.size) {
            0 -> original.onDraw(inputTexId, positions, coordinates)
            1 -> active.single().onDraw(inputTexId, positions, coordinates)
            else -> drawPasses(
                inputTexId = inputTexId,
                active = active
            )
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GlUtil.checkGlError()
    }

    private fun drawPasses(inputTexId: Int, active: List<GPUImageFilter>) {
        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, target, 0)
        var input = inputTexId
        active.forEachIndexed { index, filter ->
            val slot = index % 2
            val buffer = if (index == active.lastIndex) {
                target[0]
            } else {
                if (buffers[slot] == 0) {
                    textures[slot] =
                        GlUtil.createTexture(original.outputWidth, original.outputHeight, hdr)
                    buffers[slot] = GlUtil.createFboForTexture(textures[slot])
                }
                buffers[slot]
            }
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, buffer)
            filter.onDraw(input, positions, coordinates)
            input = textures[slot]
        }
    }

    override fun release() {
        filters.forEach { it.destroy() }
        original.destroy()
        releaseFrameBuffers(
            buffers = buffers,
            textures = textures
        )
        super.release()
    }
}

internal fun releaseFrameBuffers(
    buffers: IntArray,
    textures: IntArray,
    from: Int = 0
) {
    for (i in from until buffers.size) {
        if (buffers[i] != 0) GlUtil.deleteFbo(buffers[i])
        if (textures[i] != 0) GlUtil.deleteTexture(textures[i])
        buffers[i] = 0
        textures[i] = 0
    }
}