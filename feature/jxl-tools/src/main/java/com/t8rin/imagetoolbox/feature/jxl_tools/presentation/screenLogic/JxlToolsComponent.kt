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

package com.t8rin.imagetoolbox.feature.jxl_tools.presentation.screenLogic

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
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileReplace
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.jxl_tools.domain.AnimatedJxlParams
import com.t8rin.imagetoolbox.feature.jxl_tools.domain.JxlConverter
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.JxlToolsContent
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.JxlToolsScreen
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.onCompletion

class JxlToolsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: JxlToolsScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val jxlConverter: JxlConverter,
    private val fileController: FileController,
    private val filenameCreator: FilenameCreator,
    private val shareProvider: ShareProvider,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val settingsProvider: SettingsProvider,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    init {
        debounce {
            screen.type?.let(::setType)
        }
    }

    private val filenameBehavior get() = settingsProvider.settingsState.value.filenameBehavior

    private val _type: MutableState<JxlToolsScreen.Type?> = mutableStateOf(null)
    val type by _type

    private val _isLoading: MutableState<Boolean> = mutableStateOf(false)
    val isLoading by _isLoading

    private val _done: MutableState<Int> = mutableIntStateOf(0)
    val done by _done

    private val _left: MutableState<Int> = mutableIntStateOf(-1)
    val left by _left

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving: Boolean by _isSaving

    private val _imageFormat: MutableState<ImageFormat> = mutableStateOf(ImageFormat.Png.Lossless)
    val imageFormat by _imageFormat

    private val _imageFrames: MutableState<ImageFrames> = mutableStateOf(ImageFrames.All)
    val imageFrames by _imageFrames

    private val _isLoadingJxlImages: MutableState<Boolean> = mutableStateOf(false)
    val isLoadingJxlImages by _isLoadingJxlImages

    private val _params: MutableState<AnimatedJxlParams> = mutableStateOf(AnimatedJxlParams.Default)
    val params by _params

    private val _gifQuality: MutableState<Quality.Base> = mutableStateOf(Quality.Base(50))
    val gifQuality by _gifQuality

    private val _webpQuality: MutableState<Quality.Base> = mutableStateOf(Quality.Base())
    val webpQuality by _webpQuality

    private val _mergeParams = mutableStateOf(
        AnimationMergeParams(quality = Quality.Jxl())
    )
    val mergeParams by _mergeParams

    private val _mergeItems = mutableStateOf<Map<String, AnimationMergeItem>>(emptyMap())

    private val _convertedImageUris: MutableState<List<String>> = mutableStateOf(emptyList())
    val convertedImageUris by _convertedImageUris

    fun setType(
        type: JxlToolsScreen.Type?
    ) {
        when (type) {
            is JxlToolsScreen.Type.JpegToJxl -> {
                if (!type.jpegImageUris.isNullOrEmpty()) _type.update { type }
                else _type.update { null }
            }

            is JxlToolsScreen.Type.JxlToJpeg -> {
                if (!type.jxlImageUris.isNullOrEmpty()) _type.update { type }
                else _type.update { null }
            }

            is JxlToolsScreen.Type.JxlToImage -> {
                type.jxlUri?.let(::setJxlUri) ?: _type.update { null }
            }

            is JxlToolsScreen.Type.JxlToGif -> {
                if (!type.jxlUris.isNullOrEmpty()) _type.update { type }
                else _type.update { null }
            }

            is JxlToolsScreen.Type.JxlToApng -> {
                if (!type.jxlUris.isNullOrEmpty()) _type.update { type }
                else _type.update { null }
            }

            is JxlToolsScreen.Type.JxlToWebp -> {
                if (!type.jxlUris.isNullOrEmpty()) _type.update { type }
                else _type.update { null }
            }

            is JxlToolsScreen.Type.MergeJxl -> {
                if (!type.jxlUris.isNullOrEmpty()) {
                    _type.update { type }
                    _mergeItems.update { current ->
                        type.jxlUris.orEmpty().associate { uri ->
                            uri.toString() to (current[uri.toString()]
                                ?: AnimationMergeItem(uri.toString()))
                        }
                    }
                } else _type.update { null }
            }

            else -> _type.update { type }
        }
        registerChanges()
        if (_type.value == null) {
            clearAll()
        } else if (!_type.value!!::class.isInstance(type)) {
            clearAll()
        }
    }

    private var collectionJob: Job? by smartJob {
        _isLoading.update { false }
    }

    private fun setJxlUri(uri: Uri) {
        clearAll()
        _type.update {
            JxlToolsScreen.Type.JxlToImage(uri)
        }
        updateJxlFrames(ImageFrames.All)
        collectionJob = componentScope.launch {
            _isLoading.update { true }
            _isLoadingJxlImages.update { true }
            jxlConverter.extractFramesFromJxl(
                jxlUri = uri.toString(),
                imageFormat = imageFormat,
                quality = params.quality,
                imageFrames = imageFrames,
                onFailure = AppToastHost::showFailureToast
            ).onCompletion {
                _isLoading.update { false }
                _isLoadingJxlImages.update { false }
            }.collect { nextUri ->
                if (isLoading) {
                    _isLoading.update { false }
                }
                _convertedImageUris.update { it + nextUri }
            }
        }
    }

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    fun save(
        oneTimeSaveLocationUri: String?
    ) {
        if (filenameBehavior is FilenameBehavior.Overwrite && _type.value?.isOverwriteBlocked == true) {
            AppToastHost.showToast(
                message = R.string.cannot_change_image_format,
                icon = Icons.Outlined.FileReplace
            )
            return
        }

        savingJob = trackProgress {
            _isSaving.value = true
            _left.value = 1
            _done.value = 0
            when (val type = _type.value) {
                is JxlToolsScreen.Type.JpegToJxl -> {
                    val results = mutableListOf<SaveResult>()
                    val jpegUris = type.jpegImageUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = jpegUris.size
                    jxlConverter.jpegToJxl(
                        jpegUris = jpegUris,
                        onFailure = {
                            results.add(SaveResult.Error.Exception(it))
                        }
                    ) { uri, jxlBytes ->
                        results.add(
                            fileController.save(
                                saveTarget = fileSaveTarget(
                                    uri = uri,
                                    bytes = jxlBytes,
                                    format = ImageFormat.Jxl.Lossless,
                                    preserveBytes = true
                                ),
                                keepOriginalMetadata = false,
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

                is JxlToolsScreen.Type.JxlToJpeg -> {
                    val results = mutableListOf<SaveResult>()
                    val jxlUris = type.jxlImageUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = jxlUris.size
                    jxlConverter.jxlToJpeg(
                        jxlUris = jxlUris,
                        onFailure = {
                            results.add(SaveResult.Error.Exception(it))
                        }
                    ) { uri, jpegBytes ->
                        results.add(
                            fileController.save(
                                saveTarget = fileSaveTarget(
                                    uri = uri,
                                    bytes = jpegBytes,
                                    format = ImageFormat.Jpg,
                                    preserveBytes = true
                                ),
                                keepOriginalMetadata = false,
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

                is JxlToolsScreen.Type.JxlToImage -> {
                    val results = mutableListOf<SaveResult>()
                    type.jxlUri?.toString()?.also { jxlUri ->
                        _left.value = 0
                        jxlConverter.extractFramesFromJxl(
                            jxlUri = jxlUri,
                            imageFormat = imageFormat,
                            quality = params.quality,
                            imageFrames = imageFrames,
                            onFailure = {
                                results.add(SaveResult.Error.Exception(it))
                            },
                            onGetFramesCount = {
                                if (it == 0) {
                                    _isSaving.value = false
                                    savingJob?.cancel()
                                    parseSaveResults(
                                        listOf(SaveResult.Error.MissingPermissions)
                                    )
                                }
                                _left.value = imageFrames.getFramePositions(it).size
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
                                        oneTimeSaveLocationUri = oneTimeSaveLocationUri,
                                        allowOverwrite = false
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

                is JxlToolsScreen.Type.ImageToJxl -> {
                    _left.value = type.imageUris?.size ?: -1
                    type.imageUris?.map { it.toString() }?.let { list ->
                        jxlConverter.createJxlAnimation(
                            imageUris = list,
                            params = params,
                            onProgress = {
                                _done.update { it + 1 }
                                updateProgress(
                                    done = done,
                                    total = left
                                )
                            },
                            onFailure = {
                                parseSaveResults(
                                    listOf(
                                        SaveResult.Error.Exception(it)
                                    )
                                )
                            },
                        )?.also { jxlBytes ->
                            val result = fileController.save(
                                saveTarget = fileSaveTarget(
                                    uri = "",
                                    bytes = jxlBytes,
                                    format = ImageFormat.Jxl.Lossless
                                ),
                                keepOriginalMetadata = false,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri,
                                allowOverwrite = false
                            ).onSuccess(::registerSave)
                            parseSaveResults(listOf(result))
                        }
                    }
                }

                is JxlToolsScreen.Type.JxlToGif -> {
                    val results = mutableListOf<SaveResult>()
                    val jxlUris = type.jxlUris?.map(Uri::toString).orEmpty()

                    _left.value = jxlUris.size
                    jxlConverter.convertJxlToGif(
                        jxlUris = jxlUris,
                        quality = gifQuality
                    ) { uri, bytes ->
                        results.add(
                            fileController.save(
                                saveTarget = fileSaveTarget(
                                    uri = uri,
                                    bytes = bytes,
                                    format = ImageFormat.Gif
                                ),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }
                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is JxlToolsScreen.Type.JxlToApng -> {
                    val results = mutableListOf<SaveResult>()
                    val jxlUris = type.jxlUris?.map(Uri::toString).orEmpty()

                    _left.value = jxlUris.size
                    jxlConverter.convertJxlToApng(jxlUris) { uri, bytes ->
                        results.add(
                            fileController.save(
                                saveTarget = fileSaveTarget(
                                    uri = uri,
                                    bytes = bytes,
                                    format = ImageFormat.Png.Lossless
                                ),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }
                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is JxlToolsScreen.Type.JxlToWebp -> {
                    val results = mutableListOf<SaveResult>()
                    val jxlUris = type.jxlUris?.map(Uri::toString).orEmpty()

                    _left.value = jxlUris.size
                    jxlConverter.convertJxlToWebp(
                        jxlUris = jxlUris,
                        quality = webpQuality
                    ) { uri, bytes ->
                        results.add(
                            fileController.save(
                                saveTarget = fileSaveTarget(
                                    uri = uri,
                                    bytes = bytes,
                                    format = ImageFormat.Webp.Lossy
                                ),
                                keepOriginalMetadata = true,
                                oneTimeSaveLocationUri = oneTimeSaveLocationUri
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }
                    parseSaveResults(results.onSuccess(::registerSave))
                }

                is JxlToolsScreen.Type.MergeJxl -> {
                    _left.value = type.jxlUris.orEmpty().size
                    val results = mutableListOf<SaveResult>()
                    jxlConverter.mergeJxls(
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
                                originalUri = type.jxlUris.orEmpty().first().toString(),
                                filename = mergedJxlFilename(),
                                data = bytes,
                                imageFormat = ImageFormat.Jxl.Lossy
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

    private fun fileSaveTarget(
        uri: String,
        bytes: ByteArray,
        format: ImageFormat,
        preserveBytes: Boolean = false
    ): SaveTarget = FileSaveTarget(
        originalUri = uri,
        filename = filename(uri, format),
        data = bytes,
        imageFormat = format,
        preserveBytes = preserveBytes
    )

    private fun filename(
        uri: String,
        format: ImageFormat
    ): String = filenameCreator.constructImageFilename(
        ImageSaveTarget(
            imageInfo = ImageInfo(
                imageFormat = format,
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

    private suspend fun shareResults(results: List<String?>) {
        val uris = results.filterNotNull()
        if (uris.isNotEmpty()) {
            shareProvider.shareUris(uris)
            AppToastHost.showConfetti()
        }
    }

    val selectedImageUris: List<String>
        get() = imageFrames.selectFrom(convertedImageUris)

    fun performSharing() {
        savingJob = trackProgress {
            _isSaving.value = true
            _left.value = 1
            _done.value = 0
            when (val type = _type.value) {
                is JxlToolsScreen.Type.JpegToJxl -> {
                    val results = mutableListOf<String?>()
                    val jpegUris = type.jpegImageUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = jpegUris.size
                    jxlConverter.jpegToJxl(
                        jpegUris = jpegUris,
                        onFailure = AppToastHost::showFailureToast
                    ) { uri, jxlBytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = jxlBytes,
                                filename = filename(uri, ImageFormat.Jxl.Lossless)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    shareResults(results)
                }

                is JxlToolsScreen.Type.JxlToJpeg -> {
                    val results = mutableListOf<String?>()
                    val jxlUris = type.jxlImageUris?.map {
                        it.toString()
                    } ?: emptyList()

                    _left.value = jxlUris.size
                    jxlConverter.jxlToJpeg(
                        jxlUris = jxlUris,
                        onFailure = AppToastHost::showFailureToast
                    ) { uri, jpegBytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = jpegBytes,
                                filename = filename(uri, ImageFormat.Jpg)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(
                            done = done,
                            total = left
                        )
                    }

                    shareResults(results)
                }

                is JxlToolsScreen.Type.JxlToImage -> {
                    _left.value = -1
                    val uris = selectedImageUris
                    if (uris.isNotEmpty()) {
                        shareProvider.shareUris(uris)
                        AppToastHost.showConfetti()
                    }
                }

                is JxlToolsScreen.Type.ImageToJxl -> {
                    _left.value = type.imageUris?.size ?: -1
                    type.imageUris?.map { it.toString() }?.let { list ->
                        jxlConverter.createJxlAnimation(
                            imageUris = list,
                            params = params,
                            onProgress = {
                                _done.update { it + 1 }
                                updateProgress(
                                    done = done,
                                    total = left
                                )
                            },
                            onFailure = {
                                _isSaving.value = false
                                savingJob?.cancel()
                                AppToastHost.showFailureToast(it)
                            }
                        )?.also { byteArray ->
                            shareProvider.shareByteArray(
                                byteArray = byteArray,
                                filename = "JXL_${timestamp()}.jxl",
                                onComplete = AppToastHost::showConfetti
                            )
                        }
                    }
                }

                is JxlToolsScreen.Type.JxlToGif -> {
                    val results = mutableListOf<String?>()
                    val jxlUris = type.jxlUris?.map(Uri::toString).orEmpty()

                    _left.value = jxlUris.size
                    jxlConverter.convertJxlToGif(
                        jxlUris = jxlUris,
                        quality = gifQuality
                    ) { uri, bytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = bytes,
                                filename = filename(uri, ImageFormat.Gif)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }
                    shareResults(results)
                }

                is JxlToolsScreen.Type.JxlToApng -> {
                    val results = mutableListOf<String?>()
                    val jxlUris = type.jxlUris?.map(Uri::toString).orEmpty()

                    _left.value = jxlUris.size
                    jxlConverter.convertJxlToApng(jxlUris) { uri, bytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = bytes,
                                filename = filename(uri, ImageFormat.Png.Lossless)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }
                    shareResults(results)
                }

                is JxlToolsScreen.Type.JxlToWebp -> {
                    val results = mutableListOf<String?>()
                    val jxlUris = type.jxlUris?.map(Uri::toString).orEmpty()

                    _left.value = jxlUris.size
                    jxlConverter.convertJxlToWebp(
                        jxlUris = jxlUris,
                        quality = webpQuality
                    ) { uri, bytes ->
                        results.add(
                            shareProvider.cacheByteArray(
                                byteArray = bytes,
                                filename = filename(uri, ImageFormat.Webp.Lossy)
                            )
                        )
                        _done.update { it + 1 }
                        updateProgress(done = done, total = left)
                    }
                    shareResults(results)
                }

                is JxlToolsScreen.Type.MergeJxl -> {
                    _left.value = type.jxlUris.orEmpty().size
                    jxlConverter.mergeJxls(
                        items = type.mergeItems(),
                        params = mergeParams,
                        onFailure = AppToastHost::showFailureToast,
                        onProgress = {
                            _done.update { it + 1 }
                            updateProgress(done = done, total = left)
                        }
                    )?.let { bytes ->
                        shareProvider.shareByteArray(
                            byteArray = bytes,
                            filename = mergedJxlFilename(),
                            onComplete = AppToastHost::showConfetti
                        )
                    }
                }

                null -> Unit
            }

            _isSaving.value = false
        }
    }

    fun clearAll() {
        collectionJob?.cancel()
        collectionJob = null
        _type.update { null }
        _convertedImageUris.update { emptyList() }
        savingJob?.cancel()
        savingJob = null
        updateParams(AnimatedJxlParams.Default)
        _mergeParams.value = AnimationMergeParams(quality = Quality.Jxl())
        _mergeItems.value = emptyMap()
        registerChangesCleared()
    }

    fun removeUri(uri: Uri) {
        setType(
            when (val type = _type.value) {
                is JxlToolsScreen.Type.JpegToJxl -> type.copy(
                    jpegImageUris = type.jpegImageUris?.minus(uri)
                )

                is JxlToolsScreen.Type.JxlToJpeg -> type.copy(
                    jxlImageUris = type.jxlImageUris?.minus(uri)
                )

                is JxlToolsScreen.Type.ImageToJxl -> type.copy(
                    imageUris = type.imageUris?.minus(uri)
                )

                is JxlToolsScreen.Type.JxlToImage -> type
                is JxlToolsScreen.Type.JxlToGif -> type.copy(
                    jxlUris = type.jxlUris?.minus(uri)
                )

                is JxlToolsScreen.Type.JxlToApng -> type.copy(
                    jxlUris = type.jxlUris?.minus(uri)
                )

                is JxlToolsScreen.Type.JxlToWebp -> type.copy(
                    jxlUris = type.jxlUris?.minus(uri)
                )

                is JxlToolsScreen.Type.MergeJxl -> type.copy(
                    jxlUris = type.jxlUris?.minus(uri)
                )
                null -> null
            }
        )
    }

    fun setImageFormat(imageFormat: ImageFormat) {
        _imageFormat.update { imageFormat }
        registerChanges()
    }

    fun getFilenameSelectionData(): FilenameSelectionData? = when (val type = type) {
        is JxlToolsScreen.Type.ImageToJxl -> FilenameSelectionData(
            mimeType = MimeType.Jxl,
            extension = "jxl"
        )

        is JxlToolsScreen.Type.JpegToJxl -> FilenameSelectionData(
            mimeType = MimeType.Jxl,
            extension = "jxl"
        ).takeIf { type.jpegImageUris?.size == 1 }

        is JxlToolsScreen.Type.JxlToJpeg -> FilenameSelectionData(
            mimeType = MimeType.Jpeg,
            extension = "jpg"
        ).takeIf { type.jxlImageUris?.size == 1 }

        is JxlToolsScreen.Type.JxlToGif -> FilenameSelectionData(
            mimeType = MimeType.Gif,
            extension = "gif"
        ).takeIf { type.jxlUris?.size == 1 }

        is JxlToolsScreen.Type.JxlToApng -> FilenameSelectionData(
            mimeType = MimeType.Apng,
            extension = "png"
        ).takeIf { type.jxlUris?.size == 1 }

        is JxlToolsScreen.Type.JxlToWebp -> FilenameSelectionData(
            mimeType = MimeType.Webp,
            extension = "webp"
        ).takeIf { type.jxlUris?.size == 1 }

        is JxlToolsScreen.Type.MergeJxl -> FilenameSelectionData(
            mimeType = MimeType.Jxl,
            extension = "jxl"
        )

        else -> null
    }

    fun updateJxlFrames(imageFrames: ImageFrames) {
        _imageFrames.update { imageFrames }
        registerChanges()
    }

    fun updateParams(params: AnimatedJxlParams) {
        _params.update { params }
        registerChanges()
    }

    fun setGifQuality(quality: Quality) {
        _gifQuality.update { (quality as? Quality.Base) ?: Quality.Base(50) }
        registerChanges()
    }

    fun setWebpQuality(quality: Quality) {
        _webpQuality.update { (quality as? Quality.Base) ?: Quality.Base() }
        registerChanges()
    }

    fun reorderMergeUris(uris: List<Uri>) {
        _type.update { JxlToolsScreen.Type.MergeJxl(uris) }
        registerChanges()
    }

    fun addMergeUris(uris: List<Uri>) {
        val current = (type as? JxlToolsScreen.Type.MergeJxl)?.jxlUris.orEmpty()
        setType(JxlToolsScreen.Type.MergeJxl((current + uris).distinct()))
    }

    fun removeMergeUriAt(index: Int) {
        val current = (type as? JxlToolsScreen.Type.MergeJxl)?.jxlUris.orEmpty()
        setType(JxlToolsScreen.Type.MergeJxl(current.toMutableList().apply { removeAt(index) }))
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

    fun clearConvertedImagesSelection() = updateJxlFrames(ImageFrames.ManualSelection(emptyList()))

    fun selectAllConvertedImages() = updateJxlFrames(ImageFrames.All)

    val canSave: Boolean
        get() = when (val type = type) {
            is JxlToolsScreen.Type.JxlToImage -> imageFrames.isNotEmpty()
            is JxlToolsScreen.Type.JpegToJxl -> type.jpegImageUris.orEmpty().isNotEmpty()
            is JxlToolsScreen.Type.JxlToJpeg -> type.jxlImageUris.orEmpty().isNotEmpty()
            is JxlToolsScreen.Type.ImageToJxl -> type.imageUris.orEmpty().isNotEmpty()
            is JxlToolsScreen.Type.JxlToGif -> type.jxlUris.orEmpty().isNotEmpty()
            is JxlToolsScreen.Type.JxlToApng -> type.jxlUris.orEmpty().isNotEmpty()
            is JxlToolsScreen.Type.JxlToWebp -> type.jxlUris.orEmpty().isNotEmpty()
            is JxlToolsScreen.Type.MergeJxl -> type.jxlUris.orEmpty().size >= 2
            null -> false
        }

    private fun JxlToolsScreen.Type.MergeJxl.mergeItems(): List<AnimationMergeItem> =
        jxlUris.orEmpty().map(::mergeItem)

    private fun mergedJxlFilename(): String = "Merged_JXL_${timestamp()}.jxl"

    override fun assistantContext() =
        JxlToolsScreen(type).assistantContext(
            when (val type = type) {
                is JxlToolsScreen.Type.JxlToJpeg -> type.jxlImageUris.orEmpty()
                is JxlToolsScreen.Type.JpegToJxl -> type.jpegImageUris.orEmpty()
                is JxlToolsScreen.Type.JxlToImage -> listOfNotNull(type.jxlUri)
                is JxlToolsScreen.Type.ImageToJxl -> type.imageUris.orEmpty()
                is JxlToolsScreen.Type.JxlToGif -> type.jxlUris.orEmpty()
                is JxlToolsScreen.Type.JxlToApng -> type.jxlUris.orEmpty()
                is JxlToolsScreen.Type.JxlToWebp -> type.jxlUris.orEmpty()
                is JxlToolsScreen.Type.MergeJxl -> type.jxlUris.orEmpty()
                null -> emptyList()
            },
            "mode" to type?.title?.let(appContext::getString),
            "imageFormat" to imageFormat.title,
            "isSaving" to isSaving
        )

    @Composable
    override fun Content() = JxlToolsContent(this)

}
