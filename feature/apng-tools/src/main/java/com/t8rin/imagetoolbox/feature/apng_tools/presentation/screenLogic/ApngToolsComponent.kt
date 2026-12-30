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

@file:Suppress("FunctionName")

package com.t8rin.imagetoolbox.feature.apng_tools.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.AnimationMergeItem
import com.t8rin.imagetoolbox.core.domain.image.model.AnimationMergeParams
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.model.FileSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenameSelectionData
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.onSuccess
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.DownloadableModelHolder
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.apng_tools.domain.ApngConverter
import com.t8rin.imagetoolbox.feature.apng_tools.domain.ApngParams
import com.t8rin.imagetoolbox.feature.apng_tools.presentation.ApngToolsContent
import com.t8rin.imagetoolbox.feature.apng_tools.presentation.ApngToolsScreen
import com.t8rin.neural_tools.animation.Rife
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onCompletion

class ApngToolsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: ApngToolsScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val fileController: FileController,
    private val filenameCreator: FilenameCreator,
    private val apngConverter: ApngConverter,
    private val shareProvider: ShareProvider,
    defaultDispatchersHolder: DispatchersHolder
) : BaseComponent(defaultDispatchersHolder, componentContext), ScreenComponent {

    val rifeModel = DownloadableModelHolder(componentScope, Rife.model)

    private val _type: MutableState<ApngToolsScreen.Type?> = mutableStateOf(null)
    val type by _type

    private val _isLoading: MutableState<Boolean> = mutableStateOf(false)
    val isLoading by _isLoading

    private val _isLoadingApngImages: MutableState<Boolean> = mutableStateOf(false)
    val isLoadingApngImages by _isLoadingApngImages

    private val _params: MutableState<ApngParams> = mutableStateOf(ApngParams.Default)
    val params by _params

    private val _convertedImageUris: MutableState<List<String>> = mutableStateOf(emptyList())
    val convertedImageUris by _convertedImageUris

    private val _imageFormat: MutableState<ImageFormat> = mutableStateOf(ImageFormat.Png.Lossless)
    val imageFormat by _imageFormat

    private val _imageFrames: MutableState<ImageFrames> = mutableStateOf(ImageFrames.All)
    val imageFrames by _imageFrames

    private val _done: MutableState<Int> = mutableIntStateOf(0)
    val done by _done

    private val _left: MutableState<Int> = mutableIntStateOf(-1)
    val left by _left

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving: Boolean by _isSaving

    private val _jxlQuality: MutableState<Quality.Jxl> = mutableStateOf(Quality.Jxl())
    val jxlQuality by _jxlQuality

    private val _gifQuality: MutableState<Quality.Base> = mutableStateOf(Quality.Base(50))
    val gifQuality by _gifQuality

    private val _webpQuality: MutableState<Quality.Base> = mutableStateOf(Quality.Base())
    val webpQuality by _webpQuality

    private val _mergeParams = mutableStateOf(AnimationMergeParams())
    val mergeParams by _mergeParams

    private val _mergeItems = mutableStateOf<Map<String, AnimationMergeItem>>(emptyMap())

    private var _outputApngUri: String? = null

    init {
        debounce {
            screen.type?.let(::setType)
        }
        componentScope.launch {
            rifeModel.availability.collect {
                if (!rifeModel.isDownloaded && mergeParams.interpolateFrames) {
                    _mergeParams.value = mergeParams.copy(interpolateFrames = false)
                }
            }
        }
    }

    fun setType(type: ApngToolsScreen.Type) {
        when (type) {
            is ApngToolsScreen.Type.ApngToImage -> {
                type.apngUri?.let { setApngUri(it) } ?: _type.update { null }
            }

            is ApngToolsScreen.Type.ImageToApng -> {
                _type.update { type }
            }

            is ApngToolsScreen.Type.ApngToJxl -> {
                _type.update { type }
            }

            is ApngToolsScreen.Type.ApngToGif -> {
                _type.update { type }
            }

            is ApngToolsScreen.Type.ApngToWebp -> {
                _type.update { type }
            }

            is ApngToolsScreen.Type.MergeApng -> {
                _type.update { type }
                _mergeItems.update { current ->
                    type.apngUris.orEmpty().associate { uri ->
                        uri.toString() to (current[uri.toString()]
                            ?: AnimationMergeItem(uri.toString()))
                    }
                }
            }
        }
    }

    fun setImageUris(uris: List<Uri>) {
        clearAll()
        _type.update {
            ApngToolsScreen.Type.ImageToApng(uris)
        }
    }

    private var collectionJob: Job? by smartJob {
        _isLoading.update { false }
    }

    fun setApngUri(uri: Uri) {
        clearAll()
        _type.update {
            ApngToolsScreen.Type.ApngToImage(uri)
        }
        updateApngFrames(ImageFrames.All)
        collectionJob = componentScope.launch {
            _isLoading.update { true }
            _isLoadingApngImages.update { true }
            apngConverter.extractFramesFromApng(
                apngUri = uri.toString(),
                imageFormat = imageFormat,
                quality = params.quality
            ).onCompletion {
                _isLoading.update { false }
                _isLoadingApngImages.update { false }
            }.collect { nextUri ->
                if (isLoading) {
                    _isLoading.update { false }
                }
                _convertedImageUris.update { it + nextUri }
            }
        }
    }

    fun clearAll() {
        collectionJob = null
        _type.update { null }
        _convertedImageUris.update { emptyList() }
        _outputApngUri = null
        savingJob = null
        updateParams(ApngParams.Default)
        _mergeParams.value = AnimationMergeParams()
        _mergeItems.value = emptyMap()
        registerChangesCleared()
    }

    fun updateApngFrames(imageFrames: ImageFrames) {
        _imageFrames.update { imageFrames }
        registerChanges()
    }

    fun clearConvertedImagesSelection() = updateApngFrames(ImageFrames.ManualSelection(emptyList()))

    fun selectAllConvertedImages() = updateApngFrames(ImageFrames.All)

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    fun saveApngTo(uri: Uri) {
        savingJob = trackProgress {
            _isSaving.value = true
            _outputApngUri?.let { apngUri ->
                fileController.transferBytes(
                    fromUri = apngUri,
                    toUri = uri.toString(),
                ).also(::parseFileSaveResult).onSuccess(::registerSave)
            }
            _isSaving.value = false
            _outputApngUri = null
        }
    }

    fun saveBitmaps(
        oneTimeSaveLocationUri: String?,
        onApngSaveResult: (String) -> Unit
    ) {
        _isSaving.value = false
        savingJob = trackProgress {
            _isSaving.value = true
            _left.value = 1
            _done.value = 0
            when (val type = _type.value) {
                is ApngToolsScreen.Type.ApngToImage -> {
                    val selected = (imageFrames as? ImageFrames.ManualSelection)
                        ?.framePositions?.toHashSet()
                    val results = mutableListOf<SaveResult>()
                    type.apngUri?.toString()?.also { apngUri ->
                        _left.value = 0
                        apngConverter.extractFramesFromApng(
                            apngUri = apngUri,
                            imageFormat = imageFormat,
                            quality = params.quality
                        ).onCompletion {
                            parseSaveResults(results.onSuccess(::registerSave))
                        }.collect { uri ->
                            val position = done + 1
                            if (selected == null || position in selected) {
                                imageGetter.getImage(
                                    data = uri,
                                    originalSize = true
                                )?.let { localBitmap ->
                                    val imageInfo = ImageInfo(
                                        imageFormat = imageFormat,
                                        width = localBitmap.width,
                                        height = localBitmap.height
                                    )

                                    results.add(
                                        fileController.save(
                                            saveTarget = ImageSaveTarget(
                                                imageInfo = imageInfo,
                                                originalUri = uri,
                                                sequenceNumber = position,
                                                data = imageCompressor.compressAndTransform(
                                                    image = localBitmap,
                                                    imageInfo = imageInfo.copy(quality = params.quality)
                                                )
                                            ),
                                            keepOriginalMetadata = false,
                                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                                        )
                                    )
                                } ?: results.add(
                                    SaveResult.Error.Exception(Throwable())
                                )
                            }
                            _done.value++
                        }
                    }
                }

                is ApngToolsScreen.Type.ImageToApng -> {
                    _left.value = type.imageUris?.size ?: -1
                    _outputApngUri = type.imageUris?.map { it.toString() }?.let { list ->
                        apngConverter.createApngFromImageUris(
                            imageUris = list,
                            params = params,
                            onProgress = {
                                _done.update { it + 1 }
                            },
                            onFailure = {
                                parseSaveResults(listOf(SaveResult.Error.Exception(it)))
                            }
                        )?.also {
                            onApngSaveResult("APNG_${timestamp()}.png")
                            registerSave()
                        }
                    }
                }

                is ApngToolsScreen.Type.ApngToJxl -> {
                    val results = mutableListOf<SaveResult>()
                    val apngUris = type.apngUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = apngUris.size
                    apngConverter.convertApngToJxl(
                        apngUris = apngUris,
                        quality = jxlQuality
                    ) { uri, jxlBytes ->
                        results.add(
                            fileController.save(
                                saveTarget = JxlSaveTarget(uri, jxlBytes),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            )
                        )
                        _done.update { it + 1 }
                    }

                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is ApngToolsScreen.Type.ApngToGif -> {
                    val results = mutableListOf<SaveResult>()
                    val apngUris = type.apngUris?.map(Uri::toString).orEmpty()

                    _left.value = apngUris.size
                    apngConverter.convertApngToGif(
                        apngUris = apngUris,
                        quality = gifQuality
                    ) { uri, gifBytes ->
                        results.add(
                            fileController.save(
                                saveTarget = GifSaveTarget(uri, gifBytes),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }

                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is ApngToolsScreen.Type.ApngToWebp -> {
                    val results = mutableListOf<SaveResult>()
                    val apngUris = type.apngUris?.map(Uri::toString).orEmpty()

                    _left.value = apngUris.size
                    apngConverter.convertApngToWebp(
                        apngUris = apngUris,
                        quality = webpQuality
                    ) { uri, webpBytes ->
                        results.add(
                            fileController.save(
                                saveTarget = WebpSaveTarget(uri, webpBytes),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }

                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is ApngToolsScreen.Type.MergeApng -> {
                    _left.value = type.apngUris.orEmpty().size
                    val results = mutableListOf<SaveResult>()
                    apngConverter.mergeApngs(
                        items = type.mergeItems(),
                        params = mergeParams,
                        onFailure = { results += SaveResult.Error.Exception(it) },
                        onProgress = {
                            _done.update { it + 1 }
                            updateProgress(done = done, total = left)
                        }
                    )?.let { bytes ->
                        results += fileController.save(
                            saveTarget = FileSaveTarget(
                                originalUri = type.apngUris.orEmpty().first().toString(),
                                filename = mergedApngFilename(),
                                data = bytes,
                                mimeType = MimeType.Apng,
                                extension = "png"
                            ),
                            keepOriginalMetadata = false,
                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                        )
                    }
                    parseSaveResults(results.onSuccess(::registerSave))
                }

                null -> Unit
            }
            _isSaving.value = false
        }
    }

    private fun JxlSaveTarget(
        uri: String,
        jxlBytes: ByteArray
    ): SaveTarget = FileSaveTarget(
        originalUri = uri,
        filename = jxlFilename(uri),
        data = jxlBytes,
        imageFormat = ImageFormat.Jxl.Lossless
    )

    private fun GifSaveTarget(
        uri: String,
        gifBytes: ByteArray
    ): SaveTarget = FileSaveTarget(
        originalUri = uri,
        filename = gifFilename(uri),
        data = gifBytes,
        imageFormat = ImageFormat.Gif
    )

    private fun WebpSaveTarget(
        uri: String,
        webpBytes: ByteArray
    ): SaveTarget = FileSaveTarget(
        originalUri = uri,
        filename = webpFilename(uri),
        data = webpBytes,
        imageFormat = ImageFormat.Webp.Lossless
    )

    private fun jxlFilename(
        uri: String
    ): String = filenameCreator.constructImageFilename(
        ImageSaveTarget(
            imageInfo = ImageInfo(
                imageFormat = ImageFormat.Jxl.Lossless,
                originalUri = uri
            ),
            originalUri = uri,
            sequenceNumber = done + 1,
            metadata = null,
            data = ByteArray(0)
        ),
        forceNotAddSizeInFilename = true
    )

    private fun gifFilename(uri: String): String = filenameCreator.constructImageFilename(
        ImageSaveTarget(
            imageInfo = ImageInfo(
                imageFormat = ImageFormat.Gif,
                originalUri = uri
            ),
            originalUri = uri,
            sequenceNumber = done + 1,
            metadata = null,
            data = ByteArray(0)
        ),
        forceNotAddSizeInFilename = true
    )

    private fun webpFilename(uri: String): String = filenameCreator.constructImageFilename(
        ImageSaveTarget(
            imageInfo = ImageInfo(
                imageFormat = ImageFormat.Webp.Lossless,
                originalUri = uri
            ),
            originalUri = uri,
            sequenceNumber = done + 1,
            metadata = null,
            data = ByteArray(0)
        ),
        forceNotAddSizeInFilename = true
    )

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _isSaving.value = false
    }

    fun reorderImageUris(uris: List<Uri>?) {
        if (type is ApngToolsScreen.Type.ImageToApng) {
            _type.update {
                ApngToolsScreen.Type.ImageToApng(uris)
            }
        }
        registerChanges()
    }

    fun addImageToUris(uris: List<Uri>) {
        val type = _type.value
        if (type is ApngToolsScreen.Type.ImageToApng) {
            _type.update {
                val newUris = type.imageUris?.plus(uris)?.toSet()?.toList()

                ApngToolsScreen.Type.ImageToApng(newUris)
            }
        }
        registerChanges()
    }

    fun removeImageAt(index: Int) {
        val type = _type.value
        if (type is ApngToolsScreen.Type.ImageToApng) {
            _type.update {
                val newUris = type.imageUris?.toMutableList()?.apply {
                    removeAt(index)
                }

                ApngToolsScreen.Type.ImageToApng(newUris)
            }
        }
        registerChanges()
    }

    fun reorderMergeUris(uris: List<Uri>) {
        _type.update { ApngToolsScreen.Type.MergeApng(uris) }
        registerChanges()
    }

    fun addMergeUris(uris: List<Uri>) {
        val current = (type as? ApngToolsScreen.Type.MergeApng)?.apngUris.orEmpty()
        setType(ApngToolsScreen.Type.MergeApng((current + uris).distinct()))
        registerChanges()
    }

    fun removeMergeUriAt(index: Int) {
        val current = (type as? ApngToolsScreen.Type.MergeApng)?.apngUris.orEmpty()
        setType(ApngToolsScreen.Type.MergeApng(current.toMutableList().apply { removeAt(index) }))
        registerChanges()
    }

    fun mergeItem(uri: Uri): AnimationMergeItem =
        _mergeItems.value[uri.toString()] ?: AnimationMergeItem(uri.toString())

    fun updateMergeItem(uri: Uri, reverse: Boolean?, boomerang: Boolean?) {
        _mergeItems.update { items ->
            val item = items[uri.toString()] ?: AnimationMergeItem(uri.toString())
            items + (uri.toString() to item.copy(
                reverse = reverse ?: item.reverse,
                boomerang = boomerang ?: item.boomerang
            ))
        }
        registerChanges()
    }

    fun updateMergeParams(params: AnimationMergeParams) {
        _mergeParams.value = params
        registerChanges()
    }

    fun setImageFormat(imageFormat: ImageFormat) {
        _imageFormat.update { imageFormat }
        registerChanges()
    }

    fun getFilenameSelectionData(): FilenameSelectionData? = when (val type = type) {
        is ApngToolsScreen.Type.ApngToImage -> imageFormat
            .takeIf {
                imageFrames.getFramePositions(convertedImageUris.size).size == 1
            }
            ?.let {
                FilenameSelectionData(
                    mimeType = it.mimeType,
                    extension = it.extension
                )
            }

        is ApngToolsScreen.Type.ApngToJxl -> FilenameSelectionData(
            mimeType = MimeType.Jxl,
            extension = "jxl"
        ).takeIf { type.apngUris?.size == 1 }

        is ApngToolsScreen.Type.ApngToGif -> FilenameSelectionData(
            mimeType = MimeType.Gif,
            extension = "gif"
        ).takeIf { type.apngUris?.size == 1 }

        is ApngToolsScreen.Type.ApngToWebp -> FilenameSelectionData(
            mimeType = MimeType.Webp,
            extension = "webp"
        ).takeIf { type.apngUris?.size == 1 }

        is ApngToolsScreen.Type.MergeApng -> FilenameSelectionData(
            mimeType = MimeType.Apng,
            extension = "png"
        )

        else -> null
    }

    fun setQuality(quality: Quality) {
        updateParams(params.copy(quality = quality))
    }

    fun updateParams(params: ApngParams) {
        _params.update { params }
        registerChanges()
    }

    fun performSharing() {
        cacheImages { uris ->
            if (uris.isEmpty()) return@cacheImages
            componentScope.launch {
                shareProvider.shareUris(uris.map(Uri::toString))
                AppToastHost.showConfetti()
            }
        }
    }

    fun setJxlQuality(quality: Quality) {
        _jxlQuality.update {
            (quality as? Quality.Jxl) ?: Quality.Jxl()
        }
        registerChanges()
    }

    fun setGifQuality(quality: Quality) {
        _gifQuality.update {
            (quality as? Quality.Base) ?: Quality.Base(50)
        }
        registerChanges()
    }

    fun setWebpQuality(quality: Quality) {
        _webpQuality.update {
            (quality as? Quality.Base) ?: Quality.Base()
        }
        registerChanges()
    }

    fun cacheImages(
        onComplete: (List<Uri>) -> Unit
    ) {
        _isSaving.value = false
        savingJob?.cancel()
        savingJob = trackProgress {
            _isSaving.value = true
            _left.value = 1
            _done.value = 0
            when (val type = _type.value) {
                is ApngToolsScreen.Type.ApngToImage -> {
                    _left.value = -1
                    val uris = imageFrames.selectFrom(convertedImageUris)
                    onComplete(uris.map { it.toUri() })
                }

                is ApngToolsScreen.Type.ImageToApng -> {
                    _left.value = type.imageUris?.size ?: -1
                    type.imageUris?.map { it.toString() }?.let { list ->
                        apngConverter.createApngFromImageUris(
                            imageUris = list,
                            params = params,
                            onProgress = {
                                _done.update { it + 1 }
                                updateProgress(
                                    done = done,
                                    total = left
                                )
                            },
                            onFailure = AppToastHost::showFailureToast
                        )?.also { uri ->
                            onComplete(listOf(uri.toUri()))
                        }
                    }
                }

                is ApngToolsScreen.Type.ApngToJxl -> {
                    val results = mutableListOf<String?>()
                    val apngUris = type.apngUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = apngUris.size
                    apngConverter.convertApngToJxl(
                        apngUris = apngUris,
                        quality = jxlQuality
                    ) { uri, jxlBytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = jxlBytes,
                                filename = jxlFilename(uri)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    onComplete(results.mapNotNull { it?.toUri() })
                }

                is ApngToolsScreen.Type.ApngToGif -> {
                    val results = mutableListOf<String?>()
                    val apngUris = type.apngUris?.map(Uri::toString).orEmpty()

                    _left.value = apngUris.size
                    apngConverter.convertApngToGif(
                        apngUris = apngUris,
                        quality = gifQuality
                    ) { uri, gifBytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = gifBytes,
                                filename = gifFilename(uri)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }

                    onComplete(results.mapNotNull { it?.toUri() })
                }

                is ApngToolsScreen.Type.ApngToWebp -> {
                    val results = mutableListOf<String?>()
                    val apngUris = type.apngUris?.map(Uri::toString).orEmpty()

                    _left.value = apngUris.size
                    apngConverter.convertApngToWebp(
                        apngUris = apngUris,
                        quality = webpQuality
                    ) { uri, webpBytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = webpBytes,
                                filename = webpFilename(uri)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }

                    onComplete(results.mapNotNull { it?.toUri() })
                }

                is ApngToolsScreen.Type.MergeApng -> {
                    _left.value = type.apngUris.orEmpty().size
                    apngConverter.mergeApngs(
                        items = type.mergeItems(),
                        params = mergeParams,
                        onFailure = AppToastHost::showFailureToast,
                        onProgress = {
                            _done.update { it + 1 }
                            updateProgress(done = done, total = left)
                        }
                    )?.let { bytes ->
                        shareProvider.cacheByteArray(
                            byteArray = bytes,
                            filename = mergedApngFilename()
                        )?.toUri()?.let { onComplete(listOf(it)) }
                    }
                }

                null -> Unit
            }
            _isSaving.value = false
        }
    }

    val canSave: Boolean
        get() = when (val type = type) {
            is ApngToolsScreen.Type.ApngToGif -> type.apngUris.orEmpty().isNotEmpty()
            is ApngToolsScreen.Type.ApngToJxl -> type.apngUris.orEmpty().isNotEmpty()
            is ApngToolsScreen.Type.ApngToWebp -> type.apngUris.orEmpty().isNotEmpty()
            is ApngToolsScreen.Type.MergeApng -> type.apngUris.orEmpty().size >= mergeParams.minClipCount
            is ApngToolsScreen.Type.ImageToApng -> type.imageUris.orEmpty().isNotEmpty()
            is ApngToolsScreen.Type.ApngToImage -> (imageFrames == ImageFrames.All)
                .or((imageFrames as? ImageFrames.ManualSelection)?.framePositions?.isNotEmpty() == true)

            null -> false
        }

    private fun ApngToolsScreen.Type.MergeApng.mergeItems(): List<AnimationMergeItem> =
        apngUris.orEmpty().map(::mergeItem)

    private fun mergedApngFilename(): String = "Merged_APNG_${timestamp()}.png"

    override fun assistantContext() =
        ApngToolsScreen(type).assistantContext(
            when (val type = type) {
                is ApngToolsScreen.Type.ApngToImage -> listOfNotNull(type.apngUri)
                is ApngToolsScreen.Type.ImageToApng -> type.imageUris.orEmpty()
                is ApngToolsScreen.Type.ApngToJxl -> type.apngUris.orEmpty()
                is ApngToolsScreen.Type.ApngToGif -> type.apngUris.orEmpty()
                is ApngToolsScreen.Type.ApngToWebp -> type.apngUris.orEmpty()
                is ApngToolsScreen.Type.MergeApng -> type.apngUris.orEmpty()
                null -> emptyList()
            },
            "mode" to type?.title?.let(appContext::getString),
            "imageFormat" to imageFormat.title,
            "isSaving" to isSaving
        )

    @Composable
    override fun Content() = ApngToolsContent(this)
}
