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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.remote.DownloadManager
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiProgressListener
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralConstants
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import com.t8rin.neural_tools.LiteRtSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject

internal class StyleTransferProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadManager: DownloadManager,
    private val imageGetter: ImageGetter<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : DispatchersHolder by dispatchersHolder {

    private val mutex = Mutex()

    private var predictionSession: LiteRtSession? = null
    private var transformSession: LiteRtSession? = null
    private var sessionModel: StyleTransferModel? = null
    private var cachedStyleData: Pair<String, FloatArray>? = null

    private val modelsDir: File
        get() = File(context.filesDir, NeuralConstants.DIR).apply(File::mkdirs)

    fun isDownloaded(model: NeuralModel): Boolean = StyleTransferModel.from(model)?.files?.all {
        File(modelsDir, it.name).isValidModel(
            expectedSize = it.size,
            expectedChecksum = it.checksum
        )
    } == true

    fun startDownload(model: NeuralModel): Flow<DownloadProgress> = channelFlow {
        val styleModel = checkNotNull(StyleTransferModel.from(model))
        var failure: Throwable? = null
        downloadManager.downloadZip(
            url = model.downloadUrl,
            destinationPath = modelsDir.absolutePath,
            onStart = {},
            onProgress = { trySend(it) },
            onFailure = { failure = it },
            downloadOnlyNewData = false
        )
        failure?.let { throw it }
        if (!isDownloaded(model)) {
            styleModel.files.forEach { File(modelsDir, it.name).delete() }
            error("Style transfer model checksum mismatch")
        }
    }.flowOn(ioDispatcher)

    fun isModelFile(name: String?): Boolean = StyleTransferModel.entries.any { model ->
        model.files.any { it.name == name }
    }

    fun deleteModels(model: NeuralModel) {
        val styleModel = StyleTransferModel.from(model) ?: return
        if (sessionModel == styleModel) close()
        styleModel.files.forEach {
            File(modelsDir, it.name).delete()
            LiteRtSession.clearCache(it.checksum)
        }
    }

    suspend fun process(
        content: Bitmap,
        model: NeuralModel,
        params: NeuralParams,
        listener: AiProgressListener
    ): Bitmap? = withContext(defaultDispatcher) {
        mutex.withLock {
            if (params.strength <= 0f) {
                return@withLock content.copy(Bitmap.Config.ARGB_8888, true)
            }

            val styleUri = params.auxiliaryImage ?: return@withLock null.also {
                listener.onError(context.getString(R.string.style_image_not_selected))
            }
            val styleModel = checkNotNull(StyleTransferModel.from(model))

            ensureSessions(styleModel)
            val prediction = checkNotNull(predictionSession)
            val transformer = checkNotNull(transformSession)

            listener.onProgress(0, 1)
            val amount = (params.strength / 100f).coerceIn(0f, 1f)
            val maxSize = when {
                maxOf(content.width, content.height) <= MAX_CONTENT_SIZE -> DEFAULT_CONTENT_SIZE
                styleModel == StyleTransferModel.Arbitrary -> ARBITRARY_CONTENT_SIZE
                else -> MAX_CONTENT_SIZE
            }
            val preparedContent = content.scaledForInference(maxSize)
            val result = try {
                transform(
                    content = preparedContent,
                    styleUri = styleUri,
                    model = styleModel,
                    prediction = prediction,
                    transformer = transformer,
                    amount = amount,
                    listener = listener
                )
            } finally {
                if (preparedContent !== content) preparedContent.recycle()
            }
            result?.let { workingResult ->
                listener.onProgress(1, 1)
                if (workingResult.width != content.width || workingResult.height != content.height) {
                    workingResult.scale(content.width, content.height).also {
                        workingResult.recycle()
                    }
                } else workingResult
            }
        }
    }

    fun close() {
        predictionSession?.close()
        transformSession?.close()
        predictionSession = null
        transformSession = null
        sessionModel = null
        cachedStyleData = null
    }

    private suspend fun transform(
        content: Bitmap,
        styleUri: String,
        model: StyleTransferModel,
        prediction: LiteRtSession,
        transformer: LiteRtSession,
        amount: Float,
        listener: AiProgressListener
    ): Bitmap? {
        val arbitrary = model == StyleTransferModel.Arbitrary
        val normalize = model == StyleTransferModel.AesFa
        val style = cachedStyleData?.takeIf { it.first == styleUri }?.second ?: run {
            val source = if (arbitrary) {
                imageGetter.getImage(styleUri, STYLE_IMAGE_SIZE)
            } else imageGetter.getImage(styleUri)?.image
            if (source == null) {
                listener.onError(context.getString(R.string.style_image_not_selected))
                return null
            }
            prediction.predict(source, normalize).also { cachedStyleData = styleUri to it }
        }
        currentCoroutineContext().ensureActive()
        val embedding = if (arbitrary && amount < 1f) {
            val original = prediction.predict(content, normalize = false)
            FloatArray(original.size) { index ->
                original[index] + (style[index] - original[index]) * amount
            }
        } else style

        listener.onProgress(0, 1)
        val multiple = when (model) {
            StyleTransferModel.Arbitrary -> 1
            StyleTransferModel.MicroAst -> 4
            StyleTransferModel.AesFa -> 8
        }
        val width = content.width.roundUpTo(multiple)
        val height = content.height.roundUpTo(multiple)
        val result = transformer.run(
            input = content.toInput(width, height, normalize),
            shape = intArrayOf(1, height, width, RGB_CHANNELS),
            control = embedding
        )
        currentCoroutineContext().ensureActive()
        val outputWidth = if (arbitrary) width.roundUpTo(4) else width
        val outputHeight = if (arbitrary) height.roundUpTo(4) else height
        check(result.size == outputWidth * outputHeight * RGB_CHANNELS)
        return result.toBitmap(
            source = content,
            tensorWidth = outputWidth,
            normalize = normalize,
            amount = if (arbitrary) 1f else amount
        )
    }

    private fun ensureSessions(model: StyleTransferModel) {
        if (sessionModel == model) return
        close()
        val [prediction, transformation] = model.files
        predictionSession = LiteRtSession(File(modelsDir, prediction.name), prediction.checksum)
        transformSession =
            LiteRtSession(File(modelsDir, transformation.name), transformation.checksum)
        predictionSession?.prepare()
        transformSession?.prepare()
        sessionModel = model
    }

    private fun LiteRtSession.predict(source: Bitmap, normalize: Boolean): FloatArray {
        val image = if (normalize) {
            source.centerCrop(STYLE_IMAGE_SIZE)
        } else source.scaledForPrediction(STYLE_IMAGE_SIZE)
        return try {
            run(
                input = image.toInput(image.width, image.height, normalize),
                shape = if (normalize) null else intArrayOf(
                    1,
                    image.height,
                    image.width,
                    RGB_CHANNELS
                )
            )
        } finally {
            if (image !== source) image.recycle()
        }
    }

    private fun Bitmap.scaledForPrediction(maxSize: Int): Bitmap {
        val scale = maxSize.toFloat() / maxOf(width, height)
        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)
        return this.scale(targetWidth, targetHeight)
    }

    private fun Bitmap.scaledForInference(maxSize: Int): Bitmap {
        if (maxOf(width, height) <= maxSize) return this
        val scale = maxSize.toFloat() / maxOf(width, height)
        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)
        return this.scale(targetWidth, targetHeight)
    }

    private fun Bitmap.centerCrop(size: Int): Bitmap {
        val cropSize = minOf(width, height)
        val cropped = Bitmap.createBitmap(
            this,
            (width - cropSize) / 2,
            (height - cropSize) / 2,
            cropSize,
            cropSize
        )
        return cropped.scale(size, size).also {
            if (cropped !== this && cropped !== it) cropped.recycle()
        }
    }

    private fun Bitmap.toInput(
        paddedWidth: Int,
        paddedHeight: Int,
        normalize: Boolean
    ): FloatArray {
        val pixels = IntArray(width * height)
        getPixels(pixels, 0, width, 0, 0, width, height)
        val input = FloatArray(paddedWidth * paddedHeight * RGB_CHANNELS)
        var index = 0
        for (y in 0 until paddedHeight) {
            val row = y.coerceAtMost(height - 1) * width
            for (x in 0 until paddedWidth) {
                val pixel = pixels[row + x.coerceAtMost(width - 1)]
                input[index++] = Color.red(pixel) / 255f
                input[index++] = Color.green(pixel) / 255f
                input[index++] = Color.blue(pixel) / 255f
            }
        }
        if (normalize) {
            for (i in input.indices) {
                val channel = i % RGB_CHANNELS
                input[i] = (input[i] - IMAGE_NET_MEAN[channel]) / IMAGE_NET_STD[channel]
            }
        }
        return input
    }

    private fun FloatArray.toBitmap(
        source: Bitmap,
        tensorWidth: Int,
        normalize: Boolean,
        amount: Float
    ): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        if (amount < 1f) source.getPixels(pixels, 0, width, 0, 0, width, height)
        for (index in pixels.indices) {
            val offset = (index / width * tensorWidth + index % width) * RGB_CHANNELS
            val color = pixels[index]
            fun mix(channel: Int, original: Int): Int {
                val value = get(offset + channel)
                val output = if (normalize) {
                    value * IMAGE_NET_STD[channel] + IMAGE_NET_MEAN[channel]
                } else value
                val input = original / 255f
                return ((input + (output - input) * amount).coerceIn(0f, 1f) * 255).toInt()
            }
            pixels[index] = Color.rgb(
                mix(0, Color.red(color)),
                mix(1, Color.green(color)),
                mix(2, Color.blue(color))
            )
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun Int.roundUpTo(multiple: Int): Int = (this + multiple - 1) / multiple * multiple

    private fun File.isValidModel(expectedSize: Long, expectedChecksum: String): Boolean {
        if (!isFile || length() != expectedSize) return false
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) } == expectedChecksum
    }

    private enum class StyleTransferModel(
        val archiveName: String,
        val files: List<StyleModelFile>
    ) {
        Arbitrary(
            archiveName = "arbitrary_style_transfer_litert.zip",
            files = listOf(
                StyleModelFile(
                    name = "style_mobilenet.tflite",
                    size = 9_412_560L,
                    checksum = "5a3c65658bab62247663315accb522ebe9cd2f83749c4f34d6c5b90efb6dee5a"
                ),
                StyleModelFile(
                    name = "transformer_separable.tflite",
                    size = 2_317_720L,
                    checksum = "f1759c524cf57c00391ec501ea3b3c92dfb768caa43dd217fba828436b61b943"
                )
            )
        ),
        MicroAst(
            archiveName = "microast_style_transfer_litert.zip",
            files = listOf(
                StyleModelFile(
                    name = "microast_style.tflite",
                    size = 651_008L,
                    checksum = "b82311ef8b018f7cfa76304e1f4623e631dc17026d46847f113c47d6f73ecda7"
                ),
                StyleModelFile(
                    name = "microast_transform.tflite",
                    size = 1_263_252L,
                    checksum = "4b80e374a43e808a472ca944acc927efb71effcce074c9961097300a8fdb49b7"
                )
            )
        ),
        AesFa(
            archiveName = "aesfa_style_transfer_litert.zip",
            files = listOf(
                StyleModelFile(
                    name = "aesfa_style.tflite",
                    size = 3_321_688L,
                    checksum = "fd6fa210a4801a79e9a40b91618411e77f79abb5834ff01ba4370c5e6a80b392"
                ),
                StyleModelFile(
                    name = "aesfa_transform.tflite",
                    size = 9_716_976L,
                    checksum = "846a28d9dc3013b2ae5f276f4af79f5898de00015201348de0ea08f5653e481a"
                )
            )
        );

        companion object {
            fun from(model: NeuralModel): StyleTransferModel? = entries.find {
                it.archiveName == model.name
            }
        }
    }

    private data class StyleModelFile(
        val name: String,
        val size: Long,
        val checksum: String
    )

    private companion object {
        const val MAX_CONTENT_SIZE = 2048
        const val ARBITRARY_CONTENT_SIZE = 1024
        const val DEFAULT_CONTENT_SIZE = 500
        const val STYLE_IMAGE_SIZE = 256
        const val RGB_CHANNELS = 3
        val IMAGE_NET_MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
        val IMAGE_NET_STD = floatArrayOf(0.229f, 0.224f, 0.225f)
    }
}
