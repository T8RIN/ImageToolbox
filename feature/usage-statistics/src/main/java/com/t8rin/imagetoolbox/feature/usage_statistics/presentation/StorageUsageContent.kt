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

package com.t8rin.imagetoolbox.feature.usage_statistics.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.saving.StorageItem
import com.t8rin.imagetoolbox.core.domain.saving.StorageItem.Group
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Book2
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.DataObject
import com.t8rin.imagetoolbox.core.resources.icons.Database
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.FamilyStar
import com.t8rin.imagetoolbox.core.resources.icons.File
import com.t8rin.imagetoolbox.core.resources.icons.FontDownload
import com.t8rin.imagetoolbox.core.resources.icons.History
import com.t8rin.imagetoolbox.core.resources.icons.KeyboardArrowDown
import com.t8rin.imagetoolbox.core.resources.icons.Memory
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.resources.icons.ServiceToolbox
import com.t8rin.imagetoolbox.core.resources.icons.Storage
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberHumanFileSize
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBadge
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.components.UsageStatisticSummaryItem
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.screenLogic.StorageUsageComponent

@Composable
fun StorageUsageContent(
    component: StorageUsageComponent
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var expanded by rememberSaveable { mutableStateOf(listOf(Group.Models)) }
    var itemToDelete by remember { mutableStateOf<StorageItem?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            EnhancedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.storage_usage),
                        modifier = Modifier.marquee()
                    )
                },
                navigationIcon = {
                    EnhancedIconButton(onClick = component.onGoBack) {
                        Icon(Icons.Rounded.ArrowBack, null)
                    }
                },
                type = EnhancedTopAppBarType.Large,
                scrollBehavior = scrollBehavior,
                actions = {
                    TopAppBarEmoji()
                }
            )
        }
    ) { contentPadding ->
        AnimatedContent(
            targetState = component.usage,
            modifier = Modifier.fillMaxSize(),
            contentKey = { it == null }
        ) { usage ->
            if (usage == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EnhancedLoadingIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = contentPadding + PaddingValues(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            UsageStatisticSummaryItem(
                                icon = Icons.Rounded.Database,
                                title = stringResource(R.string.app_name),
                                value = humanFileSize(usage.size.used),
                                modifier = Modifier.weight(1f)
                            )
                            UsageStatisticSummaryItem(
                                icon = Icons.Rounded.Storage,
                                title = stringResource(R.string.storage_free_space),
                                value = humanFileSize(usage.size.free),
                                modifier = Modifier.weight(1f),
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                    }

                    Group.entries.forEach { group ->
                        val items = usage.items[group].orEmpty()
                        val isExpanded = group in expanded
                        item(key = group) {
                            AnimatedVisibility(
                                visible = items.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StorageGroup(
                                    group = group,
                                    items = items,
                                    expanded = isExpanded,
                                    onDelete = { itemToDelete = it },
                                    onClick = {
                                        when {
                                            group == Group.Cache -> itemToDelete =
                                                items.singleOrNull()

                                            isExpanded -> expanded -= group
                                            else -> expanded += group
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    StorageDeleteDialog(
        item = itemToDelete,
        onDismiss = { itemToDelete = null },
        onDelete = component::delete
    )
}

@Composable
private fun StorageGroup(
    group: Group,
    items: List<StorageItem>,
    expanded: Boolean,
    onDelete: (StorageItem) -> Unit,
    onClick: () -> Unit
) {
    val [title, icon] = when (group) {
        Group.Models -> R.string.help_category_ai_models to Icons.Outlined.Neurology
        Group.Recognition -> R.string.recognize_text to Icons.Outlined.TextSearch
        Group.Imported -> R.string.imported_models to Icons.Outlined.File
        Group.Cache -> R.string.cache to Icons.Outlined.Memory
        Group.Other -> R.string.storage_other to Icons.Outlined.DataObject
    }

    val actionPadding = Modifier.padding(
        start = 16.dp,
        end = 8.dp,
        top = 8.dp,
        bottom = 8.dp
    )

    Column {
        PreferenceItemOverload(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            resultModifier = actionPadding,
            shape = ShapeDefaults.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = stringResource(title),
            startIcon = {
                Icon(icon, null)
            },
            endIcon = {
                StorageSizeBadge(items.sumOf { it.size })
                if (group == Group.Cache) {
                    DeleteButton(onClick)
                } else {
                    val rotation by animateFloatAsState(if (expanded) 180f else 0f)
                    EnhancedIconButton(onClick = onClick) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.rotate(rotation)
                        )
                    }
                }
            },
            onClick = onClick
        )

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
        ) {
            Column {
                items.forEachIndexed { index, item ->
                    PreferenceItemOverload(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        resultModifier = when {
                            group != Group.Other -> Modifier.padding(
                                start = 20.dp,
                                end = if (item.delete == null) 16.dp else 8.dp,
                                top = 10.dp,
                                bottom = 10.dp
                            )

                            item.delete != null -> actionPadding
                            else -> Modifier.padding(16.dp)
                        },
                        shape = ShapeDefaults.byIndex(
                            index = index,
                            size = items.size
                        ),
                        title = item.title,
                        subtitle = item.subtitle,
                        startIcon = if (group == Group.Other) {
                            {
                                val itemIcon = when (item.title) {
                                    stringResource(R.string.app_name) -> Icons.Outlined.ServiceToolbox
                                    stringResource(R.string.emoji_kitchen) -> Icons.Outlined.FamilyStar
                                    stringResource(R.string.font_pack) -> Icons.Outlined.FontDownload
                                    stringResource(R.string.app_logs) -> Icons.Outlined.Book2
                                    stringResource(R.string.sd_history) -> Icons.Rounded.History
                                    else -> Icons.Outlined.Database
                                }
                                Icon(itemIcon, null)
                            }
                        } else null,
                        endIcon = {
                            StorageSizeBadge(item.size)
                            if (item.delete != null) {
                                DeleteButton { onDelete(item) }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageSizeBadge(size: Long) {
    EnhancedBadge(
        containerColor = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = rememberHumanFileSize(size),
            modifier = Modifier.padding(
                horizontal = 4.dp,
                vertical = 2.dp
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun DeleteButton(onClick: () -> Unit) {
    EnhancedIconButton(
        onClick = onClick,
        modifier = Modifier.padding(start = 8.dp),
        containerColor = MaterialTheme.colorScheme.errorContainer
    ) {
        Icon(Icons.Outlined.Delete, null)
    }
}

@Composable
private fun StorageDeleteDialog(
    item: StorageItem?,
    onDismiss: () -> Unit,
    onDelete: (StorageItem) -> Unit
) {
    val action = if (item?.group == Group.Cache) R.string.clear else R.string.delete

    EnhancedAlertDialog(
        visible = item != null,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = null
            )
        },
        title = {
            Text(stringResource(action))
        },
        text = {
            if (item != null) {
                Text(
                    stringResource(
                        R.string.storage_delete_item,
                        listOfNotNull(item.title, item.subtitle).joinToString(" · "),
                        humanFileSize(item.size)
                    )
                )
            }
        },
        onDismissRequest = onDismiss,
        dismissButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                onClick = {
                    item?.let(onDelete)
                    onDismiss()
                }
            ) {
                Text(stringResource(action))
            }
        },
        confirmButton = {
            EnhancedButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}