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
import androidx.media3.common.GlTextureInfo
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.DefaultGlObjectsProvider
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.filters.domain.model.params.CirclePixelationParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.FalseColorParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.MotionBlurParams
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.decodeLookup
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.gpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.lookupResource
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.visualEffects
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.random.Random

class VideoFilterShaderInstrumentedTest {

    @Test
    fun gpuFiltersCompileRespondToSlidersAndBypassOutsideTheirRange() {
        render { input ->
            for (type in Type.entries) {
                if (type.isMatrix || type == Type.CubeLut) continue
                val original = type.newFilter()
                var layer: VideoFilter? = original
                val effect = original.gpuEffect { layer }
                val program = effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    program.drawFrame(input, 0)
                    program.drawFrame(input, 40_000)
                    if (type == Type.Brightness) assertEquals(168.0, red().toDouble(), 1.0)
                    layer = original.copy(
                        amount = type.limits.last,
                        detail = type.detailLimits.last
                    )
                    program.drawFrame(input, 80_000)
                    if (type == Type.Brightness) assertEquals(255, red())
                    program.flush()
                    layer = null
                    program.drawFrame(input, 0)
                    assertEquals(type.name, 40, red())
                } catch (error: Exception) {
                    throw AssertionError(type.name, error)
                } finally {
                    program.release()
                }
            }
        }
    }

    @Test
    fun lookupPresetsMatchExportAndUpdateThePausedFrame() {
        render { input ->
            val ramp = IntArray(32 * 32) { it % 256 }
            for (type in Type.entries) {
                val image = type.lookupResource?.decodeLookup() ?: continue
                val layer = VideoFilter(type)
                val output = layer.applyTo(input, ramp)
                for (value in 0..255 step 85) {
                    val index = value * 63 / 255
                    val pixel = image.getPixel(index % 8 * 64 + index, index / 8 * 64 + index)
                    assertEquals(
                        type.name,
                        Color.red(pixel).toDouble(),
                        output[value].toDouble(),
                        2.0
                    )
                }
                image.recycle()
                assertArrayEquals(type.name, ramp, layer.copy(amount = 0).applyTo(input, ramp))
            }

            fun lookup(color: Int) = Filters.Lut(
                path = "lookup.png",
                table = Filters.Lut.Table(512, IntArray(512 * 512) { color })
            )

            var layer = VideoFilter(Type.LUT512x512, lut = lookup(Color.RED))
            layer.gpuEffect { layer }.withProgram {
                assertEquals(255, drawPattern(input, ramp, 0).first())
                layer = layer.copy(amount = 50)
                assertEquals(128.0, drawPattern(input, ramp, 0).first().toDouble(), 1.0)
                layer = layer.copy(amount = 100, lut = lookup(Color.BLUE))
                assertEquals(0, drawPattern(input, ramp, 0).last())
                assertEquals(255, channel(2))
            }
            assertArrayEquals(IntArray(ramp.size), layer.applyTo(input, ramp))
        }
    }

    @Test
    fun sobelDetectsEdgesEvenWhenTheRedChannelIsConstant() {
        render { input ->
            val pixels = ByteBuffer.allocateDirect(32 * 32 * 4)
            repeat(32 * 32) { index ->
                pixels.putInt(if (index % 32 < 16) 0x000000ff else 0x00ff00ff)
            }
            pixels.rewind()
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, input)
            GLES20.glTexSubImage2D(
                GLES20.GL_TEXTURE_2D, 0, 0, 0, 32, 32, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels
            )
            for (type in listOf(Type.Sobel, Type.LuminanceGradient, Type.SobelThreshold)) {
                val program = VideoFilter(type).gpuEffect()
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    program.drawFrame(input, 0)
                    assertEquals(type.name, if (type == Type.SobelThreshold) 0 else 255, red())
                } finally {
                    program.release()
                }
            }
        }
    }

    @Test
    fun falseColorReplacesBothColorsOnThePausedFrame() {
        render { input ->
            var layer = Type.FalseColor.newFilter()
            val program = layer.gpuEffect { layer }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                fun checkColor(level: Int, expected: Int) {
                    uploadPattern(input, IntArray(32 * 32) { level })
                    program.drawFrame(input, 0)
                    assertEquals(Color.red(expected), red())
                    assertEquals(Color.green(expected), channel(1))
                    assertEquals(Color.blue(expected), channel(2))
                }
                checkColor(0, Color.YELLOW)
                checkColor(255, Color.MAGENTA)
                layer = layer.copy(
                    parameters = FalseColorParams(
                        darkColor = ColorModel(Color.BLUE),
                        lightColor = ColorModel(Color.GREEN)
                    )
                )
                checkColor(0, Color.BLUE)
                checkColor(255, Color.GREEN)
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun sketchPreservesTheInkInsideAStrokeAndRemovesThePaperColor() {
        render { input ->
            val paper = IntArray(32 * 32) { if (it % 32 in 15..17) 20 else 220 }
            val result = VideoFilter(Type.Sketch).applyTo(input, paper)
            assertEquals(55, result[16])
            assertEquals(255, result[14])
            assertEquals(255, result[18])
        }
    }

    @Test
    fun pixelationSamplesCellCentersAndAnaglyphWrapsAtTheFrameEdges() {
        val ramp = IntArray(32 * 32) { it % 32 * 7 }
        render { input ->
            val cells = VideoFilter(Type.Pixelation, amount = 1200).applyTo(input, ramp)
            assertEquals(ramp[4], cells[0])
            assertEquals(ramp[4], cells[5])
            assertEquals(ramp[12], cells[6])
            assertEquals(ramp[28], cells[29])
            assertEquals(ramp[31], cells[31])

            val shifted = VideoFilter(Type.Anaglyph, amount = 2).applyTo(input, ramp)
            assertEquals(ramp[2], shifted[0])
            assertEquals(ramp[1], shifted[31])
            assertEquals(ramp[14], channel(1))
        }
    }

    @Test
    fun circlePixelationResizesCellsOnThePausedFrameAndMatchesExport() {
        val info = VideoInfo(width = 32, height = 32, durationMs = 1000)
        fun cells(layers: Float) = Filters(
            listOf(
                VideoFilter(
                    Type.CirclePixelation,
                    parameters = CirclePixelationParams(layers = layers)
                )
            )
        )

        var params = cells(90f)
        val preview = params.previewEffects(info) { VideoPreviewFrame(params) }.single() as GlEffect
        render { input ->
            val ramp = IntArray(32 * 32) { it % 32 * 7 }
            preview.withProgram {
                fun checkCells(left: Int, right: Int) {
                    val result = drawPattern(input, ramp, 0)
                    assertEquals(ramp[left], result[2 * 32 + 2])
                    assertEquals(ramp[right], result[2 * 32 + 5])
                    val export = params.visualEffects(info).single() as GlEffect
                    assertArrayEquals(result, export.withProgram { drawPattern(input, ramp, 0) })
                }

                checkCells(left = 2, right = 6)
                params = cells(180f)
                checkCells(left = 4, right = 4)
            }
        }
    }

    @Test
    fun twoPassEnhancementsCombineTheBlurWithTheOriginalFrame() {
        val gray = IntArray(32 * 32) { 40 }
        render { input ->
            for ([type, expected] in listOf(Type.Glow to 120, Type.HighPass to 128, Type.Unsharp to 40)) {
                val result = VideoFilter(type).applyTo(input, gray)
                assertEquals(type.name, expected.toDouble(), result[16].toDouble(), 1.0)
            }
        }
    }

    @Test
    fun colorControlsUseThePhotoFilterUnits() {
        render { input ->
            fun check(layer: VideoFilter, red: Int, green: Int, blue: Int) {
                layer.gpuEffect().withProgram {
                    drawFrame(input, 0)
                    listOf(red, green, blue).forEachIndexed { index, expected ->
                        assertEquals(layer.type.name, expected.toDouble(), channel(index).toDouble(), 2.0)
                    }
                }
            }
            check(VideoFilter(Type.Vibrance, amount = 50), 77, 137, 217)
            check(VideoFilter(Type.Hue), 141, 48, 182)
            check(VideoFilter(Type.Cinematic), 28, 116, 201)
            check(VideoFilter(Type.Cinematic, amount = 0), 0, 0, 0)
        }
    }

    @Test
    fun thresholdKeepsTheSelectedLevelBlack() {
        val ramp = IntArray(32 * 32) { it % 256 }
        render { input ->
            for (level in listOf(0, 128, 255)) {
                val output = VideoFilter(Type.Threshold, amount = level).applyTo(input, ramp)
                assertArrayEquals(IntArray(ramp.size) { if (ramp[it] > level) 255 else 0 }, output)
            }
        }
    }

    @Test
    fun denoiseReducesNoiseWithoutBleedingAcrossFineLinesOrEdges() {
        val random = Random(38)
        val clean = IntArray(32 * 32) { i ->
            val x = i % 32
            if ((x < 16 && x != 5) || x == 21) 48 else 192
        }
        val noisy = IntArray(clean.size) { clean[it] + random.nextInt(-22, 23) }
        fun error(frame: IntArray) = frame.indices.sumOf {
            val diff = frame[it] - clean[it]
            diff * diff
        }
        render { input ->
            var layer = VideoFilter(Type.Denoise, amount = 55)
            val program = layer.gpuEffect { layer }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                for (radius in listOf(1, 2, 5)) {
                    layer = layer.copy(detail = radius)
                    val filtered = program.drawPattern(input, noisy, 0)
                    assertTrue("Radius $radius", error(filtered) * 4 < error(noisy))
                    assertTrue(filtered.indices.all { abs(filtered[it] - clean[it]) <= 22 })
                    val fineLine = IntArray(clean.size) { if (it % 32 == 16) 80 else 48 }
                    val result = program.drawPattern(input, fineLine, 0)
                    assertTrue("Radius $radius", result[16] - result[15] >= 28)
                }
                layer = layer.copy(amount = 0)
                assertTrue(noisy.contentEquals(program.drawPattern(input, noisy, 0)))
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun motionBlurHasNoGapsAlongEitherAxis() {
        render { input ->
            var layer = Type.MotionBlur.newFilter()
            val program = layer.gpuEffect { layer }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                for (angle in listOf(0, 90)) {
                    fun coordinate(i: Int) = if (angle == 0) i % 32 else i / 32
                    val line = IntArray(32 * 32) { if (coordinate(it) == 16) 255 else 0 }
                    for (radius in listOf(0, 1, 10, 15, 50, 100)) {
                        layer = layer.copy(
                            parameters = MotionBlurParams(
                                kernelSize = 2 * radius + 1,
                                angle = angle.toFloat(),
                                edgeMode = BlurEdgeMode.Clamp
                            )
                        )
                        val blurred = program.drawPattern(input, line, 0)
                        val intensity = 255.0 / (2 * radius + 1)
                        for (i in blurred.indices) {
                            val expected = if (abs(coordinate(i) - 16) <= radius) intensity else 0.0
                            assertEquals("Angle $angle, radius $radius", expected, blurred[i].toDouble(), 1.0)
                        }
                    }
                }
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun boxBlurIsCenteredInBothPreviewAndExport() {
        val info = VideoInfo(width = 32, height = 32, durationMs = 1000)
        val params = Filters(listOf(VideoFilter(Type.BoxBlur, amount = 2)))
        val preview = params.previewEffects(info) { VideoPreviewFrame(params) }.single()
        val export = params.visualEffects(info).single()
        render { input ->
            val pixels = IntArray(32 * 32) { if (it % 32 == 16) 255 else 0 }
            uploadPattern(input, pixels)
            for (effect in listOf(preview, export)) {
                val program = (effect as GlEffect).toGlShaderProgram(videoTestContext, false)
                try {
                    lateinit var output: GlTextureInfo
                    program.setOutputListener(object : GlShaderProgram.OutputListener {
                        override fun onOutputFrameAvailable(texture: GlTextureInfo, presentationTimeUs: Long) {
                            output = texture
                        }
                    })
                    program.queueInputFrame(DefaultGlObjectsProvider(), GlTextureInfo(input, -1, -1, 32, 32), 0)
                    GlUtil.focusFramebufferUsingCurrentContext(output.fboId, 32, 32)
                    val row = ByteBuffer.allocateDirect(32 * 4)
                    GLES20.glReadPixels(0, 16, 32, 1, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, row)
                    for (x in 0 until 32) {
                        val expected = if (x in 14..18) 51.0 else 0.0
                        assertEquals("Column $x", expected, row.get(x * 4).toDouble(), 1.0)
                    }
                    program.releaseOutputFrame(output)
                } finally {
                    program.release()
                }
            }
        }
    }

    @Test
    fun deinterlaceRebuildsFastPansOnTheFirstFrameAfterSeek() {
        render { input ->
            var layer = VideoFilter(Type.Deinterlace)
            val program = layer.gpuEffect { layer }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                fun value(i: Int, field: Int) = if (i % 32 - 12 * field in 2..17) 220 else 32
                val frame = IntArray(32 * 32) { value(it, (31 - it / 32) % 2) }
                for (field in 0..1) {
                    program.flush()
                    layer = layer.copy(detail = field)
                    val output = program.drawPattern(input, frame, 200_000)
                    assertArrayEquals(IntArray(frame.size) { value(it, field) }, output)
                }
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun deinterlaceRebuildsMovingFieldsAndPreservesStaticSinglePixelStripes() {
        render { input ->
            var layer = VideoFilter(Type.Deinterlace)
            val program = layer.gpuEffect { layer }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                for (field in 0..1) {
                    program.flush()
                    layer = layer.copy(detail = field)
                    repeat(5) { frame ->
                        fun pattern(i: Int, parity: Int): Int {
                            val x = i % 32
                            if (x < 8) return if (i / 32 % 2 == 0) 32 else 220
                            val start = 11 + frame * 2 + parity * 2
                            return if (x in start until start + 8) 220 else 32
                        }
                        val interlaced = IntArray(32 * 32) { pattern(it, (31 - it / 32) % 2) }
                        val output = program.drawPattern(input, interlaced, frame * 40_000L)
                        for (i in output.indices) {
                            assertEquals("Field $field, frame $frame, pixel $i", pattern(i, field), output[i])
                        }
                    }
                }
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun deinterlaceFollowsRepeatingEdgesWhenIndividualPixelsDoNotChange() {
        render { input ->
            val layer = VideoFilter(Type.Deinterlace)
            val program = layer.gpuEffect().toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                for (width in listOf(4, 8)) {
                    program.flush()
                    fun bars(x: Int, field: Int): Int {
                        val position = x + 32 - (width - 1) * field
                        return if (position / width % 2 == 0) 220 else 32
                    }
                    repeat(2) { frame ->
                        val inputFrame = IntArray(32 * 32) {
                            bars(it % 32, frame * 2 + (31 - it / 32) % 2)
                        }
                        val output = program.drawPattern(input, inputFrame, frame * 40_000L)
                        if (frame == 1) {
                            for (x in 8 until 24) {
                                assertEquals("Width $width, column $x", bars(x, 2), output[x])
                            }
                        }
                    }
                }
            } finally {
                program.release()
            }
        }
    }
}