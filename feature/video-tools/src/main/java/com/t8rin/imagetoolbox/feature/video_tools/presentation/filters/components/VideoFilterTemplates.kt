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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterTemplateAddingGroup
import com.t8rin.imagetoolbox.core.filters.presentation.widget.TemplateFilterSelectionItem
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.FilterTemplatesList
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterTemplates(
    component: FiltersVideoToolComponent,
    showImages: Boolean,
    onDismiss: () -> Unit
) {
    val sheet = component.addFiltersSheetComponent
    val templateFilters by sheet.templatesFlow.collectAsStateWithLifecycle()

    FilterTemplatesList(
        templateFilters = templateFilters,
        addingGroup = {
            FilterTemplateAddingGroup(
                onAddTemplateFilterFromString = sheet::addTemplateFilterFromString,
                onAddTemplateFilterFromUri = sheet::addTemplateFilterFromUri,
                onCreate = {
                    onDismiss()
                    component.createTemplate(emptyList())
                }
            )
        }
    ) { template, shape ->
        var showInfo by rememberSaveable { mutableStateOf(false) }
        TemplateFilterSelectionItem(
            templateFilter = template,
            onClick = {
                onDismiss()
                component.applyTemplate(template)
            },
            onLongClick = { component.previewTemplate(template) },
            onInfoClick = { showInfo = true },
            onRequestFilterMapping = sheet::filterToTransformation,
            showPreviewImage = showImages,
            shape = shape,
            modifier = Modifier.animateItem()
        )
        VideoFilterTemplateInfoSheet(
            component = component,
            visible = showInfo,
            template = template,
            onEdit = onDismiss,
            onDismiss = { showInfo = false }
        )
    }
}