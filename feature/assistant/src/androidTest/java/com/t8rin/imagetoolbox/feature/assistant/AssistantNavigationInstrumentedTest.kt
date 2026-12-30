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

package com.t8rin.imagetoolbox.feature.assistant

import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.utils.screensFor
import com.t8rin.imagetoolbox.core.ui.widget.utils.withSelectedUris
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.code_preview.presentation.CodePreviewScreen
import com.t8rin.imagetoolbox.feature.crop.presentation.CropScreen
import com.t8rin.imagetoolbox.feature.delete_exif.presentation.DeleteExifScreen
import com.t8rin.imagetoolbox.feature.filters.presentation.FilterScreen
import com.t8rin.imagetoolbox.feature.palette_pdf.presentation.PalettePdfToolScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.RecognizeTextScreen
import com.t8rin.imagetoolbox.feature.resize_convert.presentation.ResizeAndConvertScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AssistantNavigationInstrumentedTest {
    private val images = listOf("file:///first.png".toUri(), "file:///second.png".toUri())
    private val pdfs = listOf("file:///first.pdf".toUri(), "file:///second.pdf".toUri())

    @Test
    fun passesSelectedPhotosToSingleAndBatchTools() {
        assertEquals(CropScreen(images.first()), CropScreen().withSelectedUris(images, null))
        assertEquals(
            ResizeAndConvertScreen(images),
            ResizeAndConvertScreen().withSelectedUris(images, null)
        )
        assertEquals(
            PdfToolsScreen.ImagesToPdf(images),
            PdfToolsScreen.ImagesToPdf().withSelectedUris(images, null)
        )
        assertEquals(DeleteExifScreen(images), DeleteExifScreen().withSelectedUris(images, null))
        assertEquals(
            PalettePdfToolScreen(images.first()),
            PalettePdfToolScreen().withSelectedUris(images, null)
        )
    }

    @Test
    fun preservesExplicitModesWithoutChangingPickerChoices() {
        val single = images.take(1)
        val searchablePdf = RecognizeTextScreen(RecognizeTextScreen.Type.WriteToSearchablePdf())
        assertEquals(
            RecognizeTextScreen(RecognizeTextScreen.Type.WriteToSearchablePdf(single)),
            searchablePdf.withSelectedUris(single, null)
        )
        assertEquals(
            FilterScreen(FilterScreen.Type.Masking(images.first())),
            FilterScreen(FilterScreen.Type.Masking()).withSelectedUris(images, null)
        )
        val opacity = FilterScreen(FilterScreen.Type.Basic(filterKey = "opacity"))
        assertEquals(
            FilterScreen(FilterScreen.Type.Basic(images, filterKey = "opacity")),
            opacity.withSelectedUris(images, null)
        )
        assertEquals(opacity, opacity.withSelectedUris(emptyList(), null))
        assertFalse(single.screensFor(null).any {
            it is RecognizeTextScreen && it.type is RecognizeTextScreen.Type.WriteToSearchablePdf
        })
        assertFalse(single.screensFor(null).any { it is PalettePdfToolScreen })
    }

    @Test
    fun offersSvgEditorAndOptimizerForASingleSvgWithoutADisplayNameExtension() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("drawing", ".svg", context.cacheDir)
        try {
            val uri = FileProvider.getUriForFile(
                context, context.getString(R.string.file_provider), file, "Drawing"
            )
            assertEquals("Drawing", uri.filename())
            val tools = listOf(SvgToolsScreen.Editor(uri), SvgToolsScreen.Optimizer(listOf(uri)))
            assertTrue(listOf(uri).screensFor(null).containsAll(tools))
            assertTrue(listOf(uri).screensFor(ExtraDataType.File).containsAll(tools))
            listOf(images + uri, images.take(1)).forEach { uris ->
                assertFalse(uris.screensFor(null).any {
                    it is SvgToolsScreen.Editor || it is SvgToolsScreen.Optimizer
                })
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun multipleSvgsAreOfferedToTheOptimizerOnly() {
        val svgs = listOf("file:///first.svg".toUri(), "file:///second.SVG".toUri())
        val optimizer = SvgToolsScreen.Optimizer(svgs)
        assertEquals(listOf(optimizer), SvgToolsScreen.options(svgs))
        assertEquals(optimizer, SvgToolsScreen.Optimizer().withSelectedUris(svgs, null))
        assertTrue(optimizer in svgs.screensFor(ExtraDataType.File))
        assertFalse(svgs.screensFor(null).any { it is SvgToolsScreen.Editor })
    }

    @Test
    fun passesPdfInputsToPdfTools() {
        assertEquals(
            PdfToolsScreen.ComparePdf(pdfs),
            PdfToolsScreen.ComparePdf().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
        assertEquals(
            PdfToolsScreen.Split(pdfs.first()),
            PdfToolsScreen.Split().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
        assertEquals(
            PdfToolsScreen.DarkMode(pdfs),
            PdfToolsScreen.DarkMode().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
        assertEquals(CodePreviewScreen, CodePreviewScreen.withSelectedUris(pdfs, ExtraDataType.Pdf))
    }

    @Test
    fun pdfPickerOffersToolsForTheEntireSelection() {
        val single = pdfs.take(1)
        assertTrue(PdfToolsScreen.Compress(single) in single.screensFor(ExtraDataType.Pdf))

        val singleOptions = PdfToolsScreen.options(single)
        assertEquals(PdfToolsScreen.options.map { it.id }, singleOptions.map { it.id })
        assertEquals(PdfToolsScreen.Markup(single.first()), singleOptions[3])
        assertEquals(singleOptions[3], single.screensFor(ExtraDataType.Pdf)[3])
        assertTrue(PdfToolsScreen.Split(single.first()) in singleOptions)
        assertTrue(PdfToolsScreen.Compress(single) in singleOptions)
        assertTrue(PdfToolsScreen.ImagesToPdf() in singleOptions)

        val pair = PdfToolsScreen.options(pdfs)
        assertEquals(pair, pdfs.screensFor(ExtraDataType.Pdf).take(pair.size))
        assertFalse(pair.any { it is PdfToolsScreen.Split || it is PdfToolsScreen.ImagesToPdf })
        assertFalse(pair.any { it is PdfToolsScreen.Markup })
        assertTrue(PdfToolsScreen.ComparePdf(pdfs) in pair)

        val three = pdfs + "file:///third.pdf".toUri()
        val tools = three.screensFor(ExtraDataType.Pdf)
        assertFalse(tools.any { it is PdfToolsScreen.ComparePdf })
        assertTrue(PdfToolsScreen.Compress(three) in tools)
        assertEquals(
            PdfToolsScreen.ComparePdf(three),
            PdfToolsScreen.ComparePdf().withSelectedUris(three, ExtraDataType.Pdf)
        )
    }

    @Test
    fun leavesIncompatibleOrEmptySelectionsForTheToolPicker() {
        val crop = CropScreen()
        assertEquals(crop, crop.withSelectedUris(pdfs, ExtraDataType.Pdf))
        assertEquals(crop, crop.withSelectedUris(emptyList(), null))
        val mode = RecognizeTextScreen(RecognizeTextScreen.Type.WriteToSearchablePdf())
        assertEquals(mode, mode.withSelectedUris(emptyList(), null))
        val palette = "file:///colors.gpl".toUri()
        assertEquals(
            PalettePdfToolScreen(palette),
            PalettePdfToolScreen().withSelectedUris(listOf(palette), ExtraDataType.File)
        )
        assertEquals(
            PalettePdfToolScreen(),
            PalettePdfToolScreen().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
    }
}