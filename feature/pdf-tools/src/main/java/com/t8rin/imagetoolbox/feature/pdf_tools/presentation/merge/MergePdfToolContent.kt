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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.merge

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.controls.FileReorderVerticalList
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BasePdfToolContent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.merge.screenLogic.MergePdfToolComponent

@Composable
fun MergePdfToolContent(
    component: MergePdfToolComponent
) {
    BasePdfToolContent(
        component = component,
        contentPicker = rememberFilePicker(
            mimeType = MimeType.Pdf,
            onSuccess = component::setUris
        ),
        isPickedAlready = !component.initialUris.isNullOrEmpty(),
        canShowScreenData = component.uris.isNotEmpty(),
        title = stringResource(R.string.merge_pdf),
        secondaryButtonText = stringResource(R.string.pick_files),
        noDataText = stringResource(R.string.pick_files_to_start),
        canSave = component.canProcess,
        passwordUri = component.passwordUri,
        controls = {
            val addFilesPicker = rememberFilePicker(
                mimeType = MimeType.Pdf,
                onSuccess = component::addUris
            )

            FileReorderVerticalList(
                files = component.uris,
                previewUri = component::previewUri,
                additionalInfo = { "${component.pageCount(it)} ${stringResource(R.string.pages_short)}" },
                onReorder = component::setUris,
                onNeedToAddFile = addFilesPicker::pickFile,
                onNeedToRemoveFileAt = component::removeAt
            )
        }
    )
}