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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.screenLogic

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.model.FileSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenameSelectionData
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.common.decodeSvgSource
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgOptimizerContent
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgOptimizerParams
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.screenLogic.SvgOptimizerComponent.HistorySnapshot
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

class SvgOptimizerComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: SvgToolsScreen.Optimizer,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val fileController: FileController,
    private val filenameCreator: FilenameCreator,
    private val shareProvider: ShareProvider,
    dispatchersHolder: DispatchersHolder
) : BaseHistoryComponent<HistorySnapshot>(
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext
), ScreenComponent {

    val initialUris get() = screen.uris

    private val _uris = mutableStateOf<List<Uri>>(emptyList())
    val uris by _uris

    private val _params = mutableStateOf(SvgOptimizerParams.Default)
    val params by _params

    private val _isSaving = mutableStateOf(false)
    val isSaving by _isSaving

    private val _done = mutableIntStateOf(0)
    val done by _done

    private var savingJob: Job? by smartJob()

    init {
        initialUris?.let(::setUris)
    }

    fun save(oneTimeSaveLocationUri: String?) {
        processFiles {
            val results = mapFiles(
                onFailure = { SaveResult.Error.Exception(it) }
            ) { target ->
                fileController.save(
                    saveTarget = target,
                    keepOriginalMetadata = false,
                    oneTimeSaveLocationUri = oneTimeSaveLocationUri,
                    allowOverwrite = false
                )
            }
            if (results.all { it is SaveResult.Success }) registerSave()
            parseSaveResults(results, R.string.failed_to_save_files)
        }
    }

    fun getFilenameSelectionData(): FilenameSelectionData? = FilenameSelectionData(
        mimeType = params.output.mimeType,
        extension = params.output.extension
    ).takeIf { uris.size == 1 }

    fun performSharing() = cacheFiles { shareProvider.shareUris(it) }

    fun prepareForSharing(onSuccess: (List<Uri>) -> Unit) = cacheFiles { files ->
        onSuccess(files.map(String::toUri))
    }

    private fun cacheFiles(onSuccess: suspend (List<String>) -> Unit) {
        processFiles {
            val files = mapFiles(
                onFailure = {
                    AppToastHost.showFailureToast(it)
                    null
                }
            ) { target ->
                shareProvider.cacheDataOrThrow(target.filename) { it.writeBytes(target.data) }
            }.filterNotNull()
            if (files.isNotEmpty()) onSuccess(files)
        }
    }

    private fun processFiles(action: suspend KeepAliveService.() -> Unit) {
        if (isSaving || uris.isEmpty() || !params.isValid) return
        _done.intValue = 0
        _isSaving.update { true }
        savingJob = trackProgress {
            try {
                runSuspendCatching { action() }.onFailure(AppToastHost::showFailureToast)
            } finally {
                _isSaving.update { false }
            }
        }
    }

    private suspend fun <T> KeepAliveService.mapFiles(
        onFailure: (Throwable) -> T,
        action: suspend (FileSaveTarget) -> T
    ): List<T> = withContext(ioDispatcher) {
        val files = uris
        val settings = params
        files.mapIndexed { index, uri ->
            val result = runSuspendCatching {
                val originalUri = uri.toString()
                val bytes = fileController.readBytes(originalUri)
                val name = filenameCreator.getFilename(originalUri)
                val optimized = withContext(defaultDispatcher) {
                    settings.encode(settings.optimizeSvg(decodeSvgSource(bytes), name))
                }
                val filename = filenameCreator.constructImageFilename(
                    saveTarget = ImageSaveTarget(
                        imageInfo = ImageInfo(originalUri = originalUri),
                        originalUri = originalUri,
                        sequenceNumber = index + 1,
                        metadata = null,
                        data = optimized,
                        extension = settings.output.extension
                    ),
                    forceNotAddSizeInFilename = true
                )
                action(
                    FileSaveTarget(
                        originalUri = originalUri,
                        filename = filename,
                        data = optimized,
                        mimeType = settings.output.mimeType,
                        extension = settings.output.extension
                    )
                )
            }.getOrElse(onFailure)
            _done.intValue = index + 1
            updateProgress(done = done, total = files.size)
            result
        }
    }

    fun cancelSaving() {
        savingJob = null
        _isSaving.update { false }
    }

    fun setUris(newUris: List<Uri>) {
        clearHistory()
        registerChangesCleared()
        _uris.update { newUris.distinct() }
        if (_uris.value.isNotEmpty()) {
            resetHistory()
        }
    }

    fun removeUri(uri: Uri) {
        finalizePendingHistoryTransaction()
        val beforeSnapshot = currentHistorySnapshot()
        _uris.update { it - uri }
        commitHistoryFrom(beforeSnapshot)
    }

    fun addUris(list: List<Uri>) {
        finalizePendingHistoryTransaction()
        val beforeSnapshot = currentHistorySnapshot()
        _uris.update { (it + list).distinct() }
        commitHistoryFrom(beforeSnapshot)
    }

    fun updateParams(newParams: SvgOptimizerParams) {
        if (_params.value != newParams) {
            updateWithHistory {
                _params.update { newParams }
            }
        }
    }

    override fun currentHistorySnapshot(): HistorySnapshot = HistorySnapshot(
        uris = uris,
        params = params
    )

    override fun applyHistorySnapshot(snapshot: HistorySnapshot) {
        _uris.update { snapshot.uris }
        _params.update { snapshot.params }
    }

    data class HistorySnapshot(
        val uris: List<Uri> = emptyList(),
        val params: SvgOptimizerParams = SvgOptimizerParams.Default
    )

    @Composable
    override fun Content() = SvgOptimizerContent(this)
}