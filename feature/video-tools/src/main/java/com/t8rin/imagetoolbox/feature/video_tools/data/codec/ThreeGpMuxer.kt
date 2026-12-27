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

import android.media.MediaCodec
import android.media.MediaMuxer
import android.os.Build
import android.util.SparseLongArray
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.Mp4OrientationData
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Muxer
import androidx.media3.muxer.MuxerException
import androidx.media3.transformer.TransformerUtil
import com.google.common.collect.ImmutableList
import java.nio.ByteBuffer

@RequiresApi(Build.VERSION_CODES.O)
internal class ThreeGpMuxerFactory(
    private val videoMimeType: String
) : Muxer.Factory {

    override fun getSupportedSampleMimeTypes(trackType: Int): ImmutableList<String> =
        when (trackType) {
            C.TRACK_TYPE_VIDEO -> ImmutableList.of(videoMimeType)
            C.TRACK_TYPE_AUDIO -> ImmutableList.of(MimeTypes.AUDIO_AAC)
            else -> ImmutableList.of()
        }

    override fun create(path: String): Muxer = mux(
        block = {
            ThreeGpMuxer(MediaMuxer(path, MediaMuxer.OutputFormat.MUXER_OUTPUT_3GPP))
        }
    )
}

private class ThreeGpMuxer(
    private val muxer: MediaMuxer
) : Muxer {

    private val info = MediaCodec.BufferInfo()
    private val offsetsUs = SparseLongArray()
    private var started = false

    override fun addTrack(format: Format): Int = mux(
        block = {
            if (MimeTypes.isVideo(format.sampleMimeType)) {
                muxer.setOrientationHint(format.rotationDegrees)
            }
            muxer.addTrack(MediaFormatUtil.createMediaFormatFromFormat(format))
        }
    )

    override fun addMetadataEntry(metadataEntry: Metadata.Entry) {
        if (metadataEntry is Mp4OrientationData) {
            mux(block = { muxer.setOrientationHint(metadataEntry.orientation) })
        }
    }

    override fun writeSampleData(
        trackId: Int,
        data: ByteBuffer,
        bufferInfo: BufferInfo
    ) = mux(
        block = {
            if (!started) {
                muxer.start()
                started = true
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && offsetsUs.indexOfKey(trackId) < 0) {
                offsetsUs.put(trackId, -bufferInfo.presentationTimeUs.coerceAtMost(0))
            }
            info.set(
                data.position(),
                bufferInfo.size,
                bufferInfo.presentationTimeUs + offsetsUs[trackId],
                TransformerUtil.getMediaCodecFlags(bufferInfo.flags)
            )
            muxer.writeSampleData(trackId, data, info)
        }
    )

    override fun close() {
        try {
            if (started) {
                started = false
                mux(muxer::stop)
            }
        } finally {
            mux(muxer::release)
        }
    }
}

private inline fun <T> mux(block: () -> T): T = try {
    block()
} catch (e: Exception) {
    throw MuxerException(e.message.orEmpty(), e)
}