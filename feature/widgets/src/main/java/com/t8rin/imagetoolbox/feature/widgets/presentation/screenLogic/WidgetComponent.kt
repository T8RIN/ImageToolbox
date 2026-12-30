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

package com.t8rin.imagetoolbox.feature.widgets.presentation.screenLogic

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.glance.GlanceId
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.widgets.domain.WidgetStorage
import com.t8rin.imagetoolbox.feature.widgets.domain.model.PhotoLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetPhoto
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetTool
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.ToolboxWidget
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.WidgetPinnedReceiver
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.receivers.WidgetType
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.glance.requestWidgetPin
import com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering.toolLayout
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import java.util.UUID

internal class WidgetComponent @AssistedInject constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted private val id: GlanceId?,
    @Assisted val type: WidgetType,
    @ApplicationContext private val context: Context,
    private val storage: WidgetStorage,
    dispatchersHolder: DispatchersHolder
) : BaseHistoryComponent<WidgetConfig>(
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext
) {

    private val requestId = UUID.randomUUID().toString()
    val isPinning = id == null
    val canChangeLayout = type.layout != WidgetLayout.Single && !type.layout.hasPhoto

    private val _config = mutableStateOf(type.initialConfig())
    val config by _config

    private val _photos = mutableStateOf<List<Bitmap?>>(emptyList())
    val photos by _photos

    private val _slide = mutableIntStateOf(0)
    val slide by _slide

    private val _isLoading = mutableStateOf(true)
    val isLoading by _isLoading

    private val _isSaving = mutableStateOf(false)
    val isSaving by _isSaving

    private val _isSaved = mutableStateOf(false)
    val isSaved by _isSaved

    private var isNewWidget = false
    private var photoJob: Job? by smartJob()
    private var savingJob: Job? by smartJob()

    init {
        componentScope.launch {
            runSuspendCatching {
                val saved = id?.let { storage.getState(it).config }
                isNewWidget = saved == null
                if (saved == null) return@runSuspendCatching
                if (saved.layout.hasPhoto) {
                    _photos.value = storage.loadPhotos(saved)
                }
                _config.update { saved }
            }.onFailure(AppToastHost::showFailureToast)
            resetHistory()
            _isLoading.update { false }
            if (isPinning) {
                WidgetPinnedReceiver.pinned.first { it == requestId }
                registerSave()
                _isSaved.update { true }
            }
        }
    }

    override fun currentHistorySnapshot(): WidgetConfig = config

    override fun applyHistorySnapshot(snapshot: WidgetConfig) {
        if (config.photoUri == snapshot.photoUri &&
            config.photos.map { it.uri } == snapshot.photos.map { it.uri }
        ) {
            _config.update { snapshot }
        } else {
            loadPhotos(
                value = snapshot,
                onLoaded = { _config.update { snapshot } }
            )
        }
    }

    fun updateConfig(value: WidgetConfig) {
        if (value == config) return
        val toolsChanged = value.tools !== config.tools &&
                value.tools.map(WidgetTool::id) != config.tools.map(WidgetTool::id)
        val layoutChanged = value.layout != config.layout || value.toolLayout != config.toolLayout
        if (toolsChanged || layoutChanged || value.photoLayout != config.photoLayout) {
            commitConfig(value)
        } else {
            updateWithHistory {
                _config.update { value }
            }
        }
    }

    private fun commitConfig(value: WidgetConfig) {
        finalizePendingHistoryTransaction()
        val previous = config
        _config.update { value }
        commitHistoryFrom(previous)
    }

    fun selectPhotos(
        uris: List<Uri>,
        append: Boolean
    ) {
        if (uris.isEmpty()) return
        if (!config.layout.multiplePhotos) {
            selectPhotos(config.copy(photoUri = uris.first().toString()))
            return
        }

        val existing = config.photos.associateBy { it.uri }
        val selected = uris.map {
            val value = it.toString()
            existing[value] ?: WidgetPhoto(value)
        }
        val photos = if (append) config.photos + selected else selected
        val unique = photos.distinctBy { it.uri }
        if (config.layout == WidgetLayout.PhotoGrid && unique.size > MAX_GRID_PHOTOS) {
            AppToastHost.showToast(
                context.getString(R.string.pick_up_to_n_collage_images, MAX_GRID_PHOTOS.toString())
            )
            return
        }
        val layout = if (unique.size < 3) PhotoLayout.Left else config.photoLayout
        selectPhotos(
            config.copy(
                photos = unique,
                photoLayout = layout
            )
        )
    }

    private fun selectPhotos(value: WidgetConfig) {
        loadPhotos(
            value = value,
            onLoaded = {
                if (config.photoAt(0) == null) {
                    _config.update(::registerChanges) { value }
                    resetHistory()
                } else {
                    commitConfig(value)
                }
            }
        )
    }

    fun selectSlide(index: Int) {
        if (config.photos.isEmpty()) return
        loadPhotos(
            value = config,
            index = index.mod(config.photos.size)
        )
    }

    private fun loadPhotos(
        value: WidgetConfig,
        index: Int = 0,
        onLoaded: () -> Unit = {}
    ) {
        _isImageLoading.update { true }
        photoJob = componentScope.launch {
            runSuspendCatching {
                val images = storage.loadPhotos(
                    config = value,
                    page = index
                )
                if (images.none { it != null } && value.layout != WidgetLayout.Slideshow) {
                    return@runSuspendCatching
                }
                _photos.update { images }
                _slide.intValue = index
                onLoaded()
            }.onFailure(AppToastHost::showFailureToast)
            _isImageLoading.update { false }
        }
    }

    fun save() {
        if (isLoading || isImageLoading || isSaving) return
        finalizePendingHistoryTransaction()
        savingJob = componentScope.launch {
            _isSaving.update { true }
            try {
                runSuspendCatching {
                    val value = config
                    if (id == null) {
                        context.requestWidgetPin(
                            type = type,
                            config = value,
                            photos = if (value.layout == WidgetLayout.Slideshow && slide != 0) {
                                storage.loadPhotos(value)
                            } else photos,
                            requestId = requestId
                        )
                        return@runSuspendCatching
                    }
                    ToolboxWidget().save(
                        context = context,
                        id = id,
                        config = value,
                        isNewWidget = isNewWidget
                    )
                    registerSave()
                    _isSaved.update { true }
                }.onFailure(AppToastHost::showFailureToast)
            } finally {
                _isSaving.update { false }
            }
        }
    }

    fun cancelSaving() {
        savingJob?.cancel()
    }

    private companion object {
        const val MAX_GRID_PHOTOS = 36
    }

    @AssistedFactory
    interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            id: GlanceId?,
            type: WidgetType
        ): WidgetComponent
    }
}