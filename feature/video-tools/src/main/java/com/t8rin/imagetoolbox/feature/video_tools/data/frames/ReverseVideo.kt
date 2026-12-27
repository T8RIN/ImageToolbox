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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.frames

import android.media.Image
import android.media.MediaFormat
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.withAudio
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.VideoEncoder
import com.t8rin.imagetoolbox.feature.video_tools.data.input.durationUs
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import kotlin.math.roundToInt

internal object ReverseVideo {

    suspend fun export(
        input: Uri,
        params: VideoParams.Reverse,
        output: File,
        onProgress: (Float) -> Unit
    ) {
        MediaDecoder(
            input = input,
            video = true
        ).use { decoder ->
            val format = decoder.format
            val width = format.getInteger(MediaFormat.KEY_WIDTH) and -2
            val height = format.getInteger(MediaFormat.KEY_HEIGHT) and -2
            val durationUs =
                format.durationUs.takeIf { it > 0 } ?: (input.videoInfo().durationMs * 1000)
            val fps =
                MediaFormatUtil.getFloatFromIntOrFloat(format, MediaFormat.KEY_FRAME_RATE, 30f)
                    .roundToInt().coerceAtLeast(1)
            require(width > 0 && height > 0 && durationUs > 0 && params.repeats > 0)
            val passes = if (params.boomerang) 2 else 1
            val offsets = LongArray(params.repeats * passes) { pass ->
                pass * durationUs + (pass / passes) * params.loopPauseMs * 1000L
            }
            val totalUs = offsets.last() + durationUs + params.holdEndMs * 1000L

            val audioProgress = if (decoder.hasAudio) 0.1f else 0f
            withAudio(
                input = input.takeIf { decoder.hasAudio },
                durationUs = durationUs,
                offsetsUs = offsets,
                reverse = { params.reverseAudio && params.isReversed(it) },
                onProgress = { onProgress(it * audioProgress) },
                block = { audio ->
                    VideoEncoder(
                        output = output,
                        width = width,
                        height = height,
                        frameRate = fps,
                        bitrate = MediaFormatUtil.getInteger(format, MediaFormat.KEY_BIT_RATE, 0),
                        rotation = MediaFormatUtil.getInteger(format, MediaFormat.KEY_ROTATION, 0),
                        audio = audio,
                        sourceFormat = format
                    ).use { encoder ->
                        val frames = FrameBuffer(
                            width = width,
                            height = height,
                            fps = fps
                        )
                        offsets.forEachIndexed { pass, offsetUs ->
                            suspend fun write(ptsUs: Long, frame: ByteArray) {
                                val timeUs = offsetUs + ptsUs
                                encoder.queue(
                                    ptsUs = timeUs,
                                    draw = { frames.write(it, frame) }
                                )
                                onProgress(audioProgress + (1f - audioProgress) * timeUs / totalUs)
                            }

                            if (params.isReversed(pass)) {
                                frames.reverse(
                                    decoder = decoder,
                                    durationUs = durationUs,
                                    writeFrame = ::write
                                )
                            } else {
                                decoder.frames(
                                    startUs = 0,
                                    endUs = durationUs,
                                    onFrame = { image, ptsUs ->
                                        write(ptsUs, frames.read(image, 0))
                                    }
                                )
                            }
                        }
                        encoder.finish(totalUs)
                    }
                }
            )
            onProgress(1f)
        }
    }

    private fun VideoParams.Reverse.isReversed(pass: Int): Boolean =
        if (boomerang) pass % 2 == 1 else reverse

    internal class FrameBuffer(
        private val width: Int,
        private val height: Int,
        fps: Int
    ) {
        private val frameSize = width * height * 3 / 2
        private val capacity =
            (minOf(Runtime.getRuntime().maxMemory() / 6, 48L * 1024 * 1024) / frameSize)
                .toInt().coerceIn(1, 90)
        private val windowUs = (capacity * 1_000_000L / fps).coerceAtLeast(1)
        private val buffers = arrayOfNulls<ByteArray>(capacity)
        private val timestamps = LongArray(capacity)
        private val row = ByteArray(width)

        suspend fun reverse(
            decoder: MediaDecoder,
            durationUs: Long,
            writeFrame: suspend (Long, ByteArray) -> Unit
        ) {
            var endUs = durationUs
            var nextUs = durationUs
            while (endUs > 0) {
                currentCoroutineContext().ensureActive()
                val startUs = (endUs - windowUs).coerceAtLeast(0)
                var count = 0
                decoder.frames(
                    startUs = startUs,
                    endUs = endUs,
                    onFrame = { image, ptsUs ->
                        val slot = count++ % capacity
                        timestamps[slot] = ptsUs
                        read(image, slot)
                    }
                )

                for (index in count - 1 downTo (count - capacity).coerceAtLeast(0)) {
                    val slot = index % capacity
                    writeFrame(durationUs - nextUs, checkNotNull(buffers[slot]))
                    nextUs = timestamps[slot]
                }
                endUs = if (count > capacity) nextUs else startUs
            }
        }

        fun read(image: Image, slot: Int): ByteArray {
            val buffer = buffers[slot] ?: ByteArray(frameSize).also { buffers[slot] = it }
            copy(image, buffer, toImage = false)
            return buffer
        }

        fun write(image: Image, buffer: ByteArray) = copy(image, buffer, toImage = true)

        private fun copy(image: Image, buffer: ByteArray, toImage: Boolean) {
            val crop = image.cropRect
            var offset = 0
            image.planes.forEachIndexed { index, plane ->
                val shift = if (index == 0) 0 else 1
                val columns = width shr shift
                val rows = height shr shift
                val stride = plane.pixelStride
                val left = (crop.left shr shift) * stride
                val top = crop.top shr shift
                val bytes = plane.buffer
                if (stride == 1 && plane.rowStride == columns) {
                    bytes.position(top * columns)
                    val size = rows * columns
                    if (toImage) bytes.put(buffer, offset, size) else bytes.get(
                        buffer,
                        offset,
                        size
                    )
                    offset += size
                    return@forEachIndexed
                }
                for (y in 0 until rows) {
                    val start = (top + y) * plane.rowStride + left
                    bytes.position(start)
                    if (stride == 1) {
                        if (toImage) bytes.put(buffer, offset, columns)
                        else bytes.get(buffer, offset, columns)
                    } else {
                        val size = (columns - 1) * stride + 1
                        bytes.get(row, 0, size)
                        if (toImage) {
                            for (x in 0 until columns) row[x * stride] = buffer[offset + x]
                            bytes.position(start)
                            bytes.put(row, 0, size)
                        } else {
                            for (x in 0 until columns) buffer[offset + x] = row[x * stride]
                        }
                    }
                    offset += columns
                }
            }
        }
    }
}