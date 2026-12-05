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

@file:Suppress("KotlinConstantConditions")

package com.t8rin.imagetoolbox.feature.settings.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.t8rin.dynamic.theme.rememberSystemUiController
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiState
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeSurface
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundBehind
import com.t8rin.imagetoolbox.core.ui.theme.outlineVariant
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.feature.settings.presentation.components.ThemeEditorControls
import com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic.ThemeEditorComponent

@Composable
internal fun ThemeEditorContent(
    component: ThemeEditorComponent,
    photoPreviews: List<State<Painter?>>
) {
    val draft = component.settings
    if (draft == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .appBackgroundBehind(),
            contentAlignment = Alignment.Center
        ) {
            EnhancedLoadingIndicator()
        }
        return
    }

    val applied = LocalSettingsState.current
    val invertBars = applied.isInvertThemeColors && !applied.usesAutomaticColors
    val darkIcons by rememberUpdatedState(if (invertBars) applied.isNightMode else !applied.isNightMode)
    val systemUiController = rememberSystemUiController()

    DisposableEffect(systemUiController) {
        onDispose {
            systemUiController.setSystemBarsColor(
                color = Color.Transparent,
                darkIcons = darkIcons,
                isNavigationBarContrastEnforced = false
            )
        }
    }

    CompositionLocalProvider(
        LocalSettingsState provides draft.toUiState()
    ) {
        ImageToolboxThemeSurface {
            ThemeEditorContentImpl(
                component = component,
                draft = draft,
                photoPreviews = photoPreviews
            )
        }
    }
}

@Composable
private fun ThemeEditorContentImpl(
    component: ThemeEditorComponent,
    draft: SettingsState,
    photoPreviews: List<State<Painter?>>
) {
    val theme = component.theme
    val isPortrait by isPortraitOrientationAsState()
    var editingName by rememberSaveable { mutableStateOf(false) }
    var editedName by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    var showNameDialog by rememberSaveable { mutableStateOf(false) }
    var dialogName by rememberSaveable { mutableStateOf("") }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val closeNameEditor = {
        focusManager.clearFocus()
        editingName = false
    }
    val confirmExit =
        component.hasUnsavedChanges && LocalSettingsState.current.enableToolExitConfirmation

    AdaptiveLayoutScreen(
        title = {
            if (editingName && theme != null) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
                BasicTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    textStyle = LocalTextStyle.current.copy(color = LocalContentColor.current),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val name = editedName.text.trim()
                            if (name.isNotEmpty()) {
                                closeNameEditor()
                                if (name != theme.name) component.rename(name)
                            }
                        }
                    )
                )
            } else {
                Text(
                    text = theme?.name ?: stringResource(R.string.app_theme_add),
                    modifier = if (theme == null) Modifier else Modifier.clickable(
                        enabled = !component.isBusy
                    ) {
                        editedName = TextFieldValue(
                            theme.name,
                            selection = TextRange(theme.name.length)
                        )
                        editingName = true
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        onGoBack = {
            if (!component.isBusy) {
                when {
                    editingName -> closeNameEditor()
                    confirmExit -> showExitDialog = true
                    else -> component.onGoBack()
                }
            }
        },
        shouldDisableBackHandler = !editingName && !confirmExit && !component.isBusy,
        actions = {
            UndoRedoButtons(
                canUndo = component.canUndo && !component.isBusy,
                canRedo = component.canRedo && !component.isBusy,
                onUndo = component::undo,
                onRedo = component::redo,
                modifier = Modifier.padding(2.dp)
            )
        },
        topAppBarPersistentActions = {
            TopAppBarEmoji(allowMultiple = false)
        },
        imagePreview = {},
        placeImagePreview = false,
        showImagePreviewAsStickyHeader = false,
        placeControlsSeparately = true,
        canShowScreenData = true,
        autoClearFocus = editingName,
        controls = {
            ThemeEditorControls(
                component = component,
                settings = draft,
                photoPreviews = photoPreviews,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = 12.dp,
                    end = 12.dp,
                    bottom = if (isPortrait) 100.dp else 12.dp
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                    )
            )
        },
        buttons = { actions ->
            BottomButtonsBlock(
                isNoData = false,
                onSecondaryButtonClick = {},
                isSecondaryButtonVisible = false,
                onPrimaryButtonClick = {
                    if (theme != null) {
                        component.save(theme.name)
                    } else {
                        dialogName = ""
                        showNameDialog = true
                    }
                },
                primaryButtonIcon = Icons.Rounded.Save,
                isPrimaryButtonEnabled = component.hasChanges && !editingName &&
                        !component.isBusy && !component.isImportingPhoto,
                actions = { if (isPortrait) actions() },
                drawBothStrokes = true
            )
        }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog,
        text = stringResource(R.string.app_theme_unsaved_changes)
    )

    ThemeNameDialog(
        visible = showNameDialog,
        name = dialogName,
        onNameChange = { dialogName = it },
        onDismiss = { showNameDialog = false },
        onConfirm = { name ->
            showNameDialog = false
            component.save(name)
        }
    )
}

@Composable
private fun ThemeNameDialog(
    visible: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val canConfirm = name.isNotBlank()
    val submit: () -> Unit = { if (canConfirm) onConfirm(name.trim()) }
    val colors = MaterialTheme.colorScheme

    EnhancedAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Palette, null) },
        title = { Text(stringResource(R.string.app_theme_save)) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    shape = ShapeDefaults.default,
                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.name),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                )
            }
        },
        confirmButton = {
            EnhancedButton(
                enabled = canConfirm,
                onClick = submit,
                containerColor = colors.secondaryContainer.copy(
                    alpha = if (LocalSettingsState.current.isNightMode) 0.5f else 1f
                ),
                contentColor = colors.onSecondaryContainer,
                borderColor = colors.outlineVariant(onTopOf = colors.secondaryContainer)
            ) {
                Text(stringResource(R.string.save))
            }
        }
    )
}
