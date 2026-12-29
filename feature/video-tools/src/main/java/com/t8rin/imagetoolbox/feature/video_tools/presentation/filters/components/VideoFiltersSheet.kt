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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.FilterPickerSheet
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFiltersSheet(
    component: FiltersVideoToolComponent,
    visible: Boolean,
    onVisibleChange: (Boolean) -> Unit
) {
    LaunchedEffect(visible) {
        if (!visible) component.cancelTemplatePreview()
    }

    val favoriteFilters by component.favoritesFlow.collectAsStateWithLifecycle()
    val recentFilters by component.recentFiltersFlow.collectAsStateWithLifecycle()
    val canAddTemplates = !component.creatingTemplate

    fun List<UiVideoFilter<*>>.availableFilters() =
        if (canAddTemplates) this else filter { it.canUseTemplate }

    val groups = remember(canAddTemplates) {
        UiVideoFilter.groups.mapValues { [_, filters] -> filters.availableFilters() }
    }
    FilterPickerSheet(
        component = component.addFiltersSheetComponent,
        visible = visible,
        onVisibleChange = onVisibleChange,
        groups = groups,
        canAddTemplates = canAddTemplates,
        recentFilters = remember(recentFilters, canAddTemplates) {
            recentFilters.availableFilters()
        },
        favoriteFilters = remember(favoriteFilters, canAddTemplates) {
            favoriteFilters.availableFilters()
        },
        canOpenPreview = true,
        onOpenPreview = component::setPreviewData,
        onToggleFavorite = component::toggleFavorite,
        onReorderFavorites = component::reorderFavoriteFilters,
        onRequestFilterMapping = component::filterToTransformation,
        onFilterPicked = component::addFilter,
        onCubeLutPicked = component::addCubeLut,
        isVideo = true,
        isCubeLut = { it is VideoFilter.CubeLut }
    ) { showImages ->
        VideoFilterTemplates(
            component = component,
            showImages = showImages,
            onDismiss = { onVisibleChange(false) }
        )
    }
}