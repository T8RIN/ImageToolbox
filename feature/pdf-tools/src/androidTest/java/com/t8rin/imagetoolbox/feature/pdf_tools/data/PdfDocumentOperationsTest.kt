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
import androidx.core.content.FileProvider
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.data.saving.io.StreamWriteable
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.getAllImages
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.removeText
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.safeOpenPdf
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.writePage
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.ExtractPagesAction
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PageSize
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfAnnotationType
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCheckResult
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCropParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfExtractPagesParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMetadata
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageNumbersParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfRemoveAnnotationParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfResizeParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfSanitizeParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PrintPdfParams
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.font.Standard14Fonts
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionJavaScript
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationHighlight
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.lang.reflect.Proxy
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class PdfDocumentOperationsTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory = File(context.cacheDir, "pdf-operations-${System.nanoTime()}")
    private val input = File(directory, "input.pdf")
    private val uri = input.toUri().toString()
    private val pageTexts = listOf("One", "Two", "Three")

    private val scope = object : AppScope {
        override val coroutineContext = SupervisorJob() + Dispatchers.Unconfined
    }
    private val dispatchers = dependency<DispatchersHolder> { _, _ -> Dispatchers.Unconfined }
    private val shareProvider = dependency<ImageShareProvider<Bitmap>> { name, args ->
        check(name == "cacheData" || name == "cacheDataOrThrow")
        val file = File.createTempFile("output-", ".pdf", directory)

        @Suppress("UNCHECKED_CAST")
        val writeData = args[1] as suspend (Writeable) -> Unit
        file.outputStream().use { output ->
            runBlocking { writeData(StreamWriteable(output)) }
        }
        file.toUri().toString()
    }
    private val manager = AndroidPdfManager(
        context = context,
        shareProvider = shareProvider,
        imageGetter = dependency(),
        helper = AndroidPdfHelper(
            context = context,
            appScope = scope,
            shareProvider = shareProvider,
            imageGetter = dependency(),
            imageScaler = dependency(),
            dispatchersHolder = dispatchers
        ),
        dispatchersHolder = dispatchers
    )

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(context)
        assertTrue(directory.mkdir())
        PDDocument().use { document ->
            val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            for (text in pageTexts) {
                val page = PDPage().also(document::addPage)
                PDPageContentStream(document, page).use {
                    it.beginText()
                    it.setFont(font, 22f)
                    it.newLineAtOffset(50f, 700f)
                    it.showText(text)
                    it.endText()
                }
            }
            document.save(input)
        }
    }

    @After
    fun tearDown() {
        scope.cancel()
        directory.deleteRecursively()
    }

    @Test
    fun textExtractionPreservesEmptyPagesAndRotatedWords() = runBlocking {
        val source = File(directory, "vertical.pdf")
        safeOpenPdf(uri, null).use { document ->
            document.pages.insertBefore(PDPage(), document.getPage(1))
            val page = PDPage().also(document::addPage)
            PDPageContentStream(document, page).use {
                it.beginText()
                it.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 20f)
                it.setTextMatrix(Matrix.getRotateInstance(Math.PI / 2, 50f, 100f))
                it.showText("Vertical")
                it.endText()
            }
            document.addPage(PDPage())
            document.save(source)
        }
        assertEquals(
            listOf("One", "", "Two", "Three", "Vertical", ""),
            manager.stripText(source.toUri().toString())
        )
    }

    @Test
    fun textExtractionKeepsWordsTogetherAcrossPageAndTextRotations() = runBlocking {
        val source = File(directory, "rotated-text.pdf")
        val angles = listOf(0, 90, 180, 270)
        val expected = mutableListOf<String>()
        PDDocument().use { document ->
            val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            for (pageRotation in angles) {
                for (angle in angles) {
                    val page = PDPage().apply { rotation = pageRotation }
                    document.addPage(page)
                    val word = "Example${pageRotation}x$angle"
                    expected.add(word)
                    document.writePage(page) {
                        beginText()
                        setFont(font, 20f)
                        setTextMatrix(
                            Matrix.getRotateInstance(
                                Math.toRadians(angle.toDouble()),
                                300f,
                                300f
                            )
                        )
                        showText(word)
                        endText()
                    }
                }
            }
            document.save(source)
        }
        assertEquals(expected, manager.stripText(source.toUri().toString()))
    }

    @Test
    fun removedTextIsAbsentFromExtractedTextAndRenderedPage() = runBlocking {
        val edited = File(directory, "edited.pdf")
        safeOpenPdf(uri, null).use {
            it.removeText(setOf("Two"))
            it.save(edited)
        }

        val editedUri = edited.toUri().toString()
        assertEquals(listOf("One", "", "Three"), manager.stripText(editedUri))
        safeOpenPdf(editedUri, null).use { document ->
            val renderer = PDFRenderer(document)
            for (index in pageTexts.indices) {
                val bitmap = renderer.renderImage(index)
                try {
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    val ink = pixels.count { it != Color.WHITE }
                    if (index == 1) assertEquals(0, ink) else assertTrue(ink > 10)
                } finally {
                    bitmap.recycle()
                }
            }
        }
    }

    @Test
    fun pageOperationsKeepRequestedOrderAndRotation() = runBlocking {
        val split = manager.splitPdf(uri, listOf(0, 2))
        assertEquals(listOf("One", "Three"), manager.stripText(split))

        val reversed = manager.rearrangePdf(uri, listOf(2, 1, 0))
        assertEquals(pageTexts.reversed(), manager.stripText(reversed))

        val merged = manager.mergePdfs(listOf(split, reversed))
        assertEquals(listOf("One", "Three", "Three", "Two", "One"), manager.stripText(merged))

        val removed = manager.removePdfPages(merged, listOf(0, 2, 4))
        assertEquals(listOf("Three", "Two"), manager.stripText(removed))

        val rotated = manager.rotatePdf(removed, listOf(90, 270))
        safeOpenPdf(rotated, null).use { document ->
            assertEquals(listOf(90, 270), document.pages.map { it.rotation })
        }
    }

    @Test
    fun repairKeepsMetadataAndClearingItPreservesText() = runBlocking {
        val metadata = PdfMetadata(title = "Проверка", author = "Toolbox")
        val changed = manager.changePdfMetadata(uri, metadata)
        val repaired = manager.repairPdf(changed)
        val actual = manager.getPdfMetadata(repaired)
        assertEquals(metadata.title, actual.title)
        assertEquals(metadata.author, actual.author)

        val cleared = manager.changePdfMetadata(repaired, null)
        assertNull(manager.getPdfMetadata(cleared).author)
        assertEquals(pageTexts, manager.stripText(cleared))
    }

    @Test
    fun protectedPdfRejectsWrongPasswordAndCanBeSavedWithoutProtection() = runBlocking {
        val protectedUri = manager.protectPdf(uri, "secret")
        assertEquals(
            PdfCheckResult.Protected.NeedsPassword,
            manager.checkPdf(protectedUri, "wrong")
        )

        val result = manager.checkPdf(protectedUri, "secret") as PdfCheckResult.Protected.Unlocked
        val unlocked = manager.unlockPdf(result.decryptedUri)
        assertEquals(pageTexts, manager.stripText(unlocked))
        safeOpenPdf(unlocked, null).use {
            assertFalse(it.isEncrypted)
        }
    }

    @Test
    fun mergingTheSameContentUriTwiceKeepsBothCopies() = runBlocking {
        val contentUri = FileProvider.getUriForFile(
            context,
            context.getString(R.string.file_provider),
            input
        ).toString()
        val middle = manager.splitPdf(uri, listOf(1))
        val merged = manager.mergePdfs(listOf(contentUri, middle, contentUri))
        assertEquals(pageTexts + "Two" + pageTexts, manager.stripText(merged))
    }

    @Test
    fun aBrokenInputDoesNotLeavePartialPagesInTheNextMerge() = runBlocking {
        val broken = File(directory, "broken.pdf").apply { writeText("Not a PDF") }
        val error = runCatching {
            manager.mergePdfs(listOf(uri, broken.toUri().toString(), uri))
        }.exceptionOrNull()
        assertTrue(generateSequence(error) { it.cause }.any { it is IOException })

        val retry = manager.mergePdfs(listOf(uri, uri))
        assertEquals(pageTexts + pageTexts, manager.stripText(retry))
    }

    @Test
    fun numberingAfterReorderingUsesTheNewPageCount() = runBlocking {
        val reordered = manager.rearrangePdf(uri, listOf(2, 0))
        val numbered = manager.addPageNumbers(
            uri = reordered,
            params = PdfPageNumbersParams(labelFormat = "Стр. {n} / {total}")
        )
        val pages = manager.stripText(numbered)
        assertEquals(listOf("Three\nСтр. 1 / 2", "One\nСтр. 2 / 2"), pages)
    }

    @Test
    fun croppingARotatedPageUsesVisibleCoordinatesAndLeavesOtherPagesAlone() = runBlocking {
        val rotated = manager.rotatePdf(uri, listOf(0, 90, 0))
        val cropped = manager.cropPdf(
            uri = rotated,
            params = PdfCropParams(
                pages = listOf(1),
                rect = RectModel(left = 0.25f, top = 0f, right = 0.75f, bottom = 1f)
            )
        )
        safeOpenPdf(cropped, null).use { document ->
            val page = document.getPage(1)
            assertEquals(90, page.rotation)
            assertEquals(page.mediaBox.width, page.cropBox.width, 0.01f)
            assertEquals(page.mediaBox.height / 4, page.cropBox.lowerLeftY, 0.01f)
            assertEquals(page.mediaBox.height / 2, page.cropBox.height, 0.01f)
            for (index in listOf(0, 2)) {
                val other = document.getPage(index)
                assertEquals(other.mediaBox.height, other.cropBox.height, 0.01f)
            }
        }
    }

    @Test
    fun resizingPageMovesTheLinkWithItsText() = runBlocking {
        val source = File(directory, "linked.pdf")
        safeOpenPdf(uri, null).use { document ->
            val page = document.getPage(0)
            page.annotations = listOf(PDAnnotationLink().apply {
                rectangle = PDRectangle(50f, 700f, 60f, 24f)
            })
            document.save(source)
        }
        val resized = manager.resizePdfPages(
            uri = source.toUri().toString(),
            params = PdfResizeParams(pageSize = PageSize(306, 396, null))
        )
        assertEquals(pageTexts, manager.stripText(resized))
        safeOpenPdf(resized, null).use { document ->
            val page = document.getPage(0)
            assertEquals(306f, page.mediaBox.width, 0.01f)
            assertEquals(396f, page.cropBox.height, 0.01f)
            val link = page.annotations.single().rectangle
            assertEquals(25f, link.lowerLeftX, 0.01f)
            assertEquals(350f, link.lowerLeftY, 0.01f)
            assertEquals(30f, link.width, 0.01f)
            assertEquals(12f, link.height, 0.01f)
        }
    }

    @Test
    fun sanitizeRemovesMetadataAndScriptsButKeepsRequestedNotes() = runBlocking {
        val source = File(directory, "notes.pdf")
        safeOpenPdf(uri, null).use { document ->
            document.documentInformation.author = "Author"
            document.documentCatalog.openAction = PDActionJavaScript("void 0")
            document.getPage(0).annotations = listOf(PDAnnotationText().apply {
                rectangle = PDRectangle(24f, 24f)
                contents = "Keep me"
            })
            document.save(source)
        }

        val original = source.readBytes()
        val sanitized = manager.sanitizePdf(
            uri = source.toUri().toString(),
            params = PdfSanitizeParams(annotations = false)
        )
        safeOpenPdf(sanitized, null).use { document ->
            assertNull(document.documentInformation.author)
            assertNull(document.documentCatalog.openAction)
            assertEquals("Keep me", document.getPage(0).annotations.single().contents)
        }
        assertEquals(pageTexts, manager.stripText(sanitized))
        assertArrayEquals(original, source.readBytes())
    }

    @Test
    fun removingLinksOnlyAffectsSelectedPagesAndKeepsNotes() = runBlocking {
        val source = File(directory, "links.pdf")
        safeOpenPdf(uri, null).use { document ->
            for (page in document.pages) {
                page.annotations = listOf(
                    PDAnnotationLink().apply {
                        rectangle = PDRectangle(50f, 700f, 60f, 24f)
                        action = PDActionURI().apply { this.uri = "https://example.com" }
                    },
                    PDAnnotationText().apply {
                        rectangle = PDRectangle(24f, 24f)
                        contents = "Note"
                    }
                )
            }
            document.save(source)
        }

        val original = source.readBytes()
        val edited = manager.removeAnnotations(
            uri = source.toUri().toString(),
            params = PdfRemoveAnnotationParams(
                pages = listOf(1),
                types = setOf(PdfAnnotationType.Link)
            )
        )
        safeOpenPdf(edited, null).use { document ->
            val links = document.pages.map { page ->
                page.annotations.count { it is PDAnnotationLink }
            }
            assertEquals(listOf(1, 0, 1), links)
            document.pages.forEach { page ->
                val note = page.annotations.filterIsInstance<PDAnnotationText>().single()
                assertEquals("Note", note.contents)
            }
        }
        assertEquals(pageTexts, manager.stripText(edited))
        assertArrayEquals(original, source.readBytes())
    }

    @Test
    fun exportingPagesRendersMissingFieldAppearancesOnlyWithAnnotations() = runBlocking {
        val source = File(directory, "field.pdf")
        PDDocument().use { document ->
            val page = PDPage(PDRectangle(120f, 48f)).apply { userUnit = 2f }
            document.addPage(page)
            val form = PDAcroForm(document)
            document.documentCatalog.acroForm = form
            val resources = PDResources()
            val font = resources.add(PDType1Font(Standard14Fonts.FontName.HELVETICA))
            form.defaultResources = resources
            form.defaultAppearance = "/${font.name} 12 Tf 0 g"
            val field = PDTextField(form).apply { partialName = "Name" }
            form.fields.add(field)
            val widget = field.widgets.single()
            widget.page = page
            widget.rectangle = PDRectangle(10f, 10f, 100f, 28f)
            page.annotations = listOf(widget)
            form.needAppearances = true
            field.cosObject.setString(COSName.V, "Malik")
            document.save(source)
        }

        suspend fun hasText(includeAnnotations: Boolean): Boolean {
            val result = manager.extractPages(
                uri = source.toUri().toString(),
                params = PdfExtractPagesParams(
                    mode = PdfPageRenderMode.Color,
                    includeAnnotations = includeAnnotations
                )
            ).filterIsInstance<ExtractPagesAction.Progress>().single()
            val bitmap = result.image as Bitmap
            assertEquals(240, bitmap.width)
            assertEquals(96, bitmap.height)
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            bitmap.recycle()
            return pixels.any { it != Color.WHITE }
        }

        assertTrue(hasText(includeAnnotations = true))
        assertFalse(hasText(includeAnnotations = false))
    }

    @Test
    fun flattenRemovesInteractiveAnnotationsAndKeepsPageContentVisible() = runBlocking {
        val source = File(directory, "annotated.pdf")
        safeOpenPdf(uri, null).use { document ->
            document.getPage(0).annotations = listOf(PDAnnotationText().apply {
                rectangle = PDRectangle(24f, 24f)
                contents = "Note"
            })
            document.save(source)
        }

        val original = source.readBytes()
        val flattened = manager.flattenPdf(source.toUri().toString(), quality = 0.5f)
        assertEquals(List(pageTexts.size) { "" }, manager.stripText(flattened))
        safeOpenPdf(flattened, null).use { document ->
            assertEquals(pageTexts.size, document.numberOfPages)
            assertTrue(document.pages.all { it.annotations.isEmpty() })
            val bitmap = PDFRenderer(document).renderImage(0)
            try {
                val height = bitmap.height / 2
                val pixels = IntArray(bitmap.width * height)
                bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, height)
                assertTrue(pixels.count { Color.red(it) < 128 } > 10)
            } finally {
                bitmap.recycle()
            }
        }
        assertArrayEquals(original, source.readBytes())
    }

    @Test
    fun flattenAndPrintKeepHighlightsOnRotatedCroppedPages() = runBlocking {
        val source = File(directory, "highlighted.pdf")
        PDDocument().use { document ->
            val page = PDPage(PDRectangle(400f, 500f)).apply {
                cropBox = PDRectangle(50f, 100f, 100f, 200f)
                rotation = 90
            }
            document.addPage(page)
            page.annotations = listOf(PDAnnotationHighlight().apply {
                isPrinted = true
                rectangle = PDRectangle(70f, 140f, 30f, 20f)
                quadPoints = floatArrayOf(70f, 160f, 100f, 160f, 70f, 140f, 100f, 140f)
                color = PDColor(floatArrayOf(1f, 1f, 0f), PDDeviceRGB.INSTANCE)
                constructAppearances(document)
            })
            document.save(source)
        }

        val inputUri = source.toUri().toString()
        listOf(
            manager.flattenPdf(
                uri = inputUri,
                quality = 1f
            ),
            manager.printPdf(
                uri = inputUri,
                params = PrintPdfParams()
            ),
            manager.printPdf(
                uri = inputUri,
                params = PrintPdfParams(
                    quality = 1f,
                    rasterize = true
                )
            )
        ).forEach { output ->
            safeOpenPdf(output, null).use { document ->
                assertTrue(document.getPage(0).annotations.isEmpty())
                val image = PDFRenderer(document).renderImage(0)
                assertEquals(200, image.width)
                assertEquals(100, image.height)
                assertEquals(Color.YELLOW, image.getPixel(50, 35))
            }
        }
    }

    @Test
    fun losslessCompressionNeverEnlargesTheDocumentOrChangesTheSource() = runBlocking {
        val original = input.readBytes()
        val output = manager.compressPdf(
            uri = uri,
            quality = 1f,
            lossless = true
        )
        val compressed = output.toUri().toFile().readBytes()
        assertTrue(compressed.size <= original.size)
        if (compressed.size == original.size) assertArrayEquals(original, compressed)
        assertArrayEquals(original, input.readBytes())
        assertEquals(pageTexts, manager.stripText(output))
    }

    @Test
    fun compressionReencodesTheRasterAndPreservesTextAndColor() = runBlocking {
        val source = File(directory, "color.pdf")
        val random = Random(42)
        val pixels = IntArray(128 * 96) {
            Color.rgb(random.nextInt(200, 256), random.nextInt(60), random.nextInt(60))
        }
        val bitmap = Bitmap.createBitmap(pixels, 128, 96, Bitmap.Config.ARGB_8888)
        val originalSize = safeOpenPdf(uri, null).use { document ->
            val image = LosslessFactory.createFromImage(document, bitmap)
            document.writePage(document.getPage(0)) { drawImage(image, 40f, 40f) }
            document.save(source)
            image.cosObject.length
        }
        bitmap.recycle()

        val compressed = manager.compressPdf(source.toUri().toString(), quality = 0.5f)
        assertEquals(pageTexts, manager.stripText(compressed))
        safeOpenPdf(compressed, null).use { document ->
            val image = document.getAllImages().single() as PDImageXObject
            assertEquals(COSName.DCT_DECODE, image.cosObject.getItem(COSName.FILTER))
            assertTrue(image.cosObject.length < originalSize)
            val result = image.image
            try {
                assertEquals(128, result.width)
                assertEquals(96, result.height)
                val color = result.getPixel(64, 48)
                assertTrue(Color.red(color) > 160 && Color.green(color) < 100 && Color.blue(color) < 100)
            } finally {
                result.recycle()
            }
        }
    }

    @Test
    fun grayscaleRemovesColorAndKeepsTheTwoShadesDistinct() = runBlocking {
        val source = File(directory, "two-shades.pdf")
        val pixels = IntArray(64 * 32) {
            if (it % 64 < 32) Color.rgb(20, 30, 130) else Color.rgb(240, 220, 100)
        }
        val bitmap = Bitmap.createBitmap(pixels, 64, 32, Bitmap.Config.ARGB_8888)
        safeOpenPdf(uri, null).use { document ->
            val image = LosslessFactory.createFromImage(document, bitmap)
            document.writePage(document.getPage(1)) { drawImage(image, 40f, 40f) }
            document.save(source)
        }
        bitmap.recycle()

        val grayscale = manager.convertToGrayscale(source.toUri().toString())
        assertEquals(pageTexts, manager.stripText(grayscale))
        safeOpenPdf(grayscale, null).use { document ->
            val result = document.getAllImages().single().image
            try {
                val dark = result.getPixel(16, 16)
                val light = result.getPixel(48, 16)
                for (color in listOf(dark, light)) {
                    val channels = listOf(Color.red(color), Color.green(color), Color.blue(color))
                    assertTrue(channels.max() - channels.min() <= 5)
                }
                assertTrue(Color.red(light) - Color.red(dark) > 40)
            } finally {
                result.recycle()
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T> dependency(
        crossinline invoke: (String, Array<out Any?>) -> Any? = { name, _ -> error("Unexpected call: $name") }
    ): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java)
    ) { _, method, args ->
        invoke(method.name, args ?: emptyArray())
    } as T
}