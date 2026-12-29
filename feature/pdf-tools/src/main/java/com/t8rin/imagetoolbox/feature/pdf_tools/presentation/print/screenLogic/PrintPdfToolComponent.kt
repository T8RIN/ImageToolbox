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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.print.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PrintPdfParams
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BatchPdfToolComponent
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.withContext

class PrintPdfToolComponent @AssistedInject internal constructor(
    @Assisted initialUris: List<Uri>?,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    pdfManager: PdfManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BatchPdfToolComponent(
    initialUris = initialUris,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext,
    pdfManager = pdfManager,
    shareProvider = shareProvider,
    fileController = fileController,
    filenameKey = "printed"
) {
    private val _params: MutableState<PrintPdfParams> =
        mutableStateOf(PrintPdfParams())
    val params by _params

    fun updateParams(params: PrintPdfParams) {
        registerChanges()
        _params.update { params }
    }

    internal fun prepareForPrinting(
        onReady: (uri: String, name: String, pageCount: Int, onFinish: () -> Unit) -> Unit
    ) {
        val pdfs = selectedPdfs
        val settings = params
        val temporaryFiles = mutableSetOf<String>()
        processPdfs(
            process = {
                pdfManager.printPdf(
                    uri = it,
                    params = settings
                ).also(temporaryFiles::add)
            },
            onSuccess = { outputs ->
                if (outputs.size == pdfs.size) {
                    val uri = outputs.singleOrNull()
                        ?: pdfManager.mergePdfs(outputs).also(temporaryFiles::add)
                    val name = createFilename(pdfs.singleOrNull()?.originalUri)
                    val count = pdfs.sumOf { settings.sheetPages(it.pageCount).size }
                    withContext(uiDispatcher) {
                        onReady(uri, name, count) { pdfManager.clearPdfCache(uri) }
                        temporaryFiles.remove(uri)
                    }
                }
            },
            onFailure = AppToastHost::showFailureToast
        )
        savingJob?.invokeOnCompletion {
            temporaryFiles.forEach(pdfManager::clearPdfCache)
        }
    }

    override suspend fun processPdf(uri: String): String = pdfManager.printPdf(
        uri = uri,
        params = params
    )

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            initialUris: List<Uri>?,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit,
        ): PrintPdfToolComponent
    }
}