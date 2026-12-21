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

package com.t8rin.imagetoolbox.feature.ai_tools.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.diffusion.DiffusionModels
import com.t8rin.neural_tools.diffusion.DiffusionParams
import com.t8rin.neural_tools.diffusion.OutpaintMargins
import com.t8rin.neural_tools.diffusion.StableDiffusionProcessor
import com.t8rin.neural_tools.inpaint.LaMaProcessor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class NeuralProcessorsTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val fixtures = File(context.filesDir, "neural-tests")

    @Test
    fun generationCropsPaddingToRequestedSize() = runBlocking {
        val model = DiffusionModels.downloaded.value.firstOrNull { it.canGenerate }
        assumeTrue(model != null)
        val result = StableDiffusionProcessor.generate(
            model = checkNotNull(model),
            params = DiffusionParams("mountains", steps = 2, guidance = 1f, seed = 41),
            size = IntegerSize(577, 179)
        ) { _, _ -> }
        assertEquals(577, result.width)
        assertEquals(179, result.height)
        assertEquals(255, Color.alpha(result.getPixel(576, 178)))
        result.recycle()
    }

    @Test
    fun transformerEditsPhotoAndCropsPatchPadding() = runBlocking {
        val model = DiffusionModels.downloaded.value.firstOrNull { it.isTransformer }
        assumeTrue(model != null)
        val source = patternedBitmap(191, 125)
        val params = DiffusionParams("Change the background to a forest", seed = 41)
        var progress = 0
        val result = StableDiffusionProcessor.generate(
            model = checkNotNull(model),
            params = params,
            size = IntegerSize(source.width, source.height),
            source = source,
            strength = 100
        ) { done, total ->
            assertEquals(model.steps(params), total)
            progress = done
        }
        assertEquals(model.steps(params), progress)
        assertEquals(source.width, result.width)
        assertEquals(source.height, result.height)
        assertTrue(!source.sameAs(result))
        result.recycle()
        source.recycle()
    }

    @Test
    fun generationUsesSourceImageAndStrength() = runBlocking {
        val model =
            DiffusionModels.downloaded.value.firstOrNull { it.canGenerate && !it.isTransformer }
        assumeTrue(model != null)
        val size = IntegerSize(128, 128)
        val source = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        val params = DiffusionParams("landscape", steps = 4, seed = 42)
        var progress = 0
        suspend fun generate(color: Int): Bitmap {
            source.eraseColor(color)
            return StableDiffusionProcessor.generate(
                model = checkNotNull(model),
                params = params,
                size = size,
                source = source,
                strength = 25
            ) { done, total ->
                assertEquals(1, total)
                progress = done
            }
        }

        val red = generate(Color.RED)
        val blue = generate(Color.BLUE)
        assertEquals(1, progress)
        assertTrue(Color.red(red.getPixel(64, 64)) > Color.red(blue.getPixel(64, 64)))
        assertTrue(Color.blue(blue.getPixel(64, 64)) > Color.blue(red.getPixel(64, 64)))
        red.recycle()
        blue.recycle()
        source.recycle()
    }

    @Test
    fun outpaintPreservesOriginalPixelsAndFillsMargins() = runBlocking {
        val model = DiffusionModels.downloaded.value.firstOrNull { it.canOutpaint }
        assumeTrue(model != null)
        val source = patternedBitmap(301, 203)
        val params = DiffusionParams("a lake in the mountains", seed = 42, steps = 2)
        val expanded = StableDiffusionProcessor.outpaint(
            model = checkNotNull(model),
            params = params,
            image = source,
            margins = OutpaintMargins(45, 5, 12, 30)
        ) { _, _ -> }
        assertEquals(358, expanded.width)
        assertEquals(238, expanded.height)
        assertTrue(source.sameAs(Bitmap.createBitmap(expanded, 45, 5, 301, 203)))
        assertEquals(255, Color.alpha(expanded.getPixel(0, 0)))
        assertEquals(255, Color.alpha(expanded.getPixel(357, 237)))
        expanded.recycle()
        source.recycle()
    }

    @Test
    fun outpaintRemovesOnePixelFrameOnlyOnExtendedSides() = runBlocking {
        val model = DiffusionModels.downloaded.value.firstOrNull { it.canOutpaint }
        assumeTrue(model != null)
        val source = Bitmap.createBitmap(128, 96, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.LTGRAY)
        for (y in 0 until source.height) {
            source.setPixel(0, y, Color.BLACK)
            source.setPixel(127, y, Color.BLACK)
        }

        val expanded = StableDiffusionProcessor.outpaint(
            model = checkNotNull(model),
            params = DiffusionParams(steps = 2, seed = 42),
            image = source,
            margins = OutpaintMargins(left = 16, right = 0)
        ) { _, _ -> }
        for (y in 0 until source.height) {
            assertEquals(Color.LTGRAY, expanded.getPixel(15, y))
            assertEquals(Color.LTGRAY, expanded.getPixel(16, y))
            assertEquals(Color.BLACK, expanded.getPixel(143, y))
            assertEquals(Color.BLACK, source.getPixel(0, y))
        }
        expanded.recycle()
        source.recycle()
    }

    @Test
    fun outpaintKeepsOnePixelMarginWhenLimitingResolution() = runBlocking {
        val model = DiffusionModels.downloaded.value.firstOrNull { it.canOutpaint }
        assumeTrue(model != null)
        val source = patternedBitmap(767, 127)
        val expanded = StableDiffusionProcessor.outpaint(
            model = checkNotNull(model),
            params = DiffusionParams("mountains", steps = 2, guidance = 1f, seed = 42),
            image = source,
            margins = OutpaintMargins(left = 0, right = 1)
        ) { _, _ -> }
        assertEquals(768, expanded.width)
        assertEquals(127, expanded.height)
        assertTrue(source.sameAs(Bitmap.createBitmap(expanded, 0, 0, 767, 127)))
        assertEquals(255, Color.alpha(expanded.getPixel(767, 63)))
        expanded.recycle()
        source.recycle()
    }

    @Test
    fun lamaKeepsUnmaskedPixelsAndOriginalSize() {
        val name = "LaMa_dynamic.tflite"
        fixture(name).copyTo(
            File(
                context.filesDir,
                "ai_models/inpaint/LaMa_dynamic.tflite"
            ).apply { parentFile?.mkdirs() },
            overwrite = true
        )
        val source = patternedBitmap(769, 521)
        val mask = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        Canvas(mask).apply {
            drawColor(Color.BLACK)
            drawRect(140f, 100f, 600f, 400f, Paint().apply { color = Color.WHITE })
        }
        val result = LaMaProcessor.inpaint(source, mask)
        assertNotNull(result)
        result!!
        assertEquals(source.width, result.width)
        assertEquals(source.height, result.height)
        var changed = 0
        for (y in 0 until source.height) {
            for (x in 0 until source.width) {
                val original = source.getPixel(x, y)
                val pixel = result.getPixel(x, y)
                if (x !in 140 until 600 || y !in 100 until 400) {
                    assertEquals("Unmasked pixel changed at $x, $y ($name)", original, pixel)
                } else if (original != pixel) changed++
            }
        }
        assertTrue("The model did not fill the mask", changed > 100)
        source.recycle()
        mask.recycle()
        result.recycle()
    }

    @Test
    fun transparentAndEmptyMasksKeepEveryPixel() {
        fixture("LaMa_dynamic.tflite").copyTo(
            File(
                context.filesDir,
                "ai_models/inpaint/LaMa_dynamic.tflite"
            ).apply { parentFile?.mkdirs() }, overwrite = true
        )
        val source = patternedBitmap(133, 97)
        for (color in listOf(Color.BLACK, Color.TRANSPARENT)) {
            val mask = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            mask.eraseColor(color)
            val result = LaMaProcessor.inpaint(source, mask)!!
            assertTrue(source.sameAs(result))
            result.recycle()
            mask.recycle()
        }
        source.recycle()
    }

    @Test
    fun lamaKeepsContextForLargeRemovals() {
        fixture("LaMa_dynamic.tflite").copyTo(
            File(
                context.filesDir,
                "ai_models/inpaint/LaMa_dynamic.tflite"
            ).apply { parentFile?.mkdirs() },
            overwrite = true
        )
        val source = BitmapFactory.decodeFile(fixture("lama-context.jpg").absolutePath)
        val mask = BitmapFactory.decodeFile(fixture("lama-context-mask.png").absolutePath)
        val reference = BitmapFactory.decodeFile(fixture("lama-context-reference.png").absolutePath)
        val previewStart = SystemClock.elapsedRealtime()
        val preview = LaMaProcessor.inpaint(source, mask, isPreview = true)!!
        val previewTime = SystemClock.elapsedRealtime() - previewStart
        Log.i("LaMaBenchmark", "${source.width}x${source.height}: preview=$previewTime ms")
        val exportStart = SystemClock.elapsedRealtime()
        val result = LaMaProcessor.inpaint(source, mask)!!
        val exportTime = SystemClock.elapsedRealtime() - exportStart
        Log.i(
            "LaMaBenchmark",
            "${source.width}x${source.height}: preview=$previewTime ms, export=$exportTime ms"
        )
        assertEquals(source.width, preview.width)
        assertEquals(source.height, preview.height)
        assertTrue("Export reused the reduced preview", !preview.sameAs(result))
        assertEquals(source.width, result.width)
        assertEquals(source.height, result.height)
        var error = 0L
        var samples = 0
        for (y in 0 until source.height step 4) {
            for (x in 0 until source.width step 4) {
                if (Color.red(mask.getPixel(x, y)) > 0) {
                    val expected = reference.getPixel(x, y)
                    val actual = result.getPixel(x, y)
                    error += abs(Color.red(expected) - Color.red(actual))
                    error += abs(Color.green(expected) - Color.green(actual))
                    error += abs(Color.blue(expected) - Color.blue(actual))
                    samples += 3
                } else {
                    assertEquals(source.getPixel(x, y), result.getPixel(x, y))
                    assertEquals(source.getPixel(x, y), preview.getPixel(x, y))
                }
            }
        }
        assertTrue(
            "The removal lost its surrounding colors: ${error.toDouble() / samples}",
            samples > 0 && error.toDouble() / samples < 10
        )
        File(fixtures, "lama-context-result.png").outputStream().use {
            result.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        source.recycle()
        mask.recycle()
        reference.recycle()
        preview.recycle()
        result.recycle()
    }

    @Test
    fun lamaLimitedExportKeepsOriginalPhotoSize() {
        fixture("LaMa_dynamic.tflite").copyTo(
            File(
                context.filesDir,
                "ai_models/inpaint/LaMa_dynamic.tflite"
            ).apply { parentFile?.mkdirs() },
            overwrite = true
        )
        val source = BitmapFactory.decodeFile(fixture("lama-context.jpg").path)
        val mask = BitmapFactory.decodeFile(fixture("lama-context-mask.png").path)
        LaMaProcessor.inpaint(source, mask, isPreview = true)!!.recycle()
        val start = SystemClock.elapsedRealtime()
        val result = LaMaProcessor.inpaint(source, mask, limitResolution = true)!!
        val elapsed = SystemClock.elapsedRealtime() - start
        Log.i("LaMaBenchmark", "${source.width}x${source.height}: limited export=$elapsed ms")
        assertEquals(source.width, result.width)
        assertEquals(source.height, result.height)
        val original = IntArray(source.width)
        val selection = IntArray(source.width)
        val actual = IntArray(source.width)
        for (y in 0 until source.height) {
            source.getPixels(original, 0, source.width, 0, y, source.width, 1)
            mask.getPixels(selection, 0, source.width, 0, y, source.width, 1)
            result.getPixels(actual, 0, source.width, 0, y, source.width, 1)
            for (x in original.indices) {
                if (Color.red(selection[x]) == 0) assertEquals(original[x], actual[x])
            }
        }
        File(fixtures, "lama-limited-result.png").outputStream().use {
            result.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        File(fixtures, "lama-limited-timing.txt").writeText("$elapsed")
        source.recycle()
        mask.recycle()
        result.recycle()
    }

    @Test
    fun docShadowKeepsResolutionAlphaAndDarkText() = runBlocking {
        val source = Bitmap.createBitmap(1301, 257, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(source)
        canvas.drawColor(Color.rgb(145, 145, 145))
        val paint = Paint().apply { color = Color.BLACK; strokeWidth = 2f }
        for (x in 10 until source.width step 7) canvas.drawLine(
            x.toFloat(),
            10f,
            x.toFloat(),
            240f,
            paint
        )
        val model = requireNotNull(NeuralModel.find("docshadow_sd7k.tflite"))
        LiteRtSession(fixture(model.name), requireNotNull(model.checksum)).use { session ->
            val result = DocShadowProcessor().process(source, session)
            assertEquals(source.width, result.width)
            assertEquals(source.height, result.height)
            for (y in 0 until source.height step 5) {
                for (x in 0 until source.width step 5) {
                    assertEquals(
                        Color.alpha(source.getPixel(x, y)),
                        Color.alpha(result.getPixel(x, y))
                    )
                }
            }
            for (x in 10 until source.width step 7) {
                assertEquals("Black text lost its detail", Color.BLACK, result.getPixel(x, 100))
            }
            assertTrue(!source.sameAs(result))
            result.recycle()
        }
        source.recycle()
    }

    private fun fixture(name: String): File = File(fixtures, name).also {
        assumeTrue(
            "Copy neural-model fixtures to ${fixtures.absolutePath} before this test",
            it.isFile
        )
    }

    private fun patternedBitmap(width: Int, height: Int): Bitmap {
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            Color.rgb(x % 256, y % 256, (x * 17 + y * 13) % 256)
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}