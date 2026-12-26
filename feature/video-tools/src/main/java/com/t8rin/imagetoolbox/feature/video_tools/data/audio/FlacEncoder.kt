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

package com.t8rin.imagetoolbox.feature.video_tools.data.audio

import android.media.MediaCodec
import android.media.MediaFormat
import androidx.media3.common.MimeTypes
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import kotlin.coroutines.CoroutineContext

internal class FlacEncoder(
    file: File,
    private val context: CoroutineContext
) : AutoCloseable {

    private val output = RandomAccessFile(file, "rw")
    private val info = MediaCodec.BufferInfo()
    private lateinit var codec: MediaCodec
    private var sampleRate = 0
    private var frameSize = 0
    private var frames = 0L

    fun start(rate: Int, channels: Int) {
        val format = MediaFormat.createAudioFormat(MimeTypes.AUDIO_FLAC, rate, channels)
        format.setInteger(MediaFormat.KEY_FLAC_COMPRESSION_LEVEL, 5)
        sampleRate = rate
        frameSize = channels * Short.SIZE_BYTES
        codec = MediaCodec.createEncoderByType(MimeTypes.AUDIO_FLAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
    }

    fun write(buffer: ByteBuffer) {
        while (buffer.hasRemaining()) {
            val index = inputIndex()
            val target = checkNotNull(codec.getInputBuffer(index))
            val size = minOf(target.remaining(), buffer.remaining()) / frameSize * frameSize
            check(size > 0)
            val limit = buffer.limit()
            buffer.limit(buffer.position() + size)
            target.put(buffer)
            buffer.limit(limit)
            codec.queueInputBuffer(index, 0, size, frames * 1_000_000 / sampleRate, 0)
            frames += size / frameSize
            drain(false)
        }
    }

    fun finish() {
        check(frames > 0)
        codec.queueInputBuffer(
            inputIndex(),
            0,
            0,
            frames * 1_000_000 / sampleRate,
            MediaCodec.BUFFER_FLAG_END_OF_STREAM
        )
        drain(true)
        output.seek(0)
        check(output.readInt() == 0x664C6143)
        output.seek(18)
        val streamInfo = output.readLong()
        output.seek(18)
        output.writeLong((streamInfo and (-1L shl 36)) or frames)
    }

    private fun inputIndex(): Int {
        while (true) {
            context.ensureActive()
            val index = codec.dequeueInputBuffer(1_000)
            if (index >= 0) return index
            drain(false)
        }
    }

    private fun drain(end: Boolean) {
        while (true) {
            context.ensureActive()
            val index = codec.dequeueOutputBuffer(info, if (end) 10_000 else 0)
            when {
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED ->
                    codec.outputFormat.getByteBuffer("csd-0")?.let(::writeHeader)

                index >= 0 -> {
                    try {
                        if (info.size > 0) {
                            val buffer = checkNotNull(codec.getOutputBuffer(index))
                            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                                if (output.filePointer == 0L) writeHeader(buffer)
                            } else {
                                while (buffer.hasRemaining()) output.channel.write(buffer)
                            }
                        }
                    } finally {
                        codec.releaseOutputBuffer(index, false)
                    }
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }

                index == MediaCodec.INFO_TRY_AGAIN_LATER && !end -> return
            }
        }
    }

    private fun writeHeader(buffer: ByteBuffer) {
        if (buffer.remaining() == 34) {
            output.writeBytes("fLaC")
            output.writeInt(0x80000022.toInt())
        }
        while (buffer.hasRemaining()) output.channel.write(buffer)
    }

    override fun close() {
        output.use {
            if (::codec.isInitialized) codec.release()
        }
    }
}