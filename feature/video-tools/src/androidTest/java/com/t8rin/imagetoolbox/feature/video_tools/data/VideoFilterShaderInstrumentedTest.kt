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
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.LookupFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.decodeLookup
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.gpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.AnaglyphFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.BoxBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.CinematicFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.CirclePixelationFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.CrtCurvatureFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.DeinterlaceFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.DeinterlaceFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.DenoiseFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.FalseColorFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.HopePosterFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.LUT512x512Filter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.LUT512x512FilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MotionBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.NadirZenithFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.PixelationFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.SaturationFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ThresholdFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.VibranceFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.visualEffects
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MatrixFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.copy
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiCinematicFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiColorPosterFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiDeinterlaceFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiFalseColorFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiFilmNegativeFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiHableFilmicToneMappingFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiHighPassFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiHueFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiLaplacianSimpleFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiLocalBinaryPatternFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiLuminanceGradientFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiLuminanceGradientMapFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiMotionBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiNadirZenithFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSaturationFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSketchFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSobelFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSobelSimpleFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSobelThresholdFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiUnsharpFilter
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
        render(
            block = { input ->
                for (registration in GeneratedVideoFilterCatalog.registrations) {
                    val editor = registration.create(null)
                    val original = editor.transformation
                    if (original is MatrixFilter || original is VideoFilter.CubeLut) continue
                    var filter: VideoFilter<*>? = original
                    val effect = original.gpuEffect(at = { filter })
                    val program =
                        effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                    try {
                        program.configure(32, 32)
                        program.drawFrame(input, 0)
                        program.drawFrame(input, 40_000)
                        if (original is VideoFilter.Brightness) {
                            assertEquals(168.0, red().toDouble(), 1.0)
                        }
                        if (editor.singleNumber != null) {
                            val range = requireNotNull(editor.schema.parameters)
                                .controls.single().valueRange
                            filter = editor.copy(
                                editor.withSingleNumber(range.endInclusive)
                            ).transformation
                        }
                        program.drawFrame(input, 80_000)
                        if (original is VideoFilter.Brightness) assertEquals(255, red())
                        program.flush()
                        filter = null
                        program.drawFrame(input, 0)
                        assertEquals(registration.key, 40, red())
                    } catch (error: Exception) {
                        throw AssertionError(registration.key, error)
                    } finally {
                        program.release()
                    }
                }
            }
        )
    }

    @Test
    fun lookupPresetsMatchExportAndUpdateThePausedFrame() {
        render(
            block = { input ->
                val ramp = IntArray(32 * 32) { it % 256 }
                for (registration in GeneratedVideoFilterCatalog.registrations) {
                    val editor = registration.create(null)
                    val filter = editor.transformation
                    if (filter !is LookupFilter) continue
                    val image = filter.resource.decodeLookup()
                    val output = filter.applyTo(
                        input = input,
                        pattern = ramp
                    )
                    for (value in 0..255 step 85) {
                        val index = value * 63 / 255
                        val pixel = image.getPixel(index % 8 * 64 + index, index / 8 * 64 + index)
                        assertEquals(
                            registration.key,
                            Color.red(pixel).toDouble(),
                            output[value].toDouble(),
                            2.0
                        )
                    }
                    image.recycle()
                    val neutral = if (filter is VideoFilter.LUT512x512) {
                        editor.copy(filter.value.copy(intensity = 0f))
                    } else editor.copy(editor.withSingleNumber(0f))
                    assertArrayEquals(
                        registration.key,
                        ramp,
                        neutral.applyTo(
                            input = input,
                            pattern = ramp
                        )
                    )
                }

                fun lookup(color: Int, intensity: Float = 1f): Filters {
                    val value = LUT512x512FilterCodec.Default.copy(
                        image = ImageModel("lookup.png"),
                        intensity = intensity
                    )
                    return Filters(
                        filters = listOf(LUT512x512Filter(value)),
                        luts = mapOf(
                            "lookup.png" to Filters.Lut(
                                512,
                                IntArray(512 * 512) { color })
                        )
                    )
                }

                val info = VideoInfo(width = 32, height = 32, durationMs = 1000)
                var params = lookup(Color.RED)
                val preview = params.previewEffects(
                    info = info,
                    frame = { VideoPreviewFrame(params) }
                ).single() as GlEffect
                preview.withProgram(
                    block = {
                        assertEquals(
                            255,
                            drawPattern(
                                input = input,
                                frame = ramp,
                                timeUs = 0
                            ).first()
                        )
                        params = lookup(Color.RED, intensity = 0.5f)
                        assertEquals(
                            128.0,
                            drawPattern(
                                input = input,
                                frame = ramp,
                                timeUs = 0
                            ).first().toDouble(),
                            1.0
                        )
                        params = lookup(Color.BLUE)
                        assertEquals(
                            0,
                            drawPattern(
                                input = input,
                                frame = ramp,
                                timeUs = 0
                            ).last()
                        )
                        assertEquals(255, channel(2))
                    }
                )
                val export = params.visualEffects(info).single() as GlEffect
                assertArrayEquals(
                    IntArray(ramp.size),
                    export.withProgram(
                        block = { drawPattern(input = input, frame = ramp, timeUs = 0) }
                    )
                )
            }
        )
    }

    @Test
    fun sobelDetectsEdgesEvenWhenTheRedChannelIsConstant() {
        render(
            block = { input ->
                val pixels = ByteBuffer.allocateDirect(32 * 32 * 4)
                repeat(32 * 32) { index ->
                    pixels.putInt(if (index % 32 < 16) 0x000000ff else 0x00ff00ff)
                }
                pixels.rewind()
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, input)
                GLES20.glTexSubImage2D(
                    GLES20.GL_TEXTURE_2D,
                    0,
                    0,
                    0,
                    32,
                    32,
                    GLES20.GL_RGBA,
                    GLES20.GL_UNSIGNED_BYTE,
                    pixels
                )
                val filters = listOf(
                    UiSobelFilter(),
                    UiLuminanceGradientFilter(),
                    UiSobelThresholdFilter()
                )
                for (filter in filters) {
                    val program = filter.transformation.gpuEffect()
                        .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                    try {
                        program.configure(32, 32)
                        program.drawFrame(input, 0)
                        val expected = if (filter is VideoFilter.SobelThreshold) 0 else 255
                        assertEquals(filter::class.simpleName, expected, red())
                    } finally {
                        program.release()
                    }
                }
            }
        )
    }

    @Test
    fun edgeFiltersKeepThePhotoPolarityAndGradientChannels() {
        val rising = IntArray(32 * 32) { if (it % 32 < 16) 0 else 255 }
        val falling = IntArray(rising.size) { 255 - rising[it] }
        render(block = { input ->
            val sobel = UiSobelSimpleFilter().applyTo(input, rising)
            assertEquals(255, sobel[15])
            assertEquals(255, sobel[16])
            assertEquals(0, UiSobelSimpleFilter().applyTo(input, falling)[16])
            val laplacian = UiLaplacianSimpleFilter().applyTo(input, rising)
            assertEquals(0, laplacian[15])
            assertEquals(255, laplacian[16])
            assertEquals(0, laplacian[17])
            val binaryPattern = UiLocalBinaryPatternFilter().applyTo(input, rising)
            assertEquals(0, binaryPattern[14])
            assertEquals(131, binaryPattern[15])
            assertEquals(0, binaryPattern[16])
            assertEquals(56, UiLocalBinaryPatternFilter().applyTo(input, falling)[16])
            for ([pattern, green] in listOf(rising to 0, falling to 255)) {
                UiLuminanceGradientMapFilter().applyTo(input, pattern)
                assertEquals(127.5, red().toDouble(), 0.5)
                assertEquals(green, channel(1))
                assertEquals(255, channel(2))
            }
        })
    }

    @Test
    fun panoramaPolesKeepTheirSidesWhenConvertingInBothDirections() {
        val poles = IntArray(32 * 32) { if (it / 32 < 16) 180 else 70 }
        val filter = UiNadirZenithFilter()
        render(block = { input ->
            val panels = filter.applyTo(
                input = input,
                pattern = poles
            )
            assertEquals(180, panels[16 * 32 + 8])
            assertEquals(70, panels[16 * 32 + 24])
            val panorama = NadirZenithFilter(VideoFilterValues.nadirZenith(mode = 1)).applyTo(
                input = input,
                pattern = panels
            )
            assertEquals(180, panorama[16])
            assertEquals(70, panorama[31 * 32 + 16])
            assertEquals(0, panorama[16 * 32 + 16])
        })
    }

    @Test
    fun falseColorReplacesBothColorsOnThePausedFrame() {
        render(
            block = { input ->
                var filter = UiFalseColorFilter().transformation
                val program = filter.gpuEffect(at = { filter })
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    fun checkColor(level: Int, expected: Int) {
                        uploadPattern(
                            input = input,
                            frame = IntArray(32 * 32) { level }
                        )
                        program.drawFrame(input, 0)
                        assertEquals(Color.red(expected), red())
                        assertEquals(Color.green(expected), channel(1))
                        assertEquals(Color.blue(expected), channel(2))
                    }
                    checkColor(
                        level = 0,
                        expected = Color.YELLOW
                    )
                    checkColor(
                        level = 255,
                        expected = Color.MAGENTA
                    )
                    filter = FalseColorFilter(
                        value = VideoFilterValues.falseColor(
                            darkColor = ColorModel(Color.BLUE),
                            lightColor = ColorModel(Color.GREEN)
                        )
                    )
                    checkColor(
                        level = 0,
                        expected = Color.BLUE
                    )
                    checkColor(
                        level = 255,
                        expected = Color.GREEN
                    )
                } finally {
                    program.release()
                }
            }
        )
    }

    @Test
    fun sketchPreservesTheInkInsideAStrokeAndRemovesThePaperColor() {
        render(
            block = { input ->
                val paper = IntArray(32 * 32) { if (it % 32 in 15..17) 20 else 220 }
                val result = UiSketchFilter().applyTo(
                    input = input,
                    pattern = paper
                )
                assertEquals(55, result[16])
                assertEquals(255, result[14])
                assertEquals(255, result[18])
            }
        )
    }

    @Test
    fun pixelationSamplesCellCentersAndAnaglyphWrapsAtTheFrameEdges() {
        val ramp = IntArray(32 * 32) { it % 32 * 7 }
        render(
            block = { input ->
                val cells = PixelationFilter(VideoFilterValues.pixelation(size = 12f)).applyTo(
                    input = input,
                    pattern = ramp
                )
                assertEquals(ramp[4], cells[0])
                assertEquals(ramp[4], cells[5])
                assertEquals(ramp[12], cells[6])
                assertEquals(ramp[28], cells[29])
                assertEquals(ramp[31], cells[31])

                val shifted = AnaglyphFilter(VideoFilterValues.anaglyph(amount = 2f)).applyTo(
                    input = input,
                    pattern = ramp
                )
                assertEquals(ramp[2], shifted[0])
                assertEquals(ramp[1], shifted[31])
                assertEquals(ramp[14], channel(1))
            }
        )
    }

    @Test
    fun hopePosterKeepsThePaletteAndAlternatesRowsInTheHighlights() {
        val ramp = IntArray(32 * 32) { it % 32 * 8 }
        render(block = { input ->
            val filter = HopePosterFilter(
                value = VideoFilterValues.hopePoster(gamma = 0, smoothness = 0)
            )
            val poster = filter.applyTo(
                input = input,
                pattern = ramp
            )
            assertEquals(0, poster[4])
            assertEquals(209, poster[12])
            assertEquals(90, poster[20])
            assertEquals(90, poster[25])
            assertEquals(253, poster[32 + 25])
            assertEquals(253, poster[30])
            val brighter = HopePosterFilter(filter.value.copy(gamma = 1)).applyTo(
                input = input,
                pattern = ramp
            )
            assertEquals(253, brighter[12])
        })
    }

    @Test
    fun crtSeparatesChannelsHorizontallyAndKeepsTheCurvedEdges() {
        val ramp = IntArray(32 * 32) { it % 32 * 7 }
        render(block = { input ->
            val separated = CrtCurvatureFilter(
                value = VideoFilterValues.crtCurvature(
                    curvature = 0f,
                    vignette = 0f,
                    chroma = 0.125f
                )
            ).applyTo(
                input = input,
                pattern = ramp
            )
            assertEquals(ramp[0], separated[2])
            assertEquals(ramp[12], red())
            assertEquals(ramp[16], channel(1))
            assertEquals(ramp[20], channel(2))

            val curved = CrtCurvatureFilter(
                value = VideoFilterValues.crtCurvature(
                    curvature = 1f,
                    vignette = 0.5f,
                    chroma = 0f
                )
            ).applyTo(
                input = input,
                pattern = ramp
            )
            assertEquals(137, curved[31 * 32 + 27])
            assertEquals(ramp[16], curved[15 * 32 + 16])
        })
    }

    @Test
    fun circlePixelationResizesCellsOnThePausedFrameAndMatchesExport() {
        val info = VideoInfo(
            width = 32,
            height = 32,
            durationMs = 1000
        )
        fun cells(layers: Float) = Filters(
            listOf(
                CirclePixelationFilter(
                    value = VideoFilterValues.circlePixelation(layers = layers)
                )
            )
        )

        var params = cells(90f)
        val preview = params.previewEffects(
            info = info,
            frame = { VideoPreviewFrame(params) }
        ).single() as GlEffect
        render(
            block = { input ->
                val ramp = IntArray(32 * 32) { it % 32 * 7 }
                preview.withProgram(
                    block = {
                        fun checkCells(left: Int, right: Int): IntArray {
                            val result = drawPattern(
                                input = input,
                                frame = ramp,
                                timeUs = 0
                            )
                            assertEquals(ramp[left], result[2 * 32 + 2])
                            assertEquals(ramp[right], result[2 * 32 + 5])
                            val export = params.visualEffects(info).single() as GlEffect
                            assertArrayEquals(
                                result,
                                export.withProgram(
                                    block = {
                                        drawPattern(
                                            input = input,
                                            frame = ramp,
                                            timeUs = 0
                                        )
                                    }
                                )
                            )
                            return result
                        }

                        checkCells(
                            left = 2,
                            right = 6
                        )
                        params = cells(180f)
                        val enlarged = checkCells(
                            left = 4,
                            right = 4
                        )
                        assertEquals(ramp[8], enlarged[7 * 32 + 7])
                        assertEquals(ramp[8], enlarged[8 * 32 + 8])
                    }
                )
            }
        )
    }

    @Test
    fun twoPassEnhancementsCombineTheBlurWithTheOriginalFrame() {
        val gray = IntArray(32 * 32) { 40 }
        render(
            block = { input ->
                for ([filter, expected] in listOf(
                    UiGlowFilter() to 120,
                    UiHighPassFilter() to 128,
                    UiUnsharpFilter() to 40
                )) {
                    val result = filter.applyTo(
                        input = input,
                        pattern = gray
                    )
                    assertEquals(
                        filter::class.simpleName,
                        expected.toDouble(),
                        result[16].toDouble(),
                        1.0
                    )
                }
            }
        )
    }

    @Test
    fun colorControlsUseThePhotoFilterUnits() {
        render(
            block = { input ->
                fun check(filter: VideoFilter<*>, red: Int, green: Int, blue: Int) {
                    filter.gpuEffect().withProgram(
                        block = {
                            drawFrame(input, 0)
                            listOf(red, green, blue).forEachIndexed { index, expected ->
                                assertEquals(
                                    filter::class.simpleName,
                                    expected.toDouble(),
                                    channel(index).toDouble(),
                                    2.0
                                )
                            }
                        }
                    )
                }

                fun saturation(strength: Float, toneMap: Boolean) = SaturationFilter(
                    value = VideoFilterValues.saturation(
                        strength = strength,
                        enableTonemapping = toneMap
                    )
                )
                check(
                    filter = saturation(
                        strength = 0f,
                        toneMap = false
                    ),
                    red = 101,
                    green = 101,
                    blue = 101
                )
                check(
                    filter = saturation(
                        strength = 0f,
                        toneMap = true
                    ),
                    red = 72,
                    green = 72,
                    blue = 72
                )
                check(
                    filter = saturation(
                        strength = 1f,
                        toneMap = false
                    ),
                    red = 40,
                    green = 100,
                    blue = 180
                )
                check(
                    filter = saturation(
                        strength = 1f,
                        toneMap = true
                    ),
                    red = 0,
                    green = 70,
                    blue = 153
                )
                check(
                    filter = saturation(
                        strength = 2f,
                        toneMap = false
                    ),
                    red = 0,
                    green = 77,
                    blue = 255
                )
                check(
                    filter = UiSaturationFilter().transformation,
                    red = 0,
                    green = 46,
                    blue = 205
                )
                check(
                    filter = VibranceFilter(VideoFilterValues.vibrance(vibrance = 0.5f)),
                    red = 77,
                    green = 137,
                    blue = 217
                )
                check(
                    filter = UiHueFilter().transformation,
                    red = 141,
                    green = 48,
                    blue = 182
                )
                check(
                    filter = UiCinematicFilter().transformation,
                    red = 28,
                    green = 116,
                    blue = 201
                )
                check(
                    filter = UiFilmNegativeFilter().transformation,
                    red = 255,
                    green = 197,
                    blue = 0
                )
                check(
                    filter = UiColorPosterFilter().transformation,
                    red = 40,
                    green = 133,
                    blue = 119
                )
                check(
                    filter = UiHableFilmicToneMappingFilter().transformation,
                    red = 18,
                    green = 52,
                    blue = 95
                )
                check(
                    filter = CinematicFilter(VideoFilterValues.cinematic(exposure = 0f)),
                    red = 0,
                    green = 0,
                    blue = 0
                )
            }
        )
    }

    @Test
    fun thresholdKeepsTheSelectedLevelBlack() {
        val ramp = IntArray(32 * 32) { it % 256 }
        render(
            block = { input ->
                for (level in listOf(0, 128, 255)) {
                    val output = ThresholdFilter(
                        value = VideoFilterValues.threshold(threshold = level.toFloat())
                    ).applyTo(
                        input = input,
                        pattern = ramp
                    )
                    assertArrayEquals(
                        IntArray(ramp.size) { if (ramp[it] > level) 255 else 0 },
                        output
                    )
                }
            }
        )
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
        render(
            block = { input ->
                var filter = DenoiseFilter(
                    value = VideoFilterValues.denoise(strength = 0.55f, radius = 2)
                )
                val program = filter.gpuEffect(at = { filter })
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    for (radius in listOf(1, 2, 5)) {
                        filter = DenoiseFilter(filter.value.copy(radius = radius))
                        val filtered = program.drawPattern(
                            input = input,
                            frame = noisy,
                            timeUs = 0
                        )
                        assertTrue("Radius $radius", error(filtered) * 4 < error(noisy))
                        assertTrue(filtered.indices.all { abs(filtered[it] - clean[it]) <= 22 })
                        val fineLine = IntArray(clean.size) { if (it % 32 == 16) 80 else 48 }
                        val result = program.drawPattern(
                            input = input,
                            frame = fineLine,
                            timeUs = 0
                        )
                        assertTrue("Radius $radius", result[16] - result[15] >= 28)
                    }
                    filter = DenoiseFilter(filter.value.copy(strength = 0f))
                    assertTrue(
                        noisy.contentEquals(
                            program.drawPattern(
                                input = input,
                                frame = noisy,
                                timeUs = 0
                            )
                        )
                    )
                } finally {
                    program.release()
                }
            }
        )
    }

    @Test
    fun denoiseKeepsLowContrastDiagonalLines() {
        render(block = { input ->
            for (rising in listOf(true, false)) {
                val line = IntArray(32 * 32) { index ->
                    val x = index % 32
                    val y = index / 32
                    val column = if (rising) 31 - y else y
                    if (x == column) 100 else 72
                }
                for (radius in listOf(1, 2, 5)) {
                    val filter = DenoiseFilter(
                        value = VideoFilterValues.denoise(strength = 0.45f, radius = radius)
                    )
                    val result = filter.applyTo(
                        input = input,
                        pattern = line
                    )
                    for (i in line.indices) {
                        assertTrue("Radius $radius, pixel $i", abs(result[i] - line[i]) <= 3)
                    }
                }
            }
        })
    }

    @Test
    fun strongDenoiseReducesNoiseOnAlternatingPixelRows() {
        val clean = IntArray(32 * 32) { if (it / 32 % 2 == 0) 80 else 164 }
        val random = Random(71)
        val noisy = IntArray(clean.size) { clean[it] + random.nextInt(-22, 23) }
        fun error(frame: IntArray) = frame.indices.sumOf { abs(frame[it] - clean[it]) }
        render(block = { input ->
            val filtered = DenoiseFilter(
                value = VideoFilterValues.denoise(strength = 1f, radius = 5)
            ).applyTo(
                input = input,
                pattern = noisy
            )
            assertTrue(error(filtered) < error(noisy))
        })
    }

    @Test
    fun motionBlurHasNoGapsAlongEitherAxis() {
        render(
            block = { input ->
                var filter = UiMotionBlurFilter().transformation
                val program = filter.gpuEffect(at = { filter })
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    for (angle in listOf(0, 90)) {
                        fun coordinate(i: Int) = if (angle == 0) i % 32 else i / 32
                        val line = IntArray(32 * 32) { if (coordinate(it) == 16) 255 else 0 }
                        for (radius in listOf(0, 1, 10, 15, 50, 100)) {
                            filter = MotionBlurFilter(
                                value = VideoFilterValues.motionBlur(
                                    kernelSize = 2 * radius + 1,
                                    angle = angle.toFloat(),
                                    edgeMode = BlurEdgeMode.Clamp
                                )
                            )
                            val blurred = program.drawPattern(
                                input = input,
                                frame = line,
                                timeUs = 0
                            )
                            val intensity = 255.0 / (2 * radius + 1)
                            for (i in blurred.indices) {
                                val expected =
                                    if (abs(coordinate(i) - 16) <= radius) intensity else 0.0
                                assertEquals(
                                    "Angle $angle, radius $radius",
                                    expected,
                                    blurred[i].toDouble(),
                                    1.0
                                )
                            }
                        }
                    }
                } finally {
                    program.release()
                }
            }
        )
    }

    @Test
    fun boxBlurIsCenteredInBothPreviewAndExport() {
        val info = VideoInfo(
            width = 32,
            height = 32,
            durationMs = 1000
        )
        val params = Filters(
            listOf(
                BoxBlurFilter(VideoFilterValues.boxBlur(kernelSize = 2f))
            )
        )
        val preview = params.previewEffects(
            info = info,
            frame = { VideoPreviewFrame(params) }
        ).single()
        val export = params.visualEffects(info).single()
        render(
            block = { input ->
                val pixels = IntArray(32 * 32) { if (it % 32 == 16) 255 else 0 }
                uploadPattern(
                    input = input,
                    frame = pixels
                )
                for (effect in listOf(preview, export)) {
                    val program = (effect as GlEffect).toGlShaderProgram(videoTestContext, false)
                    try {
                        lateinit var output: GlTextureInfo
                        program.setOutputListener(object : GlShaderProgram.OutputListener {
                            override fun onOutputFrameAvailable(
                                texture: GlTextureInfo,
                                presentationTimeUs: Long
                            ) {
                                output = texture
                            }
                        })
                        program.queueInputFrame(
                            DefaultGlObjectsProvider(),
                            GlTextureInfo(input, -1, -1, 32, 32),
                            0
                        )
                        GlUtil.focusFramebufferUsingCurrentContext(output.fboId, 32, 32)
                        val row = ByteBuffer.allocateDirect(32 * 4)
                        GLES20.glReadPixels(
                            0,
                            16,
                            32,
                            1,
                            GLES20.GL_RGBA,
                            GLES20.GL_UNSIGNED_BYTE,
                            row
                        )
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
        )
    }

    @Test
    fun deinterlaceRebuildsFastPansOnTheFirstFrameAfterSeek() {
        render(
            block = { input ->
                var filter = DeinterlaceFilter(DeinterlaceFilterCodec.Default)
                val program = filter.gpuEffect(at = { filter })
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    fun value(i: Int, field: Int) = if (i % 32 - 12 * field in 2..17) 220 else 32
                    val frame = IntArray(32 * 32) { value(it, (31 - it / 32) % 2) }
                    for (field in 0..1) {
                        program.flush()
                        filter = DeinterlaceFilter(filter.value.copy(field = field))
                        val output = program.drawPattern(
                            input = input,
                            frame = frame,
                            timeUs = 200_000
                        )
                        assertArrayEquals(IntArray(frame.size) { value(it, field) }, output)
                    }
                } finally {
                    program.release()
                }
            }
        )
    }

    @Test
    fun deinterlaceRebuildsMovingFieldsAndPreservesStaticSinglePixelStripes() {
        render(
            block = { input ->
                var filter = DeinterlaceFilter(DeinterlaceFilterCodec.Default)
                val program = filter.gpuEffect(at = { filter })
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    for (field in 0..1) {
                        program.flush()
                        filter = DeinterlaceFilter(filter.value.copy(field = field))
                        repeat(5) { frame ->
                            fun pattern(i: Int, parity: Int): Int {
                                val x = i % 32
                                if (x < 8) return if (i / 32 % 2 == 0) 32 else 220
                                val start = 11 + frame * 2 + parity * 2
                                return if (x in start until start + 8) 220 else 32
                            }

                            val interlaced = IntArray(32 * 32) {
                                pattern(
                                    i = it,
                                    parity = (31 - it / 32) % 2
                                )
                            }
                            val output = program.drawPattern(
                                input = input,
                                frame = interlaced,
                                timeUs = frame * 40_000L
                            )
                            for (i in output.indices) {
                                assertEquals(
                                    "Field $field, frame $frame, pixel $i",
                                    pattern(
                                        i = i,
                                        parity = field
                                    ),
                                    output[i]
                                )
                            }
                        }
                    }
                } finally {
                    program.release()
                }
            }
        )
    }

    @Test
    fun deinterlaceFollowsRepeatingEdgesWhenIndividualPixelsDoNotChange() {
        render(
            block = { input ->
                val filter = UiDeinterlaceFilter().transformation
                val program = filter.gpuEffect()
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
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
                                bars(
                                    x = it % 32,
                                    field = frame * 2 + (31 - it / 32) % 2
                                )
                            }
                            val output = program.drawPattern(
                                input = input,
                                frame = inputFrame,
                                timeUs = frame * 40_000L
                            )
                            if (frame == 1) {
                                for (x in 8 until 24) {
                                    assertEquals(
                                        "Width $width, column $x",
                                        bars(
                                            x = x,
                                            field = 2
                                        ),
                                        output[x]
                                    )
                                }
                            }
                        }
                    }
                } finally {
                    program.release()
                }
            }
        )
    }
}