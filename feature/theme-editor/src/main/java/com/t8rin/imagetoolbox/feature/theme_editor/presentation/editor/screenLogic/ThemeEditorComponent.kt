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

package com.t8rin.imagetoolbox.feature.theme_editor.presentation.editor.screenLogic

import android.net.Uri
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arkivanov.decompose.ComponentContext
import com.t8rin.dynamic.theme.ColorTuple
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPhotoImporter
import com.t8rin.imagetoolbox.feature.settings.domain.AppThemeRepository
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppAppearance
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppTheme
import com.t8rin.imagetoolbox.feature.settings.presentation.model.asString
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive

internal class ThemeEditorComponent @AssistedInject constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted themeId: String?,
    @Assisted startFromDefault: Boolean,
    @Assisted initialTheme: AppTheme?,
    @Assisted val onGoBack: () -> Unit,
    private val appThemes: AppThemeRepository,
    private val photoImporter: AppBackgroundPhotoImporter,
    settingsProvider: SettingsProvider,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext) {
    private val _theme = mutableStateOf(initialTheme)
    val theme by _theme

    private val _editorVersion = mutableIntStateOf(0)
    val editorVersion by _editorVersion

    private val _isBusy = mutableStateOf(false)
    val isBusy by _isBusy

    private var base by mutableStateOf(settingsProvider.settingsState.value)
    private val initialAppearance =
        AppAppearance.from(if (startFromDefault) SettingsState.Default else base)
    private var draft by mutableStateOf(
        if (themeId == null) initialAppearance else theme?.appearance
    )
    private var photoImportJob by mutableStateOf<Job?>(null)
    private val undoHistory = mutableStateListOf<AppAppearance>()
    private val redoHistory = mutableStateListOf<AppAppearance>()

    val settings by derivedStateOf { draft?.applyTo(base) }
    val isImportingPhoto get() = photoImportJob != null
    val hasChanges get() = draft != theme?.appearance
    val hasUnsavedChanges get() = draft != (theme?.appearance ?: initialAppearance)
    val canUndo get() = undoHistory.isNotEmpty()
    val canRedo get() = redoHistory.isNotEmpty()

    init {
        if (themeId != null && initialTheme == null) {
            componentScope.launch {
                val restored = runSuspendCatching {
                    appThemes.getTheme(themeId)
                }.onFailure(AppToastHost::showFailureToast).getOrNull()
                if (restored == null) {
                    onGoBack()
                } else {
                    _theme.update { restored }
                    draft = restored.appearance
                }
            }
        }
    }

    fun update(transform: AppAppearance.() -> AppAppearance) {
        val current = draft ?: return
        val updated = current.transform()
        if (updated == current) return
        if (undoHistory.size == HistoryLimit) undoHistory.removeAt(0)
        undoHistory.add(current)
        redoHistory.clear()
        draft = updated
    }

    fun undo() = restoreHistory(undoHistory, redoHistory)

    fun redo() = restoreHistory(redoHistory, undoHistory)

    private fun restoreHistory(from: MutableList<AppAppearance>, to: MutableList<AppAppearance>) {
        val current = draft ?: return
        val previous = from.removeLastOrNull() ?: return
        cancelPhotoImport()
        to.add(current)
        draft = previous
        _editorVersion.update { it + 1 }
    }

    private fun cancelPhotoImport() {
        photoImportJob?.cancel()
        photoImportJob = null
    }

    fun toggleDynamicColors() = update {
        if (isDynamicColors) copy(isDynamicColors = false)
        else copy(
            isDynamicColors = true,
            appBackground = appBackground.copy(useBackgroundColors = false)
        )
    }

    fun setShape(shape: ShapeType) = update {
        copy(
            shapeType = ShapeType.entries.indexOfFirst { it::class == shape::class },
            cornerStrength = shape.strength
        )
    }

    fun setEmoji(index: Int) = update {
        copy(selectedEmoji = index, useRandomEmojis = false)
    }

    fun setBackground(transform: (AppBackground) -> AppBackground) {
        cancelPhotoImport()
        updateBackground(transform)
    }

    private fun updateBackground(transform: (AppBackground) -> AppBackground) = update {
        val background = transform(appBackground)
        copy(
            appBackground = background,
            isDynamicColors = isDynamicColors && !background.hasBackgroundColors
        )
    }

    fun pickPhoto(uri: Uri) {
        cancelPhotoImport()
        val job = componentScope.launch(start = CoroutineStart.LAZY) {
            try {
                val photo = runSuspendCatching { photoImporter.importPhoto(uri.toString()) }
                    .onFailure(AppToastHost::showFailureToast)
                    .getOrNull() ?: return@launch
                ensureActive()
                updateBackground {
                    it.copy(
                        isEnabled = true,
                        mode = AppBackground.Mode.Photo,
                        photo = AppBackground.Photo.Custom,
                        customPhoto = photo
                    )
                }
            } finally {
                if (photoImportJob == coroutineContext[Job]) photoImportJob = null
            }
        }
        photoImportJob = job
        job.start()
    }

    fun setColorTuple(tuple: ColorTuple) = update { copy(appColorTuple = tuple.asString()) }

    fun setColorTuples(tuples: List<ColorTuple>) {
        base = base.copy(colorTupleList = tuples.asString())
    }

    fun save(name: String) = runAction {
        val appearance = draft ?: return@runAction
        appThemes.save(theme?.id, name, appearance)
        onGoBack()
    }

    fun rename(name: String) = runAction {
        val saved = theme ?: return@runAction
        _theme.update { appThemes.save(saved.id, name, saved.appearance) }
    }

    private fun runAction(action: suspend () -> Unit) = componentScope.launch {
        if (isBusy) return@launch
        _isBusy.update { true }
        try {
            runSuspendCatching { action() }.onFailure(AppToastHost::showFailureToast)
        } finally {
            _isBusy.update { false }
        }
    }

    private companion object {
        const val HistoryLimit = 50
    }

    @AssistedFactory
    interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            themeId: String?,
            startFromDefault: Boolean,
            initialTheme: AppTheme?,
            onGoBack: () -> Unit
        ): ThemeEditorComponent
    }
}
