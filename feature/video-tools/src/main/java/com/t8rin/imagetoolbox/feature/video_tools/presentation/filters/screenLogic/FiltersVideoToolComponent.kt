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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import coil3.transform.Transformation
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.leftFrom
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.replaceAt
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.rightFrom
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.AddFiltersSheetComponent
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.QrCodeScanner
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.takePersistablePermission
import com.t8rin.imagetoolbox.core.ui.utils.helper.toCoil
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.reordered
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.cubeLutFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.ui
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

class FiltersVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.Filters,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    addFiltersSheetComponentFactory: AddFiltersSheetComponent.Factory,
    private val filterProvider: VideoFilterProvider<Bitmap>,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.Filters>(
    screen = screen,
    initialUris = screen.uris,
    initialParams = VideoParams.Filters(),
    withRange = { copy(range = it) },
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    private val templateNavigation = StackNavigation<VideoFiltersDestination>()

    internal val childStack by lazy {
        childStack(
            source = templateNavigation,
            initialConfiguration = VideoFiltersDestination.Main,
            serializer = VideoFiltersDestination.serializer(),
            handleBackButton = true,
            childFactory = { configuration, _ -> configuration }
        )
    }

    internal fun showTemplateManager() {
        templateNavigation.pushNew(VideoFiltersDestination.TemplateManager)
    }

    internal fun hideTemplateManager() {
        closeTemplate()
        templateNavigation.pop()
    }

    internal val addFiltersSheetComponent by lazy {
        addFiltersSheetComponentFactory(componentContext.childContext("addFiltersVideo"))
    }

    internal val library = filterProvider.library
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = componentScope,
            started = SharingStarted.Lazily,
            initialValue = VideoFilterLibrary()
        )

    private class Preview(
        layers: List<VideoFilter>,
        val originalName: String? = null
    ) {
        val chain = mutableStateOf(VideoParams.Filters(layers))
    }

    private val _preview = mutableStateOf<Preview?>(null)
    private val preview by _preview
    private val _template = mutableStateOf<Preview?>(null)
    private val template by _template
    private val _savingTemplate = mutableStateOf(false)
    private val editor get() = preview ?: template
    internal val previewLayers get() = preview?.chain?.value?.layers.orEmpty()
    internal val templateLayers get() = template?.chain?.value?.layers.orEmpty()
    internal val previewReady get() = editor?.chain?.value?.ready == true && !isImageLoading && !_savingTemplate.value
    internal val creatingTemplate get() = template != null
    internal val editingTemplateName get() = template?.originalName
    private var templatePreviewJob: Job? by smartJob()

    override val haveChanges: Boolean get() = layers.isNotEmpty() && super.haveChanges
    override val canProcess: Boolean get() = editor == null && params.ready

    private val chain get() = super.paramsFor(null)
    private val editingChain get() = editor?.chain?.value ?: chain
    internal val layers get() = chain.layers
    private var lastLayerId = 0L

    private fun VideoFilter.newLayer() = copy(id = ++lastLayerId)

    private data class Snapshot(
        val chain: VideoParams.Filters,
        val ranges: Map<Uri, VideoRange>
    )

    private val edits = object : BaseHistoryComponent<Snapshot>(
        dispatchersHolder = dispatchersHolder,
        componentContext = componentContext.childContext("filterHistory")
    ) {
        private var editedUri: Uri? = null

        override fun currentHistorySnapshot() = Snapshot(
            chain = chain,
            ranges = ranges.toMap()
        )

        override fun applyHistorySnapshot(snapshot: Snapshot) {
            ranges.clear()
            ranges.putAll(snapshot.ranges)
            updateParams(snapshot.chain)
        }

        fun reset() = resetHistory()

        fun retainSources() {
            finalizePendingHistoryTransaction()
            val current = currentHistorySnapshot()

            fun List<Snapshot>.retained(): List<Snapshot> {
                val snapshots = map { item ->
                    item.copy(ranges = item.ranges.filterKeys { it in sources })
                }
                return snapshots.filterIndexed { index, snapshot ->
                    snapshot != (snapshots.getOrNull(index + 1) ?: current)
                }
            }

            restoreHistory(
                previous = history.retained(),
                undone = redoHistory.retained()
            )
        }

        fun change(value: VideoParams.Filters, continuous: Boolean = false) {
            if (value == chain) return
            edit(
                continuous = continuous,
                action = {
                    if (value.layers.isEmpty()) ranges.clear()
                    updateParams(value)
                }
            )
        }

        fun edit(continuous: Boolean = false, action: () -> Unit) {
            if (continuous) {
                if (editedUri != selectedUri) finalizePendingHistoryTransaction()
                editedUri = selectedUri
                updateWithHistory(action = action)
            } else {
                finalizePendingHistoryTransaction()
                val before = currentHistorySnapshot()
                action()
                commitHistoryFrom(before)
            }
        }
    }

    internal val history: BaseHistoryComponent<*> get() = edits

    override fun setUris(files: List<Uri>) {
        if (isSaving || files == uris) return
        val previous = chain
        val replace = files.none { it in uris }
        val removed = uris.any { it !in files }
        closeTemplate()
        super.setUris(files)
        when {
            replace -> {
                if (uris.isNotEmpty() && previous.layers.isNotEmpty()) updateParams(previous)
                edits.reset()
            }

            removed -> edits.retainSources()
        }
    }

    internal fun selectLeftUri() {
        val current = selectedUri ?: return
        selectUri(uris.leftFrom(uris.indexOf(current)))
    }

    internal fun selectRightUri() {
        val current = selectedUri ?: return
        selectUri(uris.rightFrom(uris.indexOf(current)))
    }

    override fun paramsFor(uri: Uri?): VideoParams.Filters {
        val value = template?.chain?.value ?: super.paramsFor(uri)
        return if (previewLayers.isEmpty()) value else value.copy(layers = value.layers + previewLayers)
    }

    internal fun filterToTransformation(filter: UiFilter<*>): Transformation =
        if (filter is UiVideoFilter) filterToTransformation(filter.value)
        else addFiltersSheetComponent.filterToTransformation(filter)

    internal fun filterToTransformation(layer: VideoFilter): Transformation {
        if (layer.enabled && layer.lut != null) {
            return addFiltersSheetComponent.filterToTransformation(
                layer.type.ui.editor(layer) ?: layer.cubeLutFilter()
            )
        }
        return filterProvider.thumbnail(layer).toCoil()
    }

    internal fun setPreview(layers: List<VideoFilter>) {
        cancelTemplatePreview()
        _preview.value = if (layers.isEmpty()) null else Preview(layers.map { it.newLayer() })
    }

    internal fun createTemplate(layers: List<VideoFilter> = this.layers) {
        cancelTemplatePreview()
        _template.value = Preview(layers = layers.map { it.newLayer() })
    }

    internal fun closeTemplate() {
        setPreview(emptyList())
        _template.value = null
    }

    internal fun applyPreview() {
        if (preview == null || !previewReady) return
        val layers = previewLayers
        setPreview(emptyList())
        addFilters(layers)
    }

    internal fun addFilter(layer: VideoFilter) = addFilters(listOf(layer.newLayer()))

    private fun addFilters(layers: List<VideoFilter>) {
        if (layers.isEmpty()) return
        val current = editingChain
        changeFilters(current.copy(layers = current.layers + layers))
        editLibrary(action = { filterProvider.addRecent(layers.map { it.type }) })
    }

    private fun changeFilters(value: VideoParams.Filters, continuous: Boolean = false) {
        val current = editor
        when {
            current == null -> edits.change(
                value = value,
                continuous = continuous
            )
            value.layers.isEmpty() && preview != null -> setPreview(emptyList())
            else -> current.chain.value = value
        }
    }

    internal fun updateFilter(layer: VideoFilter) {
        if (layer.lut != null && layer.lut.table == null) {
            selectLut(
                path = layer.lut.path,
                layerId = layer.id,
                type = layer.type
            )
            return
        }
        val current = editingChain
        val index = current.layers.indexOfFirst { it.id == layer.id }
        if (index < 0) return
        val previous = current.layers[index]
        if (previous == layer) return
        changeFilters(
            value = current.copy(
                layers = current.layers.replaceAt(
                    index = index,
                    transform = { layer }
                )
            ),
            continuous = previous.enabled == layer.enabled && previous.lut == layer.lut &&
                    previous.chromaKey?.background == layer.chromaKey?.background
        )
    }

    internal fun removeFilter(layerId: Long) {
        val current = editingChain
        changeFilters(current.copy(layers = current.layers.filterNot { it.id == layerId }))
    }

    internal fun duplicateFilter(layerId: Long) {
        val current = editingChain
        val index = current.layers.indexOfFirst { it.id == layerId }
        if (index < 0) return
        val layer = current.layers[index]
        if (layer.chromaKey?.background != null) return
        val layers = current.layers.toMutableList().apply { add(index + 1, layer.newLayer()) }
        changeFilters(current.copy(layers = layers))
    }

    internal fun reorder(order: List<Long>) = changeFilters(editingChain.reordered(order))

    internal fun setInterval(enabled: Boolean) {
        val uri = selectedUri ?: return
        if (enabled == (uri in ranges)) return
        edits.edit(
            action = {
                if (enabled) ranges[uri] = VideoRange() else ranges.remove(uri)
                registerChanges()
            }
        )
    }

    override fun updateRange(value: VideoRange) {
        if (value == params.range) return
        edits.edit(
            continuous = true,
            action = {
                super.updateRange(value)
            }
        )
    }

    internal suspend fun originalFrame(uri: Uri, position: Long, width: Int): Bitmap {
        var original: Bitmap? = null
        frames(
            uri = uri,
            positions = listOf(position),
            width = width,
            onFrame = { _, frame -> original = frame }
        )
        return requireNotNull(original)
    }

    internal fun updateChromaKey(layerId: Long, value: VideoFilter.ChromaKey) {
        val layer = params.layers.firstOrNull { it.id == layerId } ?: return
        updateFilter(layer.copy(chromaKey = value))
    }

    internal fun selectBackground(layerId: Long, uri: Uri) = loadExtra(
        requireSource = false,
        block = {
            val clip = readBackground(uri.toString())
            val key = params.layers.firstOrNull { it.id == layerId }?.chromaKey ?: return@loadExtra
            updateChromaKey(
                layerId = layerId,
                value = key.copy(background = clip)
            )
        }
    )

    private suspend fun readBackground(uri: String): VideoClip {
        val source = videoManager.inspect(
            uri = uri,
            animation = false,
            includeImages = true
        )
        require(source.canPreview) { getString(R.string.video_unsupported) }
        return VideoClip(
            info = source,
            uri = uri
        )
    }

    internal fun selectLut(
        path: String,
        layerId: Long? = null,
        type: VideoFilter.Type = VideoFilter.Type.CubeLut
    ) {
        val target = editor
        loadExtra(
            requireSource = false,
            block = {
                val lut = videoManager.readLut(
                    uri = path,
                    type = type
                )
                if (target !== editor) return@loadExtra
                if (layerId == null) {
                    addFilter(
                        VideoFilter(
                            type = type,
                            lut = lut
                        )
                    )
                } else {
                    val layer =
                        editingChain.layers.firstOrNull { it.id == layerId } ?: return@loadExtra
                    updateFilter(layer.copy(lut = lut))
                }
            }
        )
    }

    internal fun toggleFavorite(type: VideoFilter.Type) = editLibrary(
        action = {
            filterProvider.toggleFavorite(type)
        }
    )

    internal fun reorderFavoriteFilters(order: List<VideoFilter.Type>) = editLibrary(
        action = {
            filterProvider.reorderFavorites(order)
        }
    )

    internal fun saveTemplate(name: String) {
        val draft = template ?: return
        if (preview != null || !previewReady || name.isBlank()) return
        val selected = draft.chain.value.layers
        _savingTemplate.value = true
        componentScope.launch {
            runSuspendCatching {
                withContext(ioDispatcher) {
                    selected.mapNotNull { it.lut?.path ?: it.chromaKey?.background?.uri }.distinct()
                        .forEach {
                            it.toUri()
                                .takePersistablePermission(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    filterProvider.saveTemplate(
                        name = name.trim(),
                        layers = selected,
                        originalName = draft.originalName
                    )
                }
                if (editor === draft && templateLayers == selected) closeTemplate()
            }.onFailure(AppToastHost::showFailureToast)
            _savingTemplate.value = false
        }
    }

    internal fun deleteTemplate(name: String) = editLibrary(
        action = {
            filterProvider.deleteTemplate(name)
        }
    )

    internal fun deleteTemplates(names: List<String>) = editLibrary(
        action = {
            filterProvider.deleteTemplates(names)
        }
    )

    internal fun duplicateTemplate(name: String) = editLibrary(
        action = {
            filterProvider.duplicateTemplate(name)
            AppToastHost.showConfetti()
        }
    )

    internal suspend fun templateString(name: String, layers: List<VideoFilter>): String? =
        filterProvider.templateString(
            name = name,
            layers = layers
        )

    internal fun importTemplate(value: String) = editLibrary(
        action = {
            val count = filterProvider.importTemplate(value)
            AppToastHost.showToast(
                message = if (count > 0) {
                    getString(R.string.imported_filter_templates, count)
                } else getString(R.string.scanned_qr_code_isnt_filter_template),
                icon = Icons.Rounded.QrCodeScanner
            )
        }
    )

    internal fun importTemplateFile(uri: String) = importTemplates(listOf(uri.toUri()))

    internal fun importTemplates(uris: List<Uri>) = editLibrary(
        action = {
            val count = filterProvider.importTemplates(uris.map(Uri::toString))
            AppToastHost.showToast(
                message = if (count > 0) {
                    getString(R.string.imported_filter_templates, count)
                } else getString(R.string.opened_file_have_no_filter_template),
                icon = Icons.Outlined.AutoFixHigh
            )
        }
    )

    internal fun templateFilename() = "video_filter_templates_${timestamp()}.zip"

    internal fun exportTemplates(
        templates: Map<String, List<VideoFilter>>,
        uri: Uri,
        onSuccess: () -> Unit = {}
    ) {
        componentScope.launch {
            fileController.writeBytes(
                uri = uri.toString(),
                block = { destination ->
                    filterProvider.exportTemplates(
                        templates = templates,
                        destination = destination
                    )
                }
            ).also(::parseFileSaveResult)
                .onSuccess(::registerSave)
                .onSuccess { onSuccess() }
        }
    }

    internal fun shareTemplates(templates: Map<String, List<VideoFilter>>) {
        componentScope.launch {
            shareProvider.shareData(
                writeData = { destination ->
                    filterProvider.exportTemplates(
                        templates = templates,
                        destination = destination
                    )
                },
                filename = templateFilename(),
                onComplete = AppToastHost::showConfetti
            )
        }
    }

    internal fun cancelTemplatePreview() {
        templatePreviewJob = null
    }

    internal fun previewTemplate(layers: List<VideoFilter>) {
        templatePreviewJob = componentScope.launch {
            runSuspendCatching {
                _preview.value = Preview(loadTemplate(layers))
            }.onFailure(AppToastHost::showFailureToast)
        }
    }

    internal fun editTemplate(name: String, layers: List<VideoFilter>) {
        cancelTemplatePreview()
        val target = editor
        val destination = childStack.value.active
        loadExtra(
            requireSource = false,
            block = {
                val filters = loadTemplate(
                    template = layers,
                    editing = true
                )
                if (editor === target && childStack.value.active === destination) {
                    _template.value = Preview(
                        layers = filters,
                        originalName = name
                    )
                }
            }
        )
    }

    internal fun applyTemplate(layers: List<VideoFilter>) {
        cancelTemplatePreview()
        val target = editor
        loadExtra(
            requireSource = false,
            block = {
                val filters = loadTemplate(layers)
                if (target === editor) addFilters(filters)
            }
        )
    }

    private suspend fun loadTemplate(
        template: List<VideoFilter>,
        editing: Boolean = false
    ): List<VideoFilter> {
        require(editing || layers.none { it.chromaKey?.background != null } ||
                template.none { it.chromaKey?.backgroundUri != null }) {
            getString(R.string.video_chroma_background_limit)
        }
        val luts = mutableMapOf<Pair<VideoFilter.Type, String>, VideoParams.Filters.Lut>()
        return template.map { layer ->
            val key = layer.chromaKey
            val background = key?.backgroundUri
            when {
                background != null -> {
                    val clip = readBackground(background)
                    layer.copy(
                        chromaKey = key.copy(
                            background = clip,
                            backgroundUri = null
                        )
                    )
                }

                layer.lut != null -> {
                    val path = layer.lut.path
                    val lut = luts.getOrPut(layer.type to path) {
                        videoManager.readLut(
                            uri = path,
                            type = layer.type
                        )
                    }
                    layer.copy(lut = lut)
                }

                else -> layer
            }.newLayer()
        }
    }

    private fun editLibrary(action: suspend () -> Unit) {
        componentScope.launch(ioDispatcher) {
            runSuspendCatching { action() }.onFailure(AppToastHost::showFailureToast)
        }
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.Filters,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): FiltersVideoToolComponent
    }
}

@Serializable
internal enum class VideoFiltersDestination {
    Main,
    TemplateManager
}