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

package com.t8rin.awebp.decoder

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.graphics.createBitmap
import com.github.penfeizhou.animation.io.FileReader
import com.github.penfeizhou.animation.webp.decode.WebPDecoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream

class AnimatedWebpDecoder(
    private val sourceFile: File,
    private val coroutineScope: CoroutineScope
) {
    constructor(
        context: Context,
        sourceUri: Uri,
        coroutineScope: CoroutineScope
    ) : this(
        sourceFile = sourceUri.toFile(context),
        coroutineScope = coroutineScope
    )

    private val framesChannel: Channel<WebpFrame> = Channel(Channel.BUFFERED)
    fun frames(): Flow<WebpFrame> = framesChannel.receiveAsFlow()

    private val frameCountChannel: Channel<Int> = Channel(Channel.BUFFERED)
    fun frameCount(): Flow<Int> = frameCountChannel.receiveAsFlow()

    init {
        coroutineScope.launch {
            try {
                decode(
                    sourceFile = sourceFile,
                    onInfo = { _, _, durations -> frameCountChannel.send(durations.size) },
                    onFrame = framesChannel::send
                )
            } finally {
                frameCountChannel.close()
                framesChannel.close()
            }
        }
    }

    companion object {
        suspend fun decode(
            sourceFile: File,
            onInfo: suspend (width: Int, height: Int, durations: List<Int>) -> Unit,
            onFrame: (suspend (WebpFrame) -> Unit)? = null
        ) {
            val reader = FileReader(sourceFile)
            try {
                val decoder = SequentialWebpDecoder(reader)
                val bounds = decoder.bounds
                val durations = List(decoder.frameCount) { decoder.getFrame(it).frameDuration }
                onInfo(bounds.width(), bounds.height(), durations)
                if (onFrame == null) return
                durations.forEachIndexed { index, duration ->
                    currentCoroutineContext().ensureActive()
                    onFrame(
                        WebpFrame(
                            bitmap = decoder.nextFrame(index),
                            duration = duration
                        )
                    )
                }
            } finally {
                reader.close()
            }
        }
    }
}

private class SequentialWebpDecoder(reader: FileReader) : WebPDecoder({ reader }, null) {

    fun nextFrame(index: Int): Bitmap {
        frameIndex = index
        renderFrame(getFrame(index))
        frameBuffer.rewind()
        return createBitmap(bounds.width(), bounds.height()).apply {
            copyPixelsFromBuffer(frameBuffer)
        }
    }

}

private fun Uri.inputStream(
    context: Context
): InputStream? = context
    .contentResolver
    .openInputStream(this)

private fun Uri.toFile(
    context: Context
): File {
    val file = File(context.cacheDir, "temp.webp")
    inputStream(context)?.use { stream ->
        stream.copyTo(file.outputStream())
    }
    return file
}