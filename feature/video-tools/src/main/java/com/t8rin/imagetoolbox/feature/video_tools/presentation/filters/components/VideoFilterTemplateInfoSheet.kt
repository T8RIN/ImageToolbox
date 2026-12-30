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
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.widget.FilterTemplateInfoSheetContent
import com.t8rin.imagetoolbox.feature.video_tools.domain.canExportTemplate
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterTemplateInfoSheet(
    component: FiltersVideoToolComponent,
    visible: Boolean,
    template: TemplateFilter,
    onEdit: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheet = component.addFiltersSheetComponent
    FilterTemplateInfoSheetContent(
        visible = visible,
        onDismiss = { if (!it) onDismiss() },
        templateFilter = template,
        onShareImage = sheet.picker::shareImage,
        onSaveImage = sheet.picker::saveImage,
        onSaveFile = { uri, _ ->
            sheet.exportTemplateFilters(
                templates = listOf(template),
                uri = uri
            )
        },
        onConvertTemplateFilterToString = sheet::convertTemplateFilterToString,
        onRemoveTemplateFilter = sheet::removeTemplateFilter,
        onShareFile = { sheet.shareTemplateFilters(listOf(template)) },
        onRequestTemplateFilename = sheet::templateFilename,
        onRequestFilterMapping = sheet::filterToTransformation,
        onEdit = {
            onDismiss()
            onEdit()
            component.editTemplate(template)
        },
        canShare = template.canExportTemplate,
        fileMimeType = MimeType.Zip
    )
}