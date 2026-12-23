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
import android.graphics.Color
import android.os.CancellationSignal
import com.awxkee.aire.Aire
import com.awxkee.aire.ResizeFunction
import com.awxkee.aire.ScaleColorSpace
import com.t8rin.imagetoolbox.core.domain.HF_LITERT_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.NeuralTool
import com.t8rin.neural_tools.toRgbInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.io.File

object WatermarkRemoverProcessor : NeuralTool() {

    const val WATERMARK_MODEL_NAME = "watermark_mit_b5_sigmoid.tflite"

    private const val CHECKSUM = "c3c18397c0748b8dd9db26237b45319ca79d3762be12ba6c8cd959c031748b51"

    private const val TRAINED_SIZE = 512

    private const val THRESHOLD = 0.18f

    val modelFile: File
        get() = File(context.filesDir, "ai_models/$WATERMARK_MODEL_NAME")

    private var sessionHolder: LiteRtSession? = null

    private val _isDownloaded = MutableStateFlow(modelFile.length() > 0L)

    val isDownloaded: StateFlow<Boolean> = combine(
        _isDownloaded,
        LaMaProcessor.isDownloaded
    ) { watermarkDownloaded, lamaDownloaded ->
        watermarkDownloaded && lamaDownloaded
    }.stateIn(
        scope = CoroutineScope(Dispatchers.Default),
        started = SharingStarted.Eagerly,
        initialValue = _isDownloaded.value && LaMaProcessor.isDownloaded.value
    )

    fun checkModel() {
        _isDownloaded.value = modelFile.length() > 0L
    }

    fun startDownload(): Flow<DownloadProgress> = channelFlow {
        if (modelFile.length() == 0L) {
            modelFile.parentFile?.mkdirs()
            downloader.download(
                url = "$HF_ORIGIN$HF_LITERT_PATH".replace("*", WATERMARK_MODEL_NAME),
                destinationPath = modelFile.absolutePath,
                onProgress = { send(it) }
            )
        }
        checkModel()
        check(_isDownloaded.value)
    }.withLaMa()

    fun removeWatermark(
        image: Bitmap,
        onMaskFound: () -> Unit = {},
        cancellation: CancellationSignal? = null
    ): Bitmap? {
        val mask = findWatermarkMask(image) ?: return null
        return try {
            onMaskFound()
            LaMaProcessor.inpaint(image, mask, cancellation)
        } finally {
            mask.recycle()
        }
    }

    @Synchronized
    fun findWatermarkMask(image: Bitmap): Bitmap? = runCatching {
        if (!modelFile.exists()) {
            _isDownloaded.update { false }
            return null
        }

        val inputImage = if (image.width != TRAINED_SIZE || image.height != TRAINED_SIZE) {
            Aire.scale(
                bitmap = image,
                dstWidth = TRAINED_SIZE,
                dstHeight = TRAINED_SIZE,
                scaleMode = ResizeFunction.Lanczos3,
                colorSpace = ScaleColorSpace.LAB
            )
        } else {
            image
        }

        val input = try {
            inputImage.toRgbInput()
        } finally {
            if (inputImage !== image) inputImage.recycle()
        }
        for (index in input.indices step 3) {
            input[index] = (input[index] - 0.485f) / 0.229f
            input[index + 1] = (input[index + 1] - 0.456f) / 0.224f
            input[index + 2] = (input[index + 2] - 0.406f) / 0.225f
        }

        val session =
            sessionHolder ?: LiteRtSession(modelFile, CHECKSUM).also { sessionHolder = it }
        val probabilities = session.run(input)
        val pixels = IntArray(TRAINED_SIZE * TRAINED_SIZE) { index ->
            if (probabilities[index] >= THRESHOLD) Color.WHITE else Color.BLACK
        }
        val mask = Bitmap.createBitmap(pixels, TRAINED_SIZE, TRAINED_SIZE, Bitmap.Config.ARGB_8888)
        if (image.width == TRAINED_SIZE && image.height == TRAINED_SIZE) return mask
        try {
            Aire.scale(
                bitmap = mask,
                dstWidth = image.width,
                dstHeight = image.height,
                scaleMode = ResizeFunction.Nearest,
                colorSpace = ScaleColorSpace.SRGB
            )
        } finally {
            mask.recycle()
        }
    }.onFailure { it.makeLog("WatermarkRemoverProcessor", Logger.Level.Error) }.getOrNull()

    fun deleteDownloadedModels() {
        modelFile.delete()
        LiteRtSession.clearCache(CHECKSUM)
        close()
        _isDownloaded.update { false }
    }

    @Synchronized
    fun close() {
        sessionHolder?.close()
        sessionHolder = null
    }
}

internal fun Flow<DownloadProgress>.withLaMa(): Flow<DownloadProgress> = channelFlow {
    this@withLaMa.collect { progress ->
        send(
            progress.copy(
                currentPercent = progress.currentPercent * if (LaMaProcessor.isDownloaded.value) 1f else 0.5f
            )
        )
    }

    if (!LaMaProcessor.isDownloaded.value) {
        LaMaProcessor.startDownload().collect { progress ->
            send(
                progress.copy(
                    currentPercent = 0.5f + progress.currentPercent * 0.5f
                )
            )
        }
    }

    send(
        DownloadProgress(
            currentPercent = 1f,
            currentTotalSize = 0L
        )
    )
}.flowOn(Dispatchers.IO)
