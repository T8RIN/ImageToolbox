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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.data.image.utils.drawBackground
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.history.ProjectHistoryRepository
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.ImageTransformer
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.GradientFill
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.domain.utils.update
import com.t8rin.imagetoolbox.core.filters.domain.FilterProvider
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterValues
import com.t8rin.imagetoolbox.core.filters.domain.model.createFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterTemplateCreationSheetComponent
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.AddFiltersSheetComponent
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.ProjectHistory
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.ui.widget.modifier.HelperGridParams
import com.t8rin.imagetoolbox.core.ui.widget.modifier.TransparencyCheckerMode
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.draw.domain.DrawBehavior
import com.t8rin.imagetoolbox.feature.draw.domain.ImageDrawApplier
import com.t8rin.imagetoolbox.feature.erase_background.domain.AutoBackgroundRemover
import com.t8rin.imagetoolbox.feature.erase_background.domain.model.BgModelType
import com.t8rin.imagetoolbox.feature.markup_layers.data.project.MarkupProjectExtension
import com.t8rin.imagetoolbox.feature.markup_layers.data.project.isMarkupProject
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupLayersApplier
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupLayersParams
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupProject
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupProjectHistorySnapshot
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupProjectResult
import com.t8rin.imagetoolbox.feature.markup_layers.domain.ProjectBackground
import com.t8rin.imagetoolbox.feature.markup_layers.domain.asLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.MarkupLayersContent
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.MarkupLayersScreen
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.EditBoxState
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.ImageLayerTool
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.BackgroundBehavior
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayerSnapshot
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.applyGroupGlobalChanges
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.asDomain
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.asUi
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.coerceGroupToBounds
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.combinedBounds
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.composeToParentSpace
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.deepDuplicate
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.defaultGroupPlaceholderType
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.effectiveCoerceToBounds
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.flattenToDomain
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.groupChildAt
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.setGroupScalePrecisely
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.toSnapshot
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.toUi
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.uiCornerRadiusPercent
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.withCoerceToBoundsRecursively
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds


class MarkupLayersComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: MarkupLayersScreen,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    dispatchersHolder: DispatchersHolder,
    private val fileController: FileController,
    projectHistoryRepository: ProjectHistoryRepository,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageScaler: ImageScaler<Bitmap>,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val markupLayersApplier: MarkupLayersApplier<Bitmap>,
    private val imageTransformer: ImageTransformer<Bitmap>,
    private val imageDrawApplier: ImageDrawApplier<Bitmap, Path, Color>,
    private val settingsManager: SettingsManager,
    internal val autoBackgroundRemover: AutoBackgroundRemover<Bitmap>,
    private val filterProvider: FilterProvider<Bitmap>,
    addFiltersSheetComponentFactory: AddFiltersSheetComponent.Factory,
    filterTemplateCreationSheetComponentFactory: FilterTemplateCreationSheetComponent.Factory,
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    init {
        doOnDestroy { autoBackgroundRemover.cleanup() }
        debounce {
            screen.uri?.let(::setUri)
        }
    }

    internal val projectHistory = ProjectHistory(
        extension = MarkupProjectExtension,
        repository = projectHistoryRepository,
        fileController = fileController,
        scope = componentScope
    )

    internal val addFiltersSheetComponent by lazy {
        addFiltersSheetComponentFactory(componentContext.childContext("addFiltersMarkup"))
    }

    internal val filterTemplateCreationSheetComponent by lazy {
        filterTemplateCreationSheetComponentFactory(componentContext.childContext("filterTemplateMarkup"))
    }

    private val _imageEditor = mutableStateOf<ImageLayerEditor?>(null)
    internal val imageEditor by _imageEditor

    private var imageEditorJob: Job? by smartJob()

    internal fun openImageEditor(layerId: Long, tool: ImageLayerTool) {
        _imageEditor.value = ImageLayerEditor(
            layerId = layerId,
            tool = tool,
            settings = settingsManager.settingsState.value
        )
    }

    internal fun closeImageEditor() {
        imageEditorJob = null
        _imageEditor.value = null
    }

    internal fun detectDrawFaces(bitmap: Bitmap, useYuNet: Boolean) {
        val editor = imageEditor ?: return
        if (editor.isDetectingFaces) return

        imageEditorJob = componentScope.launch {
            editor.detectFaces(bitmap, useYuNet, defaultDispatcher)
        }
    }

    private val _helperGridParams = fileController.savable(componentScope, HelperGridParams())
    internal val helperGridParams by _helperGridParams

    internal fun updateHelperGridParams(params: HelperGridParams) {
        _helperGridParams.set(params)
    }

    private val _transparencyCheckerMode = fileController.savable(
        scope = componentScope,
        initial = TransparencyCheckerMode.Auto
    )
    internal val transparencyCheckerMode by _transparencyCheckerMode

    internal fun updateTransparencyCheckerMode(mode: TransparencyCheckerMode) {
        _transparencyCheckerMode.update { mode }
    }

    private var _params by fileController.savable(
        scope = componentScope,
        initial = MarkupLayersParams(),
        key = "markupLayersParams"
    )
    val isOptionsExpanded: Boolean get() = _params.isOptionsExpanded
    val sideMenuScale: Float get() = _params.sideMenuScale
    val sideMenuAlpha: Float get() = _params.sideMenuAlpha
    val sideMenuTranslationX: Float get() = _params.sideMenuTranslationX
    val sideMenuTranslationY: Float get() = _params.sideMenuTranslationY

    private val _backgroundBehavior: MutableState<BackgroundBehavior> =
        mutableStateOf(BackgroundBehavior.None)
    val backgroundBehavior: BackgroundBehavior by _backgroundBehavior

    private val _layers: MutableState<List<UiMarkupLayer>> = mutableStateOf(emptyList())
    val layers: List<UiMarkupLayer> by _layers

    private val _groupingSelectionIds: MutableState<Set<Long>> = mutableStateOf(emptySet())
    val groupingSelectionIds: Set<Long> by _groupingSelectionIds
    val isGroupingSelectionMode: Boolean get() = groupingSelectionIds.isNotEmpty()
    val groupingSelectionCount: Int get() = groupingSelectionIds.size

    private val _history: MutableState<List<HistorySnapshot>> = mutableStateOf(
        listOf(HistorySnapshot())
    )
    private val history: List<HistorySnapshot> by _history

    private val _redoHistory: MutableState<List<HistorySnapshot>> = mutableStateOf(emptyList())
    private val redoHistory: List<HistorySnapshot> by _redoHistory

    private var pendingHistorySnapshot: HistorySnapshot? = null

    val canUndo: Boolean get() = history.size > 1
    val canRedo: Boolean get() = redoHistory.isNotEmpty()

    fun toggleExpandOptions() {
        _params = _params.copy(isOptionsExpanded = !_params.isOptionsExpanded)
    }

    fun updateSideMenuScale(scale: Float) {
        _params = _params.copy(sideMenuScale = scale)
    }

    fun updateSideMenuAlpha(alpha: Float) {
        _params = _params.copy(sideMenuAlpha = alpha)
    }

    fun updateSideMenuTranslation(offset: Offset) {
        _params = _params.copy(
            sideMenuTranslationX = offset.x,
            sideMenuTranslationY = offset.y
        )
    }

    fun undo() {
        finalizePendingHistoryTransaction()
        if (!canUndo) return

        val current = currentHistorySnapshot()
        val previous = history[history.lastIndex - 1]

        _history.value = history.dropLast(1)
        _redoHistory.update { (it + current).takeLast(MAX_HISTORY_SIZE) }
        applyHistorySnapshot(previous)
        registerChanges()
    }

    fun redo() {
        finalizePendingHistoryTransaction()
        if (!canRedo) return

        val snapshot = redoHistory.last()

        _redoHistory.value = redoHistory.dropLast(1)
        _history.update { (it + snapshot).takeLast(MAX_HISTORY_SIZE) }
        applyHistorySnapshot(snapshot)
        registerChanges()
    }

    fun clearLayers() {
        if (layers.none { !it.isBackground }) return

        cancelGroupingSelection()
        runEditorChange {
            _layers.value = layers.filter(UiMarkupLayer::isBackground)
        }
    }

    fun addLayer(layer: UiMarkupLayer) {
        cancelGroupingSelection()
        deactivateAllLayers()
        runEditorChange {
            _layers.update { it + layer }
        }
    }

    fun deactivateAllLayers() {
        _layers.value.forEach { it.state.deactivate() }
    }

    fun activateLayer(layer: UiMarkupLayer) {
        if (layer.isLocked && !layer.isBackground) return
        deactivateAllLayers()
        layer.state.activate()
    }

    fun copyLayer(layer: UiMarkupLayer) {
        if (layer.isBackground) return

        cancelGroupingSelection()
        runEditorChange {
            val copied = layer.deepDuplicate()
            _layers.update {
                it.toMutableList().apply {
                    add(indexOf(layer), copied)
                }
            }
            activateLayer(copied)
        }
    }

    fun updateLayerAt(
        index: Int,
        layer: UiMarkupLayer,
        commitToHistory: Boolean = true
    ) {
        val currentLayer = layers.getOrNull(index) ?: return
        if (currentLayer == layer) return
        val metadataOnlyUpdate = currentLayer.copy(
            visibleLineCount = layer.visibleLineCount
        ) == layer
        if (currentLayer.isLocked && !metadataOnlyUpdate) return

        val replaceLayer: () -> Unit = {
            _layers.update {
                it.toMutableList().apply {
                    set(index, layer)
                }
            }
        }

        val shouldTrackHistory = commitToHistory && !metadataOnlyUpdate

        if (shouldTrackHistory) {
            runEditorChange(replaceLayer)
        } else {
            replaceLayer()
        }
    }

    fun updateLayerState(
        layer: UiMarkupLayer,
        commitToHistory: Boolean = true,
        allowLocked: Boolean = false,
        block: EditBoxState.() -> Unit
    ) {
        if (layer.isLocked && !allowLocked) return

        if (commitToHistory) {
            runEditorChange {
                layer.state.block()
                layer.coerceGroupToBounds()
            }
        } else {
            layer.state.block()
            layer.coerceGroupToBounds()
        }
    }

    fun updateTextLineCount(layer: UiMarkupLayer, lineCount: Int) {
        val index = layers.indexOfFirst { it.id == layer.id }
        val current = layers.getOrNull(index) ?: return
        if (current.type != layer.type) return

        updateLayerAt(index, current.copy(visibleLineCount = lineCount), commitToHistory = false)
    }

    fun toggleLayerLock(layer: UiMarkupLayer) {
        if (layer.isBackground) return

        cancelGroupingSelection()
        runEditorChange {
            val copied = layer.copy(
                isLocked = !layer.isLocked,
                state = layer.state.copy(
                    isActive = false,
                    isInEditMode = false
                )
            )

            _layers.update {
                it.toMutableList().apply {
                    set(
                        index = indexOf(layer),
                        element = copied
                    )
                }
            }
        }
    }

    fun removeLayer(layer: UiMarkupLayer) {
        if (layer.isBackground) return

        cancelGroupingSelection()
        runEditorChange {
            _layers.update { it - layer }
        }
    }

    fun reorderLayers(layers: List<UiMarkupLayer>) {
        runEditorChange {
            _layers.update { layers }
        }
    }

    fun beginHistoryTransaction() {
        if (pendingHistorySnapshot == null) {
            pendingHistorySnapshot = currentHistorySnapshot()
        }
    }

    fun commitHistoryTransaction() {
        pendingHistorySnapshot?.let(::commitHistoryFrom)
    }

    fun moveLayerBy(
        layer: UiMarkupLayer,
        offsetChange: Offset,
        commitToHistory: Boolean = true
    ) {
        updateLayerState(
            layer = layer,
            commitToHistory = commitToHistory
        ) {
            if (layer.isGroup) {
                layer.applyGroupGlobalChanges(
                    offsetChange = offsetChange
                )
            } else {
                moveBy(
                    offsetChange = offsetChange,
                    cornerRadiusPercent = layer.uiCornerRadiusPercent()
                )
            }
        }
    }

    fun setLayerAlpha(
        layer: UiMarkupLayer,
        alpha: Float,
        commitToHistory: Boolean = true
    ) {
        updateLayerState(
            layer = layer,
            commitToHistory = commitToHistory,
            allowLocked = layer.isBackground
        ) {
            this.alpha = alpha.coerceIn(0f, 1f)
        }
    }

    fun setLayerScale(
        layer: UiMarkupLayer,
        scale: Float,
        commitToHistory: Boolean = true
    ) {
        updateLayerState(
            layer = layer,
            commitToHistory = commitToHistory
        ) {
            if (layer.isGroup) {
                layer.setGroupScalePrecisely(scale)
            } else {
                setScalePrecisely(
                    targetScale = scale,
                    cornerRadiusPercent = layer.uiCornerRadiusPercent()
                )
            }
        }
    }

    fun resetLayerPosition(layer: UiMarkupLayer) {
        updateLayerState(layer = layer) {
            resetPosition()
        }
    }

    fun setLayerNormalizedPosition(
        layer: UiMarkupLayer,
        x: Float? = null,
        y: Float? = null,
        commitToHistory: Boolean = true
    ) {
        updateLayerState(
            layer = layer,
            commitToHistory = commitToHistory
        ) {
            setNormalizedPosition(
                x = x,
                y = y,
                cornerRadiusPercent = layer.uiCornerRadiusPercent()
            )
        }
    }

    fun toggleGroupingSelection(layer: UiMarkupLayer) {
        if (layer.isLocked) return
        if (layers.none { it.id == layer.id }) return

        deactivateAllLayers()
        _groupingSelectionIds.update { ids ->
            if (layer.id in ids) ids - layer.id else ids + layer.id
        }
    }

    fun startGroupingSelection(layer: UiMarkupLayer) {
        if (layer.isLocked) return
        if (layers.none { it.id == layer.id }) return

        val activeLayerId = layers.firstOrNull { it.state.isActive && !it.isLocked }?.id

        deactivateAllLayers()
        _groupingSelectionIds.update { ids ->
            val seededIds = ids.ifEmpty {
                buildSet {
                    activeLayerId?.let(::add)
                    add(layer.id)
                }
            }

            when {
                seededIds.isEmpty() -> setOf(layer.id)
                ids.isEmpty() -> seededIds
                layer.id in seededIds -> seededIds - layer.id
                else -> seededIds + layer.id
            }
        }
    }

    fun cancelGroupingSelection() {
        _groupingSelectionIds.value = emptySet()
    }

    fun clearSelections() {
        cancelGroupingSelection()
        deactivateAllLayers()
    }

    fun groupSelectedLayers() {
        val selectedEntries = layers.withIndex()
            .filter { it.value.id in groupingSelectionIds }
        if (selectedEntries.size < 2) return

        val selectedLayers = selectedEntries.map { it.value }
        val bounds = selectedLayers.combinedBounds() ?: return
        val center = bounds.center
        val canvasSize = selectedLayers.firstNotNullOfOrNull { layer ->
            layer.state.canvasSize.takeIf { it.width > 0 && it.height > 0 }
        } ?: return
        val groupCoerceToBounds = selectedLayers.all(UiMarkupLayer::effectiveCoerceToBounds)

        val groupedLayer = UiMarkupLayer(
            type = defaultGroupPlaceholderType(),
            groupedLayers = selectedLayers.map { layer ->
                layer.groupChildAt(center)
            },
            state = EditBoxState(
                isActive = true,
                canvasSize = canvasSize,
                contentSize = bounds.toIntSize(),
                offset = center,
                coerceToBounds = groupCoerceToBounds
            )
        ).withCoerceToBoundsRecursively(groupCoerceToBounds)

        runEditorChange {
            val selectedIds = selectedEntries.map { it.value.id }.toSet()
            val firstSelectedIndex = selectedEntries.minOf { it.index }

            _layers.update { current ->
                buildList {
                    current.forEachIndexed { index, currentLayer ->
                        if (index == firstSelectedIndex) add(groupedLayer)
                        if (currentLayer.id !in selectedIds) add(currentLayer)
                    }
                }
            }
        }
        cancelGroupingSelection()
    }

    fun ungroupLayer(layer: UiMarkupLayer) {
        if (!layer.isGroup) return

        cancelGroupingSelection()
        runEditorChange {
            val restoredLayers = layer.groupedLayers.map { child ->
                child.composeToParentSpace(layer)
            }

            _layers.update { current ->
                current.toMutableList().apply {
                    val index = indexOf(layer)
                    if (index >= 0) {
                        removeAt(index)
                        addAll(index, restoredLayers)
                    }
                }
            }

            restoredLayers.firstOrNull()?.let(::activateLayer)
        }
    }

    private val _bitmap: MutableState<Bitmap?> = mutableStateOf(null)
    val bitmap: Bitmap? by _bitmap

    private val _uri = mutableStateOf(Uri.EMPTY)

    private val _imageFormat: MutableState<ImageFormat> = mutableStateOf(ImageFormat.Png.Lossless)
    val imageFormat by _imageFormat

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving: Boolean by _isSaving

    private val _saveExif: MutableState<Boolean> = mutableStateOf(false)
    val saveExif: Boolean by _saveExif

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    fun saveBitmap(
        oneTimeSaveLocationUri: String?,
        fontScale: Float?
    ) {
        savingJob = trackProgress {
            _isSaving.value = true
            renderLayers(fontScale)?.let { localBitmap ->
                parseSaveResult(
                    fileController.save(
                        saveTarget = ImageSaveTarget(
                            imageInfo = ImageInfo(
                                imageFormat = imageFormat,
                                width = localBitmap.width,
                                height = localBitmap.height
                            ),
                            originalUri = _uri.value.toString(),
                            sequenceNumber = null,
                            data = imageCompressor.compressAndTransform(
                                image = localBitmap,
                                imageInfo = ImageInfo(
                                    imageFormat = imageFormat,
                                    width = localBitmap.width,
                                    height = localBitmap.height
                                )
                            )
                        ),
                        keepOriginalMetadata = _saveExif.value,
                        oneTimeSaveLocationUri = oneTimeSaveLocationUri
                    ).onSuccess(::registerSave)
                )
            }
            _isSaving.value = false
        }
    }

    fun setImageFormat(imageFormat: ImageFormat) {
        _imageFormat.value = imageFormat
        registerChanges()
    }

    fun setSaveExif(bool: Boolean) {
        _saveExif.value = bool
        registerChanges()
    }

    private fun updateBitmap(bitmap: Bitmap?) {
        componentScope.launch {
            _isImageLoading.value = true
            _bitmap.value = imageScaler.scaleUntilCanShow(bitmap)
            _isImageLoading.value = false
        }
    }

    private suspend fun updateBitmapSync(bitmap: Bitmap?) {
        _bitmap.value = imageScaler.scaleUntilCanShow(bitmap)
    }

    fun setUri(uri: Uri) {
        if (uri.isMarkupProject()) {
            loadProject(uri)
        } else {
            setImageUri(uri)
        }
    }

    fun saveProject(uri: Uri) {
        finalizePendingHistoryTransaction()
        val project = createProject()
        _isSaving.value = true
        savingJob = trackProgress {
            try {
                val result = projectHistory.saveProject(uri) { output ->
                    markupLayersApplier.saveProject(output, project)
                }
                parseSaveResult(result.onSuccess(::registerSave))
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun createProjectFilename(): String {
        val baseName = when (backgroundBehavior) {
            is BackgroundBehavior.Image -> {
                _uri.value.filename()?.substringBeforeLast('.')?.takeIf(String::isNotBlank)
            }

            is BackgroundBehavior.Color -> "Markup"
            BackgroundBehavior.None -> null
        } ?: "Markup"

        return "${baseName}_${timestamp()}.$MarkupProjectExtension"
    }

    private fun setImageUri(uri: Uri) {
        componentScope.launch {
            cancelGroupingSelection()
            _layers.update { emptyList() }
            _isImageLoading.value = true

            _uri.value = uri
            imageGetter.getImageAsync(
                uri = uri.toString(),
                originalSize = false,
                onGetImage = { data ->
                    _backgroundBehavior.update { BackgroundBehavior.Image }
                    _layers.value = listOf(ProjectBackground.Image(uri.toString()).asLayer().asUi())
                    updateBitmap(data.image)
                    _imageFormat.update { data.imageInfo.imageFormat }
                    resetHistory()
                    registerChangesCleared()
                },
                onFailure = {
                    _isImageLoading.value = false

                    if (bitmap == null) resetState()

                    AppToastHost.showFailureToast(it)
                }
            )
        }
    }

    private fun loadProject(uri: Uri) {
        componentScope.launch {
            _isImageLoading.value = true
            when (val result = markupLayersApplier.openProject(uri.toString())) {
                is MarkupProjectResult.Success -> {
                    applyProject(
                        project = result.project
                    )
                    delay(2.seconds)
                    registerChangesCleared()
                }

                is MarkupProjectResult.Error -> {
                    AppToastHost.showFailureToast(result.message)
                }
            }
            _isImageLoading.value = false
        }
    }

    private suspend fun renderLayers(
        fontScale: Float?
    ): Bitmap? = withContext(defaultDispatcher) {
        deactivateAllLayers()

        runCatching {
            markupLayersApplier.applyToImage(
                image = imageGetter.getImage(data = _uri.value)
                    ?: (backgroundBehavior as? BackgroundBehavior.Color)?.run {
                        createBitmap(width, height).applyCanvas { drawBackground(color, gradient) }
                    } ?: run {
                        val w =
                            layers.firstOrNull()?.state?.canvasSize?.width?.takeIf { it > 0 } ?: 1
                        val h =
                            layers.firstOrNull()?.state?.canvasSize?.height?.takeIf { it > 0 } ?: 1
                        ImageBitmap(w, h).asAndroidBitmap()
                    },
                layers = flattenLayers(layers),
                fontScale = fontScale
            )
        }.onFailure {
            AppToastHost.showFailureToast(it)
        }.getOrNull()
    }

    override fun resetState() {
        closeImageEditor()
        markupLayersApplier.clearProjectCache()
        _bitmap.value = null
        _backgroundBehavior.update {
            BackgroundBehavior.None
        }
        _uri.value = Uri.EMPTY
        _layers.update { emptyList() }
        cancelGroupingSelection()
        resetHistory()
        registerChangesCleared()
    }

    fun startDrawOnBackground(
        reqWidth: Int,
        reqHeight: Int,
        color: Color,
        gradient: GradientFill? = null,
    ) {
        val width = reqWidth.takeIf { it > 0 } ?: 1
        val height = reqHeight.takeIf { it > 0 } ?: 1

        _backgroundBehavior.update {
            BackgroundBehavior.Color(
                width = width,
                height = height,
                color = color.toArgb(),
                gradient = gradient
            )
        }
        _uri.value = Uri.EMPTY
        _layers.value = emptyList()
        cancelGroupingSelection()
        updateBitmap(null)
        resetHistory()
        registerChangesCleared()
    }

    fun shareBitmap(
        fontScale: Float?
    ) {
        savingJob = trackProgress {
            _isSaving.value = true
            renderLayers(fontScale)?.let {
                shareProvider.shareImage(
                    image = it,
                    imageInfo = ImageInfo(
                        imageFormat = imageFormat,
                        width = it.width,
                        height = it.height
                    ),
                    onComplete = AppToastHost::showConfetti
                )
            }
            _isSaving.value = false
        }
    }

    fun cancelSaving() {
        savingJob?.cancel()
        savingJob = null
        _isSaving.value = false
    }

    fun cacheCurrentImage(
        fontScale: Float?,
        onComplete: (Uri) -> Unit
    ) {
        savingJob = trackProgress {
            _isSaving.value = true
            renderLayers(fontScale)?.let { image ->
                shareProvider.cacheImage(
                    image = image,
                    imageInfo = ImageInfo(
                        imageFormat = imageFormat,
                        width = image.width,
                        height = image.height
                    )
                )?.let { uri ->
                    onComplete(uri.toUri())
                }
            }
            _isSaving.value = false
        }
    }

    fun getFormatForFilenameSelection(): ImageFormat = imageFormat

    internal suspend fun loadImage(uri: Uri): Bitmap? = imageGetter.getImage(data = uri)

    internal suspend fun loadImagePreview(uri: Uri): Bitmap? = imageScaler.scaleUntilCanShow(
        imageGetter.getImage(data = uri, size = 1600)
    )

    internal suspend fun filter(
        bitmap: Bitmap,
        filters: List<Filter<*>>
    ): Bitmap? = imageTransformer.transform(
        image = bitmap,
        transformations = mapFilters(filters),
        size = IntegerSize(bitmap.width, bitmap.height)
    )

    internal fun mapFilters(filters: List<Filter<*>>) =
        filters.map { filterProvider.filterToTransformation(it) }

    internal fun editImageLayer(
        layer: UiMarkupLayer,
        uri: Uri
    ) {
        val index = layers.indexOfFirst { it.id == layer.id }
        val current = layers.getOrNull(index) ?: return
        if (current.isBackground) return
        val type = current.type as? LayerType.Picture.Image ?: return
        updateLayerAt(index, current.copy(type = type.withEditedImage(uri)))
    }

    internal fun applyImageLayerDrawing(layer: UiMarkupLayer) {
        val paths = imageEditor?.paths ?: return
        cacheImageLayer(layer) { uri ->
            imageDrawApplier.applyDrawToImage(
                drawBehavior = DrawBehavior.Image(orientation = 0),
                pathPaints = paths,
                imageUri = uri
            )
        }
    }

    internal fun applyImageLayerFilters(layer: UiMarkupLayer) {
        val editor = imageEditor ?: return
        val filters = if (editor.tool == ImageLayerTool.Curves) {
            if (editor.curves.isDefault()) return
            listOf(
                createFilter<Filter.ToneCurves.Value, Filter.ToneCurves>(
                    FilterValues.toneCurves(editor.curves.controlPoints)
                )
            )
        } else editor.filters
        if (filters.isEmpty()) return

        cacheImageLayer(layer) { uri ->
            imageGetter.getImageWithTransformations(
                data = uri,
                transformations = mapFilters(filters),
                size = null
            )
        }
    }

    private suspend fun ImageLayerEditor.getErasedBitmap(uri: String): Bitmap? {
        val image = autoErasedBitmap ?: imageGetter.getImage(data = uri) ?: return null
        if (paths.isEmpty()) return image

        return imageDrawApplier.applyEraseToImage(
            pathPaints = paths,
            image = image,
            shaderSourceUri = uri
        )
    }

    internal fun autoEraseImageLayer(
        layer: UiMarkupLayer,
        modelType: BgModelType,
        refineEdges: Boolean
    ) {
        val editor = imageEditor ?: return
        if (editor.isErasing) return
        val type = layer.type as? LayerType.Picture.Image ?: return

        imageEditorJob = componentScope.launch(defaultDispatcher) {
            editor.autoEraseBackground(
                modelType = modelType,
                refineEdges = refineEdges,
                remover = autoBackgroundRemover,
                getImage = { editor.getErasedBitmap(type.imageData.toString()) }
            )
        }
    }

    internal fun applyImageLayerErasing(layer: UiMarkupLayer, trimImage: Boolean) {
        val editor = imageEditor ?: return
        cacheImageLayer(layer) { uri ->
            val image = editor.getErasedBitmap(uri) ?: return@cacheImageLayer null
            if (trimImage) autoBackgroundRemover.trimEmptyParts(image) else image
        }
    }

    private fun cacheImageLayer(
        layer: UiMarkupLayer,
        getImage: suspend (String) -> Bitmap?
    ) {
        val type = layer.type as? LayerType.Picture.Image ?: return
        savingJob = trackProgress {
            _isSaving.value = true
            try {
                val image = withContext(defaultDispatcher) {
                    getImage(type.imageData.toString())
                } ?: return@trackProgress
                val uri = shareProvider.cacheImage(
                    image = image,
                    imageInfo = ImageInfo(
                        imageFormat = ImageFormat.Png.Lossless,
                        width = image.width,
                        height = image.height
                    )
                )
                    ?: return@trackProgress AppToastHost.showFailureToast(R.string.something_went_wrong)

                editImageLayer(layer, uri.toUri())
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun updateBackgroundColor(color: Color) {
        runEditorChange {
            _backgroundBehavior.update {
                if (it is BackgroundBehavior.Color) {
                    it.copy(color = color.toArgb(), gradient = null)
                } else it
            }
        }
    }

    fun updateBackgroundGradient(gradient: GradientFill) {
        runEditorChange {
            _backgroundBehavior.update {
                if (it is BackgroundBehavior.Color) it.copy(gradient = gradient) else it
            }
        }
    }

    fun resizeBackgroundCanvas(
        reqWidth: Int,
        reqHeight: Int
    ) {
        val behavior = backgroundBehavior as? BackgroundBehavior.Color ?: return
        val width = reqWidth.takeIf { it > 0 } ?: behavior.width
        val height = reqHeight.takeIf { it > 0 } ?: behavior.height

        if (width == behavior.width && height == behavior.height) return

        runEditorChange {
            _backgroundBehavior.value = behavior.copy(
                width = width,
                height = height
            )
            layers.forEach { layer ->
                layer.state.markPreserveGeometryOnNextCanvasResize()
            }
        }
    }

    private fun createProject(): MarkupProject = MarkupProject(
        background = when (val behavior = backgroundBehavior) {
            is BackgroundBehavior.Color -> ProjectBackground.Color(
                width = behavior.width,
                height = behavior.height,
                color = behavior.color,
                gradient = behavior.gradient
            )

            is BackgroundBehavior.Image -> ProjectBackground.Image(
                uri = _uri.value.toString()
            )

            BackgroundBehavior.None -> ProjectBackground.None
        },
        layers = layers.toProjectLayers(),
        lastLayers = history.dropLast(1).lastOrNull()?.projectLayers() ?: emptyList(),
        undoneLayers = redoHistory.lastOrNull()?.projectLayers() ?: emptyList(),
        history = (history.dropLast(1) + currentHistorySnapshot()).map { it.toProjectHistorySnapshot() },
        redoHistory = redoHistory.map { it.toProjectHistorySnapshot() }
    )

    private suspend fun applyProject(
        project: MarkupProject
    ) {
        cancelGroupingSelection()
        _layers.value = emptyList()

        when (val background = project.background) {
            is ProjectBackground.Image -> {
                _uri.value = background.uri.toUri()
                _backgroundBehavior.value = BackgroundBehavior.Image
                updateBitmapSync(
                    bitmap = imageGetter.getImage(
                        data = background.uri,
                        originalSize = false
                    )
                )
            }

            is ProjectBackground.Color -> {
                _uri.value = Uri.EMPTY
                _backgroundBehavior.value = BackgroundBehavior.Color(
                    width = background.width,
                    height = background.height,
                    color = background.color,
                    gradient = background.gradient
                )
                updateBitmapSync(null)
            }

            ProjectBackground.None -> {
                _uri.value = Uri.EMPTY
                _backgroundBehavior.value = BackgroundBehavior.None
                updateBitmapSync(null)
            }
        }

        _layers.value = project.layers.map { it.asUi() }
        if (project.history.isNotEmpty() || project.redoHistory.isNotEmpty()) {
            restoreHistory(
                historySnapshots = project.history.map { it.toInternalHistorySnapshot() },
                redoSnapshots = project.redoHistory.map { it.toInternalHistorySnapshot() }
            )
        } else {
            restoreHistory(
                previousLayers = project.lastLayers,
                redoneLayers = project.undoneLayers
            )
        }
    }

    private fun runEditorChange(
        block: () -> Unit
    ) {
        val beforeSnapshot = pendingHistorySnapshot ?: currentHistorySnapshot()
        pendingHistorySnapshot = null
        block()
        normalizeGroupingSelection()
        commitHistoryFrom(beforeSnapshot)
    }

    private fun currentHistorySnapshot(): HistorySnapshot = HistorySnapshot(
        backgroundBehavior = backgroundBehavior,
        layers = layers.map(UiMarkupLayer::toSnapshot)
    )

    private fun commitHistoryFrom(beforeSnapshot: HistorySnapshot) {
        pendingHistorySnapshot = null

        val afterSnapshot = currentHistorySnapshot()
        if (afterSnapshot.hasSameEditsAs(beforeSnapshot)) return

        _history.update { states ->
            // The canvas may have been remeasured since the last edit.
            (states.dropLast(1) + beforeSnapshot + afterSnapshot).takeLast(MAX_HISTORY_SIZE)
        }
        _redoHistory.value = emptyList()
        registerChanges()
    }

    private fun finalizePendingHistoryTransaction() {
        pendingHistorySnapshot?.let(::commitHistoryFrom)
    }

    private fun resetHistory() {
        pendingHistorySnapshot = null
        _history.value = listOf(currentHistorySnapshot())
        _redoHistory.value = emptyList()
    }

    private fun restoreHistory(
        previousLayers: List<MarkupLayer> = emptyList(),
        redoneLayers: List<MarkupLayer> = emptyList(),
        historySnapshots: List<HistorySnapshot> = emptyList(),
        redoSnapshots: List<HistorySnapshot> = emptyList()
    ) {
        pendingHistorySnapshot = null

        val currentSnapshot = currentHistorySnapshot()
        if (historySnapshots.isNotEmpty() || redoSnapshots.isNotEmpty()) {
            val restoredHistory = historySnapshots
                .ifEmpty { listOf(currentSnapshot) }
                .let { snapshots ->
                    val lastSnapshot = snapshots.lastOrNull()?.toProjectHistorySnapshot()
                    if (lastSnapshot == currentSnapshot.toProjectHistorySnapshot()) {
                        snapshots.dropLast(1) + currentSnapshot
                    } else {
                        (snapshots + currentSnapshot).takeLast(MAX_HISTORY_SIZE)
                    }
                }
            _history.value = restoredHistory.takeLast(MAX_HISTORY_SIZE)
            _redoHistory.value = redoSnapshots.takeLast(MAX_HISTORY_SIZE)
            return
        }

        val previousSnapshot = HistorySnapshot(
            backgroundBehavior = currentSnapshot.backgroundBehavior,
            layers = previousLayers.map { it.asUi().toSnapshot() }
        ).takeIf { it != currentSnapshot }
        val redoneSnapshot = HistorySnapshot(
            backgroundBehavior = currentSnapshot.backgroundBehavior,
            layers = redoneLayers.map { it.asUi().toSnapshot() }
        ).takeIf { it != currentSnapshot }

        _history.value = listOfNotNull(previousSnapshot, currentSnapshot)
        _redoHistory.value = listOfNotNull(redoneSnapshot)
    }

    private fun applyHistorySnapshot(snapshot: HistorySnapshot) {
        _backgroundBehavior.value = snapshot.backgroundBehavior
        _layers.value = snapshot.layers.map(UiMarkupLayerSnapshot::toUi)
        cancelGroupingSelection()
    }

    private data class HistorySnapshot(
        val backgroundBehavior: BackgroundBehavior = BackgroundBehavior.None,
        val layers: List<UiMarkupLayerSnapshot> = emptyList()
    ) {
        fun hasSameEditsAs(other: HistorySnapshot): Boolean =
            backgroundBehavior == other.backgroundBehavior && layers.size == other.layers.size &&
                    layers.indices.all { index ->
                        val layer = layers[index]
                        val current = other.layers[index]
                        if (layer == current) return@all true

                        val state = layer.state.copy(isActive = current.state.isActive)

                        // Text measurements can arrive after the resize gesture ends.
                        val measuredState =
                            if (layer.type is LayerType.Text && layer.groupedLayers.isEmpty()) {
                                state.copy(
                                    contentWidth = current.state.contentWidth,
                                    contentHeight = current.state.contentHeight
                                )
                            } else state

                        layer.copy(
                            state = measuredState,
                            visibleLineCount = current.visibleLineCount
                        ) == current
                    }
    }

    private fun HistorySnapshot.toProjectHistorySnapshot(): MarkupProjectHistorySnapshot =
        MarkupProjectHistorySnapshot(
            background = backgroundBehavior.toProjectBackground(),
            layers = projectLayers()
        )

    private fun MarkupProjectHistorySnapshot.toInternalHistorySnapshot(): HistorySnapshot =
        HistorySnapshot(
            backgroundBehavior = background.toBackgroundBehavior(),
            layers = layers.map { it.asUi().toSnapshot() }
        )

    private fun HistorySnapshot.projectLayers(): List<MarkupLayer> = layers.map(
        UiMarkupLayerSnapshot::toUi
    ).toProjectLayers()

    private fun BackgroundBehavior.toProjectBackground(): ProjectBackground = when (this) {
        is BackgroundBehavior.Color -> ProjectBackground.Color(
            width = width,
            height = height,
            color = color,
            gradient = gradient
        )

        BackgroundBehavior.Image -> ProjectBackground.Image(
            uri = _uri.value.toString()
        )

        BackgroundBehavior.None -> ProjectBackground.None
    }

    private fun ProjectBackground.toBackgroundBehavior(): BackgroundBehavior = when (this) {
        is ProjectBackground.Color -> BackgroundBehavior.Color(
            width = width,
            height = height,
            color = color,
            gradient = gradient
        )

        is ProjectBackground.Image -> BackgroundBehavior.Image
        ProjectBackground.None -> BackgroundBehavior.None
    }

    private fun flattenLayers(
        layers: List<UiMarkupLayer>
    ): List<MarkupLayer> = layers.flatMap(UiMarkupLayer::flattenToDomain)

    private fun List<UiMarkupLayer>.toProjectLayers(): List<MarkupLayer> = map(
        UiMarkupLayer::asDomain
    )

    private fun normalizeGroupingSelection() {
        if (groupingSelectionIds.isEmpty()) return

        val validIds = layers.mapTo(mutableSetOf()) { it.id }
        _groupingSelectionIds.update { ids ->
            ids.filterTo(mutableSetOf()) { it in validIds }
        }
    }

    private companion object {
        const val MAX_HISTORY_SIZE = 50
    }

    override fun assistantContext() = screen.assistantContext(
        null,
        "imageFormat" to imageFormat.title,
        "layerCount" to layers.size,
        "keepExif" to saveExif
    )

    @Composable
    override fun Content() = MarkupLayersContent(this)

}

private fun EditBoxState.moveBy(
    offsetChange: Offset,
    cornerRadiusPercent: Int
) {
    val contentSize = contentSize
    if (contentSize.width <= 0 || contentSize.height <= 0) {
        offset += offsetChange
        return
    }

    val canvasWidth = canvasSize.width.takeIf { it > 0 } ?: contentSize.width
    val canvasHeight = canvasSize.height.takeIf { it > 0 } ?: contentSize.height

    applyGlobalChanges(
        parentMaxWidth = canvasWidth,
        parentMaxHeight = canvasHeight,
        contentSize = contentSize,
        cornerRadiusPercent = cornerRadiusPercent,
        zoomChange = 1f,
        offsetChange = offsetChange,
        rotationChange = 0f
    )
}

private fun EditBoxState.resetPosition() {
    offset = Offset.Zero
}
