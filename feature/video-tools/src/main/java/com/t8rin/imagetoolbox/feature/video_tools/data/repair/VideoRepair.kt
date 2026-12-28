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

package com.t8rin.imagetoolbox.feature.video_tools.data.repair

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.Mp4OrientationData
import androidx.media3.inspector.MediaExtractorCompat
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Mp4Muxer
import androidx.media3.muxer.SeekableMuxerOutput
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.utils.appContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer

internal suspend fun Uri.repairVideo(
    reference: Uri?,
    output: File,
    onProgress: (Float) -> Unit
) {
    val extractor = MediaExtractorCompat(appContext)
    val settings = try {
        if (reference != null) {
            extractor.setDataSource(reference, 0)
            extractor.readSettings()
        } else {
            val indexed = runSuspendCatching {
                extractor.setDataSource(this@repairVideo, 0)
                extractor.remux(output, onProgress)
                output.checkPlayback()
            }
            if (indexed.isSuccess) {
                currentCoroutineContext().ensureActive()
                onProgress(1f)
                return
            }
            null
        }
    } finally {
        extractor.release()
    }
    currentCoroutineContext().ensureActive()
    recoverMedia(settings, output, onProgress)
    output.checkPlayback()
    currentCoroutineContext().ensureActive()
    onProgress(1f)
}

private suspend fun Uri.recoverMedia(
    settings: RecordingSettings?,
    output: File,
    onProgress: (Float) -> Unit
) {
    val source = checkNotNull(appContext.contentResolver.openAssetFileDescriptor(this, "r"))
    source.use {
        val size = source.parcelFileDescriptor.statSize
        if (size >= 0) {
            FileInputStream(source.fileDescriptor).use { input ->
                val available = size - source.startOffset
                val length = source.declaredLength.takeIf { it in 0..available } ?: available
                UnfinishedRecording(input.channel, source.startOffset, length)
                    .recover(settings, output, onProgress)
            }
            return
        }

        // A document provider may expose a pipe. The second pass needs random access.
        val local = File.createTempFile("recording", ".mp4", output.parentFile)
        try {
            source.createInputStream().use { input ->
                local.outputStream().use { stream ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        stream.write(buffer, 0, count)
                    }
                }
            }
            local.inputStream().use { input ->
                UnfinishedRecording(input.channel, 0, local.length())
                    .recover(settings, output, onProgress)
            }
        } finally {
            local.delete()
        }
    }
}

private fun File.checkPlayback() {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(absolutePath)
        val frame = if (Build.VERSION.SDK_INT >= 27) {
            retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 320)
        } else {
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
        checkNotNull(frame).recycle()
    } finally {
        retriever.release()
    }
}

private fun MediaExtractorCompat.track(mime: (String?) -> Boolean): Int =
    (0 until trackCount).firstOrNull {
        mime(getTrackFormat(it).getString(MediaFormat.KEY_MIME))
    } ?: -1

private fun MediaExtractorCompat.format(index: Int): Format =
    MediaFormatUtil.createFormatFromMediaFormat(getTrackFormat(index))

internal fun Mp4Muxer.addVideo(format: Format): Int {
    if (format.rotationDegrees != 0) {
        addMetadataEntry(Mp4OrientationData(format.rotationDegrees))
    }
    return addTrack(format)
}

// When the sample tables or fragments are readable, keep the original timestamps.
private suspend fun MediaExtractorCompat.remux(output: File, onProgress: (Float) -> Unit) {
    val video = track(MimeTypes::isVideo)
    require(video >= 0)
    val audio = track { it == MimeTypes.AUDIO_AAC }
    val source = getTrackFormat(video)
    val duration = if (source.containsKey(MediaFormat.KEY_DURATION)) {
        source.getLong(MediaFormat.KEY_DURATION)
    } else 0L
    selectTrack(video)
    if (audio >= 0) selectTrack(audio)
    val muxer = Mp4Muxer.Builder(SeekableMuxerOutput.of(output.absolutePath))
        .setAttemptStreamableOutputEnabled(false)
        .build()
    muxer.use {
        val videoTrack = muxer.addVideo(format(video))
        val audioTrack = if (audio >= 0) muxer.addTrack(format(audio)) else -1
        var buffer = ByteBuffer.allocateDirect(64 * 1024)
        var started = false
        val start = sampleTime
        while (sampleTrackIndex >= 0) {
            currentCoroutineContext().ensureActive()
            val isVideo = sampleTrackIndex == video
            val key = sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
            require(sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED == 0)
            if (isVideo && key) started = true
            if (!isVideo || started) {
                if (sampleSize !in 1L..MAX_FRAME_SIZE.toLong()) break
                val size = sampleSize.toInt()
                if (size > buffer.capacity()) buffer = ByteBuffer.allocateDirect(size)
                buffer.clear()
                if (readSampleData(buffer, 0) != size) break
                buffer.position(0).limit(size)
                val timeUs = sampleTime - start
                muxer.writeSampleData(
                    if (isVideo) videoTrack else audioTrack,
                    buffer,
                    BufferInfo(timeUs, size, if (key || !isVideo) C.BUFFER_FLAG_KEY_FRAME else 0)
                )
                if (duration > 0 && isVideo) {
                    onProgress((timeUs.toFloat() / duration).coerceIn(0f, 1f))
                }
            }
            if (!advance()) break
        }
        check(started)
    }
}

internal class RecordingSettings(
    val video: Format,
    val audio: Format?,
    val frames: AacFrames?
)

private suspend fun MediaExtractorCompat.readSettings(): RecordingSettings {
    val video = track { it == MimeTypes.VIDEO_H264 || it == MimeTypes.VIDEO_H265 }
    require(video >= 0)
    val audio = track { it == MimeTypes.AUDIO_AAC }
    selectTrack(video)
    if (audio >= 0) selectTrack(audio)
    var audioBytes = 0L
    var audioCount = 0
    var videoCount = 0
    var start = 0L
    var end = 0L
    while (sampleTrackIndex >= 0 && videoCount < 120 && audioCount < 256) {
        currentCoroutineContext().ensureActive()
        if (sampleTrackIndex == audio) {
            audioBytes += sampleSize
            audioCount++
        } else {
            if (videoCount == 0) start = sampleTime
            end = sampleTime
            videoCount++
        }
        if (!advance()) break
    }
    val videoFormat = format(video)
    val audioFormat = if (audio >= 0 && audioCount > 0) format(audio) else null
    val fps = if (videoCount > 1 && end > start) {
        (videoCount - 1) * 1_000_000f / (end - start)
    } else videoFormat.frameRate
    return RecordingSettings(
        video = videoFormat.buildUpon().setFrameRate(fps).build(),
        audio = audioFormat,
        frames = audioFormat?.let {
            AacFrames(it.channelCount, (audioBytes / audioCount).toInt())
        }
    )
}

internal const val MAX_FRAME_SIZE = 16 * 1024 * 1024