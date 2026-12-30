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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.dark_mode.screenLogic

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfDarkModeParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfDarkModeTheme
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.dark_mode.PdfDarkModeToolContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class PdfDarkModeToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: PdfToolsScreen.DarkMode,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    pdfManager: PdfManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BatchPdfToolComponent(
    initialUris = screen.uris,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext,
    pdfManager = pdfManager,
    shareProvider = shareProvider,
    fileController = fileController,
    filenameKey = "dark_mode"
) {
    private val _params: MutableState<PdfDarkModeParams> = mutableStateOf(PdfDarkModeParams())
    val params by _params

    fun updateTheme(theme: PdfDarkModeTheme) {
        registerChanges()
        _params.update { it.copy(theme = theme) }
    }

    fun updateCustomColor(color: Color) {
        registerChanges()
        _params.update { it.copy(customColor = color.toArgb()) }
    }

    fun updateCustomBlendMode(blendMode: BlendingMode) {
        registerChanges()
        _params.update { it.copy(customBlendMode = blendMode) }
    }

    override suspend fun processPdf(uri: String): String = pdfManager.convertToDarkMode(
        uri = uri,
        params = params
    )

    @Composable
    override fun Content() = PdfDarkModeToolContent(this)
}
