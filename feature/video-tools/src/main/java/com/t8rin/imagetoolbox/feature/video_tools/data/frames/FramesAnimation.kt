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
import com.awxkee.jxlcoderlibjxl.JxlAnimatedImage
import com.t8rin.awebp.decoder.AnimatedWebpDecoder
import com.t8rin.gif_converter.GifDecoder
import com.t8rin.imagetoolbox.core.data.image.utils.AnimationFrame
import com.t8rin.imagetoolbox.core.data.image.utils.apngAnimationInfo
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.VideoEncoder
import com.t8rin.imagetoolbox.feature.video_tools.data.input.readMediaBytes
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import oupson.apng.decoder.ApngDecoder
import java.io.DataInputStream
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.roundToInt

internal suspend fun Uri.animationInfo(): VideoInfo {
    lateinit var info: VideoInfo
    readAnimation(this, onInfo = { data, _ -> info = data })
    return info
}

internal suspend fun animationToVideo(
    input: Uri,
    info: VideoInfo,
    params: VideoParams.FromAnimation,
    output: File,
    onProgress: (Float) -> Unit
) {
    val background = params.background or Color.BLACK
    val width = info.width + info.width % 2
    val height = info.height + info.height % 2
    val fps = params.fps.takeIf { it > 0 } ?: info.fps.roundToInt().coerceIn(1, 60)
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

        val cache = if (params.boomerang) AnimationCache(width, height, fps) else null
        cache.use {
            repeat(passes) { pass ->
                if (pass > 0 && cache != null) {
                    val indices = if (pass % 2 == 0) 0 until frameCount else frameCount - 1 downTo 0
                    for (index in indices) {
                        currentCoroutineContext().ensureActive()
                        val duration = cache.read(index)
                        encoder.queue(timeUs, cache::draw)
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
                        }
                    ) { [bitmap, durationMillis] ->
                        encoder.queue(timeUs) { image ->
                            bitmap.writeYuv(image, background)
                            cache?.append(image, durationMillis)
                        }
                        advance(durationMillis)
                    }
                }
                check(frameIndex == frameCount.toLong() * (pass + 1))
            }
        }
        encoder.finish(timeUs)
    }
}

private class AnimationCache(
    width: Int,
    height: Int,
    fps: Int
) : AutoCloseable {

    private val frames = ReverseVideo.FrameBuffer(width, height, fps)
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
    onInfo: (VideoInfo, Int) -> Unit,
    onFrame: (suspend (AnimationFrame) -> Unit)? = null
) = withContext(Dispatchers.IO) {
    fun invalid(): Nothing =
        throw IllegalArgumentException(getString(R.string.video_invalid_animation))

    fun info(width: Int, height: Int, delays: List<Int>) {
        if (width <= 0 || height <= 0 || delays.size < 2) invalid()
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
        onFrame?.invoke(AnimationFrame(bitmap, delay.coerceAtLeast(1)))
    }

    val source = requireNotNull(appContext.contentResolver.openInputStream(input))
    DataInputStream(source.buffered()).use { stream ->
        val header = ByteArray(12)
        stream.mark(header.size)
        stream.readFully(header)
        stream.reset()
        val signature = header.toString(Charsets.ISO_8859_1)
        when {
            signature.startsWith("GIF8") -> {
                val decoder = GifDecoder()
                if (decoder.read(input.readMediaBytes(stream)) != GifDecoder.STATUS_OK) invalid()
                val width = header[6].toUByte().toInt() + 256 * header[7].toUByte().toInt()
                val height = header[8].toUByte().toInt() + 256 * header[9].toUByte().toInt()
                info(width, height, List(decoder.frameCount, decoder::getDelay))
                if (onFrame != null) {
                    repeat(decoder.frameCount) {
                        decoder.advance()
                        frame(decoder.nextFrame ?: invalid(), decoder.nextDelay)
                    }
                }
            }

            signature.startsWith("\u0089PNG") -> {
                val animation = stream.apngAnimationInfo(minFrameDelayMillis = 1)
                val delays = animation.frameDelaysMillis
                info(animation.width, animation.height, delays)
                if (onFrame != null) {
                    var index = 0
                    requireNotNull(appContext.contentResolver.openInputStream(input)).use { apng ->
                        ApngDecoder(apng).decodeAsync(currentCoroutineContext()) { bitmap ->
                            frame(bitmap, delays[index++])
                        }
                    }
                }
            }

            signature.startsWith("RIFF") && signature.endsWith("WEBP") -> {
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
                                frame(next.bitmap, next.duration)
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
                    info(decoder.getWidth(), decoder.getHeight(), delays)
                    if (onFrame != null) {
                        delays.forEachIndexed { index, delay ->
                            val bitmap = decoder.getFrame(index)
                            try {
                                frame(bitmap, delay)
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }

            else -> invalid()
        }
    }
}