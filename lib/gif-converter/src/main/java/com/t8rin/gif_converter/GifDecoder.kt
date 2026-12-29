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

package com.t8rin.gif_converter

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import com.t8rin.trickle.GifDecoder as NativeGifDecoder

class GifDecoder : Closeable {

    private var decoder: NativeGifDecoder? = null
    private var frame: Bitmap? = null

    val loopCount: Int
        get() = decoder?.loopCount ?: 1

    val frameCount: Int
        get() = decoder?.delays?.size ?: 0

    var currentFrameIndex = -1
        private set

    val nextDelay: Int
        get() = getDelay(currentFrameIndex)

    // The same bitmap is updated on every frame. Copy it to retain a previous frame.
    val nextFrame: Bitmap?
        get() {
            val current = decoder ?: return null
            if (currentFrameIndex < 0) return null

            val bitmap = frame ?: createBitmap(current.width, current.height).also { frame = it }
            return bitmap.takeIf { current.renderFrame(currentFrameIndex, it) }
        }

    fun advance() {
        if (frameCount > 0) currentFrameIndex = (currentFrameIndex + 1) % frameCount
    }

    fun getDelay(n: Int): Int = decoder?.delays?.getOrNull(n) ?: -1

    fun read(inputStream: InputStream?, contentLength: Int): Int {
        close()
        if (inputStream == null) return STATUS_OPEN_ERROR

        val data = try {
            inputStream.use { input ->
                val buffer = ByteArrayOutputStream(contentLength.coerceAtLeast(DEFAULT_BUFFER_SIZE))
                input.copyTo(buffer)
                buffer.toByteArray()
            }
        } catch (e: IOException) {
            e.makeLog(TAG, Logger.Level.Warn) { "Error reading data from stream" }
            return STATUS_OPEN_ERROR
        }
        return open(data)
    }

    fun read(data: ByteArray?): Int {
        close()
        if (data == null) return STATUS_OPEN_ERROR
        return open(data)
    }

    private fun open(data: ByteArray): Int {
        decoder = NativeGifDecoder.open(data) ?: return STATUS_FORMAT_ERROR
        return STATUS_OK
    }

    override fun close() {
        decoder?.close()
        decoder = null
        frame = null
        currentFrameIndex = -1
    }

    companion object {
        private const val TAG = "GifDecoder"

        const val STATUS_OK = 0
        const val STATUS_FORMAT_ERROR = 1
        const val STATUS_OPEN_ERROR = 2
    }
}