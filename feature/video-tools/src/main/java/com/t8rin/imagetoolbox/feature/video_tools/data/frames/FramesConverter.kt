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

package com.t8rin.imagetoolbox.feature.video_tools.data.frames

import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.effect.Presentation
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.inspector.frame.FrameExtractor
import com.awxkee.jxlcoderlibjxl.JxlAnimatedEncoder
import com.awxkee.jxlcoderlibjxl.JxlChannelsConfiguration
import com.awxkee.jxlcoderlibjxl.JxlCompressionOption
import com.t8rin.awebp.encoder.AnimatedWebpEncoder
import com.t8rin.gif_converter.GifEncoder
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.withAudio
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.VideoEncoder
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AnimationFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFrameMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.resolve
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import oupson.apng.encoder.ApngEncoder
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal object FramesConverter {

    val useBitmapForHdr by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !GlUtil.isYuvTargetExtensionSupported()
    }

    suspend fun toSdr(
        input: Uri,
        info: VideoInfo,
        output: File,
        track: Int = 0
    ) {
        val durationUs = info.durationMs * 1000
        withAudio(
            input = input.takeIf { info.audioTracks.isNotEmpty() },
            durationUs = durationUs,
            track = track,
            block = { audio ->
                MediaDecoder(
                    input = input,
                    video = true
                ).use { decoder ->
                    FrameReader(
                        format = decoder.format,
                        rotation = info.rotation,
                        width = info.width,
                        height = info.height
                    ).use { reader ->
                        VideoEncoder(
                            output = output,
                            width = info.width + info.width % 2,
                            height = info.height + info.height % 2,
                            frameRate = info.fps.roundToInt().takeIf { it > 0 } ?: 30,
                            bitrate = 0,
                            audio = audio
                        ).use { encoder ->
                            decoder.frames(
                                startUs = 0,
                                endUs = durationUs,
                                onFrame = { image, timeUs ->
                                    val frame = reader.read(image)
                                    encoder.queue(
                                        ptsUs = timeUs,
                                        draw = {
                                            frame.writeYuv(
                                                image = it,
                                                background = Color.BLACK
                                            )
                                        }
                                    )
                                }
                            )
                            encoder.finish(durationUs)
                        }
                    }
                }
            }
        )
    }

    suspend fun convert(
        input: Uri,
        info: VideoInfo,
        params: VideoParams,
        output: File,
        onProgress: (Float) -> Unit,
        onImage: suspend (Bitmap, Long) -> Unit
    ) {
        when (params) {
            is VideoParams.Images -> images(
                input = input,
                info = info,
                params = params,
                onProgress = onProgress,
                onImage = onImage
            )
            is VideoParams.ContactSheet -> contactSheet(
                input = input,
                info = info,
                params = params,
                output = output,
                onProgress = onProgress,
                onImage = onImage
            )

            is VideoParams.ToAnimation -> animation(
                input = input,
                info = info,
                params = params,
                output = output,
                onProgress = onProgress
            )
            is VideoParams.FromAnimation -> animationToVideo(
                input = input,
                info = info,
                params = params,
                output = output,
                onProgress = onProgress
            )

            else -> error("Unsupported frames operation")
        }
    }

    private suspend fun images(
        input: Uri,
        info: VideoInfo,
        params: VideoParams.Images,
        onProgress: (Float) -> Unit,
        onImage: suspend (Bitmap, Long) -> Unit
    ) {
        val [start, end] = params.range.resolve(info)

        suspend fun extractImages(count: Int, position: (Int) -> Long) = extract(
            input = input,
            info = info,
            count = count,
            position = position,
            onFrame = { index, time, bitmap ->
                onImage(bitmap, time)
                onProgress((index + 1f) / count)
            }
        )

        suspend fun selectedFrames(positions: List<Long>) = scaledFrames(
            input = input,
            info = info,
            positions = positions,
            height = info.height,
            timestamps = positions,
            keepFrames = false,
            onFrame = { index, time, frame ->
                onImage(frame, time)
                onProgress((index + 1f) / positions.size)
            }
        )

        when (params.mode) {
            VideoFrameMode.Selected -> selectedFrames(
                params.positions.map { it.coerceIn(0, info.durationMs - 1) }
            )

            VideoFrameMode.Keyframes -> {
                val times = frameTimes(
                    uri = input,
                    startMs = start,
                    endMs = end - 1,
                    keyframesOnly = true
                )
                require(times.isNotEmpty()) { getString(R.string.video_no_keyframes) }
                selectedFrames(times)
            }

            VideoFrameMode.Interval -> {
                val count = (1 + (end - start - 1) / params.intervalMs).toInt()
                extractImages(
                    count = count,
                    position = { start + it * params.intervalMs }
                )
            }

            VideoFrameMode.All -> {
                if (info.isHdr && !useBitmapForHdr) {
                    val times = frameTimes(
                        uri = input,
                        startMs = start,
                        endMs = end - 1
                    )
                    val positions = times.dropWhile { it < start }.ifEmpty {
                        listOf(times.lastOrNull() ?: start)
                    }
                    return extractImages(
                        count = positions.size,
                        position = positions::get
                    )
                }
                var found = false
                MediaDecoder(
                    input = input,
                    video = true
                ).use { decoder ->
                    FrameReader(
                        format = decoder.format,
                        rotation = info.rotation,
                        width = info.width,
                        height = info.height
                    ).use { reader ->
                        decoder.frames(
                            startUs = start * 1000,
                            endUs = end * 1000,
                            onFrame = { image, timeUs ->
                                onImage(reader.read(image), timeUs / 1000)
                                found = true
                                onProgress((timeUs / 1000 - start).toFloat() / (end - start))
                            }
                        )
                    }
                }
                if (found) {
                    onProgress(1f)
                } else {
                    val visible = frameTimes(
                        uri = input,
                        startMs = start,
                        endMs = start
                    ).lastOrNull() ?: start
                    extractImages(
                        count = 1,
                        position = { visible }
                    )
                }
            }
        }
    }

    suspend fun frameTimes(
        uri: Uri,
        startMs: Long = 0,
        endMs: Long = Long.MAX_VALUE,
        keyframesOnly: Boolean = false
    ): List<Long> {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(appContext, uri, null)
            extractor.selectTrack(
                (0 until extractor.trackCount).first {
                    MediaFormatUtil.isVideoFormat(extractor.getTrackFormat(it))
                }
            )
            if (startMs > 0) extractor.seekTo(startMs * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            return buildList {
                while (extractor.sampleTime >= 0) {
                    currentCoroutineContext().ensureActive()
                    val time = extractor.sampleTime / 1000
                    val sync = extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
                    if (time > endMs && sync) {
                        if (isEmpty() && !keyframesOnly) add(time)
                        break
                    }
                    if (time <= endMs && (!keyframesOnly || sync && time >= startMs)) add(time)
                    if (!extractor.advance()) break
                }
                sort()
            }
        } finally {
            extractor.release()
        }
    }

    suspend fun previews(
        input: Uri,
        positions: List<Long>,
        size: Int,
        timestamps: List<Long>? = null,
        source: VideoInfo? = null,
        onFrame: (Int, Bitmap) -> Unit
    ) {
        val info = source ?: runInterruptible { input.videoInfo() }
        var index = 0
        if (!info.isHdr && timestamps == null && !positions.isSequential() &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1
        ) {
            flow {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, input)
                    for (position in positions) {
                        currentCoroutineContext().ensureActive()
                        val frame = retriever.getScaledFrameAtTime(
                            position * 1000,
                            MediaMetadataRetriever.OPTION_CLOSEST,
                            size,
                            size
                        ) ?: break
                        emit(frame)
                        index++
                    }
                } finally {
                    retriever.release()
                }
            }.catchDecoderFailure().collect { onFrame(index, it) }
        }
        if (index == positions.size) return

        val longest = maxOf(info.width, info.height, size)
        val height = (size * info.height / longest).coerceAtLeast(1)
        scaledFrames(
            input = input,
            info = info,
            positions = positions.subList(index, positions.size),
            height = height,
            timestamps = timestamps,
            onFrame = { offset, _, frame ->
                onFrame(index + offset, frame)
            }
        )
    }

    private fun List<Long>.isSequential(): Boolean = isNotEmpty() && sequenceEnd(0) == lastIndex

    private fun List<Long>.sequenceEnd(start: Int): Int {
        var last = start
        while (last < lastIndex && this[last + 1] - this[last] in 0L..1000L) last++
        return last
    }

    private suspend fun scaledFrames(
        input: Uri,
        info: VideoInfo,
        positions: List<Long>,
        height: Int,
        timestamps: List<Long>? = null,
        keepFrames: Boolean = true,
        onFrame: suspend (Int, Long, Bitmap) -> Unit
    ) {
        var index = 0
        if ((timestamps != null || positions.isSequential()) && (!info.isHdr || useBitmapForHdr)) {
            val width = (height * info.width.toFloat() / info.height).roundToInt().coerceAtLeast(1)
            flow {
                val times = timestamps ?: frameTimes(
                    uri = input,
                    startMs = positions.first(),
                    endMs = positions.last()
                )
                if (times.isEmpty()) return@flow
                val targets = if (times === positions) positions else positions.map { position ->
                    val match = times.binarySearch(position)
                    times[if (match < 0) (-match - 2).coerceAtLeast(0) else match]
                }
                MediaDecoder(
                    input = input,
                    video = true
                ).use { decoder ->
                    FrameReader(
                        format = decoder.format,
                        rotation = info.rotation,
                        width = width,
                        height = height
                    ).use { reader ->
                        while (index < targets.size) {
                            val last = targets.sequenceEnd(index)
                            decoder.frames(
                                startUs = targets[index] * 1000,
                                endUs = (targets[last] + 1) * 1000,
                                onFrame = { image, timeUs ->
                                    val time = timeUs / 1000
                                    if (targets.getOrNull(index) != time) return@frames
                                    val bitmap = reader.read(image)
                                    val frame = if (keepFrames) {
                                        bitmap.copy(Bitmap.Config.ARGB_8888, false)
                                    } else bitmap
                                    while (targets.getOrNull(index) == time) {
                                        emit(time to frame)
                                        index++
                                    }
                                }
                            )
                            if (index <= last) return@flow
                        }
                    }
                }
            }.catchDecoderFailure().collect { [time, frame] ->
                onFrame(index, time, frame)
            }
        }
        if (index == positions.size) return

        extract(
            input = input,
            info = info,
            count = positions.size - index,
            height = height,
            position = { positions[index + it] },
            onFrame = { offset, time, frame ->
                onFrame(index + offset, time, frame)
            }
        )
    }

    private fun <T> Flow<T>.catchDecoderFailure() = catch {
        if (it !is IOException && it !is IllegalStateException && it !is IllegalArgumentException) throw it
    }

    private suspend fun extract(
        input: Uri,
        info: VideoInfo,
        count: Int,
        height: Int = info.height,
        position: (Int) -> Long,
        onFrame: suspend (Int, Long, Bitmap) -> Unit
    ) {
        if (info.isHdr && useBitmapForHdr) {
            val width = (height * info.width.toFloat() / info.height).roundToInt().coerceAtLeast(1)
            MediaDecoder(
                input = input,
                video = true
            ).use { decoder ->
                FrameReader(
                    format = decoder.format,
                    rotation = info.rotation,
                    width = width,
                    height = height
                ).use { reader ->
                    repeat(count) { index ->
                        val target = position(index)
                        val time = frameTimes(
                            uri = input,
                            startMs = target,
                            endMs = target
                        ).lastOrNull() ?: target
                        var frame: Bitmap? = null
                        decoder.frames(
                            startUs = time * 1000,
                            endUs = (time + 1) * 1000,
                            onFrame = { image, _ ->
                                frame = reader.read(image).copy(Bitmap.Config.ARGB_8888, false)
                            }
                        )
                        onFrame(
                            index,
                            time,
                            checkNotNull(frame) { getString(R.string.video_unsupported) }
                        )
                    }
                }
            }
            return
        }
        withContext(Dispatchers.Main.immediate) {
            FrameExtractor.Builder(appContext, MediaItem.fromUri(input)).apply {
                if (Util.isRunningOnEmulator()) setMediaCodecSelector(MediaCodecSelector.PREFER_SOFTWARE)
                if (height != info.height) setEffects(listOf(Presentation.createForHeight(height)))
            }.build().use { extractor ->
                repeat(count) { index ->
                    val request = extractor.getFrame(position(index))
                    withContext(Dispatchers.IO) {
                        val frame = runInterruptible { request.get() }
                        onFrame(index, frame.presentationTimeMs, frame.bitmap)
                    }
                }
            }
        }
    }

    private suspend fun contactSheet(
        input: Uri,
        info: VideoInfo,
        params: VideoParams.ContactSheet,
        output: File,
        onProgress: (Float) -> Unit,
        onImage: suspend (Bitmap, Long) -> Unit
    ) {
        val sheet = ContactSheet(
            info = info,
            params = params,
            extension = output.extension
        )
        try {
            contactSheetFrames(
                input = input,
                info = info,
                params = params,
                height = sheet.cellHeight,
                onProgress = onProgress,
                onFrame = sheet::draw
            )
            onImage(sheet.bitmap, params.range.resolve(info).startMs)
        } finally {
            sheet.bitmap.recycle()
        }
    }

    suspend fun contactSheetFrames(
        input: Uri,
        info: VideoInfo,
        params: VideoParams.ContactSheet,
        height: Int,
        onProgress: (Float) -> Unit = {},
        onFrame: (Int, Long, Bitmap) -> Unit
    ) {
        val [start, end] = params.range.resolve(info)
        val count = params.columns * params.rows
        scaledFrames(
            input = input,
            info = info,
            positions = List(count) { start + (end - start) * it / count },
            height = minOf(height, info.height),
            onFrame = { index, time, frame ->
                onFrame(index, time, frame)
                onProgress((index + 1f) / count)
            }
        )
    }

    private suspend fun animation(
        input: Uri,
        info: VideoInfo,
        params: VideoParams.ToAnimation,
        output: File,
        onProgress: (Float) -> Unit
    ) {
        val [start, end] = params.range.resolve(info)
        val width = params.width.takeIf { it > 0 } ?: info.width
        val height = (width * info.height.toFloat() / info.width).roundToInt().coerceAtLeast(1)
        val fps = params.fps
        val count = ((end - start) * fps + 999) / 1000
        val tick = if (params.format == AnimationFormat.Gif) 10 else 1

        suspend fun frames(write: suspend (Bitmap, Int) -> Unit) {
            var index = 0L
            fun timeUs() = start * 1000 + index * 1_000_000 / fps
            fun boundary(i: Long) = (i * (1000 / tick) + fps / 2) / fps

            suspend fun writeFrame(frame: Bitmap) {
                currentCoroutineContext().ensureActive()
                val to = if (index == count - 1) {
                    (end - start + tick / 2) / tick
                } else boundary(index + 1)
                write(frame, ((to - boundary(index)).coerceAtLeast(1) * tick).toInt())
                index++
                onProgress(index.toFloat() / count)
            }

            suspend fun writeUntil(frame: Bitmap, untilUs: Long) {
                while (index < count && timeUs() < untilUs) writeFrame(frame)
            }

            if (info.isHdr && !useBitmapForHdr) {
                return extract(
                    input = input,
                    info = info,
                    count = count.toInt(),
                    height = height,
                    position = { start + it * 1000L / fps },
                    onFrame = { _, _, frame ->
                        writeFrame(frame)
                    }
                )
            }

            MediaDecoder(
                input = input,
                video = true
            ).use { decoder ->
                FrameReader(
                    format = decoder.format,
                    rotation = info.rotation,
                    width = width,
                    height = height
                ).use { reader ->
                    var previous: Bitmap? = null
                    decoder.frames(
                        startUs = start * 1000,
                        endUs = end * 1000,
                        includePreroll = true,
                        onFrame = { image, time ->
                            previous?.let {
                                writeUntil(
                                    frame = it,
                                    untilUs = time
                                )
                            }
                            if (index < count) previous = reader.read(image)
                        }
                    )
                    writeUntil(
                        frame = checkNotNull(previous),
                        untilUs = end * 1000
                    )
                }
            }
        }

        when (params.format) {
            AnimationFormat.Gif -> output.outputStream().buffered().use { stream ->
                val encoder = GifEncoder()
                    .setRepeat(params.repeats)
                    .setQuality(params.quality)
                    .setSize(width, height)
                check(encoder.start(stream))
                frames(
                    write = { frame, duration ->
                        check(encoder.setDelay(duration).addFrame(frame))
                    }
                )
                check(encoder.finish())
            }

            AnimationFormat.Apng -> output.outputStream().buffered().use { stream ->
                val encoder = ApngEncoder(
                    outputStream = stream,
                    width = width,
                    height = height,
                    numberOfFrames = count.toInt()
                ).apply {
                    setOptimiseApng(false)
                    setRepetitionCount(params.repeats)
                    setCompressionLevel((params.quality * 9f / 100).roundToInt())
                }
                frames(write = { frame, duration -> encoder.writeFrame(frame, duration.toFloat()) })
                encoder.writeEnd()
            }

            AnimationFormat.Webp -> AnimatedWebpEncoder(
                quality = params.quality,
                loopCount = params.repeats
            ).encodeTo(
                file = output,
                width = width,
                height = height,
                writeFrames = { write ->
                    frames(write = { frame, duration -> write(frame, duration) })
                }
            )

            AnimationFormat.Jxl -> JxlAnimatedEncoder(
                width = width,
                height = height,
                numLoops = params.repeats,
                quality = params.quality,
                channelsConfiguration = JxlChannelsConfiguration.RGB,
                compressionOption = if (params.quality == 100) {
                    JxlCompressionOption.LOSSLESS
                } else JxlCompressionOption.LOSSY
            ).use { encoder ->
                frames(write = { frame, duration -> encoder.addFrame(frame, duration) })
                output.writeBytes(encoder.encode())
            }
        }
    }

}