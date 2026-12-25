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

package com.t8rin.imagetoolbox.feature.ai_tools.presentation.components

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.HistoryToggleOff
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.History
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagePager
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem

@Composable
internal fun GenerationHistorySheet(
    visible: Boolean,
    onDismiss: (Boolean) -> Unit,
    history: List<Uri>,
    saveToHistory: Boolean,
    onSaveToHistoryChange: (Boolean) -> Unit,
    onSave: (Uri) -> Unit,
    onDelete: (Uri) -> Unit,
    onShare: (Uri) -> Unit,
    onNavigate: (Screen) -> Unit
) {
    var selectedUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        enableBackHandler = selectedUri == null,
        title = {
            TitleItem(
                text = stringResource(R.string.sd_history),
                icon = Icons.Rounded.History
            )
        },
        confirmButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { onDismiss(false) }
            ) {
                Text(stringResource(R.string.close))
            }
        }
    ) {
        var imageToDelete by rememberSaveable { mutableStateOf<Uri?>(null) }

        PreferenceRowSwitch(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            title = stringResource(R.string.sd_save_history),
            checked = saveToHistory,
            onClick = onSaveToHistoryChange,
            shape = ShapeDefaults.large,
            startIcon = Icons.Outlined.HistoryToggleOff
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSizeNoClip(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = if (history.isNotEmpty()) 12.dp else 0.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            flingBehavior = enhancedFlingBehavior()
        ) {
            items(
                items = history,
                key = { it }
            ) { uri ->
                Box(
                    modifier = Modifier
                        .animateItem()
                        .aspectRatio(1f)
                        .clip(ShapeDefaults.default)
                        .hapticsClickable { selectedUri = uri }
                ) {
                    Picture(
                        model = uri,
                        modifier = Modifier.matchParentSize()
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        EnhancedIconButton(
                            onClick = { onSave(uri) },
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
                            onClick = { imageToDelete = uri },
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
            }
        }

        ImagePager(
            visible = selectedUri != null,
            selectedUri = selectedUri,
            uris = history,
            onNavigate = {
                selectedUri = null
                onDismiss(false)
                onNavigate(it)
            },
            onUriSelected = { selectedUri = it },
            onShare = onShare,
            onDismiss = { selectedUri = null }
        )

        EnhancedAlertDialog(
            visible = imageToDelete != null,
            onDismissRequest = { imageToDelete = null },
            confirmButton = {
                EnhancedButton(
                    onClick = { imageToDelete = null }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            dismissButton = {
                EnhancedButton(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = {
                        imageToDelete?.let(onDelete)
                        imageToDelete = null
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
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Picture(
                        model = imageToDelete,
                        modifier = Modifier.size(80.dp),
                        shape = ShapeDefaults.extraSmall
                    )
                    Text(stringResource(R.string.sd_delete_history_image))
                }
            }
        )
    }
}