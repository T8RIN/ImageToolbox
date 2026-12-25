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

package com.t8rin.neural_tools.bgremover

import android.graphics.Bitmap
import android.graphics.Color
import android.os.CancellationSignal
import androidx.core.graphics.createBitmap
import com.awxkee.aire.Aire
import com.awxkee.aire.ResizeFunction
import com.awxkee.aire.ScaleColorSpace
import com.t8rin.imagetoolbox.core.domain.HF_LITERT_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.NeuralTool
import com.t8rin.neural_tools.toRgbInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import java.io.File
import java.io.NotActiveException
import kotlin.math.roundToInt

abstract class GenericBackgroundRemover(
    private val path: String,
    open val trainedSize: Int?,
    private val liteRtChecksum: String
) : NeuralTool() {

    private var liteRt: LiteRtSession? = null

    val directory: File
        get() = File(context.filesDir, "ai_models").apply(File::mkdirs)

    val modelFile
        get() = File(
            directory,
            path.substringAfterLast('/')
        )

    protected val downloadState = MutableStateFlow(modelFile.length() > 0)
    val isDownloaded: StateFlow<Boolean> = downloadState.asStateFlow()

    open fun checkModel(): Boolean {
        if (modelFile.length() <= 0) {
            downloadState.update { false }
            modelFile.delete()
            close()
            return false
        }

        downloadState.update { true }
        return true
    }

    open fun removeBackground(
        image: Bitmap,
        trainedSize: Int? = this.trainedSize,
        cancellation: CancellationSignal? = null
    ): Bitmap {
        if (!checkModel()) {
            throw NotActiveException("Model ${modelFile.name} is not downloaded")
        }

        val dstWidth = trainedSize ?: image.width
        val dstHeight = trainedSize ?: image.height

        val scaled = if (trainedSize == null) {
            image
        } else {
            Aire.scale(
                bitmap = image,
                dstWidth = dstWidth,
                dstHeight = dstHeight,
                scaleMode = ResizeFunction.Bilinear,
                colorSpace = ScaleColorSpace.SRGB
            )
        }

        val output = try {
            cancellation?.throwIfCanceled()
            runLiteRt(scaled)
        } finally {
            if (scaled !== image) scaled.recycle()
        }
        cancellation?.throwIfCanceled()

        val mask = createBitmap(dstWidth, dstHeight)
        val row = IntArray(dstWidth)
        for (y in 0 until dstHeight) {
            for (x in row.indices) {
                val alpha = (output[y * dstWidth + x] * 255f).roundToInt().coerceIn(0, 255)
                row[x] = Color.argb(alpha, 255, 255, 255)
            }
            mask.setPixels(row, 0, dstWidth, 0, y, dstWidth, 1)
        }

        val result = if (dstWidth == image.width && dstHeight == image.height) {
            mask
        } else {
            try {
                Aire.scale(
                    bitmap = mask,
                    dstWidth = image.width,
                    dstHeight = image.height,
                    scaleMode = ResizeFunction.Bilinear,
                    colorSpace = ScaleColorSpace.SRGB
                )
            } finally {
                mask.recycle()
            }
        }

        try {
            val colorsRow = IntArray(image.width)
            val alphaRow = IntArray(image.width)
            for (y in 0 until image.height) {
                cancellation?.throwIfCanceled()
                image.getPixels(colorsRow, 0, image.width, 0, y, image.width, 1)
                result.getPixels(alphaRow, 0, image.width, 0, y, image.width, 1)
                for (x in colorsRow.indices) {
                    val alpha = Color.alpha(alphaRow[x])
                    colorsRow[x] = (alpha shl 24) or (colorsRow[x] and 0x00ffffff)
                }
                result.setPixels(colorsRow, 0, image.width, 0, y, image.width, 1)
            }
            return result
        } catch (error: Throwable) {
            result.recycle()
            throw error
        }
    }

    open fun startDownload(forced: Boolean = false): Flow<DownloadProgress> = channelFlow {
        if (!forced && checkModel()) {
            send(DownloadProgress(currentPercent = 1f, currentTotalSize = 0L))
            return@channelFlow
        }

        downloader.download(
            url = "$HF_ORIGIN$HF_LITERT_PATH".replace("*", path),
            destinationPath = modelFile.absolutePath,
            onProgress = { send(it) }
        )
        check(checkModel())
    }.flowOn(Dispatchers.IO)

    fun close() {
        liteRt?.close()
        liteRt = null
    }

    protected fun runLiteRt(image: Bitmap): FloatArray {
        val model = liteRt ?: LiteRtSession(modelFile, liteRtChecksum).also {
            liteRt = it
        }
        return model.run(image.toRgbInput())
    }
}