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
import android.graphics.ColorSpace
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.data.saving.io.StreamWriteable
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleDirection
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.asXObject
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.getAllImages
import com.t8rin.trickle.colorProfile
import com.tom_roush.pdfbox.Loader
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.lang.reflect.Proxy

@RunWith(AndroidJUnit4::class)
class PdfImageScalingTest {

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun jpegImageInPdfKeepsDisplayP3IccProfile() {
        val source = createBitmap(48, 32, colorSpace = ColorSpace.get(ColorSpace.Named.DISPLAY_P3))
        try {
            val expected = checkNotNull(source.colorProfile())
            val output = ByteArrayOutputStream()
            PDDocument().use { document ->
                val page = PDPage().also(document::addPage)
                val image = source.asXObject(document, quality = 0.9f)
                PDPageContentStream(document, page).use { it.drawImage(image, 0f, 0f) }
                document.save(output)
            }
            Loader.loadPDF(output.toByteArray()).use { document ->
                val image = document.getAllImages().single()
                val colorSpace = image.cosObject.getDictionaryObject(COSName.COLORSPACE) as COSArray
                assertEquals(COSName.ICCBASED, colorSpace.getObject(0))
                val profile = colorSpace.getObject(1) as COSStream
                assertEquals(3, profile.getInt(COSName.N))
                assertArrayEquals(expected, profile.createInputStream().use { it.readBytes() })
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    fun allDirectionsSetPageSizesWithoutChangingPageOrder() = runBlocking {
        val images = listOf(createBitmap(40, 20), createBitmap(20, 20), createBitmap(30, 10))
        val scope = object : AppScope {
            override val coroutineContext = SupervisorJob() + Dispatchers.Unconfined
        }
        val output = ByteArrayOutputStream()
        val shareProvider = dependency<ShareProvider> { name, args ->
            check(name == "cacheData")
            @Suppress("UNCHECKED_CAST")
            val writeData = args[1] as suspend (Writeable) -> Unit
            runBlocking { writeData(StreamWriteable(output)) }
            "pdf"
        }
        try {
            val helper = AndroidPdfHelper(
                context = InstrumentationRegistry.getInstrumentation().targetContext,
                appScope = scope,
                shareProvider = shareProvider,
                imageGetter = dependency(),
                imageScaler = dependency { name, args ->
                    check(name == "scaleImage")
                    (args[0] as Bitmap).scale(args[1] as Int, args[2] as Int)
                },
                dispatchersHolder = dependency<DispatchersHolder> { _, _ -> Dispatchers.Unconfined }
            )
            val expectedSizes = listOf(
                listOf(IntegerSize(40, 20), IntegerSize(20, 20), IntegerSize(30, 10)),
                listOf(IntegerSize(40, 20), IntegerSize(40, 40), IntegerSize(40, 13)),
                listOf(IntegerSize(20, 10), IntegerSize(20, 20), IntegerSize(20, 6))
            )
            for (direction in ImageScaleDirection.entries) {
                output.reset()
                helper.createPdfFromPreparedImages(
                    images = images,
                    quality = 1f,
                    scaleDirection = direction,
                    addTextLayer = null
                )
                Loader.loadPDF(output.toByteArray()).use { document ->
                    assertEquals(images.size, document.numberOfPages)
                    document.pages.forEachIndexed { index, page ->
                        val expected = expectedSizes[direction.ordinal][index]
                        assertEquals(expected.width.toFloat(), page.mediaBox.width, 0f)
                        assertEquals(expected.height.toFloat(), page.mediaBox.height, 0f)
                    }
                }
            }
        } finally {
            scope.cancel()
            images.forEach(Bitmap::recycle)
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
