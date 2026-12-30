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

package com.t8rin.imagetoolbox.feature.theme_editor.presentation.root.screenLogic

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.value.Value
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.feature.settings.domain.AppThemeRepository
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.ThemeEditorScreen
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.editor.screenLogic.ThemeEditorComponent
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.root.RootThemeEditorContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer

class RootThemeEditorComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: ThemeEditorScreen,
    @Assisted val onGoBack: () -> Unit,
    private val appThemes: AppThemeRepository,
    private val editorFactory: ThemeEditorComponent.Factory,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {
    internal val themes = appThemes.themes

    private var isBusy = false
    private val navigation = StackNavigation<Destination>()

    internal val childStack: Value<ChildStack<Destination, Child>> = childStack(
        source = navigation,
        initialConfiguration = Destination.Library,
        serializer = Destination.serializer(),
        handleBackButton = true
    ) { destination, context ->
        when (destination) {
            Destination.Library -> Child.Library
            is Destination.Editor -> Child.Editor(
                editorFactory(
                    componentContext = context,
                    themeId = destination.themeId,
                    startFromDefault = destination.startFromDefault,
                    initialTheme = themes.value.themes.firstOrNull { it.id == destination.themeId },
                    onGoBack = ::closeEditor
                )
            )
        }
    }

    init {
        var importHandled = stateKeeper.consume("ThemeEditor.import", Boolean.serializer()) == true
        stateKeeper.register("ThemeEditor.import", Boolean.serializer()) { importHandled }
        val importUri = screen.importUri
        if (importUri != null && !importHandled) {
            importHandled = true
            importTheme(importUri.toUri())
        }
    }

    internal fun openEditor(themeId: String? = null, startFromDefault: Boolean = false) {
        if (!isBusy && childStack.value.active.configuration == Destination.Library) {
            navigation.pushNew(Destination.Editor(themeId, startFromDefault))
        }
    }

    internal fun closeEditor() {
        navigation.pop()
    }

    internal fun importTheme(uri: Uri) = runAction(
        onFailure = { AppToastHost.showFailureToast(R.string.app_theme_import_failed) }
    ) {
        appThemes.importAndApply(uri.toString())
        AppToastHost.showConfetti()
    }

    internal fun applyTheme(id: String) = runAction { appThemes.apply(id) }

    internal fun reorderThemes(ids: List<String>) = componentScope.launch {
        runSuspendCatching { appThemes.reorder(ids) }
            .onFailure(AppToastHost::showFailureToast)
    }

    internal fun deleteTheme(id: String) = runAction { appThemes.delete(id) }

    internal fun exportTheme(id: String, uri: Uri) = runAction {
        parseFileSaveResult(appThemes.export(id, uri.toString()))
    }

    internal fun shareTheme(id: String) = runAction { appThemes.share(id) }

    private fun runAction(
        onFailure: (Throwable) -> Unit = AppToastHost::showFailureToast,
        action: suspend () -> Unit
    ) = componentScope.launch {
        if (isBusy) return@launch
        isBusy = true
        try {
            runSuspendCatching { action() }.onFailure(onFailure)
        } finally {
            isBusy = false
        }
    }

    @Serializable
    internal sealed interface Destination {
        @Serializable
        data object Library : Destination

        @Serializable
        data class Editor(
            val themeId: String?,
            val startFromDefault: Boolean = false
        ) : Destination
    }

    internal sealed interface Child {
        data object Library : Child
        class Editor(val component: ThemeEditorComponent) : Child
    }

    @Composable
    override fun Content() = RootThemeEditorContent(this)
}
