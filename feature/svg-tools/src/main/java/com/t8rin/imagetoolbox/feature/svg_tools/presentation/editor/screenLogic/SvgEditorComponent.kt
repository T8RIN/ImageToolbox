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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.editor.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.SvgDocument
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.common.decodeSvgSource
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.common.encodeSvgSource
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.editor.SvgEditorContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class SvgEditorComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: SvgToolsScreen.Editor,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val fileController: FileController,
    private val imageGetter: ImageGetter<Bitmap>,
    private val shareProvider: ShareProvider,
    dispatchersHolder: DispatchersHolder
) : BaseHistoryComponent<String>(dispatchersHolder, componentContext), ScreenComponent {

    private val _source = mutableStateOf("")
    val source by _source

    private val _filename = mutableStateOf("image.svg")
    val filename by _filename

    private val _previewBitmap = mutableStateOf<Bitmap?>(null)
    val previewBitmap by _previewBitmap

    private val _previewError = mutableStateOf<String?>(null)
    val previewError by _previewError

    private val _isSaving = mutableStateOf(false)
    val isSaving by _isSaving

    private var savedSource by mutableStateOf<String?>(null)
    private var documentId = 0
    private var openingJob: Job? by smartJob()
    private var previewJob: Job? by smartJob()

    val hasDocument: Boolean
        get() = savedSource != null

    override val haveChanges: Boolean
        get() = hasDocument && source != savedSource

    val canSave: Boolean
        get() = source.isNotBlank() && !isImageLoading && !isSaving

    init {
        screen.uri?.let(::openSvg)
    }

    override fun currentHistorySnapshot(): String = source

    override fun applyHistorySnapshot(snapshot: String) {
        openingJob = null
        _isImageLoading.update { false }
        _source.update { snapshot }
        updatePreview()
    }

    fun updateSource(value: String) {
        if (!hasDocument || source == value) return
        beginPendingHistoryTransaction()
        applyHistorySnapshot(value)
        schedulePendingHistoryCommit()
    }

    fun createSvg() {
        openingJob = null
        _isImageLoading.update { false }
        setDocument(DefaultSource, "image.svg")
    }

    fun openSvg(uri: Uri) {
        _isImageLoading.update { true }
        openingJob = componentScope.launch {
            runSuspendCatching {
                withContext(ioDispatcher) {
                    val text = decodeSvgSource(fileController.readBytes(uri.toString()))
                    if (text.isBlank()) return@withContext null
                    val name = uri.filename()?.substringAfterLast('/')?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() }
                    text to "${name ?: "image"}.svg"
                }
            }.onSuccess { document ->
                if (document == null) {
                    AppToastHost.showFailureToast(R.string.failed_to_open)
                    return@onSuccess
                }
                val [text, name] = document
                setDocument(text, name)
            }.onFailure(AppToastHost::showFailureToast)
            _isImageLoading.update { false }
        }
    }

    private fun setDocument(text: String, name: String) {
        documentId++
        _source.update { text }
        savedSource = text
        _filename.update { name }
        _previewBitmap.update { null }
        _previewError.update { null }
        resetHistory()
        updatePreview()
    }

    fun saveSvg(uri: Uri) {
        val text = source
        val id = documentId
        withSvgBytes { bytes ->
            fileController.writeBytes(uri.toString()) { output ->
                output.use { it.writeBytes(bytes) }
            }.also(::parseFileSaveResult).onSuccess {
                if (id == documentId) savedSource = text
            }
        }
    }

    fun shareSvg() {
        val name = filename
        withSvgBytes { bytes ->
            shareProvider.shareByteArray(byteArray = bytes, filename = name)
        }
    }

    fun cacheSvg(onComplete: (Uri) -> Unit) {
        val name = filename
        withSvgBytes { bytes ->
            shareProvider.cacheByteArray(byteArray = bytes, filename = name)
                ?.toUri()?.let(onComplete)
        }
    }

    private fun withSvgBytes(action: suspend (ByteArray) -> Unit) {
        if (!canSave) return
        val text = source
        _isSaving.update { true }
        componentScope.launch {
            try {
                runSuspendCatching {
                    val bytes = withContext(encodingDispatcher) { text.encodeSvgSource() }
                    action(bytes)
                }.onFailure(AppToastHost::showFailureToast)
            } finally {
                _isSaving.update { false }
            }
        }
    }

    private fun updatePreview() {
        val text = source
        previewJob = componentScope.launch {
            delay(180)
            runSuspendCatching {
                withContext(decodingDispatcher) {
                    imageGetter.getImage(data = SvgDocument.parse(text))
                }
            }.onSuccess { bitmap ->
                _previewBitmap.update { bitmap }
                _previewError.update { if (bitmap == null) getString(R.string.invalid_svg) else null }
            }.onFailure { throwable ->
                _previewBitmap.update { null }
                _previewError.update {
                    throwable.localizedMessage ?: getString(R.string.invalid_svg)
                }
            }
        }
    }

    @Composable
    override fun Content() = SvgEditorContent(this)

    private companion object {
        val DefaultSource = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
                <circle cx="50" cy="50" r="40" fill="#6750A4"/>
            </svg>
        """.trimIndent()
    }
}
