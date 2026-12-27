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

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.net.toUri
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
import java.io.File

class VideoFilterChainInstrumentedTest {

    @Test
    fun adjacentFiltersKeepOrderAndSharedIntervalAcrossPreviewChangesAndResize() {
        val info = VideoInfo(
            width = 32,
            height = 32,
            durationMs = 1000,
            fps = 25f
        )
        val layers = listOf(
            VideoFilter(
                type = Type.Brightness,
                amount = 20
            ),
            VideoFilter(
                type = Type.Contrast,
                amount = -50
            ),
            VideoFilter(
                type = Type.Brightness,
                amount = 20
            ),
            VideoFilter(
                type = Type.Contrast,
                amount = 100
            ),
            VideoFilter(
                type = Type.Brightness,
                amount = -20
            )
        )
        render(
            block = { input ->
                for (count in 4..5) {
                    var params = Filters(
                        layers = layers.take(count),
                        range = VideoRange(
                            startMs = 100,
                            endMs = 800
                        )
                    )
                    val filtered = if (count == 4) 193 else 142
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
                    val export = params.visualEffects(info).single()
                    for (effect in listOf(preview, export)) {
                        val program = (effect as GlEffect)
                            .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                        try {
                            fun check(timeUs: Long, expectedRed: Int) {
                                program.drawFrame(input, timeUs)
                                assertEquals(
                                    "$count passes at $timeUs",
                                    expectedRed.toDouble(),
                                    red().toDouble(),
                                    2.0
                                )
                            }
                            for (size in listOf(32, 24, 32)) {
                                GLES20.glViewport(0, 0, size, size)
                                program.configure(size, size)
                                check(
                                    timeUs = 99_999,
                                    expectedRed = 40
                                )
                                check(
                                    timeUs = 100_000,
                                    expectedRed = filtered
                                )
                                check(
                                    timeUs = 450_000,
                                    expectedRed = filtered
                                )
                                check(
                                    timeUs = 799_999,
                                    expectedRed = filtered
                                )
                                check(
                                    timeUs = 800_000,
                                    expectedRed = 40
                                )
                            }
                            if (effect === preview) {
                                paused = 450
                                check(
                                    timeUs = 900_000,
                                    expectedRed = filtered
                                )
                                params = params.copy(showOriginal = true)
                                check(
                                    timeUs = 900_000,
                                    expectedRed = 40
                                )
                                params = params.copy(
                                    showOriginal = false,
                                    range = VideoRange(
                                        startMs = 100,
                                        endMs = 450
                                    )
                                )
                                check(
                                    timeUs = 900_000,
                                    expectedRed = 40
                                )
                                params = params.copy(range = null)
                                check(
                                    timeUs = 900_000,
                                    expectedRed = filtered
                                )
                                fun checkLayers(enabled: IntRange, expectedRed: Int) {
                                    params = params.copy(
                                        layers = params.layers.mapIndexed { index, layer ->
                                            layer.copy(enabled = index in enabled)
                                        }
                                    )
                                    check(
                                        timeUs = 900_000,
                                        expectedRed = expectedRed
                                    )
                                }
                                checkLayers(
                                    enabled = 0..0,
                                    expectedRed = 91
                                )
                                checkLayers(
                                    enabled = 0..1,
                                    expectedRed = 109
                                )
                                checkLayers(
                                    enabled = 0..2,
                                    expectedRed = 160
                                )
                                checkLayers(
                                    enabled = 1 until count,
                                    expectedRed = if (count == 4) 143 else 92
                                )
                                checkLayers(
                                    enabled = 2 until count,
                                    expectedRed = if (count == 4) 55 else 4
                                )
                                checkLayers(
                                    enabled = 3..3,
                                    expectedRed = 0
                                )
                                params = params.copy(
                                    range = VideoRange(
                                        startMs = 450,
                                        endMs = 800
                                    ),
                                    layers = params.layers.map { it.copy(enabled = it.amount != -50) }
                                )
                                check(
                                    timeUs = 900_000,
                                    expectedRed = if (count == 4) 157 else 106
                                )
                                paused = 800
                                check(
                                    timeUs = 450_000,
                                    expectedRed = 40
                                )
                            }
                        } finally {
                            program.release()
                        }
                    }
                }
            }
        )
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
        val still = VideoFilterThumbnail(curves.copy(controlPoints = combined)).transform(
            input = createBitmap(32, 32).apply { eraseColor(Color.rgb(40, 100, 180)) },
            size = IntegerSize(
                width = 32,
                height = 32
            )
        )[16, 16]
        var layer: VideoFilter? = curves
        render(
            block = { input ->
                val preview = curves.gpuEffect(at = { layer })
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
                    assertEquals(
                        40.0,
                        draw(identity.toMutableList().apply { this[2] = inverted }).toDouble(),
                        1.0
                    )
                    val result = draw(combined)
                    assertEquals(Color.red(still).toDouble(), result.toDouble(), 1.0)
                    assertEquals(Color.green(still).toDouble(), channel(1).toDouble(), 1.0)
                    assertEquals(Color.blue(still).toDouble(), channel(2).toDouble(), 1.0)
                    assertNotEquals(40, result)
                    assertNotEquals(
                        result,
                        draw(combined.toMutableList().apply { this[4] = inverted })
                    )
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
        )
    }

    @Test
    fun chromaKeyTemplateKeepsTheSelectedBackgroundAndItsFitMode() = runBlocking(Dispatchers.IO) {
        val file = File.createTempFile("video-chroma", ".png", videoTestContext.cacheDir)
        try {
            val image = createBitmap(64, 32).apply { eraseColor(Color.BLUE) }
            file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val clip = VideoClip(
                info = VideoInfo(
                    width = 64,
                    height = 32,
                    durationMs = 0,
                    isImage = true
                ),
                uri = file.toUri().toString()
            )
            val key = VideoFilter.ChromaKey(background = clip)
            val layer = VideoFilter(
                type = Type.ChromaKey,
                chromaKey = key,
                id = 1
            )
            val input = createBitmap(32, 32).apply { eraseColor(Color.GREEN) }
            val size = IntegerSize(
                width = 32,
                height = 32
            )
            val crop = VideoFilterThumbnail(layer.forTemplate())
            val fit =
                VideoFilterThumbnail(layer.copy(chromaKey = key.copy(crop = false)).forTemplate())
            assertEquals(VideoFilterThumbnail(layer).cacheKey, crop.cacheKey)
            assertNotEquals(crop.cacheKey, fit.cacheKey)
            val cropped = crop.transform(
                input = input,
                size = size
            )
            val fitted = fit.transform(
                input = input,
                size = size
            )
            assertEquals(Color.BLUE, cropped[16, 2])
            assertEquals(Color.BLUE, fitted[16, 16])
            assertEquals(Color.BLACK, fitted[16, 2])
        } finally {
            file.delete()
        }
    }

    @Test
    fun chromaKeyPreservesSoftAlphaAndRemovesSpillOnlyWhereNeeded() {
        render(
            block = { input ->
                val key = VideoFilter.ChromaKey(
                    key = Color.BLUE,
                    color = Color.RED,
                    tolerance = 28,
                    softness = 20,
                    spill = 0,
                    background = VideoClip(
                        info = VideoInfo(
                            width = 32,
                            height = 32,
                            durationMs = 1000
                        ),
                        uri = "background"
                    )
                )
                val filter = VideoFilter(
                    type = Type.ChromaKey,
                    chromaKey = key
                )
                var layer: VideoFilter? = filter
                val effect = filter.gpuEffect(at = { layer })
                val program =
                    effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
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
        )
    }

    @Test
    fun chromaKeyHandlesShadowsAndKeepsNeutralForegroundOnDimScreens() {
        render(
            block = {
                val key = VideoFilter.ChromaKey(color = Color.RED)
                var layer = VideoFilter(
                    type = Type.ChromaKey,
                    chromaKey = key
                )
                val program = layer.gpuEffect(at = { layer })
                    .toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    fun check(source: Int, expected: Int) {
                        val input =
                            GlUtil.createTexture(createBitmap(32, 32).apply { eraseColor(source) })
                        try {
                            program.drawFrame(input, 0)
                            val result = Color.rgb(red(), channel(1), channel(2))
                            assertEquals(
                                "Key ${layer.chromaKey?.key}, source $source",
                                expected,
                                result
                            )
                        } finally {
                            GlUtil.deleteTexture(input)
                        }
                    }
                    check(
                        source = Color.rgb(4, 56, 6),
                        expected = Color.RED
                    )
                    layer = layer.copy(chromaKey = key.copy(key = Color.rgb(8, 108, 12)))
                    check(
                        source = Color.rgb(14, 192, 21),
                        expected = Color.RED
                    )
                    check(
                        source = Color.BLACK,
                        expected = Color.BLACK
                    )
                    check(
                        source = Color.GRAY,
                        expected = Color.GRAY
                    )
                    check(
                        source = Color.WHITE,
                        expected = Color.WHITE
                    )
                    val shadow = Color.rgb(4, 28, 6)
                    layer = layer.copy(chromaKey = key.copy(key = shadow))
                    check(
                        source = shadow,
                        expected = Color.RED
                    )
                    check(
                        source = Color.BLACK,
                        expected = Color.BLACK
                    )
                    check(
                        source = Color.GRAY,
                        expected = Color.GRAY
                    )
                    check(
                        source = Color.WHITE,
                        expected = Color.WHITE
                    )
                } finally {
                    program.release()
                }
            }
        )
    }

    @Test
    fun chromaKeySoftnessDoesNotLeaveAHaloAroundAnExactMatch() {
        val key = VideoFilter.ChromaKey(
            key = Color.BLACK,
            color = Color.WHITE,
            tolerance = 0
        )
        val edge = IntArray(32 * 32) { if (it % 32 < 16) 0 else 255 }
        render(block = { input ->
            val filter = VideoFilter(
                type = Type.ChromaKey,
                chromaKey = key
            )
            val result = filter.applyTo(
                input = input,
                pattern = edge
            )
            assertEquals(255, result[15])
            assertEquals(255, result[16])
        })
    }

    @Test
    fun chromaKeyOnlyExposesTheCurrentBackgroundInsideItsInterval() {
        val info = VideoInfo(
            width = 32,
            height = 32,
            durationMs = 1000
        )
        val key = VideoFilter.ChromaKey(
            key = Color.rgb(40, 100, 180),
            background = VideoClip(
                info = info,
                uri = "first"
            )
        )
        val layer = VideoFilter(
            type = Type.ChromaKey,
            chromaKey = key
        )
        val params = Filters(
            layers = listOf(layer),
            range = VideoRange(
                startMs = 100,
                endMs = 500
            )
        )
        val switched = layer.copy(
            chromaKey = key.copy(
                background = VideoClip(
                    info = info,
                    uri = "second"
                )
            )
        )
        render(
            block = { input ->
                var frame = VideoPreviewFrame(params)
                val effect = params.previewEffects(
                    info = info,
                    frame = { frame }
                ).single() as GlEffect
                val program =
                    effect.toGlShaderProgram(videoTestContext, false) as BaseGlShaderProgram
                try {
                    program.configure(32, 32)
                    fun check(position: Long, alpha: Int, filters: Filters = params) {
                        frame = VideoPreviewFrame(
                            params = filters,
                            pausedPositionMs = position
                        )
                        program.drawFrame(input, 300_000)
                        assertEquals(alpha, channel(3))
                        if (alpha == 255) assertEquals(40, red())
                    }

                    check(
                        position = 99,
                        alpha = 255
                    )
                    check(
                        position = 100,
                        alpha = 0
                    )
                    check(
                        position = 499,
                        alpha = 0
                    )
                    check(
                        position = 500,
                        alpha = 255
                    )
                    check(
                        position = 500,
                        alpha = 0,
                        filters = params.copy(range = null)
                    )
                    check(
                        position = 500,
                        alpha = 255
                    )
                    check(
                        position = 300,
                        alpha = 0
                    )
                    check(
                        position = 300,
                        alpha = 255,
                        filters = params.copy(showOriginal = true)
                    )
                    check(
                        position = 300,
                        alpha = 0
                    )
                    check(
                        position = 300,
                        alpha = 255,
                        filters = Filters(listOf(layer.copy(enabled = false)))
                    )
                    check(
                        position = 300,
                        alpha = 0
                    )
                    check(
                        position = 300,
                        alpha = 255,
                        filters = Filters()
                    )
                    check(
                        position = 300,
                        alpha = 255,
                        filters = Filters(listOf(switched))
                    )
                    check(
                        position = 300,
                        alpha = 255,
                        filters = Filters(listOf(VideoFilter(Type.ChromaKey)))
                    )
                    check(
                        position = 300,
                        alpha = 0
                    )
                } finally {
                    program.release()
                }
            }
        )
    }

    @Test
    fun cubeStrengthAndIntervalBypassMatchExport() {
        render(
            block = { input ->
                val table = Lut.Table(
                    size = 2,
                    colors = intArrayOf(
                        Color.WHITE, Color.GREEN, Color.BLUE, Color.RED,
                        Color.MAGENTA, Color.CYAN, Color.YELLOW, Color.BLACK
                    )
                )
                var strength = 100
                val preview = table.previewEffect(strength = { if (it < 500_000) strength else 0 })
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
        )
    }
}