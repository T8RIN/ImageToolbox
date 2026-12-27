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

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import coil3.transform.Transformation
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter.Group
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterSelectionItem
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.FavoriteFiltersList
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.FilterPickerSheet
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.NoRecentFiltersSection
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.simpleAdditionalSection
import com.t8rin.imagetoolbox.core.resources.HistoryToggleOff
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.LocalFilterPreviewModelProvider
import com.t8rin.imagetoolbox.core.ui.utils.helper.ProvideFilterPreview
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.utils.rememberRetainedLazyListState
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.Cinema
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.Temporal
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.ui
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.usesVideoFrame
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFiltersSheet(
    component: FiltersVideoToolComponent,
    library: VideoFilterLibrary,
    frame: Bitmap?,
    adjacent: Bitmap?,
    currentFrame: Bitmap?,
    visible: Boolean,
    onVisibleChange: (Boolean) -> Unit
) {
    LaunchedEffect(visible) {
        if (!visible) component.cancelTemplatePreview()
    }
    if (visible) ProvideFilterPreview(currentFrame ?: frame)
    val preview = LocalFilterPreviewModelProvider.current.preview
    key(component.creatingTemplate) {
        VideoFilterPicker(
            component = component,
            library = library,
            videoFrame = if (frame != null && adjacent != null) ImageModel(frame) else preview,
            adjacent = adjacent,
            visible = visible,
            onVisibleChange = onVisibleChange
        )
    }
}

@Composable
private fun VideoFilterPicker(
    component: FiltersVideoToolComponent,
    library: VideoFilterLibrary,
    videoFrame: ImageModel,
    adjacent: Bitmap?,
    visible: Boolean,
    onVisibleChange: (Boolean) -> Unit
) {
    val catalog = remember {
        Type.entries.associateWith { UiVideoFilter(it.newFilter()) }
    }
    val filtersByGroup = remember {
        catalog.values.sortedBy { getString(it.title) }.groupBy { it.value.type.ui.group }
    }
    val recentFilters = remember(library.recent) { library.recent.map(catalog::getValue) }
    val favoriteFilters = remember(library.favorites) { library.favorites.map(catalog::getValue) }
    val groups = remember {
        UiFilter.groups.filter { it in filtersByGroup } + listOf(Cinema, Temporal)
    }
    val allFilters = remember { groups.flatMap(filtersByGroup::getValue) }
    val sheet = component.addFiltersSheetComponent
    val preview = LocalFilterPreviewModelProvider.current.preview
    val transform: (UiFilter<*>) -> Transformation = { filter ->
        if (filter is UiVideoFilter) {
            component.filterToTransformation(
                layer = filter.value,
                previous = adjacent
            )
        } else sheet.filterToTransformation(filter)
    }

    @Composable
    fun FilterEntry(
        filter: UiVideoFilter,
        shape: Shape,
        modifier: Modifier,
        isFavoritePage: Boolean = false,
        showImages: Boolean = true
    ) {
        val type = filter.value.type
        val focus = LocalFocusManager.current
        val openPreview = {
            focus.clearFocus()
            component.setPreview(listOf(filter.value))
        }
        FilterSelectionItem(
            filter = filter,
            isFavoritePage = isFavoritePage,
            canOpenPreview = true,
            showPreviewImage = showImages,
            isInFavorite = type in library.favorites,
            onLongClick = openPreview.takeUnless { isFavoritePage },
            onOpenPreview = openPreview,
            onClick = { custom ->
                onVisibleChange(false)
                val lut = custom?.value as? Filter.CubeLut.Value
                if (lut == null) component.addFilter(filter.value)
                else component.selectLut(lut.file.uri)
            },
            onToggleFavorite = { component.toggleFavorite(type) },
            onRequestFilterMapping = transform,
            shape = shape,
            modifier = modifier,
            previewModel = if (type.usesVideoFrame) videoFrame else preview,
            cubeLutRemoteResources = sheet.cubeLutRemoteResources.takeIf { type == Type.CubeLut },
            cubeLutDownloadProgress = sheet.cubeLutDownloadProgress.takeIf { type == Type.CubeLut },
            onCubeLutDownloadRequest = { forceUpdate, downloadOnlyNewData ->
                sheet.updateCubeLuts(
                    startDownloadIfNeeded = true,
                    forceUpdate = forceUpdate,
                    onFailure = AppToastHost::showFailureToast,
                    downloadOnlyNewData = downloadOnlyNewData
                )
            }
        )
    }

    FilterPickerSheet(
        component = sheet,
        visible = visible,
        onVisibleChange = onVisibleChange,
        groups = groups,
        canAddTemplates = !component.creatingTemplate,
        recentFilters = recentFilters,
        favoriteFilters = favoriteFilters,
        allFilters = allFilters,
        searchItem = { filter, shape ->
            FilterEntry(
                filter = filter,
                shape = shape,
                modifier = Modifier.animateItem()
            )
        }
    ) { group, showImages ->
        when (group) {
            is Group.Template -> VideoFilterTemplates(
                component = component,
                templates = library.templates,
                preview = preview,
                videoFrame = videoFrame,
                showImages = showImages,
                transform = transform,
                onDismiss = { onVisibleChange(false) }
            )

            is Group.Favorite -> FavoriteFiltersList(
                filters = favoriteFilters,
                onReorder = { order -> component.reorderFavoriteFilters(order.map { it.value.type }) }
            ) { filter, shape, modifier ->
                FilterEntry(
                    filter = filter,
                    shape = shape,
                    modifier = modifier,
                    isFavoritePage = true,
                    showImages = showImages
                )
            }

            else -> {
                val filters =
                    if (group is Group.Recent) recentFilters else filtersByGroup.getValue(group)

                if (filters.isEmpty()) {
                    NoRecentFiltersSection(icon = Icons.Outlined.HistoryToggleOff)
                } else {
                    LazyColumn(
                        state = rememberRetainedLazyListState("videoFilters$group"),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(
                            4.dp,
                            Alignment.CenterVertically
                        ),
                        flingBehavior = enhancedFlingBehavior()
                    ) {
                        if (group is Group.Simple) simpleAdditionalSection(sheet)
                        itemsIndexed(
                            items = filters,
                            key = { _, filter -> filter.serializationKey }
                        ) { index, filter ->
                            FilterEntry(
                                filter = filter,
                                shape = ShapeDefaults.byIndex(index = index, size = filters.size),
                                modifier = Modifier.animateItem(),
                                showImages = showImages
                            )
                        }
                    }
                }
            }
        }
    }
}