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

package com.t8rin.imagetoolbox.feature.tiff_tools.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import coil3.request.ImageRequest
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.data.saving.io.FileReadable
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenameSelectionData
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.onSuccess
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.widget.image.TiffDocument
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.tiff_tools.data.writeTiff
import com.t8rin.imagetoolbox.feature.tiff_tools.presentation.TiffToolsContent
import com.t8rin.imagetoolbox.feature.tiff_tools.presentation.TiffToolsScreen
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class TiffToolsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: TiffToolsScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val fileController: FileController,
    private val shareProvider: ShareProvider,
    defaultDispatchersHolder: DispatchersHolder
) : BaseComponent(defaultDispatchersHolder, componentContext), ScreenComponent {

    private val _type = mutableStateOf<TiffToolsScreen.Type?>(null)
    val type by _type

    private val _pages = mutableStateOf<List<ImageRequest>>(emptyList())
    val pages by _pages

    private val _quality = mutableStateOf<Quality>(Quality.Base())
    val quality by _quality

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

    private var document: TiffDocument? = null
    private var loadingJob by smartJob { _isImageLoading.value = false }
    private var savingJob by smartJob { _isSaving.value = false }

    init {
        doOnDestroy { document?.close() }
        debounce {
            when (val initialType = screen.type) {
                is TiffToolsScreen.Type.ImageToTiff -> initialType.imageUris?.let(::setImageUris)
                is TiffToolsScreen.Type.TiffToImage -> initialType.tiffUri?.let(::setTiffUri)
                null -> Unit
            }
        }
    }

    fun setImageUris(uris: List<Uri>) {
        clearAll()
        _type.value = TiffToolsScreen.Type.ImageToTiff(uris)
        _quality.value = Quality.Tiff()
        registerChanges()
    }

    fun setTiffUri(uri: Uri) {
        clearAll()
        _type.value = TiffToolsScreen.Type.TiffToImage(uri)
        _isImageLoading.value = true
        loadingJob = componentScope.launch {
            try {
                withContext(ioDispatcher) {
                    val source = TiffDocument.open(uri)
                    try {
                        val requests = List(source.pageCount, source::request)
                        withContext(uiDispatcher) {
                            document = source
                            _pages.value = requests
                        }
                    } finally {
                        if (document !== source) source.close()
                    }
                }
                registerChanges()
            } catch (t: Throwable) {
                currentCoroutineContext().ensureActive()
                _type.value = null
                AppToastHost.showFailureToast(t)
            } finally {
                _isImageLoading.value = false
            }
        }
    }

    fun clearAll() {
        loadingJob = null
        savingJob = null
        document?.close()
        document = null
        _type.value = null
        _pages.value = emptyList()
        _imageFrames.value = ImageFrames.All
        _imageFormat.value = ImageFormat.Png.Lossless
        _quality.value = Quality.Base()
        registerChangesCleared()
    }

    fun updateFrames(imageFrames: ImageFrames) {
        _imageFrames.value = imageFrames
        registerChanges()
    }

    fun clearConvertedImagesSelection() = updateFrames(ImageFrames.ManualSelection(emptyList()))

    fun selectAllConvertedImages() = updateFrames(ImageFrames.All)

    private val selectedPages: List<Int>
        get() = imageFrames.getFramePositions(pages.size).sorted()

    private val imageUris: List<Uri>
        get() = (type as? TiffToolsScreen.Type.ImageToTiff)?.imageUris.orEmpty()

    fun reorderImageUris(uris: List<Uri>?) {
        _type.value = TiffToolsScreen.Type.ImageToTiff(uris)
        registerChanges()
    }

    fun addImageToUris(uris: List<Uri>) = reorderImageUris((imageUris + uris).distinct())

    fun removeImageAt(index: Int) = reorderImageUris(
        imageUris.toMutableList().apply { removeAt(index) }
    )

    fun setImageFormat(imageFormat: ImageFormat) {
        _imageFormat.value = imageFormat
        setQuality(quality.coerceIn(imageFormat))
    }

    fun setQuality(quality: Quality) {
        _quality.value = quality
        registerChanges()
    }

    val canSave: Boolean
        get() = when (type) {
            is TiffToolsScreen.Type.ImageToTiff -> imageUris.isNotEmpty()
            is TiffToolsScreen.Type.TiffToImage -> pages.isNotEmpty() && imageFrames.isNotEmpty()
            null -> false
        }

    fun getFilenameSelectionData(): FilenameSelectionData? = FilenameSelectionData(
        mimeType = imageFormat.mimeType,
        extension = imageFormat.extension
    ).takeIf { imageFrames.getFramePositions(pages.size).size == 1 }

    fun saveTiffTo(uri: Uri) = createTiff { file ->
        fileController.writeBytes(uri.toString()) { output ->
            FileReadable(file).use { it.copyTo(output) }
        }.also(::parseFileSaveResult).onSuccess(::registerSave)
    }

    private fun createTiff(onComplete: suspend (File) -> Unit) {
        val uris = imageUris
        process(uris.size) { onProgress ->
            writeTiff(
                pageCount = uris.size,
                quality = quality as Quality.Tiff,
                sourceUri = uris::get,
                getImage = { checkNotNull(imageGetter.getImage(data = uris[it])) },
                onProgress = onProgress,
                onComplete = onComplete
            )
        }
    }

    private suspend fun extractPage(source: TiffDocument, position: Int): ImageSaveTarget {
        val bitmap = source.decode(position - 1)
        val info = ImageInfo(
            imageFormat = imageFormat,
            quality = quality,
            width = bitmap.width,
            height = bitmap.height
        )
        return ImageSaveTarget(
            imageInfo = info,
            originalUri = source.uri.toString(),
            sequenceNumber = position,
            data = imageCompressor.compressAndTransform(bitmap, info)
        )
    }

    fun saveBitmaps(oneTimeSaveLocationUri: String?) {
        val source = document ?: return
        val positions = selectedPages
        process(positions.size) { onProgress ->
            val results = positions.map { position ->
                currentCoroutineContext().ensureActive()
                runCatching {
                    fileController.save(
                        saveTarget = extractPage(source, position),
                        keepOriginalMetadata = false,
                        oneTimeSaveLocationUri = oneTimeSaveLocationUri
                    )
                }.getOrElse {
                    currentCoroutineContext().ensureActive()
                    SaveResult.Error.Exception(it)
                }.also { onProgress() }
            }
            parseSaveResults(results.onSuccess(::registerSave))
        }
    }

    fun performSharing() {
        cacheImages { uris ->
            componentScope.launch {
                shareProvider.shareUris(uris.map(Uri::toString))
                AppToastHost.showConfetti()
            }
        }
    }

    fun cacheImages(onComplete: (List<Uri>) -> Unit) {
        if (type is TiffToolsScreen.Type.ImageToTiff) {
            createTiff { file ->
                val uri = shareProvider.cacheDataOrThrow("TIFF_${timestamp()}.tiff") { output ->
                    FileReadable(file).use { it.copyTo(output) }
                }
                onComplete(listOf(uri.toUri()))
            }
        } else {
            val source = document ?: return
            val positions = selectedPages
            process(positions.size) { onProgress ->
                val uris = positions.map { position ->
                    currentCoroutineContext().ensureActive()
                    val target = extractPage(source, position)
                    val uri = shareProvider.cacheDataOrThrow(
                        filename = "Page_$position.${target.extension}"
                    ) { it.writeBytes(target.data) }
                    onProgress()
                    uri.toUri()
                }
                onComplete(uris)
            }
        }
    }

    private fun process(
        total: Int,
        action: suspend (onProgress: () -> Unit) -> Unit
    ) {
        savingJob = trackProgress {
            _isSaving.value = true
            _done.value = 0
            _left.value = total
            try {
                withContext(ioDispatcher) {
                    action {
                        _done.value++
                        updateProgress(done = done, total = total)
                    }
                }
            } catch (t: Throwable) {
                currentCoroutineContext().ensureActive()
                AppToastHost.showFailureToast(t)
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun cancelSaving() {
        savingJob = null
    }

    override fun assistantContext() =
        TiffToolsScreen(type).assistantContext(
            when (val type = type) {
                is TiffToolsScreen.Type.TiffToImage -> listOfNotNull(type.tiffUri)
                is TiffToolsScreen.Type.ImageToTiff -> type.imageUris.orEmpty()
                null -> emptyList()
            },
            "mode" to type?.title?.let(appContext::getString),
            "imageFormat" to if (type is TiffToolsScreen.Type.ImageToTiff) "TIFF"
            else imageFormat.title,
            "isSaving" to isSaving
        )

    @Composable
    override fun Content() = TiffToolsContent(this)

}