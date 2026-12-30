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

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.graphics.Color
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.visualEffects
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import org.junit.Assert.assertArrayEquals
import java.nio.ByteBuffer
import java.util.concurrent.FutureTask
import kotlin.concurrent.thread

internal fun render(block: (Int) -> Unit) {
    val frame = FutureTask { runCatching { renderFrame(block) } }
    thread(block = frame::run)
    frame.get().getOrThrow()
}

private fun renderFrame(block: (Int) -> Unit) {
    val display = GlUtil.getDefaultEglDisplay()
    val context = GlUtil.createEglContext(display)
    val surface = GlUtil.createFocusedPlaceholderEglSurface(context, display)
    try {
        val bitmap = createBitmap(32, 32).apply { eraseColor(Color.rgb(40, 100, 180)) }
        val input = GlUtil.createTexture(bitmap)
        val output = GlUtil.createTexture(32, 32, false)
        val target = GlUtil.createFboForTexture(output)
        GlUtil.focusFramebufferUsingCurrentContext(target, 32, 32)
        block(input)
        GlUtil.deleteFbo(target)
        GlUtil.deleteTexture(output)
        GlUtil.deleteTexture(input)
        GlUtil.checkGlError()
    } finally {
        GlUtil.destroyEglSurface(display, surface)
        GlUtil.destroyEglContext(display, context)
        GlUtil.terminate(display)
    }
}

internal fun red() = channel(0)

internal fun channel(index: Int): Int {
    val color = ByteBuffer.allocateDirect(4)
    GLES20.glReadPixels(16, 16, 1, 1, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, color)
    GlUtil.checkGlError()
    return color.get(index).toInt() and 0xff
}

internal fun uploadPattern(input: Int, frame: IntArray): ByteBuffer {
    val pixels = ByteBuffer.allocateDirect(frame.size * 4)
    frame.forEach { value -> pixels.putInt((value * 0x01010100) or 0xff) }
    pixels.rewind()
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, input)
    GLES20.glTexSubImage2D(
        GLES20.GL_TEXTURE_2D, 0, 0, 0, 32, 32, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels
    )
    return pixels
}

internal fun BaseGlShaderProgram.drawPattern(input: Int, frame: IntArray, timeUs: Long): IntArray {
    val pixels = uploadPattern(
        input = input,
        frame = frame
    )
    drawFrame(input, timeUs)
    GLES20.glReadPixels(0, 0, 32, 32, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels)
    GlUtil.checkGlError()
    return IntArray(frame.size) { pixels.get(it * 4).toInt() and 0xff }
}

internal fun VideoFilter<*>.applyTo(input: Int, pattern: IntArray): IntArray {
    val info = VideoInfo(
        width = 32,
        height = 32,
        durationMs = 1000
    )
    val params = Filters(listOf(this))
    val export = params.visualEffects(info).single() as GlEffect
    val preview = params.previewEffects(
        info = info,
        frame = { VideoPreviewFrame(params) }
    ).single() as GlEffect
    val output = export.withProgram(
        block = {
            drawPattern(
                input = input,
                frame = pattern,
                timeUs = 0
            )
        }
    )
    assertArrayEquals(
        this::class.simpleName,
        output,
        preview.withProgram(
            block = {
                drawPattern(
                    input = input,
                    frame = pattern,
                    timeUs = 0
                )
            }
        )
    )
    return output
}

internal fun <T> GlEffect.withProgram(block: BaseGlShaderProgram.() -> T): T {
    val program = toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
    return try {
        program.configure(32, 32)
        program.block()
    } finally {
        program.release()
    }
}