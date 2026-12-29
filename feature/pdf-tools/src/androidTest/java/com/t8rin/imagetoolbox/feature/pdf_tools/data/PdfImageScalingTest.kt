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
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.data.saving.io.StreamWriteable
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleDirection
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.asXObject
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.getAllImages
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.readPdfJpeg
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCreationParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.SearchablePdfPage
import com.t8rin.trickle.colorProfile
import com.tom_roush.pdfbox.Loader
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.lang.reflect.Proxy
import java.nio.ByteBuffer
import java.util.zip.CRC32

@RunWith(AndroidJUnit4::class)
class PdfImageScalingTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scope = object : AppScope {
        override val coroutineContext = SupervisorJob() + Dispatchers.Unconfined
    }
    private val output = ByteArrayOutputStream()

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(context)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun jpegImageInPdfKeepsDisplayP3IccProfile() {
        val source = createBitmap(
            width = 48,
            height = 32,
            colorSpace = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        )
        try {
            val expected = checkNotNull(source.colorProfile())
            PDDocument().use { document ->
                val page = PDPage().also(document::addPage)
                val image = source.asXObject(
                    document = document,
                    quality = 0.9f
                )
                PDPageContentStream(document, page).use { it.drawImage(image, 0f, 0f) }
                document.save(output)
            }
            Loader.loadPDF(output.toByteArray()).use { document ->
                assertRgbProfile(
                    image = document.getAllImages().single().cosObject,
                    expected = expected
                )
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun originalJpegMovesSplitProfileToPdfWithoutChangingScans() {
        val source = createBitmap(
            width = 48,
            height = 32,
            colorSpace = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        )
        val profile = checkNotNull(source.colorProfile())
        source.recycle()
        val jpeg = encodeImage(
            width = 48,
            height = 32,
            format = Bitmap.CompressFormat.JPEG
        ).splitJpegProfile().first
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { data ->
            data.write(jpeg, 0, 2)
            val middle = profile.size / 2
            for (index in 2 downTo 1) {
                val offset = if (index == 1) 0 else middle
                val length = if (index == 1) middle else profile.size - middle
                data.writeShort(0xffe2)
                data.writeShort(length + 16)
                data.writeBytes("ICC_PROFILE\u0000")
                data.writeByte(index)
                data.writeByte(2)
                data.write(profile, offset, length)
            }
            data.write(jpeg, 2, jpeg.size - 2)
        }
        PDDocument().use { document ->
            val page = PDPage().also(document::addPage)
            val image = document.readPdfJpeg(bytes.toByteArray().inputStream()).image
            PDPageContentStream(document, page).use { it.drawImage(image, 0f, 0f) }
            document.save(output)
        }
        Loader.loadPDF(output.toByteArray()).use { document ->
            val image = document.getAllImages().single().cosObject as COSStream
            assertArrayEquals(jpeg, image.createRawInputStream().use { it.readBytes() })
            assertRgbProfile(
                image = image,
                expected = profile
            )
        }
    }

    @Test
    fun incompleteJpegProfileFallsBackToDecodedImage() = runBlocking {
        val jpeg = File.createTempFile("broken-icc-", ".jpg", context.cacheDir)
        try {
            val bytes = encodeImage(
                width = 18,
                height = 12,
                format = Bitmap.CompressFormat.JPEG
            ).splitJpegProfile().first
            val firstPart = "ffe200134943435f50524f46494c45000102010203".hexToByteArray()
            jpeg.writeBytes(bytes.copyOfRange(0, 2) + firstPart + bytes.copyOfRange(2, bytes.size))
            manager {
                createBitmap(
                    width = 18,
                    height = 12
                )
            }.createPdf(
                imageUris = listOf(jpeg.toUri().toString()),
                params = PdfCreationParams(quality = 100)
            )
            Loader.loadPDF(output.toByteArray()).use { document ->
                val image = document.getAllImages().single()
                assertEquals(COSName.FLATE_DECODE, image.cosObject.getCOSName(COSName.FILTER))
                assertEquals(COSName.DEVICERGB, image.cosObject.getCOSName(COSName.COLORSPACE))
            }
        } finally {
            jpeg.delete()
        }
    }

    @Test
    fun searchablePdfUsesOrientedBoundsAndKeepsTextWithItsSourceImage() = runBlocking {
        val png = File.createTempFile("stale-exif-", ".png", context.cacheDir)
        val jpeg = File.createTempFile("rotated-", ".jpg", context.cacheDir)
        try {
            val pixels = encodeImage(
                width = 20,
                height = 10,
                format = Bitmap.CompressFormat.PNG
            )
            val exif =
                "49492a000800000002000001030001000000001000000101030001000000000c000000000000"
                    .hexToByteArray()
            val chunk = "eXIf".encodeToByteArray() + exif
            DataOutputStream(png.outputStream()).use {
                it.write(pixels, 0, 33)
                it.writeInt(exif.size)
                it.write(chunk)
                it.writeInt(CRC32().apply { update(chunk) }.value.toInt())
                it.write(pixels, 33, pixels.size - 33)
            }
            val original = encodeImage(
                width = 60,
                height = 30,
                format = Bitmap.CompressFormat.JPEG
            )
            val rotation =
                "ffe1002245786966000049492a0008000000010012010300010000000600000000000000"
            jpeg.writeBytes(
                original.copyOfRange(0, 2) + rotation.hexToByteArray() +
                        "ffe1002e457869660000".hexToByteArray() + exif + original.copyOfRange(
                    2,
                    original.size
                )
            )
            val manager = manager { uri ->
                if (uri == png.toUri().toString()) BitmapFactory.decodeFile(png.path) else null
            }
            val hocr = """
                <div class="ocr_page" title="bbox 0 0 20 10">
                    <span class="ocrx_word" title="bbox 2 2 16 8">Bob</span>
                </div>
            """.trimIndent()
            manager.createSearchablePdf(
                pages = listOf(
                    SearchablePdfPage(
                        imageUri = "missing",
                        text = "Missing",
                        hocr = ""
                    ),
                    SearchablePdfPage(
                        imageUri = jpeg.toUri().toString(),
                        text = "Alice",
                        hocr = ""
                    ),
                    SearchablePdfPage(
                        imageUri = png.toUri().toString(),
                        text = "",
                        hocr = hocr
                    )
                ),
                params = PdfCreationParams(
                    scaleDirection = ImageScaleDirection.Up,
                    quality = 100
                )
            )
            Loader.loadPDF(output.toByteArray()).use { document ->
                assertEquals(2, document.numberOfPages)
                assertEquals(30f, document.getPage(0).mediaBox.width, 0f)
                assertEquals(60f, document.getPage(0).mediaBox.height, 0f)
                assertEquals(30f, document.getPage(1).mediaBox.width, 0f)
                assertEquals(15f, document.getPage(1).mediaBox.height, 0f)
                val images = document.getAllImages().toList()
                val stream = images.first().cosObject as COSStream
                val [jpegData, profile] = original.splitJpegProfile()
                assertArrayEquals(jpegData, stream.createRawInputStream().use { it.readBytes() })
                if (profile != null) {
                    assertRgbProfile(
                        image = stream,
                        expected = profile
                    )
                }
                assertEquals(30, images.last().width)
                assertEquals(15, images.last().height)
                listOf("Alice", "Bob").forEachIndexed { index, expected ->
                    val text = PDFTextStripper().apply {
                        startPage = index + 1
                        endPage = index + 1
                    }.getText(document)
                    assertEquals(expected, text.trim())
                }
            }
        } finally {
            png.delete()
            jpeg.delete()
        }
    }

    @Test
    fun allDirectionsSetPageSizesWithoutChangingPageOrder() = runBlocking {
        val sizes = listOf(IntegerSize(40, 20), IntegerSize(20, 20), IntegerSize(30, 10))
        val manager = manager { uri ->
            val size = sizes[uri.toInt()]
            createBitmap(size.width, size.height)
        }
        val expectedSizes = listOf(
            sizes,
            listOf(IntegerSize(40, 20), IntegerSize(40, 40), IntegerSize(40, 13)),
            listOf(IntegerSize(20, 10), IntegerSize(20, 20), IntegerSize(20, 6))
        )
        for (direction in ImageScaleDirection.entries) {
            output.reset()
            manager.createPdf(
                imageUris = sizes.indices.map(Int::toString),
                params = PdfCreationParams(
                    scaleDirection = direction,
                    quality = 100
                )
            )
            Loader.loadPDF(output.toByteArray()).use { document ->
                assertEquals(sizes.size, document.numberOfPages)
                document.pages.forEachIndexed { index, page ->
                    val expected = expectedSizes[direction.ordinal][index]
                    assertEquals(expected.width.toFloat(), page.mediaBox.width, 0f)
                    assertEquals(expected.height.toFloat(), page.mediaBox.height, 0f)
                }
            }
        }
    }

    private fun encodeImage(
        width: Int,
        height: Int,
        format: Bitmap.CompressFormat
    ): ByteArray {
        val bitmap = createBitmap(
            width = width,
            height = height
        )
        val bytes = ByteArrayOutputStream()
        assertTrue(bitmap.compress(format, 90, bytes))
        bitmap.recycle()
        return bytes.toByteArray()
    }

    private fun assertRgbProfile(
        image: COSDictionary,
        expected: ByteArray
    ) {
        val colorSpace = image.getDictionaryObject(COSName.COLORSPACE) as COSArray
        assertEquals(COSName.ICCBASED, colorSpace.getObject(0))
        val stream = colorSpace.getObject(1) as COSStream
        assertEquals(3, stream.getInt(COSName.N))
        assertEquals(COSName.DEVICERGB, stream.getCOSName(COSName.ALTERNATE))
        assertArrayEquals(expected, stream.createInputStream().use { it.readBytes() })
    }

    private fun manager(getImage: (String) -> Bitmap?): AndroidPdfManager {
        val dispatchers = dependency<DispatchersHolder> { _, _ -> Dispatchers.Unconfined }
        val shareProvider = object : ImageShareProvider<Bitmap> by dependency() {
            override suspend fun cacheData(
                filename: String,
                writeData: suspend (Writeable) -> Unit
            ): String {
                writeData(StreamWriteable(output))
                return "pdf"
            }
        }
        return AndroidPdfManager(
            context = context,
            shareProvider = shareProvider,
            imageGetter = dependency(),
            helper = AndroidPdfHelper(
                context = context,
                appScope = scope,
                shareProvider = shareProvider,
                imageGetter = dependency { _, args -> getImage(args[0] as String) },
                imageScaler = dependency { _, args ->
                    (args[0] as Bitmap).scale(args[1] as Int, args[2] as Int)
                },
                dispatchersHolder = dispatchers
            ),
            dispatchersHolder = dispatchers
        )
    }

    private inline fun <reified T> dependency(
        crossinline invoke: (String, Array<out Any?>) -> Any? = { name, _ -> error("Unexpected call: $name") }
    ): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java)
    ) { _, method, args ->
        invoke(method.name, args ?: emptyArray())
    } as T
}

internal fun ByteArray.splitJpegProfile(): Pair<ByteArray, ByteArray?> {
    val header = ByteBuffer.wrap(this)
    val parts = sortedMapOf<Int, ByteArray>()
    val jpeg = ByteArrayOutputStream()
    var offset = 2
    var start = 0
    while (offset + 4 <= size) {
        val marker = header.getShort(offset).toInt() and 0xffff
        if (marker == 0xffda || marker == 0xffd9) break
        val end = offset + 2 + (header.getShort(offset + 2).toInt() and 0xffff)
        val isProfile = marker == 0xffe2 && end >= offset + 18 &&
                decodeToString(
                    startIndex = offset + 4,
                    endIndex = offset + 16
                ) == "ICC_PROFILE\u0000"
        if (isProfile) {
            jpeg.write(this, start, offset - start)
            parts[this[offset + 16].toInt() and 0xff] = copyOfRange(
                fromIndex = offset + 18,
                toIndex = end
            )
            start = end
        }
        offset = end
    }
    if (parts.isEmpty()) return this to null
    jpeg.write(this, start, size - start)
    return jpeg.toByteArray() to parts.values.reduce(ByteArray::plus)
}