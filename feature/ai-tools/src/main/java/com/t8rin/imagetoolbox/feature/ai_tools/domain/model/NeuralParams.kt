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

package com.t8rin.imagetoolbox.feature.ai_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.neural_tools.diffusion.DiffusionModel
import com.t8rin.neural_tools.diffusion.DiffusionParams
import com.t8rin.neural_tools.diffusion.OutpaintMargins

data class NeuralParams(
    val strength: Float,
    val chunkSize: Int,
    val overlap: Int,
    val enableChunking: Boolean,
    val parallelWorkers: Int = 0,
    val auxiliaryImage: String? = null,
    val customDepthMap: String? = null,
    val depthParams: DepthParams = DepthParams.Default,
    val diffusion: DiffusionOptions = DiffusionOptions(),
    val saveToHistory: Boolean = false
)

data class DiffusionOptions(
    val params: DiffusionParams = DiffusionParams(),
    val size: IntegerSize = DiffusionParams.DefaultSize,
    val margins: OutpaintMargins = OutpaintMargins(),
    val powerPaint: Boolean = false,
    val sourceUri: String? = null,
    val strength: Int = DiffusionParams.DEFAULT_STRENGTH
) {
    fun canGenerate(model: DiffusionModel?): Boolean =
        (params.prompt.isNotBlank() || sourceUri != null && model?.usesInstructions != true) &&
                size.width in 1..DiffusionParams.MAX_SIZE &&
                size.height in 1..DiffusionParams.MAX_SIZE
}

data class SavableNeuralParams(
    val strength: Float,
    val chunkSize: Int?,
    val overlap: Int,
    val enableChunking: Boolean,
    val parallelWorkers: Int = 0,
    val saveToHistory: Boolean = false
) {
    companion object {
        val Default by lazy {
            SavableNeuralParams(
                strength = 65f,
                chunkSize = null,
                overlap = 16,
                enableChunking = true,
                parallelWorkers = 0
            )
        }
    }
}

fun SavableNeuralParams.withAuxiliaryImage(
    auxiliaryImage: String?,
    model: NeuralModel? = null
): NeuralParams = NeuralParams(
    strength = strength,
    chunkSize = chunkSize ?: if (model?.isScuNet == true) 256 else 512,
    overlap = overlap,
    enableChunking = enableChunking,
    parallelWorkers = parallelWorkers,
    auxiliaryImage = auxiliaryImage,
    saveToHistory = saveToHistory
)
