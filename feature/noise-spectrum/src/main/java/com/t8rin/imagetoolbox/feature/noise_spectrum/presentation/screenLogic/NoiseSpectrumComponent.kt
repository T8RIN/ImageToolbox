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

package com.t8rin.imagetoolbox.feature.noise_spectrum.presentation.screenLogic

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
import com.t8rin.opencv_tools.forensics.ImageForensics
import com.t8rin.opencv_tools.forensics.NoiseChannel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

class NoiseSpectrumComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val initialUri: Uri?,
    @Assisted val onGoBack: () -> Unit,
    private val imageGetter: ImageGetter<Bitmap>,
    private val shareProvider: ImageShareProvider<Bitmap>,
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

    private val _noiseReport: MutableState<ImageForensics.NoiseAnalysisReport?> = mutableStateOf(null)
    val noiseReport: ImageForensics.NoiseAnalysisReport? by _noiseReport

    private val _spectrumReport: MutableState<ImageForensics.SpectrumAnalysisReport?> = mutableStateOf(null)
    val spectrumReport: ImageForensics.SpectrumAnalysisReport? by _spectrumReport

    private val _isAnalyzing: MutableState<Boolean> = mutableStateOf(false)
    val isAnalyzing: Boolean by _isAnalyzing

    private var analysisJob: Job? by smartJob()

    fun setUri(uri: Uri) {
        if (uri == Uri.EMPTY) return
        componentScope.launch {
            _selectedUri.value = uri
            _isImageLoading.value = true
            _noiseReport.value = null
            _spectrumReport.value = null
            imageGetter.getImageAsync(
                uri = uri.toString(),
                originalSize = true,
                onGetImage = { data ->
                    _bitmap.value = data.image
                    _isImageLoading.value = false
                },
                onFailure = {
                    _isImageLoading.value = false
                    AppToastHost.showFailureToast(it)
                }
            )
        }
    }

    fun runNoiseAnalysis(
        kernelSize: Int,
        amplification: Float,
        channel: NoiseChannel
    ) {
        val bmp = bitmap ?: return
        analysisJob = componentScope.launch {
            _isAnalyzing.value = true
            try {
                _noiseReport.value = withContext(defaultDispatcher) {
                    ImageForensics.analyzeNoise(
                        input = bmp,
                        kernelSize = kernelSize,
                        amplification = amplification,
                        channel = channel
                    )
                }
            } finally {
                if (analysisJob === coroutineContext[Job]) {
                    _isAnalyzing.value = false
                }
            }
        }
    }

    fun runSpectrumAnalysis(
        windowing: Float,
        contrast: Float,
        showCrosshair: Boolean
    ) {
        val bmp = bitmap ?: return
        analysisJob = componentScope.launch {
            _isAnalyzing.value = true
            try {
                _spectrumReport.value = withContext(defaultDispatcher) {
                    ImageForensics.analyzeSpectrum(
                        input = bmp,
                        windowing = windowing,
                        contrast = contrast,
                        showCrosshair = showCrosshair
                    )
                }
            } finally {
                if (analysisJob === coroutineContext[Job]) {
                    _isAnalyzing.value = false
                }
            }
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

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            initialUri: Uri?,
            onGoBack: () -> Unit,
        ): NoiseSpectrumComponent
    }
}
