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
import androidx.media3.common.util.UnstableApi
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.TransferFunc
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.gpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.BlackAndWhiteFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.BlackHatFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ClosingFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ColorMatrix3x3Filter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.Convolution3x3Filter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.FeedbackFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GradientMapFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.LinearBoxBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MorphologicalGradientFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.OpeningFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.TopHatFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ViridisFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiBlackAndWhiteFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGradientMapFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiJavaLookAndFeelFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSimpleSketchFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiViridisFilter
import com.t8rin.opencv_tools.color_map.ColorMap
import com.t8rin.opencv_tools.color_map.model.ColorMapType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

class VideoPhotoFilterInstrumentedTest {

    @Test
    fun blackAndWhiteUsesPhotoLuminanceAndPreservesTheSourceAtZeroStrength() {
        render(
            block = { input ->
                val filter = UiBlackAndWhiteFilter().transformation
                filter.gpuEffect().withProgram(
                    block = {
                        drawFrame(input, 0)
                        assertEquals(93, red())
                        assertEquals(red(), channel(1))
                        assertEquals(red(), channel(2))
                    }
                )
                val neutral = BlackAndWhiteFilter(VideoFilterValues.blackAndWhite(strength = 0))
                neutral.gpuEffect().withProgram(
                    block = {
                        drawFrame(input, 0)
                        assertEquals(40, red())
                        assertEquals(100, channel(1))
                        assertEquals(180, channel(2))
                    }
                )
            }
        )
    }

    @Test
    fun javaLookAndFeelAlternatesPixelsFromTheTopLeftCorner() {
        render(
            block = { input ->
                val expected = IntArray(32 * 32) {
                    val row = 31 - it / 32
                    if ((row + it % 32) % 2 == 0) 24 else 120
                }
                assertArrayEquals(
                    expected,
                    UiJavaLookAndFeelFilter().applyTo(
                        input = input,
                        pattern = IntArray(expected.size) { 24 }
                    )
                )
            }
        )
    }

    @Test
    fun simpleSketchChecksTheLowerRightNeighborAndKeepsTheBorder() {
        render(
            block = { input ->
                val pattern = IntArray(32 * 32) { 64 }
                val center = 16 * 32 + 16
                pattern[center - 32 + 1] = 71
                pattern[center - 32 + 2] = 70
                val result = UiSimpleSketchFilter().applyTo(
                    input = input,
                    pattern = pattern
                )
                assertEquals(0, result[center])
                assertEquals(255, result[center + 1])
                assertEquals(255, result[center - 1])
                assertEquals(64, result.first())
                assertEquals(64, result.last())
            }
        )
    }

    @Test
    fun simpleSketchThumbnailUsesThePhotoChannelOrder() {
        val input = createBitmap(32, 32).apply { eraseColor(Color.rgb(40, 100, 180)) }
        val thumbnail = VideoFilterThumbnail(
            UiSimpleSketchFilter().transformation
        ).render(
            input = input,
            previous = null
        )
        assertEquals(Color.rgb(117, 117, 117), thumbnail[0, 0])
        assertEquals(Color.WHITE, thumbnail[16, 16])
    }

    @Test
    fun feedbackBlendsThreeCopiesOfTheSameFrameAndSkipsZeroScale() {
        render(
            block = { input ->
                val line = IntArray(32 * 32) { if (it % 32 == 16) 255 else 0 }
                val params = VideoFilterValues.feedback(
                    distance = 4f,
                    angle = 0f,
                    rotation = 0f,
                    zoom = 0f
                )
                val filter = FeedbackFilter(params)
                val result = filter.applyTo(
                    input = input,
                    pattern = line
                )
                assertEquals(0, result[12])
                assertEquals(64, result[16])
                assertEquals(63, result[20])
                assertEquals(64, result[24])
                assertEquals(63, result[28])

                val white = IntArray(line.size) { 255 }
                assertArrayEquals(
                    white,
                    FeedbackFilter(params.copy(zoom = -1f)).applyTo(
                        input = input,
                        pattern = white
                    )
                )
            }
        )
    }

    @Test
    fun colorMapMatchesThePhotoPaletteAndPreservesTheSourceAtZeroStrength() {
        render(
            block = { input ->
                val ramp = IntArray(32 * 32) { it % 256 }
                val source = createBitmap(
                    width = 32,
                    height = 32
                )
                val colors = IntArray(ramp.size) { Color.rgb(ramp[it], ramp[it], ramp[it]) }
                source.setPixels(colors, 0, 32, 0, 0, 32, 32)
                val reference = ColorMap.apply(
                    bitmap = source,
                    map = ColorMapType.VIRIDIS
                )
                val expected =
                    IntArray(ramp.size) { Color.red(reference.getPixel(it % 32, it / 32)) }
                val filter = UiViridisFilter()
                assertArrayEquals(
                    expected,
                    filter.applyTo(
                        input = input,
                        pattern = ramp
                    )
                )
                assertArrayEquals(
                    ramp,
                    ViridisFilter(VideoFilterValues.viridis(strength = 0)).applyTo(
                        input = input,
                        pattern = ramp
                    )
                )
            }
        )
    }

    @Test
    fun changingGradientUpdatesThePausedFrame() {
        render(
            block = { input ->
                val ramp = IntArray(32 * 32) { it % 256 }
                var filter = UiGradientMapFilter().transformation
                filter.gpuEffect(at = { filter }).withProgram(
                    block = {
                        for (palette in listOf(GradientPalette.Fire, GradientPalette.Ocean)) {
                            filter = GradientMapFilter(VideoFilterValues.gradientMap(palette))
                            val colors = palette.sampleColors(256)
                            val expected =
                                IntArray(ramp.size) { Color.red(colors[ramp[it]].colorInt) }
                            val result = drawPattern(
                                input = input,
                                frame = ramp,
                                timeUs = 0
                            )
                            assertArrayEquals(expected, result)
                        }
                    }
                )
            }
        )
    }

    @Test
    fun openingAndClosingRemoveSmallFeaturesAndHatFiltersKeepTheirDifferences() {
        render(
            block = { input ->
                val spot = IntArray(32 * 32).apply { this[16 * 32 + 16] = 255 }
                val hole = IntArray(spot.size) { 255 - spot[it] }
                for (circle in listOf(true, false)) {
                    val opening = OpeningFilter(
                        value = VideoFilterValues.opening(
                            justSize = 5f,
                            useCircleKernel = circle
                        )
                    )
                    val closing = ClosingFilter(
                        value = VideoFilterValues.closing(
                            justSize = 5f,
                            useCircleKernel = circle
                        )
                    )
                    val top = TopHatFilter(
                        value = VideoFilterValues.topHat(
                            justSize = 5f,
                            useCircleKernel = circle
                        )
                    )
                    val black = BlackHatFilter(
                        value = VideoFilterValues.blackHat(
                            justSize = 5f,
                            useCircleKernel = circle
                        )
                    )
                    assertArrayEquals(
                        IntArray(spot.size),
                        opening.applyTo(
                            input = input,
                            pattern = spot
                        )
                    )
                    assertArrayEquals(
                        IntArray(hole.size) { 255 },
                        closing.applyTo(
                            input = input,
                            pattern = hole
                        )
                    )
                    assertArrayEquals(
                        spot,
                        top.applyTo(
                            input = input,
                            pattern = spot
                        )
                    )
                    assertArrayEquals(
                        spot,
                        black.applyTo(
                            input = input,
                            pattern = hole
                        )
                    )
                }
            }
        )
    }

    @Test
    fun morphologicalGradientIncludesEveryPointInTheSelectedKernel() {
        render(
            block = { input ->
                val pattern = IntArray(32 * 32) { 100 }
                pattern[7 * 32 + 8] = 255
                pattern[19 * 32 + 23] = 0

                for (circle in listOf(true, false)) {
                    for (size in listOf(1, 25, 150)) {
                        fun contains(x: Int, y: Int): Boolean = if (circle) {
                            x * x + y * y <= size * size / 9
                        } else {
                            maxOf(abs(x), abs(y)) <= size / 2
                        }

                        val expected = IntArray(pattern.size) {
                            if (size == 1) return@IntArray 0
                            val x = it % 32
                            val y = it / 32
                            val high = if (contains(x - 8, y - 7)) 255 else 100
                            val low = if (contains(x - 23, y - 19)) 0 else 100
                            high - low
                        }
                        val filter = MorphologicalGradientFilter(
                            value = VideoFilterValues.morphologicalGradient(
                                justSize = size.toFloat(),
                                useCircleKernel = circle
                            )
                        )
                        assertArrayEquals(
                            expected,
                            filter.applyTo(
                                input = input,
                                pattern = pattern
                            )
                        )
                    }
                }
            }
        )
    }

    @Test
    fun linearBlurAveragesLightBeforeApplyingTheTransferFunction() {
        render(
            block = { input ->
                val step = IntArray(32 * 32) { if (it % 32 < 16) 0 else 255 }
                val filter = LinearBoxBlurFilter(
                    value = VideoFilterValues.linearBoxBlur(
                        radius = 1,
                        transferFunction = TransferFunc.GAMMA2P2
                    )
                )
                val output = filter.applyTo(
                    input = input,
                    pattern = step
                )
                assertEquals((1.0 / 3.0).pow(1.0 / 2.2) * 255, output[15].toDouble(), 1.0)
                assertEquals((2.0 / 3.0).pow(1.0 / 2.2) * 255, output[16].toDouble(), 1.0)
            }
        )
    }

    @Test
    fun customMatricesChangeChannelsAndRespectKernelPosition() {
        render(
            block = { input ->
                val line = IntArray(32 * 32) { if (it % 32 == 16) 160 else 0 }
                val matrix = ColorMatrix3x3Filter(
                    value = VideoFilterValues.colorMatrix3x3(FloatArray(9).apply { this[1] = 0.5f })
                )
                val convolution = Convolution3x3Filter(
                    value = VideoFilterValues.convolution3x3(FloatArray(9).apply { this[5] = 1f })
                )
                val dimmed = matrix.applyTo(
                    input = input,
                    pattern = line
                )
                val shifted = convolution.applyTo(
                    input = input,
                    pattern = line
                )
                assertEquals(80, dimmed[16])
                assertEquals(160, shifted[15])
                assertEquals(0, shifted[16])
            }
        )
    }
}