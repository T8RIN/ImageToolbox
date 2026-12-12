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

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import androidx.core.graphics.scale
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.NeuralTool
import com.t8rin.neural_tools.imageTensor
import com.t8rin.neural_tools.openImageSession
import com.t8rin.neural_tools.runWithOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.io.File
import kotlin.math.roundToInt

object ScratchRemovalProcessor : NeuralTool() {

    const val SCRATCH_MODEL_NAME = "scratch_detection_fp16w.onnx"

    val modelFile: File
        get() = File(context.filesDir, "ai_models/$SCRATCH_MODEL_NAME")

    private var sessionHolder: OrtSession? = null
    private val detectorDownloaded = MutableStateFlow(modelFile.length() > 0L)

    val isDownloaded: StateFlow<Boolean> = combine(
        detectorDownloaded,
        LaMaProcessor.isDownloaded
    ) { detector, lama -> detector && lama }.stateIn(
        scope = CoroutineScope(Dispatchers.Default),
        started = SharingStarted.Eagerly,
        initialValue = detectorDownloaded.value && LaMaProcessor.isDownloaded.value
    )

    fun checkModel(): Boolean {
        detectorDownloaded.value = modelFile.length() > 0L
        return detectorDownloaded.value && LaMaProcessor.isDownloaded.value
    }

    fun startDownload(): Flow<DownloadProgress> = channelFlow {
        if (modelFile.length() == 0L) {
            modelFile.parentFile?.mkdirs()
            downloader.download(
                url = baseUrl.replace("*", "scratch-detection/$SCRATCH_MODEL_NAME"),
                destinationPath = modelFile.absolutePath,
                onProgress = { send(it) }
            )
        }
        checkModel()
        check(detectorDownloaded.value)
    }.withLaMa()

    @Synchronized
    fun removeScratches(
        image: Bitmap,
        onMaskFound: () -> Unit = {},
        runOptions: OrtSession.RunOptions? = null
    ): Bitmap? = runCatching {
        if (!checkModel()) return null
        val session = sessionHolder ?: openImageSession(modelFile).also { sessionHolder = it }
        val mask = findScratchMask(image, session, runOptions)
        try {
            onMaskFound()
            if (mask == null) image.copy(Bitmap.Config.ARGB_8888, false)
            else LaMaProcessor.inpaint(image, mask, runOptions)
        } finally {
            mask?.recycle()
        }
    }.onFailure { Log.e("ScratchRemovalProcessor", "removeScratches failure", it) }.getOrNull()

    private fun findScratchMask(
        source: Bitmap,
        session: OrtSession,
        runOptions: OrtSession.RunOptions?
    ): Bitmap? {
        val scale = minOf(1f, 1024f / maxOf(source.width, source.height))
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val inputWidth = ((width + 15) / 16 * 16).coerceAtLeast(32)
        val inputHeight = ((height + 15) / 16 * 16).coerceAtLeast(32)
        val resized = source.scale(width, height)
        val pixels = IntArray(width * height)
        try {
            resized.getPixels(pixels, 0, width, 0, 0, width, height)
        } finally {
            if (resized !== source) resized.recycle()
        }

        val input = FloatArray(inputWidth * inputHeight)
        for (y in 0 until inputHeight) {
            for (x in 0 until inputWidth) {
                val color = pixels[y.coerceAtMost(height - 1) * width + x.coerceAtMost(width - 1)]
                val gray = Color.red(color) * 0.299f + Color.green(color) * 0.587f +
                        Color.blue(color) * 0.114f
                input[y * inputWidth + x] = gray / 127.5f - 1f
            }
        }

        val hasScratch = imageTensor(input, 1, 1, inputHeight, inputWidth).use { tensor ->
            session.runWithOptions(mapOf("input" to tensor), runOptions).use { output ->
                val probabilities = (output[0] as OnnxTensor).floatBuffer
                var found = false
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val scratch = probabilities[y * inputWidth + x] >= 0.4f
                        pixels[y * width + x] = if (scratch) Color.WHITE else Color.BLACK
                        found = found || scratch
                    }
                }
                found
            }
        }
        return if (hasScratch) {
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        } else null
    }

    @Synchronized
    fun deleteDownloadedModels() {
        close()
        modelFile.delete()
        checkModel()
    }

    @Synchronized
    fun close() {
        sessionHolder?.close()
        sessionHolder = null
    }
}