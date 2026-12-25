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

package com.t8rin.imagetoolbox.core.ui.widget.sheets

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.domain.history.model.SavedProject
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.resources.HistoryToggleOff
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.DeleteSweep
import com.t8rin.imagetoolbox.core.resources.icons.FolderZip
import com.t8rin.imagetoolbox.core.resources.icons.History
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.ui.utils.ProjectHistory
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberHumanFileSize
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem

@Composable
fun ProjectHistoryButton(
    history: ProjectHistory,
    mimeType: MimeType.Single,
    haveChanges: Boolean,
    onOpen: (Uri) -> Unit
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var projectToOpen by rememberSaveable { mutableStateOf<Uri?>(null) }
    var projectToSave by rememberSaveable { mutableStateOf<String?>(null) }
    val projects by history.projects.collectAsStateWithLifecycle(emptyList())
    val saver = rememberFileCreator(
        mimeType = mimeType,
        onFailure = { projectToSave = null },
        onSuccess = { uri ->
            projectToSave?.let { history.saveCopy(it, uri) }
            projectToSave = null
        }
    )

    EnhancedIconButton(
        onClick = { showSheet = true }
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null
        )
    }

    ProjectHistorySheet(
        visible = showSheet,
        onDismiss = { showSheet = it },
        projects = projects,
        saveToHistory = history.enabled,
        onSaveToHistoryChange = history::setEnabled,
        onOpen = {
            if (haveChanges) projectToOpen = it
            else {
                showSheet = false
                onOpen(it)
            }
        },
        onSave = {
            projectToSave = it.uri
            saver.make(history.createCopyFilename(it.name))
        },
        onDelete = history::delete,
        onClear = history::clear
    )

    val pendingProject = projectToOpen
    ExitWithoutSavingDialog(
        visible = pendingProject != null,
        onDismiss = { projectToOpen = null },
        onExit = {
            projectToOpen = null
            showSheet = false
            pendingProject?.let(onOpen)
        }
    )
}

@Composable
private fun ProjectHistorySheet(
    visible: Boolean,
    onDismiss: (Boolean) -> Unit,
    projects: List<SavedProject>,
    saveToHistory: Boolean,
    onSaveToHistoryChange: (Boolean) -> Unit,
    onOpen: (Uri) -> Unit,
    onSave: (SavedProject) -> Unit,
    onDelete: (String) -> Unit,
    onClear: () -> Unit
) {
    var projectToDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        title = {
            TitleItem(
                text = stringResource(R.string.project_history),
                icon = Icons.Rounded.History
            )
        },
        confirmButton = {
            if (projects.isNotEmpty()) {
                EnhancedIconButton(
                    onClick = { showClearDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null
                    )
                }
            }
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { onDismiss(false) }
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        PreferenceRowSwitch(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            title = stringResource(R.string.save_project_history),
            checked = saveToHistory,
            onClick = onSaveToHistoryChange,
            shape = ShapeDefaults.large,
            startIcon = Icons.Outlined.HistoryToggleOff
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(152.dp),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSizeNoClip(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = if (projects.isNotEmpty()) 12.dp else 0.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            flingBehavior = enhancedFlingBehavior()
        ) {
            items(
                items = projects,
                key = { it.uri }
            ) { project ->
                Column(
                    modifier = Modifier
                        .animateItem()
                        .container(shape = ShapeDefaults.default, resultPadding = 0.dp)
                        .hapticsClickable { onOpen(project.uri.toUri()) }
                ) {
                    Box(Modifier.aspectRatio(1f)) {
                        Picture(
                            model = project.uri,
                            modifier = Modifier.matchParentSize(),
                            error = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FolderZip,
                                        contentDescription = null
                                    )
                                }
                            }
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            EnhancedIconButton(
                                onClick = { onSave(project) },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(32.dp),
                                forceMinimumInteractiveComponentSize = false,
                                shape = ShapeDefaults.smallStart
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            EnhancedIconButton(
                                onClick = { projectToDelete = project.uri },
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.size(32.dp),
                                forceMinimumInteractiveComponentSize = false,
                                shape = ShapeDefaults.smallEnd
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val date = remember(project.date) {
                            timestamp("dd.MM.yy HH:mm", project.date)
                        }
                        Text(
                            text = "$date · ${rememberHumanFileSize(project.size)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val dismiss = {
            projectToDelete = null
            showClearDialog = false
        }
        EnhancedAlertDialog(
            visible = projectToDelete != null || showClearDialog,
            onDismissRequest = dismiss,
            confirmButton = {
                EnhancedButton(onClick = dismiss) {
                    Text(stringResource(R.string.cancel))
                }
            },
            dismissButton = {
                EnhancedButton(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    onClick = {
                        if (showClearDialog) onClear()
                        else projectToDelete?.let(onDelete)
                        dismiss()
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            title = { Text(stringResource(R.string.delete)) },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null
                )
            },
            text = {
                val preview = remember { projectToDelete }
                if (preview == null) {
                    Text(stringResource(R.string.clear_project_history))
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Picture(
                            model = preview,
                            modifier = Modifier.size(80.dp),
                            shape = ShapeDefaults.extraSmall
                        )
                        Text(stringResource(R.string.delete_history_project))
                    }
                }
            }
        )
    }
}