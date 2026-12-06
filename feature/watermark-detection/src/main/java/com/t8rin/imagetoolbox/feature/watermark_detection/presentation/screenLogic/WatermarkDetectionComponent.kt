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

package com.t8rin.imagetoolbox.feature.watermark_detection.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.watermarking.domain.HiddenWatermark
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import com.t8rin.opencv_tools.forensics.BlindWatermarkEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

class WatermarkDetectionComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val initialUri: Uri?,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val imageGetter: ImageGetter<Bitmap>,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val watermarkApplier: WatermarkApplier<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext) {

    init {
        debounce {
            initialUri?.let(::setUri)
        }
    }

    private val _selectedUri = mutableStateOf(Uri.EMPTY)
    val selectedUri: Uri by _selectedUri

    private val _bitmap: MutableState<Bitmap?> = mutableStateOf(null)
    val bitmap: Bitmap? by _bitmap

    private val _currentHiddenWatermark: MutableState<HiddenWatermark?> = mutableStateOf(null)
    val currentHiddenWatermark: HiddenWatermark? by _currentHiddenWatermark

    private val _isCheckingHiddenWatermark: MutableState<Boolean> = mutableStateOf(false)
    val isCheckingHiddenWatermark: Boolean by _isCheckingHiddenWatermark

    private var checkJob: Job? by smartJob()

    fun setUri(uri: Uri) {
        if (uri == Uri.EMPTY) return
        componentScope.launch {
            _selectedUri.value = uri
            _isImageLoading.value = true
            _currentHiddenWatermark.value = null
            imageGetter.getImageAsync(
                uri = uri.toString(),
                originalSize = true,
                onGetImage = { data ->
                    _bitmap.value = data.image
                    _isImageLoading.value = false
                    checkHidden(data.image)
                },
                onFailure = {
                    _isImageLoading.value = false
                    AppToastHost.showFailureToast(it)
                }
            )
        }
    }

    private fun checkHidden(bmp: Bitmap) {
        _currentHiddenWatermark.value = null
        checkJob = componentScope.launch {
            _isCheckingHiddenWatermark.value = true
            try {
                _currentHiddenWatermark.value = watermarkApplier.checkHiddenWatermark(bmp)
            } finally {
                if (checkJob === coroutineContext[Job]) {
                    _isCheckingHiddenWatermark.value = false
                }
            }
        }
    }

    suspend fun extractAndroidWm(isLSB: Boolean?): HiddenWatermark? {
        val bmp = bitmap ?: return null
        return withContext(defaultDispatcher) {
            watermarkApplier.checkHiddenWatermark(bmp, isLSB)
        }
    }

    suspend fun extractBlindText(
        bitLength: Int,
        passwordImg: Int,
        passwordWm: Int
    ): String? {
        val bmp = bitmap ?: return null
        return withContext(defaultDispatcher) {
            BlindWatermarkEngine.extractText(
                input = bmp,
                bitLength = bitLength,
                passwordImg = passwordImg,
                passwordWm = passwordWm
            )
        }
    }

    suspend fun extractBlindImage(
        width: Int,
        height: Int,
        passwordImg: Int,
        passwordWm: Int
    ): Bitmap? {
        val bmp = bitmap ?: return null
        return withContext(defaultDispatcher) {
            BlindWatermarkEngine.extractImage(
                input = bmp,
                width = width,
                height = height,
                passwordImg = passwordImg,
                passwordWm = passwordWm
            )
        }
    }

    fun shareBitmap(bmp: Bitmap) {
        componentScope.launch {
            shareProvider.shareImage(
                image = bmp,
                imageInfo = ImageInfo(
                    width = bmp.width,
                    height = bmp.height,
                    imageFormat = ImageFormat.Png.Lossless
                ),
                onComplete = {}
            )
        }
    }

    fun shareUri(uri: String) {
        componentScope.launch {
            shareProvider.shareUri(
                uri = uri,
                onComplete = {}
            )
        }
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            initialUri: Uri?,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit,
        ): WatermarkDetectionComponent
    }
}
