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

package com.t8rin.imagetoolbox.feature.video_tools.data.audio

import android.media.MediaExtractor
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessingPipeline
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.Clock
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.trackselection.ExoTrackSelection
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.FileOutputStreamSeekableMuxerOutput
import androidx.media3.muxer.WavMuxer
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.ExoPlayerAssetLoader
import com.google.common.collect.ImmutableList
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.VideoEncoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
import com.t8rin.imagetoolbox.feature.video_tools.data.input.durationUs
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import android.util.Pair as AndroidPair

internal fun Uri.audioDuration(): Long {
    val extractor = MediaExtractor()
    val audio = try {
        extractor.setDataSource(appContext, this, null)
        List(extractor.trackCount, extractor::getTrackFormat).singleOrNull {
            MediaFormatUtil.isAudioFormat(it)
        }
    } catch (_: IOException) {
        null
    } finally {
        extractor.release()
    }
    val durationMs = (audio?.durationUs ?: 0) / 1000
    if (durationMs > 0) return durationMs

    val info = videoInfo()
    require(info.audioTracks.isNotEmpty() && info.durationMs > 0) { getString(R.string.video_no_audio) }
    return info.durationMs
}

internal fun audioAssetLoader(track: Int): ExoPlayerAssetLoader.Factory =
    ExoPlayerAssetLoader.Factory(
        appContext,
        DefaultDecoderFactory.Builder(appContext).build(),
        Clock.DEFAULT,
        null,
        { AudioTrackSelector(track) },
        null,
        null
    )

private class AudioTrackSelector(
    private val track: Int
) : DefaultTrackSelector(appContext) {

    override fun selectAudioTrack(
        mappedTrackInfo: MappedTrackInfo,
        rendererFormatSupports: Array<Array<IntArray>>,
        rendererMixedMimeTypeAdaptationSupports: IntArray,
        params: Parameters
    ): AndroidPair<ExoTrackSelection.Definition, Int> {
        var index = track
        for (renderer in 0 until mappedTrackInfo.rendererCount) {
            if (mappedTrackInfo.getRendererType(renderer) != C.TRACK_TYPE_AUDIO) continue

            val groups = mappedTrackInfo.getTrackGroups(renderer)
            for (i in 0 until groups.length) {
                val group = groups[i]
                if (index < group.length) {
                    return AndroidPair(ExoTrackSelection.Definition(group, index), renderer)
                }
                index -= group.length
            }
        }
        error(getString(R.string.video_no_audio))
    }
}

internal suspend fun extractPcm(
    input: Uri,
    params: VideoParams.ExtractAudio,
    durationMs: Long,
    output: File,
    onProgress: (Float) -> Unit
) {
    if (params.format == AudioFormat.Flac) {
        FlacEncoder(
            file = output,
            context = currentCoroutineContext()
        ).use { encoder ->
            decodeAudio(
                input = input,
                params = params,
                durationMs = durationMs,
                onFormat = encoder::start,
                write = encoder::write,
                onProgress = onProgress
            )
            encoder.finish()
        }
    } else {
        val stream = FileOutputStreamSeekableMuxerOutput(output.outputStream())
        WavMuxer(stream).use { muxer ->
            var track = C.INDEX_UNSET
            decodeAudio(
                input = input,
                params = params,
                durationMs = durationMs,
                onFormat = { rate, channels ->
                    track = muxer.addTrack(
                        Format.Builder()
                            .setSampleMimeType(MimeTypes.AUDIO_RAW)
                            .setSampleRate(rate)
                            .setChannelCount(channels)
                            .setPcmEncoding(C.ENCODING_PCM_16BIT)
                            .build()
                    )
                },
                write = { buffer ->
                    muxer.writeSampleData(track, buffer, BufferInfo(0, buffer.remaining(), 0))
                },
                onProgress = onProgress
            )
        }
    }
    check(output.length() > 0) { getString(R.string.video_no_audio) }
    onProgress(1f)
}

private suspend fun decodeAudio(
    input: Uri,
    params: VideoParams.ExtractAudio,
    durationMs: Long,
    onFormat: (Int, Int) -> Unit,
    write: (ByteBuffer) -> Unit,
    onProgress: (Float) -> Unit
) {
    val effects = params.audioEffects(
        durationMs = durationMs,
        sampleRate = params.sampleRate
    )
    val pipeline = AudioProcessingPipeline(ImmutableList.copyOf(effects))
    fun drain() {
        val buffer = pipeline.output
        if (buffer.hasRemaining()) write(buffer)
    }

    try {
        decodePcmToFile(
            input = input,
            track = params.track,
            durationUs = durationMs * 1000,
            onProgress = onProgress,
            onFormat = { sampleRate, channels ->
                val format = pipeline.configure(
                    AudioProcessor.AudioFormat(sampleRate, channels, C.ENCODING_PCM_16BIT)
                )
                pipeline.flush(AudioProcessor.StreamMetadata.DEFAULT)
                onFormat(format.sampleRate, format.channelCount)
            },
            write = { buffer ->
                if (pipeline.isOperational) {
                    while (buffer.hasRemaining()) {
                        pipeline.queueInput(buffer)
                        drain()
                    }
                } else write(buffer)
            }
        )

        if (pipeline.isOperational) {
            pipeline.queueEndOfStream()
            while (!pipeline.isEnded) drain()
        }
    } finally {
        pipeline.reset()
    }
}

private suspend fun decodePcmToFile(
    input: Uri,
    track: Int,
    durationUs: Long,
    onProgress: (Float) -> Unit,
    onFormat: (Int, Int) -> Unit,
    write: (ByteBuffer) -> Unit
) {
    val context = currentCoroutineContext()
    var sampleRate = 0
    var frameBytes = 0
    var position = 0L
    val silence by lazy(LazyThreadSafetyMode.NONE) {
        ByteBuffer.allocateDirect(4096 * frameBytes).order(ByteOrder.nativeOrder())
    }
    decodePcm(
        input = input,
        track = track,
        endUs = durationUs,
        onFormat = { rate, channels ->
            if (sampleRate == 0) {
                sampleRate = rate
                frameBytes = channels * Short.SIZE_BYTES
                onFormat(rate, channels)
            } else {
                require(rate == sampleRate && channels * Short.SIZE_BYTES == frameBytes) {
                    getString(R.string.video_unsupported)
                }
            }
        },
        onBuffer = { buffer, timeUs ->
            val start = (timeUs * sampleRate + 500_000) / 1_000_000
            if (start - position > sampleRate / 1000) {
                while (position < start) {
                    context.ensureActive()
                    val frames = minOf(start - position, silence.capacity().toLong() / frameBytes)
                    silence.clear()
                    silence.limit(frames.toInt() * frameBytes)
                    write(silence)
                    position += frames
                }
            }
            position += buffer.remaining() / frameBytes
            write(buffer)
            onProgress(timeUs.toFloat() / durationUs)
        }
    )
}

internal suspend fun withAudio(
    input: Uri?,
    durationUs: Long,
    track: Int = 0,
    offsetsUs: LongArray = longArrayOf(0L),
    reverse: (Int) -> Boolean = { false },
    onProgress: (Float) -> Unit = {},
    block: suspend (VideoEncoder.Audio?) -> Unit
) = withContext(Dispatchers.IO) {
    if (input == null) return@withContext block(null)
    withPcmFile(
        block = { pcm ->
            var rate = 0
            var channels = 0
            decodePcmToFile(
                input = input,
                track = track,
                durationUs = durationUs,
                onProgress = onProgress,
                onFormat = { sampleRate, channelCount ->
                    rate = sampleRate
                    channels = channelCount
                },
                write = { buffer ->
                    while (buffer.hasRemaining()) pcm.channel.write(buffer)
                }
            )
            check(rate > 0 && channels > 0)
            val frameBytes = channels * Short.SIZE_BYTES
            val length = ((durationUs * rate + 500_000) / 1_000_000).coerceAtLeast(1)
            val offsets = offsetsUs.map { (it * rate + 500_000) / 1_000_000 }
            pcm.setLength(length * frameBytes)
            block(
                VideoEncoder.Audio(
                    sampleRate = rate,
                    channels = channels,
                    read = { start, count, buffer ->
                        var position = start
                        val end = start + count
                        while (position < end) {
                            val pass = offsets.indexOfLast { it <= position }
                            val offset = position - offsets[pass]
                            val limit = minOf(end, offsets.getOrNull(pass + 1) ?: end)
                            if (offset >= length) {
                                val silence = (limit - position).toInt() * channels
                                buffer.limit(buffer.position() + silence * Short.SIZE_BYTES)
                                repeat(silence) { buffer.putShort(0) }
                                position = limit
                                continue
                            }
                            val frames = minOf(limit - position, length - offset).toInt()
                            val reversed = reverse(pass)
                            val source = if (reversed) length - offset - frames else offset
                            pcm.seek(source * frameBytes)
                            val from = buffer.position()
                            buffer.limit(from + frames * frameBytes)
                            while (buffer.hasRemaining()) check(pcm.channel.read(buffer) > 0)
                            if (reversed) buffer.reversePcm(
                                from = from,
                                frames = frames,
                                frameBytes = frameBytes
                            )
                            position += frames
                        }
                    }
                )
            )
        }
    )
}

private inline fun withPcmFile(block: (RandomAccessFile) -> Unit) {
    val file = File.createTempFile("audio", ".pcm", appContext.cacheDir)
    try {
        RandomAccessFile(file, "rw").use(block)
    } finally {
        file.delete()
    }
}

private fun ByteBuffer.reversePcm(
    from: Int,
    frames: Int,
    frameBytes: Int
) {
    var left = from
    var right = from + (frames - 1) * frameBytes
    while (left < right) {
        for (channel in 0 until frameBytes step Short.SIZE_BYTES) {
            val sample = getShort(left + channel)
            putShort(left + channel, getShort(right + channel))
            putShort(right + channel, sample)
        }
        left += frameBytes
        right -= frameBytes
    }
}