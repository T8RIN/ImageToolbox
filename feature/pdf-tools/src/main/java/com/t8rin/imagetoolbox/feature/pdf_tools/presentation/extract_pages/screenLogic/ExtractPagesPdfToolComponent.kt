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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_pages.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.alphaContainedEntries
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.ExtractPagesAction
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfExtractPagesParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BasePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_pages.ExtractPagesPdfToolContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.distinctUntilChanged

class ExtractPagesPdfToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: PdfToolsScreen.ExtractPages,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val pdfManager: PdfManager,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BasePdfToolComponent(
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext,
    pdfManager = pdfManager
) {
    val initialUri get() = screen.uri

    override val _haveChanges: MutableState<Boolean> = mutableStateOf(initialUri != null)
    override val haveChanges: Boolean by _haveChanges

    override val extraDataType: ExtraDataType? = null

    private val _uri: MutableState<Uri?> = mutableStateOf(initialUri)
    val uri by _uri

    init {
        checkPdf(
            uri = initialUri,
            onDecrypted = { _uri.value = it }
        )
    }

    private val _params: MutableState<PdfExtractPagesParams> =
        mutableStateOf(PdfExtractPagesParams())
    val params by _params

    private val _imageInfo = mutableStateOf(ImageInfo())
    val imageInfo by _imageInfo

    init {
        componentScope.launch {
            snapshotFlow { uri }
                .distinctUntilChanged()
                .collect {
                    _params.update { it.copy(pages = null) }
                }
        }
    }

    fun setUri(uri: Uri?) {
        if (uri == null) {
            registerChangesCleared()
        } else {
            registerChanges()
        }
        _uri.update { uri }
        checkPdf(
            uri = uri,
            onDecrypted = { _uri.value = it }
        )
    }

    fun updatePages(pages: List<Int>) {
        registerChanges()
        _params.update {
            it.copy(
                pages = pages
            )
        }
    }

    fun selectPreset(preset: Preset.Percentage) {
        preset.value()?.takeIf { it <= 100f }?.let { quality ->
            _imageInfo.update {
                it.copy(
                    quality = when (val q = it.quality) {
                        is Quality.Base -> q.copy(qualityValue = quality)
                        is Quality.Jxl -> q.copy(qualityValue = quality)
                        is Quality.Jhm17 -> q.copy(qualityValue = quality).coerceIn(it.imageFormat)
                        else -> q
                    }
                )
            }
        }
        _params.update {
            it.copy(
                preset = preset
            )
        }
        registerChanges()
    }

    fun updateMode(mode: PdfPageRenderMode) {
        _params.update { it.copy(mode = mode) }
        if (mode == PdfPageRenderMode.Transparent && imageInfo.imageFormat !in ImageFormat.alphaContainedEntries) {
            updateImageFormat(ImageFormat.Png.Lossless)
        }
        registerChanges()
    }

    fun updateIncludeAnnotations(includeAnnotations: Boolean) {
        _params.update { it.copy(includeAnnotations = includeAnnotations) }
        registerChanges()
    }

    fun updateImageFormat(imageFormat: ImageFormat) {
        _imageInfo.update {
            it.copy(imageFormat = imageFormat)
        }
        registerChanges()
    }

    fun setQuality(quality: Quality) {
        _imageInfo.update {
            it.copy(quality = quality)
        }
        registerChanges()
    }

    fun getFormatForFilenameSelection(pagesCount: Int): ImageFormat? =
        imageInfo.imageFormat.takeIf {
            (params.pages?.size ?: pagesCount) == 1
        }

    fun save(
        oneTimeSaveLocationUri: String?
    ) {
        doSharing(
            action = {
                val results = extractPages { bitmap, imageInfo ->
                    fileController.save(
                        saveTarget = ImageSaveTarget(
                            imageInfo = imageInfo,
                            metadata = null,
                            originalUri = "",
                            sequenceNumber = null,
                            data = imageCompressor.compressAndTransform(
                                image = bitmap,
                                imageInfo = imageInfo
                            )
                        ),
                        keepOriginalMetadata = false,
                        oneTimeSaveLocationUri = oneTimeSaveLocationUri,
                        allowOverwrite = false
                    )
                }
                if (results.all { it is SaveResult.Success }) registerSave()
                parseSaveResults(results)
            },
            onFailure = {
                parseSaveResults(listOf(SaveResult.Error.Exception(it)))
            }
        )
    }

    override fun saveTo(
        uri: Uri
    ) = Unit

    override fun performSharing(
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        prepareForSharing(
            onSuccess = {
                shareProvider.shareUris(it.map(Uri::toString))
                onSuccess()
            },
            onFailure = onFailure
        )
    }

    override fun prepareForSharing(
        onSuccess: suspend (List<Uri>) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        doSharing(
            action = {
                val images = extractPages { bitmap, imageInfo ->
                    shareProvider.cacheImage(
                        imageInfo = imageInfo,
                        image = bitmap
                    )?.toUri() ?: error(getString(R.string.error_while_saving))
                }
                onSuccess(images)
                registerSave()
            },
            onFailure = onFailure
        )
    }

    private suspend fun <T : Any> KeepAliveService.extractPages(
        onPage: suspend (Bitmap, ImageInfo) -> T
    ): List<T> {
        var done = 0
        var left = 1

        val results = mutableListOf<T>()

        pdfManager.extractPages(
            uri = uri.toString(),
            params = params
        ).collect { action ->
            when (action) {
                is ExtractPagesAction.PagesCount -> left = action.count

                is ExtractPagesAction.Progress -> {
                    val bitmap = imageGetter.getImage(action.image)
                        ?: error(getString(R.string.processing_failed))
                    val imageInfo = imageInfo.copy(
                        width = bitmap.width,
                        height = bitmap.height
                    )

                    results.add(onPage(bitmap, imageInfo))

                    done += 1
                    updateProgress(
                        done = done,
                        total = left
                    )
                }
            }
        }
        check(results.isNotEmpty()) { getString(R.string.processing_failed) }
        return results
    }

    override fun assistantContext() = assistantContext(listOfNotNull(uri))

    @Composable
    override fun Content() = ExtractPagesPdfToolContent(this)
}