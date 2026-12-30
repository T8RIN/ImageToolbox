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

package com.t8rin.imagetoolbox.feature.theme_editor.presentation.root

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.animation.toolboxPredictiveBackAnimation
import com.t8rin.imagetoolbox.feature.settings.presentation.components.rememberAppBackgroundPhotoPreviews
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.editor.ThemeEditorContent
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.root.components.ThemeLibraryContent
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.root.screenLogic.RootThemeEditorComponent

@Composable
fun RootThemeEditorContent(
    component: RootThemeEditorComponent
) {
    val stack by component.childStack.subscribeAsState()
    val editor = (stack.active.instance as? RootThemeEditorComponent.Child.Editor)?.component
    val editorUsesPhotos by remember(editor) {
        derivedStateOf { editor?.settings?.appBackground?.usesPhotos == true }
    }
    val photoPreviews = rememberAppBackgroundPhotoPreviews(
        enabled = editorUsesPhotos || LocalSettingsState.current.appBackground.usesPhotos
    )

    Children(
        stack = stack,
        modifier = Modifier.fillMaxSize(),
        animation = remember(component) {
            toolboxPredictiveBackAnimation(
                backHandler = component.backHandler,
                drawChildBackdrop = { it !is RootThemeEditorComponent.Child.Editor },
                onBack = component::closeEditor
            )
        }
    ) { child ->
        when (val page = child.instance) {
            RootThemeEditorComponent.Child.Library -> ThemeLibraryContent(component)
            is RootThemeEditorComponent.Child.Editor -> ThemeEditorContent(
                page.component,
                photoPreviews
            )
        }
    }
}

private val AppBackground.usesPhotos: Boolean
    get() = isEnabled && mode == AppBackground.Mode.Photo
