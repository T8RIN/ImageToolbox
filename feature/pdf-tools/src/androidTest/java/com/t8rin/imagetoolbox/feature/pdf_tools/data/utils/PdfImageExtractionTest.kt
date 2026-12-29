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

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.utils.createZip
import com.tom_roush.pdfbox.Loader
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.filter.JPXFilter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDFormContentStream
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceGray
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDInlineImage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.ZipInputStream

@RunWith(AndroidJUnit4::class)
class PdfImageExtractionTest {

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @Test
    fun jpegAndJpeg2000KeepTheirEncodedBytesAndSkipDuplicates() {
        val jpeg = createJpeg()
        val compressed = ByteArrayOutputStream().apply {
            DeflaterOutputStream(this).use { it.write(jpeg) }
        }.toByteArray()
        val jp2 = ByteArrayOutputStream().apply {
            JPXFilter().encode(jpeg.inputStream(), this, COSDictionary(), 0)
        }.toByteArray()

        val entries = extract { document, page ->
            val filters = COSArray().apply {
                add(COSName.FLATE_DECODE)
                add(COSName.DCT_DECODE)
            }
            val image = PDImageXObject(
                document, compressed.inputStream(), filters, 32, 16, 8, PDDeviceRGB.INSTANCE
            )
            val jpeg2000 = PDImageXObject(
                document, jp2.inputStream(), COSName.JPX_DECODE, 32, 16, 8, PDDeviceRGB.INSTANCE
            )
            document.writePage(page) {
                drawImage(image, 0f, 0f)
                drawImage(image, 0f, 20f)
                drawImage(JPEGFactory.createFromByteArray(document, jpeg), 0f, 40f)
                drawImage(jpeg2000, 0f, 60f)
            }
        }

        assertEquals(listOf("extracted_0.jpg", "extracted_1.jp2"), entries.keys.toList())
        assertArrayEquals(jpeg, entries.getValue("extracted_0.jpg"))
        assertArrayEquals(jp2, entries.getValue("extracted_1.jp2"))
    }

    @Test
    fun inlineJpegsMatchXObjectsAndSkipBrokenNeighbors() {
        val jpeg = createJpeg()
        val entries = extract { document, page ->
            val content = PDStream(document)
            content.createOutputStream().use { output ->
                for (separator in listOf(" ", "\n", "\r\n")) {
                    output.write("q BI /W 32 /H 16 /BPC 8 /CS /RGB /F /DCT ID ".encodeToByteArray())
                    output.write(jpeg)
                    output.write("${separator}EI Q\n".encodeToByteArray())
                }
                output.write("q BI /W 1 /H 1 /BPC 8 /CS /RGB /F /BadFilter ID abc EI Q\n".encodeToByteArray())
                output.write("q BI /W 1 /H 1 /BPC 8 ID abc EI Q\n".encodeToByteArray())
                output.write("q BI /W 1 /H 1 /BPC 8 /CS /RGB ID abc EI Q\n".encodeToByteArray())
            }
            page.setContents(content)
            document.writePage(page) {
                drawImage(JPEGFactory.createFromByteArray(document, jpeg), 0f, 40f)
            }
        }

        assertEquals(listOf("extracted_0.jpg", "extracted_1.png"), entries.keys.toList())
        assertArrayEquals(jpeg, entries.getValue("extracted_0.jpg"))
        val image = entries.getValue("extracted_1.png").decodePng()
        assertEquals(Color.rgb(97, 98, 99), image.getPixel(0, 0))
        image.recycle()
    }

    @Test
    fun faxAndJbig2ScansAreReadablePngs() {
        val entries = extract { document, page ->
            // CCITT Group 4 with black pixels at the top left and bottom right.
            val fax = PDImageXObject(
                document, "26aa2a002002".hexToByteArray().inputStream(), COSName.CCITTFAX_DECODE,
                8, 2, 1, PDDeviceGray.INSTANCE
            )
            fax.cosObject.setItem(COSName.DECODE_PARMS, COSDictionary().apply {
                setInt(COSName.K, -1)
                setInt(COSName.COLUMNS, 8)
                setInt(COSName.ROWS, 2)
            })

            // JBIG2 page information and an MMR region with alternating 8-pixel blocks.
            val jbig2 = "000000013000010000001300000010000000020000000000000000000000" +
                    "000000022600010000001900000010000000020000000000000000000133149a8b001001"
            val scan = PDImageXObject(
                document, jbig2.hexToByteArray().inputStream(), COSName.JBIG2_DECODE,
                16, 2, 1, PDDeviceGray.INSTANCE
            )
            document.writePage(page) {
                drawImage(fax, 0f, 0f)
                drawImage(scan, 0f, 10f)
            }
        }

        assertEquals(listOf("extracted_0.png", "extracted_1.png"), entries.keys.toList())
        val fax = entries.getValue("extracted_0.png").decodePng()
        assertEquals(8, fax.width)
        assertEquals(2, fax.height)
        assertEquals(Color.BLACK, fax.getPixel(0, 0))
        assertEquals(Color.WHITE, fax.getPixel(1, 0))
        assertEquals(Color.WHITE, fax.getPixel(6, 1))
        assertEquals(Color.BLACK, fax.getPixel(7, 1))
        fax.recycle()
        val scan = entries.getValue("extracted_1.png").decodePng()
        assertEquals(16, scan.width)
        assertEquals(2, scan.height)
        assertEquals(Color.WHITE, scan.getPixel(0, 0))
        assertEquals(Color.BLACK, scan.getPixel(8, 0))
        assertEquals(Color.BLACK, scan.getPixel(0, 1))
        assertEquals(Color.WHITE, scan.getPixel(8, 1))
        scan.recycle()
    }

    @Test
    fun nestedFormsAndInlineImagesAreVisitedInDrawingOrder() {
        val entries = extract { document, page ->
            val colors = COSDictionary().apply {
                setInt(COSName.W, 1)
                setInt(COSName.H, 1)
                setInt(COSName.BPC, 8)
                setItem(COSName.CS, COSName.RGB)
            }
            val red = PDInlineImage(colors, byteArrayOf(-1, 0, 0), null)
            val green = PDInlineImage(colors, byteArrayOf(0, -1, 0), null)
            val inner = PDFormXObject(document).apply {
                resources = PDResources()
                bBox = PDRectangle(20f, 20f)
            }
            PDFormContentStream(inner).use { it.drawImage(green, 1f, 1f) }
            val outer = PDFormXObject(document).apply {
                resources = PDResources()
                bBox = PDRectangle(30f, 30f)
            }
            PDFormContentStream(outer).use { it.drawForm(inner) }
            document.writePage(page) {
                drawImage(red, 0f, 0f)
                drawForm(outer)
                drawForm(outer)
                drawImage(red, 10f, 0f)
            }
        }

        assertEquals(2, entries.size)
        val red = entries.getValue("extracted_0.png").decodePng()
        val green = entries.getValue("extracted_1.png").decodePng()
        assertEquals(Color.RED, red.getPixel(0, 0))
        assertEquals(Color.GREEN, green.getPixel(0, 0))
        red.recycle()
        green.recycle()
    }

    private fun createJpeg(): ByteArray {
        val bitmap = createBitmap(32, 16).apply { eraseColor(Color.CYAN) }
        val output = ByteArrayOutputStream()
        assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
        bitmap.recycle()
        return output.toByteArray()
    }

    private fun ByteArray.decodePng(): Bitmap {
        assertArrayEquals("89504e470d0a1a0a".hexToByteArray(), copyOfRange(0, 8))
        return checkNotNull(BitmapFactory.decodeByteArray(this, 0, size))
    }

    private fun extract(
        prepare: (PDDocument, PDPage) -> Unit
    ): Map<String, ByteArray> = runBlocking {
        val pdf = ByteArrayOutputStream()
        PDDocument().use { document ->
            prepare(document, PDPage().also(document::addPage))
            document.save(pdf)
        }

        val output = ByteArrayOutputStream()
        Loader.loadPDF(pdf.toByteArray()).use { document ->
            assertTrue(output.createZip { document.extractImages(it) })
        }
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            buildMap {
                while (true) {
                    val entry = zip.nextEntry ?: break
                    put(entry.name, zip.readBytes())
                }
            }
        }
    }
}