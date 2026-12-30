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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compare.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCompareParams
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.MultiPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compare.ComparePdfToolContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class ComparePdfToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: PdfToolsScreen.ComparePdf,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    pdfManager: PdfManager,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : MultiPdfToolComponent(
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext,
    pdfManager = pdfManager
) {
    val initialUris get() = screen.uris

    override val _haveChanges: MutableState<Boolean> = mutableStateOf(!initialUris.isNullOrEmpty())
    override val haveChanges: Boolean by _haveChanges

    private val _firstUri = mutableStateOf(initialUris?.getOrNull(0))
    val firstUri by _firstUri
    private val _secondUri = mutableStateOf(initialUris?.getOrNull(1))
    val secondUri by _secondUri
    override val uris: List<Uri> get() = listOfNotNull(firstUri, secondUri)

    private val comparablePdfs get() = selectedPdfs.takeIf { it.size == 2 }
    override val canProcess: Boolean get() = comparablePdfs != null

    private val _params = mutableStateOf(PdfCompareParams())
    val params by _params

    init {
        checkPdfs()
    }

    fun setFirstUri(uri: Uri?) {
        if (savingJob?.isActive == true) return
        _firstUri.value = uri
        updateChangesState()
        checkPdfs()
    }

    fun setSecondUri(uri: Uri?) {
        if (savingJob?.isActive == true) return
        _secondUri.value = uri
        updateChangesState()
        checkPdfs()
    }

    override fun removeFromSelection(uri: Uri) {
        if (firstUri == uri) _firstUri.value = null
        if (secondUri == uri) _secondUri.value = null
        updateChangesState()
    }

    fun updateParams(params: PdfCompareParams) {
        _params.value = params
        registerChanges()
    }

    private fun updateChangesState() {
        if (firstUri == null && secondUri == null) registerChangesCleared()
        else registerChanges()
    }

    private suspend fun process(pdfs: List<CheckedPdf>): String = pdfManager.comparePdfs(
        firstUri = pdfs[0].readableUri.toString(),
        secondUri = pdfs[1].readableUri.toString(),
        params = params
    )

    override fun saveTo(uri: Uri) {
        val inputs = comparablePdfs ?: return
        doSaving {
            fileController.transferBytes(
                fromUri = process(inputs),
                toUri = uri.toString()
            ).onSuccess(::registerSave)
        }
    }

    override fun performSharing(onSuccess: () -> Unit, onFailure: (Throwable) -> Unit) {
        prepareForSharing(
            onSuccess = {
                shareProvider.shareUris(it.map(Uri::toString))
                registerSave()
                onSuccess()
            },
            onFailure = onFailure
        )
    }

    override fun prepareForSharing(
        onSuccess: suspend (List<Uri>) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val inputs = comparablePdfs ?: return
        doSharing(
            action = { onSuccess(listOf(process(inputs).toUri())) },
            onFailure = onFailure
        )
    }

    @Composable
    override fun Content() = ComparePdfToolContent(this)
}
