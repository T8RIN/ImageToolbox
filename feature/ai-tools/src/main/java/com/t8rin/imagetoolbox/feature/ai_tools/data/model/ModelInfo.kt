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

package com.t8rin.imagetoolbox.feature.ai_tools.data.model

import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.AiExtensions.MODEL_ALIGNMENT
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.roundedUpTo
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.logger.makeLog

internal class ModelInfo(
    strength: Float,
    overlap: Int,
    chunkSize: Int,
    disableChunking: Boolean,
    model: NeuralModel,
    tensors: Pair<ImageTensor, ImageTensor>? = null
) {
    private val input = tensors?.first
    private val output = tensors?.second
    val inputName = input?.name ?: "input"
    val interleavedInput = input?.interleaved ?: true
    private val isGrayscale = model.name.startsWith("scunet_gray") ||
            model.name.startsWith("fbcnn_gray") || model.name.startsWith("fbcnn_grey")
    val control = if (input == null && model.name.startsWith("fbcnn_")) {
        floatArrayOf(strength / 100f)
    } else null
    val inputChannels = input?.channels ?: when {
        isGrayscale || model.name.startsWith("1x-SpongeColor") || model.name.startsWith("ddcolor_") -> 1
        else -> 3
    }
    val interleavedOutput = output?.interleaved ?: !model.channelsFirstOutput
    val maxImageSide = 1024.takeIf { model.isInformativeDrawing }
    val outputChannels = output?.channels ?: if (model.isInformativeDrawing || isGrayscale) 1 else 3
    private val expectedWidth = input?.width ?: model.fixedTileSize
    private val expectedHeight = input?.height ?: model.fixedTileSize
    val reflectEdges = model.name == "scunet_gray_25_fp16.tflite" ||
            model.name == "scunet_gray_50_fp16.tflite"
    val balanceTiles = input == null && model.fixedTileSize == null && !model.isNonChunkable &&
            !model.isImported && !reflectEdges && model.name != "zero_dcepp.tflite"
    private val alignment = when {
        reflectEdges -> 64
        model.name == "nafnet_sidd_width32.tflite" || model.name == "deblurring_nafnet_2025may.tflite" -> 16
        else -> MODEL_ALIGNMENT
    }
    private val minimumSide = when {
        model.name == "zero_dcepp.tflite" -> 16
        model.name.startsWith("scunet_color") -> 256
        model.name == "deblurring_nafnet_2025may.tflite" -> 384
        else -> 0
    }
    val verificationSide = maxOf(64, minimumSide).roundedUpTo(alignment)
    private val isNonChunkable = model.isNonChunkable ||
            (disableChunking && expectedWidth == null && expectedHeight == null)

    // NAFNet uses global pooling. Keep the original context on small images.
    private val minSpatialSize = when (model.name) {
        "nafnet_sidd_width32.tflite" -> minOf(chunkSize, 768)
        "deblurring_nafnet_2025may.tflite" -> chunkSize.coerceIn(minimumSide, 512)
        else -> minimumSide
    }

    val scaleFactor = if (input?.width != null && input.height != null &&
        output?.width != null && output.height != null
    ) {
        val scale = output.width / input.width
        require(scale > 0 && input.width * scale == output.width && input.height * scale == output.height)
        scale
    } else scaleMap.entries.find {
        model.name.contains(it.key)
    }?.value ?: 1

    val tileLimit = run {
        if (isNonChunkable) return@run Int.MAX_VALUE
        model.fixedTileSize?.let { return@run it }

        val limit = minOf(chunkSize, model.maxChunkSize ?: chunkSize)
        minOf(limit, expectedWidth ?: limit, expectedHeight ?: limit)
    }

    val overlap = if (overlap < tileLimit) overlap else tileLimit / 2

    fun inputShape(size: TensorSize): IntArray? = when {
        expectedWidth != null && expectedHeight != null -> null
        interleavedInput -> intArrayOf(1, size.height, size.width, inputChannels)
        else -> intArrayOf(1, inputChannels, size.height, size.width)
    }

    fun tensorSizeFor(source: TensorSize): TensorSize {
        val width = expectedWidth?.takeIf { it > 0 }
            ?: maxOf(source.width.roundedUpTo(alignment), minSpatialSize)
        val height = expectedHeight?.takeIf { it > 0 }
            ?: maxOf(source.height.roundedUpTo(alignment), minSpatialSize)
        return TensorSize(width, height)
    }

    init {
        "Model chunk=$chunkSize, overlap=$overlap, scale=$scaleFactor".makeLog("ModelInfo")

        val widthText = expectedWidth ?: "dynamic"
        val heightText = expectedHeight ?: "dynamic"
        val tensorText = "Tensor input=FP32/$inputChannels channel(s), " +
                "output=$outputChannels channel(s), " +
                "size=${widthText}x$heightText"

        tensorText.makeLog("ModelInfo")
    }
}

private val scaleMap = buildMap {
    repeat(16) {
        val scale = it + 1

        put("x$scale", scale)
        put("${scale}x", scale)
    }
}