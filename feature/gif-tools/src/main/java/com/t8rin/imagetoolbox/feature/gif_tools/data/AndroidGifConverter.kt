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

package com.t8rin.imagetoolbox.feature.gif_tools.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.awxkee.jxlcoderlibjxl.JxlCoder
import com.awxkee.jxlcoderlibjxl.JxlDecodingSpeed
import com.awxkee.jxlcoderlibjxl.JxlEffort
import com.t8rin.awebp.encoder.AnimatedWebpEncoder
import com.t8rin.gif_converter.GifDecoder
import com.t8rin.gif_converter.GifEncoder
import com.t8rin.imagetoolbox.core.data.image.utils.drawBitmap
import com.t8rin.imagetoolbox.core.data.image.utils.placeOnAnimationCanvas
import com.t8rin.imagetoolbox.core.data.utils.outputStream
import com.t8rin.imagetoolbox.core.data.utils.safeConfig
import com.t8rin.imagetoolbox.core.data.utils.toSoftware
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.saving.FailureNotifier
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifConverter
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifMergeItem
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifMergeParams
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifParams
import com.t8rin.neural_tools.animation.Rife
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import oupson.apng.encoder.ApngEncoder
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import javax.inject.Inject

private const val MIN_FRAME_DELAY_MILLIS = 10

internal class AndroidGifConverter @Inject constructor(
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageShareProvider: ImageShareProvider<Bitmap>,
    @ApplicationContext private val context: Context,
    private val failureNotifier: FailureNotifier,
    dispatchersHolder: DispatchersHolder
) : DispatchersHolder by dispatchersHolder, GifConverter {

    override fun extractFramesFromGif(
        gifUri: String,
        imageFormat: ImageFormat,
        imageFrames: ImageFrames,
        quality: Quality,
        onGetFramesCount: (frames: Int) -> Unit
    ): Flow<String> = extractFramesFromGif(
        gifUri = gifUri,
        imageFrames = imageFrames,
        onGetFramesCount = onGetFramesCount
    ).mapNotNull { [frame] ->
        imageShareProvider.cacheImage(
            image = frame,
            imageInfo = ImageInfo(
                width = frame.width,
                height = frame.height,
                imageFormat = imageFormat,
                quality = quality
            )
        )
    }

    override suspend fun createGifFromImageUris(
        imageUris: List<String>,
        params: GifParams,
        onFailure: (Throwable) -> Unit,
        onProgress: () -> Unit
    ): String? = withContext(defaultDispatcher) {
        params.size?.let { size ->
            if (size.width <= 0 || size.height <= 0) {
                onFailure(IllegalArgumentException("Width and height must be > 0"))
                return@withContext null
            }
        }

        runSuspendCatching {
            imageShareProvider.cacheDataOrThrow(
                filename = "temp_gif.gif"
            ) { writeable ->
                val encoder = GifEncoder()
                    .setRepeat(params.repeatCount)
                    .setQuality(params.quality.qualityValue)
                    .setFrameRate(params.fps.toFloat())
                    .setDispose(if (params.dontStack) 2 else 0)
                    .setTransparent(Color.Transparent.toArgb())
                    .apply {
                        params.size?.let { size ->
                            setSize(
                                width = size.width,
                                height = size.height
                            )
                        }
                        start(writeable.outputStream())
                    }
                val alphas = if (params.crossfadeCount > 1) {
                    (0..255 step (255 / params.crossfadeCount).coerceAtLeast(1))
                        .plus(255)
                        .distinct()
                        .sortedDescending()
                } else emptyList()
                val rife = if (params.interpolateFrames && imageUris.size > 1) Rife.open() else null
                var frameIndex = 0
                var pending: Bitmap? = null
                suspend fun writeFrame(frame: Bitmap) {
                    if (rife == null) {
                        encoder.addFrame(frame)
                        return
                    }
                    val previous = pending
                    val width = params.size?.width ?: previous?.width ?: frame.width
                    val height = params.size?.height ?: previous?.height ?: frame.height
                    // Crossfade reuses its bitmap. Keep the frame on the same canvas as GifEncoder.
                    val current = createBitmap(width, height).also {
                        Canvas(it).drawBitmap(frame, 0f, 0f, null)
                    }
                    pending = current
                    if (previous != null) {
                        try {
                            encoder.addInterpolatedFrame(
                                previous, current, rife, params.interpolatedDelayTicks(frameIndex++)
                            )
                        } finally {
                            previous.recycle()
                        }
                    }
                }
                var nextFrame: Bitmap? = null
                try {
                    imageUris.forEachIndexed { index, uri ->
                        currentCoroutineContext().ensureActive()
                        val frame =
                            (nextFrame ?: imageGetter.getImage(data = uri, size = params.size))!!
                                .apply { setHasAlpha(true) }
                        nextFrame = null
                        writeFrame(frame)
                        if (alphas.isNotEmpty()) {
                            nextFrame = imageUris.getOrNull(index + 1)?.let {
                                imageGetter.getImage(data = it, size = params.size)
                            }
                            nextFrame?.let { next ->
                                val faded = frame.copy(frame.safeConfig, true)
                                val combined = createBitmap(
                                    next.width,
                                    next.height,
                                    next.safeConfig.toSoftware()
                                )
                                try {
                                    val fadedCanvas = Canvas(faded)
                                    val combinedCanvas = Canvas(combined)
                                    alphas.forEach { alpha ->
                                        currentCoroutineContext().ensureActive()
                                        faded.eraseColor(android.graphics.Color.TRANSPARENT)
                                        fadedCanvas.drawBitmap(frame)
                                        fadedCanvas.drawColor(
                                            Color.Black.copy(alpha / 255f).toArgb(),
                                            PorterDuff.Mode.DST_IN
                                        )
                                        combined.eraseColor(android.graphics.Color.TRANSPARENT)
                                        combinedCanvas.drawBitmap(next)
                                        combinedCanvas.drawBitmap(faded)
                                        writeFrame(combined)
                                    }
                                } finally {
                                    faded.recycle()
                                    combined.recycle()
                                }
                            }
                        }
                        onProgress()
                    }
                    pending?.let {
                        encoder.setDelay(params.interpolatedDelayTicks(frameIndex) * 10)
                            .addFrame(it)
                    }
                } finally {
                    pending?.recycle()
                    rife?.close()
                    encoder.finish()
                }
            }
        }.onFailure {
            onFailure(it)
        }.getOrNull()
    }

    override suspend fun mergeGifs(
        items: List<GifMergeItem>,
        params: GifMergeParams,
        onFailure: (Throwable) -> Unit,
        onProgress: () -> Unit
    ): String? = withContext(defaultDispatcher) {
        runSuspendCatching {
            require(items.size >= params.minClipCount)
            val outputSize = withContext(ioDispatcher) {
                items.map { item ->
                    val header = ByteArray(10)
                    requireNotNull(context.contentResolver.openInputStream(item.uri.toUri())).use {
                        DataInputStream(it).readFully(header)
                    }
                    require(header.copyOfRange(0, 3).decodeToString() == "GIF")
                    val width = (header[6].toInt() and 0xff) or ((header[7].toInt() and 0xff) shl 8)
                    val height =
                        (header[8].toInt() and 0xff) or ((header[9].toInt() and 0xff) shl 8)
                    require(width > 0 && height > 0)
                    width to height
                }
            }
            val outputWidth = outputSize.maxOf { it.first }
            val outputHeight = outputSize.maxOf { it.second }

            imageShareProvider.cacheDataOrThrow(filename = "merged_gif.gif") { writeable ->
                val encoder = GifEncoder()
                    .setRepeat(params.repeatCount)
                    .setQuality(params.quality.coerceIn(1, 100))
                    .setDispose(0)
                    .setTransparent(Color.Transparent.toArgb())
                    .setSize(outputWidth, outputHeight)
                encoder.start(writeable.outputStream())

                val rife = if (params.interpolateFrames) Rife.open() else null
                try {
                    items.forEachIndexed { clipIndex, item ->
                        currentCoroutineContext().ensureActive()
                        val transitionDelay = if (clipIndex < items.lastIndex) {
                            params.transitionDelayMillis.coerceAtLeast(0)
                        } else 0
                        val frames = mutableListOf<GifFrame>()
                        var pending: GifFrame? = null
                        suspend fun writeFrame(
                            frame: GifFrame,
                            isLast: Boolean,
                            returning: Boolean = false
                        ) {
                            currentCoroutineContext().ensureActive()
                            val placed = frame.bitmap.placeOnAnimationCanvas(
                                outputWidth, outputHeight, params.normalizeFrameSizes
                            )
                            val delay = frame.durationMillis + if (isLast) transitionDelay else 0
                            if (rife == null) {
                                try {
                                    encoder.setDelay(delay).addFrame(placed)
                                } finally {
                                    if (placed !== frame.bitmap) placed.recycle()
                                }
                                return
                            }

                            // GifDecoder reuses its bitmap when advancing to the next frame.
                            val current = if (placed === frame.bitmap) {
                                placed.toSoftware()
                            } else placed
                            val previous = pending
                            pending = GifFrame(current, frame.durationMillis)
                            try {
                                if (previous != null) {
                                    encoder.addInterpolatedFrame(
                                        before = previous.bitmap,
                                        after = current,
                                        rife = rife,
                                        delayTicks = previous.durationMillis / 10,
                                        reversed = item.reverse != returning
                                    )
                                }
                                if (isLast) encoder.setDelay(delay).addFrame(current)
                            } finally {
                                previous?.bitmap?.recycle()
                            }
                        }

                        try {
                            GifDecoder().use { decoder ->
                                runInterruptible { decoder.read(requireNotNull(item.uri.bytes)) }
                                require(decoder.frameCount > 0)
                                repeat(decoder.frameCount) { index ->
                                    currentCoroutineContext().ensureActive()
                                    decoder.advance()
                                    val bitmap =
                                        runInterruptible { decoder.nextFrame } ?: return@repeat
                                    val duration =
                                        decoder.nextDelay.coerceAtLeast(MIN_FRAME_DELAY_MILLIS)
                                    if (item.reverse || item.boomerang) {
                                        frames += GifFrame(bitmap.toSoftware(), duration)
                                    } else {
                                        writeFrame(
                                            GifFrame(bitmap, duration),
                                            index == decoder.frameCount - 1
                                        )
                                    }
                                }
                            }
                            val ordered = frames.transform(item)
                            ordered.forEachIndexed { index, frame ->
                                writeFrame(
                                    frame = frame,
                                    isLast = index == ordered.lastIndex,
                                    returning = index >= frames.size
                                )
                            }
                        } finally {
                            pending?.bitmap?.recycle()
                            frames.forEach { it.bitmap.recycle() }
                        }
                        onProgress()
                    }
                } finally {
                    rife?.close()
                    encoder.finish()
                }
            }
        }.onFailure(onFailure).getOrNull()
    }

    private suspend fun GifEncoder.addInterpolatedFrame(
        before: Bitmap,
        after: Bitmap,
        rife: Rife.Session,
        delayTicks: Int,
        reversed: Boolean = false
    ) {
        if (delayTicks < 2) {
            setDelay(delayTicks * 10).addFrame(before)
            return
        }
        val firstTicks = delayTicks / 2
        val midpoint = rife.interpolate(before, after, reversed)
        try {
            setDelay(firstTicks * 10).addFrame(before)
            setDelay((delayTicks - firstTicks) * 10).addFrame(midpoint)
        } finally {
            midpoint.recycle()
        }
    }

    private data class GifFrame(
        val bitmap: Bitmap,
        val durationMillis: Int
    )

    private fun List<GifFrame>.transform(item: GifMergeItem): List<GifFrame> {
        val transformed = if (item.reverse) reversed() else this
        return if (item.boomerang && transformed.size > 1) {
            transformed + transformed.dropLast(1).reversed()
        } else transformed
    }

    override suspend fun convertGifToJxl(
        gifUris: List<String>,
        quality: Quality.Jxl,
        onProgress: suspend (String, ByteArray) -> Unit
    ) = withContext(defaultDispatcher) {
        gifUris.forEach { uri ->
            runSuspendCatching {
                uri.bytes?.let { gifData ->
                    JxlCoder.Convenience.gif2JXL(
                        gifData = gifData,
                        quality = quality.qualityValue.coerceIn(0, 99),
                        effort = JxlEffort.entries.first { it.ordinal == quality.effort },
                        decodingSpeed = JxlDecodingSpeed.entries.first { it.ordinal == quality.speed }
                    ).let {
                        onProgress(uri, it)
                    }
                }
            }
        }
    }

    override suspend fun convertGifToWebp(
        gifUris: List<String>,
        quality: Quality.Base,
        onProgress: suspend (String, ByteArray) -> Unit
    ) = withContext(defaultDispatcher) {
        gifUris.forEach { uri ->
            runSuspendCatching {
                val encoder = AnimatedWebpEncoder(
                    quality = quality.qualityValue,
                    loopCount = 1,
                    backgroundColor = Color.Transparent.toArgb()
                )

                extractFramesFromGif(
                    gifUri = uri,
                    imageFrames = ImageFrames.All,
                    onGetFramesCount = {}
                ).collect { [frame, duration] ->
                    encoder.addFrame(
                        bitmap = frame.copy(frame.safeConfig, false),
                        duration = duration
                    )
                }

                onProgress(uri, encoder.encode())
            }
        }
    }

    override suspend fun convertGifToApng(
        gifUris: List<String>,
        onProgress: suspend (String, ByteArray) -> Unit
    ) = withContext(defaultDispatcher) {
        gifUris.forEach { uri ->
            runSuspendCatching {
                val output = ByteArrayOutputStream()
                GifDecoder().use { decoder ->
                    runInterruptible { decoder.read(requireNotNull(uri.bytes)) }
                    require(decoder.frameCount > 0)
                    decoder.advance()
                    val firstFrame = requireNotNull(runInterruptible { decoder.nextFrame })
                    val encoder = ApngEncoder(
                        outputStream = output,
                        width = firstFrame.width,
                        height = firstFrame.height,
                        numberOfFrames = decoder.frameCount
                    ).apply {
                        setEncodeAlpha(true)
                        setOptimiseApng(false)
                        setRepetitionCount(decoder.loopCount.coerceAtLeast(0))
                    }
                    encoder.writeFrame(
                        btm = firstFrame,
                        delay = decoder.nextDelay.coerceAtLeast(MIN_FRAME_DELAY_MILLIS).toFloat()
                    )
                    repeat(decoder.frameCount - 1) {
                        currentCoroutineContext().ensureActive()
                        decoder.advance()
                        encoder.writeFrame(
                            btm = requireNotNull(runInterruptible { decoder.nextFrame }),
                            delay = decoder.nextDelay.coerceAtLeast(MIN_FRAME_DELAY_MILLIS)
                                .toFloat()
                        )
                    }
                    encoder.writeEnd()
                }
                onProgress(uri, output.toByteArray())
            }
        }
    }

    private fun extractFramesFromGif(
        gifUri: String,
        imageFrames: ImageFrames,
        onGetFramesCount: (frames: Int) -> Unit
    ): Flow<Pair<Bitmap, Int>> = flow {
        GifDecoder().use { decoder ->
            runInterruptible { decoder.read(gifUri.bytes) }
            onGetFramesCount(decoder.frameCount)
            val selected = (imageFrames as? ImageFrames.ManualSelection)
                ?.framePositions?.toHashSet()
            for (position in 1..decoder.frameCount) {
                currentCoroutineContext().ensureActive()
                decoder.advance()
                if (selected != null && position !in selected) continue
                val frame = runInterruptible { decoder.nextFrame } ?: continue
                emit(frame to decoder.nextDelay)
            }
        }
    }.catch {
        failureNotifier.send(it)
    }

    private val String.bytes: ByteArray?
        get() = context
            .contentResolver
            .openInputStream(toUri())
            ?.use {
                it.readBytes()
            }

}