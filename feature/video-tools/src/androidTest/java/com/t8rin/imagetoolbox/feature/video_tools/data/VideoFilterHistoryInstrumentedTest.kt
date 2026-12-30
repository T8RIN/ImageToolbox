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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChannelDelayFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.DeinterlaceFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GlitchFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MotionHeatmapFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MotionHeatmapFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.needsHistory
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiMotionDifferenceFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiMotionHeatmapFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.createUiVideoFilter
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
        render(
            block = { input ->
                val bright = GlUtil.createTexture(createBitmap(32, 32).apply {
                    eraseColor(
                        Color.rgb(
                            200,
                            100,
                            180
                        )
                    )
                })
                for (registration in GeneratedVideoFilterCatalog.registrations) {
                    val editor = registration.create(null)
                    var filter = editor.transformation
                    if (!filter.needsHistory) continue
                    val effect = filter.gpuEffect(at = { filter })
                    val program =
                        effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                    try {
                        program.configure(32, 32)
                        program.drawFrame(input, 0)
                        program.drawFrame(bright, 40_000)
                        val displayed = red()
                        program.drawFrame(bright, 40_000)
                        assertEquals(registration.key, displayed, red())
                        when (filter) {
                            is VideoFilter.Echo -> {
                                assertEquals(88.0, red().toDouble(), 1.0)
                                filter =
                                    editor.copy(VideoFilterValues.echo(strength = 25)).transformation
                                program.drawFrame(bright, 40_000)
                                assertEquals(160.0, red().toDouble(), 1.0)
                            }

                            is VideoFilter.MotionDifference -> {
                                assertEquals(255, red())
                                filter = editor.copy(
                                    VideoFilterValues.motionDifference(strength = 25)
                                ).transformation
                                program.drawFrame(bright, 40_000)
                                assertEquals(40.0, red().toDouble(), 1.0)
                            }

                            is VideoFilter.Strobe -> {
                                assertEquals(40, red())
                                filter =
                                    editor.copy(VideoFilterValues.strobe(fps = 30)).transformation
                                program.drawFrame(bright, 40_000)
                                assertEquals(200, red())
                                program.drawFrame(input, 40_000)
                                assertEquals(40, red())
                                filter =
                                    editor.copy(VideoFilterValues.strobe(fps = 8)).transformation
                                program.drawFrame(bright, 124_999)
                                assertEquals(40, red())
                                program.drawFrame(bright, 125_000)
                                assertEquals(200, red())
                            }

                            is VideoFilter.MotionHeatmap -> {
                                assertNotEquals(200, displayed)
                                val ocean = MotionHeatmapFilterCodec.Default.copy(
                                    opacity = 100,
                                    palette = GradientPalette.Ocean
                                )
                                filter = editor.copy(ocean).transformation
                                program.drawFrame(bright, 40_000)
                                assertNotEquals(displayed, red())
                                filter = editor.copy(ocean.copy(opacity = 0)).transformation
                                program.drawFrame(bright, 40_000)
                                assertEquals(200, red())
                                filter = editor.copy(ocean).transformation
                            }

                            is VideoFilter.ChannelDelay -> {
                                assertEquals(105.0, displayed.toDouble(), 1.0)
                                filter = editor.copy(
                                    ChannelDelayFilterCodec.Default.copy(balance = 100)
                                ).transformation
                                program.drawFrame(bright, 40_000)
                                assertEquals(200, red())
                            }

                            is VideoFilter.SlitScan -> {
                                assertEquals(200, displayed)
                                program.drawFrame(input, 1_000_000)
                                assertEquals(200, red())
                            }

                            is VideoFilter.ZoomFeedback -> assertEquals(78.0, displayed.toDouble(), 1.0)
                            is VideoFilter.SpinFeedback -> assertEquals(85.0, displayed.toDouble(), 1.0)
                            is VideoFilter.ShadowTrails -> assertEquals(53.0, displayed.toDouble(), 1.0)
                            is VideoFilter.RollingShutter -> assertEquals(120.0, displayed.toDouble(), 3.0)
                            is VideoFilter.MotionContour, is VideoFilter.MotionSmear,
                            is VideoFilter.Deinterlace, is VideoFilter.TemporalDenoise -> {
                                assertEquals(200, displayed)
                            }

                            is VideoFilter.MotionTrails -> {
                                program.drawFrame(input, 80_000)
                                assertEquals(156.0, red().toDouble(), 1.0)
                            }

                            else -> error(registration.key)
                        }
                        program.flush()
                        program.drawFrame(input, 0)
                        val expected = if (filter is VideoFilter.MotionDifference) 0 else 40
                        assertEquals(registration.key, expected, red())
                    } finally {
                        program.release()
                    }
                }
                GlUtil.deleteTexture(bright)
            }
        )
    }

    @Test
    fun contourAndSmearOnlyAffectMovingEdges() {
        val bright = IntArray(32 * 32) { 250 }
        val edge = IntArray(bright.size) { if (it % 32 < 16) 40 else 160 }
        render(
            block = { input ->
                for (type in listOf(VideoFilter.MotionContour::class, VideoFilter.MotionSmear::class)) {
                    val filter = createUiVideoFilter(type).transformation
                    for (effect in listOf(filter.gpuEffect(), filter.gpuEffect(at = { filter }))) {
                        effect.withProgram(
                            block = {
                                drawPattern(
                                    input = input,
                                    frame = bright,
                                    timeUs = 0
                                )
                                val moving = drawPattern(
                                    input = input,
                                    frame = edge,
                                    timeUs = 40_000
                                )
                                assertEquals(type.simpleName, edge[24], moving[24])
                                if (type == VideoFilter.MotionContour::class) {
                                    assertTrue(moving[16] > edge[16])
                                } else {
                                    assertTrue(moving[16] < edge[16])
                                }
                                assertArrayEquals(
                                    type.simpleName,
                                    edge,
                                    drawPattern(
                                        input = input,
                                        frame = edge,
                                        timeUs = 80_000
                                    )
                                )
                            }
                        )
                    }
                }
            }
        )
    }

    @Test
    fun pausedPreviewReplaysTheDisplayedAndQueuedFramesWithoutLosingHistory() {
        val first = IntArray(32 * 32) { 40 }
        val displayed = IntArray(first.size) { if (it % 32 < 16) 200 else 40 }
        val queued = IntArray(first.size) { 200 }
        render(
            block = { input ->
                for (type in listOf(VideoFilter.MotionHeatmap::class, VideoFilter.Echo::class)) {
                    val editor = createUiVideoFilter(type)
                    var filter = editor.transformation
                    var showOriginal = false
                    val program = filter.gpuEffect(at = { filter.takeUnless { showOriginal } })
                        .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                    try {
                        program.configure(32, 32)
                        program.drawPattern(
                            input = input,
                            frame = first,
                            timeUs = 0
                        )
                        val current = program.drawPattern(
                            input = input,
                            frame = displayed,
                            timeUs = 40_000
                        )
                        val next = program.drawPattern(
                            input = input,
                            frame = queued,
                            timeUs = 80_000
                        )
                        assertNotEquals(type.simpleName, displayed[8], current[8])
                        assertNotEquals(type.simpleName, queued[8], next[8])

                        showOriginal = true
                        assertArrayEquals(
                            displayed,
                            program.drawPattern(
                                input = input,
                                frame = displayed,
                                timeUs = 40_000
                            )
                        )
                        assertArrayEquals(
                            queued,
                            program.drawPattern(
                                input = input,
                                frame = queued,
                                timeUs = 80_000
                            )
                        )
                        showOriginal = false
                        assertArrayEquals(
                            type.simpleName,
                            current,
                            program.drawPattern(
                                input = input,
                                frame = displayed,
                                timeUs = 40_000
                            )
                        )
                        assertArrayEquals(
                            type.simpleName,
                            next,
                            program.drawPattern(
                                input = input,
                                frame = queued,
                                timeUs = 80_000
                            )
                        )

                        if (type == VideoFilter.MotionHeatmap::class) {
                            filter = editor.copy(
                                MotionHeatmapFilterCodec.Default.copy(palette = GradientPalette.Ocean)
                            ).transformation
                            val recolored = program.drawPattern(
                                input = input,
                                frame = displayed,
                                timeUs = 40_000
                            )
                            val recoloredNext = program.drawPattern(
                                input = input,
                                frame = queued,
                                timeUs = 80_000
                            )
                            assertNotEquals(current[8], recolored[8])
                            program.flush()
                            program.drawPattern(
                                input = input,
                                frame = first,
                                timeUs = 0
                            )
                            assertArrayEquals(
                                recolored,
                                program.drawPattern(
                                    input = input,
                                    frame = displayed,
                                    timeUs = 40_000
                                )
                            )
                            assertArrayEquals(
                                recoloredNext,
                                program.drawPattern(
                                    input = input,
                                    frame = queued,
                                    timeUs = 80_000
                                )
                            )
                        }
                    } finally {
                        program.release()
                    }
                }
            }
        )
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
        val filter = UiMotionDifferenceFilter()
        val thumbnail = VideoFilterThumbnail(filter.transformation)
        val motion = thumbnail.render(
            input = current,
            previous = previous
        )
        assertEquals(40.0, Color.red(motion[8, 8]).toDouble(), 1.0)
        assertEquals(0, Color.red(motion[24, 24]))
        val still = thumbnail.render(
            input = current,
            previous = null
        )
        assertEquals(Color.rgb(140, 30, 40), still[24, 24])
        assertEquals(Color.rgb(40, 30, 40), previous[8, 8])
    }

    @Test
    fun deinterlaceThumbnailKeepsTheSelectedFieldFromTheTop() = runBlocking(Dispatchers.IO) {
        fun bar(x: Int, field: Int) = if (x - 12 * field in 2..17) Color.WHITE else Color.BLACK
        val source = createBitmap(32, 32)
        for (y in 0 until 32) {
            for (x in 0 until 32) source[x, y] = bar(
                x = x,
                field = y % 2
            )
        }
        for (field in 0..1) {
            val filter = DeinterlaceFilter(
                value = VideoFilterValues.deinterlace(strength = 1f, field = field)
            )
            val thumbnail = VideoFilterThumbnail(filter).transform(
                input = source,
                size = IntegerSize(
                    width = 32,
                    height = 32
                )
            )
            for (y in 0 until 32) {
                for (x in 0 until 32) assertEquals(
                    bar(
                        x = x,
                        field = field
                    ),
                    thumbnail[x, y]
                )
            }
        }
    }

    @Test
    fun glitchThumbnailAndFirstFrameShiftTheSameRows() {
        val filter = GlitchFilter(
            value = VideoFilterValues.glitch(
                amount = 100f,
                repeatCount = 20f,
                seed = 15f
            )
        )
        val ramp = IntArray(32 * 32) { it % 32 * 7 }
        val image = createBitmap(32, 32)
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val value = ramp[x]
                image[x, y] = Color.rgb(value, value, value)
            }
        }
        val thumbnail = VideoFilterThumbnail(filter).render(
            input = image,
            previous = null
        )
        render(
            block = { input ->
                val first = filter.applyTo(
                    input = input,
                    pattern = ramp
                )
                for (y in 0 until image.height) {
                    val red = Color.red(thumbnail[8, y])
                    assertEquals(red.toDouble(), first[(31 - y) * 32 + 8].toDouble(), 1.0)
                }
                assertTrue(first.indices.any { first[it] != ramp[it] })
            }
        )
    }

    @Test
    fun temporalPreviewsUseTheSelectedImageAndPreserveItsPixels() = runBlocking(Dispatchers.IO) {
        val image = createBitmap(96, 96).apply {
            eraseColor(Color.BLACK)
            for (y in 0 until height) {
                for (x in 48 until width) this[x, y] = Color.WHITE
            }
        }
        val size = IntegerSize(
            width = image.width,
            height = image.height
        )
        val filter = UiMotionDifferenceFilter()
        val difference = VideoFilterThumbnail(filter.transformation).transform(
            input = image,
            size = size
        )
        assertEquals(Color.BLACK, difference[24, 48])
        assertEquals(Color.WHITE, difference[48, 48])
        assertEquals(Color.BLACK, difference[72, 48])

        val thumbnail = VideoFilterThumbnail(
            UiMotionHeatmapFilter().transformation
        )
        val still = thumbnail.render(
            input = image,
            previous = image
        )
        assertTrue(still.sameAs(image))
        val heat = thumbnail.transform(
            input = image,
            size = size
        )
        assertEquals(Color.BLACK, heat[24, 48])
        assertNotEquals(Color.WHITE, heat[48, 48])
        assertEquals(Color.WHITE, heat[72, 48])
        assertEquals(Color.BLACK, image[47, 48])
        assertEquals(Color.WHITE, image[48, 48])
    }

    @Test
    fun heatmapDistinguishesModerateAndStrongMotionInPreviewAndExport() {
        val filter = MotionHeatmapFilter(
            value = MotionHeatmapFilterCodec.Default.copy(
                opacity = 100,
                palette = GradientPalette.Ocean
            )
        )
        val first = IntArray(32 * 32) { 40 }
        val second = IntArray(first.size) { if (it % 32 < 16) 80 else 220 }
        render(
            block = { input ->
                for (effect in listOf(filter.gpuEffect(), filter.gpuEffect(at = { filter }))) {
                    val program =
                        effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                    try {
                        program.configure(32, 32)
                        assertArrayEquals(
                            first,
                            program.drawPattern(
                                input = input,
                                frame = first,
                                timeUs = 0
                            )
                        )
                        val heat = program.drawPattern(
                            input = input,
                            frame = second,
                            timeUs = 40_000
                        )
                        assertTrue(heat[8] + 30 < heat[24])
                        assertNotEquals(second[8], heat[8])
                    } finally {
                        program.release()
                    }
                }
            }
        )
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
        val filter = UiMotionHeatmapFilter()
        val ocean = filter.copy(
            MotionHeatmapFilterCodec.Default.copy(palette = GradientPalette.Ocean)
        )
        val heat = VideoFilterThumbnail(filter.transformation).render(
            input = current,
            previous = previous
        )
        val blue = VideoFilterThumbnail(ocean.transformation).render(
            input = current,
            previous = previous
        )
        assertNotEquals(current[8, 8], heat[8, 8])
        assertNotEquals(heat[8, 8], blue[8, 8])
        assertEquals(current[8, 24], heat[8, 24])
        assertEquals(current[8, 24], blue[8, 24])
        assertEquals(Color.WHITE, previous[8, 8])
    }
}