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

package com.t8rin.imagetoolbox.core.data.coil

import android.graphics.Color
import androidx.core.graphics.get
import androidx.test.platform.app.InstrumentationRegistry
import coil3.Extras
import coil3.decode.ImageSource
import coil3.request.Options
import coil3.size.Size
import coil3.toBitmap
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationInk
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import kotlinx.coroutines.runBlocking
import okio.Buffer
import okio.FileSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class PdfDecoderTest {

    @Test
    fun previewShowsOnlyVisibleInkOnTheRequestedPage() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        PDFBoxResourceLoader.init(context)
        val pdf = Buffer()
        PDDocument().use { document ->
            val first = PDPage(PDRectangle(160f, 80f)).also(document::addPage)
            PDPageContentStream(document, first).use {
                it.addRect(10f, 10f, 20f, 20f)
                it.fill()
            }

            fun stroke(y: Float) = PDAnnotationInk().apply {
                rectangle = PDRectangle(40f, y - 4f, 60f, 8f)
                color = PDColor(floatArrayOf(1f, 0f, 0f), PDDeviceRGB.INSTANCE)
                borderStyle = PDBorderStyleDictionary().apply { width = 8f }
                inkList = arrayOf(floatArrayOf(40f, y, 100f, y))
                constructAppearances(document)
            }

            document.addPage(PDPage().apply {
                cropBox = PDRectangle(20f, 40f, 120f, 200f)
                rotation = 90
                annotations = listOf(
                    stroke(80f),
                    stroke(120f).apply { isHidden = true },
                    stroke(160f).apply { isNoView = true },
                    stroke(200f).apply { isInvisible = true }
                )
            })
            document.save(pdf.outputStream())
        }

        ImageSource(pdf, FileSystem.SYSTEM).use { source ->
            suspend fun decode(page: Int, size: Size) = PdfDecoder(
                source = source,
                options = Options(
                    context = context,
                    size = size,
                    extras = Extras.Builder().set(Extras.Key.pdfPage, page).build()
                )
            ).decode().image.toBitmap()

            val first = decode(0, Size.ORIGINAL)
            assertEquals(160, first.width)
            assertEquals(80, first.height)
            assertEquals(Color.BLACK, first[20, 60])
            first.recycle()

            val preview = decode(1, Size(100, 60))
            assertEquals(100, preview.width)
            assertEquals(60, preview.height)
            assertEquals(Color.RED, preview[20, 25])
            assertEquals(Color.WHITE, preview[40, 25])
            assertEquals(Color.WHITE, preview[60, 25])
            assertEquals(Color.WHITE, preview[80, 25])
            preview.recycle()
        }
    }
}