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

package com.t8rin.imagetoolbox.core.ui.widget.preferences

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.FileImport
import com.t8rin.imagetoolbox.core.resources.icons.Link
import com.t8rin.imagetoolbox.core.ui.utils.DownloadableModelHolder
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.FileType
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedCancellableCircularProgressIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedCircularProgressIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.RevealDirection
import com.t8rin.imagetoolbox.core.ui.widget.other.RevealValue
import com.t8rin.imagetoolbox.core.ui.widget.other.SwipeToReveal
import com.t8rin.imagetoolbox.core.ui.widget.other.rememberRevealState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun DownloadablePreferenceRowSwitch(
    model: DownloadableModelHolder,
    title: String,
    subtitle: String,
    checked: Boolean,
    onClick: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = ShapeDefaults.default,
    containerColor: Color = Color.Unspecified,
    startIcon: ImageVector? = null
) {
    val bytes by model.remainingBytes.collectAsState()
    val installed = bytes == 0L
    val partiallyInstalled = !installed && bytes < model.totalSize
    val onCheckedChange by rememberUpdatedState(onClick)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val revealState = rememberRevealState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    val filePicker = rememberFilePicker(
        type = if (model.fileCount == 1) FileType.Single else FileType.Multiple
    ) { uris ->
        model.importModels(uris) { onCheckedChange(true) }
    }

    EnhancedAlertDialog(
        visible = showDeleteDialog,
        onDismissRequest = { showDeleteDialog = false },
        icon = {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = null
            )
        },
        title = { Text(stringResource(R.string.delete)) },
        text = { Text(stringResource(R.string.delete_model_sub, model.name)) },
        confirmButton = {
            EnhancedButton(
                onClick = {
                    showDeleteDialog = false
                    model.delete { onCheckedChange(false) }
                }
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { showDeleteDialog = false }
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
    SwipeToReveal(
        state = revealState,
        enableSwipe = !model.isBusy,
        modifier = modifier,
        directions = setOf(RevealDirection.StartToEnd, RevealDirection.EndToStart),
        maxRevealDp = if (partiallyInstalled) 120.dp else 75.dp,
        revealedContentStart = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .container(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(0.5f),
                        shape = shape,
                        autoShadowElevation = 0.dp,
                        resultPadding = 0.dp
                    )
                    .hapticsClickable {
                        scope.launch { revealState.animateTo(RevealValue.Default) }
                        uriHandler.openUri(model.pointerLink)
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier
                        .padding(16.dp)
                        .padding(start = 8.dp)
                        .align(Alignment.CenterStart)
                )
            }
        },
        revealedContentEnd = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .container(
                        color = if (installed) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                        shape = shape,
                        autoShadowElevation = 0.dp,
                        resultPadding = 0.dp
                    )
                    .hapticsClickable {
                        scope.launch { revealState.animateTo(RevealValue.Default) }
                        if (installed) showDeleteDialog = true else filePicker.pickFile()
                    }
            ) {
                Icon(
                    imageVector = if (installed) Icons.Outlined.Delete else Icons.Outlined.FileImport,
                    contentDescription = null,
                    tint = if (installed) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(16.dp)
                        .padding(end = 8.dp)
                        .align(Alignment.CenterEnd)
                )
                if (partiallyInstalled) {
                    EnhancedIconButton(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 64.dp),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        onClick = {
                            scope.launch { revealState.animateTo(RevealValue.Default) }
                            showDeleteDialog = true
                        }
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null)
                    }
                }
            }
        },
        swipeableContent = {
            PreferenceRowSwitch(
                title = title,
                subtitle = if (installed) subtitle else stringResource(
                    R.string.model_download_required_sub,
                    subtitle,
                    (bytes / 1_000_000.0).roundToInt().coerceAtLeast(1)
                ),
                checked = checked && installed,
                onClick = { enabled ->
                    if (enabled && !installed) model.download { onCheckedChange(true) }
                    else onClick(enabled)
                },
                contentInsteadOfSwitch = if (model.isBusy) {
                    {
                        if (model.progress == null) {
                            EnhancedCircularProgressIndicator(modifier = Modifier.size(24.dp))
                        } else {
                            EnhancedCancellableCircularProgressIndicator(
                                progress = { model.progress ?: 0f },
                                modifier = Modifier.size(24.dp),
                                trackColor = MaterialTheme.colorScheme.primary.copy(0.2f),
                                strokeWidth = 3.dp,
                                onCancel = model::cancelDownload
                            )
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                startIcon = startIcon,
                shape = shape,
                containerColor = containerColor
            )
        }
    )
}