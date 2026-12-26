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

package com.t8rin.awebp.encoder

import android.graphics.Bitmap
import android.graphics.Color
import com.github.penfeizhou.animation.io.FileReader
import com.github.penfeizhou.animation.io.StreamReader
import kotlinx.coroutines.runInterruptible
import java.io.File
import java.io.InputStream

class AnimatedWebpEncoder(
    private val quality: Int,
    private val loopCount: Int = -1,
    private val backgroundColor: Int = Color.TRANSPARENT
) {
    private var isGif: Boolean = false

    private var encoder: WebpEncoder = WebpEncoder()

    fun loadGif(gifFile: File): AnimatedWebpEncoder = apply {
        isGif = true
        encoder = WebpEncoder.fromGif { FileReader(gifFile) }
    }

    fun loadGif(gifInputStream: InputStream): AnimatedWebpEncoder = apply {
        isGif = true
        // GifFrame resets the reader to revisit the compressed data for each frame.
        val input = gifInputStream.buffered().apply { mark(Int.MAX_VALUE) }
        encoder = WebpEncoder.fromGif { StreamReader(input) }
    }

    fun addFrame(
        bitmap: Bitmap,
        duration: Int
    ): AnimatedWebpEncoder = apply {
        isGif = false
        encoder.addFrame(bitmap, duration)
    }

    suspend fun encode(): ByteArray = runInterruptible {
        encoder
            .apply {
                if (!isGif) {
                    if (loopCount > 0) loopCount(loopCount)
                    backgroundColor(backgroundColor)
                }
            }
            .quality(quality)
            .build()
    }

    suspend fun encodeTo(
        file: File,
        width: Int,
        height: Int,
        writeFrames: suspend ((Bitmap, Int) -> Unit) -> Unit
    ) {
        WebpEncoder()
            .loopCount(loopCount.coerceAtLeast(0))
            .backgroundColor(backgroundColor)
            .quality(quality)
            .writeTo(file, width, height, writeFrames)
    }

}