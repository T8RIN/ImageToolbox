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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.merge.screenLogic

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
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.MultiPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.merge.MergePdfToolContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class MergePdfToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: PdfToolsScreen.Merge,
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

    private val _uris: MutableState<List<Uri>> = mutableStateOf(initialUris.orEmpty())
    override val uris by _uris

    init {
        checkPdfs()
    }

    override fun removeFromSelection(uri: Uri) {
        _uris.update { files -> files.filterNot { it == uri } }
        if (uris.isEmpty()) registerChangesCleared()
    }

    fun setUris(uris: List<Uri>) {
        if (savingJob?.isActive == true) return
        registerChanges()
        _uris.update { uris }
        checkPdfs()
    }

    fun addUris(uris: List<Uri>) {
        if (savingJob?.isActive == true) return
        _uris.update { (it + uris).distinct() }
        checkPdfs()
    }

    fun removeAt(index: Int) {
        if (savingJob?.isActive == true) return
        _uris.update { it.toMutableList().apply { removeAt(index) } }
        checkPdfs()
    }

    override fun saveTo(
        uri: Uri
    ) {
        val inputs = selectedPdfs.map { it.readableUri.toString() }
        if (inputs.isEmpty()) return
        doSaving {
            val processed = pdfManager.mergePdfs(inputs)

            fileController.transferBytes(
                fromUri = processed,
                toUri = uri.toString()
            ).onSuccess(::registerSave)
        }
    }

    override fun performSharing(
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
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
        val inputs = selectedPdfs.map { it.readableUri.toString() }
        if (inputs.isEmpty()) return
        doSharing(
            action = {
                onSuccess(listOf(pdfManager.mergePdfs(inputs).toUri()))
                registerSave()
            },
            onFailure = onFailure
        )
    }

    @Composable
    override fun Content() = MergePdfToolContent(this)
}