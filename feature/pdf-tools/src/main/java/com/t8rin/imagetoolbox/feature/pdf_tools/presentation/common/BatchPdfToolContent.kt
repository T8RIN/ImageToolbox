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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFolderPicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageCounter
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet

@Composable
internal fun BatchPdfToolContent(
    component: BatchPdfToolComponent,
    title: String,
    imagePreview: (@Composable () -> Unit)? = null,
    previewSpacing: Dp = 16.dp,
    controls: @Composable () -> Unit
) {
    val folderPicker = rememberFolderPicker(onSuccess = component::saveToFolder)
    val count = component.uris.size
    val isBatch = count > 1
    var showPreviewSheet by rememberSaveable { mutableStateOf(false) }

    BasePdfToolContent(
        component = component,
        contentPicker = rememberFilePicker(
            mimeType = MimeType.Pdf,
            onSuccess = component::setUris
        ),
        isPickedAlready = !component.initialUris.isNullOrEmpty(),
        canShowScreenData = count > 0,
        title = title,
        secondaryButtonText = stringResource(R.string.pick_files),
        noDataText = stringResource(R.string.pick_files_to_start),
        canSave = component.canProcess,
        onPrimaryButtonClick = if (isBatch) folderPicker::launch else null,
        done = component.done,
        left = if (isBatch) count else -1,
        passwordUri = component.passwordUri.takeIf { isBatch },
        placeImagePreview = imagePreview != null,
        showImagePreviewAsStickyHeader = imagePreview != null,
        imagePreview = {
            key(component.previewUri) { imagePreview?.invoke() }
        },
        controls = {
            if (imagePreview == null) {
                component.selectedUri?.let { uri ->
                    PdfPreviewItem(
                        uri = uri,
                        previewUri = component.previewUri,
                        pageCount = component.pageCount,
                        onRemove = { component.removeUri(uri) }
                    )
                    Spacer(Modifier.height(previewSpacing))
                }
            }
            ImageCounter(
                imageCount = count.takeIf { it > 1 },
                text = R.string.files_count,
                onRepick = { showPreviewSheet = true }
            )
            controls()
        }
    )

    val isPortrait by isPortraitOrientationAsState()
    PickImageFromUrisSheet(
        visible = showPreviewSheet,
        onDismiss = { showPreviewSheet = false },
        uris = component.uris,
        previewUri = component::previewUri,
        selectedUri = component.selectedUri,
        onUriPicked = component::selectUri,
        onUriRemoved = component::removeUri,
        columns = if (isPortrait) 2 else 4
    )

    FailedPdfSavesSheet(
        failures = component.failedSaves,
        previewUri = component::previewUri,
        pageCount = component::pageCount,
        onNavigate = component.onNavigate,
        onDismiss = component::dismissFailedSaves
    )
}