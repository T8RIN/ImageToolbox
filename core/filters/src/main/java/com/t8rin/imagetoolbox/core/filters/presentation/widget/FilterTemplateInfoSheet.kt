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

@file:Suppress("COMPOSE_APPLIER_CALL_MISMATCH")

package com.t8rin.imagetoolbox.core.filters.presentation.widget

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import coil3.request.ImageRequest
import coil3.request.error
import coil3.request.transformations
import coil3.transform.Transformation
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.toUiFilter
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.EditAlt
import com.t8rin.imagetoolbox.core.resources.icons.Extension
import com.t8rin.imagetoolbox.core.resources.icons.FilePresent
import com.t8rin.imagetoolbox.core.resources.icons.QrCode
import com.t8rin.imagetoolbox.core.resources.icons.QrCode2
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.ui.utils.capturable.capturable
import com.t8rin.imagetoolbox.core.ui.utils.capturable.rememberCaptureController
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.helper.LocalFilterPreviewModelProvider
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shimmer
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker
import com.t8rin.imagetoolbox.core.ui.widget.other.QrCode
import com.t8rin.imagetoolbox.core.ui.widget.other.QrCodeParams
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemDefaults
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.utils.appContext
import kotlinx.coroutines.launch

@Composable
internal fun FilterTemplateInfoSheet(
    component: FilterTemplateCreationSheetComponent,
    visible: Boolean,
    onDismiss: (Boolean) -> Unit,
    templateFilter: TemplateFilter,
    onShareImage: (Bitmap) -> Unit,
    onSaveImage: (Bitmap) -> Unit,
    onSaveFile: (fileUri: Uri, content: String) -> Unit,
    onConvertTemplateFilterToString: suspend (TemplateFilter) -> String,
    onRemoveTemplateFilter: (TemplateFilter) -> Unit,
    onShareFile: (content: String) -> Unit,
    onRequestTemplateFilename: () -> String,
    onRequestFilterMapping: (UiFilter<*>) -> Transformation,
    onTemplateUpdated: (TemplateFilter) -> Unit = {}
) {
    var showEditTemplateSheet by rememberSaveable(visible) {
        mutableStateOf(false)
    }

    FilterTemplateInfoSheetContent(
        visible = visible,
        onDismiss = onDismiss,
        templateFilter = templateFilter,
        onShareImage = onShareImage,
        onSaveImage = onSaveImage,
        onSaveFile = onSaveFile,
        onConvertTemplateFilterToString = onConvertTemplateFilterToString,
        onRemoveTemplateFilter = onRemoveTemplateFilter,
        onShareFile = onShareFile,
        onRequestTemplateFilename = onRequestTemplateFilename,
        onRequestFilterMapping = onRequestFilterMapping,
        onEdit = { showEditTemplateSheet = true },
        editSheet = {
            FilterTemplateCreationSheet(
                visible = showEditTemplateSheet,
                onDismiss = { showEditTemplateSheet = false },
                initialTemplateFilter = templateFilter,
                onSave = onTemplateUpdated,
                component = component
            )
        }
    )
}

@Composable
fun FilterTemplateInfoSheetContent(
    visible: Boolean,
    onDismiss: (Boolean) -> Unit,
    templateFilter: TemplateFilter,
    onShareImage: (Bitmap) -> Unit,
    onSaveImage: (Bitmap) -> Unit,
    onSaveFile: (fileUri: Uri, content: String) -> Unit,
    onConvertTemplateFilterToString: suspend (TemplateFilter) -> String?,
    onRemoveTemplateFilter: (TemplateFilter) -> Unit,
    onShareFile: (content: String) -> Unit,
    onRequestTemplateFilename: () -> String,
    onRequestFilterMapping: (UiFilter<*>) -> Transformation,
    onEdit: () -> Unit,
    canShare: Boolean = true,
    fileMimeType: MimeType.Single = MimeType.All,
    editSheet: (@Composable () -> Unit)? = null
) {
    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        confirmButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = {
                    onDismiss(false)
                }
            ) {
                Text(stringResource(R.string.close))
            }
        },
        title = {
            TitleItem(
                text = stringResource(id = R.string.template_filter),
                icon = Icons.Outlined.Extension
            )
        }
    ) {
        var filterContent by rememberSaveable(templateFilter, canShare) {
            mutableStateOf(if (canShare) "" else null)
        }
        LaunchedEffect(templateFilter, canShare) {
            if (canShare) filterContent = onConvertTemplateFilterToString(templateFilter)
        }

        var showShareDialog by rememberSaveable {
            mutableStateOf(false)
        }

        var showDeleteDialog by rememberSaveable {
            mutableStateOf(false)
        }

        val qrContent = filterContent
        val scope = rememberCoroutineScope()
        val captureController = rememberCaptureController()

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            flingBehavior = enhancedFlingBehavior()
        ) {
            item {
                Column(Modifier.capturable(captureController)) {
                    if (qrContent != null) Spacer(modifier = Modifier.height(32.dp))
                    BoxWithConstraints(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = ShapeDefaults.default
                            )
                            .padding(16.dp)
                    ) {
                        val targetSize = min(min(this.maxWidth, maxHeight), 300.dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (qrContent != null) {
                                QrCode(
                                    content = qrContent,
                                    qrParams = QrCodeParams(),
                                    modifier = Modifier
                                        .padding(top = 36.dp, bottom = 16.dp)
                                        .size(targetSize)
                                )
                            } else {
                                TemplateFilterPreviewItem(
                                    modifier = Modifier
                                        .padding(bottom = 16.dp)
                                        .size(targetSize),
                                    templateFilter = templateFilter,
                                    onRequestFilterMapping = onRequestFilterMapping
                                )
                            }

                            Text(
                                text = templateFilter.name,
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(targetSize)
                            )
                        }

                        if (qrContent != null) {
                            TemplateFilterPreviewItem(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (-48).dp)
                                    .size(64.dp),
                                templateFilter = templateFilter,
                                onRequestFilterMapping = onRequestFilterMapping
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    EnhancedIconButton(
                        onClick = { showDeleteDialog = true },
                        containerColor = MaterialTheme.colorScheme.error
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.delete)
                        )
                    }
                    if (canShare) {
                        EnhancedButton(
                            onClick = { showShareDialog = true },
                            modifier = Modifier.fillMaxWidth(0.75f)
                        ) {
                            Text(stringResource(R.string.share))
                        }
                    }
                    EnhancedIconButton(
                        onClick = onEdit,
                        containerColor = MaterialTheme.colorScheme.secondary
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditAlt,
                            contentDescription = stringResource(R.string.edit)
                        )
                    }
                }
            }
        }

        EnhancedAlertDialog(
            visible = showDeleteDialog,
            onDismissRequest = { showDeleteDialog = false },
            confirmButton = {
                EnhancedButton(
                    onClick = { showDeleteDialog = false }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            dismissButton = {
                EnhancedButton(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    onClick = {
                        onRemoveTemplateFilter(templateFilter)
                        onDismiss(false)
                        showDeleteDialog = false
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            title = {
                Text(stringResource(R.string.delete_template))
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.delete)
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TemplateFilterPreviewItem(
                        modifier = Modifier
                            .sizeIn(
                                maxHeight = 80.dp,
                                maxWidth = 80.dp
                            )
                            .aspectRatio(1f),
                        templateFilter = templateFilter,
                        onRequestFilterMapping = onRequestFilterMapping
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(stringResource(R.string.delete_template_warn))
                }
            }
        )

        val saveLauncher = rememberFileCreator(
            mimeType = fileMimeType,
            onSuccess = { uri ->
                showShareDialog = false
                onSaveFile(uri, filterContent.orEmpty())
            }
        )

        EnhancedAlertDialog(
            visible = canShare && showShareDialog,
            onDismissRequest = { showShareDialog = false },
            confirmButton = {
                EnhancedButton(
                    onClick = { showShareDialog = false },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            title = {
                Text(stringResource(R.string.share))
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.AutoFixHigh,
                    contentDescription = null
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (qrContent != null) {
                        PreferenceItem(
                            title = stringResource(R.string.as_qr_code),
                            shape = ShapeDefaults.top,
                            startIcon = Icons.Outlined.QrCode,
                            onClick = {
                                showShareDialog = false
                                scope.launch { onShareImage(captureController.bitmap()) }
                            },
                            titleFontStyle = PreferenceItemDefaults.TitleFontStyleCentered
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    PreferenceItem(
                        title = stringResource(R.string.as_file),
                        shape = if (qrContent == null) ShapeDefaults.top else ShapeDefaults.center,
                        startIcon = Icons.Rounded.FilePresent,
                        onClick = {
                            showShareDialog = false
                            onShareFile(filterContent.orEmpty())
                        },
                        titleFontStyle = PreferenceItemDefaults.TitleFontStyleCentered
                    )
                    Spacer(Modifier.height(4.dp))
                    if (qrContent != null) {
                        PreferenceItem(
                            title = stringResource(R.string.save_as_qr_code_image),
                            shape = ShapeDefaults.center,
                            startIcon = Icons.Rounded.QrCode2,
                            onClick = {
                                showShareDialog = false
                                scope.launch { onSaveImage(captureController.bitmap()) }
                            },
                            titleFontStyle = PreferenceItemDefaults.TitleFontStyleCentered
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    PreferenceItem(
                        title = stringResource(R.string.save_as_file),
                        shape = ShapeDefaults.bottom,
                        startIcon = Icons.Rounded.Save,
                        onClick = {
                            saveLauncher.make(onRequestTemplateFilename())
                        },
                        titleFontStyle = PreferenceItemDefaults.TitleFontStyleCentered
                    )
                }
            }
        )

        editSheet?.invoke()
    }
}

@Composable
internal fun TemplateFilterPreviewItem(
    modifier: Modifier,
    onRequestFilterMapping: (UiFilter<*>) -> Transformation,
    templateFilter: TemplateFilter
) {
    val previewModel = LocalFilterPreviewModelProvider.current.preview

    var loading by remember {
        mutableStateOf(false)
    }

    Picture(
        model = remember(templateFilter, previewModel) {
            ImageRequest.Builder(appContext)
                .data(previewModel.data)
                .error(R.drawable.filter_preview_source)
                .transformations(templateFilter.filters.map { onRequestFilterMapping(it.toUiFilter()) })
                .diskCacheKey(templateFilter.toString() + previewModel.data.hashCode())
                .memoryCacheKey(templateFilter.toString() + previewModel.data.hashCode())
                .size(300, 300)
                .build()
        },
        onLoading = {
            loading = true
        },
        onSuccess = {
            loading = false
        },
        contentScale = ContentScale.Crop,
        contentDescription = null,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .transparencyChecker()
            .shimmer(loading)
    )
}
