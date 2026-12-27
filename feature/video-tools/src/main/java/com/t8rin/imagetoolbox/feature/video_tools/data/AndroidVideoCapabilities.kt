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

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.media.MediaCodecInfo.CodecProfileLevel
import android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
import android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EncoderSelector
import androidx.media3.transformer.EncoderUtil
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoBitrateMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCapabilities
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCodec
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoContainer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoProfile

internal object AndroidVideoCapabilities : VideoCapabilities {

    private val encoderTypes by lazy { EncoderUtil.getSupportedMimeTypes() }

    private val h263Sizes by lazy {
        val encoders = EncoderSelector.DEFAULT.selectEncoderInfos(MimeTypes.VIDEO_H263)
        listOf(
            1408 to 1152,
            704 to 576,
            352 to 288,
            176 to 144,
            128 to 96
        ).filter { [width, height] ->
            encoders.any { EncoderUtil.isSizeSupported(it, MimeTypes.VIDEO_H263, width, height) }
        }
    }

    private val hasOpusEncoder: Boolean
        get() = MimeTypes.AUDIO_OPUS in encoderTypes

    override val codecs by lazy {
        VideoCodec.entries.filter {
            it.mimeType in encoderTypes &&
                    (it.container != VideoContainer.ThreeGp || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        }
    }

    override val audioFormats by lazy {
        AudioFormat.entries.filter {
            when (it) {
                AudioFormat.Original -> false
                AudioFormat.Ogg -> hasOpusEncoder
                AudioFormat.Flac -> MimeTypes.AUDIO_FLAC in encoderTypes
                else -> true
            }
        }
    }

    override fun profiles(codec: VideoCodec): List<VideoProfile> {
        val profiles = when (codec) {
            VideoCodec.Hevc -> listOf(
                CodecProfileLevel.HEVCProfileMain to "Main",
                CodecProfileLevel.HEVCProfileMain10 to "Main 10"
            )

            VideoCodec.Mpeg4, VideoCodec.ThreeGpMpeg4 -> listOf(
                CodecProfileLevel.MPEG4ProfileSimple to "Simple",
                CodecProfileLevel.MPEG4ProfileAdvancedSimple to "Advanced Simple"
            )

            VideoCodec.Vp9, VideoCodec.Mp4Vp9 -> listOf(
                CodecProfileLevel.VP9Profile0 to "0",
                CodecProfileLevel.VP9Profile2 to "2"
            )

            VideoCodec.Av1 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                listOf(
                    CodecProfileLevel.AV1ProfileMain8 to "Main 8",
                    CodecProfileLevel.AV1ProfileMain10 to "Main 10"
                )
            } else return emptyList()

            else -> return emptyList()
        }
        val mime = codec.mimeType
        val encoders = EncoderSelector.DEFAULT.selectEncoderInfos(mime)
        return profiles.mapNotNull { [profile, name] ->
            val level = encoders.maxOfOrNull {
                EncoderUtil.findHighestSupportedEncodingLevel(it, mime, profile)
            }
            if (level == null || level < 0) null else VideoProfile(
                name = name,
                id = profile,
                level = level
            )
        }
    }

    override fun bitrateModes(codec: VideoCodec): List<VideoBitrateMode> = buildList {
        val mime = codec.mimeType
        val encoders = EncoderSelector.DEFAULT.selectEncoderInfos(mime)
        add(VideoBitrateMode.Auto)
        if (encoders.any { EncoderUtil.isBitrateModeSupported(it, mime, BITRATE_MODE_CBR) }) {
            add(VideoBitrateMode.Cbr)
        }
        if (encoders.any { EncoderUtil.isBitrateModeSupported(it, mime, BITRATE_MODE_VBR) }) {
            add(VideoBitrateMode.Vbr)
        }
    }

    override fun supportsAudio(codec: VideoCodec): Boolean = !codec.isWebm || hasOpusEncoder

    override fun frameSizes(codec: VideoCodec): List<Pair<Int, Int>> =
        if (codec.mimeType == MimeTypes.VIDEO_H263) h263Sizes else emptyList()
}

internal val VideoCodec.mimeType: String
    get() = when (this) {
        VideoCodec.Avc, VideoCodec.ThreeGpAvc -> MimeTypes.VIDEO_H264
        VideoCodec.Hevc -> MimeTypes.VIDEO_H265
        VideoCodec.Av1 -> MimeTypes.VIDEO_AV1
        VideoCodec.Mpeg4, VideoCodec.ThreeGpMpeg4 -> MimeTypes.VIDEO_MP4V
        VideoCodec.H263, VideoCodec.ThreeGpH263 -> MimeTypes.VIDEO_H263
        VideoCodec.Apv -> MimeTypes.VIDEO_APV
        VideoCodec.DolbyVision -> MimeTypes.VIDEO_DOLBY_VISION
        VideoCodec.Vp8 -> MimeTypes.VIDEO_VP8
        VideoCodec.Vp9, VideoCodec.Mp4Vp9 -> MimeTypes.VIDEO_VP9
    }

internal val VideoCodec.isWebm: Boolean
    get() = container == VideoContainer.Webm