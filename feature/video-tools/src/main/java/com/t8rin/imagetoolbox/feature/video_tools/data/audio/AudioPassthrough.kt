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

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.inspector.MediaExtractorCompat
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.FileOutputStreamSeekableMuxerOutput
import androidx.media3.muxer.Mp4Muxer
import androidx.media3.muxer.OggMuxer
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer

internal suspend fun copyAudio(
    input: Uri,
    params: VideoParams.ExtractAudio,
    info: VideoInfo,
    output: File,
    onProgress: (Float) -> Unit
) {
    val extractor = MediaExtractorCompat(appContext)
    try {
        extractor.setDataSource(input, 0)
        val tracks = (0 until extractor.trackCount).filter {
            MediaFormatUtil.isAudioFormat(extractor.getTrackFormat(it))
        }
        require(params.track in tracks.indices) { getString(R.string.video_no_audio) }
        val index = tracks[params.track]
        extractor.selectTrack(index)
        val format = MediaFormatUtil.createFormatFromMediaFormat(extractor.getTrackFormat(index))
        val mime = format.sampleMimeType
        require(mime == info.audioCodecs.getOrNull(params.track)) {
            getString(R.string.video_unsupported)
        }
        check(extractor.sampleTrackIndex >= 0) { getString(R.string.video_no_audio) }
        val startUs = extractor.sampleTime
        var buffer = ByteBuffer.allocateDirect(64 * 1024)
        output.outputStream().use { stream ->
            val muxer = when (mime) {
                MimeTypes.AUDIO_AAC -> Mp4Muxer.Builder(
                    FileOutputStreamSeekableMuxerOutput(stream)
                ).build()

                MimeTypes.AUDIO_OPUS -> OggMuxer.Builder(stream.channel).build()
                MimeTypes.AUDIO_MPEG -> null
                else -> error(getString(R.string.video_unsupported))
            }
            muxer.use {
                val track = muxer?.addTrack(format)
                do {
                    currentCoroutineContext().ensureActive()
                    val sampleSize = extractor.sampleSize.toInt()
                    if (sampleSize > buffer.capacity()) buffer =
                        ByteBuffer.allocateDirect(sampleSize)
                    buffer.clear()
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) break
                    buffer.position(0)
                    buffer.limit(size)
                    val timeUs = extractor.sampleTime - startUs
                    if (track != null) {
                        val sample = BufferInfo(timeUs, size, C.BUFFER_FLAG_KEY_FRAME)
                        muxer.writeSampleData(track, buffer, sample)
                    } else {
                        while (buffer.hasRemaining()) stream.channel.write(buffer)
                    }
                    onProgress((timeUs / (info.durationMs * 1000f)).coerceIn(0f, 1f))
                } while (extractor.advance())
            }
        }
    } finally {
        extractor.release()
    }
    check(output.length() > 0) { getString(R.string.video_no_audio) }
    onProgress(1f)
}