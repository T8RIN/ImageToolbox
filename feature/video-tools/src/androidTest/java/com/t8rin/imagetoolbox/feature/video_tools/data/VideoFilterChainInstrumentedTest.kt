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
import androidx.core.graphics.get
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.t8rin.curves.ImageCurvesEditorState
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.effect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.gpuEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffect
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.previewEffects
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.visualEffects
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Lut
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class VideoFilterChainInstrumentedTest {

    @Test
    fun adjacentFiltersKeepOrderAndSharedIntervalAcrossPreviewChangesAndResize() {
        val info = VideoInfo(width = 32, height = 32, durationMs = 1000, fps = 25f)
        val layers = listOf(
            VideoFilter(Type.Brightness, amount = 20),
            VideoFilter(Type.Contrast, amount = -50),
            VideoFilter(Type.Brightness, amount = 20),
            VideoFilter(Type.Contrast, amount = 100),
            VideoFilter(Type.Brightness, amount = -20)
        )
        render { input ->
            for (count in 4..5) {
                var params = Filters(layers = layers.take(count), range = VideoRange(100, 800))
                val filtered = if (count == 4) 193 else 142
                var paused: Long? = null
                val preview = params.previewEffects(info) { VideoPreviewFrame(params, paused) }.single()
                val export = params.visualEffects(info).single()
                for (effect in listOf(preview, export)) {
                    val program = (effect as GlEffect)
                        .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                    try {
                        fun check(timeUs: Long, expectedRed: Int) {
                            program.drawFrame(input, timeUs)
                            assertEquals("$count passes at $timeUs", expectedRed.toDouble(), red().toDouble(), 2.0)
                        }
                        for (size in listOf(32, 24, 32)) {
                            GLES20.glViewport(0, 0, size, size)
                            program.configure(size, size)
                            check(99_999, 40)
                            check(100_000, filtered)
                            check(450_000, filtered)
                            check(799_999, filtered)
                            check(800_000, 40)
                        }
                        if (effect === preview) {
                            paused = 450
                            check(900_000, filtered)
                            params = params.copy(showOriginal = true)
                            check(900_000, 40)
                            params = params.copy(showOriginal = false, range = VideoRange(100, 450))
                            check(900_000, 40)
                            params = params.copy(range = null)
                            check(900_000, filtered)
                            fun checkLayers(enabled: IntRange, expectedRed: Int) {
                                params = params.copy(
                                    layers = params.layers.mapIndexed { index, layer ->
                                        layer.copy(enabled = index in enabled)
                                    }
                                )
                                check(900_000, expectedRed)
                            }
                            checkLayers(0..0, 91)
                            checkLayers(0..1, 109)
                            checkLayers(0..2, 160)
                            checkLayers(1 until count, if (count == 4) 143 else 92)
                            checkLayers(2 until count, if (count == 4) 55 else 4)
                            checkLayers(3..3, 0)
                            params = params.copy(
                                range = VideoRange(450, 800),
                                layers = params.layers.map { it.copy(enabled = it.amount != -50) }
                            )
                            check(900_000, if (count == 4) 157 else 106)
                            paused = 800
                            check(450_000, 40)
                        }
                    } finally {
                        program.release()
                    }
                }
            }
        }
    }

    @Test
    fun curvesUpdateChannelsAndMultiplePassesOnAPausedFrame() = runBlocking(Dispatchers.IO) {
        val identity = ImageCurvesEditorState.Default.controlPoints
        val inverted = listOf(0f, 1f, 1f, 0f)
        val curves = VideoFilter(Type.ToneCurves)
        val redOnly = identity.toMutableList().apply { this[1] = inverted }
        val combined = redOnly.toMutableList().apply {
            this[4] = listOf(0f, 0.35f, 1f, 1f)
            this[8] = listOf(0f, 0f, 0.5f, 0.25f, 1f, 1f)
            this[11] = listOf(0f, 0.6f, 1f, 0.6f)
            this[18] = listOf(0.4f, -0.2f)
        }
        val still = VideoFilterThumbnail(curves.copy(controlPoints = combined), null).transform(
            input = createBitmap(32, 32).apply { eraseColor(Color.rgb(40, 100, 180)) },
            size = IntegerSize(32, 32)
        )[16, 16]
        var layer: VideoFilter? = curves
        render { input ->
            val preview = curves.gpuEffect { layer }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                preview.configure(32, 32)
                fun draw(points: List<List<Float>>): Int {
                    layer = curves.copy(controlPoints = points)
                    preview.drawFrame(input, 0)
                    return red()
                }

                assertEquals(40, draw(identity))
                assertEquals(215.0, draw(redOnly).toDouble(), 1.0)
                assertEquals(40.0, draw(identity.toMutableList().apply { this[2] = inverted }).toDouble(), 1.0)
                val result = draw(combined)
                assertEquals(Color.red(still).toDouble(), result.toDouble(), 1.0)
                assertEquals(Color.green(still).toDouble(), channel(1).toDouble(), 1.0)
                assertEquals(Color.blue(still).toDouble(), channel(2).toDouble(), 1.0)
                assertNotEquals(40, result)
                assertNotEquals(result, draw(combined.toMutableList().apply { this[4] = inverted }))
                val export = curves.copy(controlPoints = combined).gpuEffect()
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    export.configure(32, 32)
                    export.drawFrame(input, 0)
                    assertEquals(result, red())
                } finally {
                    export.release()
                }
                layer = null
                preview.drawFrame(input, 0)
                assertEquals(40, red())
                assertEquals(result, draw(combined))
                assertEquals(215.0, draw(listOf(inverted)).toDouble(), 1.0)
                assertEquals(40, draw(emptyList()))
            } finally {
                preview.release()
            }
        }
    }

    @Test
    fun chromaKeyPreservesSoftAlphaAndRemovesSpillOnlyWhereNeeded() {
        render { input ->
            val key = VideoFilter.ChromaKey(
                key = Color.BLUE,
                color = Color.RED,
                tolerance = 28,
                softness = 20,
                spill = 0,
                background = VideoClip(VideoInfo(32, 32, 1000), "background")
            )
            val filter = VideoFilter(Type.ChromaKey, chromaKey = key)
            var layer: VideoFilter? = filter
            val effect = filter.gpuEffect { layer }
            val program = effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                program.drawFrame(input, 0)
                assertEquals(127.0, channel(3).toDouble(), 3.0)
                assertEquals(180, channel(2))

                layer = filter.copy(chromaKey = key.copy(spill = 100))
                program.drawFrame(input, 0)
                assertEquals(127.0, channel(3).toDouble(), 3.0)
                assertEquals(104.0, channel(2).toDouble(), 3.0)

                layer = filter.copy(chromaKey = key.copy(background = null))
                program.drawFrame(input, 0)
                assertEquals(255, channel(3))
                assertEquals(148.0, red().toDouble(), 3.0)

                layer = null
                program.drawFrame(input, 0)
                assertEquals(255, channel(3))
                assertEquals(40, red())
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun chromaKeyHandlesShadowsAndKeepsNeutralForegroundOnDimScreens() {
        render {
            val key = VideoFilter.ChromaKey(color = Color.RED)
            var layer = VideoFilter(Type.ChromaKey, chromaKey = key)
            val program = layer.gpuEffect { layer }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                fun check(source: Int, expected: Int) {
                    val input = GlUtil.createTexture(createBitmap(32, 32).apply { eraseColor(source) })
                    try {
                        program.drawFrame(input, 0)
                        val result = Color.rgb(red(), channel(1), channel(2))
                        assertEquals("Key ${layer.chromaKey?.key}, source $source", expected, result)
                    } finally {
                        GlUtil.deleteTexture(input)
                    }
                }
                check(Color.rgb(4, 56, 6), Color.RED)
                layer = layer.copy(chromaKey = key.copy(key = Color.rgb(8, 108, 12)))
                check(Color.rgb(14, 192, 21), Color.RED)
                check(Color.BLACK, Color.BLACK)
                check(Color.GRAY, Color.GRAY)
                check(Color.WHITE, Color.WHITE)
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun chromaKeyOnlyExposesTheCurrentBackgroundInsideItsInterval() {
        val info = VideoInfo(32, 32, 1000)
        val key = VideoFilter.ChromaKey(
            key = Color.rgb(40, 100, 180),
            background = VideoClip(info, "first")
        )
        val layer = VideoFilter(Type.ChromaKey, chromaKey = key)
        val params = Filters(layers = listOf(layer), range = VideoRange(100, 500))
        val switched = layer.copy(chromaKey = key.copy(background = VideoClip(info, "second")))
        render { input ->
            var frame = VideoPreviewFrame(params)
            val effect = params.previewEffects(info) { frame }.single() as GlEffect
            val program = effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                program.configure(32, 32)
                fun check(position: Long, alpha: Int, filters: Filters = params) {
                    frame = VideoPreviewFrame(filters, position)
                    program.drawFrame(input, 300_000)
                    assertEquals(alpha, channel(3))
                    if (alpha == 255) assertEquals(40, red())
                }

                check(99, 255)
                check(100, 0)
                check(499, 0)
                check(500, 255)
                check(500, 0, params.copy(range = null))
                check(500, 255)
                check(300, 0)
                check(300, 255, params.copy(showOriginal = true))
                check(300, 0)
                check(300, 255, Filters(listOf(layer.copy(enabled = false))))
                check(300, 0)
                check(300, 255, Filters())
                check(300, 255, Filters(listOf(switched)))
                check(300, 255, Filters(listOf(VideoFilter(Type.ChromaKey))))
                check(300, 0)
            } finally {
                program.release()
            }
        }
    }

    @Test
    fun cubeStrengthAndIntervalBypassMatchExport() {
        render { input ->
            val table = Lut.Table(
                size = 2,
                colors = intArrayOf(
                    Color.WHITE, Color.GREEN, Color.BLUE, Color.RED,
                    Color.MAGENTA, Color.CYAN, Color.YELLOW, Color.BLACK
                )
            )
            var strength = 100
            val preview = table.previewEffect { if (it < 500_000) strength else 0 }
                .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
            try {
                preview.configure(32, 32)
                for (value in listOf(100, 25, 75, 0)) {
                    strength = value
                    preview.drawFrame(input, 0)
                    val result = red()
                    val export = table.effect(value).toGlShaderProgram(videoTestContext, false)
                    try {
                        export.configure(32, 32)
                        export.drawFrame(input, 0)
                        assertEquals(red().toDouble(), result.toDouble(), 1.0)
                    } finally {
                        export.release()
                    }
                }
                strength = 100
                preview.drawFrame(input, 500_000)
                assertEquals(40, red())
            } finally {
                preview.release()
            }
        }
    }
}