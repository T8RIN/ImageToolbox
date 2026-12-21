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
    private val isScuNet = model.name.startsWith("scunet_")
    val outputChannels = output?.channels ?: if (model.isInformativeDrawing || isGrayscale) 1 else 3
    private val expectedWidth = input?.width ?: model.fixedTileSize
    private val expectedHeight = input?.height ?: model.fixedTileSize
    private val isScuNetColor = model.name.startsWith("scunet_color")
    private val isNonChunkable = model.isNonChunkable ||
            (disableChunking && expectedWidth == null && expectedHeight == null)

    private val minSpatialSize = spatialSizeMap.entries.find {
        model.name.contains(it.key)
    }?.value ?: 256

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

        val chunkSize = if (isScuNet) {
            minOf(chunkSize, 256)
        } else {
            chunkSize
        }

        minOf(chunkSize, expectedWidth ?: chunkSize, expectedHeight ?: chunkSize)
    }

    val overlap = if (overlap < tileLimit) overlap else tileLimit / 2

    fun inputShape(size: TensorSize): IntArray? = when {
        expectedWidth != null && expectedHeight != null -> null
        interleavedInput -> intArrayOf(1, size.height, size.width, inputChannels)
        else -> intArrayOf(1, inputChannels, size.height, size.width)
    }

    fun tensorSizeFor(source: TensorSize): TensorSize {
        val useMinimumSide = isScuNetColor || minSpatialSize > 256
        val width = expectedWidth?.takeIf { it > 0 } ?: run {
            val aligned = source.width.roundedUpTo(MODEL_ALIGNMENT)
            if (useMinimumSide) maxOf(aligned, minSpatialSize) else aligned
        }
        val height = expectedHeight?.takeIf { it > 0 } ?: run {
            val aligned = source.height.roundedUpTo(MODEL_ALIGNMENT)
            if (useMinimumSide) maxOf(aligned, minSpatialSize) else aligned
        }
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

private val spatialSizeMap = mapOf(
    "nafnet" to 512
)
