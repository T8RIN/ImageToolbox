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
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.TimestampWrapper
import com.awxkee.aire.ColorMatrices
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.alpha
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.NegativeFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.needsHistory
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.readCubeLut
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.visualEffects
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.MatrixFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.isAnimatedFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.params.CubeLutParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiBilateralBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiBoxBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiBrightnessFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiCubeLutFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiDilationFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiErodeFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGaussianBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGrayscaleFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiHighPassFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiNegativeFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSepiaFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSketchFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiTiltShiftFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiToneCurvesFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiUnsharpFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiWarmFilter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.Reader
import java.util.concurrent.CountDownLatch

class VideoEffectsInstrumentedTest {

    private val info = VideoInfo(
        width = 320,
        height = 240,
        durationMs = 2_000,
        fps = 10f
    )

    private fun filters(vararg filters: VideoFilter<*>) = VideoParams.Filters(filters.toList())

    @Test
    fun neutralAdjustmentsAndZeroStrengthSkipRendering() {
        assertTrue(VideoParams.Adjust().visualEffects(info).isEmpty())
        assertTrue(
            filters(NegativeFilter(VideoFilterValues.negative(strength = 0f)))
                .visualEffects(info).isEmpty()
        )
        assertTrue(filters(UiCubeLutFilter()).visualEffects(info).isEmpty())
        assertTrue(VideoParams.Fade(VideoFade()).visualEffects(info).isEmpty())
    }

    @Test
    fun switchingFiltersAtPartialStrengthMatchesExportWithoutRebuildingThePreview() {
        var params = filters(UiSepiaFilter())
        val key = params.compositionKey
        val preview = params.previewEffects(
            info = info,
            frame = {
                VideoPreviewFrame(params)
            }
        ).single() as RgbMatrix

        for (registration in GeneratedVideoFilterCatalog.registrations) {
            val filter = registration.create(null)
            if (filter.transformation !is MatrixFilter) continue
            params = filters(filter.copy(filter.withSingleNumber(0.65f)))
            assertEquals(key, params.compositionKey)
            val export = params.visualEffects(info).single() as RgbMatrix
            assertArrayEquals(export.getMatrix(0, false), preview.getMatrix(0, false), 0.0001f)
        }
    }

    @Test
    fun theEntireChainSharesTheRangeAndDisabledFiltersPassThrough() {
        val negative = UiNegativeFilter()
        val warm = UiWarmFilter()
        val hidden = UiGrayscaleFilter().apply { isVisible = false }
        var params = filters(negative, hidden, warm).copy(
            range = VideoRange(
                startMs = 100,
                endMs = 600
            )
        )
        val export = params.visualEffects(info).map { it as TimestampWrapper }
        assertEquals(2, export.size)
        export.forEach {
            assertEquals(100_000L, it.startTimeUs)
            assertEquals(599_999L, it.endTimeUs)
        }
        var paused: Long? = null
        val preview = params.previewEffects(
            info = info,
            frame = {
                VideoPreviewFrame(
                    params = params,
                    pausedPositionMs = paused
                )
            }
        ).map { it as RgbMatrix }
        fun check(timeUs: Long, active: Boolean) {
            assertEquals(if (active) -1f else 1f, preview[0].getMatrix(timeUs, false)[0], 0f)
            assertEquals(1f, preview[1].getMatrix(timeUs, false)[0], 0f)
            assertEquals(if (active) ColorMatrices.WARM[0] else 1f, preview[2].getMatrix(timeUs, false)[0], 0f)
        }
        check(
            timeUs = 99_999,
            active = false
        )
        check(
            timeUs = 100_000,
            active = true
        )
        check(
            timeUs = 599_999,
            active = true
        )
        check(
            timeUs = 600_000,
            active = false
        )
        paused = 600
        check(
            timeUs = 500_000,
            active = false
        )
        params = params.copy(range = null)
        check(
            timeUs = 500_000,
            active = true
        )
        params = params.copy(
            range = VideoRange(
                startMs = 601,
                endMs = 900
            )
        )
        check(
            timeUs = 500_000,
            active = false
        )
        params = params.copy(
            range = VideoRange(
                startMs = 600,
                endMs = 900
            )
        )
        check(
            timeUs = 500_000,
            active = true
        )
    }

    @Test
    fun batchesDoNotCrossHistoryAnimationOrDedicatedEffects() {
        val simple = List(4) { UiBrightnessFilter() }
        assertEquals(3, VideoParams.Filters(simple.take(3)).visualEffects(info).size)
        val lut = VideoParams.Filters.Lut(size = 2, colors = IntArray(8))
        val boundaries = listOf(
            UiNegativeFilter(),
            UiToneCurvesFilter(),
            UiCubeLutFilter(CubeLutParams(FileModel("test"), intensity = 1f)),
            UiChromaKeyFilter(),
            UiGlowFilter(),
            UiHighPassFilter(),
            UiUnsharpFilter(),
            UiSketchFilter(),
            UiGaussianBlurFilter(),
            UiBilateralBlurFilter(),
            UiTiltShiftFilter(),
            UiDilationFilter(),
            UiErodeFilter(),
            UiBoxBlurFilter()
        ) + GeneratedVideoFilterCatalog.registrations.map { it.create(null) }
            .filter { it.isAnimatedFilter || it.transformation.needsHistory }
        for (boundary in boundaries) {
            val params = VideoParams.Filters(
                filters = simple + boundary + simple,
                luts = mapOf("test" to lut)
            )
            assertEquals(boundary.serializationKey, 3, params.visualEffects(info).size)
            assertEquals(
                boundary.serializationKey,
                3,
                params.previewEffects(
                    info = info,
                    frame = { VideoPreviewFrame(params) }
                ).size
            )
        }
    }

    @Test
    fun previewPicksUpRgbChangesOnTheSameFrame() {
        var params = VideoParams.Adjust()
        val key = params.compositionKey
        val effect = params.previewEffects(
            info = info,
            frame = { VideoPreviewFrame(params) }
        ).last() as RgbMatrix
        assertEquals(1f, effect.getMatrix(500_000, false)[0], 0f)

        params = params.copy(
            red = 25,
            green = -50,
            blue = 100
        )
        assertEquals(key, params.compositionKey)
        val matrix = effect.getMatrix(500_000, false)
        assertEquals(1.25f, matrix[0], 0f)
        assertEquals(0.5f, matrix[5], 0f)
        assertEquals(2f, matrix[10], 0f)
    }

    @Test
    fun blurEndsBeforeTheFirstUnselectedFrame() {
        val params = filters(UiGaussianBlurFilter()).copy(
            range = VideoRange(
                startMs = 200,
                endMs = 800
            )
        )
        val blur = params.visualEffects(info).single() as TimestampWrapper
        assertEquals(200_000L, blur.startTimeUs)
        assertEquals(799_999L, blur.endTimeUs)
    }

    @Test
    fun fadeFitsShortClipsAndKeepsTheMiddleVisible() {
        val fade = VideoFade(
            inMs = 500,
            outMs = 500
        )
        assertEquals(
            0f,
            fade.alpha(
                timeUs = 0,
                durationMs = 200
            ),
            0f
        )
        assertEquals(
            1f,
            fade.alpha(
                timeUs = 100_000,
                durationMs = 200
            ),
            0f
        )
        assertEquals(
            0f,
            fade.alpha(
                timeUs = 200_000,
                durationMs = 200
            ),
            0f
        )
        assertEquals(
            1f,
            fade.alpha(
                timeUs = 0,
                durationMs = 0
            ),
            0f
        )
        val effect = VideoParams.Fade(
            fade = fade,
            color = Color.BLUE
        ).visualEffects(info).single() as RgbMatrix
        assertEquals(1f, effect.getMatrix(0, false)[14], 0f)
        assertEquals(1f, effect.getMatrix(1_000_000, false)[0], 0f)
        assertEquals(0f, effect.getMatrix(1_900_000, false)[0], 0f)
    }

    @Test
    fun previewFadeUpdatesTimingAndColorOnTheSameFrame() {
        var params = VideoParams.Fade(
            fade = VideoFade(),
            color = Color.RED
        )
        val key = params.compositionKey
        val effect = params.previewEffects(
            info = info,
            frame = { VideoPreviewFrame(params) }
        ).single() as RgbMatrix
        assertEquals(1f, effect.getMatrix(1_650_000, false)[0], 0f)

        params = params.copy(
            fade = VideoFade(outMs = 500),
            color = Color.BLUE
        )
        assertEquals(key, params.compositionKey)
        val matrix = effect.getMatrix(1_650_000, false)
        assertEquals(0.5f, matrix[0], 0f)
        assertEquals(0f, matrix[12], 0f)
        assertEquals(0.5f, matrix[14], 0f)
    }

    @Test
    fun cubeUsesRedFastestInputAndBlueFastestTexture() = runBlocking {
        val cube = """
            # Identity LUT
            LUT_3D_SIZE 2
            0 0 0
            1 0 0
            0 1 0
            1 1 0
            0 0 1
            1 0 1
            0 1 1
            1 1 1
        """.trimIndent()
        val identity = cube.reader().readCubeLut()
        assertEquals(Color.BLUE, identity.colors[1])
        assertEquals(Color.GREEN, identity.colors[2])
        assertEquals(Color.RED, identity.colors[4])

        val scaled = "DOMAIN_MAX 2 1 1\n$cube".reader().readCubeLut()
        assertEquals(128, Color.red(scaled.colors[4]))

        val limited = "LUT_3D_INPUT_RANGE 0 2\n$cube".reader().readCubeLut()
        assertEquals(Color.rgb(128, 128, 128), limited.colors.last())

        val comment = "#".repeat(DEFAULT_BUFFER_SIZE - 8)
        val split = "$comment\r\n$cube".reader().readCubeLut()
        assertArrayEquals(identity.colors, split.colors)
    }

    @Test
    fun cancellingLutImportInterruptsTheReader() = runBlocking {
        val reading = CompletableDeferred<Unit>()
        val source = object : Reader() {
            override fun read(buffer: CharArray, offset: Int, length: Int): Int {
                reading.complete(Unit)
                CountDownLatch(1).await()
                return -1
            }

            override fun close() = Unit
        }
        val loading = launch { source.use { it.readCubeLut() } }
        reading.await()
        loading.cancelAndJoin()
        assertTrue(loading.isCancelled)
    }

    @Test
    fun cubeRejectsInvalidDimensionsAndMissingOrExtraSamples() {
        listOf(
            "#".repeat(DEFAULT_BUFFER_SIZE),
            "LUT_3D_INPUT_RANGE 1 1\nLUT_3D_SIZE 2\n" + "0 0 0\n".repeat(8),
            "LUT_3D_SIZE 1",
            "LUT_3D_SIZE 2147483647",
            "LUT_3D_SIZE 2\n" + "0 0 0\n".repeat(7),
            "LUT_3D_SIZE 2\n" + "0 0 0\n".repeat(9),
            "LUT_3D_SIZE 2\n" + "NaN 0 0\n".repeat(8)
        ).forEach { cube ->
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { cube.reader().readCubeLut() }
            }
        }
    }
}