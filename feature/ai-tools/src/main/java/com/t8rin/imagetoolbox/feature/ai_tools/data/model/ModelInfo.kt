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
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import com.t8rin.logger.makeLog

internal class ModelInfo(
    model: NeuralModel,
    params: NeuralParams,
    tensors: Pair<ImageTensor, ImageTensor>? = null
) {
    private val input = tensors?.first
    private val output = tensors?.second
    private val isGrayscale = model.name.startsWith("scunet_gray") ||
            model.name.startsWith("fbcnn_gray") || model.name.startsWith("fbcnn_grey")

    val inputName = input?.name ?: "input"
    val interleavedInput = input?.interleaved ?: true
    val control = if (input == null && model.name.startsWith("fbcnn_")) {
        floatArrayOf(params.strength / 100f)
    } else null
    val inputChannels = input?.channels ?: when {
        isGrayscale || model.name.startsWith("1x-SpongeColor") || model.name.startsWith("ddcolor_") -> 1
        else -> 3
    }
    val interleavedOutput = output?.interleaved ?: !model.channelsFirstOutput
    val outputChannels = output?.channels ?: if (model.isInformativeDrawing || isGrayscale) 1 else 3

    val maxImageSide = 1024.takeIf { model.isInformativeDrawing }
    private val expectedWidth = input?.width ?: model.fixedTileSize
    private val expectedHeight = input?.height ?: model.fixedTileSize

    private val isZeroDce = model.name == "zero_dcepp.tflite"
    private val isNafNetSidd = model.name == "nafnet_sidd_width32.tflite"
    private val isNafNetDeblur = model.name == "deblurring_nafnet_2025may.tflite"

    val reflectEdges = model.name == "scunet_gray_25_fp16.tflite" ||
            model.name == "scunet_gray_50_fp16.tflite"
    val dynamicTiles = expectedWidth == null && expectedHeight == null &&
            !model.isNonChunkable && !reflectEdges && !isZeroDce
    val balanceTiles = dynamicTiles && !model.isImported

    private val alignment = when {
        reflectEdges -> 64
        isNafNetSidd || isNafNetDeblur -> 16
        else -> MODEL_ALIGNMENT
    }
    private val minimumSide = when {
        isZeroDce -> 16
        model.name.startsWith("scunet_color") -> 256
        isNafNetDeblur -> 384
        else -> 0
    }
    val verificationSide = maxOf(64, minimumSide).roundedUpTo(alignment)

    private val minSpatialSize = when {
        isNafNetSidd -> minOf(params.chunkSize, 768)
        isNafNetDeblur -> params.chunkSize.coerceIn(minimumSide, 512)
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

    val tileLimit = when {
        model.isNonChunkable -> Int.MAX_VALUE
        !params.enableChunking && expectedWidth == null && expectedHeight == null -> Int.MAX_VALUE
        model.fixedTileSize != null -> model.fixedTileSize
        else -> {
            val limit = minOf(params.chunkSize, model.maxChunkSize ?: params.chunkSize)
            minOf(limit, expectedWidth ?: limit, expectedHeight ?: limit)
        }
    }

    val overlap = if (params.overlap < tileLimit) params.overlap else tileLimit / 2

    fun inputShape(size: TensorSize): IntArray? = when {
        expectedWidth != null && expectedHeight != null -> null
        interleavedInput -> intArrayOf(1, size.height, size.width, inputChannels)
        else -> intArrayOf(1, inputChannels, size.height, size.width)
    }

    fun tensorSizeFor(area: TileArea): TensorSize {
        val width = expectedWidth ?: maxOf(area.width.roundedUpTo(alignment), minSpatialSize)
        val height = expectedHeight ?: maxOf(area.height.roundedUpTo(alignment), minSpatialSize)
        return TensorSize(width, height)
    }

    init {
        "Model chunk=${params.chunkSize}, overlap=${params.overlap}, scale=$scaleFactor".makeLog("ModelInfo")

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