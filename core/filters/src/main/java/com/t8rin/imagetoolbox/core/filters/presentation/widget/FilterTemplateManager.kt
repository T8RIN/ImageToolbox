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

package com.t8rin.imagetoolbox.core.filters.presentation.widget

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.transform.Transformation
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.filters.presentation.model.previewKey
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.AddFiltersSheetComponent
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Add
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.ContentCopy
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.Deselect
import com.t8rin.imagetoolbox.core.resources.icons.DownloadFile
import com.t8rin.imagetoolbox.core.resources.icons.ExtensionOff
import com.t8rin.imagetoolbox.core.resources.icons.Info
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.resources.icons.Share
import com.t8rin.imagetoolbox.core.resources.icons.UploadFile
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedCheckbox
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.core.ui.widget.utils.rememberRetainedLazyListState

@Composable
fun FilterTemplateManager(
    component: AddFiltersSheetComponent,
    creationComponent: FilterTemplateCreationSheetComponent,
    onGoBack: () -> Unit
) {
    component.AttachLifecycle()

    val templates by component.templatesFlow.collectAsStateWithLifecycle()
    var infoTemplate by remember { mutableStateOf<TemplateFilter?>(null) }
    var showCreationSheet by remember { mutableStateOf(false) }

    FilterTemplateManagerContent(
        templates = templates,
        isLoading = component.isTemplatesLoading,
        onGoBack = onGoBack,
        onCreate = { showCreationSheet = true },
        onInfo = { infoTemplate = it },
        onDuplicate = component::duplicateTemplateFilter,
        onImport = component::importTemplateFilters,
        onExport = component::exportTemplateFilters,
        onShare = component::shareTemplateFilters,
        onDelete = component::removeTemplateFilters,
        onRequestFilterMapping = component::filterToTransformation
    )

    FilterTemplateInfoSheet(
        component = creationComponent,
        visible = infoTemplate != null,
        onDismiss = { visible ->
            if (!visible) infoTemplate = null
        },
        templateFilter = infoTemplate ?: TemplateFilter.Default,
        onRequestFilterMapping = component::filterToTransformation,
        onShareImage = component::shareImage,
        onSaveImage = component::saveImage,
        onSaveFile = { fileUri, content ->
            component.saveContentTo(
                content = content,
                fileUri = fileUri
            )
        },
        onConvertTemplateFilterToString = component::convertTemplateFilterToString,
        onRemoveTemplateFilter = component::removeTemplateFilter,
        onTemplateUpdated = { infoTemplate = it },
        onRequestTemplateFilename = { component.createTemplateFilename(infoTemplate) },
        onShareFile = { content ->
            component.shareContent(
                content = content,
                filename = component.createTemplateFilename(infoTemplate)
            )
        }
    )

    FilterTemplateCreationSheet(
        component = creationComponent,
        visible = showCreationSheet,
        onDismiss = { showCreationSheet = false }
    )
}

@Composable
fun FilterTemplateManagerContent(
    templates: List<TemplateFilter>,
    isLoading: Boolean,
    onGoBack: () -> Unit,
    onCreate: () -> Unit,
    onInfo: (TemplateFilter) -> Unit,
    onDuplicate: (TemplateFilter) -> Unit,
    onImport: (List<Uri>) -> Unit,
    onExport: (List<TemplateFilter>, Uri, () -> Unit) -> Unit,
    onShare: (List<TemplateFilter>) -> Unit,
    onDelete: (List<TemplateFilter>) -> Unit,
    onRequestFilterMapping: (UiFilter<*>) -> Transformation,
    canExport: (TemplateFilter) -> Boolean = { true },
    exportFilename: () -> String = { "filter_templates_${timestamp()}.zip" }
) {
    val isPortrait by isPortraitOrientationAsState()
    var selectedTemplates by remember { mutableStateOf(setOf<TemplateFilter>()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(templates) {
        selectedTemplates = selectedTemplates.intersect(templates.toSet())
    }

    val selected = remember(templates, selectedTemplates) {
        templates.filter { it in selectedTemplates }
    }
    val importPicker = rememberFilePicker(
        mimeType = MimeType.All,
        onSuccess = onImport
    )
    val exportPicker = rememberFileCreator(
        mimeType = MimeType.Zip,
        onSuccess = { uri ->
            onExport(selected, uri) { selectedTemplates = emptySet() }
        }
    )

    AdaptiveLayoutScreen(
        onGoBack = onGoBack,
        shouldDisableBackHandler = true,
        title = {
            Text(
                text = stringResource(R.string.manage_filter_templates),
                modifier = Modifier.marquee()
            )
        },
        topAppBarPersistentActions = {
            AnimatedVisibility(
                visible = !isLoading && templates.isNotEmpty(),
                enter = fadeIn() + scaleIn() + expandHorizontally(),
                exit = fadeOut() + scaleOut() + shrinkHorizontally()
            ) {
                EnhancedIconButton(
                    onClick = {
                        selectedTemplates = if (selected.size == templates.size) {
                            emptySet()
                        } else {
                            templates.toSet()
                        }
                    }
                ) {
                    val allSelected = selected.size == templates.size
                    Icon(
                        imageVector = if (allSelected) {
                            Icons.Outlined.Deselect
                        } else {
                            Icons.Outlined.SelectAll
                        },
                        contentDescription = stringResource(
                            if (allSelected) {
                                R.string.deselect_all
                            } else {
                                R.string.select_all
                            }
                        )
                    )
                }
            }
            AnimatedVisibility(
                visible = selected.isNotEmpty(),
                enter = fadeIn() + scaleIn() + expandHorizontally(),
                exit = fadeOut() + scaleOut() + shrinkHorizontally(),
                modifier = Modifier
                    .padding(8.dp)
                    .container(
                        shape = ShapeDefaults.circle,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        resultPadding = 0.dp
                    )
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selected.size.toString(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                    EnhancedIconButton(
                        onClick = { selectedTemplates = emptySet() }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.clear_selection)
                        )
                    }
                }
            }
            if (!isLoading && templates.isEmpty()) {
                TopAppBarEmoji()
            }
        },
        actions = {
            AnimatedVisibility(
                visible = selected.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val canExportSelection = selected.all(canExport)
                Row {
                    EnhancedIconButton(
                        enabled = selected.size == 1,
                        onClick = {
                            selected.singleOrNull()?.let(onDuplicate)
                            selectedTemplates = emptySet()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.duplicate)
                        )
                    }
                    EnhancedIconButton(
                        enabled = canExportSelection,
                        onClick = { exportPicker.make(exportFilename()) }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DownloadFile,
                            contentDescription = stringResource(R.string.export)
                        )
                    }
                    EnhancedIconButton(
                        enabled = canExportSelection,
                        onClick = { onShare(selected) }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.share)
                        )
                    }
                    EnhancedIconButton(
                        onClick = { showDeleteDialog = true },
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.delete)
                        )
                    }
                }
            }
        },
        imagePreview = {},
        placeImagePreview = false,
        showImagePreviewAsStickyHeader = false,
        placeControlsSeparately = true,
        canShowScreenData = true,
        buttons = { actions ->
            AnimatedVisibility(
                visible = !isLoading && (isPortrait || selected.isEmpty()),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val noTemplates = templates.isEmpty()
                BottomButtonsBlock(
                    isNoData = noTemplates,
                    onSecondaryButtonClick = if (noTemplates) {
                        onCreate
                    } else {
                        importPicker::pickFile
                    },
                    secondaryButtonIcon = if (noTemplates) {
                        Icons.Rounded.Add
                    } else {
                        Icons.Outlined.UploadFile
                    },
                    secondaryButtonText = if (noTemplates) {
                        stringResource(R.string.create_template)
                    } else {
                        stringResource(R.string.import_templates)
                    },
                    onPrimaryButtonClick = onCreate,
                    primaryButtonIcon = Icons.Rounded.Add,
                    primaryButtonText = stringResource(R.string.create_template),
                    isPrimaryButtonVisible = !noTemplates && selected.isEmpty(),
                    isSecondaryButtonVisible = !noTemplates && selected.isEmpty(),
                    showNullDataButtonAsContainer = true,
                    isScreenHaveNoDataContent = true,
                    showMiddleFabInRow = noTemplates,
                    middleFab = if (noTemplates) {
                        {
                            EnhancedFloatingActionButton(onClick = importPicker::pickFile) {
                                Icon(
                                    imageVector = Icons.Outlined.UploadFile,
                                    contentDescription = stringResource(R.string.import_templates)
                                )
                            }
                        }
                    } else null,
                    actions = {
                        if (isPortrait) actions()
                    }
                )
            }
        },
        controls = {
            AnimatedContent(
                targetState = when {
                    isLoading -> TemplateManagerState.Loading
                    templates.isEmpty() -> TemplateManagerState.Empty
                    else -> TemplateManagerState.Content
                },
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    )
            ) { state ->
                when (state) {
                    TemplateManagerState.Loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EnhancedLoadingIndicator()
                    }

                    TemplateManagerState.Empty -> EmptyTemplatesContent(
                        modifier = Modifier.padding(bottom = if (isPortrait) 100.dp else 0.dp)
                    )

                    TemplateManagerState.Content -> LazyColumn(
                        state = rememberRetainedLazyListState("filterTemplateManager"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 16.dp,
                            end = 16.dp,
                            bottom = if (isPortrait) 100.dp else 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        flingBehavior = enhancedFlingBehavior()
                    ) {
                        itemsIndexed(
                            items = templates,
                            key = { index, template ->
                                val filters = template.filters.map { it.previewKey() }
                                "$index-${template.name}-${filters.hashCode()}"
                            }
                        ) { index, template ->
                            val checked = template in selectedTemplates
                            PreferenceItemOverload(
                                title = template.name,
                                subtitle = stringResource(
                                    R.string.template_filters_count,
                                    template.filters.size
                                ),
                                shape = ShapeDefaults.byIndex(index, templates.size),
                                modifier = Modifier.animateItem(),
                                containerColor = if (checked) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (checked) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                onClick = {
                                    selectedTemplates = if (checked) {
                                        selectedTemplates - template
                                    } else {
                                        selectedTemplates + template
                                    }
                                },
                                startIcon = {
                                    TemplateFilterPreviewItem(
                                        modifier = Modifier.size(64.dp),
                                        templateFilter = template,
                                        onRequestFilterMapping = onRequestFilterMapping
                                    )
                                },
                                drawStartIconContainer = false,
                                endIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        EnhancedIconButton(onClick = { onInfo(template) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = stringResource(
                                                    R.string.template_filter
                                                )
                                            )
                                        }
                                        EnhancedCheckbox(
                                            checked = checked,
                                            onCheckedChange = {
                                                selectedTemplates = if (it) {
                                                    selectedTemplates + template
                                                } else {
                                                    selectedTemplates - template
                                                }
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    )

    EnhancedAlertDialog(
        visible = showDeleteDialog,
        onDismissRequest = { showDeleteDialog = false },
        title = { Text(stringResource(R.string.delete_templates)) },
        icon = {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = null
            )
        },
        text = {
            Text(
                text = stringResource(
                    R.string.delete_templates_warning,
                    selected.size
                ),
                textAlign = TextAlign.Center
            )
        },
        dismissButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                onClick = {
                    onDelete(selected)
                    selectedTemplates = emptySet()
                    showDeleteDialog = false
                }
            ) {
                Text(stringResource(R.string.delete))
            }
        },
        confirmButton = {
            EnhancedButton(onClick = { showDeleteDialog = false }) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private enum class TemplateManagerState {
    Loading,
    Empty,
    Content
}

@Composable
private fun EmptyTemplatesContent(modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.no_template_filters),
            fontSize = 18.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.size(16.dp))
        Icon(
            imageVector = Icons.Outlined.ExtensionOff,
            contentDescription = null,
            modifier = Modifier.size(128.dp)
        )
        Spacer(Modifier.weight(1f))
    }
}
