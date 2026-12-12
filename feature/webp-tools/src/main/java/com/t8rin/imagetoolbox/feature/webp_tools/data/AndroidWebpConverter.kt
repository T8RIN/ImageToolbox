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

package com.t8rin.imagetoolbox.feature.webp_tools.data

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import com.awxkee.jxlcoderlibjxl.JxlAnimatedEncoder
import com.awxkee.jxlcoderlibjxl.JxlChannelsConfiguration
import com.awxkee.jxlcoderlibjxl.JxlCompressionOption
import com.awxkee.jxlcoderlibjxl.JxlDecodingSpeed
import com.t8rin.awebp.decoder.AnimatedWebpDecoder
import com.t8rin.awebp.encoder.AnimatedWebpEncoder
import com.t8rin.gif_converter.GifEncoder
import com.t8rin.imagetoolbox.core.data.image.utils.AnimationFrame
import com.t8rin.imagetoolbox.core.data.image.utils.placeOnAnimationCanvas
import com.t8rin.imagetoolbox.core.data.image.utils.transformForMerge
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.AnimationMergeItem
import com.t8rin.imagetoolbox.core.domain.image.model.AnimationMergeParams
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.feature.webp_tools.domain.WebpConverter
import com.t8rin.imagetoolbox.feature.webp_tools.domain.WebpParams
import com.t8rin.neural_tools.animation.Rife
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import oupson.apng.encoder.ApngEncoder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import javax.inject.Inject

private const val MIN_FRAME_DELAY_MILLIS = 10


internal class AndroidWebpConverter @Inject constructor(
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageShareProvider: ImageShareProvider<Bitmap>,
    private val imageScaler: ImageScaler<Bitmap>,
    @ApplicationContext private val context: Context,
    dispatchersHolder: DispatchersHolder
) : DispatchersHolder by dispatchersHolder, WebpConverter {

    override suspend fun mergeWebps(
        items: List<AnimationMergeItem>,
        params: AnimationMergeParams,
        onFailure: (Throwable) -> Unit,
        onProgress: () -> Unit
    ): ByteArray? = withContext(defaultDispatcher) {
        runSuspendCatching {
            require(items.size >= params.minClipCount)
            val quality = requireNotNull(params.quality as? Quality.Base)
            val sizes = items.map { item ->
                requireNotNull(item.uri.bytes).webpCanvasSize()
            }
            val outputWidth = sizes.maxOf { it.first }
            val outputHeight = sizes.maxOf { it.second }
            val encoder = AnimatedWebpEncoder(
                quality = quality.qualityValue,
                loopCount = params.repeatCount,
                backgroundColor = Color.Transparent.toArgb()
            )
            val retainedBitmaps = mutableListOf<Bitmap>()
            val rife = if (params.interpolateFrames) Rife.open() else null
            try {
                items.forEachIndexed { clipIndex, item ->
                    currentCoroutineContext().ensureActive()
                    val frames = mutableListOf<AnimationFrame>()
                    AnimatedWebpDecoder(
                        context = context,
                        sourceUri = item.uri.toUri(),
                        coroutineScope = CoroutineScope(decodingDispatcher)
                    ).frames().collect { frame ->
                        retainedBitmaps += frame.bitmap
                        frames += AnimationFrame(
                            bitmap = frame.bitmap,
                            durationMillis = frame.duration.coerceAtLeast(MIN_FRAME_DELAY_MILLIS)
                        )
                    }
                    val indices = frames.indices.toList().transformForMerge(item)
                    val placed = frames.map { frame ->
                        frame.bitmap.placeOnAnimationCanvas(
                            width = outputWidth,
                            height = outputHeight,
                            scaleToFit = params.normalizeFrameSizes
                        ).also { retainedBitmaps += it }
                    }
                    val midpoints = mutableMapOf<Int, Bitmap>()
                    indices.forEachIndexed { index, from ->
                        val duration = frames[from].durationMillis
                        val to = indices.getOrNull(index + 1)
                        if (rife != null && to != null && duration >= 2 * MIN_FRAME_DELAY_MILLIS) {
                            val first = minOf(from, to)
                            val midpoint = midpoints.getOrPut(first) {
                                rife.interpolate(placed[first], placed[first + 1])
                                    .also { retainedBitmaps += it }
                            }
                            encoder.addFrame(placed[from], duration / 2)
                            encoder.addFrame(midpoint, duration - duration / 2)
                        } else {
                            encoder.addFrame(
                                bitmap = placed[from],
                                duration = duration + if (to == null && clipIndex < items.lastIndex) {
                                    params.transitionDelayMillis.coerceAtLeast(0)
                                } else 0
                            )
                        }
                    }
                    onProgress()
                }
                encoder.encode()
            } finally {
                rife?.close()
                retainedBitmaps.distinct().forEach(Bitmap::recycle)
            }
        }.onFailure(onFailure).getOrNull()
    }

    override fun extractFramesFromWebp(
        webpUri: String,
        imageFormat: ImageFormat,
        quality: Quality
    ): Flow<String> = AnimatedWebpDecoder(
        sourceFile = webpUri.file,
        coroutineScope = CoroutineScope(decodingDispatcher)
    ).frames().mapNotNull { frame ->
        imageShareProvider.cacheImage(
            image = frame.bitmap,
            imageInfo = ImageInfo(
                width = frame.bitmap.width,
                height = frame.bitmap.height,
                imageFormat = imageFormat,
                quality = quality
            )
        ).also {
            frame.bitmap.recycle()
        }
    }

    override suspend fun createWebpFromImageUris(
        imageUris: List<String>,
        params: WebpParams,
        onFailure: (Throwable) -> Unit,
        onProgress: () -> Unit
    ): ByteArray? = withContext(defaultDispatcher) {
        val size = params.size ?: imageGetter.getImage(data = imageUris[0])!!.run {
            IntegerSize(width, height)
        }

        if (size.width <= 0 || size.height <= 0) {
            onFailure(IllegalArgumentException("Width and height must be > 0"))
            return@withContext null
        }

        val encoder = AnimatedWebpEncoder(
            quality = params.quality.qualityValue,
            loopCount = params.repeatCount,
            backgroundColor = Color.Transparent.toArgb()
        )

        imageUris.forEach { uri ->
            imageGetter.getImage(
                data = uri,
                size = size
            )?.let {
                encoder.addFrame(
                    bitmap = imageScaler.scaleImage(
                        image = imageScaler.scaleImage(
                            image = it,
                            width = size.width,
                            height = size.height,
                            resizeType = ResizeType.Flexible
                        ),
                        width = size.width,
                        height = size.height,
                        resizeType = ResizeType.CenterCrop(
                            canvasColor = Color.Transparent.toArgb()
                        )
                    ),
                    duration = params.delay
                )
            }
            onProgress()
        }

        runSuspendCatching {
            encoder.encode()
        }.onFailure(onFailure).getOrNull()
    }

    override suspend fun convertWebpToGif(
        webpUris: List<String>,
        quality: Quality.Base,
        onProgress: suspend (String, ByteArray) -> Unit
    ) = withContext(defaultDispatcher) {
        webpUris.forEach { uri ->
            runSuspendCatching {
                val webpData = requireNotNull(uri.bytes)
                val output = ByteArrayOutputStream()
                val encoder = GifEncoder()
                    .setRepeat(webpData.webpLoopCount())
                    .setQuality(quality.qualityValue)
                    .setDispose(2)
                    .setTransparent(Color.Transparent.toArgb())
                var frameCount = 0

                AnimatedWebpDecoder(
                    context = context,
                    sourceUri = uri.toUri(),
                    coroutineScope = CoroutineScope(decodingDispatcher)
                ).frames().collect { frame ->
                    currentCoroutineContext().ensureActive()
                    if (frameCount == 0) {
                        encoder
                            .setSize(frame.bitmap.width, frame.bitmap.height)
                            .start(output)
                    }
                    encoder
                        .setDelay(frame.duration.coerceAtLeast(MIN_FRAME_DELAY_MILLIS))
                        .addFrame(frame.bitmap)
                    frame.bitmap.recycle()
                    frameCount++
                }

                require(frameCount > 0)
                encoder.finish()
                onProgress(uri, output.toByteArray())
            }
        }
    }

    override suspend fun convertWebpToApng(
        webpUris: List<String>,
        onProgress: suspend (String, ByteArray) -> Unit
    ) = withContext(defaultDispatcher) {
        webpUris.forEach { uri ->
            runSuspendCatching {
                val webpData = requireNotNull(uri.bytes)
                val output = ByteArrayOutputStream()
                var encoder: ApngEncoder? = null
                var frameCount = 0

                AnimatedWebpDecoder(
                    context = context,
                    sourceUri = uri.toUri(),
                    coroutineScope = CoroutineScope(decodingDispatcher)
                ).frames().collect { frame ->
                    currentCoroutineContext().ensureActive()
                    val apngEncoder = encoder ?: ApngEncoder(
                        outputStream = output,
                        width = frame.bitmap.width,
                        height = frame.bitmap.height,
                        numberOfFrames = webpData.webpFrameCount()
                    ).apply {
                        setEncodeAlpha(true)
                        setOptimiseApng(false)
                        setRepetitionCount(webpData.webpLoopCount())
                    }.also { encoder = it }
                    apngEncoder.writeFrame(
                        btm = frame.bitmap,
                        delay = frame.duration.coerceAtLeast(MIN_FRAME_DELAY_MILLIS).toFloat()
                    )
                    frame.bitmap.recycle()
                    frameCount++
                }

                require(frameCount > 0)
                requireNotNull(encoder).writeEnd()
                onProgress(uri, output.toByteArray())
            }
        }
    }

    override suspend fun convertWebpToJxl(
        webpUris: List<String>,
        quality: Quality.Jxl,
        onProgress: suspend (String, ByteArray) -> Unit
    ) = withContext(defaultDispatcher) {
        webpUris.forEach { uri ->
            runSuspendCatching {
                val webpData = requireNotNull(uri.bytes)
                var encoder: JxlAnimatedEncoder? = null
                var frameCount = 0

                AnimatedWebpDecoder(
                    context = context,
                    sourceUri = uri.toUri(),
                    coroutineScope = CoroutineScope(decodingDispatcher)
                ).frames().collect { frame ->
                    currentCoroutineContext().ensureActive()
                    val jxlEncoder = encoder ?: JxlAnimatedEncoder(
                        width = frame.bitmap.width,
                        height = frame.bitmap.height,
                        numLoops = webpData.webpLoopCount(),
                        channelsConfiguration = when (quality.channels) {
                            Quality.Channels.RGBA -> JxlChannelsConfiguration.RGBA
                            Quality.Channels.RGB -> JxlChannelsConfiguration.RGB
                            Quality.Channels.Monochrome -> JxlChannelsConfiguration.MONOCHROME
                        },
                        compressionOption = if (quality.qualityValue == 100) {
                            JxlCompressionOption.LOSSLESS
                        } else JxlCompressionOption.LOSSY,
                        effort = quality.effort.coerceAtLeast(1),
                        quality = quality.qualityValue,
                        decodingSpeed = JxlDecodingSpeed.entries.first {
                            it.ordinal == quality.speed
                        }
                    ).also { encoder = it }
                    jxlEncoder.addFrame(
                        bitmap = frame.bitmap,
                        duration = frame.duration.coerceAtLeast(MIN_FRAME_DELAY_MILLIS)
                    )
                    frame.bitmap.recycle()
                    frameCount++
                }

                require(frameCount > 0)
                onProgress(uri, requireNotNull(encoder).encode())
            }
        }
    }

    private val String.inputStream: InputStream?
        get() = context
            .contentResolver
            .openInputStream(toUri())

    private val String.bytes: ByteArray?
        get() = inputStream?.use { it.readBytes() }

    private val String.file: File
        get() {
            val gifFile = File(context.cacheDir, "temp.webp")
            inputStream?.use { gifStream ->
                gifStream.copyTo(FileOutputStream(gifFile))
            }
            return gifFile
        }

    private fun ByteArray.webpLoopCount(): Int {
        var offset = 12
        while (offset + 8 <= size) {
            val chunkSize = readUInt32LittleEndian(offset + 4).toInt()
            val dataOffset = offset + 8
            if (matchesAscii(offset, "ANIM") && chunkSize >= 6 && dataOffset + 6 <= size) {
                return readUInt16LittleEndian(dataOffset + 4)
            }
            val nextOffset = dataOffset.toLong() + chunkSize + (chunkSize and 1)
            if (nextOffset !in (offset + 1)..size) break
            offset = nextOffset.toInt()
        }
        return 0
    }

    private fun ByteArray.webpCanvasSize(): Pair<Int, Int> {
        var offset = 12
        while (offset + 8 <= size) {
            val chunkSize = readUInt32LittleEndian(offset + 4).toInt()
            val dataOffset = offset + 8
            if (dataOffset + chunkSize > size) break
            if (matchesAscii(offset, "VP8X") && chunkSize >= 10) {
                val width = readUInt24LittleEndian(dataOffset + 4) + 1
                val height = readUInt24LittleEndian(dataOffset + 7) + 1
                return width to height
            }
            offset = dataOffset + chunkSize + (chunkSize and 1)
        }
        error("WEBP canvas size is missing")
    }

    private fun ByteArray.webpFrameCount(): Int {
        var frameCount = 0
        var offset = 12
        while (offset + 8 <= size) {
            val chunkSize = readUInt32LittleEndian(offset + 4)
            val dataOffset = offset + 8
            if (matchesAscii(offset, "ANMF")) frameCount++
            val nextOffset = dataOffset.toLong() + chunkSize + (chunkSize and 1)
            if (nextOffset !in (offset + 1)..size) break
            offset = nextOffset.toInt()
        }
        return frameCount.coerceAtLeast(1)
    }

    private fun ByteArray.readUInt16LittleEndian(offset: Int): Int =
        (this[offset].toInt() and 0xFF) or
                ((this[offset + 1].toInt() and 0xFF) shl 8)

    private fun ByteArray.readUInt24LittleEndian(offset: Int): Int =
        (this[offset].toInt() and 0xFF) or
                ((this[offset + 1].toInt() and 0xFF) shl 8) or
                ((this[offset + 2].toInt() and 0xFF) shl 16)

    private fun ByteArray.readUInt32LittleEndian(offset: Int): Long =
        (this[offset].toLong() and 0xFF) or
                ((this[offset + 1].toLong() and 0xFF) shl 8) or
                ((this[offset + 2].toLong() and 0xFF) shl 16) or
                ((this[offset + 3].toLong() and 0xFF) shl 24)

    private fun ByteArray.matchesAscii(offset: Int, value: String): Boolean =
        value.indices.all { index -> this[offset + index] == value[index].code.toByte() }


}
