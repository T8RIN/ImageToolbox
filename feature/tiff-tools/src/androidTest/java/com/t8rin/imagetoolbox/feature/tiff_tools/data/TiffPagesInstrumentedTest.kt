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

package com.t8rin.imagetoolbox.feature.tiff_tools.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Gainmap
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import coil3.imageLoader
import coil3.size.Size
import coil3.toBitmap
import com.t8rin.histogram.Histogram
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.TiffCompressionScheme
import com.t8rin.imagetoolbox.core.ui.widget.image.TiffDocument
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.tiff_coder.TiffCoder
import kotlinx.coroutines.runBlocking
import org.beyka.tiffbitmapfactory.CompressionScheme
import org.beyka.tiffbitmapfactory.Tiff16
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class TiffPagesInstrumentedTest {

    @Test
    fun pagesKeepTheirOrderDimensionsAndColors() = runBlocking {
        val config = if (Build.VERSION.SDK_INT >= 26) Bitmap.Config.RGBA_F16
        else Bitmap.Config.ARGB_8888
        val images = listOf(
            createBitmap(120, 60).apply { eraseColor(Color.RED) },
            createBitmap(61, 120, config).apply { eraseColor(Color.BLUE) },
            createBitmap(84, 84).apply { eraseColor(Color.GREEN) }
        )
        writeTiff(
            pageCount = images.size,
            quality = Quality.Tiff(TiffCompressionScheme.LZW.ordinal),
            getImage = images::get,
            onProgress = {}
        ) { file ->
            TiffDocument.open(file.toUri()).use { document ->
                assertEquals(images.size, document.pageCount)
                assertNotEquals(
                    document.request(0).memoryCacheKey,
                    document.request(1).memoryCacheKey
                )
                images.forEachIndexed { index, expected ->
                    val actual = document.decode(index)
                    assertEquals(expected.config, actual.config)
                    assertEquals(expected.width, actual.width)
                    assertEquals(expected.height, actual.height)
                    assertEquals(expected.getPixel(0, 0), actual.getPixel(0, 0))
                }
            }
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 36)
    fun colorProfileAndGainmapBelongToTheirPage() = runBlocking {
        val p3 = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        val hdr = createBitmap(128, 96, Bitmap.Config.RGBA_F16, colorSpace = p3).apply {
            eraseColor(Color.pack(.72f, .31f, .22f, 1f, p3))
            gainmap = Gainmap(createBitmap(32, 24).apply { eraseColor(Color.GRAY) }).apply {
                setRatioMax(3f, 3.5f, 4f)
                setGamma(0.9f, 1f, 1.1f)
                displayRatioForFullHdr = 4f
            }
        }
        val sdr = createBitmap(80, 80).apply { eraseColor(Color.BLUE) }
        val images = listOf(sdr, hdr, sdr)
        writeTiff(
            pageCount = images.size,
            quality = Quality.Tiff(TiffCompressionScheme.LZW.ordinal),
            getImage = images::get,
            onProgress = {}
        ) { file ->
            TiffDocument.open(file.toUri()).use { document ->
                assertEquals(3, document.pageCount)
                for (page in listOf(0, 2)) {
                    val decoded = document.decode(page)
                    assertEquals(sdr.colorSpace, decoded.colorSpace)
                    assertFalse(decoded.hasGainmap())
                }
                val decoded = document.decode(1)
                assertEquals(Bitmap.Config.RGBA_F16, decoded.config)
                assertEquals(p3, decoded.colorSpace)
                assertEquals(hdr.getPixel(0, 0), decoded.getPixel(0, 0))
                val expected = checkNotNull(hdr.gainmap)
                val map = checkNotNull(decoded.gainmap)
                assertEquals(32, map.gainmapContents.width)
                assertEquals(24, map.gainmapContents.height)
                assertArrayEquals(expected.ratioMax, map.ratioMax, 0.001f)
                assertArrayEquals(expected.gamma, map.gamma, 0.001f)
                val request = document.request(1).newBuilder().size(48, 36).build()
                val preview = checkNotNull(appContext.imageLoader.execute(request).image).toBitmap()
                assertEquals(p3, preview.colorSpace)
                checkNotNull(preview.gainmap)
                val copy = File.createTempFile("hdr", ".tiff", appContext.cacheDir)
                try {
                    check(TiffCoder.copy16BitPage(file, 1, copy, 0, CompressionScheme.LZW))
                    val copied = checkNotNull(TiffCoder.decode(copy))
                    assertEquals(p3, copied.colorSpace)
                    assertArrayEquals(map.ratioMax, checkNotNull(copied.gainmap).ratioMax, 0.001f)
                } finally {
                    copy.delete()
                }
            }
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun sixteenBitGradientSurvivesCoilAndExport() = runBlocking {
        val image = createBitmap(1024, 2, Bitmap.Config.RGBA_F16)
        val pixels = ByteBuffer.allocateDirect(image.byteCount).order(ByteOrder.nativeOrder())
        repeat(image.width * image.height) {
            pixels.putShort((0x3800 + it % 1024).toShort())
            pixels.putShort(0)
            pixels.putShort(0)
            pixels.putShort(0x3c00)
        }
        pixels.rewind()
        image.copyPixelsFromBuffer(pixels)
        val schemes = listOf(
            TiffCompressionScheme.NONE,
            TiffCompressionScheme.LZW,
            TiffCompressionScheme.PACKBITS,
            TiffCompressionScheme.DEFLATE,
            TiffCompressionScheme.ADOBE_DEFLATE
        )
        for (scheme in schemes) {
            writeTiff(
                1,
                Quality.Tiff(scheme.ordinal),
                getImage = { image },
                onProgress = {}) { file ->
                TiffDocument.open(file.toUri()).use { document ->
                    val request = document.request(0).newBuilder().size(Size.ORIGINAL).build()
                    val bitmap =
                        checkNotNull(appContext.imageLoader.execute(request).image).toBitmap()
                    assertEquals(Bitmap.Config.RGBA_F16, bitmap.config)
                    val result = ByteBuffer.allocateDirect(bitmap.byteCount)
                    bitmap.copyPixelsToBuffer(result)
                    result.rewind()
                    pixels.rewind()
                    assertEquals(pixels, result)
                }
            }
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun interruptedSixteenBitDecodeReleasesPixels() = runBlocking {
        val image = createBitmap(64, 64, Bitmap.Config.RGBA_F16).apply { eraseColor(Color.RED) }
        writeTiff(1, Quality.Tiff(), getImage = { image }, onProgress = {}) { file ->
            val output = createBitmap(image.width, image.height, Bitmap.Config.RGBA_F16)
            fun decode() = Tiff16.decode(file.path, 0, output, 1, true, output.byteCount * 2L)

            assertThrows(InterruptedException::class.java) {
                Thread.currentThread().interrupt()
                try {
                    decode()
                } finally {
                    Thread.interrupted()
                }
            }
            assertTrue(decode())
            assertTrue(output.sameAs(image))
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun histogramCountsEveryPixelOfSixteenBitPage() = runBlocking {
        val image = createBitmap(1025, 513, Bitmap.Config.RGBA_F16).apply {
            eraseColor(Color.RED)
            setPixel(width - 1, height - 1, Color.BLUE)
        }
        writeTiff(1, Quality.Tiff(), getImage = { image }, onProgress = {}) { file ->
            val page = checkNotNull(TiffCoder.decode(file))
            assertEquals(Bitmap.Config.RGBA_F16, page.config)
            val histogram = Histogram.from(page)
            val pixels = (image.width * image.height).toDouble()
            assertEquals(pixels - 1, histogram.redData[255], 0.0)
            assertEquals(pixels, histogram.greenData[0], 0.0)
            assertEquals(1.0, histogram.blueData[255], 0.0)
            assertEquals(pixels, histogram.brightnessData.sum(), 0.0)
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun floatingPointTiffRetainsExtendedRange() = runBlocking {
        val image = createBitmap(8, 4, Bitmap.Config.RGBA_F16)
        val pixels = ByteBuffer.allocateDirect(image.byteCount).order(ByteOrder.nativeOrder())
        repeat(image.width * image.height) {
            pixels.putShort(0x4000).putShort(0x3800).putShort(0xb400.toShort()).putShort(0x3c00)
        }
        pixels.rewind()
        image.copyPixelsFromBuffer(pixels)
        writeTiff(1, Quality.Tiff(), getImage = { image }, onProgress = {}) { file ->
            val output = checkNotNull(TiffCoder.decode(file))
            assertEquals(Bitmap.Config.RGBA_F16, output.config)
            val result = ByteBuffer.allocateDirect(output.byteCount)
            output.copyPixelsToBuffer(result)
            result.rewind()
            pixels.rewind()
            assertEquals(pixels, result)
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun assemblePreservesAdjacentUnsignedSamples() = runBlocking {
        val source = File.createTempFile("gray", ".tiff", appContext.cacheDir)
        try {
            val data = ByteBuffer.allocate(114).order(ByteOrder.LITTLE_ENDIAN)
            data.putShort(0x4949).putShort(42).putInt(8).putShort(8)
            fun tag(id: Int, value: Int, type: Int = 3) {
                data.putShort(id.toShort()).putShort(type.toShort()).putInt(1).putInt(value)
            }
            tag(256, 2)
            tag(257, 1)
            tag(258, 16)
            tag(259, 1)
            tag(262, 1)
            tag(273, 110, 4)
            tag(278, 1)
            tag(279, 4, 4)
            data.putInt(0).putShort(30000).putShort(30001)
            source.writeBytes(data.array())
            writeTiff(
                pageCount = 2,
                quality = Quality.Tiff(TiffCompressionScheme.NONE.ordinal),
                sourceUri = { source.toUri() },
                getImage = { error("Unexpected bitmap conversion") },
                onProgress = {}
            ) { file ->
                assertEquals(2, TiffCoder.pageCount(file))
                val output = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
                var directory = output.getInt(4)
                repeat(2) {
                    val count = output.getShort(directory).toInt()
                    val strip = (0 until count).map { directory + 2 + it * 12 }
                        .first { output.getShort(it).toInt() == 273 }
                    val offset = output.getInt(strip + 8)
                    assertEquals(30000, output.getShort(offset).toInt())
                    assertEquals(30001, output.getShort(offset + 2).toInt())
                    directory = output.getInt(directory + 2 + count * 12)
                }
            }
        } finally {
            source.delete()
        }
    }
}