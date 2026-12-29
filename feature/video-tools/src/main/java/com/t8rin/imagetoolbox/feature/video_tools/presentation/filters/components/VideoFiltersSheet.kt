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
import androidx.compose.runtime.remember
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.FilterPickerSheet
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFiltersSheet(
    component: FiltersVideoToolComponent,
    library: VideoFilterLibrary,
    visible: Boolean,
    onVisibleChange: (Boolean) -> Unit
) {
    LaunchedEffect(visible) {
        if (!visible) component.cancelTemplatePreview()
    }

    val favoriteFilters = remember(library.favorites) {
        library.favorites.map(UiVideoFilter.filters::getValue)
    }
    val recentFilters = remember(library.recent) {
        library.recent.map(UiVideoFilter.filters::getValue)
    }

    FilterPickerSheet(
        component = component.addFiltersSheetComponent,
        visible = visible,
        onVisibleChange = onVisibleChange,
        groups = UiVideoFilter.groups,
        canAddTemplates = !component.creatingTemplate,
        recentFilters = recentFilters,
        favoriteFilters = favoriteFilters,
        canOpenPreview = true,
        onOpenPreview = { component.setPreview(listOf(it.value)) },
        onToggleFavorite = component::toggleFavorite,
        onReorderFavorites = component::reorderFavoriteFilters,
        onRequestFilterMapping = component::filterToTransformation,
        onFilterPicked = { component.addFilter(it.value) },
        onCubeLutPicked = { component.selectLut(it.value.file.uri) },
        isVideo = true,
        isCubeLut = { it.value.type == Type.CubeLut }
    ) { showImages ->
        VideoFilterTemplates(
            component = component,
            templates = library.templates,
            showImages = showImages,
            onDismiss = { onVisibleChange(false) }
        )
    }
}