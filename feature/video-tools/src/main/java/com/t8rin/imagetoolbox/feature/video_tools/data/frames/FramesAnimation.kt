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

package com.t8rin.imagetoolbox.feature.video_tools.data.frames

import android.graphics.Bitmap
import android.graphics.Color
import android.media.Image
import android.net.Uri
import androidx.core.net.toUri
import com.awxkee.jxlcoderlibjxl.JxlAnimatedImage
import com.t8rin.awebp.decoder.AnimatedWebpDecoder
import com.t8rin.gif_converter.GifDecoder
import com.t8rin.imagetoolbox.core.data.image.utils.AnimationFrame
import com.t8rin.imagetoolbox.core.data.image.utils.apngAnimationInfo
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.cacheVideoPreview
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.VideoEncoder
import com.t8rin.imagetoolbox.feature.video_tools.data.input.imageVideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.readMediaBytes
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoTransition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import oupson.apng.decoder.ApngDecoder
import java.io.DataInputStream
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.roundToInt

internal suspend fun Uri.animationInfo(): VideoInfo {
    lateinit var info: VideoInfo
    readAnimation(
        input = this,
        onInfo = { data, _ -> info = data }
    )
    return info
}

internal suspend fun Uri.prepareAnimation(): Pair<File, VideoInfo>? {
    var source: VideoInfo? = null
    readAnimation(
        input = this,
        asClip = true,
        onInfo = { info, _ -> source = info }
    )
    val info = source ?: return null
    return cacheVideoPreview(
        dispatcher = Dispatchers.IO,
        write = { folder ->
            if (info.isImage) {
                val file = File(folder, "slide.png")
                readAnimation(
                    input = this,
                    asClip = true,
                    onInfo = { _, _ -> },
                    onFrame = { frame ->
                        file.outputStream().buffered().use {
                            check(frame.bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                        }
                    }
                )
                file to info
            } else {
                val file = File(folder, "animation.mp4")
                animationToVideo(
                    input = this,
                    info = info,
                    params = VideoParams.FromAnimation(),
                    output = file,
                    onProgress = {},
                    asClip = true
                )
                file to file.toUri().videoInfo()
            }
        }
    )
}

internal suspend fun animationToVideo(
    input: Uri,
    info: VideoInfo,
    params: VideoParams.FromAnimation,
    output: File,
    onProgress: (Float) -> Unit,
    asClip: Boolean = false
) {
    val background = params.background or Color.BLACK
    val width = info.width + info.width % 2
    val height = info.height + info.height % 2
    val fps = params.fps.takeIf { it > 0 }
        ?: info.fps.roundToInt().coerceIn(if (asClip) 30 else 1, 60)
    VideoEncoder(
        output = output,
        width = width,
        height = height,
        frameRate = fps,
        bitrate = params.bitrate * 1000
    ).use { encoder ->
        var frameIndex = 0L
        var timeUs = 0L
        val passes = params.repeats * if (params.boomerang) 2 else 1
        var frameCount = 0

        fun advance(durationMillis: Int) {
            frameIndex++
            timeUs = if (params.fps > 0) {
                frameIndex * 1_000_000 / params.fps
            } else timeUs + durationMillis * 1000L
            onProgress(frameIndex.toFloat() / frameCount / passes)
        }

        val buffer = if (asClip) ReverseVideo.FrameBuffer(
            width = width,
            height = height,
            fps = fps
        ) else null
        val cache = if (params.boomerang) AnimationCache(
            width = width,
            height = height,
            fps = fps
        ) else null
        cache.use {
            repeat(passes) { pass ->
                if (pass > 0 && cache != null) {
                    val indices = if (pass % 2 == 0) 0 until frameCount else frameCount - 1 downTo 0
                    for (index in indices) {
                        currentCoroutineContext().ensureActive()
                        val duration = cache.read(index)
                        encoder.queue(
                            ptsUs = timeUs,
                            draw = cache::draw
                        )
                        advance(duration)
                    }
                } else {
                    readAnimation(
                        input = input,
                        onInfo = { source, count ->
                            require(source.width == info.width && source.height == info.height) {
                                getString(R.string.video_invalid_animation)
                            }
                            frameCount = count
                        },
                        onFrame = { [bitmap, durationMillis] ->
                            val hold = buffer?.takeIf { durationMillis > 1000 / fps }
                            lateinit var frame: ByteArray
                            encoder.queue(
                                ptsUs = timeUs,
                                draw = { image ->
                                    bitmap.writeYuv(
                                        image = image,
                                        background = background
                                    )
                                    cache?.append(image, durationMillis)
                                    if (hold != null) frame = hold.read(image, 0)
                                }
                            )
                            if (hold != null) {
                                encoder.holdFrame(
                                    startUs = timeUs,
                                    endUs = timeUs + (durationMillis - 1) * 1000L,
                                    durationUs = info.durationMs * 1000,
                                    fps = fps,
                                    draw = { hold.write(it, frame) }
                                )
                            }
                            advance(durationMillis)
                        }
                    )
                }
                check(frameIndex == frameCount.toLong() * (pass + 1))
            }
        }
        encoder.finish(timeUs)
    }
}

private suspend fun VideoEncoder.holdFrame(
    startUs: Long,
    endUs: Long,
    durationUs: Long,
    fps: Int,
    draw: (Image) -> Unit
) {
    val transitionUs = VideoTransition.MAX_DURATION_MS * 1000
    val lastTransitionStart = durationUs - transitionUs
    var timeUs = startUs
    while (timeUs < endUs) {
        timeUs += 1_000_000 / fps
        if (timeUs > transitionUs && timeUs < lastTransitionStart) {
            timeUs = lastTransitionStart
        }
        queue(
            ptsUs = minOf(timeUs, endUs),
            draw = draw
        )
    }
}

private class AnimationCache(
    width: Int,
    height: Int,
    fps: Int
) : AutoCloseable {

    private val frames = ReverseVideo.FrameBuffer(
        width = width,
        height = height,
        fps = fps
    )
    private val file = File.createTempFile("animation", ".yuv", appContext.cacheDir)
    private val cache = RandomAccessFile(file, "rw")
    private lateinit var frame: ByteArray

    fun append(image: Image, durationMillis: Int) {
        frame = frames.read(image, 0)
        cache.writeInt(durationMillis)
        cache.write(frame)
    }

    fun read(index: Int): Int {
        cache.seek(index.toLong() * (frame.size + Int.SIZE_BYTES))
        val duration = cache.readInt()
        cache.readFully(frame)
        return duration
    }

    fun draw(image: Image) = frames.write(image, frame)

    override fun close() {
        try {
            cache.close()
        } finally {
            file.delete()
        }
    }
}

internal suspend fun readAnimation(
    input: Uri,
    asClip: Boolean = false,
    onInfo: (VideoInfo, Int) -> Unit,
    onFrame: (suspend (AnimationFrame) -> Unit)? = null
) = withContext(Dispatchers.IO) {
    fun invalid(): Nothing =
        throw IllegalArgumentException(getString(R.string.video_invalid_animation))

    fun info(width: Int, height: Int, delays: List<Int>) {
        if (width <= 0 || height <= 0 || delays.isEmpty()) invalid()
        if (delays.size == 1) {
            if (!asClip) invalid()
            onInfo(
                imageVideoInfo(
                    width = width,
                    height = height,
                    codec = MimeType.StaticPng.entry
                ),
                1
            )
            return
        }
        val duration = delays.sumOf { it.coerceAtLeast(1).toLong() }
        onInfo(
            VideoInfo(
                width = width,
                height = height,
                durationMs = duration,
                fps = delays.size * 1000f / duration
            ),
            delays.size
        )
    }

    suspend fun frame(bitmap: Bitmap, delay: Int) {
        currentCoroutineContext().ensureActive()
        onFrame?.invoke(
            AnimationFrame(
                bitmap = bitmap,
                durationMillis = delay.coerceAtLeast(1)
            )
        )
    }

    val source = requireNotNull(appContext.contentResolver.openInputStream(input))
    DataInputStream(source.buffered()).use { stream ->
        val header = ByteArray(12)
        stream.mark(21)
        stream.readFully(header)
        stream.reset()
        val signature = header.toString(Charsets.ISO_8859_1)
        when {
            signature.startsWith("GIF8") -> GifDecoder().use { decoder ->
                val data = input.readMediaBytes(stream)
                if (runInterruptible { decoder.read(data) } != GifDecoder.STATUS_OK) invalid()
                val width = header[6].toUByte().toInt() + 256 * header[7].toUByte().toInt()
                val height = header[8].toUByte().toInt() + 256 * header[9].toUByte().toInt()
                info(
                    width = width,
                    height = height,
                    delays = List(decoder.frameCount, decoder::getDelay)
                )
                if (onFrame != null) {
                    repeat(decoder.frameCount) {
                        decoder.advance()
                        frame(
                            bitmap = runInterruptible { decoder.nextFrame } ?: invalid(),
                            delay = decoder.nextDelay
                        )
                    }
                }
            }

            signature.startsWith("\u0089PNG") -> {
                val animation = stream.apngAnimationInfo(minFrameDelayMillis = 1)
                val delays = animation.frameDelaysMillis
                if (asClip && delays.size < 2) return@withContext
                info(
                    width = animation.width,
                    height = animation.height,
                    delays = delays
                )
                if (onFrame != null) {
                    var index = 0
                    requireNotNull(appContext.contentResolver.openInputStream(input)).use { apng ->
                        ApngDecoder(apng).decodeAsync(
                            coroutineContext = currentCoroutineContext(),
                            onGetFrame = { bitmap ->
                                frame(
                                    bitmap = bitmap,
                                    delay = delays[index++]
                                )
                            }
                        )
                    }
                }
            }

            signature.startsWith("RIFF") && signature.endsWith("WEBP") -> {
                if (asClip) {
                    val webp = ByteArray(21)
                    stream.readFully(webp)
                    stream.reset()
                    if (webp.decodeToString(12, 16) != "VP8X" || webp[20].toInt() and 2 == 0) {
                        return@withContext
                    }
                }
                val file = File.createTempFile("animation", ".webp", appContext.cacheDir)
                try {
                    file.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            ensureActive()
                            val count = stream.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                    }
                    AnimatedWebpDecoder.decode(
                        sourceFile = file,
                        onInfo = ::info,
                        onFrame = if (onFrame == null) null else { next ->
                            try {
                                frame(
                                    bitmap = next.bitmap,
                                    delay = next.duration
                                )
                            } finally {
                                next.bitmap.recycle()
                            }
                        }
                    )
                } finally {
                    file.delete()
                }
            }

            signature.startsWith("\u00ff\u000a") || signature.startsWith("JXL ", 4) -> {
                JxlAnimatedImage(input.readMediaBytes(stream)).use { decoder ->
                    val delays = List(decoder.numberOfFrames, decoder::getFrameDuration)
                    info(
                        width = decoder.getWidth(),
                        height = decoder.getHeight(),
                        delays = delays
                    )
                    if (onFrame != null) {
                        delays.forEachIndexed { index, delay ->
                            val bitmap = decoder.getFrame(index)
                            try {
                                frame(
                                    bitmap = bitmap,
                                    delay = delay
                                )
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }

            else -> if (!asClip) invalid()
        }
    }
}