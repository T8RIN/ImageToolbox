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

package com.t8rin.imagetoolbox.feature.video_tools.data.codec

import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
import android.media.MediaCodecInfo.CodecProfileLevel.AACObjectLC
import android.media.MediaFormat
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.Mp4OrientationData
import androidx.media3.extractor.AacUtil
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Mp4Muxer
import androidx.media3.muxer.MuxerUtil
import androidx.media3.muxer.SeekableMuxerOutput
import androidx.media3.transformer.EncoderUtil
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.getString
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer

internal class VideoEncoder(
    output: File,
    width: Int,
    height: Int,
    frameRate: Int,
    bitrate: Int,
    rotation: Int = 0,
    private val audio: Audio? = null,
    sourceFormat: MediaFormat? = null
) : AutoCloseable {

    class Audio(
        val sampleRate: Int,
        val channels: Int,
        val read: (startFrame: Long, frames: Int, destination: ByteBuffer) -> Unit
    )

    private val muxer = Mp4Muxer.Builder(SeekableMuxerOutput.of(output.absolutePath))
        .setAttemptStreamableOutputEnabled(false)
        .build()
        .apply {
            if (rotation != 0) addMetadataEntry(Mp4OrientationData(rotation))
        }

    private val frameSize = width * height * 3 / 2
    private val videoTrack = Track(
        format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height)
            .apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            val bitsPerSecond = bitrate.takeIf { it > 0 }
                ?: (width.toLong() * height * frameRate / 5).coerceIn(
                    256_000,
                    Int.MAX_VALUE.toLong()
                ).toInt()
            setInteger(MediaFormat.KEY_BIT_RATE, bitsPerSecond)
            if (sourceFormat != null) {
                listOf(
                    MediaFormat.KEY_COLOR_RANGE,
                    MediaFormat.KEY_COLOR_STANDARD,
                    MediaFormat.KEY_COLOR_TRANSFER
                ).forEach { key ->
                    if (sourceFormat.containsKey(key)) setInteger(key, sourceFormat.getInteger(key))
                }
            }
        }
    )

    private val audioTrack = audio?.let {
        Track(
            format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                it.sampleRate,
                it.channels
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, if (it.channels == 1) 96_000 else 192_000)
            }
        )
    }
    private var audioFrames = 0L

    suspend fun queue(
        ptsUs: Long,
        draw: (Image) -> Unit
    ) {
        videoTrack.queue(
            ptsUs = ptsUs,
            fill = { codec, index ->
                draw(checkNotNull(codec.getInputImage(index)))
                frameSize
            }
        )
        writeAudioUntil(ptsUs)
    }

    private suspend fun writeAudioUntil(timeUs: Long) {
        val source = audio ?: return
        val track = audioTrack ?: return
        val frameBytes = source.channels * Short.SIZE_BYTES
        val target = (timeUs * source.sampleRate + 500_000) / 1_000_000
        while (audioFrames < target) {
            track.queue(
                ptsUs = audioFrames * 1_000_000 / source.sampleRate,
                fill = { codec, index ->
                    val buffer = checkNotNull(codec.getInputBuffer(index))
                    val count = minOf(
                        target - audioFrames,
                        buffer.remaining().toLong() / frameBytes
                    ).toInt()
                    check(count > 0)
                    source.read(audioFrames, count, buffer)
                    audioFrames += count
                    count * frameBytes
                }
            )
        }
    }

    suspend fun finish(durationUs: Long) {
        writeAudioUntil(durationUs)
        videoTrack.finish(durationUs)
        audioTrack?.finish(durationUs)
    }

    override fun close() {
        muxer.use {
            audioTrack.use {
                videoTrack.close()
            }
        }
    }

    private inner class Track(
        format: MediaFormat
    ) : AutoCloseable {
        private val video = MediaFormatUtil.isVideoFormat(format)
        private val codec = lazy(LazyThreadSafetyMode.NONE) {
            val encoder = if (video) {
                format.createVideoEncoder()
            } else MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            try {
                encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                encoder.start()
                encoder
            } catch (throwable: Throwable) {
                encoder.release()
                if (video && throwable is IllegalArgumentException) {
                    throw UnsupportedOperationException(
                        getString(R.string.video_unsupported),
                        throwable
                    )
                }
                throw throwable
            }
        }

        private val info = MediaCodec.BufferInfo()
        private var track = -1
        private var delayUs = if (video) 0L else C.TIME_UNSET

        suspend fun queue(
            ptsUs: Long,
            fill: ((MediaCodec, Int) -> Int)? = null
        ) {
            val encoder = codec.value
            while (true) {
                currentCoroutineContext().ensureActive()
                val index = encoder.dequeueInputBuffer(1_000)
                if (index >= 0) {
                    val size = fill?.invoke(encoder, index) ?: 0
                    val flags = if (fill == null) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                    encoder.queueInputBuffer(index, 0, size, ptsUs, flags)
                }
                drain(
                    encoder = encoder,
                    endUs = if (index >= 0 && fill == null) ptsUs else null
                )
                if (index >= 0) return
            }
        }

        private suspend fun drain(
            encoder: MediaCodec,
            endUs: Long?
        ) {
            while (true) {
                currentCoroutineContext().ensureActive()
                val index = encoder.dequeueOutputBuffer(info, if (endUs == null) 0 else 10_000)
                when {
                    index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        track = muxer.addTrack(
                            MediaFormatUtil.createFormatFromMediaFormat(encoder.outputFormat)
                        )
                    }

                    index >= 0 -> {
                        try {
                            writeSample(
                                encoder = encoder,
                                index = index,
                                endUs = endUs
                            )
                        } finally {
                            encoder.releaseOutputBuffer(index, false)
                        }
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                    }

                    endUs == null -> return
                }
            }
        }

        private fun writeSample(
            encoder: MediaCodec,
            index: Int,
            endUs: Long?
        ) {
            if (info.size <= 0 || info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) return
            if (video && info.presentationTimeUs < 0) return
            if (delayUs == C.TIME_UNSET) {
                delayUs = if (info.presentationTimeUs < 0) 0L else encoder.aacDelayUs()
            }
            info.presentationTimeUs -= delayUs
            if (endUs != null && info.presentationTimeUs >= endUs) return
            muxer.writeSampleData(
                track,
                checkNotNull(encoder.getOutputBuffer(index)),
                MuxerUtil.getMuxerBufferInfoFromMediaCodecBufferInfo(info)
            )
        }

        suspend fun finish(durationUs: Long) {
            queue(durationUs)
            muxer.writeSampleData(
                track,
                ByteBuffer.allocate(0),
                BufferInfo(durationUs, 0, C.BUFFER_FLAG_END_OF_STREAM)
            )
        }

        override fun close() {
            if (codec.isInitialized()) codec.value.release()
        }
    }
}

private fun MediaCodec.aacDelayUs(): Long {
    val format = outputFormat
    val samples = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                format.containsKey(MediaFormat.KEY_ENCODER_DELAY) ->
            format.getInteger(MediaFormat.KEY_ENCODER_DELAY)

        name == "c2.android.aac.encoder" -> 2 * AacUtil.AAC_LC_AUDIO_SAMPLE_COUNT
        else -> 0
    }
    return samples * C.MICROS_PER_SECOND / format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
}

private fun MediaFormat.createVideoEncoder(): MediaCodec {
    val width = getInteger(MediaFormat.KEY_WIDTH)
    val height = getInteger(MediaFormat.KEY_HEIGHT)
    for (mime in listOf(MediaFormat.MIMETYPE_VIDEO_AVC, MediaFormat.MIMETYPE_VIDEO_HEVC)) {
        val encoder = EncoderUtil.getSupportedEncoders(mime).firstOrNull {
            val capabilities = it.getCapabilitiesForType(mime)
            capabilities.videoCapabilities?.isSizeSupported(width, height) == true &&
                    COLOR_FormatYUV420Flexible in capabilities.colorFormats
        } ?: continue
        setString(MediaFormat.KEY_MIME, mime)
        val bitrate = EncoderUtil.getSupportedBitrateRange(encoder, mime)
        setInteger(MediaFormat.KEY_BIT_RATE, bitrate.clamp(getInteger(MediaFormat.KEY_BIT_RATE)))
        return MediaCodec.createByCodecName(encoder.name)
    }
    return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
}