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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.preview.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.canUseNewPdf
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BasePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.preview.PreviewPdfToolContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive

class PreviewPdfToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: PdfToolsScreen.Preview,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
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

    private val _uri: MutableState<Uri?> = mutableStateOf(initialUri)
    val uri by _uri

    private val _previewUri = mutableStateOf<Uri?>(null)
    val previewUri by _previewUri

    private var previewJob: Job? by smartJob()

    init {
        checkSelectedPdf(initialUri)
        doOnDestroy { clearPreview() }
    }

    fun setUri(uri: Uri?) {
        registerChangesCleared()
        clearPreview()
        _uri.update { uri }
        checkSelectedPdf(uri)
    }

    private fun checkSelectedPdf(uri: Uri?) {
        checkPdf(
            uri = uri,
            onDecrypted = {
                if (this.uri == uri) _uri.value = it
                else pdfManager.clearPdfCache(it.toString())
            },
            onSuccess = ::preparePreview
        )
    }

    private fun preparePreview(source: Uri) {
        if (source != uri) return
        if (!canUseNewPdf()) {
            _previewUri.value = source
            return
        }

        _isImageLoading.value = true
        previewJob = componentScope.launch {
            val preview = runSuspendCatching {
                pdfManager.getPdfPreview(source.toString()).toUri()
            }.getOrNull()

            if (isActive) {
                _previewUri.value = preview
                _isImageLoading.value = false
            } else if (preview != null && preview != source) {
                pdfManager.clearPdfCache(preview.toString())
            }
        }
    }

    private fun clearPreview() {
        previewJob = null
        _isImageLoading.value = false
        previewUri?.takeIf { it != uri }?.let { pdfManager.clearPdfCache(it.toString()) }
        _previewUri.value = null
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
        doSharing(
            action = {
                shareProvider.cacheData(
                    writeData = { writeable ->
                        fileController.transferBytes(
                            fromUri = _uri.value.toString(),
                            to = writeable
                        )
                    },
                    filename = _uri.value?.filename() ?: createTargetFilename()
                )?.let {
                    onSuccess(listOf(it.toUri()))
                    registerSave()
                }
            },
            onFailure = onFailure
        )
    }

    override fun assistantContext() = assistantContext(listOfNotNull(uri))

    @Composable
    override fun Content() = PreviewPdfToolContent(this)
}