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
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.GlEffect
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.filters.domain.model.params.BilaterialBlurParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.DilationParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.ErodeParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.GaussianBlurParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.MotionBlurParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.RadialTiltShiftParams
import com.t8rin.imagetoolbox.core.filters.domain.model.params.ZoomBlurParams
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffects
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoBlurInstrumentedTest {

    private val info = VideoInfo(
        width = 32,
        height = 32,
        durationMs = 1000
    )

    @Test
    fun previewBlurSurvivesSeekingBackAndChangingTheRange() {
        val line = IntArray(32 * 32) { if (it % 32 == 16) 255 else 0 }
        fun blur(radius: Float, sigma: Float) = VideoFilter(
            type = Type.GaussianBlur,
            parameters = GaussianBlurParams(
                radius = radius,
                sigma = sigma,
                edgeMode = BlurEdgeMode.Clamp
            )
        )

        var params = Filters(
            layers = listOf(
                blur(
                    radius = 4f,
                    sigma = 2f
                )
            ),
            range = VideoRange(
                startMs = 200,
                endMs = 800
            )
        )
        var paused: Long? = null
        val preview = params.previewEffects(
            info = info,
            frame = {
                VideoPreviewFrame(
                    params = params,
                    pausedPositionMs = paused
                )
            }
        ).single()
        render(
            block = { input ->
                (preview as GlEffect).withProgram(
                    block = {
                        assertArrayEquals(
                            line,
                            drawPattern(
                                input = input,
                                frame = line,
                                timeUs = 199_999
                            )
                        )
                        val inside = drawPattern(
                            input = input,
                            frame = line,
                            timeUs = 799_999
                        )
                        assertTrue(inside[16] in 50..54)
                        assertEquals(0, inside[21])
                        assertArrayEquals(
                            line,
                            drawPattern(
                                input = input,
                                frame = line,
                                timeUs = 800_000
                            )
                        )
                        assertArrayEquals(
                            inside,
                            drawPattern(
                                input = input,
                                frame = line,
                                timeUs = 200_000
                            )
                        )
                        paused = 799
                        assertArrayEquals(
                            inside,
                            drawPattern(
                                input = input,
                                frame = line,
                                timeUs = 815_000
                            )
                        )
                        paused = 801
                        assertArrayEquals(
                            line,
                            drawPattern(
                                input = input,
                                frame = line,
                                timeUs = 780_000
                            )
                        )

                        paused = null
                        params = Filters(
                            layers = listOf(
                                blur(
                                    radius = 12f,
                                    sigma = 5f
                                )
                            ),
                            range = VideoRange(
                                startMs = 400,
                                endMs = 900
                            )
                        )
                        assertArrayEquals(
                            line,
                            drawPattern(
                                input = input,
                                frame = line,
                                timeUs = 200_000
                            )
                        )
                        val wider = drawPattern(
                            input = input,
                            frame = line,
                            timeUs = 800_000
                        )
                        assertTrue(wider[16] < inside[16])
                        assertTrue(wider[23] > 0)
                    }
                )
            }
        )
    }

    @Test
    fun motionBlurUsesTheSelectedBorder() {
        val pattern = IntArray(32 * 32) {
            when (it % 32) {
                0 -> 225
                2 -> 50
                30 -> 75
                else -> 0
            }
        }
        render(
            block = { input ->
                for (mode in BlurEdgeMode.entries) {
                    val expected = when (mode) {
                        BlurEdgeMode.Clamp -> 145.0
                        BlurEdgeMode.Wrap -> 70.0
                        BlurEdgeMode.Reflect -> 100.0
                        BlurEdgeMode.Reflect101 -> 65.0
                    }
                    val layer = VideoFilter(
                        type = Type.MotionBlur,
                        parameters = MotionBlurParams(
                            kernelSize = 5,
                            angle = 0f,
                            edgeMode = mode
                        )
                    )
                    val output = layer.applyTo(
                        input = input,
                        pattern = pattern
                    )
                    assertEquals(mode.name, expected, output[0].toDouble(), 1.0)
                }
            }
        )
    }

    @Test
    fun bilateralBlurRespectsBothColorAndSpatialDistance() {
        val line = IntArray(32 * 32) { if (it % 32 == 16) 128 else 96 }
        render(
            block = { input ->
                fun center(spatial: Float, range: Float) = VideoFilter(
                    type = Type.BilateralBlur,
                    parameters = BilaterialBlurParams(
                        radius = 4,
                        spatialSigma = spatial,
                        rangeSigma = range,
                        edgeMode = BlurEdgeMode.Clamp
                    )
                ).applyTo(
                    input = input,
                    pattern = line
                )[16]

                assertEquals(
                    128,
                    center(
                        spatial = 10f,
                        range = 1f
                    )
                )
                val narrow = center(
                    spatial = 1f,
                    range = 100f
                )
                val wide = center(
                    spatial = 10f,
                    range = 100f
                )
                assertTrue(narrow in 97..127)
                assertTrue(wide in 97 until narrow)
            }
        )
    }

    @Test
    fun tiltShiftAndZoomKeepTheSelectedPointSharp() = runBlocking(Dispatchers.IO) {
        val center = 8.5f / 32f
        val dots = IntArray(32 * 32).apply {
            this[23 * 32 + 8] = 255
            this[23 * 32 + 24] = 255
        }
        val tilt = VideoFilter(
            type = Type.TiltShift,
            parameters = RadialTiltShiftParams(
                blurRadius = 6f,
                sigma = 3f,
                anchorX = center,
                anchorY = center,
                holeRadius = 0.2f
            )
        )
        val zoom = VideoFilter(
            type = Type.ZoomBlur,
            parameters = ZoomBlurParams(
                blurSize = 10f,
                blurCenterX = center,
                blurCenterY = center
            )
        )
        val bitmap = createBitmap(32, 32).apply {
            eraseColor(Color.BLACK)
            this[8, 8] = Color.WHITE
            this[24, 8] = Color.WHITE
        }
        for (layer in listOf(tilt, zoom)) {
            val thumbnail = VideoFilterThumbnail(layer).transform(
                bitmap,
                IntegerSize(
                    width = 32,
                    height = 32
                )
            )
            render(
                block = { input ->
                    val output = layer.applyTo(
                        input = input,
                        pattern = dots
                    )
                    assertTrue(layer.type.name, output[23 * 32 + 8] >= 254)
                    assertTrue(layer.type.name, output[23 * 32 + 24] in 1..127)
                    for (i in output.indices) {
                        val value = Color.red(thumbnail[i % 32, 31 - i / 32])
                        assertEquals(layer.type.name, output[i].toDouble(), value.toDouble(), 2.0)
                    }
                }
            )
        }
    }

    @Test
    fun dilationAndErosionChangeKernelOnTheSameFrame() {
        render(
            block = { input ->
                for (type in listOf(Type.Dilation, Type.Erode)) {
                    val dot = if (type == Type.Dilation) 255 else 0
                    val pattern = IntArray(32 * 32) { 255 - dot }
                    pattern[16 * 32 + 16] = dot
                    var params = Filters(listOf(type.newFilter()))
                    val preview = params.previewEffects(
                        info = info,
                        frame = { VideoPreviewFrame(params) }
                    ).single()
                    (preview as GlEffect).withProgram(
                        block = {
                            for (size in listOf(1, 2, 7, 8, 25, 45, 84, 150)) {
                                for (circle in listOf(false, true)) {
                                    val kernel = if (type == Type.Dilation) {
                                        DilationParams(
                                            justSize = size.toFloat(),
                                            useCircleKernel = circle
                                        )
                                    } else {
                                        ErodeParams(
                                            justSize = size.toFloat(),
                                            useCircleKernel = circle
                                        )
                                    }
                                    params = Filters(
                                        listOf(
                                            VideoFilter(
                                                type = type,
                                                parameters = kernel
                                            )
                                        )
                                    )
                                    val output = drawPattern(
                                        input = input,
                                        frame = pattern,
                                        timeUs = 0
                                    )
                                    val axis = (size / 2 - size + 1)..(size / 2)
                                    val expected = IntArray(pattern.size) {
                                        val x = it % 32 - 16
                                        val y = 16 - it / 32
                                        val inside = if (circle) {
                                            9 * (x * x + y * y) <= size * size
                                        } else x in axis && y in axis
                                        if (inside) dot else 255 - dot
                                    }
                                    assertArrayEquals(
                                        "$type, $size, circle=$circle",
                                        expected,
                                        output
                                    )
                                }
                            }
                        }
                    )
                }
            }
        )
    }
}