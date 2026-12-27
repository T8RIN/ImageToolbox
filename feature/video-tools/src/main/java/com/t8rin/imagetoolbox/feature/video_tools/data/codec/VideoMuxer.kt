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

import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.CodecSpecificDataUtil
import androidx.media3.common.util.ParsableBitArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.MdtaMetadataEntry
import androidx.media3.muxer.AacMuxer
import androidx.media3.muxer.FileOutputStreamSeekableMuxerOutput
import androidx.media3.muxer.Muxer
import androidx.media3.muxer.MuxerException
import androidx.media3.muxer.OggMuxer
import androidx.media3.muxer.SeekableMuxerOutput
import androidx.media3.muxer.WebmMuxer
import androidx.media3.transformer.InAppFragmentedMp4Muxer
import androidx.media3.transformer.InAppMp4Muxer
import com.google.common.collect.ImmutableList
import com.t8rin.imagetoolbox.feature.video_tools.data.isWebm
import com.t8rin.imagetoolbox.feature.video_tools.data.mimeType
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.Mp4Mode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoContainer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.exportSettings
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer

internal val VideoParams.ExtractAudio.audioMimeType: String
    get() = if (format == AudioFormat.Ogg) MimeTypes.AUDIO_OPUS else MimeTypes.AUDIO_AAC

internal fun VideoParams.muxerFactory(durationMs: Long): Muxer.Factory {
    val codec = exportSettings?.codec
    if (codec?.isWebm == true) return VideoMuxerFactory(
        audioMimeType = MimeTypes.AUDIO_OPUS,
        videoMimeType = codec.mimeType
    )
    if (codec?.container == VideoContainer.ThreeGp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        return ThreeGpMuxerFactory(codec.mimeType)
    }
    if (this is VideoParams.ExtractAudio && format != AudioFormat.M4a) {
        return VideoMuxerFactory(audioMimeType)
    }
    val mode = exportSettings?.mp4Mode
    if (mode == Mp4Mode.Fragmented) {
        return InAppFragmentedMp4Muxer.Factory().setVideoDurationUs(durationMs * 1000)
    }
    return InAppMp4Muxer.Factory { entries ->
        if (this !is VideoParams.Metadata) return@Factory
        if (clear) {
            entries.clear()
        } else {
            val keys = setOf("title", "artist", "comment", "album", "genre", "year")
            entries.removeAll {
                it is MdtaMetadataEntry && it.key.removePrefix("com.apple.quicktime.") in keys
            }
        }
    }.setAttemptStreamableOutputEnabled(mode == Mp4Mode.FastStart)
}

private class VideoMuxerFactory(
    private val audioMimeType: String,
    private val videoMimeType: String? = null
) : Muxer.Factory {

    override fun getSupportedSampleMimeTypes(trackType: Int): ImmutableList<String> =
        when (trackType) {
            C.TRACK_TYPE_AUDIO -> ImmutableList.of(audioMimeType)
            C.TRACK_TYPE_VIDEO -> ImmutableList.copyOf(listOfNotNull(videoMimeType))
            else -> ImmutableList.of()
        }

    override fun create(path: String): Muxer {
        val stream = try {
            FileOutputStream(path)
        } catch (e: IOException) {
            throw MuxerException(e.message.orEmpty(), e)
        }
        val muxer = when {
            videoMimeType != null -> WebmMuxer.Builder(
                WebmOutput(FileOutputStreamSeekableMuxerOutput(stream))
            ).build()

            audioMimeType == MimeTypes.AUDIO_AAC -> AacMuxer(stream)
            else -> OggMuxer.Builder(stream.channel).build()
        }

        return object : Muxer by muxer {
            override fun addTrack(format: Format): Int {
                val track = when (muxer) {
                    is WebmMuxer -> format.buildUpon()
                        .setLanguage(format.language ?: C.LANGUAGE_UNDETERMINED)
                        .apply {
                            if (format.sampleMimeType == MimeTypes.AUDIO_OPUS) {
                                val header = CodecSpecificDataUtil.getOpusInitializationData(format)
                                setInitializationData(listOf(header))
                            }
                        }
                        .build()

                    is AacMuxer -> {
                        val config = ParsableBitArray(format.initializationData.first())
                        val profile = config.readBits(5) - 1
                        format.buildUpon().setCodecs("mp4a.40.$profile").build()
                    }

                    else -> format
                }
                return muxer.addTrack(track)
            }

            override fun addMetadataEntry(metadataEntry: Metadata.Entry) = Unit
        }
    }
}

private class WebmOutput(
    private val output: SeekableMuxerOutput
) : SeekableMuxerOutput by output {

    private var tracksWritten = false

    override fun write(src: ByteBuffer): Int {
        if (!tracksWritten && src.remaining() >= 4 && src.getInt(src.position()) == 0x1654AE6B) {
            tracksWritten = true
            // Media3 1.11.2 writes the unknown PCM encoding as a float in Opus BitDepth.
            // Replace only that element with an equal-sized EBML Void to keep seek offsets intact.
            for (i in src.position()..src.limit() - 7) {
                if (src.getShort(i).toInt() == 0x6264 && src[i + 2] == 0x84.toByte() &&
                    src.getFloat(i + 3) == Format.NO_VALUE.toFloat()
                ) {
                    src.putShort(i, 0xEC85.toShort())
                    break
                }
            }
        }
        return output.write(src)
    }
}