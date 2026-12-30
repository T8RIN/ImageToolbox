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

package com.t8rin.imagetoolbox.feature.duplicate_finder.presentation.screenLogic

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FileControllerEventEmitter
import com.t8rin.imagetoolbox.core.domain.saving.model.FileDeletionResult
import com.t8rin.imagetoolbox.core.domain.saving.updateProgress
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.update
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.distinctUris
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.DuplicateFinder
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.helper.DuplicateGrouping
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.model.DuplicateAnalysisProgress
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.model.DuplicateAnalysisResult
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.model.DuplicateGroup
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.model.DuplicateKeepStrategy
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.model.DuplicateScanMode
import com.t8rin.imagetoolbox.feature.duplicate_finder.domain.model.DuplicateType
import com.t8rin.imagetoolbox.feature.duplicate_finder.presentation.DuplicateFinderContent
import com.t8rin.imagetoolbox.feature.duplicate_finder.presentation.DuplicateFinderScreen
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

class DuplicateFinderComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: DuplicateFinderScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val duplicateFinder: DuplicateFinder,
    fileController: FileController,
    private val fileControllerEventEmitter: FileControllerEventEmitter,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    val initialUris get() = screen.uris

    private val _sourceUris: MutableState<List<Uri>> = mutableStateOf(emptyList())
    val sourceUris by _sourceUris

    private val _analysisResult: MutableState<DuplicateAnalysisResult?> = mutableStateOf(null)
    val analysisResult by _analysisResult

    private val _groups: MutableState<List<DuplicateGroup>> = mutableStateOf(emptyList())
    val groups by _groups

    private val _sensitivity = mutableIntStateOf(DuplicateGrouping.DEFAULT_SENSITIVITY)
    val sensitivity by _sensitivity

    private val _keepStrategy = mutableStateOf(DuplicateKeepStrategy.BestQuality)
    val keepStrategy by _keepStrategy

    private val _scanMode = mutableStateOf(DuplicateScanMode.ExactAndSimilar)
    val scanMode by _scanMode

    private val _autoAnalyze = fileController.savable(
        scope = componentScope,
        initial = true,
        key = "DuplicateFinderComponentAutoAnalyze"
    )
    val autoAnalyze by _autoAnalyze

    private val _selectedUris: MutableState<Set<String>> = mutableStateOf(emptySet())
    val selectedUris by _selectedUris

    private val _progress: MutableState<DuplicateAnalysisProgress?> = mutableStateOf(null)
    val progress by _progress

    private val _isAnalyzing: MutableState<Boolean> = mutableStateOf(false)
    val isAnalyzing by _isAnalyzing

    private val _isDeleting: MutableState<Boolean> = mutableStateOf(false)
    val isDeleting by _isDeleting

    private var analysisJob: Job? by smartJob {
        _isAnalyzing.value = false
    }

    private var regroupJob: Job? by smartJob()

    val selectedSizeBytes: Long
        get() = analysisResult?.items
            ?.asSequence()
            ?.filter { it.uri in selectedUris }
            ?.sumOf { it.sizeBytes }
            ?: 0L

    val previewUris: List<Uri>
        get() = groups
            .flatMap(DuplicateGroup::sortedItems)
            .distinctBy { it.uri }
            .map { it.uri.toUri() }

    init {
        initialUris
            ?.takeIf { it.isNotEmpty() }
            ?.let(::setUris)
    }

    fun setUris(uris: List<Uri>) {
        componentScope.launch {
            val distinctUris = uris.distinctUris()
            if (sourceUris == distinctUris) return@launch

            _sourceUris.value = distinctUris
            resetAnalysis()
            if (autoAnalyze) analyze()
        }
    }

    fun addUris(uris: List<Uri>) {
        setUris(sourceUris + uris)
    }

    fun analyze() {
        if (sourceUris.isEmpty() || isDeleting) return

        regroupJob = null
        val requestedUris = sourceUris.map(Uri::toString)
        val requestedSensitivity = sensitivity
        val requestedScanMode = scanMode
        analysisJob = trackProgress {
            _isAnalyzing.value = true
            _progress.value = null
            try {
                val result = duplicateFinder.findDuplicates(
                    uris = requestedUris,
                    sensitivity = requestedSensitivity,
                    scanMode = requestedScanMode,
                    onProgress = {
                        updateProgress(
                            done = it.processed,
                            total = it.total
                        )
                        _progress.value = it
                    }
                )
                regroupJob = null
                val updated = DuplicateGrouping.updateRecommendations(result.groups, keepStrategy)
                _analysisResult.value = result.copy(groups = updated)
                updateGroups(updated)
                if (sensitivity != requestedSensitivity) regroup()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                AppToastHost.showFailureToast(throwable)
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun cancelAnalysis() {
        analysisJob = null
        regroupJob = null
        _isAnalyzing.value = false
        _progress.value = null
    }

    fun updateAutoAnalyze(value: Boolean) {
        if (autoAnalyze == value) return

        _autoAnalyze.update { value }
        if (value) {
            if (analysisResult == null) analyze()
        } else {
            cancelAnalysis()
        }
    }

    private fun resetAnalysis() {
        cancelAnalysis()
        _analysisResult.value = null
        _groups.value = emptyList()
        _selectedUris.value = emptySet()
    }

    fun updateSensitivity(value: Int) {
        val normalized = DuplicateGrouping.normalizeSensitivity(value)
        if (_sensitivity.intValue == normalized) return

        _sensitivity.intValue = normalized
        if (!isDeleting) regroup()
    }

    private fun regroup() {
        val result = analysisResult ?: return
        val requestedSensitivity = sensitivity
        val requestedScanMode = scanMode
        regroupJob = componentScope.launch {
            val groups = withContext(defaultDispatcher) {
                DuplicateGrouping.regroup(
                    items = result.items,
                    sensitivity = requestedSensitivity,
                    scanMode = requestedScanMode
                )
            }
            val updated = DuplicateGrouping.updateRecommendations(groups, keepStrategy)
            _analysisResult.value = result.copy(groups = updated)
            updateGroups(updated)
        }
    }

    fun updateKeepStrategy(value: DuplicateKeepStrategy) {
        if (keepStrategy == value) return

        _keepStrategy.value = value
        _selectedUris.value = emptySet()
        analysisResult?.let { result ->
            val updated = DuplicateGrouping.updateRecommendations(result.groups, value)
            _analysisResult.value = result.copy(groups = updated)
            updateGroups(updated)
        }
    }

    fun updateScanMode(value: DuplicateScanMode) {
        if (scanMode == value) return

        _scanMode.value = value
        resetAnalysis()
        if (autoAnalyze) analyze()
    }

    fun toggleSelection(uri: String) {
        _selectedUris.update { selected ->
            if (uri in selected) selected - uri else selected + uri
        }
    }

    fun toggleGroupSelection(group: DuplicateGroup) {
        val groupUris = group.items.mapTo(mutableSetOf()) { it.uri }
        val duplicateUris = groupUris - group.recommendedUri

        _selectedUris.update { selected ->
            val isGroupSelected =
                duplicateUris.isNotEmpty() && duplicateUris.all(selected::contains)
            if (isGroupSelected) {
                selected - groupUris
            } else {
                (selected - groupUris) + duplicateUris
            }
        }
    }

    fun selectExactDuplicates() {
        _selectedUris.value = DuplicateGrouping.selectAllDuplicates(
            groups.filter { it.type == DuplicateType.Exact }
        )
    }

    fun selectAllExceptRecommended() {
        _selectedUris.value = DuplicateGrouping.selectAllExceptRecommended(groups)
    }

    fun clearSelection() {
        _selectedUris.value = DuplicateGrouping.clearSelection()
    }

    fun deleteSelected() {
        if (selectedUris.isEmpty() || isDeleting) return

        val uris = selectedUris.toList()
        _isDeleting.value = true
        componentScope.launch {
            fileControllerEventEmitter.deleteFiles(uris) { result ->
                componentScope.launch { handleDeletionResult(result) }
            }
        }
    }

    private suspend fun handleDeletionResult(result: FileDeletionResult) {
        regroupJob = null
        val deletedUris = result.deletedUris.toSet()
        if (deletedUris.isNotEmpty()) {
            _sourceUris.update { uris ->
                uris.filterNot { it.toString() in deletedUris }
            }
            analysisResult?.let { current ->
                val remainingItems = current.items.filterNot { it.uri in deletedUris }
                val currentSensitivity = sensitivity
                val currentScanMode = scanMode
                val regrouped = withContext(defaultDispatcher) {
                    DuplicateGrouping.regroup(
                        items = remainingItems,
                        sensitivity = currentSensitivity,
                        scanMode = currentScanMode
                    )
                }
                if (analysisResult?.items !== current.items) return@let
                val updated = DuplicateGrouping.updateRecommendations(regrouped, keepStrategy)
                _analysisResult.value = current.copy(
                    items = remainingItems,
                    groups = updated
                )
                updateGroups(updated)
                if (sensitivity != currentSensitivity) regroup()
            }
        }

        val availableUris = groups
            .flatMapTo(mutableSetOf()) { group -> group.items.map { it.uri } }
        _selectedUris.value = result.failedUris.filterTo(mutableSetOf()) { it in availableUris }
        _isDeleting.value = false
    }

    private fun updateGroups(groups: List<DuplicateGroup>) {
        _groups.value = groups
        val availableUris = groups
            .flatMapTo(mutableSetOf()) { group -> group.items.map { it.uri } }
        _selectedUris.update { it.intersect(availableUris) }
    }

    override fun assistantContext() = screen.assistantContext(
        sourceUris,
        "sensitivity" to sensitivity,
        "scanMode" to scanMode,
        "keepStrategy" to keepStrategy,
        "isAnalyzing" to isAnalyzing
    )

    @Composable
    override fun Content() = DuplicateFinderContent(this)
}
