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

package com.t8rin.imagetoolbox.feature.assistant.presentation

import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.games.presentation.components.utils.ArcadeGameRegistry
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.DeleteSweep
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ResetDialog
import com.t8rin.imagetoolbox.core.ui.widget.text.DisableSoftInputAdjustment
import com.t8rin.imagetoolbox.core.ui.widget.text.isKeyboardVisibleAsState
import com.t8rin.imagetoolbox.feature.assistant.presentation.components.AssistantComposer
import com.t8rin.imagetoolbox.feature.assistant.presentation.components.AssistantConversation
import com.t8rin.imagetoolbox.feature.assistant.presentation.components.AssistantGalleryPreview
import com.t8rin.imagetoolbox.feature.assistant.presentation.components.AssistantGameLayout
import com.t8rin.imagetoolbox.feature.assistant.presentation.components.AssistantModelSheet
import com.t8rin.imagetoolbox.feature.assistant.presentation.components.AssistantTopBar
import com.t8rin.imagetoolbox.feature.assistant.presentation.screenLogic.AssistantComponent
import com.t8rin.neural_tools.assistant.AssistantModels

@Composable
fun AssistantContent(
    component: AssistantComponent
) {
    val input = rememberTextFieldState()
    var showModels by rememberSaveable { mutableStateOf(false) }
    var showClearConversation by rememberSaveable { mutableStateOf(false) }
    var followLatest by rememberSaveable { mutableStateOf(true) }
    val busy = component.isGenerating

    val settings = LocalSettingsState.current
    var showGame by rememberSaveable(settings.showLoadingGameButton, component.messages.isEmpty()) {
        mutableStateOf(false)
    }
    var gameName by rememberSaveable {
        mutableStateOf(
            ArcadeGameRegistry.pickGame(
                selection = settings.loadingGame,
                favorites = settings.favoriteArcadeGames
            )?.name
        )
    }
    val gameVisible = showGame && settings.showLoadingGameButton

    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val keyboardVisible by isKeyboardVisibleAsState()
    val modelReady = AssistantModels.isSupported() && component.installations.any {
        it.variant == component.selectedModel && it.installed
    }
    val showSetup = component.enabled && component.messages.isEmpty() &&
            !settings.isAiAssistantSetupComplete &&
            component.installations.none { it.installed }
    val hideTopBar = !showSetup && isLandscape && keyboardVisible

    DisableSoftInputAdjustment()

    val picker = rememberImagePicker(
        picker = if (component.selectedModel.supportsVision) Picker.Single else Picker.Multiple
    ) { uris ->
        if (uris.isNotEmpty()) {
            component.updateSelectedUris(component.selectedUris + uris.map { it.toString() })
        }
    }

    fun toggleGame() {
        if (!showGame) {
            focus.clearFocus()
            keyboard?.hide()
            gameName = ArcadeGameRegistry.pickGame(
                selection = settings.loadingGame,
                favorites = settings.favoriteArcadeGames,
                previous = gameName
            )?.name
        }
        showGame = !showGame
    }

    fun send() {
        if (!component.enabled || busy || component.isLoading) return
        if (input.text.isBlank() && component.selectedUris.isEmpty()) return

        if (!modelReady) {
            showModels = true
        } else if (component.send(input.text.toString())) {
            followLatest = true
            input.clearText()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (hideTopBar) {
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                } else Modifier
            ),
        contentWindowInsets = WindowInsets.safeDrawing.only(
            if (showSetup) WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
            else WindowInsetsSides.Horizontal
        ),
        topBar = {
            if (!hideTopBar) {
                AssistantTopBar(
                    component = component,
                    onClearConversation = { showClearConversation = true }
                )
            }
        },
        bottomBar = {
            if (!showSetup) {
                AssistantComposer(
                    component = component,
                    input = input,
                    onSend = ::send,
                    onPickImages = picker::pickImage,
                    onShowModels = { showModels = true },
                    showGameButton = settings.showLoadingGameButton && (busy || gameVisible),
                    showGame = gameVisible,
                    onToggleGame = ::toggleGame,
                    compact = isLandscape
                )
            }
        }
    ) { padding ->
        AssistantGameLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            game = gameName?.let(ArcadeGameRegistry::find),
            gameVisible = gameVisible,
            isPaused = showModels || showClearConversation || component.galleryPreviewUri != null,
            isLandscape = isLandscape,
            keyboardVisible = keyboardVisible
        ) { modifier ->
            AssistantConversation(
                component = component,
                modifier = modifier,
                modelReady = modelReady,
                showSetup = showSetup,
                onShowModels = { showModels = true },
                followLatest = followLatest,
                onFollowLatestChange = { followLatest = it }
            )
        }
    }

    AssistantGalleryPreview(component)

    AssistantModelSheet(
        component = component,
        visible = showModels,
        onDismiss = { showModels = it }
    )

    ResetDialog(
        visible = showClearConversation,
        onDismiss = { showClearConversation = false },
        onReset = {
            component.newConversation()
            followLatest = true
        },
        dismissText = stringResource(R.string.clear),
        title = stringResource(R.string.assistant_clear_conversation),
        text = stringResource(R.string.assistant_clear_conversation_question),
        icon = Icons.Outlined.DeleteSweep,
        dismissButtonColor = MaterialTheme.colorScheme.errorContainer
    )
}