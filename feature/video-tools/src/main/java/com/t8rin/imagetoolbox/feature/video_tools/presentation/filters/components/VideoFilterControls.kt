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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterParam
import com.t8rin.imagetoolbox.core.filters.presentation.widget.AddFilterButton
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterItem
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent
import kotlin.math.roundToInt

@Composable
internal fun FilterControls(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback?,
    filters: List<UiVideoFilter<*>>,
    histogram: @Composable () -> Unit = {},
    onAddFilter: () -> Unit,
    onReorder: (() -> Unit)?
) {
    AnimatedContent(
        modifier = Modifier.fillMaxWidth(),
        targetState = filters,
        contentKey = { it.isNotEmpty() },
        contentAlignment = Alignment.TopCenter,
        transitionSpec = {
            fadeIn() + expandVertically() togetherWith fadeOut() + shrinkVertically()
        }
    ) { currentFilters ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (currentFilters.isNotEmpty()) {
                histogram()
                VideoFilterChain(
                    component = component,
                    playback = playback,
                    filters = currentFilters,
                    onAddFilter = onAddFilter,
                    onReorder = onReorder
                )
            } else {
                AddFilterButton(
                    modifier = if (component.creatingTemplate) Modifier
                    else Modifier.padding(horizontal = 16.dp),
                    onClick = onAddFilter
                )
                histogram()
            }
        }
    }
}

@Composable
private fun VideoFilterChain(
    component: FiltersVideoToolComponent,
    playback: VideoPlayback?,
    filters: List<UiVideoFilter<*>>,
    onAddFilter: () -> Unit,
    onReorder: (() -> Unit)?
) {
    val canCreateTemplate = !component.creatingTemplate && component.params.ready
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .container(MaterialTheme.shapes.extraLarge)
            .animateContentSizeNoClip()
    ) {
        TitleItem(text = stringResource(R.string.filters))
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEachIndexed { index, filter ->
                key(index, filter::class) {
                    val canDuplicate =
                        filter !is VideoFilter.ChromaKey || filter.value.background.uri.isEmpty()
                    VideoFilterItem(
                        component = component,
                        filter = filter,
                        index = index,
                        playback = playback,
                        onLongPress = onReorder,
                        onDuplicate = if (!component.creatingTemplate && canDuplicate) {
                            { component.duplicateFilterAtIndex(index) }
                        } else null,
                        onCreateTemplate = if (filter.isVisible && canCreateTemplate) {
                            { component.createTemplate(listOf(filter)) }
                        } else null
                    )
                }
            }
            AddFilterButton(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = onAddFilter,
                onCreateTemplate = if (canCreateTemplate && filters.all { it.canUseTemplate }) {
                    { component.createTemplate() }
                } else null
            )
        }
    }
}

@Composable
internal fun VideoFilterItem(
    component: FiltersVideoToolComponent,
    filter: UiVideoFilter<*>,
    index: Int,
    playback: VideoPlayback?,
    onRemove: () -> Unit = { component.removeFilterAtIndex(index) },
    onLongPress: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onCreateTemplate: (() -> Unit)? = null
) {
    FilterItem(
        filter = filter,
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = MaterialTheme.colorScheme.surface,
        showDragHandle = false,
        onRemove = onRemove,
        onLongPress = onLongPress,
        onDuplicate = onDuplicate,
        onFilterChange = { value ->
            component.updateFilter(
                value = value,
                index = index
            )
        },
        onCreateTemplate = onCreateTemplate
    ) {
        if (filter is VideoFilter.ChromaKey) {
            ChromaKeyParamsItem(
                component = component,
                playback = playback,
                filter = filter,
                onChange = { component.updateFilter(it, index) }
            )
        }
    }
}

@Composable
internal fun VideoFilterParamSlider(
    value: Int,
    info: FilterParam,
    icon: ImageVector? = null,
    valueSuffix: String = "%",
    previewOnly: Boolean = false,
    onValueChange: (Int) -> Unit
) {
    EnhancedSliderItem(
        value = value,
        title = stringResource(requireNotNull(info.title)),
        valueRange = info.valueRange,
        valueSuffix = valueSuffix,
        icon = icon,
        enabled = !previewOnly,
        behaveAsContainer = false,
        internalStateTransformation = Float::roundToInt,
        onValueChange = { onValueChange(it.roundToInt()) }
    )
}