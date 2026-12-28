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

package com.t8rin.imagetoolbox.feature.ai_tools.domain

import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.imagetoolbox.core.domain.saving.StorageProvider
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.AiDetectionResult
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.GenerationInfo
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AiToolsRepository<Image> : StorageProvider {
    val occupiedStorageSize: StateFlow<Long>

    val downloadedModels: StateFlow<List<NeuralModel>>

    val selectedModel: StateFlow<NeuralModel?>

    val generatorModel: StateFlow<NeuralModel?>

    val powerPaintModel: DownloadableModel

    val generationHistory: Flow<List<String>>

    suspend fun getGenerationInfo(uri: String): GenerationInfo?

    suspend fun deleteGeneration(uri: String)

    suspend fun selectModel(
        model: NeuralModel?,
        forced: Boolean = false,
        forGeneration: Boolean = false
    ): Boolean

    fun downloadModel(
        model: NeuralModel,
        forGeneration: Boolean = false
    ): Flow<DownloadProgress>

    suspend fun importModel(
        uri: String,
        forGeneration: Boolean = false
    ): SaveResult

    suspend fun generateImage(
        source: Image?,
        listener: AiProgressListener,
        params: NeuralParams
    ): Image?

    suspend fun prepareModel(params: NeuralParams)

    suspend fun processImage(
        image: Image,
        listener: AiProgressListener,
        params: NeuralParams
    ): Image?

    suspend fun detectAiImage(
        image: Image,
        listener: AiProgressListener
    ): AiDetectionResult?

    suspend fun deleteModel(model: NeuralModel)

    fun closeSession()

    fun cleanup(keepGpuSession: Boolean = false)

}
