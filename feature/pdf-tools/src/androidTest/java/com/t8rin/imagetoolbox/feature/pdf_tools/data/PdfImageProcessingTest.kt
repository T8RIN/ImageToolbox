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

package com.t8rin.imagetoolbox.feature.pdf_tools.data

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.compressImages
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.createPage
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.getAllImages
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.readPdfJpeg
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.ExtractPagesAction
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfExtractPagesParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDFormContentStream
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationSquare
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.reflect.Proxy
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class PdfImageProcessingTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(context)
    }

    @Test
    fun originalJpegKeepsScansAndAppliesExifRotationWithoutEmbeddingMetadata() {
        val bitmap = createBitmap(
            width = 48,
            height = 24
        ).apply {
            eraseColor(Color.RED)
            for (x in 24 until width) {
                for (y in 0 until height) setPixel(x, y, Color.BLUE)
            }
        }
        val jpeg = ByteArrayOutputStream().apply {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, this))
        }.toByteArray()
        bitmap.recycle()
        val orientation = "ffe1002245786966000049492a0008000000010012010300010000000600000000000000"
        val source = jpeg.copyOfRange(0, 2) + orientation.hexToByteArray() +
                "fffe0008707269766174".hexToByteArray() + jpeg.copyOfRange(2, jpeg.size) +
                "private".toByteArray()

        PDDocument().use { document ->
            val page = document.readPdfJpeg(source.inputStream())
            val expected = jpeg.splitJpegProfile().first
            assertArrayEquals(
                expected,
                page.image.cosObject.createRawInputStream().use { it.readBytes() })
            document.createPage(PDPage(PDRectangle(page.width, page.height))) {
                drawImage(page.image, page.matrix)
            }
            val rendered = PDFRenderer(document).renderImage(0)
            assertEquals(24, rendered.width)
            assertEquals(48, rendered.height)
            assertTrue(Color.red(rendered.getPixel(12, 8)) > 220)
            assertTrue(Color.blue(rendered.getPixel(12, 40)) > 220)
            rendered.recycle()
        }
    }

    @Test
    fun compressionUsesLargestPlacementInsideFormAndKeepsOriginalInLosslessMode() = runBlocking {
        PDDocument().use { document ->
            val random = Random(42)
            val bitmap = createBitmap(240, 120).apply {
                setHasAlpha(false)
                val pixels = IntArray(width * height) { random.nextInt() or Color.BLACK }
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
            val image = LosslessFactory.createFromImage(document, bitmap)
            bitmap.recycle()
            val form = PDFormXObject(document).apply {
                resources = PDResources()
                bBox = PDRectangle(20f, 10f)
            }
            PDFormContentStream(form).use { it.drawImage(image, 0f, 0f, 20f, 10f) }
            form.resources.put(COSName.getPDFName("Unused"), image)
            document.createPage(PDPage()) {
                drawForm(form)
                transform(Matrix.getScaleInstance(2f, 2f))
                drawForm(form)
                transform(Matrix(-2f, 0f, 0f, -2f, 40f, 20f))
                drawForm(form)
            }

            document.compressImages(
                quality = 0.5f,
                maxDpi = 144,
                lossless = true
            )
            assertEquals(1, form.resources.xObjectNames.count())
            assertSame(image.cosObject, document.getAllImages().single().cosObject)

            document.compressImages(
                quality = 0.5f,
                maxDpi = 144,
                lossless = false
            )
            val compressed = document.getAllImages().single()
            assertEquals(160, compressed.width)
            assertEquals(80, compressed.height)
            assertEquals(COSName.DCT_DECODE, compressed.cosObject.getItem(COSName.FILTER))
        }
    }

    @Test
    fun largerJpegDoesNotReplaceSmallOriginal() = runBlocking {
        PDDocument().use { document ->
            val bitmap = createBitmap(4, 4).apply { eraseColor(Color.RED) }
            val image = LosslessFactory.createFromImage(document, bitmap)
            bitmap.recycle()
            document.createPage(PDPage()) { drawImage(image, 0f, 0f) }
            document.compressImages(
                quality = 0.9f,
                maxDpi = 0,
                lossless = false
            )
            assertSame(image.cosObject, document.getAllImages().single().cosObject)
        }
    }

    @Test
    fun exportsSelectedPageWithScaleColorAndAnnotationOptions() = runBlocking {
        val input = File.createTempFile("render-", ".pdf", context.cacheDir)
        val scope = object : AppScope {
            override val coroutineContext = SupervisorJob() + Dispatchers.Unconfined
        }
        try {
            PDDocument().use { document ->
                document.addPage(PDPage())
                val page = PDPage(PDRectangle(60f, 40f))
                document.createPage(page) {
                    setNonStrokingColor(1f, 0f, 0f)
                    addRect(0f, 0f, 30f, 40f)
                    fill()
                }
                page.annotations = listOf(PDAnnotationSquare().apply {
                    rectangle = PDRectangle(38f, 10f, 14f, 20f)
                    interiorColor = PDColor(floatArrayOf(0f, 0f, 1f), PDDeviceRGB.INSTANCE)
                    constructAppearances(document)
                })
                document.save(input)
            }
            val dispatchers = dependency<DispatchersHolder>()
            val manager = AndroidPdfManager(
                context = context,
                shareProvider = dependency(),
                imageGetter = dependency(),
                helper = AndroidPdfHelper(
                    context = context,
                    appScope = scope,
                    shareProvider = dependency(),
                    imageGetter = dependency(),
                    imageScaler = dependency(),
                    dispatchersHolder = dispatchers
                ),
                dispatchersHolder = dispatchers
            )

            suspend fun render(
                mode: PdfPageRenderMode,
                annotations: Boolean = true
            ): Bitmap {
                val page = manager.extractPages(
                    uri = input.toUri().toString(),
                    params = PdfExtractPagesParams(
                        pages = listOf(1),
                        preset = Preset.Percentage(200),
                        mode = mode,
                        includeAnnotations = annotations
                    )
                ).filterIsInstance<ExtractPagesAction.Progress>().single()
                assertEquals(1, page.index)
                return page.image as Bitmap
            }

            val transparent = render(
                mode = PdfPageRenderMode.Transparent,
                annotations = false
            )
            assertEquals(120, transparent.width)
            assertEquals(80, transparent.height)
            assertEquals(0, Color.alpha(transparent.getPixel(90, 40)))
            transparent.recycle()
            val color = render(PdfPageRenderMode.Color)
            assertEquals(Color.BLUE, color.getPixel(90, 40))
            color.recycle()
            val gray = render(PdfPageRenderMode.Grayscale)
            val pixel = gray.getPixel(20, 20)
            assertEquals(Color.red(pixel), Color.green(pixel))
            assertTrue(Color.red(pixel) in 1..254)
            gray.recycle()
            val binary = render(PdfPageRenderMode.BlackAndWhite)
            assertEquals(Color.BLACK, binary.getPixel(20, 20))
            assertEquals(Color.WHITE, binary.getPixel(110, 10))
            binary.recycle()
        } finally {
            scope.cancel()
            input.delete()
        }
    }

    private inline fun <reified T> dependency(): T = T::class.java.cast(
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, _, _ ->
            Dispatchers.Unconfined
        }
    )
}