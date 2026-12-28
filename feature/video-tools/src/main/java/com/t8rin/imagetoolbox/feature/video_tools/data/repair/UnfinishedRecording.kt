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

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.NalUnitUtil
import androidx.media3.extractor.AacUtil
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Mp4Muxer
import androidx.media3.muxer.SeekableMuxerOutput
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.abs

internal class UnfinishedRecording(
    private val channel: FileChannel,
    private val offset: Long,
    private val length: Long
) {
    private class Sample(
        val start: Long,
        var size: Int,
        val key: Boolean,
        val audio: Boolean = false
    )

    private var window = ByteBuffer.allocate(128 * 1024).apply { limit(0) }
    private var windowStart = 0L
    private val samples = mutableListOf<Sample>()
    private var videoCount = 0
    private var audioCount = 0
    private var keyInterval = 0
    private var vps: ByteArray? = null
    private var sps: ByteArray? = null
    private var pps: ByteArray? = null
    private var hevc: Boolean? = null
    private var aac: AacFrames? = null

    suspend fun recover(
        settings: RecordingSettings?,
        output: File,
        onProgress: (Float) -> Unit
    ) {
        hevc = settings?.video?.sampleMimeType?.let { it == MimeTypes.VIDEO_H265 }
        aac = settings?.frames
        scan(onProgress)
        require(videoCount > 1)
        val video = settings?.video ?: videoFormat()
        val audio = if (audioCount > 0) settings?.audio ?: audioFormat() else null
        val fps = video.frameRate.takeIf { it in 1f..480f } ?: estimateFrameRate()

        val muxer = Mp4Muxer.Builder(SeekableMuxerOutput.of(output.absolutePath))
            .setAttemptStreamableOutputEnabled(false)
            // The samples already carry MP4 length prefixes, including multi-slice pictures.
            .setAnnexBToAvccConverter { it }
            .build()
        muxer.use {
            val videoTrack = muxer.addVideo(video)
            val audioTrack = audio?.let(muxer::addTrack)
            var frame = 0
            var packet = 0
            samples.forEachIndexed { index, sample ->
                currentCoroutineContext().ensureActive()
                val timeUs = if (sample.audio) {
                    packet++ * 1024_000_000L / checkNotNull(audio).sampleRate
                } else {
                    (frame++ * 1_000_000.0 / fps).toLong()
                }
                muxer.writeSampleData(
                    if (sample.audio) checkNotNull(audioTrack) else videoTrack,
                    read(sample.start, sample.size).slice().apply { limit(sample.size) },
                    BufferInfo(timeUs, sample.size, if (sample.key) C.BUFFER_FLAG_KEY_FRAME else 0)
                )
                if (index % 32 == 0) onProgress(0.5f + 0.5f * index / samples.size)
            }
        }
    }

    // Scan only the mdat payload. A recorder can leave a placeholder larger than the file.
    private suspend fun scan(onProgress: (Float) -> Unit) {
        var position = 0L
        while (position <= length - 8) {
            currentCoroutineContext().ensureActive()
            val header = read(position, 8)
            val size = header.int.toLong() and 0xffffffffL
            val type = header.int
            val headerSize = if (size == 1L) 16 else 8
            val boxSize = when (size) {
                0L -> length - position
                1L -> read(position + 8, 8).long
                else -> size
            }
            if (type == 0x6d646174) { // mdat
                val available = length - position
                val end = boxSize.takeIf { it in headerSize..available } ?: available
                scanMedia(position + headerSize, position + end, onProgress)
                position += end
            } else {
                if (boxSize !in headerSize..(length - position)) break
                position += boxSize
            }
        }
    }

    private suspend fun scanMedia(startOffset: Long, end: Long, onProgress: (Float) -> Unit) {
        var position = startOffset
        var previousEnd = position
        var prefix = position
        var reportAt = position
        val context = currentCoroutineContext()
        while (position <= end - 7) {
            if (position >= reportAt) {
                context.ensureActive()
                onProgress(0.5f * position / length)
                reportAt = position + 64 * 1024
            }
            val start = position++
            val bytes = read(start, 7)
            val size = bytes.int
            if (size !in 3..MAX_FRAME_SIZE || size > end - start - 4) continue
            val first = bytes.get().toInt() and 255
            val second = bytes.get().toInt() and 255
            val third = bytes.get().toInt() and 255
            val h265 = hevc ?: when {
                first == 0x67 && size <= 4096 -> false
                first == 0x40 && second == 1 && size <= 4096 -> true
                else -> continue
            }
            val type = if (h265) {
                if (first and 0x81 != 0 || second !in 1..7) continue
                first shr 1
            } else {
                if (first >= 128) continue
                first and 31
            }
            val key = if (h265) type in 16..21 else type == 5
            val picture = key || if (h265) type in 0..9 else type == 1
            val firstSlice = (if (h265) third else second) and 128 != 0
            val config = if (h265) type in 32..34 else type in 7..8
            val aligned = start == previousEnd
            if (picture) {
                if (!firstSlice && (!aligned || videoCount == 0)) continue
                if (!h265) {
                    if (key && first < 32 || firstSlice && second and 0x7f < 8) continue
                    // An IDR starts with first_mb_in_slice = 0 and intra slice_type 2 or 7.
                    if (key && firstSlice && second and 0x70 != 0x30 && second != 0x88) continue
                }
                if (videoCount == 0 && !key) continue
            } else if (config) {
                if (!aligned && type != 7 && type != 32) continue
                if (size > 4096 || !h265 && first < 32) continue
            } else {
                if (!aligned || !(if (h265) type == 35 || type == 39 else type == 6 || type == 9)) continue
            }
            hevc = h265
            if (!aligned) {
                audio(previousEnd, start)
                prefix = start
            }
            position = start + 4 + size
            previousEnd = position
            if (config && videoCount == 0) {
                val unit = ByteArray(4 + size)
                read(start + 4, size).get(unit, 4, size)
                unit[3] = 1
                when (type) {
                    32 -> vps = unit
                    7, 33 -> sps = unit
                    8, 34 -> pps = unit
                }
            }
            if (!picture) continue
            if (firstSlice) {
                if (key && keyInterval == 0) keyInterval = videoCount
                samples.add(Sample(prefix, (position - prefix).toInt(), key))
                videoCount++
            } else {
                samples.last().size += (position - prefix).toInt()
            }
            require(samples.last().size in 1..MAX_FRAME_SIZE)
            prefix = position
        }
        audio(previousEnd, end)
    }

    private fun audio(start: Long, end: Long) {
        if (end - start !in 4..1024 * 1024L) return
        val data = ByteArray((end - start).toInt())
        read(start, data.size).get(data)
        val frames = aac ?: AacFrames.detect(data)?.also { aac = it } ?: return
        var position = start
        for (size in frames.split(data)) {
            samples.add(Sample(position, size, key = true, audio = true))
            audioCount++
            position += size
        }
    }

    private fun videoFormat(): Format {
        val sequence = requireNotNull(sps)
        val picture = requireNotNull(pps)
        val format = Format.Builder()
        if (hevc == true) {
            val data = NalUnitUtil.parseH265SpsNalUnit(sequence, 4, sequence.size, null)
            format.setSampleMimeType(MimeTypes.VIDEO_H265)
                .setInitializationData(listOf(requireNotNull(vps) + sequence + picture))
                .setWidth(data.width)
                .setHeight(data.height)
        } else {
            val data = NalUnitUtil.parseSpsNalUnit(sequence, 4, sequence.size)
            format.setSampleMimeType(MimeTypes.VIDEO_H264)
                .setInitializationData(listOf(sequence, picture))
                .setWidth(data.width)
                .setHeight(data.height)
        }
        return format.setFrameRate(estimateFrameRate()).build()
    }

    private fun audioFormat(): Format {
        val channels = requireNotNull(aac).channels
        return Format.Builder()
            .setSampleMimeType(MimeTypes.AUDIO_AAC)
            .setChannelCount(channels)
            .setSampleRate(48000)
            .setInitializationData(listOf(AacUtil.buildAacLcAudioSpecificConfig(48000, channels)))
            .build()
    }

    // Without timing tables use the AAC duration and a likely whole-second key interval.
    private fun estimateFrameRate(): Float {
        val estimate = if (audioCount > 0) videoCount * 48000f / (audioCount * 1024f) else 30f
        val rates = listOf(15, 24, 25, 30, 48, 50, 60, 90, 120, 240)
        val matching = rates.filter { keyInterval in it..it * 10 && keyInterval % it == 0 }
        val candidates = matching.filter { abs(it - estimate) <= estimate * 0.25f }
        return candidates.ifEmpty { rates }.minBy { abs(it - estimate) }.toFloat()
    }

    private fun read(start: Long, size: Int): ByteBuffer {
        require(start >= 0 && size in 1..MAX_FRAME_SIZE && start <= length - size)
        if (start < windowStart || start + size > windowStart + window.limit()) {
            if (window.capacity() < size) window = ByteBuffer.allocate(size)
            window.clear()
            window.limit(minOf(window.capacity().toLong(), length - start).toInt())
            while (window.position() < size) {
                check(channel.read(window, offset + start + window.position()) > 0)
            }
            window.flip()
            windowStart = start
        }
        window.position((start - windowStart).toInt())
        return window
    }
}