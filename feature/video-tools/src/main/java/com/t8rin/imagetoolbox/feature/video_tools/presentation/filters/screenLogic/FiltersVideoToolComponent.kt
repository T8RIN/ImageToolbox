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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.toMutableStateList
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
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.rightFrom
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.hasSameValue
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
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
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

    internal val favoritesFlow = filterProvider.getFavoriteFilters()
        .map { filters -> filters.map { it.toUiFilter() } }
        .stateIn(
            scope = componentScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList()
        )

    internal val recentFiltersFlow = filterProvider.getRecentFilters()
        .map { filters -> filters.map { it.toUiFilter() } }
        .stateIn(
            scope = componentScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList()
        )

    internal val templatesFlow: StateFlow<List<TemplateFilter>> =
        filterProvider.getTemplateFilters()
            .map { it.toMutableStateList() }
            .stateIn(
                scope = componentScope,
                started = SharingStarted.Lazily,
                initialValue = emptyList()
            )

    private class Preview(
        initial: VideoParams.Filters,
        val originalName: String? = null
    ) {
        val chain = mutableStateOf(initial)
        val filters by derivedStateOf { chain.value.filters.map { it.toUiFilter() } }
    }

    private val _preview = mutableStateOf<Preview?>(null)
    private val preview by _preview
    private val _template = mutableStateOf<Preview?>(null)
    private val template by _template
    private val _savingTemplate = mutableStateOf(false)
    private val editor get() = preview ?: template
    internal val previewFilters get() = preview?.filters.orEmpty()
    internal val templateFilters get() = template?.filters.orEmpty()
    internal val previewReady get() = preview?.chain?.value?.ready == true && !isImageLoading
    internal val canSaveTemplate
        get() = preview == null && templateFilters.isNotEmpty() && !isImageLoading && !_savingTemplate.value
    internal val creatingTemplate get() = template != null
    internal val editingTemplateName get() = template?.originalName
    private var templatePreviewJob: Job? by smartJob()

    override val haveChanges: Boolean get() = filters.isNotEmpty() && super.haveChanges
    override val canProcess: Boolean get() = editor == null && params.ready

    private val chain get() = super.paramsFor(null)
    private val editingChain get() = editor?.chain?.value ?: chain
    internal val filters by derivedStateOf { chain.filters.map { it.toUiFilter() } }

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
                    if (value.filters.isEmpty()) ranges.clear()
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
                if (uris.isNotEmpty() && previous.filters.isNotEmpty()) updateParams(previous)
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
        val extra = preview?.chain?.value ?: return value
        return value.append(extra)
    }

    private fun VideoParams.Filters.append(other: VideoParams.Filters) = copy(
        filters = filters + other.filters,
        background = other.background ?: background,
        luts = if (other.luts.isEmpty()) luts else luts + other.luts
    )

    internal fun filterToTransformation(filter: UiFilter<*>): Transformation {
        if (filter !is UiVideoFilter<*>) return addFiltersSheetComponent.filterToTransformation(
            filter
        )
        val editor = when (val value = filter.value) {
            is VideoFilter.CubeLut.Value -> createUiFilter(Filter.CubeLut::class, value)
            is VideoFilter.LUT512x512.Value -> createUiFilter(Filter.LUT512x512::class, value)
            else -> null
        }
        return if (filter.isVisible && editor != null) {
            addFiltersSheetComponent.filterToTransformation(editor)
        } else filterProvider.thumbnail(filter).toCoil()
    }

    internal fun setPreviewData(filter: UiVideoFilter<*>?) {
        cancelTemplatePreview()
        _preview.update {
            filter?.let { Preview(VideoParams.Filters(listOf(it))) }
        }
    }

    internal fun createTemplate(filters: List<UiVideoFilter<*>> = this.filters) {
        cancelTemplatePreview()
        val selected = filters.filter { it.canUseTemplate }
        _template.value = Preview(
            VideoParams.Filters(
                filters = selected,
                background = chain.background?.takeIf { clip ->
                    selected.any { it is VideoFilter.ChromaKey && it.value.background.uri == clip.uri }
                }
            )
        )
    }

    internal fun closeTemplate() {
        setPreviewData(null)
        _template.value = null
    }

    internal fun applyPreview() {
        val value = preview?.chain?.value ?: return
        if (!previewReady) return
        setPreviewData(null)
        addFilters(value)
    }

    internal fun addFilter(filter: UiVideoFilter<*>) {
        addFilters(VideoParams.Filters(listOf(filter.copy(filter.value))))
    }

    private fun addFilters(value: VideoParams.Filters) {
        if (value.filters.isEmpty()) return
        changeFilters(editingChain.append(value))
        editFilters(action = { filterProvider.addRecent(value.filters) })
    }

    private fun changeFilters(value: VideoParams.Filters, continuous: Boolean = false) {
        val current = editor
        when {
            current == null -> edits.change(
                value = value,
                continuous = continuous
            )
            value.filters.isEmpty() && preview != null -> setPreviewData(null)
            else -> current.chain.value = value
        }
    }

    internal fun updateFilter(value: Any, index: Int) {
        val filter = editingChain.filters.getOrNull(index) ?: return
        val current = (editor?.filters ?: filters)[index]
        if (current.hasSameValue(value) && filter.isVisible == current.isVisible) return
        val updated = current.copy(value)

        if (filter is VideoFilter.ChromaKey && updated is VideoFilter.ChromaKey &&
            updated.value.background != filter.value.background
        ) {
            val uri = updated.value.background.uri
            if (uri.isEmpty()) return replaceFilter(index, updated, background = null)

            val target = editor
            return loadExtra(
                requireSource = false,
                block = {
                    val clip = readBackground(uri)
                    if (editor !== target || editingChain.filters.getOrNull(index) !== filter) return@loadExtra
                    if (filter.value.background.uri.isEmpty() && params.background != null) return@loadExtra
                    replaceFilter(index, updated, background = clip)
                }
            )
        }

        val uri = lutUri(updated)
        if (!uri.isNullOrEmpty() && uri !in editingChain.luts) {
            return loadLut(updated, uri, index)
        }

        replaceFilter(
            index = index,
            filter = updated,
            continuous = filter.isVisible == updated.isVisible && uri == lutUri(filter)
        )
    }

    private fun replaceFilter(
        index: Int,
        filter: VideoFilter<*>?,
        background: VideoClip? = editingChain.background,
        luts: Map<String, VideoParams.Filters.Lut> = editingChain.luts,
        continuous: Boolean = false
    ) {
        val current = editingChain
        val filters = current.filters.toMutableList()
        val previous = if (filter == null) filters.removeAt(index) else filters.set(index, filter)
        val uri = if (continuous) null else lutUri(previous)
        changeFilters(
            value = current.copy(
                filters = filters,
                background = background?.takeUnless {
                    filter == null && previous is VideoFilter.ChromaKey && previous.value.background.uri == it.uri
                },
                luts = if (uri != null && filters.none { lutUri(it) == uri }) luts - uri else luts
            ),
            continuous = continuous
        )
    }

    internal fun removeFilterAtIndex(index: Int) {
        if (index in editingChain.filters.indices) replaceFilter(index, null)
    }

    internal fun duplicateFilterAtIndex(index: Int) {
        val current = editingChain
        val filter = current.filters.getOrNull(index) ?: return
        if (filter is VideoFilter.ChromaKey && filter.value.background.uri.isNotEmpty()) return
        val filters = current.filters.toMutableList().apply {
            add(index + 1, filter.toUiFilter())
        }
        changeFilters(current.copy(filters = filters))
    }

    internal fun updateFiltersOrder(filters: List<UiVideoFilter<*>>) {
        changeFilters(editingChain.copy(filters = filters))
    }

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

    private suspend fun readBackground(uri: String): VideoClip {
        val source = videoManager.inspect(
            uri = uri,
            animation = false,
            includeImages = true
        )
        require(source.canPreview) { getString(R.string.video_unsupported) }
        return VideoClip(info = source, uri = uri)
    }

    internal fun addCubeLut(filter: UiFilter<Filter.CubeLut.Value>) {
        loadLut(
            filter = GeneratedVideoFilterCatalog.create(
                type = VideoFilter.CubeLut::class,
                value = filter.value
            ),
            uri = filter.value.file.uri
        )
    }

    private fun loadLut(
        filter: UiVideoFilter<*>,
        uri: String,
        index: Int? = null
    ) {
        val target = editor
        val previous = index?.let { editingChain.filters[it] }
        loadExtra(
            requireSource = false,
            block = {
                val lut = videoManager.readLut(
                    uri = uri,
                    isImage = filter is VideoFilter.LUT512x512
                )
                if (target !== editor) return@loadExtra
                if (index == null) {
                    addFilters(
                        VideoParams.Filters(
                            filters = listOf(filter),
                            luts = mapOf(uri to lut)
                        )
                    )
                } else if (editingChain.filters.getOrNull(index) === previous) {
                    replaceFilter(index, filter, luts = editingChain.luts + (uri to lut))
                }
            }
        )
    }

    private fun lutUri(filter: VideoFilter<*>): String? = when (filter) {
        is VideoFilter.CubeLut -> filter.value.file.uri
        is VideoFilter.LUT512x512 -> filter.value.image.data as? String
        else -> null
    }

    internal fun toggleFavorite(filter: UiVideoFilter<*>) = editFilters(
        action = {
            filterProvider.toggleFavorite(filter)
        }
    )

    internal fun reorderFavoriteFilters(order: List<UiVideoFilter<*>>) = editFilters(
        action = {
            filterProvider.reorderFavorites(order)
        }
    )

    internal fun saveTemplate(name: String) {
        val draft = template ?: return
        if (!canSaveTemplate || name.isBlank()) return
        val value = draft.chain.value
        val selected = value.filters
        _savingTemplate.value = true
        componentScope.launch {
            runSuspendCatching {
                withContext(ioDispatcher) {
                    value.background?.uri?.toUri()
                        ?.takePersistablePermission(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    filterProvider.saveTemplate(
                        template = TemplateFilter(
                            name = name.trim(),
                            filters = selected
                        ),
                        originalName = draft.originalName
                    )
                }
                if (editor === draft && draft.chain.value === value) closeTemplate()
            }.onFailure(AppToastHost::showFailureToast)
            _savingTemplate.value = false
        }
    }

    internal fun removeTemplateFilter(templateFilter: TemplateFilter) =
        removeTemplateFilters(listOf(templateFilter))

    internal fun removeTemplateFilters(templateFilters: List<TemplateFilter>) = editFilters(
        action = {
            filterProvider.deleteTemplates(templateFilters.map { it.name })
        }
    )

    internal fun duplicateTemplateFilter(templateFilter: TemplateFilter) = editFilters(
        action = {
            filterProvider.duplicateTemplate(templateFilter.name)
            AppToastHost.showConfetti()
        }
    )

    internal suspend fun templateString(template: TemplateFilter): String? =
        filterProvider.templateString(template)

    internal fun importTemplate(value: String) = editFilters(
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

    internal fun importTemplates(uris: List<Uri>) = editFilters(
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
        templates: List<TemplateFilter>,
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

    internal fun shareTemplates(templates: List<TemplateFilter>) {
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

    internal fun previewTemplate(template: TemplateFilter) {
        templatePreviewJob = componentScope.launch {
            runSuspendCatching {
                _preview.value = Preview(loadTemplate(template))
            }.onFailure(AppToastHost::showFailureToast)
        }
    }

    internal fun editTemplate(template: TemplateFilter) {
        cancelTemplatePreview()
        val target = editor
        val destination = childStack.value.active
        loadExtra(
            requireSource = false,
            block = {
                val loaded = loadTemplate(
                    template = template,
                    editing = true
                )
                if (editor === target && childStack.value.active === destination) {
                    _template.value = Preview(
                        initial = loaded,
                        originalName = template.name
                    )
                }
            }
        )
    }

    internal fun applyTemplate(template: TemplateFilter) {
        cancelTemplatePreview()
        val target = editor
        loadExtra(
            requireSource = false,
            block = {
                val loaded = loadTemplate(template)
                if (target === editor) addFilters(loaded)
            }
        )
    }

    private suspend fun loadTemplate(
        template: TemplateFilter,
        editing: Boolean = false
    ): VideoParams.Filters {
        val filters = template.filters.map {
            require(it is VideoFilter<*>)
            it.toUiFilter()
        }
        val background = filters.filterIsInstance<VideoFilter.ChromaKey>()
            .firstOrNull { it.value.background.uri.isNotEmpty() }
        require(editing || chain.background == null || background == null) {
            getString(R.string.video_chroma_background_limit)
        }
        return VideoParams.Filters(
            filters = filters,
            background = background?.let { readBackground(it.value.background.uri) }
        )
    }

    private fun editFilters(action: suspend () -> Unit) {
        componentScope.launch {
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