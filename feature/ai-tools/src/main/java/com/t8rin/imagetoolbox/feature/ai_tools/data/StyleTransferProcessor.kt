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
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.StyleModelFile
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.StyleTransferModel
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.roundedUpTo
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiProgressListener
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralConstants
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import com.t8rin.neural_tools.LiteRtSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

internal class StyleTransferProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val imageGetter: ImageGetter<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : DispatchersHolder by dispatchersHolder {

    private val mutex = Mutex()

    private var sessions: Sessions? = null

    private val modelsDir: File
        get() = File(context.filesDir, NeuralConstants.DIR).apply(File::mkdirs)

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
            val styleModel = StyleTransferModel.from(model)

            val active = sessions?.takeIf { it.model == styleModel } ?: run {
                close()
                Sessions(styleModel).also { sessions = it }
            }

            listener.onProgress(0, 1)
            val amount = (params.strength / 100f).coerceIn(0f, 1f)
            val maxSize = when {
                maxOf(content.width, content.height) <= MAX_CONTENT_SIZE -> DEFAULT_CONTENT_SIZE
                styleModel == StyleTransferModel.Arbitrary -> ARBITRARY_CONTENT_SIZE
                else -> MAX_CONTENT_SIZE
            }
            val preparedContent = content.scaledForInference(maxSize)
            val result = try {
                active.transform(
                    content = preparedContent,
                    styleUri = styleUri,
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
        sessions?.prediction?.close()
        sessions?.transformer?.close()
        sessions = null
    }

    private inner class Sessions(val model: StyleTransferModel) {
        val prediction = model.files.first().openSession()
        val transformer = model.files.last().openSession()
        var cachedStyle: Pair<String, FloatArray>? = null

        private fun StyleModelFile.openSession() = LiteRtSession(
            File(modelsDir, name),
            checksum
        ).apply { prepare() }
    }

    private suspend fun Sessions.transform(
        content: Bitmap,
        styleUri: String,
        amount: Float,
        listener: AiProgressListener
    ): Bitmap? {
        val arbitrary = model == StyleTransferModel.Arbitrary
        val normalize = model == StyleTransferModel.AesFa
        val style = cachedStyle?.takeIf { it.first == styleUri }?.second ?: run {
            val source = if (arbitrary) {
                imageGetter.getImage(styleUri, STYLE_IMAGE_SIZE)
            } else imageGetter.getImage(styleUri)?.image
            if (source == null) {
                listener.onError(context.getString(R.string.style_image_not_selected))
                return null
            }
            prediction.predict(source, normalize).also { cachedStyle = styleUri to it }
        }
        currentCoroutineContext().ensureActive()
        val embedding = if (arbitrary && amount < 1f) {
            val original = prediction.predict(content, normalize = false)
            FloatArray(original.size) { index ->
                original[index] + (style[index] - original[index]) * amount
            }
        } else style

        val width = content.width.roundedUpTo(model.multiple)
        val height = content.height.roundedUpTo(model.multiple)
        val result = transformer.run(
            input = content.toInput(width, height, normalize),
            shape = intArrayOf(1, height, width, RGB_CHANNELS),
            control = embedding
        )
        currentCoroutineContext().ensureActive()
        val outputWidth = if (arbitrary) width.roundedUpTo(4) else width
        val outputHeight = if (arbitrary) height.roundedUpTo(4) else height
        check(result.size == outputWidth * outputHeight * RGB_CHANNELS)
        return result.toBitmap(
            source = content,
            tensorWidth = outputWidth,
            normalize = normalize,
            amount = if (arbitrary) 1f else amount
        )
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
