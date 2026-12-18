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
import android.net.Uri
import com.github.penfeizhou.animation.io.FileReader
import com.github.penfeizhou.animation.webp.WebPDrawable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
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
        WebPDrawable { FileReader(sourceFile) }.also { drawable ->
            coroutineScope.launch {
                val decoder = drawable.frameSeqDecoder.apply { bounds }

                val frameCount = decoder.frameCount
                frameCountChannel.send(frameCount)

                val durations = List(frameCount) {
                    decoder.getFrame(it).frameDuration
                }
                durations.forEachIndexed { index, duration ->
                    if (!currentCoroutineContext().isActive) {
                        currentCoroutineContext().cancel(null)
                        return@launch
                    }
                    decoder.getFrameBitmap(index)?.let { bitmap ->
                        framesChannel.send(
                            WebpFrame(
                                bitmap = bitmap,
                                duration = duration
                            )
                        )
                    }
                }

                frameCountChannel.close()
                framesChannel.close()
                currentCoroutineContext().cancel()
                drawable.stop()
                decoder.stop()
            }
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