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
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.set
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.gpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFilterHistoryInstrumentedTest {

    @Test
    fun historyUsesPastFramesAndClearsOnSeek() {
        render { input ->
            val bright = GlUtil.createTexture(createBitmap(32, 32).apply { eraseColor(Color.rgb(200, 100, 180)) })
            for (type in Type.entries.filter { it.needsHistory }) {
                var layer = VideoFilter(type)
                val effect = layer.gpuEffect { layer }
                val program = effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    program.drawFrame(input, 0)
                    program.drawFrame(bright, 40_000)
                    val displayed = red()
                    program.drawFrame(bright, 40_000)
                    assertEquals(type.name, displayed, red())
                    when (type) {
                        Type.Echo -> {
                            assertEquals(88.0, red().toDouble(), 1.0)
                            layer = layer.copy(amount = 25)
                            program.drawFrame(bright, 40_000)
                            assertEquals(160.0, red().toDouble(), 1.0)
                        }

                        Type.MotionDifference -> {
                            assertEquals(255, red())
                            layer = layer.copy(amount = 25)
                            program.drawFrame(bright, 40_000)
                            assertEquals(40.0, red().toDouble(), 1.0)
                        }

                        Type.Strobe -> {
                            assertEquals(40, red())
                            layer = layer.copy(amount = 30)
                            program.drawFrame(bright, 40_000)
                            assertEquals(200, red())
                            program.drawFrame(input, 40_000)
                            assertEquals(40, red())
                            layer = layer.copy(amount = 8)
                            program.drawFrame(bright, 124_999)
                            assertEquals(40, red())
                            program.drawFrame(bright, 125_000)
                            assertEquals(200, red())
                        }

                        Type.MotionHeatmap -> {
                            assertNotEquals(200, displayed)
                            val ocean = VideoFilter.Heatmap(opacity = 100, palette = GradientPalette.Ocean)
                            layer = layer.copy(heatmap = ocean)
                            program.drawFrame(bright, 40_000)
                            assertNotEquals(displayed, red())
                            layer = layer.copy(heatmap = ocean.copy(opacity = 0))
                            program.drawFrame(bright, 40_000)
                            assertEquals(200, red())
                            layer = layer.copy(heatmap = ocean)
                        }

                        Type.ChannelDelay -> {
                            assertEquals(105.0, displayed.toDouble(), 1.0)
                            layer = layer.copy(detail = 100)
                            program.drawFrame(bright, 40_000)
                            assertEquals(200, red())
                        }

                        Type.SlitScan -> {
                            assertEquals(200, displayed)
                            program.drawFrame(input, 1_000_000)
                            assertEquals(200, red())
                        }

                        Type.ZoomFeedback -> assertEquals(78.0, displayed.toDouble(), 1.0)
                        Type.SpinFeedback -> assertEquals(85.0, displayed.toDouble(), 1.0)
                        Type.ShadowTrails -> assertEquals(53.0, displayed.toDouble(), 1.0)
                        Type.RollingShutter -> assertEquals(120.0, displayed.toDouble(), 3.0)
                        Type.MotionContour, Type.MotionSmear,
                        Type.Deinterlace, Type.TemporalDenoise -> assertEquals(200, displayed)

                        Type.MotionTrails -> {
                            program.drawFrame(input, 80_000)
                            assertEquals(156.0, red().toDouble(), 1.0)
                        }

                        else -> error(type.name)
                    }
                    program.flush()
                    program.drawFrame(input, 0)
                    assertEquals(type.name, if (type == Type.MotionDifference) 0 else 40, red())
                } finally {
                    program.release()
                }
            }
            GlUtil.deleteTexture(bright)
        }
    }

    @Test
    fun contourAndSmearOnlyAffectMovingEdges() {
        val bright = IntArray(32 * 32) { 250 }
        val edge = IntArray(bright.size) { if (it % 32 < 16) 40 else 160 }
        render { input ->
            for (type in listOf(Type.MotionContour, Type.MotionSmear)) {
                val layer = VideoFilter(type)
                for (effect in listOf(layer.gpuEffect(), layer.gpuEffect { layer })) {
                    effect.withProgram {
                        drawPattern(input, bright, 0)
                        val moving = drawPattern(input, edge, 40_000)
                        assertEquals(type.name, edge[24], moving[24])
                        if (type == Type.MotionContour) {
                            assertTrue(moving[16] > edge[16])
                        } else {
                            assertTrue(moving[16] < edge[16])
                        }
                        assertArrayEquals(type.name, edge, drawPattern(input, edge, 80_000))
                    }
                }
            }
        }
    }

    @Test
    fun pausedPreviewReplaysTheDisplayedAndQueuedFramesWithoutLosingHistory() {
        val first = IntArray(32 * 32) { 40 }
        val displayed = IntArray(first.size) { if (it % 32 < 16) 200 else 40 }
        val queued = IntArray(first.size) { 200 }
        render { input ->
            for (type in listOf(Type.MotionHeatmap, Type.Echo)) {
                var layer = VideoFilter(type)
                var showOriginal = false
                val program = layer.gpuEffect { layer.takeUnless { showOriginal } }
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    program.drawPattern(input, first, 0)
                    val current = program.drawPattern(input, displayed, 40_000)
                    val next = program.drawPattern(input, queued, 80_000)
                    assertNotEquals(type.name, displayed[8], current[8])
                    assertNotEquals(type.name, queued[8], next[8])

                    showOriginal = true
                    assertArrayEquals(displayed, program.drawPattern(input, displayed, 40_000))
                    assertArrayEquals(queued, program.drawPattern(input, queued, 80_000))
                    showOriginal = false
                    assertArrayEquals(type.name, current, program.drawPattern(input, displayed, 40_000))
                    assertArrayEquals(type.name, next, program.drawPattern(input, queued, 80_000))

                    if (type == Type.MotionHeatmap) {
                        layer = layer.copy(heatmap = VideoFilter.Heatmap(palette = GradientPalette.Ocean))
                        val recolored = program.drawPattern(input, displayed, 40_000)
                        val recoloredNext = program.drawPattern(input, queued, 80_000)
                        assertNotEquals(current[8], recolored[8])
                        program.flush()
                        program.drawPattern(input, first, 0)
                        assertArrayEquals(recolored, program.drawPattern(input, displayed, 40_000))
                        assertArrayEquals(recoloredNext, program.drawPattern(input, queued, 80_000))
                    }
                } finally {
                    program.release()
                }
            }
        }
    }

    @Test
    fun motionThumbnailUsesOnlyTheAdjacentVideoFrameAndPreservesStaticPreviews() = runBlocking(Dispatchers.IO) {
        val current = createBitmap(32, 32)
        val previous = createBitmap(32, 32)
        for (y in 0 until 32) {
            for (x in 0 until 32) {
                val red = if (y < 16) 20 else 140
                current[x, y] = Color.rgb(red, 30, 40)
                previous[x, y] = Color.rgb(red + if (x < 16) 20 else 0, 30, 40)
            }
        }
        val filter = VideoFilter(Type.MotionDifference)
        val size = IntegerSize(32, 32)
        val motion = VideoFilterThumbnail(filter, previous).transform(current, size)
        assertEquals(40.0, Color.red(motion[8, 8]).toDouble(), 1.0)
        assertEquals(0, Color.red(motion[24, 24]))
        val still = VideoFilterThumbnail(filter, null).transform(current, size)
        assertEquals(Color.rgb(140, 30, 40), still[24, 24])
        assertEquals(Color.rgb(40, 30, 40), previous[8, 8])
    }

    @Test
    fun heatmapDistinguishesModerateAndStrongMotionInPreviewAndExport() {
        val layer = VideoFilter(
            type = Type.MotionHeatmap,
            heatmap = VideoFilter.Heatmap(opacity = 100, palette = GradientPalette.Ocean)
        )
        val first = IntArray(32 * 32) { 40 }
        val second = IntArray(first.size) { if (it % 32 < 16) 80 else 220 }
        render { input ->
            for (effect in listOf(layer.gpuEffect(), layer.gpuEffect { layer })) {
                val program = effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    assertArrayEquals(first, program.drawPattern(input, first, 0))
                    val heat = program.drawPattern(input, second, 40_000)
                    assertTrue(heat[8] + 30 < heat[24])
                    assertNotEquals(second[8], heat[8])
                } finally {
                    program.release()
                }
            }
        }
    }

    @Test
    fun heatmapThumbnailColorsOnlyMotionAndUsesTheSelectedPalette() = runBlocking(Dispatchers.IO) {
        val current = createBitmap(32, 32).apply { eraseColor(Color.rgb(40, 100, 180)) }
        val previous = createBitmap(32, 32)
        for (y in 0 until 32) {
            for (x in 0 until 32) {
                previous[x, y] = if (y < 16) Color.WHITE else current[x, y]
            }
        }
        val size = IntegerSize(32, 32)
        val filter = VideoFilter(Type.MotionHeatmap)
        val ocean = filter.copy(heatmap = VideoFilter.Heatmap(palette = GradientPalette.Ocean))
        val heat = VideoFilterThumbnail(filter, previous).transform(current, size)
        val blue = VideoFilterThumbnail(ocean, previous).transform(current, size)
        assertNotEquals(current[8, 8], heat[8, 8])
        assertNotEquals(heat[8, 8], blue[8, 8])
        assertEquals(current[8, 24], heat[8, 24])
        assertEquals(current[8, 24], blue[8, 24])
        assertEquals(Color.WHITE, previous[8, 8])
    }
}
