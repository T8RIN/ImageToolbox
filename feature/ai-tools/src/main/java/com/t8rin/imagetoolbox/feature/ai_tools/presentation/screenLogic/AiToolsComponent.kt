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

package com.t8rin.imagetoolbox.feature.ai_tools.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.doOnStart
import com.arkivanov.essenty.lifecycle.doOnStop
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.alphaContainedEntries
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.onSuccess
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.update
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.CheckCircle
import com.t8rin.imagetoolbox.core.resources.icons.Info
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.DownloadableModelHolder
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.ui.utils.state.updateNotNull
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiProgressListener
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiToolsRepository
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.DepthEffect
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.DepthParams
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.DiffusionOptions
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.GenerationInfo
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.SavableNeuralParams
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.withAuxiliaryImage
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.AiToolsContent
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.AiToolsScreen
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.components.AiDetectionPreviewResult
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.components.AiToolsPreviewResult
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.components.NeuralSaveProgress
import com.t8rin.neural_tools.diffusion.DiffusionParams
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.yield
import kotlin.math.roundToInt

class AiToolsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: AiToolsScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val aiToolsRepository: AiToolsRepository<Bitmap>,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val fileController: FileController,
    private val imageCompressor: ImageCompressor<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    private val _uris = mutableStateOf(screen.uris)
    val uris by _uris

    private val _saveProgress: MutableState<NeuralSaveProgress?> = mutableStateOf(null)
    val saveProgress by _saveProgress

    private var savingJob: Job? by smartJob {
        _saveProgress.update { null }
    }

    private var downloadJobs: MutableMap<String, Job> = mutableMapOf()

    val occupiedStorageSize: StateFlow<Long> = aiToolsRepository.occupiedStorageSize

    val downloadedModels: StateFlow<List<NeuralModel>> = aiToolsRepository.downloadedModels

    val notDownloadedModels: StateFlow<List<NeuralModel>> = downloadedModels.map {
        val names = it.mapTo(hashSetOf(), NeuralModel::name)
        NeuralModel.entries.filterNot { model -> model.name in names }
    }.stateIn(
        scope = componentScope,
        started = SharingStarted.Eagerly,
        initialValue = NeuralModel.entries
    )

    private val _isGenerator = mutableStateOf(false)
    val isGenerator by _isGenerator

    val selectedModel: StateFlow<NeuralModel?>
        get() = if (isGenerator) aiToolsRepository.generatorModel else aiToolsRepository.selectedModel

    fun openGenerator() {
        _isGenerator.value = true
    }

    fun goBack() {
        if (!screen.uris.isNullOrEmpty() || !isGenerator && uris.isNullOrEmpty()) {
            onGoBack()
        } else {
            _uris.value = null
            _isGenerator.value = false
            _diffusion.value = DiffusionOptions()
            auxiliaryImage.value = null
            customDepthMap.value = null
            registerChangesCleared()
        }
    }

    private val _downloadProgresses: SnapshotStateMap<String, DownloadProgress> =
        mutableStateMapOf()
    val downloadProgresses: Map<String, DownloadProgress> = _downloadProgresses

    private val _params = fileController.savable(
        scope = componentScope,
        initial = SavableNeuralParams.Default
    )
    private val savableParams by _params
    private val _depthParams = fileController.savable(
        scope = componentScope,
        initial = DepthParams.Default
    )
    val depthParams by _depthParams
    private val auxiliaryImage = mutableStateOf<String?>(null)
    private val customDepthMap = mutableStateOf<String?>(null)
    private val _diffusion = mutableStateOf(DiffusionOptions())
    val diffusion by _diffusion

    internal val powerPaintModel = DownloadableModelHolder(
        scope = componentScope,
        model = aiToolsRepository.powerPaintModel
    )

    fun setPowerPaint(value: Boolean) {
        updateDiffusion(diffusion.copy(powerPaint = value))
    }

    fun updateGenerationSource(uri: Uri?) {
        if (uri == null) {
            updateDiffusion(diffusion.copy(sourceUri = null, size = DiffusionParams.DefaultSize))
            return
        }
        componentScope.launch {
            _isImageLoading.value = true
            try {
                val size = DiffusionParams.DefaultSize.width
                val image = imageGetter.getImage(uri, size) ?: return@launch
                val scale = size.toFloat() / maxOf(image.width, image.height)
                updateDiffusion(
                    diffusion.copy(
                        sourceUri = uri.toString(),
                        size = IntegerSize(
                            width = (image.width * scale).roundToInt().coerceAtLeast(1),
                            height = (image.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    )
                )
            } finally {
                _isImageLoading.value = false
            }
        }
    }

    fun updateDiffusion(value: DiffusionOptions) {
        if (value == diffusion) return
        _diffusion.value = value
        registerChanges()
    }

    val params: NeuralParams
        get() = savableParams.withAuxiliaryImage(
            auxiliaryImage = auxiliaryImage.value,
            model = selectedModel.value
        ).copy(
            customDepthMap = customDepthMap.value,
            diffusion = diffusion,
            depthParams = depthParams
        )
    val styleUri: Uri?
        get() = auxiliaryImage.value?.toUri()
    val customDepthMapUri: Uri?
        get() = customDepthMap.value?.toUri()

    private val _imageFormat: MutableState<ImageFormat?> = mutableStateOf(null)
    val imageFormat by _imageFormat
    val requiresAlphaOutput: Boolean
        get() = selectedModel.value?.type == NeuralModel.Type.REMOVE_BG ||
                selectedModel.value?.type == NeuralModel.Type.DEPTH &&
                depthParams.effect == DepthEffect.Cutout

    private val _previewResults = mutableStateOf<List<AiToolsPreviewResult>>(emptyList())
    val previewResults by _previewResults

    private val _aiDetectionResults =
        mutableStateOf<List<AiDetectionPreviewResult>>(emptyList())
    val aiDetectionResults by _aiDetectionResults

    private val aiProgressListener = object : AiProgressListener {
        override fun onError(error: String) {
            AppToastHost.showFailureToast(error)
        }

        override fun onProgress(
            currentChunkIndex: Int,
            totalChunks: Int
        ) {
            _saveProgress.updateNotNull {
                it.copy(
                    doneChunks = currentChunkIndex,
                    totalChunks = totalChunks
                )
            }
        }
    }

    init {
        lifecycle.doOnStart {
            val preparation = componentScope.launch {
                snapshotFlow { !isGenerator && !uris.isNullOrEmpty() }
                    .combine(aiToolsRepository.selectedModel) { ready, model ->
                        model.takeIf { ready }
                    }
                    .distinctUntilChanged()
                    .dropWhile { it == null }
                    .onCompletion {
                        if (saveProgress == null) aiToolsRepository.closeSession()
                    }
                    .collect { model ->
                        if (saveProgress != null) return@collect
                        if (model == null) aiToolsRepository.closeSession()
                        else aiToolsRepository.prepareModel(params)
                    }
            }

            lifecycle.doOnStop(isOneTime = true) { preparation.cancel() }
        }
    }

    private suspend fun finishProcessing() {
        aiToolsRepository.cleanup(
            keepGpuSession = currentCoroutineContext().isActive &&
                    lifecycle.state >= Lifecycle.State.STARTED && !uris.isNullOrEmpty()
        )
    }

    fun selectModel(model: NeuralModel) {
        componentScope.launch {
            aiToolsRepository.selectModel(model, forGeneration = isGenerator)
            clearResults()
            registerChanges()
        }
    }

    fun downloadModel(model: NeuralModel) {
        if (downloadJobs.contains(model.name)) return

        downloadJobs[model.name] = componentScope.launch {
            aiToolsRepository
                .downloadModel(model, forGeneration = isGenerator)
                .onCompletion {
                    _downloadProgresses.remove(model.name)
                    downloadJobs.remove(model.name)
                }
                .catch {
                    _downloadProgresses.remove(model.name)
                    downloadJobs.remove(model.name)
                }
                .collect { progress ->
                    _downloadProgresses[model.name] = progress
                }
        }
    }

    fun cancelDownload(model: NeuralModel) {
        downloadJobs.remove(model.name)?.cancel()
    }

    fun importModel(uri: Uri) {
        componentScope.launch {
            _isImageLoading.update { true }

            val result = runSuspendCatching {
                aiToolsRepository.importModel(uri.toString(), forGeneration = isGenerator)
            }.getOrElse { SaveResult.Error.Exception(it) }

            when (result) {
                is SaveResult.Skipped -> {
                    AppToastHost.showToast(
                        message = getString(R.string.model_already_downloaded),
                        icon = Icons.Outlined.Info
                    )
                }

                is SaveResult.Success -> {
                    AppToastHost.showToast(
                        message = getString(R.string.model_successfully_imported),
                        icon = Icons.Outlined.CheckCircle
                    )
                }

                else -> parseFileSaveResult(result)
            }

            _isImageLoading.update { false }
        }
    }

    fun deleteModel(model: NeuralModel) {
        componentScope.launch {
            runSuspendCatching { aiToolsRepository.deleteModel(model) }
                .onFailure(AppToastHost::showFailureToast)
        }
    }

    fun updateParams(
        action: SavableNeuralParams.() -> SavableNeuralParams
    ) {
        _params.update { action(it) }
        registerChanges()
    }

    fun updateDepthParams(
        action: DepthParams.() -> DepthParams
    ) {
        _depthParams.update { action(it) }
        registerChanges()
    }

    fun updateUris(uris: List<Uri>?) {
        _uris.value = null
        _uris.value = uris
        clearResults()
    }

    fun detectAiImages() {
        savingJob = trackProgress {
            yield()
            _saveProgress.update {
                NeuralSaveProgress(
                    doneImages = 0,
                    totalImages = uris.orEmpty().size,
                    doneChunks = 0,
                    totalChunks = 1
                )
            }

            val results = mutableListOf<AiDetectionPreviewResult>()
            try {
                aiToolsRepository.prepareModel(params)
                uris.orEmpty().forEach { uri ->
                    runSuspendCatching {
                        val image = imageGetter.getImage(uri.toString())?.image
                            ?: return@runSuspendCatching null
                        aiToolsRepository.detectAiImage(
                            image = image,
                            listener = aiProgressListener
                        )
                    }.onFailure(AppToastHost::showFailureToast)
                        .getOrNull()
                        ?.let { result ->
                            results.add(
                                AiDetectionPreviewResult(
                                    uri = uri,
                                    result = result
                                )
                            )
                        }

                    _saveProgress.updateNotNull {
                        it.copy(doneImages = it.doneImages + 1)
                    }
                }
                _aiDetectionResults.value = results
            } finally {
                _saveProgress.update { null }
                finishProcessing()
            }
        }
    }

    fun updateStyleUri(uri: Uri) {
        auxiliaryImage.value = uri.toString()
        registerChanges()
    }

    fun updateCustomDepthMapUri(uri: Uri?) {
        customDepthMap.value = uri?.toString()
        registerChanges()
    }

    fun saveBitmaps(
        oneTimeSaveLocationUri: String?
    ) {
        savingJob = trackProgress {
            if (!startProcessing()) return@trackProgress

            val results = mutableListOf<SaveResult>()
            try {
                processImages(
                    onFailure = { results.add(SaveResult.Error.Exception(it)) }
                ) { uri, image, imageInfo ->
                    results.add(
                        fileController.save(
                            ImageSaveTarget(
                                imageInfo = imageInfo,
                                originalUri = uri.toString(),
                                sequenceNumber = _saveProgress.value?.doneImages?.plus(1),
                                data = imageCompressor.compressAndTransform(
                                    image = image,
                                    imageInfo = imageInfo
                                )
                            ),
                            keepOriginalMetadata = false,
                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                        )
                    )
                }
                parseSaveResults(results.onSuccess(::registerSave))
            } finally {
                _saveProgress.update { null }
                finishProcessing()
            }
        }
    }

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _saveProgress.update { null }
    }

    fun cacheImages(
        onComplete: (List<Uri>) -> Unit
    ) {
        savingJob = trackProgress {
            try {
                val list = mutableListOf<Uri>()
                processImagesToCache { _, cachedUri, _ ->
                    list.add(cachedUri)
                }
                onComplete(list)
            } finally {
                _saveProgress.update { null }
            }
        }
    }

    val generationHistory = aiToolsRepository.generationHistory.map { uris ->
        uris.map(String::toUri)
    }

    fun setSaveToHistory(value: Boolean) {
        _params.update { it.copy(saveToHistory = value) }
    }

    suspend fun getGenerationInfo(uri: Uri): GenerationInfo? =
        aiToolsRepository.getGenerationInfo(uri.toString())

    suspend fun restoreGeneration(info: GenerationInfo): Boolean {
        val model = downloadedModels.value.find { it.diffusion?.id == info.modelId }
        if (model == null) {
            AppToastHost.showFailureToast(R.string.assistant_model_not_installed)
            return false
        }
        if (!aiToolsRepository.selectModel(model, forGeneration = true)) return false

        _params.update { it.copy(parallelWorkers = info.parallelWorkers) }
        _diffusion.value = info.diffusion
        clearResults()
        registerChanges()
        return true
    }

    fun deleteGeneration(uri: Uri) {
        componentScope.launch {
            aiToolsRepository.deleteGeneration(uri.toString())
        }
    }

    fun saveGeneration(uri: Uri) {
        componentScope.launch {
            parseSaveResult(
                fileController.save(
                    saveTarget = ImageSaveTarget(
                        imageInfo = ImageInfo(imageFormat = ImageFormat.Png.Lossless),
                        originalUri = "",
                        sequenceNumber = null,
                        data = fileController.readBytes(uri.toString())
                    ),
                    keepOriginalMetadata = false
                )
            )
        }
    }

    fun shareGeneration(uri: Uri) {
        componentScope.launch {
            shareProvider.shareUri(
                uri = uri.toString(),
                onComplete = AppToastHost::showConfetti
            )
        }
    }

    fun generateToPreview() {
        val request = params
        val model = selectedModel.value?.diffusion ?: return
        if (!isGenerator || !request.diffusion.canGenerate(model)) return
        savingJob = trackProgress {
            _saveProgress.value = NeuralSaveProgress(0, 1, 0, model.steps(request.diffusion.params))
            try {
                runSuspendCatching {
                    val source = request.diffusion.sourceUri?.let {
                        checkNotNull(imageGetter.getImage(it, request.diffusion.size)) {
                            getString(R.string.file_not_found)
                        }
                    }
                    val bitmap =
                        aiToolsRepository.generateImage(source, aiProgressListener, request)
                            ?: return@runSuspendCatching
                    val info = ImageInfo(
                        width = bitmap.width,
                        height = bitmap.height,
                        imageFormat = imageFormat ?: ImageFormat.Png.Lossless
                    )
                    val cached =
                        checkNotNull(shareProvider.cacheImage(image = bitmap, imageInfo = info))
                    _previewResults.value = listOf(
                        AiToolsPreviewResult(
                            request.diffusion.sourceUri?.toUri(),
                            cached.toUri(),
                            info
                        )
                    )
                }.onFailure(AppToastHost::showFailureToast)
            } finally {
                aiToolsRepository.cleanup()
                _saveProgress.value = null
            }
        }
    }

    fun processToPreview() {
        savingJob = trackProgress {
            try {
                val results = mutableListOf<AiToolsPreviewResult>()
                processImagesToCache { originalUri, cachedUri, imageInfo ->
                    results.add(
                        AiToolsPreviewResult(
                            originalUri = originalUri,
                            cachedUri = cachedUri,
                            imageInfo = imageInfo
                        )
                    )
                }
                _previewResults.value = results
            } finally {
                _saveProgress.update { null }
            }
        }
    }

    private suspend fun processImagesToCache(
        onCached: (originalUri: Uri, cachedUri: Uri, imageInfo: ImageInfo) -> Unit
    ) {
        if (!startProcessing()) return

        try {
            processImages(onFailure = AppToastHost::showFailureToast) { uri, image, imageInfo ->
                shareProvider.cacheImage(
                    image = image,
                    imageInfo = imageInfo
                )?.let { cachedUri -> onCached(uri, cachedUri.toUri(), imageInfo) }
            }
        } finally {
            finishProcessing()
        }
    }

    private suspend fun startProcessing(): Boolean {
        if (selectedModel.value?.isStyleTransfer == true) {
            if (params.auxiliaryImage == null) {
                AppToastHost.showFailureToast(getString(R.string.style_image_not_selected))
                return false
            }
            aiToolsRepository.cleanup()
        }
        ensureAlphaOutput()
        yield()
        _saveProgress.value = NeuralSaveProgress(
            doneImages = 0,
            totalImages = uris.orEmpty().size,
            doneChunks = 0,
            totalChunks = 0
        )
        return true
    }

    private suspend fun processImages(
        onFailure: (Throwable) -> Unit,
        onProcessed: suspend (Uri, Bitmap, ImageInfo) -> Unit
    ) {
        aiToolsRepository.prepareModel(params)
        uris?.forEach { uri ->
            runSuspendCatching {
                val [image, info] = imageGetter.getImage(uri.toString())
                    ?: return@runSuspendCatching null
                val result = aiToolsRepository.processImage(
                    image = image,
                    listener = aiProgressListener,
                    params = params
                ) ?: return@runSuspendCatching null

                result to info.copy(
                    width = result.width,
                    height = result.height,
                    originalUri = uri.toString(),
                    imageFormat = imageFormat ?: info.imageFormat
                )
            }.onFailure(onFailure).getOrNull()?.let { [image, info] ->
                onProcessed(uri, image, info)
            }

            _saveProgress.updateNotNull {
                it.copy(
                    doneImages = it.doneImages + 1,
                    doneChunks = 0,
                    totalChunks = 0
                )
            }
        }
    }

    fun savePreviewResults(oneTimeSaveLocationUri: String?) {
        savingJob = trackProgress {
            val previews = previewResults
            _saveProgress.update {
                NeuralSaveProgress(
                    doneImages = 0,
                    totalImages = previews.size,
                    doneChunks = 0,
                    totalChunks = 0
                )
            }

            val results = previews.mapIndexed { index, preview ->
                val result = runSuspendCatching {
                    fileController.move(
                        sourceUri = preview.cachedUri.toString(),
                        saveTarget = ImageSaveTarget(
                            imageInfo = preview.imageInfo,
                            originalUri = (preview.originalUri ?: preview.cachedUri).toString(),
                            sequenceNumber = index + 1,
                            data = ByteArray(0)
                        ),
                        keepOriginalMetadata = false,
                        oneTimeSaveLocationUri = oneTimeSaveLocationUri
                    )
                }.getOrElse { SaveResult.Error.Exception(it) }

                _saveProgress.updateNotNull {
                    it.copy(doneImages = it.doneImages + 1)
                }
                result
            }

            parseSaveResults(results.onSuccess(::registerSave))
            _previewResults.value = previews.zip(results)
                .filterNot { [_, result] -> result is SaveResult.Success }
                .map { [preview, _] -> preview }
            _saveProgress.update { null }
        }
    }

    fun clearPreviewResults() {
        _previewResults.value = emptyList()
    }

    fun clearAiDetectionResults() {
        _aiDetectionResults.value = emptyList()
    }

    private fun clearResults() {
        clearPreviewResults()
        clearAiDetectionResults()
    }

    private fun removeAiDetectionResult(uri: Uri) {
        _aiDetectionResults.update { results ->
            results.filterNot { it.uri == uri }
        }
    }

    fun removePreviewResult(uri: Uri) {
        _previewResults.update { results ->
            results.filterNot { it.cachedUri == uri }
        }
    }

    fun shareBitmaps() {
        cacheImages { uris ->
            if (uris.isEmpty()) return@cacheImages
            componentScope.launch {
                shareProvider.shareUris(uris.map(Uri::toString))
                AppToastHost.showConfetti()
            }
        }
    }

    fun sharePreviewResults() {
        componentScope.launch {
            shareProvider.shareUris(previewResults.map { it.cachedUri.toString() })
            AppToastHost.showConfetti()
        }
    }

    fun removeUri(uri: Uri) {
        _uris.update { it.orEmpty() - uri }
        removeAiDetectionResult(uri)
    }

    fun addUris(uris: List<Uri>) {
        _uris.update { it.orEmpty() + uris }
    }

    fun setImageFormat(imageFormat: ImageFormat?) {
        _imageFormat.update { imageFormat }
    }

    private fun ensureAlphaOutput() {
        if (requiresAlphaOutput && imageFormat !in ImageFormat.alphaContainedEntries) {
            setImageFormat(ImageFormat.Png.Lossless)
        }
    }

    fun getFormatForFilenameSelection(): ImageFormat? = if (isGenerator) {
        previewResults.singleOrNull()?.imageInfo?.imageFormat
    } else imageFormat?.takeIf { uris?.size == 1 }

    override fun assistantContext() = screen.assistantContext(
        uris,
        "model" to selectedModel.value?.title,
        "imageFormat" to imageFormat?.title
    )

    @Composable
    override fun Content() = AiToolsContent(this)


}
