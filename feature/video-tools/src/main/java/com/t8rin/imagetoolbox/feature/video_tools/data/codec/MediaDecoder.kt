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

import android.graphics.ImageFormat
import android.media.AudioFormat
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
import android.media.MediaCodecInfo.CodecProfileLevel
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.CodecSpecificDataUtil
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal suspend fun decodePcm(
    input: Uri,
    track: Int,
    endUs: Long = Long.MAX_VALUE,
    onFormat: (sampleRate: Int, channelCount: Int) -> Unit,
    onBuffer: (buffer: ByteBuffer, ptsUs: Long) -> Unit
) {
    MediaDecoder(
        input = input,
        video = false,
        track = track
    ).use { decoder ->
        decoder.decode(
            endUs = endUs,
            onFormat = { format ->
                if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                    check(format.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_16BIT)
                }
                onFormat(
                    format.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                    format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                )
            },
            onOutput = { codec, index, info ->
                val buffer = checkNotNull(codec.getOutputBuffer(index))
                onBuffer(buffer.slice().order(ByteOrder.nativeOrder()), info.presentationTimeUs)
            }
        )
    }
}

private val main10Profiles = buildList {
    add(CodecProfileLevel.HEVCProfileMain10)
    add(CodecProfileLevel.HEVCProfileMain10HDR10)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(CodecProfileLevel.HEVCProfileMain10HDR10Plus)
}

private val videoDecoderSelector
    get() = if (Util.isRunningOnEmulator()) {
        MediaCodecSelector.PREFER_SOFTWARE
    } else MediaCodecSelector.DEFAULT

private fun main10Decoder(profile: Int, level: Int): String? {
    val decoders = try {
        videoDecoderSelector.getDecoderInfos(MimeTypes.VIDEO_H265, false, false)
    } catch (_: MediaCodecUtil.DecoderQueryException) {
        return null
    }
    val required = MediaFormat().apply {
        if (level > 0) setInteger(MediaFormat.KEY_LEVEL, level)
    }
    return main10Profiles.sortedBy { it != profile }.firstNotNullOfOrNull { candidate ->
        required.setInteger(MediaFormat.KEY_PROFILE, candidate)
        decoders.firstOrNull { it.capabilities?.isFormatSupported(required) == true }?.name
    }
}

private fun Format.dolbyVisionDecoder(): MediaCodecInfo? = try {
    MediaCodecUtil.getDecoderInfosSoftMatch(videoDecoderSelector, this, false, false)
        .firstOrNull { it.isFormatSupported(appContext, this) }
} catch (_: MediaCodecUtil.DecoderQueryException) {
    null
}

internal fun Format.canPreview(): Boolean {
    if (sampleMimeType == MimeTypes.VIDEO_DOLBY_VISION) return dolbyVisionDecoder() != null
    if (sampleMimeType != MimeTypes.VIDEO_H265) return true
    val codec = CodecSpecificDataUtil.getMediaCodecProfileAndLevel(this) ?: return true
    return codec.isSupportableByMediaCodec &&
            (codec.profile !in main10Profiles || main10Decoder(
                profile = codec.profile,
                level = codec.level
            ) != null)
}

private fun videoDecoder(mime: String, format: MediaFormat): MediaCodec {
    if (mime == MimeTypes.VIDEO_DOLBY_VISION) {
        val decoder = MediaFormatUtil.createFormatFromMediaFormat(format).dolbyVisionDecoder()
            ?: throw UnsupportedOperationException(getString(R.string.video_unsupported))
        format.setString(MediaFormat.KEY_MIME, decoder.codecMimeType)
        if (decoder.mimeType != mime && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            format.removeKey(MediaFormat.KEY_PROFILE)
            format.removeKey(MediaFormat.KEY_LEVEL)
        }
        return MediaCodec.createByCodecName(decoder.name)
    }
    val profile = MediaFormatUtil.getInteger(format, MediaFormat.KEY_PROFILE, 0)
    if (mime == MimeTypes.VIDEO_H265 && profile in main10Profiles) {
        val level = MediaFormatUtil.getInteger(format, MediaFormat.KEY_LEVEL, 0)
        val name = main10Decoder(
            profile = profile,
            level = level
        )
            ?: throw UnsupportedOperationException(getString(R.string.video_unsupported))
        return MediaCodec.createByCodecName(name)
    }
    if (!Util.isRunningOnEmulator()) return MediaCodec.createDecoderByType(mime)
    val decoder = videoDecoderSelector.getDecoderInfos(mime, false, false).firstOrNull()
        ?: throw UnsupportedOperationException(getString(R.string.video_unsupported))
    return MediaCodec.createByCodecName(decoder.name)
}

internal class MediaDecoder(
    input: Uri,
    video: Boolean,
    track: Int = 0
) : AutoCloseable {

    private val extractor = MediaExtractor()
    private val codec: MediaCodec
    private var started = false

    val format: MediaFormat
    val hasAudio: Boolean

    init {
        try {
            extractor.setDataSource(appContext, input, null)
            val tracks = List(extractor.trackCount, extractor::getTrackFormat)
            hasAudio = tracks.any(MediaFormatUtil::isAudioFormat)
            val index = tracks.indices.filter {
                if (video) MediaFormatUtil.isVideoFormat(tracks[it])
                else MediaFormatUtil.isAudioFormat(tracks[it])
            }[track]
            extractor.selectTrack(index)
            format = tracks[index]
            if (video) {
                format.setInteger(MediaFormat.KEY_COLOR_FORMAT, COLOR_FormatYUV420Flexible)
            } else {
                format.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            }
            val mime = requireNotNull(format.getString(MediaFormat.KEY_MIME))
            codec = if (video) videoDecoder(
                mime = mime,
                format = format
            ) else MediaCodec.createDecoderByType(mime)
        } catch (throwable: Throwable) {
            extractor.release()
            throw throwable
        }
    }

    suspend fun frames(
        startUs: Long,
        endUs: Long,
        includePreroll: Boolean = false,
        onFrame: suspend (image: Image, ptsUs: Long) -> Unit
    ) {
        decode(
            startUs = startUs,
            endUs = endUs,
            includePreroll = includePreroll,
            onOutput = { decoder, index, info ->
                val image = checkNotNull(decoder.getOutputImage(index))
                check(image.format == ImageFormat.YUV_420_888)
                onFrame(image, info.presentationTimeUs)
            }
        )
    }

    suspend fun decode(
        startUs: Long = 0,
        endUs: Long = Long.MAX_VALUE,
        includePreroll: Boolean = false,
        onFormat: (MediaFormat) -> Unit = {},
        onOutput: suspend (MediaCodec, Int, MediaCodec.BufferInfo) -> Unit
    ) {
        if (started || startUs > 0) {
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        }
        if (started) {
            codec.flush()
        } else {
            codec.configure(format, null, null, 0)
            codec.start()
            started = true
        }
        val info = MediaCodec.BufferInfo()
        var inputEnded = false
        while (true) {
            currentCoroutineContext().ensureActive()
            val inputIndex = if (inputEnded) -1 else codec.dequeueInputBuffer(0)
            if (inputIndex >= 0) {
                val buffer = checkNotNull(codec.getInputBuffer(inputIndex))
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) {
                    codec.queueInputBuffer(
                        inputIndex,
                        0,
                        0,
                        0,
                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                    )
                    inputEnded = true
                } else {
                    codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                    extractor.advance()
                }
            }
            val index = codec.dequeueOutputBuffer(info, if (inputIndex >= 0) 0 else 1_000)
            when {
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> onFormat(codec.outputFormat)
                index >= 0 -> {
                    try {
                        if (info.size > 0) {
                            if (info.presentationTimeUs >= endUs) return
                            if (includePreroll || info.presentationTimeUs >= startUs) {
                                onOutput(codec, index, info)
                            }
                        }
                    } finally {
                        codec.releaseOutputBuffer(index, false)
                    }
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }
    }

    override fun close() {
        try {
            codec.release()
        } finally {
            extractor.release()
        }
    }
}