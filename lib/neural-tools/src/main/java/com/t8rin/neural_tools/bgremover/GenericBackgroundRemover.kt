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

@file:Suppress("UNCHECKED_CAST", "PropertyName")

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
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import java.io.File
import java.io.NotActiveException
import kotlin.math.roundToInt

abstract class GenericBackgroundRemover(
    private val path: String,
    open val trainedSize: Int?,
    private val liteRtChecksum: String? = null
) : NeuralTool() {

    private var liteRt: LiteRtSession? = null

    val directory: File
        get() = File(context.filesDir, "ai_models").apply(File::mkdirs)

    val modelFile
        get() = File(
            directory,
            path.substringAfterLast('/')
        )

    protected open val _isDownloaded =
        MutableStateFlow(modelFile.exists() && modelFile.length() > 0)
    val isDownloaded: StateFlow<Boolean> = _isDownloaded

    open fun checkModel(): Boolean {
        if (!modelFile.exists() || modelFile.length() <= 0) {
            _isDownloaded.update { false }
            modelFile.delete()
            close()
            return false
        }

        _isDownloaded.update { true }
        return true
    }

    open fun removeBackground(
        image: Bitmap,
        trainedSize: Int? = this.trainedSize,
        cancellation: CancellationSignal? = null
    ): Bitmap {
        if (!modelFile.exists() || modelFile.length() <= 0) {
            _isDownloaded.update { false }
            modelFile.delete()
            close()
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
        check(output.size == dstWidth * dstHeight)

        val mask = IntArray(output.size) { index ->
            val alpha = (output[index] * 255f).roundToInt().coerceIn(0, 255)
            Color.argb(alpha, 255, 255, 255)
        }
        val maskPixels = if (dstWidth == image.width && dstHeight == image.height) {
            mask
        } else {
            val bitmap = Bitmap.createBitmap(mask, dstWidth, dstHeight, Bitmap.Config.ARGB_8888)
            val resized = try {
                Aire.scale(
                    bitmap = bitmap,
                    dstWidth = image.width,
                    dstHeight = image.height,
                    scaleMode = ResizeFunction.Bilinear,
                    colorSpace = ScaleColorSpace.SRGB
                )
            } finally {
                bitmap.recycle()
            }
            try {
                IntArray(image.width * image.height).also {
                    resized.getPixels(it, 0, image.width, 0, 0, image.width, image.height)
                }
            } finally {
                resized.recycle()
            }
        }

        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)

        for (idx in pixels.indices) {
            val alpha = Color.alpha(maskPixels[idx])
            val src = pixels[idx]
            pixels[idx] =
                Color.argb(alpha, Color.red(src), Color.green(src), Color.blue(src))
        }

        val result = createBitmap(image.width, image.height)
        result.setPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        result.setHasAlpha(true)

        return result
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
        val model = liteRt ?: LiteRtSession(modelFile, checkNotNull(liteRtChecksum)).also {
            liteRt = it
        }
        return model.run(image.toRgbInput())
    }
}