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

import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.system.ErrnoException
import android.system.Os
import android.util.Log
import androidx.annotation.RequiresApi
import java.io.Closeable
import java.io.FileDescriptor
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

internal object ExifInterfaceUtils {
    private const val TAG = "ExifInterfaceUtils"

    /**
     * Copies all of the bytes from input to `out`. Neither stream is closed.
     * Returns the total number of bytes transferred.
     */
    @Throws(IOException::class)
    fun copy(input: InputStream, out: OutputStream): Int {
        var total = 0
        val buffer = ByteArray(8192)
        var c: Int
        while ((input.read(buffer).also { c = it }) != -1) {
            total += c
            out.write(buffer, 0, c)
        }
        return total
    }

    /**
     * Copies the given number of the bytes from input to `out`. Neither stream is
     * closed.
     */
    @Throws(IOException::class)
    fun copy(input: InputStream, out: OutputStream, numBytes: Int) {
        var remainder = numBytes
        val buffer = ByteArray(8192)
        while (remainder > 0) {
            val bytesToRead: Int = minOf(remainder, 8192)
            val bytesRead = input.read(buffer, 0, bytesToRead)
            if (bytesRead != bytesToRead) {
                throw IOException(
                    "Failed to copy the given amount of bytes from the input"
                            + "stream to the output stream."
                )
            }
            remainder -= bytesRead
            out.write(buffer, 0, bytesRead)
        }
    }

    /**
     * Convert given int[] to long[]. If long[] is given, just return it.
     * Return null for other types of input.
     */
    fun convertToLongArray(inputObj: Any?): LongArray? {
        if (inputObj is IntArray) {
            val input = inputObj
            val result = LongArray(input.size)
            for (i in input.indices) {
                result[i] = input[i].toLong()
            }
            return result
        } else if (inputObj is LongArray) {
            return inputObj
        }
        return null
    }

    fun startsWith(cur: ByteArray?, `val`: ByteArray?): Boolean {
        if (cur == null || `val` == null) {
            return false
        }
        if (cur.size < `val`.size) {
            return false
        }
        for (i in `val`.indices) {
            if (cur[i] != `val`[i]) {
                return false
            }
        }
        return true
    }

    fun parseSubSeconds(subSec: String): Long {
        try {
            val len: Int = minOf(subSec.length, 3)
            var sub: Long = subSec.substring(0, len).toLong()
            for (i in len..2) {
                sub *= 10
            }
            return sub
        } catch (e: NumberFormatException) {
            // Ignored
        }
        return 0L
    }

    /**
     * Closes 'closeable', ignoring any checked exceptions. Does nothing if 'closeable' is null.
     */
    fun closeQuietly(closeable: Closeable?) {
        if (closeable != null) {
            try {
                closeable.close()
            } catch (rethrown: RuntimeException) {
                throw rethrown
            } catch (ignored: Exception) {
            }
        }
    }

    /**
     * Closes a file descriptor that has been duplicated.
     */
    fun closeFileDescriptor(fd: FileDescriptor?) {
        try {
            Os.close(fd)
        } catch (ex: ErrnoException) {
            Log.e(TAG, "Error closing fd.", ex)
        }
    }

    @RequiresApi(23)
    internal object Api23Impl {
        fun setDataSource(retriever: MediaMetadataRetriever, dataSource: MediaDataSource?) {
            retriever.setDataSource(dataSource)
        }
    }
}