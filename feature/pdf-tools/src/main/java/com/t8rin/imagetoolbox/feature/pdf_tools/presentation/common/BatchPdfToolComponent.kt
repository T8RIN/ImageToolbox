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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.uiPath
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import kotlinx.coroutines.withContext

abstract class BatchPdfToolComponent internal constructor(
    val initialUris: List<Uri>?,
    componentContext: ComponentContext,
    onGoBack: () -> Unit,
    onNavigate: (Screen) -> Unit,
    pdfManager: PdfManager,
    protected val shareProvider: ShareProvider,
    protected val fileController: FileController,
    dispatchersHolder: DispatchersHolder,
    private val filenameKey: String = "",
    private val registerSaveOnEdit: Boolean = true
) : MultiPdfToolComponent(
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext,
    pdfManager = pdfManager
) {
    private val _uris = mutableStateOf(emptyList<Uri>())
    override val uris by _uris
    private val _selectedUri = mutableStateOf<Uri?>(null)
    val selectedUri by _selectedUri
    val previewUri: Uri? get() = previewUri(selectedUri)
    val pageCount: Int get() = pageCount(selectedUri)

    private val _done = mutableIntStateOf(0)
    val done by _done
    private val _failedSaves = mutableStateOf(emptyList<Pair<Uri, String>>())
    internal val failedSaves by _failedSaves

    init {
        initialUris?.let(::setUris)
    }

    fun setUris(uris: List<Uri>) {
        if (savingJob?.isActive != true) replaceUris(uris)
    }

    protected fun replaceUris(uris: List<Uri>) {
        updateSelection(uris.filterNot { it == Uri.EMPTY }.distinct())
        checkPdfs()
    }

    fun selectUri(uri: Uri) {
        if (uri in uris) _selectedUri.value = uri
    }

    fun removeUri(uri: Uri) = setUris(uris - uri)

    override fun removeFromSelection(uri: Uri) {
        updateSelection(uris - uri)
    }

    private fun updateSelection(selection: List<Uri>) {
        _uris.value = selection
        if (selectedUri !in selection) _selectedUri.value = selection.firstOrNull()
        if (selection.isEmpty()) registerChangesCleared() else registerChanges()
    }

    override fun dismissPassword() {
        if (uris.size > 1) super.dismissPassword() else onGoBack()
    }

    protected open fun createFilename(uri: Uri?): String =
        pdfManager.createTempName(key = filenameKey, uri = uri?.toString())

    override fun createTargetFilename(): String = createFilename(selectedUri)

    protected abstract suspend fun processPdf(uri: String): String

    protected open suspend fun savePdf(
        input: String,
        output: Uri
    ): SaveResult {
        val uri = processPdf(input)
        return try {
            fileController.transferBytes(
                fromUri = uri,
                toUri = output.toString()
            )
        } finally {
            pdfManager.clearPdfCache(uri)
        }
    }

    override fun saveTo(uri: Uri) {
        val pdf = selectedPdfs.singleOrNull() ?: return
        if (savingJob?.isActive == true) return
        doSaving { savePdf(pdf.readableUri.toString(), uri).onSuccess(::registerSave) }
    }

    internal fun dismissFailedSaves() {
        _failedSaves.value = emptyList()
    }

    fun saveToFolder(uri: Uri) {
        val pdfs = selectedPdfs
        if (pdfs.isEmpty() || savingJob?.isActive == true) return
        dismissFailedSaves()
        doSharing(
            action = {
                val [folder, path] = withContext(ioDispatcher) {
                    val path = uri.uiPath(uri.toString())
                    val folder = DocumentFile.fromTreeUri(appContext, uri)
                        ?: error(getString(R.string.no_such_directory, path))
                    folder to path
                }
                val results = mapPdfs(
                    pdfs = pdfs,
                    onFailure = { _, error -> SaveResult.Error.Exception(error) },
                    action = { saveInFolder(folder, it, path) }
                )
                val failures = pdfs.zip(results).mapNotNull { [pdf, result] ->
                    val reason = when (result) {
                        SaveResult.Error.MissingPermissions -> getString(R.string.no_permissions)
                        is SaveResult.Error.Exception -> result.throwable.localizedMessage
                            ?.takeIf(String::isNotBlank) ?: getString(R.string.processing_failed)

                        else -> return@mapNotNull null
                    }
                    pdf.originalUri to reason
                }
                if (failures.isEmpty()) {
                    if (results.all { it is SaveResult.Success }) registerSave()
                    parseSaveResults(results)
                } else {
                    results.filterIsInstance<SaveResult.Success>().firstOrNull()?.let { result ->
                        AppToastHost.showToast(
                            message = result.message
                                ?: getString(R.string.saved_to_without_filename, path),
                            icon = Icons.Rounded.Save
                        )
                    }
                    _failedSaves.value = failures
                }
            },
            onFailure = AppToastHost::showFailureToast
        )
    }

    private suspend fun saveInFolder(
        folder: DocumentFile,
        pdf: CheckedPdf,
        path: String
    ): SaveResult = withContext(ioDispatcher) {
        val output = folder.createFile(mimeType.entry, createFilename(pdf.originalUri))
            ?: error(getString(R.string.error_while_saving))
        var result: SaveResult? = null
        try {
            result = savePdf(pdf.readableUri.toString(), output.uri)
            when (result) {
                is SaveResult.Success -> result.copy(savingPath = path)
                is SaveResult.Error.Exception -> throw result.throwable
                else -> result
            }
        } finally {
            if (result !is SaveResult.Success) output.delete()
        }
    }

    override fun performSharing(onSuccess: () -> Unit, onFailure: (Throwable) -> Unit) =
        processPdfs(
            process = ::processPdf,
            onSuccess = {
                shareProvider.shareUris(it)
                if (it.size == uris.size) {
                    registerSave()
                    onSuccess()
                }
            },
            onFailure = onFailure
        )

    override fun prepareForSharing(
        onSuccess: suspend (List<Uri>) -> Unit,
        onFailure: (Throwable) -> Unit
    ) = processPdfs(
        process = ::processPdf,
        onSuccess = {
            onSuccess(it.map(String::toUri))
            if (registerSaveOnEdit && it.size == uris.size) registerSave()
        },
        onFailure = onFailure
    )

    protected fun <T : Any> processPdfs(
        process: suspend (String) -> T,
        onSuccess: suspend (List<T>) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val pdfs = selectedPdfs
        if (pdfs.isEmpty() || savingJob?.isActive == true) return
        doSharing(
            action = {
                val outputs = mapPdfs(
                    pdfs = pdfs,
                    onFailure = { pdf, error ->
                        onFailure(if (pdfs.size == 1) error else pdfFailure(pdf.originalUri, error))
                        null
                    },
                    action = { process(it.readableUri.toString()) }
                ).filterNotNull()
                if (outputs.isNotEmpty()) onSuccess(outputs)
            },
            onFailure = onFailure
        )
    }

    private suspend fun <T> KeepAliveService.mapPdfs(
        pdfs: List<CheckedPdf>,
        onFailure: suspend (CheckedPdf, Throwable) -> T,
        action: suspend (CheckedPdf) -> T
    ): List<T> {
        _done.intValue = 0
        return pdfs.mapIndexed { index, pdf ->
            val result = runSuspendCatching { action(pdf) }.getOrElse { onFailure(pdf, it) }
            if (pdfs.size > 1) {
                _done.intValue = index + 1
                updateProgress(done = done, total = pdfs.size)
            }
            result
        }
    }
}
