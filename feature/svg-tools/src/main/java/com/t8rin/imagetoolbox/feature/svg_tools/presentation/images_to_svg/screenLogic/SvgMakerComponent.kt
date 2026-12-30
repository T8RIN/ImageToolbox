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

@file:Suppress("FunctionName")

package com.t8rin.imagetoolbox.feature.svg_tools.presentation.images_to_svg.screenLogic

import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.model.FileSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenameSelectionData
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.onSuccess
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.DownloadableModelHolder
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.svg_tools.domain.SvgManager
import com.t8rin.imagetoolbox.feature.svg_tools.domain.SvgParams
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.images_to_svg.SvgMakerContent
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.images_to_svg.screenLogic.SvgMakerComponent.HistorySnapshot
import com.t8rin.neural_tools.svg.UnlimitedSvg
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job

class SvgMakerComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: SvgToolsScreen.ImagesToSvg,
    @Assisted val onGoBack: () -> Unit,
    private val svgManager: SvgManager,
    private val shareProvider: ShareProvider,
    private val fileController: FileController,
    private val filenameCreator: FilenameCreator,
    dispatchersHolder: DispatchersHolder
) : BaseHistoryComponent<HistorySnapshot>(
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext
), ScreenComponent {

    val initialUris get() = screen.uris

    init {
        debounce {
            initialUris?.let(::setUris)
        }
    }

    private val _uris = mutableStateOf<List<Uri>>(emptyList())
    val uris by _uris

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving by _isSaving

    private val _done: MutableState<Int> = mutableIntStateOf(0)
    val done by _done

    private val _left: MutableState<Int> = mutableIntStateOf(-1)
    val left by _left

    private val _traceStatus = mutableStateOf("")
    val traceStatus by _traceStatus

    val unlimitedSvgModel = DownloadableModelHolder(componentScope, UnlimitedSvg.model)

    private val _params = mutableStateOf(SvgParams.Default)
    val params by _params

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    fun save(
        oneTimeSaveLocationUri: String?
    ) {
        savingJob = trackProgress {
            val results = mutableListOf<SaveResult>()
            convertToSvg(
                onFailure = { results.add(SaveResult.Error.Exception(it)) }
            ) { uri, svgBytes ->
                results.add(
                    fileController.save(
                        saveTarget = SvgSaveTarget(uri, svgBytes),
                        keepOriginalMetadata = false,
                        oneTimeSaveLocationUri = oneTimeSaveLocationUri
                    )
                )
            }
            parseSaveResults(results.onSuccess(::registerSave))
        }
    }

    fun getFilenameSelectionData(): FilenameSelectionData? = FilenameSelectionData(
        mimeType = MimeType.Svg,
        extension = "svg"
    ).takeIf { uris.size == 1 }

    fun performSharing() {
        savingJob = trackProgress {
            val results = mutableListOf<String?>()
            convertToSvg(
                onFailure = AppToastHost::showFailureToast
            ) { uri, svgBytes ->
                results.add(
                    shareProvider.cacheByteArray(
                        byteArray = svgBytes,
                        filename = filename(uri)
                    )
                )
            }
            val files = results.filterNotNull()
            if (files.isNotEmpty()) {
                shareProvider.shareUris(files)
                AppToastHost.showConfetti()
            }
        }
    }

    private suspend fun KeepAliveService.convertToSvg(
        onFailure: (Throwable) -> Unit,
        onResult: suspend (String, ByteArray) -> Unit
    ) {
        val images = uris.map(Uri::toString)
        _done.value = 0
        _left.value = images.size
        _isSaving.value = true

        fun showStatus(status: String, step: Int? = null) {
            _traceStatus.value = step?.toString() ?: status
            updateOrStart(
                title = getString(R.string.unlimited_svg),
                description = if (left > 1) "${done + 1} / $left · $status" else status
            )
        }

        fun nextImage() {
            _done.value++
            if (params.useUnlimitedSvg && done < left) {
                showStatus(getString(R.string.svg_analysis))
            } else {
                updateProgress(done = done, total = left)
            }
        }

        try {
            if (params.useUnlimitedSvg) showStatus(getString(R.string.svg_analysis))
            var lastUpdate = 0L
            svgManager.convertToSvg(
                imageUris = images,
                params = params,
                onFailure = {
                    onFailure(it)
                    nextImage()
                },
                onTraceProgress = { step ->
                    val now = SystemClock.elapsedRealtime()
                    if (step == 0) {
                        showStatus(getString(R.string.svg_generation))
                    } else if (step == 1 || now - lastUpdate >= 1000) {
                        lastUpdate = now
                        showStatus(getString(R.string.svg_generation_step, step), step)
                    }
                }
            ) { uri, svgBytes ->
                onResult(uri, svgBytes)
                nextImage()
            }
        } finally {
            _isSaving.value = false
        }
    }

    private fun filename(
        uri: String
    ): String = filenameCreator.constructImageFilename(
        ImageSaveTarget(
            imageInfo = ImageInfo(
                originalUri = uri
            ),
            originalUri = uri,
            sequenceNumber = done + 1,
            metadata = null,
            data = ByteArray(0),
            extension = "svg"
        ),
        forceNotAddSizeInFilename = true
    )

    private fun SvgSaveTarget(
        uri: String,
        svgBytes: ByteArray
    ): SaveTarget = FileSaveTarget(
        originalUri = uri,
        filename = filename(uri),
        data = svgBytes,
        mimeType = MimeType.Svg,
        extension = "svg"
    )

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _isSaving.value = false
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

    fun updateParams(newParams: SvgParams) {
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
        _params.update {
            if (snapshot.params.useUnlimitedSvg && !unlimitedSvgModel.isDownloaded) {
                snapshot.params.copy(useUnlimitedSvg = false)
            } else snapshot.params
        }
    }

    data class HistorySnapshot(
        val uris: List<Uri> = emptyList(),
        val params: SvgParams = SvgParams.Default
    )

    override fun assistantContext() = screen.assistantContext(
        uris,
        "isSaving" to isSaving
    )

    @Composable
    override fun Content() = SvgMakerContent(this)

}