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
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.utils.screensFor
import com.t8rin.imagetoolbox.core.ui.widget.utils.withSelectedUris
import com.t8rin.imagetoolbox.core.utils.filename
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
        assertEquals(Screen.Crop(images.first()), Screen.Crop().withSelectedUris(images, null))
        assertEquals(
            Screen.ResizeAndConvert(images),
            Screen.ResizeAndConvert().withSelectedUris(images, null)
        )
        assertEquals(
            Screen.PdfTools.ImagesToPdf(images),
            Screen.PdfTools.ImagesToPdf().withSelectedUris(images, null)
        )
        assertEquals(Screen.DeleteExif(images), Screen.DeleteExif().withSelectedUris(images, null))
        assertEquals(
            Screen.PalettePdfTool(images.first()),
            Screen.PalettePdfTool().withSelectedUris(images, null)
        )
    }

    @Test
    fun preservesExplicitModesWithoutChangingPickerChoices() {
        val single = images.take(1)
        val searchablePdf = Screen.RecognizeText(Screen.RecognizeText.Type.WriteToSearchablePdf())
        assertEquals(
            Screen.RecognizeText(Screen.RecognizeText.Type.WriteToSearchablePdf(single)),
            searchablePdf.withSelectedUris(single, null)
        )
        assertEquals(
            Screen.Filter(Screen.Filter.Type.Masking(images.first())),
            Screen.Filter(Screen.Filter.Type.Masking()).withSelectedUris(images, null)
        )
        val opacity = Screen.Filter(Screen.Filter.Type.Basic(filterKey = "opacity"))
        assertEquals(
            Screen.Filter(Screen.Filter.Type.Basic(images, filterKey = "opacity")),
            opacity.withSelectedUris(images, null)
        )
        assertEquals(opacity, opacity.withSelectedUris(emptyList(), null))
        assertFalse(single.screensFor(null).any {
            it is Screen.RecognizeText && it.type is Screen.RecognizeText.Type.WriteToSearchablePdf
        })
        assertFalse(single.screensFor(null).any { it is Screen.PalettePdfTool })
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
            val tools = listOf(Screen.SvgTools.Editor(uri), Screen.SvgTools.Optimizer(listOf(uri)))
            assertTrue(listOf(uri).screensFor(null).containsAll(tools))
            assertTrue(listOf(uri).screensFor(ExtraDataType.File).containsAll(tools))
            listOf(images + uri, images.take(1)).forEach { uris ->
                assertFalse(uris.screensFor(null).any {
                    it is Screen.SvgTools.Editor || it is Screen.SvgTools.Optimizer
                })
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun multipleSvgsAreOfferedToTheOptimizerOnly() {
        val svgs = listOf("file:///first.svg".toUri(), "file:///second.SVG".toUri())
        val optimizer = Screen.SvgTools.Optimizer(svgs)
        assertEquals(listOf(optimizer), Screen.SvgTools.options(svgs))
        assertEquals(optimizer, Screen.SvgTools.Optimizer().withSelectedUris(svgs, null))
        assertTrue(optimizer in svgs.screensFor(ExtraDataType.File))
        assertFalse(svgs.screensFor(null).any { it is Screen.SvgTools.Editor })
    }

    @Test
    fun passesPdfInputsToPdfTools() {
        assertEquals(
            Screen.PdfTools.ComparePdf(pdfs),
            Screen.PdfTools.ComparePdf().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
        assertEquals(
            Screen.PdfTools.Split(pdfs.first()),
            Screen.PdfTools.Split().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
        assertEquals(
            Screen.PdfTools.DarkMode(pdfs),
            Screen.PdfTools.DarkMode().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
        assertEquals(
            Screen.CodePreview,
            Screen.CodePreview.withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
    }

    @Test
    fun pdfPickerOffersToolsForTheEntireSelection() {
        val single = pdfs.take(1)
        assertTrue(Screen.PdfTools.Compress(single) in single.screensFor(ExtraDataType.Pdf))

        val singleOptions = Screen.PdfTools.options(single)
        assertEquals(Screen.PdfTools.options.map { it.id }, singleOptions.map { it.id })
        assertEquals(Screen.PdfTools.Markup(single.first()), singleOptions[3])
        assertEquals(singleOptions[3], single.screensFor(ExtraDataType.Pdf)[3])
        assertTrue(Screen.PdfTools.Split(single.first()) in singleOptions)
        assertTrue(Screen.PdfTools.Compress(single) in singleOptions)
        assertTrue(Screen.PdfTools.ImagesToPdf() in singleOptions)

        val pair = Screen.PdfTools.options(pdfs)
        assertEquals(pair, pdfs.screensFor(ExtraDataType.Pdf).take(pair.size))
        assertFalse(pair.any { it is Screen.PdfTools.Split || it is Screen.PdfTools.ImagesToPdf })
        assertFalse(pair.any { it is Screen.PdfTools.Markup })
        assertTrue(Screen.PdfTools.ComparePdf(pdfs) in pair)

        val three = pdfs + "file:///third.pdf".toUri()
        val tools = three.screensFor(ExtraDataType.Pdf)
        assertFalse(tools.any { it is Screen.PdfTools.ComparePdf })
        assertTrue(Screen.PdfTools.Compress(three) in tools)
        assertEquals(
            Screen.PdfTools.ComparePdf(three),
            Screen.PdfTools.ComparePdf().withSelectedUris(three, ExtraDataType.Pdf)
        )
    }

    @Test
    fun leavesIncompatibleOrEmptySelectionsForTheToolPicker() {
        val crop = Screen.Crop()
        assertEquals(crop, crop.withSelectedUris(pdfs, ExtraDataType.Pdf))
        assertEquals(crop, crop.withSelectedUris(emptyList(), null))
        val mode = Screen.RecognizeText(Screen.RecognizeText.Type.WriteToSearchablePdf())
        assertEquals(mode, mode.withSelectedUris(emptyList(), null))
        val palette = "file:///colors.gpl".toUri()
        assertEquals(
            Screen.PalettePdfTool(palette),
            Screen.PalettePdfTool().withSelectedUris(listOf(palette), ExtraDataType.File)
        )
        assertEquals(
            Screen.PalettePdfTool(),
            Screen.PalettePdfTool().withSelectedUris(pdfs, ExtraDataType.Pdf)
        )
    }
}