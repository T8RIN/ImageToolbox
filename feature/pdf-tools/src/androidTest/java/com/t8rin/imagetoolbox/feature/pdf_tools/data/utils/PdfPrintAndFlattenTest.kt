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

package com.t8rin.imagetoolbox.feature.pdf_tools.data.utils

import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PrintPdfParams
import com.tom_roush.pdfbox.Loader
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDAppearanceContentStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.font.Standard14Fonts
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationFreeText
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationHighlight
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class PdfPrintAndFlattenTest {

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @Test
    fun rotatedCropBoxKeepsItsContentAndSize() = runBlocking {
        for (rotation in listOf(0, 90, 180, 270)) {
            PDDocument().use { source ->
                val page = PDPage(PDRectangle(400f, 500f)).apply {
                    cropBox = PDRectangle(50f, 100f, 100f, 200f)
                    this.rotation = rotation
                }
                source.createPage(page) {
                    setNonStrokingColor(1f, 0f, 0f)
                    addRect(50f, 100f, 40f, 40f)
                    fill()
                }
                PDDocument().use { target ->
                    target.printPages(
                        source = source,
                        params = PrintPdfParams()
                    )
                    val image = PDFRenderer(target).renderImage(0)
                    assertEquals(if (rotation % 180 == 0) 100 else 200, image.width)
                    assertEquals(if (rotation % 180 == 0) 200 else 100, image.height)
                    val x = if (rotation == 0 || rotation == 90) 20 else image.width - 20
                    val y = if (rotation == 0 || rotation == 270) image.height - 20 else 20
                    assertEquals(Color.RED, image.getPixel(x, y))
                }
            }
        }
    }

    @Test
    fun printKeepsPhysicalSizeAndPlacementWithCustomUserUnit() = runBlocking {
        PDDocument().use { source ->
            val page = PDPage(PDRectangle(400f, 500f)).apply {
                cropBox = PDRectangle(50f, 100f, 100f, 150f)
                rotation = 90
                userUnit = 2f
            }
            source.createPage(page) {
                setNonStrokingColor(1f, 0f, 0f)
                addRect(60f, 120f, 10f, 10f)
                fill()
            }
            PDDocument().use { target ->
                target.printPages(
                    source = source,
                    params = PrintPdfParams()
                )
                val image = PDFRenderer(target).renderImage(0)
                assertEquals(300, image.width)
                assertEquals(200, image.height)
                assertEquals(Color.RED, image.getPixel(50, 30))
                image.recycle()
            }
        }
    }

    @Test
    fun printAndFlattenRespectWidgetAndAnnotationVisibilityAndAppearanceOrigin() = runBlocking {
        PDDocument().use { document ->
            val page = PDPage(PDRectangle(240f, 240f))
            document.addPage(page)
            val form = PDAcroForm(document)
            document.documentCatalog.acroForm = form

            fun widget(name: String): PDAnnotationWidget {
                val field = PDTextField(form).apply { partialName = name }
                form.fields.add(field)
                return field.widgets.single()
            }

            fun mark(
                annotation: PDAnnotation,
                x: Float,
                y: Float,
                print: Boolean
            ): PDAnnotation {
                annotation.page = page
                annotation.isPrinted = print
                annotation.isNoView = print
                annotation.rectangle = PDRectangle(x, y, 100f, 40f)
                val stream = PDAppearanceStream(document).apply {
                    bBox = PDRectangle(10f, 20f, 50f, 20f)
                    resources = PDResources()
                }
                PDAppearanceContentStream(stream).use {
                    it.setNonStrokingColor(1f, 0f, 0f)
                    it.addRect(10f, 20f, 50f, 20f)
                    it.fill()
                }
                annotation.appearance =
                    PDAppearanceDictionary().apply { setNormalAppearance(stream) }
                return annotation
            }

            page.annotations = listOf(
                mark(
                    annotation = widget("Display"),
                    x = 10f,
                    y = 30f,
                    print = false
                ),
                mark(
                    annotation = widget("Print"),
                    x = 10f,
                    y = 110f,
                    print = true
                ),
                mark(
                    annotation = PDAnnotationFreeText(),
                    x = 130f,
                    y = 30f,
                    print = false
                ),
                mark(
                    annotation = PDAnnotationFreeText(),
                    x = 130f,
                    y = 110f,
                    print = true
                )
            )
            val bytes = ByteArrayOutputStream()
            document.save(bytes)
            PDDocument().use { target ->
                Loader.loadPDF(bytes.toByteArray()).use { source ->
                    target.printPages(
                        source = source,
                        params = PrintPdfParams()
                    )
                }
                val image = PDFRenderer(target).renderImage(0)
                for (x in listOf(15, 135)) {
                    assertEquals(Color.WHITE, image.getPixel(x, 205))
                    assertEquals(Color.RED, image.getPixel(x, 125))
                }
                image.recycle()
            }
            document.flattenForms()
            document.flattenAnnotations(page)
            assertTrue(page.annotations.none { it is PDAnnotationWidget })
            val image = PDFRenderer(document).renderImage(0)
            for (x in listOf(15, 135)) {
                assertEquals(Color.RED, image.getPixel(x, 205))
                assertEquals(Color.WHITE, image.getPixel(x, 125))
            }
            image.recycle()
        }
    }

    @Test
    fun bookletPadsAndOrdersSheetsWithSelectableText() = runBlocking {
        PDDocument().use { source ->
            val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
            repeat(5) { index ->
                source.createPage(PDPage(PDRectangle(200f, 300f))) {
                    beginText()
                    setFont(font, 16f)
                    newLineAtOffset(50f, 150f)
                    showText("Page${index + 1}")
                    endText()
                }
            }
            val bytes = ByteArrayOutputStream()
            PDDocument().use { target ->
                target.printPages(
                    source = source,
                    params = PrintPdfParams(booklet = true)
                )
                target.save(bytes)
            }
            Loader.loadPDF(bytes.toByteArray()).use { printed ->
                assertEquals(4, printed.numberOfPages)
                val text = PDFTextStripper().getText(printed)
                assertEquals(
                    listOf("Page1", "Page2", "Page3", "Page4", "Page5"),
                    Regex("Page[0-9]").findAll(text).map { it.value }.toList()
                )
                assertEquals(
                    listOf(listOf(7, 0), listOf(1, 6), listOf(5, 2), listOf(3, 4)),
                    PrintPdfParams(booklet = true).sheetPages(5)
                )
            }
        }
    }

    @Test
    fun flatteningMarksPreservesLinksAndFieldsUntilFormsAreFlattened() {
        PDDocument().use { document ->
            val page = PDPage(PDRectangle(200f, 300f))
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
            widget.rectangle = PDRectangle(20f, 150f, 100f, 30f)
            val highlight = PDAnnotationHighlight().apply {
                rectangle = PDRectangle(20f, 100f, 80f, 20f)
                quadPoints = floatArrayOf(20f, 120f, 100f, 120f, 20f, 100f, 100f, 100f)
                color = PDColor(floatArrayOf(1f, 1f, 0f), PDDeviceRGB.INSTANCE)
            }
            page.annotations = listOf(widget, highlight, PDAnnotationLink().apply {
                rectangle = PDRectangle(10f, 10f, 10f, 10f)
            })
            field.value = "Malik"
            document.flattenAnnotations(page)
            assertTrue(page.annotations.any { it is PDAnnotationWidget })
            assertTrue(page.annotations.none { it is PDAnnotationHighlight })
            assertEquals("Malik", form.getField("Name").valueAsString)

            document.flattenForms()
            assertTrue(page.annotations.single() is PDAnnotationLink)
            assertTrue(PDFTextStripper().getText(document).contains("Malik"))
            val image = PDFRenderer(document).renderImage(0)
            assertEquals(Color.YELLOW, image.getPixel(50, 190))
        }
    }
}