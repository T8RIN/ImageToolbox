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

package com.t8rin.imagetoolbox.feature.ascii_art.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import coil3.transform.Transformation
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.filters.domain.FilterProvider
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.copy
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.imagetoolbox.core.settings.presentation.model.asFontType
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.toCoil
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.ascii_art.domain.AsciiConverter
import com.t8rin.imagetoolbox.feature.ascii_art.presentation.AsciiArtContent
import com.t8rin.imagetoolbox.feature.ascii_art.presentation.AsciiArtScreen
import com.t8rin.imagetoolbox.feature.ascii_art.presentation.screenLogic.AsciiArtComponent.HistorySnapshot
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class AsciiArtComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: AsciiArtScreen,
    @Assisted val onGoBack: () -> Unit,
    private val imageGetter: ImageGetter<Bitmap>,
    private val asciiConverter: AsciiConverter<Bitmap>,
    private val filterProvider: FilterProvider<Bitmap>,
    settingsProvider: SettingsProvider,
    dispatchersHolder: DispatchersHolder
) : BaseHistoryComponent<HistorySnapshot>(
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext
), ScreenComponent {

    val initialUri get() = screen.uri

    private val _uri: MutableState<Uri> = mutableStateOf(Uri.EMPTY)
    val uri: Uri by _uri

    private val _asciiParams: MutableState<Filter.Ascii.Value> =
        mutableStateOf(createUiFilter(Filter.Ascii::class).value.copy(isGrayscale = true))
    val asciiParams: Filter.Ascii.Value by _asciiParams

    val gradient: String get() = asciiParams.gradient
    val fontSize: Float get() = asciiParams.fontSize

    private val _isInvertImage: MutableState<Boolean> = mutableStateOf(false)
    val isInvertImage: Boolean by _isInvertImage

    init {
        debounce {
            initialUri?.let(::setUri)
        }

        settingsProvider.settingsState.onEach { settings ->
            _asciiParams.update { it.copy(font = settings.font.asFontType()) }
        }.launchIn(componentScope)
    }

    fun setUri(uri: Uri) {
        clearHistory()
        registerChangesCleared()
        _uri.update { uri }
        if (uri != Uri.EMPTY) {
            resetHistory()
        }
    }

    fun convertToAsciiString(
        onSuccess: (String) -> Unit
    ) {
        debouncedImageCalculation {
            imageGetter.getImage(uri)?.let { image ->
                onSuccess(
                    asciiConverter.imageToAscii(
                        image = image,
                        fontSize = fontSize,
                        gradient = gradient,
                        isInverted = isInvertImage
                    )
                )
            }
        }
    }

    fun setGradient(gradient: String) {
        if (asciiParams.gradient != gradient) {
            updateWithHistory {
                _asciiParams.update {
                    it.copy(gradient = gradient)
                }
            }
        }
    }

    fun setFontSize(fontSize: Float) {
        if (asciiParams.fontSize != fontSize) {
            updateWithHistory {
                _asciiParams.update {
                    it.copy(fontSize = fontSize)
                }
            }
        }
    }

    fun toggleIsInvertImage() {
        finalizePendingHistoryTransaction()
        val beforeSnapshot = currentHistorySnapshot()
        _isInvertImage.update { !it }
        commitHistoryFrom(beforeSnapshot)
    }

    fun getAsciiTransformations(): List<Transformation> = buildList {
        if (isInvertImage) add(createUiFilter(Filter.Negative::class))
        add(createUiFilter(Filter.Ascii::class, asciiParams))
    }.map {
        filterProvider.filterToTransformation(it).toCoil()
    }

    override fun currentHistorySnapshot(): HistorySnapshot = HistorySnapshot(
        uri = uri,
        asciiParams = asciiParams,
        isInvertImage = isInvertImage
    )

    override fun applyHistorySnapshot(snapshot: HistorySnapshot) {
        _uri.update { snapshot.uri }
        _asciiParams.update { snapshot.asciiParams }
        _isInvertImage.update { snapshot.isInvertImage }
    }

    data class HistorySnapshot(
        val uri: Uri = Uri.EMPTY,
        val asciiParams: Filter.Ascii.Value = createUiFilter(Filter.Ascii::class).value.copy(
            isGrayscale = true
        ),
        val isInvertImage: Boolean = false
    )

    override fun assistantContext() = screen.assistantContext(
        listOf(uri),
        "fontSize" to fontSize,
        "invertImage" to isInvertImage
    )

    @Composable
    override fun Content() = AsciiArtContent(this)
}