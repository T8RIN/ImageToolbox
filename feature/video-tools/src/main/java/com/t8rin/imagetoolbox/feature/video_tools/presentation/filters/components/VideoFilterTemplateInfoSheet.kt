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
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.canExportTemplate
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.layer
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent

@Composable
internal fun VideoFilterTemplateInfoSheet(
    component: FiltersVideoToolComponent,
    visible: Boolean,
    template: TemplateFilter,
    layers: List<VideoFilter>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    FilterTemplateInfoSheetContent(
        visible = visible,
        onDismiss = { if (!it) onDismiss() },
        templateFilter = template,
        onShareImage = { component.addFiltersSheetComponent.shareImage(it) },
        onSaveImage = { component.addFiltersSheetComponent.saveImage(it) },
        onSaveFile = { uri, _ ->
            component.exportTemplates(
                templates = mapOf(template.name to layers),
                uri = uri
            )
        },
        onConvertTemplateFilterToString = {
            component.templateString(
                name = it.name,
                layers = layers
            )
        },
        onRemoveTemplateFilter = { onDelete() },
        onShareFile = { component.shareTemplates(mapOf(template.name to layers)) },
        onRequestTemplateFilename = component::templateFilename,
        onRequestFilterMapping = {
            component.filterToTransformation(
                layer = it.layer,
                previous = null
            )
        },
        onEdit = {
            onDismiss()
            onEdit()
        },
        canShare = layers.canExportTemplate,
        fileMimeType = MimeType.Zip
    )
}