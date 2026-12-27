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
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterTemplateManagerContent
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberPrevious
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.canExportTemplate
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.layer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterTemplateManager(
    component: FiltersVideoToolComponent,
    templates: Map<String, List<VideoFilter>>
) {
    var infoName by rememberSaveable { mutableStateOf<String?>(null) }
    val items = remember(templates) { templates.toTemplateFilters() }
    fun selected(items: List<TemplateFilter>) =
        items.associate { it.name to templates.getValue(it.name) }

    FilterTemplateManagerContent(
        templates = items,
        isLoading = component.isImageLoading && !component.creatingTemplate,
        onGoBack = component::hideTemplateManager,
        onCreate = { component.createTemplate() },
        onInfo = { infoName = it.name },
        onDuplicate = { component.duplicateTemplate(it.name) },
        onImport = component::importTemplates,
        onExport = { selection, uri, onSuccess ->
            component.exportTemplates(
                templates = selected(selection),
                uri = uri,
                onSuccess = onSuccess
            )
        },
        onShare = { component.shareTemplates(selected(it)) },
        onDelete = { selection -> component.deleteTemplates(selection.map { it.name }) },
        onRequestFilterMapping = {
            component.filterToTransformation(
                layer = it.layer,
                previous = null
            )
        },
        canExport = { templates.getValue(it.name).canExportTemplate },
        exportFilename = component::templateFilename
    )

    val info = items.find { it.name == infoName }?.let { it to templates.getValue(it.name) }
    val previousInfo = rememberPrevious(info, shouldUpdate = { _, value -> value != null })
    val [template, layers] = info ?: previousInfo ?: return

    VideoFilterTemplateInfoSheet(
        component = component,
        visible = info != null,
        template = template,
        layers = layers,
        onEdit = { component.editTemplate(name = template.name, layers = layers) },
        onDelete = { component.deleteTemplate(template.name) },
        onDismiss = { infoName = null }
    )
}