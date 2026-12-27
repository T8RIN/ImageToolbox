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

import android.media.MediaFormat
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CueDecoder
import androidx.media3.inspector.MediaExtractorCompat
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.videoTime
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer

internal suspend fun Uri.extractSubtitles(
    params: VideoParams.ExtractSubtitles,
    output: File,
    durationMs: Long,
    onProgress: (Float) -> Unit
) {
    output.bufferedWriter().use { writer ->
        if (params.webVtt) writer.append("WEBVTT\n\n")
        var index = 0
        forEachSubtitle(
            track = params.track,
            durationMs = durationMs,
            onProgress = onProgress,
            onCue = { start, end, text ->
                index++
                if (!params.webVtt) writer.appendLine(index.toString())
                writer.append(start.captionTime(params.webVtt))
                    .append(" --> ")
                    .appendLine(end.captionTime(params.webVtt))
                    .appendLine(text)
                    .appendLine()
            }
        )
    }
}

@OptIn(UnstableApi::class)
private suspend fun Uri.forEachSubtitle(
    track: Int,
    durationMs: Long,
    onProgress: (Float) -> Unit,
    onCue: (Long, Long, String) -> Unit
) {
    val extractor = MediaExtractorCompat(appContext)
    try {
        extractor.setDataSource(this, 0)
        val tracks = (0 until extractor.trackCount).filter {
            extractor.getTrackFormat(it)
                .getString(MediaFormat.KEY_MIME) == MimeTypes.APPLICATION_MEDIA3_CUES
        }
        require(track in tracks.indices) { getString(R.string.video_no_subtitles) }
        extractor.selectTrack(tracks[track])
        val decoder = CueDecoder()
        var buffer = ByteBuffer.allocate(4096)
        var hasText = false
        var previous = -1L
        while (extractor.sampleTrackIndex >= 0) {
            currentCoroutineContext().ensureActive()
            val size = extractor.sampleSize
            if (size > buffer.capacity()) {
                require(size <= maxMediaBufferSize()) { getString(R.string.file_is_too_large) }
                buffer = ByteBuffer.allocate(size.toInt())
            }
            buffer.clear()
            val bytes = extractor.readSampleData(buffer, 0)
            if (bytes < 0) break
            val start = extractor.sampleTime.coerceAtLeast(0L)
            val sample = decoder.decode(start, buffer.array(), 0, bytes)
            extractor.advance()
            val text = sample.cues.mapNotNull { it.text }.joinToString("\n").trim()
            if (text.isBlank()) continue

            val end = when {
                sample.durationUs != C.TIME_UNSET -> start + sample.durationUs
                extractor.sampleTime > start -> extractor.sampleTime
                else -> durationMs * 1000
            }
            if (end <= start) continue
            hasText = true
            onCue(start, end, text)

            val progress = start / (durationMs * 10)
            if (previous != progress) {
                onProgress(progress / 100f)
                previous = progress
            }
        }
        require(hasText) { getString(R.string.video_no_subtitles) }
    } finally {
        extractor.release()
    }
}

private fun Long.captionTime(webVtt: Boolean): String {
    val time = (this / 1000).videoTime()
    val timestamp = if (this < 3_600_000_000L) "00:$time" else time
    return if (webVtt) timestamp else timestamp.replace('.', ',')
}