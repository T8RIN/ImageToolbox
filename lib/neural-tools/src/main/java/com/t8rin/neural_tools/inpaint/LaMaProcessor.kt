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

package com.t8rin.neural_tools.inpaint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.CancellationSignal
import android.system.Os
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.HF_LITERT_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.NeuralTool
import com.t8rin.neural_tools.withCancellableInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.FloatBuffer
import java.security.MessageDigest
import kotlin.math.roundToInt

object LaMaProcessor : NeuralTool() {

    private const val MODEL_ALIGNMENT = 8
    private const val CONTEXT_PADDING = 256
    private const val PREVIEW_SIZE = 512
    private const val TILE_SIZE = 768
    private const val TILE_PADDING = 128
    private const val OVERVIEW_SIZE = 1024

    private const val MODEL_NAME = "LaMa_dynamic.tflite"
    private const val CHECKSUM = "5e50926514286c8bf762c82e16948241011724d301bb4a89f80ea3282d91d88b"

    val modelDownloadLink: String
        get() = "$HF_ORIGIN$HF_LITERT_PATH".replace("*", "inpaint/lama/$MODEL_NAME")

    private val directory: File
        get() = File(context.filesDir, "ai_models/inpaint").apply(File::mkdirs)

    private val modelFile
        get() = File(directory, MODEL_NAME)

    private var sessionHolder: Interpreter? = null
    private var sessionThreads = 4
    private val session: Interpreter
        get() = sessionHolder ?: Interpreter(
            modelFile,
            Interpreter.Options()
                .setCancellable(true)
                .setNumThreads(sessionThreads)
        ).also { sessionHolder = it }

    private val _isDownloaded = MutableStateFlow(modelFile.exists() && modelFile.length() > 0L)
    val isDownloaded: StateFlow<Boolean> = _isDownloaded

    fun startDownload(): Flow<DownloadProgress> = channelFlow {
        val temporary = File.createTempFile("lama_", ".download", directory)
        try {
            downloader.download(
                url = modelDownloadLink,
                destinationPath = temporary.absolutePath,
                onProgress = { send(it) }
            )
            val digest = MessageDigest.getInstance("SHA-256")
            temporary.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            check(digest.digest().toHexString() == CHECKSUM)
            installModel(temporary)
        } finally {
            temporary.delete()
        }
    }.flowOn(Dispatchers.IO)

    suspend fun importModel(uri: Uri) = withContext(Dispatchers.IO) {
        val temporary = File.createTempFile("lama_import_", ".tflite", directory)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                temporary.outputStream().use(input::copyTo)
            } ?: error("Unable to open model file")
            Interpreter(temporary).use { model ->
                check(model.inputTensorCount == 1 && model.outputTensorCount == 1)
                val image = model.getInputTensor(0)
                val output = model.getOutputTensor(0)
                check(
                    image.dataType() == DataType.FLOAT32 && output.dataType() == DataType.FLOAT32 &&
                            image.shapeSignature().contentEquals(intArrayOf(1, -1, -1, 4)) &&
                            output.shapeSignature().contentEquals(intArrayOf(1, -1, -1, 3))
                ) { "This is not a compatible LaMa model" }
            }
            installModel(temporary)
        } finally {
            temporary.delete()
        }
    }

    @Synchronized
    private fun installModel(temporary: File) {
        sessionHolder?.close()
        sessionHolder = null
        Os.rename(temporary.absolutePath, modelFile.absolutePath)
        _isDownloaded.value = true
    }

    suspend fun runCancellable(
        action: (CancellationSignal) -> Bitmap?
    ): Bitmap? = withCancellableInference(
        onCancellation = { it?.recycle() },
        action = action
    )

    suspend fun deleteModel() = withContext(Dispatchers.IO) {
        synchronized(this@LaMaProcessor) {
            sessionHolder?.close()
            sessionHolder = null
            check(!modelFile.exists() || modelFile.delete()) { "Unable to delete LaMa model" }
            _isDownloaded.update { false }
        }
    }

    @Synchronized
    fun inpaint(
        image: Bitmap,
        mask: Bitmap,
        cancellation: CancellationSignal? = null,
        isPreview: Boolean = false,
        threads: Int = 0,
        limitResolution: Boolean = false
    ): Bitmap? = runCatching {
        if (!modelFile.exists()) {
            _isDownloaded.update { false }
            return null
        }

        val fullMask = if (mask.width != image.width || mask.height != image.height) {
            mask.scale(image.width, image.height, false)
        } else mask

        try {
            val selection =
                maskBounds(fullMask) ?: return image.copy(Bitmap.Config.ARGB_8888, false)
            val threadCount = (threads.takeIf { it > 0 } ?: 4).coerceIn(
                1, Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            )
            if (sessionThreads != threadCount) {
                sessionHolder?.close()
                sessionHolder = null
                sessionThreads = threadCount
            }
            val bounds = selection.bounds
            val region = bounds.expanded(
                maxOf(CONTEXT_PADDING, bounds.width(), bounds.height()), image
            )
            if (!isPreview && !limitResolution && maxOf(
                    region.width(),
                    region.height()
                ) > OVERVIEW_SIZE
            ) {
                return inpaintTiled(image, fullMask, selection, region, cancellation)
            }
            val scale = if (isPreview || limitResolution) {
                val size = if (isPreview) PREVIEW_SIZE else OVERVIEW_SIZE
                minOf(1f, size.toFloat() / maxOf(region.width(), region.height()))
            } else 1f
            val width = (region.width() * scale).roundToInt().coerceAtLeast(1)
            val height = (region.height() * scale).roundToInt().coerceAtLeast(1)
            val predicted =
                inpaintRegion(image, fullMask, region, width, height, true, cancellation)
            val patch = if (width != region.width() || height != region.height()) {
                predicted.scale(region.width(), region.height())
            } else predicted
            try {
                return composite(image, fullMask, patch, region)
            } finally {
                if (patch !== predicted) patch.recycle()
                predicted.recycle()
            }
        } finally {
            if (fullMask !== mask) fullMask.recycle()
        }
    }.onFailure {
        if (cancellation?.isCanceled != true) it.makeLog("LaMaProcessor", Logger.Level.Error)
    }.getOrNull()

    private data class MaskBounds(val bounds: Rect, val pixels: Int)

    private fun maskBounds(
        mask: Bitmap,
        region: Rect = Rect(0, 0, mask.width, mask.height)
    ): MaskBounds? {
        val row = IntArray(region.width())
        val bounds = Rect(region.right, region.bottom, region.left, region.top)
        var pixels = 0
        for (y in region.top until region.bottom) {
            mask.getPixels(row, 0, row.size, region.left, y, row.size, 1)
            row.forEachIndexed { index, color ->
                if (Color.red(color) > 0 && Color.alpha(color) > 0) {
                    val x = region.left + index
                    bounds.left = minOf(bounds.left, x)
                    bounds.top = minOf(bounds.top, y)
                    bounds.right = maxOf(bounds.right, x + 1)
                    bounds.bottom = maxOf(bounds.bottom, y + 1)
                    pixels++
                }
            }
        }
        return bounds.takeUnless(Rect::isEmpty)?.let { MaskBounds(it, pixels) }
    }

    private fun Rect.expanded(padding: Int, image: Bitmap): Rect = Rect(
        (left - padding).coerceAtLeast(0),
        (top - padding).coerceAtLeast(0),
        (right + padding).coerceAtMost(image.width),
        (bottom + padding).coerceAtMost(image.height)
    )

    private fun inpaintRegion(
        image: Bitmap,
        mask: Bitmap,
        region: Rect,
        width: Int,
        height: Int,
        composite: Boolean,
        cancellation: CancellationSignal?
    ): Bitmap {
        val scaled = width != region.width() || height != region.height()
        val inputImage = if (scaled) scaleRegion(image, region, width, height, false) else image
        val inputMask = if (scaled) scaleRegion(mask, region, width, height, true) else mask
        val inputRegion = if (scaled) Rect(0, 0, width, height) else region
        val inputWidth = width.alignedSize()
        val inputHeight = height.alignedSize()
        try {
            cancellation?.throwIfCanceled()
            val input = regionInput(inputImage, inputMask, inputRegion, inputWidth, inputHeight)
            val model = session
            val output = FloatArray(inputWidth * inputHeight * 3)
            try {
                cancellation?.setOnCancelListener { model.setCancelled(true) }
                cancellation?.throwIfCanceled()
                model.resizeInput(0, intArrayOf(1, inputHeight, inputWidth, 4))
                model.run(FloatBuffer.wrap(input), FloatBuffer.wrap(output))
            } finally {
                cancellation?.setOnCancelListener(null)
                if (cancellation?.isCanceled == true) model.setCancelled(false)
            }
            cancellation?.throwIfCanceled()
            val result = createBitmap(width, height)
            val pixels = IntArray(width)
            for (y in 0 until height) {
                for (x in pixels.indices) {
                    val index = y * inputWidth + x
                    val original = composite && input[index * 4 + 3] == 0f
                    val data = if (original) input else output
                    val offset = index * if (original) 4 else 3
                    pixels[x] = Color.rgb(
                        (data[offset] * 255).toInt().coerceIn(0, 255),
                        (data[offset + 1] * 255).toInt().coerceIn(0, 255),
                        (data[offset + 2] * 255).toInt().coerceIn(0, 255)
                    )
                }
                result.setPixels(pixels, 0, width, 0, y, width, 1)
            }
            return result
        } finally {
            if (scaled) {
                inputImage.recycle()
                inputMask.recycle()
            }
        }
    }

    private fun inpaintTiled(
        image: Bitmap,
        mask: Bitmap,
        selection: MaskBounds,
        region: Rect,
        cancellation: CancellationSignal?
    ): Bitmap {
        val scale = minOf(1f, OVERVIEW_SIZE.toFloat() / maxOf(region.width(), region.height()))
        val overview = if (selection.pixels > 256 * 256) {
            val prediction = inpaintRegion(
                image, mask, region,
                (region.width() * scale).roundToInt().coerceAtLeast(1),
                (region.height() * scale).roundToInt().coerceAtLeast(1),
                false, cancellation
            )
            prediction.scale(region.width(), region.height()).also {
                if (it !== prediction) prediction.recycle()
            }
        } else null
        val result = image.copy(Bitmap.Config.ARGB_8888, true)
        try {
            val bounds = selection.bounds
            for (y in bounds.top until bounds.bottom step TILE_SIZE) {
                for (x in bounds.left until bounds.right step TILE_SIZE) {
                    val core = Rect(
                        x,
                        y,
                        minOf(x + TILE_SIZE, bounds.right),
                        minOf(y + TILE_SIZE, bounds.bottom)
                    )
                    val tileMask = maskBounds(mask, core) ?: continue
                    val tile = tileMask.bounds.expanded(
                        if (maxOf(
                                tileMask.bounds.width(),
                                tileMask.bounds.height()
                            ) < 256
                        ) CONTEXT_PADDING else TILE_PADDING,
                        image
                    )
                    val prediction = inpaintRegion(
                        image, mask, tile, tile.width(), tile.height(), false, cancellation
                    )
                    val low = if (overview != null) {
                        val small = prediction.scale(
                            (prediction.width * scale).roundToInt().coerceAtLeast(1),
                            (prediction.height * scale).roundToInt().coerceAtLeast(1)
                        )
                        small.scale(prediction.width, prediction.height).also {
                            if (small !== prediction && small !== it) small.recycle()
                        }
                    } else null
                    try {
                        compositeTile(
                            result,
                            mask,
                            prediction,
                            tileMask.bounds,
                            tile,
                            overview,
                            region,
                            low
                        )
                    } finally {
                        if (low !== prediction) low?.recycle()
                        prediction.recycle()
                    }
                }
            }
            return result
        } catch (throwable: Throwable) {
            result.recycle()
            throw throwable
        } finally {
            overview?.recycle()
        }
    }

    private fun compositeTile(
        result: Bitmap,
        mask: Bitmap,
        prediction: Bitmap,
        core: Rect,
        tile: Rect,
        overview: Bitmap?,
        region: Rect,
        low: Bitmap?
    ) {
        val original = IntArray(core.width())
        val maskRow = IntArray(core.width())
        val patch = IntArray(core.width())
        val guide = IntArray(core.width())
        val lowRow = IntArray(core.width())
        for (y in core.top until core.bottom) {
            result.getPixels(original, 0, original.size, core.left, y, original.size, 1)
            mask.getPixels(maskRow, 0, maskRow.size, core.left, y, maskRow.size, 1)
            prediction.getPixels(
                patch,
                0,
                patch.size,
                core.left - tile.left,
                y - tile.top,
                patch.size,
                1
            )
            overview?.getPixels(
                guide,
                0,
                guide.size,
                core.left - region.left,
                y - region.top,
                guide.size,
                1
            )
            low?.getPixels(
                lowRow,
                0,
                lowRow.size,
                core.left - tile.left,
                y - tile.top,
                lowRow.size,
                1
            )
            for (x in original.indices) {
                if (Color.red(maskRow[x]) > 0 && Color.alpha(maskRow[x]) > 0) {
                    val color = if (overview != null && low != null) {
                        Color.rgb(
                            (Color.red(guide[x]) + Color.red(patch[x]) - Color.red(lowRow[x])).coerceIn(
                                0,
                                255
                            ),
                            (Color.green(guide[x]) + Color.green(patch[x]) - Color.green(lowRow[x])).coerceIn(
                                0,
                                255
                            ),
                            (Color.blue(guide[x]) + Color.blue(patch[x]) - Color.blue(lowRow[x])).coerceIn(
                                0,
                                255
                            )
                        )
                    } else patch[x]
                    original[x] = (color and 0x00FFFFFF) or (original[x] and -0x1000000)
                }
            }
            result.setPixels(original, 0, original.size, core.left, y, original.size, 1)
        }
    }

    private fun scaleRegion(
        source: Bitmap,
        region: Rect,
        width: Int,
        height: Int,
        isMask: Boolean
    ): Bitmap = createBitmap(width, height).apply {
        Canvas(this).drawBitmap(
            source,
            region,
            Rect(0, 0, width, height),
            Paint().apply { isFilterBitmap = !isMask }
        )
    }

    private fun Int.alignedSize(): Int =
        ((this + MODEL_ALIGNMENT - 1) / MODEL_ALIGNMENT * MODEL_ALIGNMENT).coerceAtLeast(32)

    private fun reflect(coordinate: Int, size: Int): Int {
        if (size == 1) return 0
        val position = coordinate % (2 * (size - 1))
        return if (position < size) position else 2 * (size - 1) - position
    }

    private fun composite(source: Bitmap, mask: Bitmap, patch: Bitmap, region: Rect): Bitmap {
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val originalRow = IntArray(region.width())
        val maskRow = IntArray(region.width())
        val patchRow = IntArray(region.width())
        for (y in 0 until region.height()) {
            source.getPixels(
                originalRow,
                0,
                region.width(),
                region.left,
                region.top + y,
                region.width(),
                1
            )
            mask.getPixels(
                maskRow,
                0,
                region.width(),
                region.left,
                region.top + y,
                region.width(),
                1
            )
            patch.getPixels(patchRow, 0, region.width(), 0, y, region.width(), 1)
            for (x in originalRow.indices) {
                if (Color.red(maskRow[x]) > 0 && Color.alpha(maskRow[x]) > 0) {
                    originalRow[x] = (patchRow[x] and 0x00FFFFFF) or (originalRow[x] and -0x1000000)
                }
            }
            result.setPixels(
                originalRow,
                0,
                region.width(),
                region.left,
                region.top + y,
                region.width(),
                1
            )
        }
        return result
    }

    private fun regionInput(
        image: Bitmap,
        mask: Bitmap,
        region: Rect,
        width: Int,
        height: Int
    ): FloatArray {
        val data = FloatArray(width * height * 4)
        val pixels = IntArray(region.width())
        val maskRow = IntArray(region.width())
        var index = 0
        for (y in 0 until height) {
            image.getPixels(
                pixels, 0, pixels.size, region.left,
                region.top + reflect(y, region.height()), pixels.size, 1
            )
            if (y < region.height()) {
                mask.getPixels(maskRow, 0, pixels.size, region.left, region.top + y, pixels.size, 1)
            }
            for (x in 0 until width) {
                val color = pixels[reflect(x, pixels.size)]
                data[index++] = Color.red(color) / 255f
                data[index++] = Color.green(color) / 255f
                data[index++] = Color.blue(color) / 255f
                if (x < maskRow.size && y < region.height()) {
                    val pixel = maskRow[x]
                    if (Color.red(pixel) > 0 && Color.alpha(pixel) > 0) data[index] = 1f
                }
                index++
            }
        }
        return data
    }
}