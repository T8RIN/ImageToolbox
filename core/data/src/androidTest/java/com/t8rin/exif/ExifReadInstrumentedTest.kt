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

import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile

@RunWith(AndroidJUnit4::class)
class ExifReadInstrumentedTest {
    @Test
    @Throws(IOException::class)
    fun readsTiffFromPipe() {
        val pipe = ParcelFileDescriptor.createPipe()
        ParcelFileDescriptor.AutoCloseInputStream(pipe[0]).use { input ->
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                val tiff = java.nio.ByteBuffer.allocate(38)
                    .putShort(0x4d4d).putShort(42).putInt(8).putShort(2)
                    .putShort(256).putShort(4).putInt(1).putInt(16)
                    .putShort(257).putShort(4).putInt(1).putInt(12)
                    .putInt(0)
                output.write(tiff.array())
            }
            val exif = ExifInterface(input)
            Assert.assertEquals(
                16,
                exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, -1).toLong()
            )
            Assert.assertEquals(
                12,
                exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, -1).toLong()
            )
        }
    }

    @Test
    @Throws(IOException::class)
    fun readsTrailingDirectoryWithoutReadingImageData() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val file = File.createTempFile("exif-offset-", ".tiff", cache)
        val start = 32
        val directory = 16 * 1024 * 1024
        try {
            RandomAccessFile(file, "rw").use { output ->
                output.seek(start.toLong())
                output.writeBytes("MM")
                output.writeShort(42)
                output.writeInt(directory)
                output.writeBytes("Artist\u0000")
                output.seek((start + directory).toLong())
                output.writeShort(2)
                output.writeShort(315) // Artist, stored before the directory
                output.writeShort(2)
                output.writeInt(7)
                output.writeInt(8)
                output.writeShort(274) // Orientation
                output.writeShort(3)
                output.writeInt(1)
                output.writeShort(6)
                output.writeShort(0)
                output.writeInt(0)
            }
            limitedInput(file).use { input ->
                input.channel.position(start.toLong())
                val exif = ExifInterface(input)
                Assert.assertEquals("Artist", exif.getAttribute(ExifInterface.TAG_ARTIST))
                Assert.assertEquals(90, exif.rotationDegrees.toLong())
                Assert.assertTrue(input.getFD().valid())
            }
        } finally {
            file.delete()
        }
    }

    @Test
    @Throws(IOException::class)
    fun readsContainerTagsWithoutCopyingTheWholeFile() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        for (name in arrayOf("rich.heic", "rich.avif", "rich.jxl", "rich.jp2")) {
            val file = File.createTempFile("exif-container-", name, cache)
            try {
                InstrumentationRegistry.getInstrumentation().context
                    .assets.open("metadata_round_trip/$name").use { asset ->
                        FileOutputStream(file).use { output ->
                            asset.copyTo(output)
                        }
                    }
                val exif = ExifInterface(file)
                exif.setAttribute(ExifInterface.TAG_ARTIST, "Artist")
                exif.saveAttributes()
                RandomAccessFile(file, "rw").use { output ->
                    output.seek(output.length())
                    output.writeInt(1024 * 1024)
                    output.writeBytes("free")
                    output.setLength(output.length() + 1024 * 1024 - 8)
                }
                limitedInput(file).use { input ->
                    Assert.assertEquals(
                        name, "Artist",
                        ExifInterface(input).getAttribute(ExifInterface.TAG_ARTIST)
                    )
                }
            } finally {
                file.delete()
            }
        }
    }

    companion object {
        @Throws(IOException::class)
        private fun limitedInput(file: File?): FileInputStream {
            return object : FileInputStream(file) {
                private var bytesRead = 0

                @Throws(IOException::class)
                override fun read(buffer: ByteArray?, offset: Int, length: Int): Int {
                    val count = super.read(buffer, offset, length)
                    bytesRead += maxOf(0, count)
                    Assert.assertTrue("Read " + bytesRead + " bytes", bytesRead < 64 * 1024)
                    return count
                }
            }
        }
    }
}