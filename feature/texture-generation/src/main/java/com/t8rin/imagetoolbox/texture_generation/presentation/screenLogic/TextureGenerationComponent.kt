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

package com.t8rin.imagetoolbox.texture_generation.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import coil3.transform.Transformation
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.flexibleResize
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.transformation.GenericTransformation
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.toCoil
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.texture_generation.domain.TextureFavoritesRepository
import com.t8rin.imagetoolbox.texture_generation.domain.TextureGenerator
import com.t8rin.imagetoolbox.texture_generation.domain.model.TextureFilterType
import com.t8rin.imagetoolbox.texture_generation.domain.model.TextureParams
import com.t8rin.imagetoolbox.texture_generation.domain.model.withDefaultsFor
import com.t8rin.imagetoolbox.texture_generation.presentation.TextureGenerationContent
import com.t8rin.imagetoolbox.texture_generation.presentation.TextureGenerationScreen
import com.t8rin.imagetoolbox.texture_generation.presentation.screenLogic.TextureGenerationComponent.HistorySnapshot
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class TextureGenerationComponent @AssistedInject internal constructor(
    @Assisted override val screen: TextureGenerationScreen,
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    dispatchersHolder: DispatchersHolder,
    private val textureGenerator: TextureGenerator<Bitmap>,
    private val fileController: FileController,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageScaler: ImageScaler<Bitmap>,
    private val settingsManager: SettingsManager,
    textureFavoritesRepository: TextureFavoritesRepository,
) : BaseHistoryComponent<HistorySnapshot>(
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext
), ScreenComponent {

    private val _previewBitmap: MutableState<Bitmap?> = mutableStateOf(null)
    val previewBitmap: Bitmap? by _previewBitmap

    private val _textureParams = mutableStateOf(
        TextureFilterType.entries.firstOrNull { it.name == screen.preset }?.let {
            TextureParams.Default.withDefaultsFor(it)
        } ?: TextureParams.Default
    )
    val textureParams: TextureParams by _textureParams

    private val _textureSize: MutableState<IntegerSize> = mutableStateOf(IntegerSize(1000, 1000))
    val textureSize: IntegerSize by _textureSize

    private val _imageFormat: MutableState<ImageFormat> = mutableStateOf(ImageFormat.Png.Lossless)
    val imageFormat: ImageFormat by _imageFormat

    private val _quality: MutableState<Quality> = mutableStateOf(Quality.Base(100))
    val quality: Quality by _quality

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving by _isSaving

    val favoriteTextureTypes = textureFavoritesRepository.favorites.stateIn(
        scope = componentScope,
        started = SharingStarted.Eagerly,
        initialValue = emptySet()
    )

    private val favoritesRepository = textureFavoritesRepository

    init {
        resetHistory()
        updatePreview()
    }

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    fun saveTexture(
        oneTimeSaveLocationUri: String?
    ) {
        savingJob = trackProgress {
            _isSaving.update { true }
            textureGenerator.generateTexture(
                width = textureSize.width,
                height = textureSize.height,
                textureParams = textureParams,
                onFailure = {
                    parseSaveResult(SaveResult.Error.Exception(it))
                }
            )?.let { bitmap ->
                val imageInfo = ImageInfo(
                    width = bitmap.width,
                    height = bitmap.height,
                    quality = quality,
                    imageFormat = imageFormat
                )
                parseSaveResult(
                    fileController.save(
                        saveTarget = ImageSaveTarget(
                            imageInfo = imageInfo,
                            metadata = null,
                            originalUri = "",
                            sequenceNumber = null,
                            data = imageCompressor.compress(
                                image = bitmap,
                                imageFormat = imageFormat,
                                quality = quality
                            )
                        ),
                        keepOriginalMetadata = true,
                        oneTimeSaveLocationUri = oneTimeSaveLocationUri
                    ).onSuccess(::registerSave)
                )
            }
            _isSaving.update { false }
        }
    }

    fun cacheCurrentTexture(onComplete: (Uri) -> Unit) {
        savingJob = trackProgress {
            _isSaving.update { true }
            textureGenerator.generateTexture(
                width = textureSize.width,
                height = textureSize.height,
                textureParams = textureParams
            )?.let { image ->
                val imageInfo = ImageInfo(
                    width = image.width,
                    height = image.height,
                    quality = quality,
                    imageFormat = imageFormat
                )
                shareProvider.cacheImage(
                    image = image,
                    imageInfo = imageInfo
                )?.let { uri ->
                    onComplete(uri.toUri())
                }
            }
            _isSaving.update { false }
        }
    }

    fun shareTexture() {
        cacheCurrentTexture(
            onComplete = { uri ->
                componentScope.launch {
                    shareProvider.shareUri(
                        uri = uri.toString(),
                        onComplete = AppToastHost::showConfetti
                    )
                }
            }
        )
    }

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _isSaving.update { false }
    }

    fun setImageFormat(imageFormat: ImageFormat) {
        if (_imageFormat.value != imageFormat) {
            updateWithHistory(isFormatChange = true) {
                _imageFormat.update { imageFormat }
            }
        }
    }

    fun setQuality(quality: Quality) {
        if (_quality.value != quality) {
            updateWithHistory {
                _quality.update { quality }
            }
        }
    }

    fun updateParams(params: TextureParams) {
        if (_textureParams.value != params) {
            updateWithHistory {
                _textureParams.update(
                    onValueChanged = ::updatePreview,
                    transform = { params }
                )
            }
        }
    }

    fun toggleFavoriteTexture(type: TextureFilterType) {
        componentScope.launch {
            favoritesRepository.toggleFavorite(type)
        }
    }

    fun setTextureWidth(width: Int) {
        val coercedWidth = width.coerceAtMost(8192)
        if (_textureSize.value.width != coercedWidth) {
            updateWithHistory {
                _textureSize.update(
                    onValueChanged = ::updatePreview,
                    transform = { it.copy(width = coercedWidth) }
                )
            }
        }
    }

    fun setTextureHeight(height: Int) {
        val coercedHeight = height.coerceAtMost(8192)
        if (_textureSize.value.height != coercedHeight) {
            updateWithHistory {
                _textureSize.update(
                    onValueChanged = ::updatePreview,
                    transform = { it.copy(height = coercedHeight) }
                )
            }
        }
    }

    fun getTextureTransformation(targetParams: TextureParams): Transformation =
        GenericTransformation<Bitmap> { _, size ->
            textureGenerator.generateTexture(
                width = size.width,
                height = size.height,
                textureParams = targetParams,
                onFailure = {}
            )!!
        }.toCoil()

    private fun updatePreview() {
        componentScope.launch {
            _isImageLoading.update { true }
            _previewBitmap.update { null }
            debouncedImageCalculation {
                val previewSize = if (textureSize.width > 768 || textureSize.height > 768) {
                    textureSize.flexibleResize(768, 768)
                } else {
                    textureSize
                }

                textureGenerator.generateTexture(
                    width = previewSize.width,
                    height = previewSize.height,
                    textureParams = textureParams
                )?.let {
                    imageScaler.scaleImage(
                        image = it,
                        width = 768,
                        height = 768,
                        resizeType = ResizeType.Flexible
                    )
                }.also { bitmap ->
                    _previewBitmap.update { bitmap }
                    _isImageLoading.update { false }
                }
            }
        }
    }

    fun getFormatForFilenameSelection(): ImageFormat = imageFormat

    override fun currentHistorySnapshot(): HistorySnapshot = HistorySnapshot(
        textureParams = textureParams,
        textureSize = textureSize,
        imageFormat = imageFormat,
        quality = quality,
        backgroundColorForNoAlphaFormats = settingsManager
            .settingsState
            .value
            .backgroundForNoAlphaImageFormats
    )

    override fun applyHistorySnapshot(snapshot: HistorySnapshot) {
        _textureParams.update { snapshot.textureParams }
        _textureSize.update { snapshot.textureSize }
        _imageFormat.update { snapshot.imageFormat }
        _quality.update { snapshot.quality }
        restoreBackgroundColorForNoAlphaFormats(
            settingsManager = settingsManager,
            backgroundColorForNoAlphaFormats = snapshot.backgroundColorForNoAlphaFormats
        )
        updatePreview()
    }

    data class HistorySnapshot(
        val textureParams: TextureParams = TextureParams.Default,
        val textureSize: IntegerSize = IntegerSize(1000, 1000),
        val imageFormat: ImageFormat = ImageFormat.Default,
        val quality: Quality = Quality.Base(100),
        val backgroundColorForNoAlphaFormats: ColorModel = ColorModel(-0x1000000)
    )

    override fun assistantContext() = screen.assistantContext(
        null,
        "imageFormat" to imageFormat.title,
        "quality" to quality.qualityValue,
        "width" to textureSize.width,
        "height" to textureSize.height
    )

    @Composable
    override fun Content() = TextureGenerationContent(this)

}
