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

package com.t8rin.imagetoolbox.feature.gif_tools.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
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
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifConverter
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifMergeItem
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifMergeParams
import com.t8rin.imagetoolbox.feature.gif_tools.domain.GifParams
import com.t8rin.imagetoolbox.feature.gif_tools.presentation.GifToolsContent
import com.t8rin.imagetoolbox.feature.gif_tools.presentation.GifToolsScreen
import com.t8rin.neural_tools.animation.Rife
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onCompletion

class GifToolsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: GifToolsScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val fileController: FileController,
    private val filenameCreator: FilenameCreator,
    private val gifConverter: GifConverter,
    private val shareProvider: ShareProvider,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    val rifeModel = DownloadableModelHolder(componentScope, Rife.model)

    private val _type: MutableState<GifToolsScreen.Type?> = mutableStateOf(null)
    val type by _type

    private val _isLoading: MutableState<Boolean> = mutableStateOf(false)
    val isLoading by _isLoading

    private val _isLoadingGifImages: MutableState<Boolean> = mutableStateOf(false)
    val isLoadingGifImages by _isLoadingGifImages

    private val _params: MutableState<GifParams> = mutableStateOf(GifParams.Default)
    val params by _params

    private val _mergeParams: MutableState<GifMergeParams> = mutableStateOf(GifMergeParams())
    val mergeParams by _mergeParams

    private val _mergeItems: MutableState<Map<String, GifMergeItem>> = mutableStateOf(emptyMap())

    private val _convertedImageUris: MutableState<List<String>> = mutableStateOf(emptyList())
    val convertedImageUris by _convertedImageUris

    private val _imageFormat: MutableState<ImageFormat> = mutableStateOf(ImageFormat.Default)
    val imageFormat by _imageFormat

    private val _imageFrames: MutableState<ImageFrames> = mutableStateOf(ImageFrames.All)
    val gifFrames by _imageFrames

    private val _done: MutableState<Int> = mutableIntStateOf(0)
    val done by _done

    private val _left: MutableState<Int> = mutableIntStateOf(-1)
    val left by _left

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving: Boolean by _isSaving

    private val _jxlQuality: MutableState<Quality.Jxl> = mutableStateOf(Quality.Jxl())
    val jxlQuality by _jxlQuality

    private val _webpQuality: MutableState<Quality.Base> = mutableStateOf(Quality.Base())
    val webpQuality by _webpQuality

    init {
        debounce {
            screen.type?.let(::setType)
        }
        componentScope.launch {
            rifeModel.availability.collect {
                if (!rifeModel.isDownloaded) {
                    if (params.interpolateFrames) _params.value =
                        params.copy(interpolateFrames = false)
                    if (mergeParams.interpolateFrames) {
                        _mergeParams.value = mergeParams.copy(interpolateFrames = false)
                    }
                }
            }
        }
    }

    fun setType(type: GifToolsScreen.Type) {
        when (type) {
            is GifToolsScreen.Type.MergeGif -> {
                _type.update { type }
                _mergeItems.update { current ->
                    type.gifUris.orEmpty().associate { uri ->
                        uri.toString() to (current[uri.toString()] ?: GifMergeItem(uri.toString()))
                    }
                }
            }

            is GifToolsScreen.Type.GifToImage -> {
                type.gifUri?.let { setGifUri(it) } ?: _type.update { null }
            }

            is GifToolsScreen.Type.ImageToGif -> {
                _type.update { type }
            }

            is GifToolsScreen.Type.GifToApng -> {
                _type.update { type }
            }

            is GifToolsScreen.Type.GifToJxl -> {
                _type.update { type }
            }

            is GifToolsScreen.Type.GifToWebp -> {
                _type.update { type }
            }
        }
    }

    fun setImageUris(uris: List<Uri>) {
        resetState()
        _type.update {
            GifToolsScreen.Type.ImageToGif(uris)
        }
    }

    private var collectionJob: Job? by smartJob {
        _isLoading.update { false }
    }

    fun setGifUri(uri: Uri) {
        resetState()
        _type.update {
            GifToolsScreen.Type.GifToImage(uri)
        }
        updateGifFrames(ImageFrames.All)

        collectionJob = componentScope.launch {
            _isLoading.update { true }
            _isLoadingGifImages.update { true }
            gifConverter.extractFramesFromGif(
                gifUri = uri.toString(),
                imageFormat = imageFormat,
                imageFrames = ImageFrames.All,
                quality = params.quality
            ).onCompletion {
                _isLoading.update { false }
                _isLoadingGifImages.update { false }
            }.collect { nextUri ->
                if (isLoading) {
                    _isLoading.update { false }
                }
                _convertedImageUris.update { it + nextUri }
            }
        }
    }

    override fun resetState() {
        collectionJob?.cancel()
        collectionJob = null
        _type.update { null }
        _convertedImageUris.update { emptyList() }
        _mergeItems.update { emptyMap() }
        _mergeParams.update { GifMergeParams() }
        savingJob?.cancel()
        savingJob = null
        updateParams(GifParams.Default)
        registerChangesCleared()
    }

    fun updateGifFrames(imageFrames: ImageFrames) {
        _imageFrames.update { imageFrames }
        registerChanges()
    }

    fun clearConvertedImagesSelection() = updateGifFrames(ImageFrames.ManualSelection(emptyList()))

    fun selectAllConvertedImages() = updateGifFrames(ImageFrames.All)

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    fun createTargetFilename(): String = "GIF_${timestamp()}.gif"

    fun saveGifTo(uri: Uri) {
        savingJob = trackProgress {
            _isSaving.value = true
            _done.value = 0
            val progress = {
                _done.update { it + 1 }
                updateProgress(done = done, total = left)
            }
            val failure: (Throwable) -> Unit = {
                parseSaveResults(listOf(SaveResult.Error.Exception(it)))
            }
            val gifUri = when (val type = type) {
                is GifToolsScreen.Type.ImageToGif -> {
                    val imageUris = type.imageUris.orEmpty().map(Uri::toString)
                    _left.value = imageUris.size
                    gifConverter.createGifFromImageUris(
                        imageUris = imageUris,
                        params = params,
                        onProgress = progress,
                        onFailure = failure
                    )
                }

                is GifToolsScreen.Type.MergeGif -> {
                    val items = type.mergeItems()
                    _left.value = items.size
                    gifConverter.mergeGifs(
                        items = items,
                        params = mergeParams,
                        onProgress = progress,
                        onFailure = failure
                    )
                }

                else -> null
            }
            gifUri?.let {
                fileController.transferBytes(
                    fromUri = it,
                    toUri = uri.toString()
                ).also(::parseFileSaveResult).onSuccess(::registerSave)
            }
            _isSaving.value = false
        }
    }

    fun saveBitmaps(
        oneTimeSaveLocationUri: String?
    ) {
        savingJob = trackProgress {
            _isSaving.value = true
            _left.value = 1
            _done.value = 0
            when (val type = _type.value) {
                is GifToolsScreen.Type.MergeGif -> Unit

                is GifToolsScreen.Type.GifToImage -> {
                    val results = mutableListOf<SaveResult>()
                    type.gifUri?.toString()?.also { gifUri ->
                        gifConverter.extractFramesFromGif(
                            gifUri = gifUri,
                            imageFormat = imageFormat,
                            imageFrames = gifFrames,
                            quality = params.quality,
                            onGetFramesCount = {
                                if (it == 0) {
                                    _isSaving.value = false
                                    savingJob?.cancel()
                                    parseSaveResults(
                                        listOf(SaveResult.Error.MissingPermissions)
                                    )
                                }
                                _left.value = gifFrames.getFramePositions(it).size
                                updateProgress(
                                    done = done,
                                    total = left
                                )
                            }
                        ).onCompletion {
                            parseSaveResults(results.onSuccess(::registerSave))
                        }.collect { uri ->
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
                                            sequenceNumber = _done.value + 1,
                                            data = imageCompressor.compressAndTransform(
                                                image = localBitmap,
                                                imageInfo = ImageInfo(
                                                    imageFormat = imageFormat,
                                                    quality = params.quality,
                                                    width = localBitmap.width,
                                                    height = localBitmap.height
                                                )
                                            )
                                        ),
                                        keepOriginalMetadata = false,
                                        oneTimeSaveLocationUri = oneTimeSaveLocationUri
                                    )
                                )
                            } ?: results.add(
                                SaveResult.Error.Exception(Throwable())
                            )
                            _done.value++
                            updateProgress(
                                done = done,
                                total = left
                            )
                        }
                    }
                }

                is GifToolsScreen.Type.ImageToGif -> Unit

                is GifToolsScreen.Type.GifToApng -> {
                    val results = mutableListOf<SaveResult>()
                    val gifUris = type.gifUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = gifUris.size
                    gifConverter.convertGifToApng(
                        gifUris = gifUris
                    ) { uri, apngBytes ->
                        results.add(
                            fileController.save(
                                saveTarget = ApngSaveTarget(uri, apngBytes),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is GifToolsScreen.Type.GifToJxl -> {
                    val results = mutableListOf<SaveResult>()
                    val gifUris = type.gifUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = gifUris.size
                    gifConverter.convertGifToJxl(
                        gifUris = gifUris,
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
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is GifToolsScreen.Type.GifToWebp -> {
                    val results = mutableListOf<SaveResult>()
                    val gifUris = type.gifUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = gifUris.size
                    gifConverter.convertGifToWebp(
                        gifUris = gifUris,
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
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    parseSaveResults(results.onSuccess(::registerSave))
                }

                null -> Unit
            }
            _isSaving.value = false
        }
    }

    private fun ApngSaveTarget(
        uri: String,
        apngBytes: ByteArray
    ): SaveTarget = FileSaveTarget(
        originalUri = uri,
        filename = apngFilename(uri),
        data = apngBytes,
        imageFormat = ImageFormat.Png.Lossless
    )

    private fun JxlSaveTarget(
        uri: String,
        jxlBytes: ByteArray
    ): SaveTarget = FileSaveTarget(
        originalUri = uri,
        filename = jxlFilename(uri),
        data = jxlBytes,
        imageFormat = ImageFormat.Jxl.Lossless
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

    private fun webpFilename(
        uri: String
    ): String = filenameCreator.constructImageFilename(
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

    private fun apngFilename(
        uri: String
    ): String = filenameCreator.constructImageFilename(
        ImageSaveTarget(
            imageInfo = ImageInfo(
                imageFormat = ImageFormat.Png.Lossless,
                originalUri = uri
            ),
            originalUri = uri,
            sequenceNumber = done + 1,
            metadata = null,
            data = ByteArray(0)
        ),
        forceNotAddSizeInFilename = true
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

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _isSaving.value = false
    }

    fun reorderImageUris(uris: List<Uri>?) {
        if (type is GifToolsScreen.Type.ImageToGif) {
            _type.update {
                GifToolsScreen.Type.ImageToGif(uris)
            }
            registerChanges()
        }
    }

    fun reorderMergeUris(uris: List<Uri>) {
        if (type is GifToolsScreen.Type.MergeGif) {
            _type.update { GifToolsScreen.Type.MergeGif(uris) }
            registerChanges()
        }
    }

    fun addMergeUris(uris: List<Uri>) {
        val type = type as? GifToolsScreen.Type.MergeGif ?: return
        setType(
            GifToolsScreen.Type.MergeGif(
                type.gifUris.orEmpty().plus(uris).distinct()
            )
        )
        registerChanges()
    }

    fun removeMergeUriAt(index: Int) {
        val type = type as? GifToolsScreen.Type.MergeGif ?: return
        setType(
            GifToolsScreen.Type.MergeGif(
                type.gifUris.orEmpty().toMutableList().apply { removeAt(index) }
            )
        )
        registerChanges()
    }

    fun updateMergeItem(uri: Uri, reverse: Boolean? = null, boomerang: Boolean? = null) {
        _mergeItems.update { items ->
            val key = uri.toString()
            val item = items[key] ?: GifMergeItem(key)
            items + (key to item.copy(
                reverse = reverse ?: item.reverse,
                boomerang = boomerang ?: item.boomerang
            ))
        }
        registerChanges()
    }

    fun mergeItem(uri: Uri): GifMergeItem =
        _mergeItems.value[uri.toString()] ?: GifMergeItem(uri.toString())

    fun updateMergeParams(params: GifMergeParams) {
        _mergeParams.update { params }
        registerChanges()
    }

    fun addImageToUris(uris: List<Uri>) {
        val type = _type.value
        if (type is GifToolsScreen.Type.ImageToGif) {
            _type.update {
                val newUris = type.imageUris?.plus(uris)?.toSet()?.toList()

                GifToolsScreen.Type.ImageToGif(newUris)
            }
            registerChanges()
        }
    }

    fun removeImageAt(index: Int) {
        val type = _type.value
        if (type is GifToolsScreen.Type.ImageToGif) {
            _type.update {
                val newUris = type.imageUris?.toMutableList()?.apply {
                    removeAt(index)
                }

                GifToolsScreen.Type.ImageToGif(newUris)
            }
            registerChanges()
        }
    }

    fun setImageFormat(imageFormat: ImageFormat) {
        _imageFormat.update { imageFormat }
        registerChanges()
    }

    fun getFilenameSelectionData(): FilenameSelectionData? = when (val type = type) {
        is GifToolsScreen.Type.GifToImage -> imageFormat
            .takeIf {
                gifFrames.getFramePositions(convertedImageUris.size).size == 1
            }
            ?.let {
                FilenameSelectionData(
                    mimeType = it.mimeType,
                    extension = it.extension
                )
            }

        is GifToolsScreen.Type.GifToJxl -> FilenameSelectionData(
            mimeType = MimeType.Jxl,
            extension = "jxl"
        ).takeIf { type.gifUris?.size == 1 }

        is GifToolsScreen.Type.GifToApng -> FilenameSelectionData(
            mimeType = MimeType.Apng,
            extension = "png"
        ).takeIf { type.gifUris?.size == 1 }

        is GifToolsScreen.Type.GifToWebp -> FilenameSelectionData(
            mimeType = MimeType.Webp,
            extension = "webp"
        ).takeIf { type.gifUris?.size == 1 }

        else -> null
    }

    fun setQuality(quality: Quality) {
        updateParams(params.copy(quality = quality))
    }

    fun updateParams(params: GifParams) {
        _params.update { params }
        registerChanges()
    }

    val selectedImageUris: List<String>
        get() = gifFrames.selectFrom(convertedImageUris)

    fun performSharing() {
        savingJob = trackProgress {
            _isSaving.value = true
            _left.value = 1
            _done.value = 0
            when (val type = _type.value) {
                is GifToolsScreen.Type.MergeGif -> {
                    val items = type.mergeItems()
                    _left.value = items.size
                    gifConverter.mergeGifs(
                        items = items,
                        params = mergeParams,
                        onProgress = {
                            _done.update { it + 1 }
                            updateProgress(done = done, total = left)
                        },
                        onFailure = AppToastHost::showFailureToast
                    )?.also { uri ->
                        shareProvider.shareUri(
                            uri = uri,
                            type = ImageFormat.Gif.mimeType,
                            onComplete = AppToastHost::showConfetti
                        )
                    }
                }

                is GifToolsScreen.Type.GifToImage -> {
                    _left.value = -1
                    val uris = selectedImageUris
                    if (uris.isNotEmpty()) {
                        shareProvider.shareUris(uris)
                        AppToastHost.showConfetti()
                    }
                }

                is GifToolsScreen.Type.ImageToGif -> {
                    _left.value = type.imageUris?.size ?: -1
                    type.imageUris?.map { it.toString() }?.let { list ->
                        gifConverter.createGifFromImageUris(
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
                            shareProvider.shareUri(
                                uri = uri,
                                type = ImageFormat.Gif.mimeType,
                                onComplete = AppToastHost::showConfetti
                            )
                        }
                    }
                }

                is GifToolsScreen.Type.GifToApng -> {
                    val results = mutableListOf<String?>()
                    val gifUris = type.gifUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = gifUris.size
                    gifConverter.convertGifToApng(
                        gifUris = gifUris
                    ) { uri, apngBytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = apngBytes,
                                filename = apngFilename(uri)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    shareProvider.shareUris(results.filterNotNull())
                }

                is GifToolsScreen.Type.GifToJxl -> {
                    val results = mutableListOf<String?>()
                    val gifUris = type.gifUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = gifUris.size
                    gifConverter.convertGifToJxl(
                        gifUris = gifUris,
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

                    shareProvider.shareUris(results.filterNotNull())
                }

                is GifToolsScreen.Type.GifToWebp -> {
                    val results = mutableListOf<String?>()
                    val gifUris = type.gifUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = gifUris.size
                    gifConverter.convertGifToWebp(
                        gifUris = gifUris,
                        quality = webpQuality
                    ) { uri, webpBytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = webpBytes,
                                filename = webpFilename(uri)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    shareProvider.shareUris(results.filterNotNull())
                }

                null -> Unit
            }
            _isSaving.value = false
        }
    }

    fun setJxlQuality(quality: Quality) {
        _jxlQuality.update {
            (quality as? Quality.Jxl) ?: Quality.Jxl()
        }
        registerChanges()
    }

    fun setWebpQuality(quality: Quality) {
        _webpQuality.update {
            (quality as? Quality.Base) ?: Quality.Base()
        }
        registerChanges()
    }

    private fun GifToolsScreen.Type.MergeGif.mergeItems(): List<GifMergeItem> =
        gifUris.orEmpty().map { mergeItem(it) }

    override fun assistantContext() =
        GifToolsScreen(type).assistantContext(
            when (val type = type) {
                is GifToolsScreen.Type.GifToImage -> listOfNotNull(type.gifUri)
                is GifToolsScreen.Type.MergeGif -> type.gifUris.orEmpty()
                is GifToolsScreen.Type.ImageToGif -> type.imageUris.orEmpty()
                is GifToolsScreen.Type.GifToJxl -> type.gifUris.orEmpty()
                is GifToolsScreen.Type.GifToApng -> type.gifUris.orEmpty()
                is GifToolsScreen.Type.GifToWebp -> type.gifUris.orEmpty()
                null -> emptyList()
            },
            "mode" to type?.title?.let(appContext::getString),
            "imageFormat" to imageFormat.title,
            "isSaving" to isSaving
        )

    @Composable
    override fun Content() = GifToolsContent(this)

}