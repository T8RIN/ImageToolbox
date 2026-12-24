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
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.t8rin.imagetoolbox.core.data.image.utils.healAlpha
import com.t8rin.imagetoolbox.core.data.saving.io.FileReadable
import com.t8rin.imagetoolbox.core.data.saving.io.StreamWriteable
import com.t8rin.imagetoolbox.core.data.utils.computeFromReadable
import com.t8rin.imagetoolbox.core.data.utils.observeHasChanges
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.model.HashingType
import com.t8rin.imagetoolbox.core.domain.remote.DownloadManager
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.track
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.extractMessage
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.ai_tools.data.model.ImageTensor
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiProgressListener
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiToolsRepository
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.AiDetectionResult
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralConstants
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.bgremover.BgRemover
import com.t8rin.neural_tools.bgremover.GenericBackgroundRemover
import com.t8rin.neural_tools.diffusion.ContentBlockedException
import com.t8rin.neural_tools.diffusion.DiffusionModel
import com.t8rin.neural_tools.diffusion.DiffusionModels
import com.t8rin.neural_tools.diffusion.StableDiffusionProcessor
import com.t8rin.neural_tools.inpaint.LaMaProcessor
import com.t8rin.neural_tools.inpaint.ScratchRemovalProcessor
import com.t8rin.neural_tools.inpaint.WatermarkRemoverProcessor
import com.t8rin.neural_tools.scans.UvDocUnwarper
import com.t8rin.neural_tools.withCancellableInference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.DigestOutputStream
import java.security.MessageDigest
import javax.inject.Inject

internal class AndroidAiToolsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
    appScope: AppScope,
    private val processor: AiProcessor,
    private val aiImageDetectorProcessor: AiImageDetectorProcessor,
    private val depthProcessor: DepthProcessor,
    private val docShadowProcessor: DocShadowProcessor,
    private val faceRestoreProcessor: FaceRestoreProcessor,
    private val styleTransferProcessor: StyleTransferProcessor,
    private val optimizationStyleTransferProcessor: OptimizationStyleTransferProcessor,
    private val keepAliveService: KeepAliveService,
    dispatchersHolder: DispatchersHolder,
    resourceManager: ResourceManager,
    private val downloadManager: DownloadManager,
    private val fileController: FileController
) : AiToolsRepository<Bitmap>,
    DispatchersHolder by dispatchersHolder,
    ResourceManager by resourceManager {

    init {
        appScope.launch { extractU2NetP() }
    }

    private var isProcessingImage = false

    private val modelsDir: File
        get() = File(
            context.filesDir,
            NeuralConstants.DIR
        ).apply(File::mkdirs)

    private val updateFlow: MutableSharedFlow<Unit> = MutableSharedFlow()

    override val occupiedStorageSize: MutableStateFlow<Long> = MutableStateFlow(0)

    override val downloadedModels: StateFlow<List<NeuralModel>> =
        merge(
            modelsDir.observeHasChanges().debounce(100),
            updateFlow,
            ScratchRemovalProcessor.isDownloaded,
            WatermarkRemoverProcessor.isDownloaded,
            DiffusionModels.downloaded
        ).map {
            fetchDownloadedModels { files ->
                occupiedStorageSize.update {
                    files.sumOf { it.length() } + DiffusionModels.occupiedSize()
                }
            }.sortedWith(
                compareBy(
                    { NeuralModel.entries.indexOfFirst { e -> e.name == it.name } },
                    { it.title },
                )
            )
        }.stateIn(
            scope = appScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    override val selectedModel: StateFlow<NeuralModel?> = combine(
        downloadedModels,
        dataStore.data
    ) { downloaded, data ->
        downloaded.find { it.name == data[SELECTED_MODEL] }
    }.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    override val generatorModel: StateFlow<NeuralModel?> = combine(
        downloadedModels,
        dataStore.data
    ) { downloaded, data ->
        val models = downloaded.filter { it.canGenerate }
        models.find { it.name == data[GENERATOR_MODEL] } ?: models.firstOrNull()
    }.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    override val powerPaintModel = object : DownloadableModel {
        private val model = DiffusionModel.PowerPaintV2

        override val name = model.title
        override val pointerLink get() = model.downloadUrl.replace("/resolve/", "/blob/")
        override val fileCount = 1
        override val totalSize = model.downloadSize
        override val remainingBytes = DiffusionModels.powerPaintBytes

        override suspend fun download(onProgress: suspend (Float) -> Unit) {
            DiffusionModels.download(model).collect { onProgress(it.currentPercent) }
        }

        override suspend fun importModels(uris: List<String>) {
            try {
                DiffusionModels.importModel(uris.single().toUri(), expected = model)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException(getString(R.string.sd_import_power_paint, name), e)
            }
        }

        override suspend fun deleteModel() = DiffusionModels.delete(model)
    }

    private var session: LiteRtSession? = null

    @Synchronized
    private fun NeuralModel.session(threads: Int = 0): LiteRtSession {
        session?.let {
            if (it.checksum == checksum && it.requestedThreads == threads) return it
            it.close()
        }
        return LiteRtSession(file, requireNotNull(checksum), threads).also { session = it }
    }

    override fun downloadModel(
        model: NeuralModel,
        forGeneration: Boolean
    ): Flow<DownloadProgress> = channelFlow {
        ensureActive()

        if (model.diffusion != null) {
            DiffusionModels.download(model.diffusion).collect {
                trySend(DownloadProgress(it.currentPercent, it.currentTotalSize))
            }
            selectModel(model = model, forced = true, forGeneration = forGeneration)
        } else if (model.isWatermarkRemover || model.isScratchRemoval) {
            val download = if (model.isScratchRemoval) {
                ScratchRemovalProcessor.startDownload()
            } else {
                WatermarkRemoverProcessor.startDownload()
            }

            download
                .onStart {
                    trySend(
                        DownloadProgress(
                            currentPercent = 0f,
                            currentTotalSize = model.downloadSize
                        )
                    )
                }
                .onCompletion { error ->
                    if (error == null) selectModelForced(model)
                    close(error)
                }
                .collect {
                    trySend(
                        DownloadProgress(
                            currentPercent = it.currentPercent,
                            currentTotalSize = it.currentTotalSize
                        )
                    )
                }
        } else if (model.isOptimizationStyleTransfer) {
            optimizationStyleTransferProcessor.startDownload(model)
                .onStart {
                    trySend(
                        DownloadProgress(
                            currentPercent = 0f,
                            currentTotalSize = model.downloadSize
                        )
                    )
                }
                .onCompletion { error ->
                    if (error == null) selectModelForced(model)
                    close(error)
                }
                .collect(::trySend)
        } else if (model.isStyleTransfer) {
            styleTransferProcessor.startDownload(model)
                .onStart {
                    trySend(
                        DownloadProgress(
                            currentPercent = 0f,
                            currentTotalSize = model.downloadSize
                        )
                    )
                }
                .onCompletion { error ->
                    if (error == null) selectModelForced(model)
                    close(error)
                }
                .collect(::trySend)
        } else if (model.isBundled) {
            extractU2NetP()
            selectModelForced(model)
            close()
        } else {
            downloadManager.download(
                url = model.downloadUrl,
                onStart = {
                    trySend(
                        DownloadProgress(
                            currentPercent = 0f,
                            currentTotalSize = model.downloadSize
                        )
                    )
                },
                onProgress = ::trySend,
                destinationPath = model.file.absolutePath,
                onFinish = {
                    if (it == null) selectModelForced(model)
                    close(it)
                }
            )
        }
    }.flowOn(ioDispatcher)

    private suspend fun CoroutineScope.selectModelForced(model: NeuralModel) {
        updateFlow.emit(Unit)

        ensureActive()

        selectModel(
            model = model,
            forced = true
        )
        model.asBgRemover()?.checkModel()
    }

    override suspend fun importModel(
        uri: String,
        forGeneration: Boolean
    ): SaveResult = withContext(ioDispatcher) {
        val source = uri.toUri()
        val filename = source.filename()
        if (filename?.endsWith(".zip", ignoreCase = true) == true) {
            val installed = DiffusionModels.downloaded.value
            val diffusion = try {
                DiffusionModels.importModel(source, filename = filename) { model ->
                    check(forGeneration || !model.isTransformer) {
                        getString(R.string.sd_import_generator)
                    }
                    check(!forGeneration || model.canGenerate) { getString(R.string.sd_import_outpaint) }
                }
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException(
                    getString(R.string.file_is_corrupted_or_unsupported),
                    e
                )
            }
            diffusion.asNeuralModel()?.let { model ->
                selectModel(model = model, forced = true, forGeneration = forGeneration)
            }
            return@withContext if (diffusion in installed) SaveResult.Skipped()
            else SaveResult.Success(savingPath = uri)
        }

        val temporary = File.createTempFile("model_import_", ".tmp", modelsDir)
        try {
            val digest = MessageDigest.getInstance(HashingType.SHA_256.digest)
            val output = DigestOutputStream(temporary.outputStream().buffered(), digest)
            val result = StreamWriteable(output).use { fileController.transferBytes(uri, it) }
            if (result !is SaveResult.Success) return@withContext result
            ensureActive()
            val checksum = digest.digest().toHexString()
            val model = NeuralModel.forImport(filename, checksum, temporary.length())
            val existing = downloadedModels.value.find {
                it.checksum == checksum || (!model.isImported && it.name == model.name)
            }
            if (existing != null) {
                selectModelForced(existing)
                return@withContext SaveResult.Skipped()
            }

            if (model.isImported) {
                try {
                    ImageTensor.read(temporary)
                } catch (error: IllegalArgumentException) {
                    return@withContext SaveResult.Error.Exception(error)
                }
            }
            if (!temporary.renameTo(model.file)) {
                return@withContext SaveResult.Error.Exception(
                    IllegalStateException("Unable to import ${model.name}")
                )
            }
            if (model.isScratchRemoval) ScratchRemovalProcessor.checkModel()
            if (model.isWatermarkRemover) WatermarkRemoverProcessor.checkModel()
            selectModelForced(model)
            result
        } finally {
            temporary.delete()
        }
    }

    override suspend fun generateImage(
        source: Bitmap?,
        listener: AiProgressListener,
        params: NeuralParams
    ): Bitmap? = withContext(defaultDispatcher) {
        val model = generatorModel.value?.diffusion ?: return@withContext listener.failedSession()
        processImage {
            withClosedSession {
                StableDiffusionProcessor.generate(
                    model = model,
                    params = params.diffusion.params,
                    size = params.diffusion.size,
                    source = source,
                    strength = params.diffusion.strength,
                    threads = params.parallelWorkers,
                    onProgress = listener.withNotificationProgress()::onProgress
                )
            }
        }
    }

    override suspend fun prepareModel(params: NeuralParams) = withContext(ioDispatcher) {
        val model = selectedModel.value ?: return@withContext
        if (model.type == NeuralModel.Type.DEPTH) {
            if (params.customDepthMap == null && !depthProcessor.hasDepthFor(model)) {
                model.session().prepare(dynamicDepth = model.fixedTileSize == null)
            }
        } else if (model.isAiDetector || model.isDocShadow || model.isUvDocUnwarper) {
            model.session().prepare()
        } else if (!model.isNonChunkable && !model.isImported) {
            model.session(params.parallelWorkers).prepare()
        }
    }

    override suspend fun processImage(
        image: Bitmap,
        listener: AiProgressListener,
        params: NeuralParams
    ): Bitmap? = withContext(defaultDispatcher) {
        "start processing".makeLog()

        val model = selectedModel.value

        when {
            model == null -> return@withContext listener.failedSession()

            model.diffusion != null -> processImage {
                withClosedSession {
                    StableDiffusionProcessor.outpaint(
                        model = model.diffusion,
                        params = params.diffusion.params,
                        image = image,
                        margins = params.diffusion.margins,
                        powerPaint = model.diffusion.supportsPowerPaint && params.diffusion.powerPaint,
                        threads = params.parallelWorkers,
                        onProgress = listener.withNotificationProgress()::onProgress
                    )
                }
            }

            model.type == NeuralModel.Type.REMOVE_BG -> {
                processImage {
                    withClosedSession {
                        withCancellableInference(
                            onCancellation = Bitmap::recycle
                        ) { cancellation ->
                            model.asBgRemover()?.removeBackground(
                                image = image,
                                cancellation = cancellation
                            )!!
                        }.healAlpha(image)
                    }
                }
            }

            model.isWatermarkRemover || model.isScratchRemoval -> {
                val remove = if (model.isScratchRemoval) {
                    ScratchRemovalProcessor::removeScratches
                } else {
                    WatermarkRemoverProcessor::removeWatermark
                }

                processImage {
                    withClosedSession {
                        listener.onProgress(0, 2)
                        LaMaProcessor.runCancellable { cancellation ->
                            remove(image, { listener.onProgress(1, 2) }, cancellation)
                        } ?: run {
                            listener.onError(getString(R.string.processing_failed))
                            null
                        }
                    }
                }
            }

            model.isFaceRestoration -> {
                processImage {
                    keepAliveService.track(
                        action = {
                            faceRestoreProcessor.process(
                                source = image,
                                session = model.session(),
                                strength = params.strength,
                                listener = listener.withNotificationProgress()
                            )
                        }
                    )
                }
            }

            model.isDocShadow -> {
                processImage {
                    keepAliveService.track(
                        action = {
                            listener.onProgress(0, 1)
                            docShadowProcessor.process(image, model.session()).also {
                                listener.onProgress(1, 1)
                            }
                        }
                    )
                }
            }

            model.isUvDocUnwarper -> {
                processImage {
                    keepAliveService.track(
                        action = {
                            listener.onProgress(0, 1)
                            UvDocUnwarper.unwarp(
                                image = image,
                                session = model.session()
                            )?.also {
                                listener.onProgress(1, 1)
                            } ?: run {
                                listener.onError(getString(R.string.processing_failed))
                                null
                            }
                        }
                    )
                }
            }

            model.type == NeuralModel.Type.DEPTH -> {
                processImage {
                    depthProcessor.process(
                        session = if (params.customDepthMap == null) model.session() else null,
                        model = model,
                        source = image,
                        params = params,
                        listener = listener
                    )
                }
            }

            model.isOptimizationStyleTransfer -> {
                processImage {
                    withClosedSession {
                        optimizationStyleTransferProcessor.process(
                            content = image,
                            params = params,
                            listener = listener.withNotificationProgress()
                        )
                    }
                }
            }

            model.isStyleTransfer -> {
                processImage {
                    withClosedSession {
                        styleTransferProcessor.process(
                            content = image,
                            model = model,
                            params = params,
                            listener = listener
                        )
                    }
                }
            }

            else -> {
                processImage {
                    processor.processImage(
                        session = model.session(params.parallelWorkers),
                        tensors = if (model.isImported) ImageTensor.read(model.file) else null,
                        inputBitmap = image,
                        params = params,
                        listener = listener,
                        model = model
                    )
                }
            }
        }
    }

    override suspend fun detectAiImage(
        image: Bitmap,
        listener: AiProgressListener
    ): AiDetectionResult? = withContext(defaultDispatcher) {
        val model = selectedModel.value
            ?.takeIf(NeuralModel::isAiDetector)
            ?: return@withContext listener.failedSession()

        processImage {
            runCatching {
                listener.onProgress(0, 1)
                aiImageDetectorProcessor.detect(
                    session = model.session(),
                    source = image,
                    model = model
                ).also {
                    listener.onProgress(1, 1)
                }
            }.onFailure {
                listener.onError(it.extractMessage())
            }.getOrNull()
        }
    }

    private suspend fun withClosedSession(function: suspend () -> Bitmap?): Bitmap? {
        closeSession()

        return keepAliveService.track(
            action = {
                function()
            }
        )
    }

    private fun <T> AiProgressListener.failedSession(): T? = null.also {
        onError(getString(R.string.failed_to_open_session))
    }

    private fun AiProgressListener.withNotificationProgress(): AiProgressListener {
        val source = this
        return object : AiProgressListener {
            override fun onError(error: String) = source.onError(error)

            override fun onProgress(currentChunkIndex: Int, totalChunks: Int) {
                source.onProgress(currentChunkIndex, totalChunks)
                keepAliveService.updateProgress(
                    done = currentChunkIndex,
                    total = totalChunks
                )
            }
        }
    }

    override suspend fun deleteModel(model: NeuralModel) = withContext(ioDispatcher) {
        when {
            model.diffusion != null -> DiffusionModels.delete(model.diffusion)
            model.isWatermarkRemover -> WatermarkRemoverProcessor.deleteDownloadedModels()
            model.isScratchRemoval -> ScratchRemovalProcessor.deleteDownloadedModels()
            model.isOptimizationStyleTransfer -> {
                optimizationStyleTransferProcessor.deleteModels(model)
            }

            model.isStyleTransfer -> styleTransferProcessor.deleteModels(model)
            else -> {
                model.file.delete()
                model.checksum?.let(LiteRtSession::clearCache)
                model.asBgRemover()?.checkModel()
            }
        }
        if (selectedModel.value?.name == model.name) selectModel(null)
        updateFlow.emit(Unit)
    }

    override fun cleanup(keepGpuSession: Boolean) {
        if (keepGpuSession && session?.canKeepGpuSession == true) return

        BgRemover.closeAll()
        WatermarkRemoverProcessor.close()
        ScratchRemovalProcessor.close()
        styleTransferProcessor.close()
        optimizationStyleTransferProcessor.close()
        closeSession(keepDepthMap = keepGpuSession)
        System.gc()
    }

    override suspend fun selectModel(
        model: NeuralModel?,
        forced: Boolean,
        forGeneration: Boolean
    ): Boolean = withContext(ioDispatcher) {
        if (isProcessingImage) return@withContext false
        if (!forced && model != null && downloadedModels.value.none { it.name == model.name }) return@withContext false
        if (!forGeneration && model != null && model.name == selectedModel.value?.name) return@withContext false

        cleanup()

        dataStore.edit {
            it[if (forGeneration) GENERATOR_MODEL else SELECTED_MODEL] = model?.name.orEmpty()
        }

        return@withContext true
    }

    override fun closeSession() = closeSession(keepDepthMap = false)

    @Synchronized
    private fun closeSession(keepDepthMap: Boolean) {
        if (!keepDepthMap) depthProcessor.clearCache()
        session?.close()
        session = null
    }

    private fun DiffusionModel.asNeuralModel(): NeuralModel? {
        val model = if (isImported) {
            NeuralModel.Imported(name = "$id.zip", checksum = id).copy(
                title = title,
                type = NeuralModel.Type.DIFFUSION,
                diffusion = this
            )
        } else NeuralModel.entries.find { it.diffusion == this }
        return model?.copy(installedSize = DiffusionModels.occupiedSize(this))
    }

    private suspend fun fetchDownloadedModels(
        onGetFiles: (List<File>) -> Unit
    ) = withContext(ioDispatcher) {
        modelsDir.listFiles().orEmpty().toList().filter {
            it.isFile && !it.name.orEmpty()
                .endsWith(".tmp") && !it.name.isNullOrEmpty() && it.length() > 0
        }.also(onGetFiles).mapNotNull { file ->
            val name = file.name

            val size = file.length()
            if (size <= 0) return@mapNotNull null

            if (
                styleTransferProcessor.isModelFile(name) ||
                optimizationStyleTransferProcessor.isModelFile(name)
            ) return@mapNotNull null

            if (!name.endsWith(".tflite", ignoreCase = true)) return@mapNotNull null

            val model = NeuralModel.find(name) ?: NeuralModel.Imported(
                name = name,
                checksum = HashingType.SHA_256.computeFromReadable(FileReadable(file))
            )
            if (model.isScratchRemoval && !ScratchRemovalProcessor.isDownloaded.value) return@mapNotNull null
            if (model.isWatermarkRemover && !WatermarkRemoverProcessor.isDownloaded.value) return@mapNotNull null
            model.copy(installedSize = size)
        }.let { files ->
            val installed = files + DiffusionModels.downloaded.value.mapNotNull {
                it.asNeuralModel()
            }
            NeuralModel.entries.filter { it.isStyleTransfer }.fold(installed) { models, model ->
                val isDownloaded = if (model.isOptimizationStyleTransfer) {
                    optimizationStyleTransferProcessor.isDownloaded(model)
                } else {
                    styleTransferProcessor.isDownloaded(model)
                }
                if (isDownloaded) {
                    if (models.none { it.name == model.name }) models + model else models
                } else {
                    models.filter { it.name != model.name }
                }
            }
        }
    }

    private val NeuralModel.file: File get() = File(modelsDir, name)

    private fun NeuralModel.asBgRemover(): GenericBackgroundRemover? {
        return BgRemover.getRemover(
            when {
                name.startsWith("u2netp") -> BgRemover.Type.U2NetP
                name.startsWith("u2net") -> BgRemover.Type.U2Net
                name.startsWith("inspyrenet") -> BgRemover.Type.InSPyReNet
                name.startsWith("RMBG_1.4") -> BgRemover.Type.RMBG1_4
                name.startsWith("birefnet_swin_tiny") -> BgRemover.Type.BiRefNetTiny
                name.startsWith("modnet_portrait_matting") -> BgRemover.Type.MODNet
                name.startsWith("isnet") -> BgRemover.Type.ISNet
                name.startsWith("yolo") -> BgRemover.Type.YOLO
                else -> return null
            }
        )
    }

    private suspend fun extractU2NetP() {
        //Extraction from assets
        BgRemover.downloadModel(BgRemover.Type.U2NetP).collect()
    }

    private inline fun <T> processImage(action: () -> T): T = try {
        isProcessingImage = true
        action()
    } catch (e: ContentBlockedException) {
        throw IllegalStateException(getString(R.string.sd_content_blocked), e)
    } finally {
        isProcessingImage = false
    }

}

private val SELECTED_MODEL = stringPreferencesKey("SELECTED_MODEL")
private val GENERATOR_MODEL = stringPreferencesKey("GENERATOR_MODEL")
