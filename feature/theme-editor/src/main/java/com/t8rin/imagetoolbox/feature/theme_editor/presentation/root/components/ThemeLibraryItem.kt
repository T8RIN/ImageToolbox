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

package com.t8rin.imagetoolbox.feature.theme_editor.presentation.root.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.DownloadFile
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.MoreVert
import com.t8rin.imagetoolbox.core.resources.icons.Share
import com.t8rin.imagetoolbox.core.resources.utils.animation.animateColorAsState
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedDropdownMenu
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppTheme
import com.t8rin.imagetoolbox.feature.settings.presentation.components.AppThemePreview

@Composable
internal fun ThemeLibraryItem(
    theme: AppTheme,
    selected: Boolean,
    shape: Shape,
    modifier: Modifier,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val contentColor by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurface
    )
    var showMenu by rememberSaveable { mutableStateOf(false) }

    PreferenceItemOverload(
        modifier = modifier.fillMaxWidth(),
        onClick = onSelect,
        title = theme.name,
        shape = shape,
        containerColor = selectableContainerColor(
            selected = selected,
            selectedColor = colors.primaryContainer
        ),
        contentColor = contentColor,
        startIcon = {
            AppThemePreview(
                appearance = theme.appearance,
                selected = selected,
                modifier = Modifier.size(width = 64.dp, height = 48.dp)
            )
        },
        drawStartIconContainer = false,
        endIcon = {
            Box {
                EnhancedIconButton(
                    onClick = { showMenu = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = null
                    )
                }
                EnhancedDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    shape = ShapeDefaults.large
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .padding(horizontal = 8.dp)
                    ) {
                        ThemeMenuAction(
                            title = R.string.edit,
                            icon = Icons.Rounded.MiniEdit,
                            shape = ShapeDefaults.top,
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        ThemeMenuAction(
                            title = R.string.export,
                            icon = Icons.Outlined.DownloadFile,
                            shape = ShapeDefaults.center,
                            containerColor = colors.secondary.blend(colors.primary),
                            contentColor = colors.onSecondary.blend(colors.onPrimary),
                            onClick = {
                                showMenu = false
                                onExport()
                            }
                        )
                        ThemeMenuAction(
                            title = R.string.share,
                            icon = Icons.Outlined.Share,
                            shape = ShapeDefaults.center,
                            containerColor = colors.tertiary,
                            contentColor = colors.onTertiary,
                            onClick = {
                                showMenu = false
                                onShare()
                            }
                        )
                        ThemeMenuAction(
                            title = R.string.delete,
                            icon = Icons.Rounded.Delete,
                            shape = ShapeDefaults.bottom,
                            containerColor = colors.error,
                            contentColor = colors.onError,
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun ThemeMenuAction(
    title: Int,
    icon: ImageVector,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    EnhancedButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor
    ) {
        Icon(icon, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(title))
    }
}

@Composable
internal fun DeleteAppThemeDialog(
    visible: Boolean,
    theme: AppTheme?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    EnhancedAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Delete, null) },
        title = { Text(stringResource(R.string.app_theme_delete)) },
        text = {
            theme?.let {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemePreview(
                        appearance = it.appearance,
                        selected = false,
                        modifier = Modifier.size(width = 88.dp, height = 64.dp)
                    )
                    Text(
                        text = stringResource(R.string.app_theme_delete_warn, it.name),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            EnhancedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        dismissButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                onClick = onConfirm
            ) {
                Text(stringResource(R.string.delete))
            }
        }
    )
}
