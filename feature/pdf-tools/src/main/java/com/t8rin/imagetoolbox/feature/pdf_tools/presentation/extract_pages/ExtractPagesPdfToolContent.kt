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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.data.coil.PdfImageRequest
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.Image
import com.t8rin.imagetoolbox.core.resources.icons.NoteSticky
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberPdfPages
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.controls.page.PageSelectionItem
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.PresetSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagesPreviewWithSelection
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BasePdfToolContent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.PdfPreviewItem
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_pages.screenLogic.ExtractPagesPdfToolComponent

@Composable
fun ExtractPagesPdfToolContent(
    component: ExtractPagesPdfToolComponent
) {
    val pagesCount by rememberPdfPages(component.uri)
    val params = component.params
    val selectedPagesSize = params.pages?.size ?: 0
    val isPortrait by isPortraitOrientationAsState()

    var trigger by remember {
        mutableIntStateOf(0)
    }

    val savePdfToImages: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.save(
            oneTimeSaveLocationUri = it
        )
    }
    var showFolderSelectionDialog by rememberSaveable {
        mutableStateOf(false)
    }


    BasePdfToolContent(
        component = component,
        contentPicker = rememberFilePicker(
            mimeType = MimeType.Pdf,
            onSuccess = component::setUri
        ),
        isPickedAlready = component.initialUri != null,
        canShowScreenData = component.uri != null,
        title = stringResource(R.string.pdf_to_images),
        topAppBarPersistentActions = {
            AnimatedVisibility(
                visible = selectedPagesSize != pagesCount,
                enter = fadeIn() + scaleIn() + expandHorizontally(),
                exit = fadeOut() + scaleOut() + shrinkHorizontally()
            ) {
                EnhancedIconButton(
                    onClick = {
                        component.updatePages(
                            List(pagesCount) { it }
                        )
                        trigger++
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SelectAll,
                        contentDescription = "Select All"
                    )
                }
            }
            AnimatedVisibility(
                modifier = Modifier
                    .padding(8.dp)
                    .container(
                        shape = ShapeDefaults.circle,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        resultPadding = 0.dp
                    ),
                visible = selectedPagesSize != 0
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    selectedPagesSize.takeIf { it != 0 }?.let {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = selectedPagesSize.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    EnhancedIconButton(
                        onClick = {
                            component.updatePages(emptyList())
                            trigger++
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                }
            }
        },
        canSave = !params.pages.isNullOrEmpty(),
        imagePreview = {
            key(trigger, pagesCount, component.uri) {
                ImagesPreviewWithSelection(
                    imageUris = remember(pagesCount, component.uri) {
                        List(pagesCount) {
                            PdfImageRequest(
                                data = component.uri,
                                pdfPage = it
                            )
                        }
                    },
                    imageFrames = remember(params.pages) {
                        ImageFrames.ManualSelection(
                            params.pages.orEmpty().map { it + 1 }
                        )
                    },
                    onFrameSelectionChange = { frames ->
                        component.updatePages(
                            frames.getFramePositions(pagesCount).map { it - 1 }
                        )
                    },
                    isPortrait = isPortrait,
                    isLoadingImages = false
                )
            }
        },
        placeImagePreview = true,
        controls = {
            component.uri?.let {
                PdfPreviewItem(
                    uri = it,
                    onRemove = {
                        component.setUri(null)
                    }
                )
                Spacer(Modifier.height(16.dp))
            }

            PageSelectionItem(
                value = params.pages,
                onValueChange = {
                    component.updatePages(it)
                    trigger++
                },
                pageCount = pagesCount
            )

            Spacer(Modifier.height(8.dp))
            PresetSelector(
                value = params.preset,
                includeTelegramOption = false,
                onValueChange = {
                    if (it is Preset.Percentage) {
                        component.selectPreset(it)
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            DataSelector(
                value = params.mode,
                onValueChange = component::updateMode,
                entries = PdfPageRenderMode.entries,
                title = stringResource(R.string.mode),
                titleIcon = Icons.Outlined.Image,
                spanCount = 1,
                itemContentText = {
                    stringResource(
                        when (it) {
                            PdfPageRenderMode.System -> R.string.system
                            PdfPageRenderMode.Color -> R.string.color
                            PdfPageRenderMode.Transparent -> R.string.code_preview_transparent_background
                            PdfPageRenderMode.Grayscale -> R.string.grayscale
                            PdfPageRenderMode.BlackAndWhite -> R.string.black_and_white
                        }
                    )
                }
            )
            AnimatedVisibility(params.mode != PdfPageRenderMode.System) {
                PreferenceRowSwitch(
                    modifier = Modifier.padding(top = 8.dp),
                    title = stringResource(R.string.pdf_include_annotations),
                    subtitle = stringResource(R.string.pdf_include_annotations_sub),
                    startIcon = Icons.Outlined.NoteSticky,
                    checked = params.includeAnnotations,
                    onClick = component::updateIncludeAnnotations
                )
            }
            if (component.imageInfo.imageFormat.canChangeCompressionValue) {
                Spacer(Modifier.height(8.dp))
            }
            QualitySelector(
                imageFormat = component.imageInfo.imageFormat,
                quality = component.imageInfo.quality,
                onQualityChange = component::setQuality
            )
            Spacer(Modifier.height(8.dp))
            ImageFormatSelector(
                forceEnabled = true,
                entries = if (params.mode == PdfPageRenderMode.Transparent) {
                    ImageFormatGroup.alphaContainedEntries
                } else ImageFormatGroup.entries,
                value = component.imageInfo.imageFormat,
                onValueChange = component::updateImageFormat,
                quality = component.imageInfo.quality,
            )
        },
        onFilledPassword = {
            component.setUri(component.uri)
        },
        onPrimaryButtonClick = { savePdfToImages(null) },
        onPrimaryButtonLongClick = { showFolderSelectionDialog = true },
        shareDialogTitle = stringResource(R.string.image),
        shareDialogIcon = Icons.Outlined.Image
    )

    OneTimeSaveLocationSelectionDialog(
        visible = showFolderSelectionDialog,
        onDismiss = { showFolderSelectionDialog = false },
        onSaveRequest = savePdfToImages,
        formatForFilenameSelection = component.getFormatForFilenameSelection(pagesCount),
        hasOriginalUri = false
    )
}