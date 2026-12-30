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

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.toMutableStateList
import androidx.core.net.toUri
import coil3.transform.Transformation
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.AddFiltersSheetComponent
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.QrCodeScanner
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.toCoil
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterParamsInteractor
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

internal class AddVideoFiltersSheetComponent @AssistedInject constructor(
    @Assisted componentContext: ComponentContext,
    private val filterProvider: VideoFilterProvider<Bitmap>,
    private val favoriteInteractor: VideoFilterParamsInteractor,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val fileController: FileController,
    addFiltersSheetComponentFactory: AddFiltersSheetComponent.Factory,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext) {

    val picker by lazy {
        addFiltersSheetComponentFactory(componentContext.childContext("filterPicker"))
    }

    val favoritesFlow = favoriteInteractor.getFavoriteFilters()
        .map { filters -> filters.map { it.toUiFilter() } }
        .stateIn(
            scope = componentScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList()
        )

    val recentFiltersFlow = favoriteInteractor.getRecentFilters()
        .map { filters -> filters.map { it.toUiFilter() } }
        .stateIn(
            scope = componentScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList()
        )

    private val _isTemplatesLoading = mutableStateOf(true)
    val isTemplatesLoading by _isTemplatesLoading

    val templatesFlow: StateFlow<List<TemplateFilter>> =
        favoriteInteractor.getTemplateFilters()
            .map { list ->
                list.sortedBy { it.name }.toMutableStateList()
            }.onEach {
                _isTemplatesLoading.update { false }
            }.stateIn(
                scope = componentScope,
                started = SharingStarted.Lazily,
                initialValue = emptyList()
            )

    fun filterToTransformation(
        filter: Filter<*>
    ): Transformation = filterProvider.filterToTransformation(filter).toCoil()

    fun toggleFavorite(filter: UiVideoFilter<*>) = editFilters(
        action = {
            favoriteInteractor.toggleFavorite(filter)
        }
    )

    fun reorderFavoriteFilters(order: List<UiVideoFilter<*>>) = editFilters(
        action = {
            favoriteInteractor.reorderFavoriteFilters(order)
        }
    )

    fun addRecentFilters(filters: List<VideoFilter<*>>) = editFilters(
        action = {
            favoriteInteractor.addRecentFilters(filters)
        }
    )

    fun removeTemplateFilter(templateFilter: TemplateFilter) =
        removeTemplateFilters(listOf(templateFilter))

    fun removeTemplateFilters(templateFilters: List<TemplateFilter>) = editFilters(
        action = {
            favoriteInteractor.removeTemplateFilters(templateFilters.map { it.name })
        }
    )

    fun duplicateTemplateFilter(templateFilter: TemplateFilter) = editFilters(
        action = {
            favoriteInteractor.duplicateTemplateFilter(templateFilter.name)
            AppToastHost.showConfetti()
        }
    )

    suspend fun convertTemplateFilterToString(template: TemplateFilter): String? =
        favoriteInteractor.convertTemplateFilterToString(template)

    fun addTemplateFilterFromString(value: String) = editFilters(
        action = {
            val count = favoriteInteractor.addTemplateFilterFromString(value)
            AppToastHost.showToast(
                message = if (count > 0) {
                    getString(R.string.imported_filter_templates, count)
                } else getString(R.string.scanned_qr_code_isnt_filter_template),
                icon = Icons.Rounded.QrCodeScanner
            )
        }
    )

    fun addTemplateFilterFromUri(uri: String) = importTemplateFilters(listOf(uri.toUri()))

    fun importTemplateFilters(uris: List<Uri>) = editFilters(
        action = {
            val count = favoriteInteractor.addTemplateFiltersFromUris(uris.map(Uri::toString))
            AppToastHost.showToast(
                message = if (count > 0) {
                    getString(R.string.imported_filter_templates, count)
                } else getString(R.string.opened_file_have_no_filter_template),
                icon = Icons.Outlined.AutoFixHigh
            )
        }
    )

    fun templateFilename() = "video_filter_templates_${timestamp()}.zip"

    fun exportTemplateFilters(
        templates: List<TemplateFilter>,
        uri: Uri,
        onSuccess: () -> Unit = {}
    ) {
        componentScope.launch {
            fileController.writeBytes(
                uri = uri.toString(),
                block = { destination ->
                    favoriteInteractor.exportTemplateFilters(
                        templateFilters = templates,
                        destination = destination
                    )
                }
            ).also(::parseFileSaveResult)
                .onSuccess(::registerSave)
                .onSuccess { onSuccess() }
        }
    }

    fun shareTemplateFilters(templates: List<TemplateFilter>) {
        componentScope.launch {
            shareProvider.shareData(
                writeData = { destination ->
                    favoriteInteractor.exportTemplateFilters(
                        templateFilters = templates,
                        destination = destination
                    )
                },
                filename = templateFilename(),
                onComplete = AppToastHost::showConfetti
            )
        }
    }

    private fun editFilters(action: suspend () -> Unit) {
        componentScope.launch {
            runSuspendCatching { action() }.onFailure(AppToastHost::showFailureToast)
        }
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            componentContext: ComponentContext
        ): AddVideoFiltersSheetComponent
    }
}