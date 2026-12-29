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

package com.t8rin.imagetoolbox.feature.ai_tools.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Build
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.track
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.ImageTensor
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.ModelInfo
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TensorSize
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.Tile
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TileArea
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.TileGrid
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.AiExtensions.LOG_TAG
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.AiExtensions.OPAQUE
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.clamp255
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.mixColors
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.readTile
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.smoothStep
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.toModelInput
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiProgressListener
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.LiteRtSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

internal class AiProcessor @Inject constructor(
    private val service: KeepAliveService,
    dispatchersHolder: DispatchersHolder
) : DispatchersHolder by dispatchersHolder {

    suspend fun processImage(
        session: LiteRtSession,
        inputBitmap: Bitmap,
        model: NeuralModel,
        params: NeuralParams,
        listener: AiProgressListener,
        tensors: Pair<ImageTensor, ImageTensor>? = null
    ): Bitmap? = withContext(defaultDispatcher) {
        LiteRtSession.deferGpuVerificationUntil(coroutineContext.job)
        service.track {
            val info = ModelInfo(
                model = model,
                params = params,
                tensors = tensors
            )
            val started = System.nanoTime()
            renderBitmap(inputBitmap, session, info, params.parallelWorkers, listener).also {
                val elapsed = (System.nanoTime() - started) / 1_000_000
                "Processed ${model.name} ${inputBitmap.width}×${inputBitmap.height} in $elapsed ms".makeLog(
                    LOG_TAG
                )
            }
        }
    }

    private suspend fun renderBitmap(
        source: Bitmap,
        session: LiteRtSession,
        info: ModelInfo,
        parallelWorkers: Int,
        listener: AiProgressListener
    ): Bitmap {
        val ratio = info.maxImageSide?.let {
            minOf(1f, it.toFloat() / maxOf(source.width, source.height))
        } ?: 1f
        val workingCopy = when {
            ratio < 1f -> source.scale(
                (source.width * ratio).roundToInt().coerceAtLeast(1),
                (source.height * ratio).roundToInt().coerceAtLeast(1)
            )

            Build.VERSION.SDK_INT >= 26 && source.config == Bitmap.Config.HARDWARE ->
                source.copy(Bitmap.Config.ARGB_8888, false)

            else -> source
        }

        val result = try {
            processTiles(
                source = workingCopy,
                session = session,
                info = info,
                parallelWorkers = parallelWorkers,
                preserveAlpha = ratio == 1f && workingCopy.hasAlpha(),
                listener = listener
            )
        } finally {
            if (workingCopy !== source) workingCopy.recycle()
        }
        if (ratio == 1f) return result

        return try {
            val bounds = Rect(0, 0, source.width, source.height)
            createBitmap(source.width, source.height).applyCanvas {
                val paint = Paint(Paint.FILTER_BITMAP_FLAG)
                drawBitmap(result, null, bounds, paint)
                if (source.hasAlpha()) {
                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                    drawBitmap(source, null, bounds, paint)
                }
            }
        } finally {
            result.recycle()
        }
    }

    private suspend fun processTiles(
        source: Bitmap,
        session: LiteRtSession,
        info: ModelInfo,
        parallelWorkers: Int,
        preserveAlpha: Boolean,
        listener: AiProgressListener
    ): Bitmap {
        val grid = TileGrid.from(
            imageWidth = source.width,
            imageHeight = source.height,
            tileLimit = info.tileLimit,
            overlap = info.overlap
        )
        val tiles = grid.tiles(balance = info.balanceTiles)
        val scale = info.scaleFactor
        val workers = resolveParallelWorkers(parallelWorkers)
        val largest = tiles.first().area
        val tensor = info.tensorSizeFor(largest)
        val pixels = IntArray(tensor.pixelCount)
        if (scale > 1 && info.balanceTiles && session.needsGpuVerification) {
            session.verifyGpu(
                source = source,
                info = info,
                area = largest,
                pixels = pixels
            )
        }

        val nextPixels = if (preserveAlpha && tiles.size > 1) IntArray(pixels.size) else pixels
        val input = FloatArray(tensor.pixelCount * info.inputChannels)
        val output = IntArray(largest.width * largest.height * scale * scale)
        val result = createBitmap(source.width * scale, source.height * scale)
        return try {
            if (tiles.size > 1) {
                "Grid ${grid.columns}x${grid.rows}, overlap=${info.overlap}, workers=$workers".makeLog(
                    LOG_TAG
                )
                listener.onProgress(0, tiles.size)
            }

            coroutineScope {
                var writing: Job? = null
                for (tile in tiles) {
                    ensureActive()
                    val area = tile.area
                    val size = if (info.balanceTiles) tensor else info.tensorSizeFor(area)
                    val buffer = if (tile.index % 2 == 0) pixels else nextPixels
                    source.readTile(area, size, buffer, info.reflectEdges)
                    val data = if (input.size == size.pixelCount * info.inputChannels) {
                        input
                    } else FloatArray(size.pixelCount * info.inputChannels)
                    buffer.toModelInput(size, info.inputChannels, info.interleavedInput, data)
                    val values = session.run(
                        input = data,
                        shape = info.inputShape(size),
                        control = info.control,
                        inputName = info.inputName,
                        firstTile = tile.index == 0,
                        lastTile = tile.index == tiles.lastIndex
                    )
                    writing?.join()

                    suspend fun write() {
                        result.writeTile(
                            tile = tile,
                            info = info,
                            size = size,
                            alpha = buffer.takeIf { preserveAlpha },
                            values = values,
                            output = output,
                            workers = workers
                        )

                        if (tiles.size > 1) {
                            val done = tile.index + 1
                            listener.onProgress(done, tiles.size)
                            service.updateProgress(done = done, total = tiles.size)
                        }
                    }

                    if (session.isUsingGpu && tile.index < tiles.lastIndex) {
                        writing = launch { write() }
                    } else write()
                }
            }
            result
        } catch (error: Throwable) {
            result.recycle()
            throw error
        }
    }

    private suspend fun LiteRtSession.verifyGpu(
        source: Bitmap,
        info: ModelInfo,
        area: TileArea,
        pixels: IntArray
    ) {
        val side = info.verificationSide
        if (side >= area.width || side >= area.height) return

        val size = TensorSize(side, side)
        source.getPixels(
            pixels, 0, side,
            (source.width - side) / 2, (source.height - side) / 2,
            side, side
        )
        run(
            input = pixels.toModelInput(size, info.inputChannels, info.interleavedInput),
            shape = info.inputShape(size),
            control = info.control,
            verificationTile = true
        )
        currentCoroutineContext().ensureActive()
    }

    private suspend fun Bitmap.writeTile(
        tile: Tile,
        info: ModelInfo,
        size: TensorSize,
        alpha: IntArray?,
        values: FloatArray,
        output: IntArray,
        workers: Int
    ) {
        val scale = info.scaleFactor
        val tensor = size.scaledBy(scale)
        val plane = tensor.pixelCount
        val channels = info.outputChannels
        check(values.size == plane * channels)

        val targetX = tile.area.x * scale
        val targetY = tile.area.y * scale
        val width = tile.area.width * scale
        val height = tile.area.height * scale
        val overlap = info.overlap * scale
        val top = if (tile.position.row > 0) minOf(overlap, height) else 0
        val left = if (tile.position.column > 0) minOf(overlap, width) else 0
        if (top > 0) getPixels(output, 0, width, targetX, targetY, width, top)
        if (left > 0 && height > top) {
            getPixels(output, top * width, width, targetX, targetY + top, left, height - top)
        }

        val step = if (info.interleavedOutput) channels else 1
        val stride = if (info.interleavedOutput) 1 else plane
        if (scale == 1 && step == 3 && top == 0 && left == 0 && width * height <= 256 * 256) {
            val context = currentCoroutineContext()
            for (y in 0 until height) {
                context.ensureActive()
                val row = y * size.width
                var offset = row * 3
                for (x in 0 until width) {
                    val a = alpha?.get(row + x)?.ushr(24) ?: OPAQUE
                    output[y * width + x] = Color.argb(
                        a,
                        clamp255(values[offset++] * OPAQUE),
                        clamp255(values[offset++] * OPAQUE),
                        clamp255(values[offset++] * OPAQUE)
                    )
                }
            }
            setPixels(output, 0, width, targetX, targetY, width, height)
            return
        }

        val rows = (height + workers - 1) / workers
        coroutineScope {
            for (start in 0 until height step rows) {
                launch {
                    val end = minOf(start + rows, height)
                    for (y in start until end) {
                        ensureActive()
                        val alphaRow = y / scale * size.width
                        val row = y * width
                        val topWeight = if (y < top) smoothStep(y, overlap) else 1f
                        var offset = y * tensor.width * step
                        for (x in 0 until width) {
                            val a =
                                if (alpha == null) OPAQUE else alpha[alphaRow + x / scale] ushr 24
                            val red = clamp255(values[offset] * OPAQUE)
                            val color = if (channels == 1) {
                                Color.argb(a, red, red, red)
                            } else {
                                Color.argb(
                                    a,
                                    red,
                                    clamp255(values[offset + stride] * OPAQUE),
                                    clamp255(values[offset + 2 * stride] * OPAQUE)
                                )
                            }
                            val index = row + x
                            output[index] = if (x < left || y < top) {
                                val weight = if (x < left) minOf(
                                    topWeight,
                                    smoothStep(x, overlap)
                                ) else topWeight
                                mixColors(output[index], color, weight)
                            } else color
                            offset += step
                        }
                    }
                }
            }
        }
        setPixels(output, 0, width, targetX, targetY, width, height)
    }

    private fun resolveParallelWorkers(requestedWorkers: Int): Int {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        return when {
            requestedWorkers > 0 -> minOf(cores, requestedWorkers)
            cores >= 8 -> 4
            cores >= 6 -> 2
            else -> 1
        }
    }
}