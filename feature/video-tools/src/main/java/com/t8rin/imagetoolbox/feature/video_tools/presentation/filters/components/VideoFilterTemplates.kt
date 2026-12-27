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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import coil3.transform.Transformation
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterTemplateAddingGroup
import com.t8rin.imagetoolbox.core.filters.presentation.widget.TemplateFilterSelectionItem
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.FilterTemplatesList
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.usesVideoFrame
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterTemplates(
    component: FiltersVideoToolComponent,
    templates: Map<String, List<VideoFilter>>,
    preview: ImageModel,
    videoFrame: ImageModel,
    showImages: Boolean,
    transform: (UiFilter<*>) -> Transformation,
    onDismiss: () -> Unit
) {
    FilterTemplatesList(
        templateFilters = remember(templates) { templates.toTemplateFilters() },
        addingGroup = {
            FilterTemplateAddingGroup(
                onAddTemplateFilterFromString = component::importTemplate,
                onAddTemplateFilterFromUri = component::importTemplateFile,
                onCreate = {
                    onDismiss()
                    component.createTemplate(emptyList())
                }
            )
        }
    ) { template, shape ->
        val layers = remember(template) { template.filters.map { (it as UiVideoFilter).value } }
        var showInfo by rememberSaveable { mutableStateOf(false) }
        TemplateFilterSelectionItem(
            templateFilter = template,
            onClick = {
                onDismiss()
                component.applyTemplate(layers)
            },
            onLongClick = { component.previewTemplate(layers) },
            onInfoClick = { showInfo = true },
            onRequestFilterMapping = transform,
            previewModel = if (layers.any { it.type.usesVideoFrame }) videoFrame else preview,
            showPreviewImage = showImages,
            shape = shape,
            modifier = Modifier.animateItem()
        )
        VideoFilterTemplateInfoSheet(
            component = component,
            visible = showInfo,
            template = template,
            layers = layers,
            onEdit = {
                onDismiss()
                component.editTemplate(name = template.name, layers = layers)
            },
            onDelete = { component.deleteTemplate(template.name) },
            onDismiss = { showInfo = false }
        )
    }
}

internal fun Map<String, List<VideoFilter>>.toTemplateFilters() = map { [name, layers] ->
    TemplateFilter(name, layers.map(::UiVideoFilter))
}