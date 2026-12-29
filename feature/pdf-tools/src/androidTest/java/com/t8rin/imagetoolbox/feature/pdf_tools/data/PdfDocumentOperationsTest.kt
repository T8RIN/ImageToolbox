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
import androidx.core.graphics.get
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.data.saving.io.StreamWriteable
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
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
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfFlattenMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupPage
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMetadata
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageEdits
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageNumbersParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfRemoveAnnotationParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfResizeParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfSanitizeParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PrintPdfParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.createPoints
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isArrow
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isFreehand
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.isPdfPolygon
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSArray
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
import com.tom_roush.pdfbox.pdmodel.graphics.optionalcontent.PDOptionalContentGroup
import com.tom_roush.pdfbox.pdmodel.graphics.optionalcontent.PDOptionalContentMembershipDictionary
import com.tom_roush.pdfbox.pdmodel.graphics.optionalcontent.PDOptionalContentProperties
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionJavaScript
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationFreeText
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationHighlight
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationPopup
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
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
    private val helper = AndroidPdfHelper(
        context = context,
        appScope = scope,
        shareProvider = shareProvider,
        imageGetter = dependency(),
        imageScaler = dependency(),
        dispatchersHolder = dispatchers
    )
    private val manager = AndroidPdfManager(
        context = context,
        shareProvider = shareProvider,
        imageGetter = dependency(),
        helper = helper,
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
    fun markupKeepsOriginalTextAndCanBeRemovedAfterReopening() = runBlocking {
        val page = manager.getMarkupPage(
            uri = uri,
            index = 0,
            removed = emptySet()
        )
        (page.image as Bitmap).recycle()
        assertEquals(3, page.pageCount)
        val word = page.words.single().bounds
        assertTrue(OffsetModel(60f, 85f) in word)
        val paths = DrawPathMode.entries.filterNot {
            it == DrawPathMode.Free || it is DrawPathMode.FloodFill || it is DrawPathMode.Spray
        }
        val modes = PdfMarkupMode.entries.map { it to DrawPathMode.Free } +
                paths.map { PdfMarkupMode.Draw to it }
        val marks = modes.mapIndexed { index, [mode, pathMode] ->
            val y = 120f + index * 28f
            val start = OffsetModel(50f, y)
            val end = OffsetModel(200f, y + 24f)
            val stroke = if (mode.supportsPath && pathMode.isFreehand) {
                listOf(start, OffsetModel(120f, y + 24f), OffsetModel(190f, y), end)
            } else listOf(start, end)
            PdfMarkup(
                mode = mode,
                pathMode = pathMode,
                color = Color.BLUE,
                size = if (mode == PdfMarkupMode.Text) 16f else 2f,
                points = pathMode.createPoints(stroke = stroke),
                text = if (mode == PdfMarkupMode.Text) "Привет" else "",
                selection = if (mode.usesTextSelection) page.words else emptyList()
            )
        }
        val output = manager.markupPdf(
            uri = uri,
            edits = mapOf(
                0 to PdfPageEdits(added = marks),
                2 to PdfPageEdits(added = marks.take(1))
            )
        )
        assertEquals(pageTexts, manager.stripText(output))
        safeOpenPdf(output, null).use { document ->
            val annotations = document.getPage(0).annotations
            assertEquals(
                mapOf(
                    "Ink" to 4,
                    "Highlight" to 1,
                    "Underline" to 1,
                    "StrikeOut" to 1,
                    "FreeText" to 1,
                    "Line" to 3,
                    "Square" to 2,
                    "Circle" to 2,
                    "Polygon" to 7
                ),
                annotations.groupingBy { it.subtype }.eachCount()
            )
            annotations.forEach {
                assertTrue(it.subtype, it.normalAppearanceStream.cosObject.length > 0)
            }
            val text = annotations.filterIsInstance<PDAnnotationFreeText>().single()
            assertEquals("Привет", text.contents)
            val resources = text.normalAppearanceStream.resources
            val font = resources.getFont(resources.fontNames.single())
            assertTrue(font.isEmbedded)
            assertTrue(font.cosObject.containsKey(COSName.TO_UNICODE))
            assertTrue(document.getPage(1).annotations.isEmpty())
            assertEquals(1, document.getPage(2).annotations.size)
        }
        val reopened = manager.getMarkupPage(
            uri = output,
            index = 0,
            removed = setOf(0)
        )
        (reopened.image as Bitmap).recycle()
        assertEquals(marks.indices.drop(1), reopened.annotations.map { it.index })
        reopened.annotations.forEach { annotation ->
            val mark = marks[annotation.index]
            val mode = if (mark.mode == PdfMarkupMode.Marker) PdfMarkupMode.Draw else mark.mode
            val pathMode = when (mark.pathMode) {
                is DrawPathMode.PointingArrow, is DrawPathMode.DoublePointingArrow -> DrawPathMode.Free
                is DrawPathMode.OutlinedTriangle, is DrawPathMode.OutlinedStar ->
                    DrawPathMode.OutlinedPolygon()

                DrawPathMode.Lasso, DrawPathMode.Triangle, is DrawPathMode.Star -> DrawPathMode.Polygon()
                else -> mark.pathMode
            }
            assertEquals(mark.mode.name, mode, annotation.mode)
            assertEquals(mark.pathMode.toString(), pathMode, annotation.pathMode)
            if (mode != PdfMarkupMode.Draw) return@forEach
            if (pathMode.isPdfPolygon || pathMode.isArrow ||
                pathMode == DrawPathMode.Free || pathMode == DrawPathMode.Line
            ) {
                assertEquals(mark.pathMode.toString(), mark.paths.size, annotation.paths.size)
                mark.paths.forEachIndexed { pathIndex, points ->
                    val path = annotation.paths[pathIndex]
                    assertEquals(points.size, path.size)
                    points.forEachIndexed { index, point ->
                        assertEquals(point.x, path[index].x, 0.001f)
                        assertEquals(point.y, path[index].y, 0.001f)
                    }
                }
            }
        }
        val text = reopened.annotations.single { it.mode == PdfMarkupMode.Text }
        assertEquals(Color.BLUE, text.color)
        assertEquals(16f, text.size, 0.01f)
        val edited = marks[text.index].copy(
            text = "Изменено",
            sourceIndex = text.index
        )
        val erased = manager.markupPdf(
            uri = output,
            edits = mapOf(
                0 to PdfPageEdits(
                    added = listOf(edited),
                    removed = setOf(0, text.index)
                )
            )
        )
        safeOpenPdf(erased, null).use { document ->
            val annotations = document.getPage(0).annotations
            assertEquals(marks.size - 1, annotations.size)
            assertEquals("Изменено", annotations[text.index - 1].contents)
            assertEquals(1, document.getPage(2).annotations.size)
        }
        val flattened = manager.flattenPdf(
            uri = erased,
            quality = 1f,
            mode = PdfFlattenMode.Annotations
        )
        assertTrue(manager.stripText(flattened).first().contains("Изменено"))
    }

    @Test
    fun systemPreviewShowsMarkupAndKeepsTheSavedPdfEditable() = runBlocking {
        assertEquals(uri, manager.getPdfPreview(uri))
        val page = manager.getMarkupPage(
            uri = uri,
            index = 0,
            removed = emptySet()
        )
        (page.image as Bitmap).recycle()
        val stroke = PdfMarkup(
            mode = PdfMarkupMode.Draw,
            color = Color.RED,
            size = 6f,
            points = listOf(OffsetModel(50f, 120f), OffsetModel(110f, 120f))
        )
        val marks = listOf(
            stroke,
            stroke.copy(
                mode = PdfMarkupMode.Underline,
                selection = page.words
            ),
            stroke.copy(
                pathMode = DrawPathMode.OutlinedRect(),
                points = listOf(OffsetModel(50f, 160f), OffsetModel(110f, 180f))
            )
        )
        val saved = manager.markupPdf(
            uri = uri,
            edits = mapOf(0 to PdfPageEdits(added = marks))
        )
        val preview = manager.getPdfPreview(saved)
        assertTrue(preview != saved)
        assertEquals(pageTexts, manager.stripText(preview))
        val result = manager.extractPages(
            uri = preview,
            params = PdfExtractPagesParams(
                pages = listOf(0),
                mode = PdfPageRenderMode.System
            )
        ).filterIsInstance<ExtractPagesAction.Progress>().single()
        val image = result.image as Bitmap
        assertEquals(Color.RED, image[80, 120])
        assertTrue((75..100).any { y ->
            val pixel = image[60, y]
            Color.red(pixel) > Color.green(pixel)
        })
        assertEquals(Color.RED, image[80, 162])
        image.recycle()

        val reopened = manager.getMarkupPage(
            uri = saved,
            index = 0,
            removed = emptySet()
        )
        (reopened.image as Bitmap).recycle()
        assertEquals(marks.map { it.mode }, reopened.annotations.map { it.mode })
        assertEquals(marks.map { it.pathMode }, reopened.annotations.map { it.pathMode })
    }

    @Test
    fun addingMarkupPreservesImportedNotesPopupsAndReplies() = runBlocking {
        val source = File(directory, "notes.pdf")
        safeOpenPdf(uri, null).use { document ->
            val note = PDAnnotationText().apply {
                rectangle = PDRectangle(100f, 200f, 32f, 24f)
                color = PDColor(floatArrayOf(0f, 1f, 0f), PDDeviceRGB.INSTANCE)
                name = PDAnnotationText.NAME_COMMENT
                titlePopup = "Malik"
                contents = "До"
                isPrinted = false
                isNoZoom = true
                constructAppearances(document)
            }
            val popup = PDAnnotationPopup().apply {
                parent = note
                rectangle = PDRectangle(120f, 200f, 150f, 80f)
            }
            note.popup = popup
            val reply = PDAnnotationText().apply {
                rectangle = PDRectangle(140f, 200f, 20f, 20f)
                contents = "Ответ"
                inReplyTo = note
                replyType = PDAnnotationMarkup.RT_REPLY
            }
            val nested = PDAnnotationText().apply {
                rectangle = PDRectangle(160f, 200f, 20f, 20f)
                contents = "Уточнение"
                inReplyTo = reply
            }
            document.getPage(0).annotations = listOf(note, popup, reply, nested)
            document.save(source)
        }
        val stroke = PdfMarkup(
            mode = PdfMarkupMode.Draw,
            color = Color.RED,
            size = 2f,
            points = listOf(OffsetModel(50f, 120f), OffsetModel(110f, 120f))
        )
        val output = manager.markupPdf(
            uri = source.toUri().toString(),
            edits = mapOf(0 to PdfPageEdits(added = listOf(stroke)))
        )
        safeOpenPdf(output, null).use { document ->
            val annotations = document.getPage(0).annotations
            val note = annotations[0] as PDAnnotationText
            val popup = annotations[1] as PDAnnotationPopup
            val reply = annotations[2] as PDAnnotationText
            val nested = annotations[3] as PDAnnotationText
            assertEquals("До", note.contents)
            assertEquals("Malik", note.titlePopup)
            assertEquals(PDAnnotationText.NAME_COMMENT, note.name)
            assertFalse(note.isPrinted)
            assertTrue(note.isNoZoom)
            assertEquals(Color.GREEN, Color.BLACK or note.color.toRGB())
            assertEquals(popup.cosObject, note.popup.cosObject)
            assertEquals(note.cosObject, popup.parent.cosObject)
            assertEquals("Ответ", reply.contents)
            assertEquals(note.cosObject, reply.inReplyTo.cosObject)
            assertEquals("Уточнение", nested.contents)
            assertEquals(reply.cosObject, nested.inReplyTo.cosObject)
        }
        val reopened = manager.getMarkupPage(
            uri = output,
            index = 0,
            removed = emptySet()
        )
        val image = reopened.image as Bitmap
        assertTrue((200 until 264).any { x -> image[x, 1144] == Color.GREEN })
        image.recycle()
        val annotation = reopened.annotations.single()
        assertEquals(PdfMarkupMode.Draw, annotation.mode)
        assertEquals(4, annotation.index)
    }

    @Test
    fun markupOnlyTargetsRenderedLayersAndKeepsOriginalIndices() = runBlocking {
        val source = File(directory, "layers.pdf")
        PDDocument().use { document ->
            val page = PDPage(PDRectangle(200f, 80f))
            document.addPage(page)
            val shown = PDOptionalContentGroup("Shown")
            val hidden = PDOptionalContentGroup("Hidden")
            document.documentCatalog.ocProperties = PDOptionalContentProperties().apply {
                addGroup(shown)
                addGroup(hidden)
                setGroupEnabled(hidden, false)
            }
            val allOn = PDOptionalContentMembershipDictionary().apply {
                setOCGs(listOf(shown, hidden))
                visibilityPolicy = COSName.ALL_ON
            }
            val anyOff = PDOptionalContentMembershipDictionary().apply {
                setOCGs(listOf(shown, hidden))
                visibilityPolicy = COSName.ANY_OFF
            }
            val notShown = PDOptionalContentMembershipDictionary().apply {
                cosObject.setItem(COSName.VE, COSArray().apply {
                    add(COSName.getPDFName("Not"))
                    add(shown)
                })
            }
            page.annotations =
                listOf(shown, hidden, allOn, anyOff, notShown).mapIndexed { index, layer ->
                    val x = 10f + index * 40f
                    PDAnnotationHighlight().apply {
                        rectangle = PDRectangle(x, 30f, 20f, 20f)
                        quadPoints = floatArrayOf(x, 50f, x + 20f, 50f, x, 30f, x + 20f, 30f)
                        color = PDColor(floatArrayOf(1f, 1f, 0f), PDDeviceRGB.INSTANCE)
                        optionalContent = layer
                        constructAppearances(document)
                    }
                }
            document.save(source)
        }
        val page = manager.getMarkupPage(
            uri = source.toUri().toString(),
            index = 0,
            removed = setOf(0)
        )
        val image = page.image as Bitmap
        assertEquals(listOf(3), page.annotations.map { it.index })
        for (index in 0..4) {
            val expected = if (index == 3) Color.YELLOW else Color.WHITE
            assertEquals(expected, image[40 + index * 80, 80])
        }
        image.recycle()
    }

    private fun blankPages(rotations: List<Int>): String {
        val source = File(directory, "rotations.pdf")
        PDDocument().use { document ->
            rotations.forEach { angle ->
                val page = PDPage().apply {
                    cropBox = PDRectangle(40f, 60f, 200f, 300f)
                    rotation = angle
                }
                document.addPage(page)
            }
            document.save(source)
        }
        return source.toUri().toString()
    }

    @Test
    fun markupOnRotatedCroppedPagesMatchesThePreviewCoordinates() = runBlocking {
        val rotations = listOf(0, 90, 180, 270)
        val stroke = PdfMarkup(
            mode = PdfMarkupMode.Draw,
            color = Color.RED,
            size = 6f,
            points = listOf(OffsetModel(10f, 45f), OffsetModel(90f, 45f))
        )
        val dot = stroke.copy(points = List(2) { OffsetModel(120f, 45f) })
        val marker = stroke.copy(
            mode = PdfMarkupMode.Marker,
            color = Color.argb(115, 255, 0, 0),
            size = 16f,
            points = listOf(OffsetModel(20f, 25f), OffsetModel(120f, 25f))
        )
        val text = PdfMarkup(
            mode = PdfMarkupMode.Text,
            color = Color.BLUE,
            size = 16f,
            points = listOf(OffsetModel(10f, 70f), OffsetModel(150f, 100f)),
            text = "Привет"
        )
        val output = manager.markupPdf(
            uri = blankPages(rotations),
            edits = rotations.indices.associateWith {
                PdfPageEdits(added = listOf(stroke, text, dot, marker))
            }
        )
        safeOpenPdf(output, null).use { document ->
            val renderer = PDFRenderer(document)
            rotations.indices.forEach { index ->
                val image = renderer.renderImage(index)
                assertEquals("Rotation ${rotations[index]}", Color.RED, image[50, 45])
                assertEquals("Rotation ${rotations[index]}", Color.RED, image[120, 45])
                assertTrue(Color.green(image[15, 25]) in 135..145)
                assertEquals(image[15, 25], image[13, 18])
                val pixels = IntArray(50 * 24)
                image.getPixels(pixels, 0, 50, 10, 70, 50, 24)
                assertTrue("Rotation ${rotations[index]}", pixels.any { Color.red(it) < 128 })
                image.recycle()
            }
        }
        val moved = text.copy(
            points = listOf(OffsetModel(40f, 120f), OffsetModel(180f, 150f)),
            sourceIndex = 1
        )
        val saved = manager.markupPdf(
            uri = output,
            edits = rotations.indices.associateWith {
                PdfPageEdits(
                    added = listOf(moved),
                    removed = setOf(1)
                )
            }
        )
        rotations.forEachIndexed { index, rotation ->
            val page = manager.getMarkupPage(
                uri = saved,
                index = index,
                removed = emptySet()
            )
            val annotation = page.annotations.single { it.mode == PdfMarkupMode.Text }
            assertEquals(moved.bounds, annotation.bounds)
            assertEquals(moved.text, annotation.text)
            assertEquals(moved.color, annotation.color)
            val image = page.image as Bitmap
            val pixels = IntArray(100 * 48)
            image.getPixels(pixels, 0, 100, 20, 140, 100, 48)
            assertTrue("Rotation $rotation", pixels.all { it == Color.WHITE })
            image.getPixels(pixels, 0, 100, 80, 240, 100, 48)
            assertTrue("Rotation $rotation", pixels.any { Color.red(it) < 128 })
            image.recycle()
        }
    }

    @Test
    fun customArrowHeadsKeepTheirAngleAndLengthOnRotatedPages() = runBlocking {
        val modes = listOf(
            DrawPathMode.LinePointingArrow(
                sizeScale = 7f,
                angle = 135f
            ),
            DrawPathMode.DoubleLinePointingArrow(
                sizeScale = 7f,
                angle = 135f
            ),
            DrawPathMode.PointingArrow(
                sizeScale = 7f,
                angle = 135f
            ),
            DrawPathMode.DoublePointingArrow(
                sizeScale = 7f,
                angle = 135f
            )
        )
        val arrows = modes.mapIndexed { index, mode ->
            val y = 25f + index * 50f
            val start = OffsetModel(50f, y)
            val end = OffsetModel(250f, y)
            val stroke = if (mode.isFreehand) {
                listOf(
                    start,
                    OffsetModel(100f, y),
                    OffsetModel(150f, y + 10f),
                    OffsetModel(200f, y),
                    end
                )
            } else listOf(start, end)
            PdfMarkup(
                pathMode = mode,
                color = Color.RED,
                size = 4f,
                points = mode.createPoints(stroke = stroke)
            )
        }
        checkSavedMarkup(
            marks = arrows,
            source = blankPages(listOf(90)),
            checkAnnotations = { annotations ->
                assertEquals(listOf(2, 3, 2, 3), annotations.map { it.paths.size })
                annotations.forEach { arrow ->
                    arrow.paths.drop(1).forEach { assertEquals(3, it.size) }
                }
            }
        ) { image ->
            modes.forEachIndexed { index, mode ->
                val y = 50 + index * 100
                val double = mode is DrawPathMode.DoubleLinePointingArrow ||
                        mode is DrawPathMode.DoublePointingArrow
                val startColor = if (double) Color.RED else Color.WHITE
                for (dy in listOf(-36, 36)) {
                    assertEquals(mode.toString(), Color.RED, image[464, y + dy])
                    assertEquals(mode.toString(), startColor, image[136, y + dy])
                }
                assertEquals(mode.toString(), Color.WHITE, image[480, y + 10])
                assertEquals(mode.toString(), Color.WHITE, image[452, y + 48])
            }
        }
    }

    @Test
    fun thickOutlinesKeepTheirPositionAndIndependentFillsOnRotatedPages() = runBlocking {
        val rectangle = PdfMarkup(
            pathMode = DrawPathMode.OutlinedRect(fillColor = ColorModel(Color.BLUE)),
            color = Color.GREEN,
            size = 20f,
            points = listOf(OffsetModel(30f, 40f), OffsetModel(130f, 160f))
        )
        val oval = rectangle.copy(
            pathMode = DrawPathMode.OutlinedOval(
                fillGradientPalette = GradientPalette.Custom(
                    listOf(ColorModel(Color.RED), ColorModel(Color.BLUE))
                ),
                fillGradientGeometry = GradientGeometry(angle = 90f)
            ),
            points = listOf(OffsetModel(170f, 40f), OffsetModel(270f, 160f))
        )
        checkSavedMarkup(
            marks = listOf(rectangle, oval),
            source = blankPages(listOf(90)),
            checkAnnotations = { annotations ->
                assertEquals(
                    listOf(DrawPathMode.Rect(), DrawPathMode.Oval),
                    annotations.map { it.pathMode }
                )
                assertEquals(listOf(20f, 20f), annotations.map { it.size })
            }
        ) { image ->
            for (x in listOf(60, 340)) {
                assertEquals(Color.WHITE, image[x - 24, 200])
                assertEquals(Color.GREEN, image[x - 14, 200])
                assertEquals(Color.GREEN, image[x + 14, 200])
            }
            assertEquals(Color.BLUE, image[160, 200])
            val top = image[440, 130]
            val bottom = image[440, 270]
            assertTrue(Color.red(top) > Color.blue(top) + 80)
            assertTrue(Color.blue(bottom) > Color.red(bottom) + 80)
            assertEquals(Color.WHITE, image[340, 80])
        }
    }

    @Test
    fun gradientStrokeAndFilledShapeKeepTheirDirectionAfterReopening() = runBlocking {
        val line = PdfMarkup(
            pathMode = DrawPathMode.Line,
            color = Color.GREEN,
            size = 12f,
            points = listOf(OffsetModel(50f, 40f), OffsetModel(250f, 40f)),
            gradientLength = 2f,
            gradientPalette = GradientPalette.Custom(
                listOf(ColorModel(Color.RED), ColorModel(Color.BLUE))
            )
        )
        val rectangle = line.copy(
            pathMode = DrawPathMode.Rect(),
            points = listOf(OffsetModel(50f, 80f), OffsetModel(250f, 160f)),
            gradientGeometry = GradientGeometry(angle = 180f)
        )
        checkSavedMarkup(
            marks = listOf(line, rectangle),
            source = blankPages(listOf(90)),
            checkAnnotations = { annotations ->
                assertEquals(
                    listOf(DrawPathMode.Line, DrawPathMode.Rect()),
                    annotations.map { it.pathMode }
                )
            }
        ) { image ->
            for (pixel in listOf(image[140, 80], image[460, 240])) {
                assertTrue(Color.red(pixel) > Color.blue(pixel) + 80)
            }
            for (pixel in listOf(image[460, 80], image[140, 240])) {
                assertTrue(Color.blue(pixel) > Color.red(pixel) + 80)
            }
        }
    }

    @Test
    fun strikeoutCrossesTheMiddleOfTheSelectedWordInThePdfAndPreview() = runBlocking {
        val page = manager.getMarkupPage(
            uri = uri,
            index = 0,
            removed = emptySet()
        )
        val word = page.words.single()
        val source = page.image as Bitmap
        val glyphRows = (120..210).filter { y ->
            (95..190).any { x -> Color.red(source[x, y]) < 128 }
        }
        source.recycle()
        val middle = (glyphRows.first() + glyphRows.last() + 1) / 2f
        val strikeout = PdfMarkup(
            mode = PdfMarkupMode.Strikeout,
            color = Color.RED,
            size = 2f,
            points = listOf(word.topLeft, word.bottomRight),
            selection = page.words
        )
        checkSavedMarkup(listOf(strikeout)) { image ->
            val bounds = word.bounds
            listOf(bounds.left * 2 + 4, bounds.right * 2 - 4).forEach { x ->
                val rows = (120..210).filter { y ->
                    val pixel = image[x.toInt(), y]
                    Color.red(pixel) - Color.green(pixel) > 128
                }
                assertEquals(middle, (rows.first() + rows.last() + 1) / 2f, 1f)
            }
        }
    }

    @Test
    fun markupOpacitySurvivesReopeningAndAppearsInThePdfAndPreview() = runBlocking {
        val stroke = PdfMarkup(
            mode = PdfMarkupMode.Draw,
            color = Color.argb(64, 255, 0, 0),
            size = 6f,
            points = listOf(OffsetModel(50f, 120f), OffsetModel(110f, 120f))
        )
        val word = PdfMarkupPage.Word(
            topLeft = OffsetModel(50f, 153f),
            topRight = OffsetModel(110f, 153f),
            bottomLeft = OffsetModel(50f, 167f),
            bottomRight = OffsetModel(110f, 167f)
        )
        val strikeout = stroke.copy(
            mode = PdfMarkupMode.Strikeout,
            color = Color.argb(128, 255, 0, 0),
            points = listOf(word.topLeft, word.bottomRight),
            selection = listOf(word)
        )
        val rectangle = stroke.copy(
            mode = PdfMarkupMode.Marker,
            pathMode = DrawPathMode.Rect(),
            color = Color.argb(192, 255, 0, 0),
            points = listOf(OffsetModel(50f, 190f), OffsetModel(110f, 210f))
        )
        val marks = listOf(stroke, strikeout, rectangle)
        checkSavedMarkup(marks) { image ->
            marks.forEach { mark ->
                val center = mark.bounds.center
                val pixel = image[(center.x * 2).toInt(), (center.y * 2).toInt()]
                val expected = 255f - Color.alpha(mark.color)
                assertEquals(255, Color.red(pixel))
                assertEquals(mark.mode.name, expected, Color.green(pixel).toFloat(), 2f)
                assertEquals(mark.mode.name, expected, Color.blue(pixel).toFloat(), 2f)
            }
        }
    }

    private suspend fun checkSavedMarkup(
        marks: List<PdfMarkup>,
        source: String = uri,
        checkAnnotations: (List<PdfMarkupPage.Annotation>) -> Unit = { annotations ->
            assertEquals(marks.map { it.color }, annotations.map { it.color })
        },
        checkImage: (Bitmap) -> Unit
    ) {
        val saved = manager.markupPdf(
            uri = source,
            edits = mapOf(0 to PdfPageEdits(added = marks))
        )
        val reopened = manager.getMarkupPage(
            uri = saved,
            index = 0,
            removed = emptySet()
        )
        val image = reopened.image as Bitmap
        checkImage(image)
        image.recycle()
        checkAnnotations(reopened.annotations)

        val preview = manager.getPdfPreview(saved)
        assertTrue(preview != saved)
        val result = manager.extractPages(
            uri = preview,
            params = PdfExtractPagesParams(
                pages = listOf(0),
                preset = Preset.Percentage(200),
                mode = PdfPageRenderMode.System
            )
        ).filterIsInstance<ExtractPagesAction.Progress>().single()
        val bitmap = result.image as Bitmap
        checkImage(bitmap)
        bitmap.recycle()
    }

    @Test
    fun freeMarkupFollowsTheStrokeOnBlankRotatedPages() = runBlocking {
        val rotations = listOf(0, 90, 180, 270)
        val modes =
            listOf(PdfMarkupMode.Highlight, PdfMarkupMode.Underline, PdfMarkupMode.Strikeout)
        val marks = modes.mapIndexed { index, mode ->
            val y = 30f + index * 50f
            val bottom = y + if (mode == PdfMarkupMode.Underline) 2f else 7f
            val word = PdfMarkupPage.Word(
                topLeft = OffsetModel(10f, bottom - 14f),
                topRight = OffsetModel(130f, bottom + 6f),
                bottomLeft = OffsetModel(10f, bottom),
                bottomRight = OffsetModel(130f, bottom + 20f)
            )
            PdfMarkup(
                mode = mode,
                color = Color.RED,
                size = 2f,
                points = listOf(OffsetModel(10f, y), OffsetModel(130f, y + 20f)),
                selection = listOf(word)
            )
        }
        val output = manager.markupPdf(
            uri = blankPages(rotations),
            edits = rotations.indices.associateWith { PdfPageEdits(added = marks) }
        )
        rotations.forEachIndexed { index, rotation ->
            val page = manager.getMarkupPage(
                uri = output,
                index = index,
                removed = emptySet()
            )
            assertTrue(page.words.isEmpty())
            assertEquals(modes, page.annotations.map { it.mode })
            val image = page.image as Bitmap
            marks.forEachIndexed { i, mark ->
                assertEquals(mark.selection, page.annotations[i].regions)
                val y = 80 + i * 100
                assertTrue("${mark.mode} at $rotation", Color.green(image[140, y]) < 255)
                assertEquals(Color.WHITE, image[140, y - 20])
                assertEquals(Color.WHITE, image[140, y + 20])
            }
            image.recycle()
        }
    }

    @Test
    fun markupFollowsBothWordsWhenThePageOrTextIsRotated() = runBlocking {
        val source = File(directory, "rotated-words.pdf")
        val horizontal = Matrix.getTranslateInstance(100f, 180f)
        val orientations = listOf(
            90 to horizontal,
            180 to horizontal,
            270 to horizontal,
            0 to Matrix(0f, 1f, -1f, 0f, 100f, 180f),
            0 to Matrix(-1f, 0f, 0f, -1f, 200f, 180f)
        )
        val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)
        PDDocument().use { document ->
            orientations.forEach { [angle, matrix] ->
                val page = PDPage().apply {
                    cropBox = PDRectangle(40f, 60f, 200f, 300f)
                    rotation = angle
                }
                document.addPage(page)
                PDPageContentStream(document, page).use {
                    it.beginText()
                    it.setFont(font, 20f)
                    it.setTextMatrix(matrix)
                    it.showText("One Two")
                    it.endText()
                }
            }
            document.save(source)
        }
        val input = source.toUri().toString()
        val edits = orientations.indices.associateWith { index ->
            val page = manager.getMarkupPage(
                uri = input,
                index = index,
                removed = emptySet()
            )
            (page.image as Bitmap).recycle()
            assertEquals(2, page.words.size)
            val mark = PdfMarkup(
                mode = PdfMarkupMode.Highlight,
                color = Color.YELLOW,
                size = 2f,
                points = emptyList(),
                selection = page.words
            )
            PdfPageEdits(added = listOf(mark))
        }
        val output = manager.markupPdf(
            uri = input,
            edits = edits
        )
        safeOpenPdf(output, null).use { document ->
            orientations.forEachIndexed { index, [_, matrix] ->
                val annotation =
                    document.getPage(index).annotations.single() as PDAnnotationHighlight
                val quad = annotation.quadPoints
                assertEquals(16, quad.size)
                listOf("One", "Two").forEachIndexed { word, text ->
                    val i = word * 8
                    val width = font.getStringWidth(text) * 20f / 1000f
                    assertEquals(width * matrix.scaleX, quad[i + 6] - quad[i + 4], 0.01f)
                    assertEquals(width * matrix.shearY, quad[i + 7] - quad[i + 5], 0.01f)
                    val height = (quad[i] - quad[i + 4]) * matrix.shearX +
                            (quad[i + 1] - quad[i + 5]) * matrix.scaleY
                    assertTrue(height in 5f..30f)
                }
            }
        }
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
    fun cancellationBeforeReturningPdfDeletesOnlyTheSavedCopy() = runBlocking {
        val copy = input.copyTo(File(directory, "copy.pdf"))
        val contentUri = FileProvider.getUriForFile(
            context,
            context.getString(R.string.file_provider),
            copy
        )
        val job = launch {
            helper.withPdfOutput { onSaved ->
                withContext(Dispatchers.Default) {
                    onSaved(contentUri.toString())
                    cancel()
                }
            }
        }
        job.join()
        assertTrue(job.isCancelled)
        assertFalse(copy.exists())
        assertTrue(input.exists())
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