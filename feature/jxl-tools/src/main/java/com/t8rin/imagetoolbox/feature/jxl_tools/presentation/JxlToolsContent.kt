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

package com.t8rin.imagetoolbox.feature.jxl_tools.presentation

import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.isJxl
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.components.JxlToolsBitmapPreview
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.components.JxlToolsButtons
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.components.JxlToolsControls
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.components.JxlToolsNoDataControls
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.components.JxlToolsTopAppBarActions
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.screenLogic.JxlToolsComponent

@Composable
fun JxlToolsContent(
    component: JxlToolsComponent
) {
    var pendingJxlType by remember {
        mutableStateOf<JxlToolsScreen.Type?>(null)
    }
    val pickJpegsLauncher = rememberFilePicker(
        mimeType = MimeType.JpgAll,
        onSuccess = { list: List<Uri> ->
            list.let { uris ->
                component.setType(
                    type = JxlToolsScreen.Type.JpegToJxl(uris)
                )
            }
        }
    )

    val pickJxlsLauncher = rememberFilePicker { list: List<Uri> ->
        list.filter {
            it.isJxl()
        }.let { uris ->
            if (uris.isEmpty()) {
                AppToastHost.showToast(
                    message = getString(R.string.select_jxl_image_to_start),
                    icon = Icons.Filled.Jxl
                )
            } else {
                component.setType(
                    type = when (pendingJxlType ?: component.type) {
                        is JxlToolsScreen.Type.JxlToGif -> JxlToolsScreen.Type.JxlToGif(uris)
                        is JxlToolsScreen.Type.JxlToApng -> JxlToolsScreen.Type.JxlToApng(uris)
                        is JxlToolsScreen.Type.JxlToWebp -> JxlToolsScreen.Type.JxlToWebp(uris)
                        is JxlToolsScreen.Type.MergeJxl -> JxlToolsScreen.Type.MergeJxl(uris)
                        else -> JxlToolsScreen.Type.JxlToJpeg(uris)
                    }
                )
                pendingJxlType = null
            }
        }
    }

    val pickSingleJxlLauncher = rememberFilePicker { uri: Uri ->
        if (uri.isJxl()) {
            component.setType(
                type = JxlToolsScreen.Type.JxlToImage(uri)
            )
        } else {
            AppToastHost.showToast(
                message = getString(R.string.select_jxl_image_to_start),
                icon = Icons.Filled.Jxl
            )
        }
    }

    val imagePicker = rememberImagePicker { uris: List<Uri> ->
        component.setType(
            type = JxlToolsScreen.Type.ImageToJxl(uris)
        )
    }

    val addImagesImagePicker = rememberImagePicker { uris: List<Uri> ->
        component.setType(
            type = JxlToolsScreen.Type.ImageToJxl(
                (component.type as? JxlToolsScreen.Type.ImageToJxl)?.imageUris?.plus(uris)
                    ?.distinct()
            )
        )
    }

    val addJpegsLauncher = rememberFilePicker(
        mimeType = MimeType.JpgAll,
        onSuccess = { list: List<Uri> ->
            component.setType(
                type = (component.type as? JxlToolsScreen.Type.JpegToJxl)?.let {
                    it.copy(jpegImageUris = it.jpegImageUris?.plus(list)?.distinct())
                }
            )
        }
    )

    val addJxlsLauncher = rememberFilePicker { list: List<Uri> ->
        list.filter {
            it.isJxl()
        }.let { uris ->
            if (uris.isEmpty()) {
                AppToastHost.showToast(
                    message = getString(R.string.select_jxl_image_to_start),
                    icon = Icons.Filled.Jxl
                )
            } else {
                component.setType(
                    type = when (val type = component.type) {
                        is JxlToolsScreen.Type.JxlToJpeg -> type.copy(
                            jxlImageUris = type.jxlImageUris?.plus(uris)?.distinct()
                        )

                        is JxlToolsScreen.Type.JxlToGif -> type.copy(
                            jxlUris = type.jxlUris?.plus(uris)?.distinct()
                        )

                        is JxlToolsScreen.Type.JxlToApng -> type.copy(
                            jxlUris = type.jxlUris?.plus(uris)?.distinct()
                        )

                        is JxlToolsScreen.Type.JxlToWebp -> type.copy(
                            jxlUris = type.jxlUris?.plus(uris)?.distinct()
                        )

                        is JxlToolsScreen.Type.MergeJxl -> type.copy(
                            jxlUris = type.jxlUris?.plus(uris)?.distinct()
                        )

                        else -> type
                    }
                )
            }
        }
    }

    fun pickImage(type: JxlToolsScreen.Type? = null) {
        when (type ?: component.type) {
            is JxlToolsScreen.Type.ImageToJxl -> imagePicker.pickImage()
            is JxlToolsScreen.Type.JpegToJxl -> pickJpegsLauncher.pickFile()
            is JxlToolsScreen.Type.JxlToImage -> pickSingleJxlLauncher.pickFile()
            is JxlToolsScreen.Type.JxlToJpeg -> {
                pendingJxlType = type
                pickJxlsLauncher.pickFile()
            }

            is JxlToolsScreen.Type.JxlToGif -> {
                pendingJxlType = type
                pickJxlsLauncher.pickFile()
            }

            is JxlToolsScreen.Type.JxlToApng -> {
                pendingJxlType = type
                pickJxlsLauncher.pickFile()
            }

            is JxlToolsScreen.Type.JxlToWebp -> {
                pendingJxlType = type
                pickJxlsLauncher.pickFile()
            }

            is JxlToolsScreen.Type.MergeJxl -> {
                pendingJxlType = type
                pickJxlsLauncher.pickFile()
            }

            null -> pickJxlsLauncher.pickFile()
        }
    }

    val addImages: () -> Unit = {
        when (component.type) {
            is JxlToolsScreen.Type.ImageToJxl -> addImagesImagePicker.pickImage()
            is JxlToolsScreen.Type.JpegToJxl -> addJpegsLauncher.pickFile()
            else -> addJxlsLauncher.pickFile()
        }
    }

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    AdaptiveLayoutScreen(
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = when (val type = component.type) {
                    null -> stringResource(R.string.jxl_tools)
                    else -> stringResource(type.title)
                },
                input = component.type,
                isLoading = component.isLoading,
                size = null
            )
        },
        onGoBack = onBack,
        topAppBarPersistentActions = {
            JxlToolsTopAppBarActions(component = component)
        },
        actions = {
            if (component.type is JxlToolsScreen.Type.JxlToImage) {
                var editSheetData by remember {
                    mutableStateOf(listOf<Uri>())
                }
                ShareButton(
                    enabled = !component.isLoading && component.canSave,
                    onShare = component::performSharing,
                    onEdit = { editSheetData = component.selectedImageUris.map { it.toUri() } }
                )
                ProcessImagesPreferenceSheet(
                    uris = editSheetData,
                    visible = editSheetData.isNotEmpty(),
                    onDismiss = { editSheetData = emptyList() },
                    onNavigate = component.onNavigate
                )
            }
        },
        imagePreview = {
            JxlToolsBitmapPreview(
                component = component,
                onAddImages = addImages
            )
        },
        placeImagePreview = component.type == null
                || component.type is JxlToolsScreen.Type.JxlToImage
                || component.type is JxlToolsScreen.Type.ImageToJxl,
        showImagePreviewAsStickyHeader = false,
        autoClearFocus = false,
        controls = {
            JxlToolsControls(
                component = component,
                onAddImages = addImages
            )
        },
        contentPadding = animateDpAsState(
            if (component.type == null) 12.dp
            else 20.dp
        ).value,
        buttons = { actions ->
            JxlToolsButtons(
                component = component,
                actions = actions,
                onPickImage = ::pickImage,
                imagePicker = imagePicker
            )
        },
        insetsForNoData = WindowInsets(0),
        noDataControls = {
            JxlToolsNoDataControls(::pickImage)
        },
        canShowScreenData = component.type != null
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.left,
        onCancelLoading = component::cancelSaving
    )

    ExitWithoutSavingDialog(
        onExit = component::clearAll,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}
