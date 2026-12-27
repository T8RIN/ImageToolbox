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

package com.t8rin.imagetoolbox.feature.video_tools.data.input

import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.MdtaMetadataEntry
import androidx.media3.extractor.metadata.id3.CommentFrame
import androidx.media3.inspector.MetadataRetriever
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.canPreview
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo

@OptIn(UnstableApi::class)
internal fun Uri.videoInfo(): VideoInfo =
    MetadataRetriever.Builder(appContext, MediaItem.fromUri(this)).build().use { retriever ->
        val groups = retriever.retrieveTrackGroups().get()
        val duration = retriever.retrieveDurationUs().get().coerceAtLeast(0) / 1000
        val tracks = List(groups.length) { groups[it] }
        val video = tracks.firstOrNull { it.type == C.TRACK_TYPE_VIDEO }?.getFormat(0)
        val audioTracks = tracks.filter { it.type == C.TRACK_TYPE_AUDIO }
        val text = tracks.filter {
            it.getFormat(0).sampleMimeType == MimeTypes.APPLICATION_MEDIA3_CUES
        }

        fun labels(groups: List<TrackGroup>) = groups.map {
            val format = it.getFormat(0)
            val mime = if (format.sampleMimeType == MimeTypes.APPLICATION_MEDIA3_CUES) {
                format.codecs
            } else format.sampleMimeType
            val codec = when (mime) {
                MimeTypes.APPLICATION_TX3G -> "TX3G"
                MimeTypes.APPLICATION_SUBRIP -> "SRT"
                MimeTypes.TEXT_VTT, MimeTypes.APPLICATION_MP4VTT -> "WebVTT"
                MimeTypes.TEXT_SSA -> "SSA"
                MimeTypes.APPLICATION_TTML -> "TTML"
                else -> mime?.substringAfter('/')
            }
            listOfNotNull(
                codec,
                format.language?.takeUnless { language -> language == "und" },
                format.label
            ).joinToString(" · ")
        }

        val rotation = video?.rotationDegrees ?: 0
        val rotated = rotation % 180 != 0
        val width = video?.width?.coerceAtLeast(0) ?: 0
        val height = video?.height?.coerceAtLeast(0) ?: 0
        val tags = mutableMapOf<String, String>()
        val metadata = MediaMetadata.Builder()
        for (track in tracks) {
            val entries = track.getFormat(0).metadata ?: continue
            for (index in 0 until entries.length()) {
                val entry = entries[index]
                entry.populateMediaMetadata(metadata)
                when (entry) {
                    is MdtaMetadataEntry -> if (entry.typeIndicator == MdtaMetadataEntry.TYPE_INDICATOR_STRING) {
                        tags[entry.key.removePrefix("com.apple.quicktime.")] =
                            entry.value.decodeToString()
                    }

                    is CommentFrame -> if (entry.description.isEmpty() || entry.description == entry.text) {
                        tags["comment"] = entry.text
                    }
                }
            }
        }
        val fields = metadata.build()
        val audioLabels = labels(audioTracks)
        val subtitleLabels = labels(text)
        val audioDetails = audioTracks.map { group ->
            val format = group.getFormat(0)
            listOfNotNull(
                format.sampleRate.takeIf { it > 0 }?.let { "$it Hz" },
                format.channelCount.takeIf { it > 0 }?.let { "$it ch" },
                format.bitrate.takeIf { it > 0 }?.let { "${it / 1000} kbps" }
            ).joinToString(" · ")
        }
        VideoInfo(
            width = if (rotated) height else width,
            height = if (rotated) width else height,
            durationMs = if (duration == 0L && video != null) videoDurationMs() else duration,
            fps = video?.frameRate?.coerceAtLeast(0f) ?: 0f,
            bitrate = (video?.bitrate ?: 0) / 1000,
            rotation = rotation,
            isHdr = ColorInfo.isTransferHdr(video?.colorInfo),
            canPreview = video?.canPreview() == true,
            audioTracks = audioLabels,
            audioDetails = audioDetails,
            videoProfile = video?.codecs.orEmpty(),
            colorSpace = video?.colorInfo?.toLogString().orEmpty(),
            textTracks = subtitleLabels,
            audioCodecs = audioTracks.map { it.getFormat(0).sampleMimeType.orEmpty() },
            subtitleTracks = tracks.count { it.type == C.TRACK_TYPE_TEXT },
            codec = video?.sampleMimeType.orEmpty(),
            title = fields.title?.toString() ?: tags["title"].orEmpty(),
            artist = fields.artist?.toString() ?: tags["artist"].orEmpty(),
            comment = tags["comment"] ?: fields.description?.toString().orEmpty(),
            album = fields.albumTitle?.toString() ?: tags["album"].orEmpty(),
            genre = fields.genre?.toString() ?: tags["genre"].orEmpty(),
            year = (fields.recordingYear ?: fields.releaseYear)?.toString()
                ?: tags["year"].orEmpty()
        )
    }

@OptIn(UnstableApi::class)
private fun Uri.videoDurationMs(): Long {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(appContext, this, null)
        val track = (0 until extractor.trackCount).firstOrNull {
            MediaFormatUtil.isVideoFormat(extractor.getTrackFormat(it))
        } ?: return 0
        val duration = extractor.getTrackFormat(track).durationUs
        if (duration > 0) return duration / 1000
        extractor.selectTrack(track)
        var previousUs = -1L
        var lastUs = -1L
        do {
            if (Thread.interrupted()) throw InterruptedException()
            val time = extractor.sampleTime
            if (time > lastUs) {
                previousUs = lastUs
                lastUs = time
            } else if (time in (previousUs + 1) until lastUs) {
                previousUs = time
            }
        } while (extractor.advance())
        if (lastUs < 0) return 0
        val intervalUs = if (previousUs >= 0) lastUs - previousUs else 0
        return (lastUs + intervalUs) / 1000
    } finally {
        extractor.release()
    }
}

internal val MediaFormat.durationUs: Long
    get() = if (containsKey(MediaFormat.KEY_DURATION)) getLong(MediaFormat.KEY_DURATION) else 0