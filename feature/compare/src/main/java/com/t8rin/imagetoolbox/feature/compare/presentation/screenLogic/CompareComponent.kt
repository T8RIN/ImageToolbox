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

package com.t8rin.imagetoolbox.feature.compare.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.applyCanvas
import androidx.core.net.toUri
import coil3.transform.Transformation
import com.arkivanov.decompose.ComponentContext
import com.t8rin.colors.util.roundToTwoDigits
import com.t8rin.imagetoolbox.core.data.image.utils.drawBitmap
import com.t8rin.imagetoolbox.core.data.utils.asDomain
import com.t8rin.imagetoolbox.core.data.utils.outputStream
import com.t8rin.imagetoolbox.core.data.utils.safeConfig
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.ImageTransformer
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.transformation.GenericTransformation
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.DownloadableModelHolder
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.createScaledBitmap
import com.t8rin.imagetoolbox.core.ui.utils.helper.toCoil
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.imagetoolbox.feature.compare.data.CompareAnimationRenderer
import com.t8rin.imagetoolbox.feature.compare.data.writeGif
import com.t8rin.imagetoolbox.feature.compare.domain.CompareAnimationParams
import com.t8rin.imagetoolbox.feature.compare.presentation.CompareContent
import com.t8rin.imagetoolbox.feature.compare.presentation.CompareScreen
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareType
import com.t8rin.imagetoolbox.feature.compare.presentation.components.PixelByPixelCompareState
import com.t8rin.imagetoolbox.feature.compare.presentation.components.model.CompareData
import com.t8rin.imagetoolbox.feature.compare.presentation.components.model.CompareEntry
import com.t8rin.imagetoolbox.feature.compare.presentation.components.model.ifNotEmpty
import com.t8rin.neural_tools.compare.Lpips
import com.t8rin.opencv_tools.image_comparison.ImageDiffTool
import com.t8rin.opencv_tools.image_comparison.model.ComparisonType
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class CompareComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: CompareScreen,
    @Assisted val onGoBack: () -> Unit,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageTransformer: ImageTransformer<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val fileController: FileController,
    private val shareProvider: ImageShareProvider<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    val initialComparableUris = screen.uris
        ?.takeIf { it.size == 2 }
        ?.let { it[0] to it[1] }

    private val _compareProgress: MutableState<Float> = mutableFloatStateOf(50f)
    val compareProgress by _compareProgress

    fun setCompareProgress(progress: Float) {
        _compareProgress.update { progress }
    }

    private val _bitmapData: MutableState<CompareData?> = mutableStateOf(null)
    val bitmapData by _bitmapData

    private val _animationParams = mutableStateOf(CompareAnimationParams())
    internal val animationParams by _animationParams

    private val _animationProgress = mutableStateOf<Float?>(null)
    internal val animationProgress by _animationProgress

    internal fun updateAnimationParams(params: CompareAnimationParams) {
        _animationParams.value = params.copy(
            durationSeconds = params.durationSeconds.coerceIn(2, 8),
            maxSize = params.maxSize.coerceIn(720, 4096)
        )
    }

    internal fun exportAnimation(
        share: Boolean,
        oneTimeSaveLocationUri: String? = null
    ) {
        val data = bitmapData ?: return
        val before = data.first?.image ?: return
        val after = data.second?.image ?: return
        val params = animationParams
        savingJob = trackProgress {
            _isImageLoading.value = true
            _animationProgress.value = 0f
            try {
                val [width, height] = CompareAnimationParams.outputSize(
                    width = before.width,
                    height = before.height,
                    maxSize = params.maxSize
                )
                val uri = shareProvider.cacheDataOrThrow(filename = "before_after.gif") { output ->
                    val renderer = CompareAnimationRenderer(
                        before = before,
                        after = after,
                        width = width,
                        height = height,
                        beforeLabel = getString(R.string.compare_animation_before),
                        afterLabel = getString(R.string.compare_animation_after)
                    )
                    renderer.writeGif(
                        output = output.outputStream(),
                        params = params,
                        onProgress = { done, total ->
                            _animationProgress.value = done.toFloat() / total
                            updateProgress(done = done, total = total)
                        }
                    )
                }
                currentCoroutineContext().ensureActive()
                if (share) {
                    shareProvider.shareUri(
                        uri = uri,
                        type = ImageFormat.Gif.mimeType,
                        onComplete = AppToastHost::showConfetti
                    )
                } else {
                    parseSaveResult(
                        fileController.move(
                            sourceUri = uri,
                            saveTarget = ImageSaveTarget(
                                imageInfo = ImageInfo(
                                    width = width,
                                    height = height,
                                    imageFormat = ImageFormat.Gif
                                ),
                                originalUri = "",
                                sequenceNumber = null,
                                data = byteArrayOf()
                            ),
                            keepOriginalMetadata = false,
                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                        )
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (throwable: Throwable) {
                AppToastHost.showFailureToast(throwable)
            } finally {
                _animationProgress.value = null
                _isImageLoading.value = false
            }
        }
    }

    private val _rotation: MutableState<Float> = mutableFloatStateOf(0f)
    val rotation by _rotation

    private val _compareType: MutableState<CompareType> = mutableStateOf(CompareType.Slide)
    val compareType by _compareType

    private val _pixelByPixelCompareState: MutableState<PixelByPixelCompareState> = mutableStateOf(
        PixelByPixelCompareState.Default
    )
    val pixelByPixelCompareState: PixelByPixelCompareState by _pixelByPixelCompareState

    internal val lpipsModel = DownloadableModelHolder(componentScope, Lpips.model)

    private val _measureLpips = mutableStateOf(false)
    internal val measureLpips by _measureLpips

    private val _lpipsScore = mutableStateOf<Float?>(null)
    internal val lpipsScore by _lpipsScore

    init {
        debounce {
            initialComparableUris?.let(::updateUris)
        }
        componentScope.launch {
            lpipsModel.availability.collectLatest { downloaded ->
                if (downloaded) {
                    snapshotFlow {
                        bitmapData.takeIf { measureLpips && compareType == CompareType.PixelByPixel }
                    }.collectLatest(::calculateLpips)
                } else {
                    setMeasureLpips(false)
                }
            }
        }
    }

    internal fun setMeasureLpips(enabled: Boolean) {
        _measureLpips.value = enabled
        if (!enabled) _lpipsScore.value = null
    }

    private suspend fun calculateLpips(data: CompareData?) {
        _lpipsScore.value = null
        data?.ifNotEmpty { first, second ->
            runSuspendCatching {
                withContext(defaultDispatcher) {
                    Lpips.open().use { it.distance(first.image, second.image) }
                }
            }.onSuccess { _lpipsScore.value = it }.onFailure {
                setMeasureLpips(false)
                AppToastHost.showFailureToast(it)
            }
        }
    }

    fun updatePixelByPixelCompareState(state: PixelByPixelCompareState) {
        _pixelByPixelCompareState.update {
            if (it.comparisonType != state.comparisonType) {
                state.copy(
                    score = null
                )
            } else {
                state
            }
        }
    }

    fun rotate() {
        val old = _rotation.value
        _rotation.value = _rotation.value.let {
            if (it == 90f) 0f
            else 90f
        }
        componentScope.launch {
            bitmapData?.ifNotEmpty { first, second ->
                _isImageLoading.value = true
                _bitmapData.value = with(imageTransformer) {
                    CompareData(
                        first = first.copy(
                            image = rotate(
                                image = rotate(
                                    image = first.image,
                                    degrees = 180f - old
                                ),
                                degrees = rotation
                            )
                        ),
                        second = second.copy(
                            image = rotate(
                                image = rotate(
                                    image = second.image,
                                    degrees = 180f - old
                                ),
                                degrees = rotation
                            )
                        )
                    )
                }
                _isImageLoading.value = false
            }
        }
    }

    fun swap() {
        componentScope.launch {
            _isImageLoading.value = true
            _bitmapData.value = bitmapData?.swap()
            _isImageLoading.value = false
        }
    }

    fun updateUris(
        uris: Pair<Uri, Uri>
    ) {
        componentScope.launch {
            _isImageLoading.value = true
            val data = getBitmapByUri(uris.first) to getBitmapByUri(uris.second)
            if (data.first == null || data.second == null) {
                AppToastHost.showFailureToast(getString(R.string.something_went_wrong))
            } else {
                _bitmapData.value = CompareData(
                    first = CompareEntry(
                        uri = uris.first,
                        image = data.first!!
                    ),
                    second = CompareEntry(
                        uri = uris.second,
                        image = data.second!!
                    )
                )
                setCompareProgress(
                    if (compareType == CompareType.PixelByPixel) 4f
                    else 50f
                )
            }
            _isImageLoading.value = false
        }
    }

    private suspend fun getBitmapByUri(
        uri: Uri
    ): Bitmap? = withContext(defaultDispatcher) {
        val sourceSize = uri.imageSize()
        if (sourceSize != null) {
            val side = minOf(4096, maxOf(sourceSize.width, sourceSize.height))
            imageGetter.getImage(data = uri, size = IntegerSize(side, side))
        } else {
            imageGetter.getImage(data = uri, size = 2048)
        }
    }

    private var savingJob: Job? by smartJob {
        _isImageLoading.update { false }
    }

    fun shareBitmap(
        imageFormat: ImageFormat
    ) {
        savingJob = trackProgress {
            _isImageLoading.value = true
            getResultImage()?.let {
                shareProvider.shareImage(
                    image = it,
                    imageInfo = ImageInfo(
                        imageFormat = imageFormat,
                        width = it.width,
                        height = it.height
                    ),
                    onComplete = AppToastHost::showConfetti
                )
            } ?: AppToastHost.showConfetti()
            _isImageLoading.value = false
        }
    }

    fun saveBitmap(
        imageFormat: ImageFormat,
        oneTimeSaveLocationUri: String?
    ) {
        savingJob = trackProgress {
            _isImageLoading.value = true
            getResultImage()?.let { localBitmap ->
                parseSaveResult(
                    fileController.save(
                        saveTarget = ImageSaveTarget(
                            imageInfo = ImageInfo(
                                imageFormat = imageFormat,
                                width = localBitmap.width,
                                height = localBitmap.height
                            ),
                            originalUri = "",
                            sequenceNumber = null,
                            data = imageCompressor.compressAndTransform(
                                image = localBitmap,
                                imageInfo = ImageInfo(
                                    imageFormat = imageFormat,
                                    width = localBitmap.width,
                                    height = localBitmap.height
                                )
                            )
                        ),
                        keepOriginalMetadata = false,
                        oneTimeSaveLocationUri = oneTimeSaveLocationUri
                    )
                )
                _isImageLoading.value = false
            }
        }
    }

    private fun Bitmap.overlay(
        overlay: Bitmap,
        percent: Float
    ): Bitmap = overlay.copy(overlay.safeConfig, true)
        .apply { setHasAlpha(true) }
        .applyCanvas {
            val split = (width * percent / 100).roundToInt().coerceIn(0, width)
            if (split == 0) return@applyCanvas

            val image = createScaledBitmap(width, height)
            clipRect(0, 0, split, height)
            drawBitmap(image)
        }

    private fun getOverlappedImage(): Bitmap? {
        return bitmapData?.ifNotEmpty { before, after ->
            before.image.overlay(
                overlay = after.image,
                percent = compareProgress
            )
        }
    }

    private suspend fun getResultImage(): Bitmap? = coroutineScope {
        when (compareType) {
            CompareType.PixelByPixel -> imageTransformer.transform(
                image = bitmapData?.first?.image ?: return@coroutineScope null,
                transformations = listOf(createPixelByPixelTransformation().asDomain())
            )

            CompareType.Slide -> getOverlappedImage()
            else -> null
        }
    }

    fun getImagePreview(): Bitmap? = when (compareType) {
        CompareType.PixelByPixel -> bitmapData?.first?.image
        CompareType.Slide -> getOverlappedImage()
        else -> null
    }

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _isImageLoading.value = false
    }

    fun setCompareType(value: CompareType) {
        _compareType.update { value }
        if (value == CompareType.PixelByPixel) {
            setCompareProgress(4f)
        }
    }

    fun cacheCurrentImage(
        imageFormat: ImageFormat,
    ) {
        savingJob = trackProgress {
            _isImageLoading.value = true
            getResultImage()?.let {
                shareProvider.cacheImage(
                    image = it,
                    imageInfo = ImageInfo(
                        imageFormat = imageFormat,
                        width = it.width,
                        height = it.height
                    )
                )
            }?.let { uri ->
                Clipboard.copy(uri.toUri())
            }
            _isImageLoading.value = false
        }
    }

    fun createPixelByPixelTransformation(): Transformation =
        GenericTransformation<Bitmap> { first ->
            ImageDiffTool.highlightDifferences(
                input = first,
                other = bitmapData?.second?.image
                    ?: return@GenericTransformation first,
                comparisonType = ComparisonType.valueOf(pixelByPixelCompareState.comparisonType.name),
                highlightColor = pixelByPixelCompareState.highlightColor.toArgb(),
                threshold = compareProgress
            ).also { result ->
                _pixelByPixelCompareState.update {
                    it.copy(score = result.score.toFloat().roundToTwoDigits())
                }
            }.highlightedBitmap
        }.toCoil()

    override fun assistantContext() = screen.assistantContext(
        listOfNotNull(bitmapData?.first?.uri, bitmapData?.second?.uri)
    )

    @Composable
    override fun Content() = CompareContent(this)

}