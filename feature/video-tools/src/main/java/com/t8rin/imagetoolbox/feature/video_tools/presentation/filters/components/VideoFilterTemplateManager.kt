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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterTemplateManagerContent
import com.t8rin.imagetoolbox.feature.video_tools.domain.canExportTemplate
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterTemplateManager(
    component: FiltersVideoToolComponent
) {
    val sheet = component.addFiltersSheetComponent
    val templates by sheet.templatesFlow.collectAsStateWithLifecycle()
    var infoName by rememberSaveable { mutableStateOf<String?>(null) }

    FilterTemplateManagerContent(
        templates = templates,
        isLoading = sheet.isTemplatesLoading || component.isImageLoading && !component.creatingTemplate,
        onGoBack = component::hideTemplateManager,
        onCreate = { component.createTemplate() },
        onInfo = { infoName = it.name },
        onDuplicate = sheet::duplicateTemplateFilter,
        onImport = sheet::importTemplateFilters,
        onExport = sheet::exportTemplateFilters,
        onShare = sheet::shareTemplateFilters,
        onDelete = sheet::removeTemplateFilters,
        onRequestFilterMapping = sheet::filterToTransformation,
        canExport = { it.canExportTemplate },
        exportFilename = sheet::templateFilename
    )

    val info = infoName?.let { name -> templates.find { it.name == name } }
    VideoFilterTemplateInfoSheet(
        component = component,
        visible = info != null,
        template = info ?: TemplateFilter.Default,
        onDismiss = { infoName = null }
    )
}