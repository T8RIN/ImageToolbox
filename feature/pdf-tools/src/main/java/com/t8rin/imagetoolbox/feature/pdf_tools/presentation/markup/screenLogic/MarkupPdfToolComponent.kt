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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.distinctUris
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupPage
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageEdits
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BasePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.MarkupPdfToolContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

class MarkupPdfToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: PdfToolsScreen.Markup,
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

    private val _uri = mutableStateOf(initialUri)
    val uri by _uri

    private val _requestedPage = mutableStateOf<Int?>(null)
    val targetPage get() = _requestedPage.value ?: pageIndex

    override val isImageLoading get() = _requestedPage.value != null

    private val _page = mutableStateOf<PdfMarkupPage?>(null)
    val page by _page

    val pageIndex get() = page?.index ?: 0

    private val _drawMode = mutableStateOf(PdfMarkupMode.Draw)
    val drawMode by _drawMode

    private val _drawPathMode = mutableStateOf<DrawPathMode>(DrawPathMode.Free)
    val drawPathMode by _drawPathMode

    private val _edits = mutableStateOf(emptyMap<Int, PdfPageEdits>())
    val edits by _edits
    val pageEdits: PdfPageEdits get() = edits[pageIndex] ?: PdfPageEdits()

    private val _history = mutableStateOf(emptyList<Change>())
    private val _undone = mutableStateOf(emptyList<Change>())

    val canUndo: Boolean get() = _history.value.isNotEmpty()
    val canRedo: Boolean get() = _undone.value.isNotEmpty()

    private var savedEdits = emptyMap<Int, PdfPageEdits>()
    private var pageJob: Job? by smartJob()

    init {
        checkSelectedPdf(initialUri)
    }

    override fun getKey(): Pair<String, Uri?> = "marked" to uri

    fun setUri(uri: Uri?) {
        if (uri == this.uri && page != null) return

        pageJob = null
        _requestedPage.value = null
        _page.value = null
        _history.value = emptyList()
        _undone.value = emptyList()
        _edits.value = emptyMap()
        savedEdits = emptyMap()
        registerChangesCleared()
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
            onSuccess = { if (it == this.uri) selectPage(0) }
        )
    }

    fun selectPage(index: Int) {
        val source = uri ?: return
        val removed = edits[index]?.removed.orEmpty()
        if (index == pageIndex && removed == page?.removed) {
            pageJob = null
            _requestedPage.value = null
            return
        }

        _requestedPage.value = index
        pageJob = componentScope.launch {
            runSuspendCatching {
                pdfManager.getMarkupPage(
                    uri = source.toString(),
                    index = index,
                    removed = removed
                )
            }.onSuccess {
                ensureActive()
                _page.value = it
            }.onFailure(AppToastHost::showFailureToast)
            _requestedPage.value = null
            if (index != pageIndex && page?.removed != pageEdits.removed) selectPage(pageIndex)
        }
    }

    fun updateDrawMode(drawMode: PdfMarkupMode) {
        _drawMode.update { drawMode }
    }

    fun updateDrawPathMode(drawPathMode: DrawPathMode) {
        _drawPathMode.update { drawPathMode }
    }

    fun addMark(mark: PdfMarkup) {
        val current = pageEdits
        updatePage(current.copy(added = current.added + mark))
    }

    fun clearPage() {
        updatePage(PdfPageEdits())
    }

    fun updatePage(value: PdfPageEdits) {
        val before = pageEdits
        if (page == null || isImageLoading || value == before) return

        val change = Change(
            page = pageIndex,
            before = before,
            after = value
        )
        _history.update { (it + change).takeLast(50) }
        _undone.value = emptyList()
        applyChange(
            index = pageIndex,
            value = value
        )
    }

    fun undo() {
        val change = _history.value.lastOrNull() ?: return
        _history.update { it.dropLast(1) }
        _undone.update { it + change }
        applyChange(
            index = change.page,
            value = change.before
        )
    }

    fun redo() {
        val change = _undone.value.lastOrNull() ?: return
        _undone.update { it.dropLast(1) }
        _history.update { it + change }
        applyChange(
            index = change.page,
            value = change.after
        )
    }

    private fun applyChange(
        index: Int,
        value: PdfPageEdits
    ) {
        _edits.update {
            if (value == PdfPageEdits()) it - index
            else it + (index to value)
        }
        if (edits.isEmpty() || edits == savedEdits) registerChangesCleared()
        else registerChanges()
        selectPage(index)
    }

    private suspend fun export(
        source: Uri,
        changes: Map<Int, PdfPageEdits>
    ): String {
        val processed = if (changes.isEmpty()) {
            shareProvider.cacheDataOrThrow(
                filename = source.filename() ?: createTargetFilename()
            ) { output ->
                val result = fileController.transferBytes(
                    fromUri = source.toString(),
                    to = output
                )
                if (result is SaveResult.Error) throw result.throwable
            }
        } else pdfManager.markupPdf(
            uri = source.toString(),
            edits = changes
        )
        val context = currentCoroutineContext()
        if (!context.isActive) {
            pdfManager.clearPdfCache(processed)
            context.ensureActive()
        }
        return processed
    }

    override fun saveTo(uri: Uri) {
        val changes = edits
        val source = this.uri ?: return
        doSaving {
            val processed = if (changes.isEmpty()) {
                if (source == uri || listOf(source, uri).distinctUris().size == 1) {
                    return@doSaving SaveResult.Skipped()
                }
                null
            } else export(
                source = source,
                changes = changes
            )
            try {
                fileController.transferBytes(
                    fromUri = processed ?: source.toString(),
                    toUri = uri.toString()
                ).onSuccess {
                    if (source == _uri.value) {
                        savedEdits = changes
                        if (edits == changes) registerSave()
                    }
                }
            } finally {
                processed?.let(pdfManager::clearPdfCache)
            }
        }
    }

    override fun performSharing(
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        prepareForSharing(
            onSuccess = {
                shareProvider.shareUris(it.map(Uri::toString))
                onSuccess()
            },
            onFailure = onFailure
        )
    }

    override fun prepareForSharing(
        onSuccess: suspend (List<Uri>) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val changes = edits
        val source = uri ?: return
        doSharing(
            action = {
                val processed = export(
                    source = source,
                    changes = changes
                )
                onSuccess(listOf(processed.toUri()))
            },
            onFailure = onFailure
        )
    }

    private data class Change(
        val page: Int,
        val before: PdfPageEdits,
        val after: PdfPageEdits
    )

    override fun assistantContext() = assistantContext(listOfNotNull(uri))

    @Composable
    override fun Content() = MarkupPdfToolContent(this)
}