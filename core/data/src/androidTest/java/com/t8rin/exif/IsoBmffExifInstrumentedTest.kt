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

package com.t8rin.exif

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.radzivon.bartoshyk.avif.coder.AvifEncodingOptions
import com.radzivon.bartoshyk.avif.coder.Coder
import com.radzivon.bartoshyk.avif.coder.HevcEncodingOptions
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.File
import java.io.RandomAccessFile

@RunWith(AndroidJUnit4::class)
class IsoBmffExifInstrumentedTest {
    @Test
    @Throws(Exception::class)
    fun androidReadsCaptureDateAndLocationAfterSaving() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (name in listOf(".heic", ".avif")) {
            val file = File.createTempFile("exif-compatibility-", name, context.cacheDir)
            try {
                file.writeTestImage()
                val original = BitmapFactory.decodeFile(file.absolutePath)
                Assert.assertNotNull(name, original)
                try {
                    for (save in 0..1) {
                        val date = if (save == 0) "2026:11:11 12:47:17" else "2026:11:12 13:48:18"
                        ParcelFileDescriptor.open(
                            file,
                            ParcelFileDescriptor.MODE_READ_WRITE
                        ).use { descriptor ->
                            val exif = ExifInterface(descriptor.fileDescriptor)
                            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, date)
                            exif.setAttribute(
                                ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
                                "+03:00"
                            )
                            exif.setLatLong(51.5, -0.125)
                            exif.saveAttributes()
                        }
                        // Read through Android's item table, bypassing our private UUID fallback.
                        val bytes: ByteArray
                        MediaMetadataRetriever().use { reader ->
                            reader.setDataSource(file.absolutePath)
                            val offset: String? = reader.extractMetadata(
                                MediaMetadataRetriever.METADATA_KEY_EXIF_OFFSET
                            )
                            val length: String? = reader.extractMetadata(
                                MediaMetadataRetriever.METADATA_KEY_EXIF_LENGTH
                            )
                            Assert.assertNotNull(name + "/EXIF offset", offset)
                            Assert.assertNotNull(name + "/EXIF length", length)
                            bytes = ByteArray(requireNotNull(length).toInt())
                            RandomAccessFile(file, "r").use { input ->
                                input.seek(requireNotNull(offset).toLong())
                                input.readFully(bytes)
                            }
                        }
                        Assert.assertArrayEquals(
                            byteArrayOf(
                                'E'.code.toByte(),
                                'x'.code.toByte(),
                                'i'.code.toByte(),
                                'f'.code.toByte(),
                                0,
                                0
                            ),
                            bytes.copyOf(6)
                        )
                        val extracted = ExifInterface(
                            ByteArrayInputStream(bytes),
                            ExifInterface.STREAM_TYPE_EXIF_DATA_ONLY
                        )
                        Assert.assertEquals(
                            name, date,
                            extracted.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                        )
                        Assert.assertEquals(
                            "+03:00",
                            extracted.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)
                        )
                        Assert.assertArrayEquals(
                            doubleArrayOf(51.5, -0.125),
                            extracted.latLong,
                            0.000001
                        )

                        val decoded = BitmapFactory.decodeFile(file.absolutePath)
                        Assert.assertNotNull(name, decoded)
                        try {
                            Assert.assertEquals(
                                original!!.width.toLong(),
                                decoded!!.width.toLong()
                            )
                            Assert.assertEquals(
                                original.height.toLong(),
                                decoded.height.toLong()
                            )
                            Assert.assertArrayEquals(
                                pixels(original),
                                pixels(decoded)
                            )
                        } finally {
                            decoded!!.recycle()
                        }
                    }
                } finally {
                    original!!.recycle()
                }
            } finally {
                file.delete()
            }
        }
    }

    companion object {
        private fun pixels(bitmap: Bitmap): IntArray {
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(
                pixels,
                0,
                bitmap.width,
                0,
                0,
                bitmap.width,
                bitmap.height
            )
            return pixels
        }
    }
}

internal fun File.writeTestImage() {
    val image = createBitmap(64, 48)
    try {
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                image[x, y] = android.graphics.Color.rgb(x * 4, y * 5, (x + y) * 2)
            }
        }
        val coder = Coder()
        writeBytes(
            when (extension) {
                "heic" -> coder.encodeHeic(bitmap = image, options = HevcEncodingOptions())
                "avif" -> coder.encodeAvif(bitmap = image, options = AvifEncodingOptions())
                else -> error(extension)
            }
        )
    } finally {
        image.recycle()
    }
}