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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.EditAlt
import com.t8rin.imagetoolbox.core.resources.icons.NoteAdd
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Search
import com.t8rin.imagetoolbox.core.resources.icons.SearchOff
import com.t8rin.imagetoolbox.core.resources.icons.UploadFile
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.controls.rememberReorderScroll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.longPress
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.SearchBar
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemDefaults
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppTheme
import com.t8rin.imagetoolbox.feature.settings.presentation.components.rememberAppThemeListState
import com.t8rin.imagetoolbox.feature.settings.presentation.components.rememberAppThemeOrder
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.root.screenLogic.RootThemeEditorComponent
import sh.calvin.reorderable.ReorderableItem

@Composable
internal fun ThemeLibraryContent(component: RootThemeEditorComponent) {
    val themes by component.themes.collectAsStateWithLifecycle()
    val isPortrait by isPortraitOrientationAsState()
    val haptics = LocalHapticFeedback.current
    var searching by rememberSaveable { mutableStateOf(false) }
    val listState = rememberAppThemeListState(
        themes = themes.themes,
        selectedId = themes.selectedId.takeUnless { searching }
    )
    var query by rememberSaveable { mutableStateOf("") }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var exportingThemeId by rememberSaveable { mutableStateOf<String?>(null) }
    var themeToDelete by remember { mutableStateOf<AppTheme?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val filteredThemes = remember(query, themes.themes) {
        val searchTerm = query.trim()
        themes.themes.filter { it.name.contains(searchTerm, ignoreCase = true) }
    }

    val reorderScroll = rememberReorderScroll(listState)
    val [order, reorderableState] = rememberAppThemeOrder(listState, filteredThemes, reorderScroll)
    val orderedThemes by order
    var dragStartOrder by remember { mutableStateOf(orderedThemes) }

    val updateQuery: (String) -> Unit = {
        if (it != query) {
            query = it
            listState.requestScrollToItem(0)
        }
    }
    val onBack: () -> Unit = {
        if (searching) {
            searching = false
            query = ""
        } else {
            component.onGoBack()
        }
    }
    val importPicker = rememberFilePicker(onSuccess = component::importTheme)
    val exportPicker = rememberFileCreator(
        mimeType = MimeType.Single("application/octet-stream"),
        onFailure = { exportingThemeId = null },
        onSuccess = { uri ->
            val id = exportingThemeId
            exportingThemeId = null
            if (id != null) component.exportTheme(id, uri)
        }
    )
    AdaptiveLayoutScreen(
        onGoBack = onBack,
        shouldDisableBackHandler = !searching,
        title = {
            AnimatedContent(targetState = searching) { search ->
                if (search) SearchBar(searchString = query, onValueChange = updateQuery)
                else Text(stringResource(R.string.app_themes), modifier = Modifier.marquee())
            }
        },
        topAppBarPersistentActions = {
            if (searching || themes.themes.isNotEmpty()) {
                EnhancedIconButton(
                    onClick = {
                        when {
                            !searching -> searching = true
                            query.isNotEmpty() -> updateQuery("")
                            else -> onBack()
                        }
                    }
                ) {
                    AnimatedContent(targetState = searching) { search ->
                        Icon(if (search) Icons.Rounded.Close else Icons.Outlined.Search, null)
                    }
                }
            }
        },
        actions = {},
        imagePreview = {},
        placeImagePreview = false,
        showImagePreviewAsStickyHeader = false,
        placeControlsSeparately = true,
        canShowScreenData = true,
        listState = listState,
        buttons = { actions ->
            BottomButtonsBlock(
                isNoData = false,
                onSecondaryButtonClick = importPicker::pickFile,
                secondaryButtonIcon = Icons.Outlined.UploadFile,
                onPrimaryButtonClick = { showCreateDialog = true },
                primaryButtonIcon = Icons.Rounded.EditAlt,
                primaryButtonText = if (isPortrait) stringResource(R.string.app_theme_add) else "",
                actions = actions,
                centerPortraitButtons = true
            )
        },
        controls = { state ->
            AnimatedContent(
                targetState = when {
                    themes.themes.isEmpty() -> ThemeLibraryState.Empty
                    searching && query.isNotBlank() && filteredThemes.isEmpty() -> ThemeLibraryState.NoSearchResults
                    else -> ThemeLibraryState.List
                },
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    ),
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { libraryState ->
                when (libraryState) {
                    ThemeLibraryState.Empty -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = if (isPortrait) 100.dp else 0.dp)
                                .enhancedVerticalScroll(rememberScrollState())
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_app_themes),
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(128.dp)
                            )
                        }
                    }

                    ThemeLibraryState.NoSearchResults -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = if (isPortrait) 100.dp else 0.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = stringResource(R.string.nothing_found_by_search),
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                            )
                            Icon(
                                imageVector = Icons.Outlined.SearchOff,
                                contentDescription = null,
                                modifier = Modifier
                                    .weight(2f)
                                    .sizeIn(maxWidth = 140.dp, maxHeight = 140.dp)
                                    .fillMaxSize()
                            )
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    ThemeLibraryState.List -> {
                        LazyColumn(
                            state = state,
                            userScrollEnabled = !reorderableState.isAnyItemDragging,
                            modifier = Modifier.fillMaxSize(),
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
                                orderedThemes,
                                key = { _, theme -> theme.id }
                            ) { index, theme ->
                                ReorderableItem(reorderableState, key = theme.id) { isDragging ->
                                    ThemeLibraryItem(
                                        theme = theme,
                                        selected = theme.id == themes.selectedId,
                                        shape = if (isDragging) ShapeDefaults.default
                                        else ShapeDefaults.byIndex(index, orderedThemes.size),
                                        modifier = Modifier
                                            .draggableHandle(
                                                enabled = orderedThemes.size > 1,
                                                dragGestureDetector = reorderScroll.detector(theme.id),
                                                onDragStarted = {
                                                    dragStartOrder = orderedThemes
                                                    haptics.longPress()
                                                },
                                                onDragStopped = {
                                                    val released = reorderScroll.finish(theme.id)
                                                    if (!released) {
                                                        order.value = dragStartOrder
                                                    } else if (orderedThemes != dragStartOrder) {
                                                        component.reorderThemes(
                                                            orderedThemes.map(
                                                                AppTheme::id
                                                            )
                                                        )
                                                    }
                                                }
                                            )
                                            .scale(
                                                animateFloatAsState(if (isDragging) 1.05f else 1f).value
                                            ),
                                        onSelect = { component.applyTheme(theme.id) },
                                        onEdit = { component.openEditor(theme.id) },
                                        onExport = {
                                            if (exportingThemeId == null) {
                                                exportingThemeId = theme.id
                                                exportPicker.make(theme.fileName)
                                            }
                                        },
                                        onShare = { component.shareTheme(theme.id) },
                                        onDelete = {
                                            themeToDelete = theme
                                            showDeleteDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    )

    EnhancedAlertDialog(
        visible = showCreateDialog,
        onDismissRequest = { showCreateDialog = false },
        icon = {
            Icon(
                imageVector = Icons.Rounded.EditAlt,
                contentDescription = null
            )
        },
        title = {
            Text(stringResource(R.string.app_theme_add))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PreferenceItem(
                    modifier = Modifier.fillMaxWidth(),
                    title = stringResource(R.string.app_theme_start_from_current),
                    titleFontStyle = PreferenceItemDefaults.TitleFontStyleCentered,
                    startIcon = Icons.Rounded.Palette,
                    shape = ShapeDefaults.top,
                    onClick = {
                        showCreateDialog = false
                        component.openEditor()
                    }
                )
                PreferenceItem(
                    modifier = Modifier.fillMaxWidth(),
                    title = stringResource(R.string.app_theme_start_from_scratch),
                    titleFontStyle = PreferenceItemDefaults.TitleFontStyleCentered,
                    startIcon = Icons.Rounded.NoteAdd,
                    shape = ShapeDefaults.bottom,
                    onClick = {
                        showCreateDialog = false
                        component.openEditor(startFromDefault = true)
                    }
                )
            }
        },
        confirmButton = {
            EnhancedButton(
                onClick = { showCreateDialog = false }
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    DeleteAppThemeDialog(
        visible = showDeleteDialog,
        theme = themeToDelete,
        onDismiss = { showDeleteDialog = false },
        onConfirm = {
            showDeleteDialog = false
            themeToDelete?.let { component.deleteTheme(it.id) }
        }
    )
}

private enum class ThemeLibraryState {
    List, Empty, NoSearchResults
}