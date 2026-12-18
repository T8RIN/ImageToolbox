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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.CompressFormat
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert
import org.junit.Test
import org.junit.function.ThrowingRunnable
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.nio.file.Files

@RunWith(AndroidJUnit4::class)
class ClearAttributesInstrumentedTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val files = ArrayList<File>()

    @After
    fun cleanUp() {
        for (file in files) file.delete()
    }

    @Test
    @Throws(IOException::class)
    fun clearsAllWritableFormatsAndAllowsNewAttributesAndSubsequentSaves() {
        for (file in images()) {
            val exif = ExifInterface(file)
            exif.setAttribute(ExifInterface.TAG_ARTIST, PRIVATE_DATA)
            exif.setAttribute(
                ExifInterface.TAG_XMP,
                "<x:xmpmeta>" + PRIVATE_DATA + "</x:xmpmeta>"
            )
            exif.saveAttributes()
            Assert.assertEquals(
                file.name, PRIVATE_DATA,
                ExifInterface(file).getAttribute(ExifInterface.TAG_ARTIST)
            )

            exif.clearAttributes()
            Assert.assertNull(exif.getAttribute(ExifInterface.TAG_ARTIST))
            Assert.assertNull(exif.getAttribute(ExifInterface.TAG_XMP))
            Assert.assertFalse(exif.hasThumbnail())
            exif.setAttribute(ExifInterface.TAG_ARTIST, "new artist")
            exif.saveAttributes()
            Assert.assertEquals(
                file.name, "new artist",
                ExifInterface(file).getAttribute(ExifInterface.TAG_ARTIST)
            )
            Assert.assertFalse(file.name, text(file).contains(PRIVATE_DATA))

            exif.clearAttributes()
            exif.saveAttributes()
            val reopened = ExifInterface(file)
            Assert.assertNull(
                file.name,
                reopened.getAttribute(ExifInterface.TAG_ARTIST)
            )
            Assert.assertNull(
                file.name,
                reopened.getAttribute(ExifInterface.TAG_XMP)
            )
            Assert.assertFalse(file.name, text(file).contains("new artist"))
            exif.setAttribute(ExifInterface.TAG_ARTIST, "edited again")
            exif.saveAttributes()
            Assert.assertEquals(
                file.name, "edited again",
                ExifInterface(file).getAttribute(ExifInterface.TAG_ARTIST)
            )
        }
    }

    @Test
    @Throws(IOException::class)
    fun nativeDecodersReturnTheSamePixelsAfterClearing() {
        for (file in images()) {
            if (file.name.endsWith(".tiff") || file.name.endsWith(".jxl")
                || file.name.endsWith(".jp2")
            ) {
                continue
            }
            val before = BitmapFactory.decodeFile(file.absolutePath)
            Assert.assertNotNull(file.name, before)
            var after: Bitmap? = null
            try {
                val exif = ExifInterface(file)
                exif.setAttribute(ExifInterface.TAG_ARTIST, PRIVATE_DATA)
                exif.saveAttributes()
                exif.clearAttributes()
                exif.saveAttributes()
                after = BitmapFactory.decodeFile(file.absolutePath)
                Assert.assertNotNull(file.name, after)
                Assert.assertEquals(before!!.width.toLong(), after.width.toLong())
                Assert.assertEquals(before.height.toLong(), after.height.toLong())
                Assert.assertArrayEquals(file.name, Companion.pixels(before), pixels(after))
            } finally {
                before!!.recycle()
                if (after != null) after.recycle()
            }
        }
    }

    @Test
    @Throws(IOException::class)
    fun clearsWritableFileDescriptorsAndTruncatesTheirOldMetadataTail() {
        for (file in images()) {
            val initial = ExifInterface(file)
            initial.setAttribute(ExifInterface.TAG_ARTIST, PRIVATE_DATA)
            initial.saveAttributes()
            ParcelFileDescriptor.open(
                file,
                ParcelFileDescriptor.MODE_READ_WRITE
            ).use { descriptor ->
                val exif = ExifInterface(descriptor.getFileDescriptor())
                exif.clearAttributes()
                exif.saveAttributes()
                Assert.assertTrue(descriptor.getFileDescriptor().valid())
                Assert.assertFalse(file.name, text(file).contains(PRIVATE_DATA))
                Assert.assertNull(ExifInterface(file).getAttribute(ExifInterface.TAG_ARTIST))
            }
        }
    }

    @Test
    @Throws(IOException::class)
    fun removesExifThumbnailAndOrientation() {
        val file = bitmapFile("thumbnail.jpg", CompressFormat.JPEG)
        val original = Files.readAllBytes(file.toPath())
        val thumbnail = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        var thumbnailBytes: ByteArray?
        try {
            thumbnail.eraseColor(Color.MAGENTA)
            val bytes = ByteArrayOutputStream()
            thumbnail.compress(CompressFormat.JPEG, 90, bytes)
            thumbnailBytes = bytes.toByteArray()
        } finally {
            thumbnail.recycle()
        }
        val artist: ByteArray = (PRIVATE_DATA + "\u0000").toByteArray(StandardCharsets.US_ASCII)
        val thumbnailOffset = 80 + artist.size
        val tiff = ByteBuffer.allocate(thumbnailOffset + thumbnailBytes.size)
            .order(ByteOrder.LITTLE_ENDIAN)
        tiff.put(byteArrayOf('I'.code.toByte(), 'I'.code.toByte(), 42, 0)).putInt(8)
            .putShort(2.toShort())
        tiff.putShort(274.toShort()).putShort(3.toShort()).putInt(1).putInt(6)
        tiff.putShort(315.toShort()).putShort(2.toShort()).putInt(artist.size).putInt(80)
        tiff.putInt(38).putShort(3.toShort())
        tiff.putShort(259.toShort()).putShort(3.toShort()).putInt(1).putInt(6)
        tiff.putShort(513.toShort()).putShort(4.toShort()).putInt(1).putInt(thumbnailOffset)
        tiff.putShort(514.toShort()).putShort(4.toShort()).putInt(1).putInt(thumbnailBytes.size)
        tiff.putInt(0).put(artist).put(thumbnailBytes)
        FileOutputStream(file).use { output ->
            output.write(original, 0, 2)
            output.write(byteArrayOf(0xff.toByte(), 0xe1.toByte()))
            val length = tiff.capacity() + 8
            output.write(length shr 8)
            output.write(length)
            output.write(
                byteArrayOf(
                    'E'.code.toByte(),
                    'x'.code.toByte(),
                    'i'.code.toByte(),
                    'f'.code.toByte(),
                    0,
                    0
                )
            )
            output.write(tiff.array())
            output.write(original, 2, original.size - 2)
        }
        val exif = ExifInterface(file)
        Assert.assertTrue(exif.hasThumbnail())
        Assert.assertNotNull(exif.thumbnail)
        Assert.assertEquals(90, exif.rotationDegrees.toLong())
        exif.clearAttributes()
        Assert.assertNull(exif.thumbnail)
        exif.saveAttributes()
        Assert.assertFalse(ExifInterface(file).hasThumbnail())
        Assert.assertEquals(0, ExifInterface(file).rotationDegrees.toLong())
        Assert.assertArrayEquals(original, Files.readAllBytes(file.toPath()))
    }

    @Test
    @Throws(IOException::class)
    fun failedCleanupLeavesTheOriginalFileIntact() {
        val file = newFile("truncated.jpg")
        val truncated =
            byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte(), 0xe1.toByte(), 0, 40, 1, 2)
        Files.write(file.toPath(), truncated)
        val exif = ExifInterface(file)
        exif.clearAttributes()
        Assert.assertThrows<IOException?>(
            IOException::class.java,
            ThrowingRunnable { exif.saveAttributes() })
        Assert.assertArrayEquals(truncated, Files.readAllBytes(file.toPath()))
    }

    @Test
    @Throws(IOException::class)
    fun inputStreamsRetainTheExistingSaveRestriction() {
        val file = bitmapFile("stream.png", CompressFormat.PNG)
        val exif = ExifInterface(ByteArrayInputStream(Files.readAllBytes(file.toPath())))
        exif.clearAttributes()
        Assert.assertThrows<IOException?>(
            IOException::class.java,
            ThrowingRunnable { exif.saveAttributes() })
    }

    @Throws(IOException::class)
    private fun images(): MutableList<File> {
        val images = ArrayList<File>()
        images.add(bitmapFile("image.jpg", CompressFormat.JPEG))
        images.add(bitmapFile("image.png", CompressFormat.PNG))
        images.add(bitmapFile("image.webp", CompressFormat.WEBP_LOSSLESS))
        for (extension in listOf("heic", "avif")) {
            images.add(newFile("image.$extension").apply { writeTestImage() })
        }
        for (extension in listOf("jxl", "tiff", "jp2")) {
            val file = newFile("image." + extension)
            InstrumentationRegistry.getInstrumentation()
                .context.assets.open("metadata_round_trip/rich.$extension").use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
            images.add(file)
        }
        return images
    }

    @Throws(IOException::class)
    private fun bitmapFile(name: String, format: CompressFormat): File {
        val bitmap = Bitmap.createBitmap(16, 12, Bitmap.Config.ARGB_8888)
        try {
            for (y in 0..<bitmap.height) {
                for (x in 0..<bitmap.width) {
                    bitmap.setPixel(x, y, Color.rgb(x * 16, y * 20, (x + y) * 9))
                }
            }
            val file = newFile(name)
            FileOutputStream(file).use { output ->
                Assert.assertTrue(bitmap.compress(format, 95, output))
            }
            return file
        } finally {
            bitmap.recycle()
        }
    }

    private fun newFile(name: String): File {
        val file = File(context.cacheDir, name)
        files.add(file)
        return file
    }

    companion object {
        private const val PRIVATE_DATA = "private metadata to remove"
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

        @Throws(IOException::class)
        private fun text(file: File): String {
            return String(Files.readAllBytes(file.toPath()), StandardCharsets.ISO_8859_1)
        }
    }
}