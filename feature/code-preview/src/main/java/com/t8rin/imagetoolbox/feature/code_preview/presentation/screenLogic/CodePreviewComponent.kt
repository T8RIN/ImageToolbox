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

package com.t8rin.imagetoolbox.feature.code_preview.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.AnnotatedString
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.toColor
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.ui.widget.palette_selection.GradientBackgroundPreset
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.code_preview.presentation.CodePreviewContent
import com.t8rin.imagetoolbox.feature.code_preview.presentation.CodePreviewScreen
import com.t8rin.imagetoolbox.feature.code_preview.presentation.components.renderCodePreviewBitmap
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodeLanguage
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodePreviewParams
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodePreviewStyle
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodePreviewStyles
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.CodePreviewTheme
import com.t8rin.imagetoolbox.feature.code_preview.presentation.model.toStyle
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.hossain.highlight.engine.HighlightEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class CodePreviewComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val fileController: FileController,
    private val shareProvider: ImageShareProvider<Bitmap>,
    private val imageCompressor: ImageCompressor<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : BaseHistoryComponent<CodePreviewParams>(dispatchersHolder, componentContext), ScreenComponent {

    override val screen get() = CodePreviewScreen

    private val _params = mutableStateOf(CodePreviewParams.Default)
    val params: CodePreviewParams by _params

    private val _preserveOutputFormat = mutableStateOf(false)
    val preserveOutputFormat by _preserveOutputFormat

    private var savedStyles by fileController.savable(
        scope = componentScope,
        initial = CodePreviewStyles()
    )
    internal val styles: List<Pair<String, CodePreviewStyle>>
        get() = savedStyles.styles.toList()

    private var highlightEngine: HighlightEngine? = null
    private val highlightMutex = Mutex()
    private val _previewBitmap = mutableStateOf<Bitmap?>(null)
    val previewBitmap: Bitmap? by _previewBitmap

    private val _isSaving = mutableStateOf(false)
    val isSaving: Boolean by _isSaving

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }
    private var previewJob: Job? by smartJob()
    private var highlightedSnapshot: HighlightedSnapshot? = null

    init {
        resetHistory()
        updatePreview(debounce = false)

        doOnDestroy {
            previewJob = null
            highlightEngine?.destroy()
        }
    }

    internal fun applyStyle(style: CodePreviewStyle) {
        val previous = params
        val updated = style.applyTo(previous)
        if (updated == previous) return

        finalizePendingHistoryTransaction()
        applyHistorySnapshot(updated)
        commitHistoryFrom(previous)
    }

    internal fun saveStyle(name: String) {
        val normalizedName = name.trim()
        if (normalizedName.isBlank()) return

        savedStyles = savedStyles.copy(
            styles = mapOf(normalizedName to params.toStyle()) +
                    savedStyles.styles.filterKeys { !it.equals(normalizedName, ignoreCase = true) }
        )
    }

    internal fun deleteStyle(name: String) {
        savedStyles = savedStyles.copy(
            styles = savedStyles.styles.filterKeys { !it.equals(name, ignoreCase = true) }
        )
    }

    fun updateCode(value: String) = updateParams { copy(code = value) }

    fun updateLanguage(value: CodeLanguage) = updateParams {
        copy(
            language = value,
            title = title.takeIf(String::isNotBlank)?.let {
                it.substringBeforeLast('.', it) + ".${value.fileExtension}"
            }.orEmpty()
        )
    }

    fun updateTheme(value: CodePreviewTheme) = updateParams { copy(theme = value) }

    fun updateBackgroundPreset(value: GradientBackgroundPreset) = updateParams {
        copy(
            backgroundPreset = value,
            backgroundColors = listOf(value.startColor, value.endColor)
        )
    }

    fun updateGradientPalette(value: GradientPalette) = updateParams {
        copy(
            backgroundPreset = GradientBackgroundPreset.Custom,
            backgroundColors = value.colors.map { it.toColor() }
        )
    }

    fun updateBackgroundStartColor(value: androidx.compose.ui.graphics.Color) = updateParams {
        copy(
            backgroundPreset = GradientBackgroundPreset.Custom,
            backgroundColors = backgroundColors.toMutableList().apply {
                this[0] = value
            }
        )
    }

    fun updateBackgroundEndColor(value: androidx.compose.ui.graphics.Color) = updateParams {
        copy(
            backgroundPreset = GradientBackgroundPreset.Custom,
            backgroundColors = backgroundColors.toMutableList().apply {
                this[lastIndex] = value
            }
        )
    }

    fun updateTitle(value: String) = updateParams { copy(title = value) }

    fun updateFontSize(value: Int) = updateParams { copy(fontSize = value.coerceIn(10, 30)) }

    fun updateOuterPadding(value: Int) = updateParams {
        copy(outerPadding = value.coerceIn(0, 80))
    }

    fun updateInnerPadding(value: Int) = updateParams {
        copy(innerPadding = value.coerceIn(8, 48))
    }

    fun updateCornerRadius(value: Int) = updateParams {
        copy(cornerRadius = value.coerceIn(0, 36))
    }

    fun updateCanvasCornerRadius(value: Int) = updateParams {
        copy(canvasCornerRadius = value.coerceIn(0, 64))
    }

    fun updateRotation(value: Float) = updateParams {
        copy(rotation = value.coerceIn(-15f, 15f))
    }

    fun toggleCardShadow(value: Boolean) = updateParams {
        copy(showCardShadow = value)
    }

    fun updateCardShadowColor(value: androidx.compose.ui.graphics.Color) = updateParams {
        copy(cardShadowColor = value)
    }

    fun updateCardShadowBlurRadius(value: Int) = updateParams {
        copy(cardShadowBlurRadius = value.coerceIn(0, 40))
    }

    fun updateCardShadowOffsetX(value: Int) = updateParams {
        copy(cardShadowOffsetX = value.coerceIn(-30, 30))
    }

    fun updateCardShadowOffsetY(value: Int) = updateParams {
        copy(cardShadowOffsetY = value.coerceIn(-30, 30))
    }

    fun toggleCanvasBackground(value: Boolean) {
        _preserveOutputFormat.value = false
        updateParams { copy(showCanvasBackground = value) }
    }

    fun toggleWindowControls(value: Boolean) = updateParams { copy(showWindowControls = value) }

    fun toggleLineNumbers(value: Boolean) = updateParams { copy(showLineNumbers = value) }

    fun toggleTitle(value: Boolean) = updateParams { copy(showTitle = value) }

    fun toggleWrapLongLines(value: Boolean) = updateParams { copy(wrapLongLines = value) }

    fun updateOutputFormat(value: ImageFormat) = updateParams { copy(outputFormat = value) }

    override fun currentHistorySnapshot(): CodePreviewParams = params

    override fun applyHistorySnapshot(snapshot: CodePreviewParams) {
        _preserveOutputFormat.value = true
        setParams(snapshot)
    }

    fun saveBitmap(oneTimeSaveLocationUri: String?) {
        val renderParams = params
        val outputFormat = renderParams.outputFormat
        savingJob = trackProgress {
            _isSaving.update { true }
            try {
                withRenderedBitmap(renderParams) { bitmap ->
                    val imageInfo = bitmap.imageInfo(outputFormat)
                    parseSaveResult(
                        fileController.save(
                            saveTarget = ImageSaveTarget(
                                imageInfo = imageInfo,
                                originalUri = "",
                                sequenceNumber = null,
                                data = imageCompressor.compress(
                                    image = bitmap,
                                    imageFormat = outputFormat,
                                    quality = Quality.Base(100)
                                )
                            ),
                            keepOriginalMetadata = false,
                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                        )
                    )
                }
            } finally {
                _isSaving.update { false }
            }
        }
    }

    fun shareBitmap() {
        val renderParams = params
        val outputFormat = renderParams.outputFormat
        savingJob = trackProgress {
            _isSaving.update { true }
            try {
                withRenderedBitmap(renderParams) { bitmap ->
                    shareProvider.shareImage(
                        image = bitmap,
                        imageInfo = bitmap.imageInfo(outputFormat),
                        onComplete = AppToastHost::showConfetti
                    )
                }
            } finally {
                _isSaving.update { false }
            }
        }
    }

    fun cacheBitmap(
        onComplete: (Uri) -> Unit
    ) {
        val renderParams = params
        val outputFormat = renderParams.outputFormat
        savingJob = trackProgress {
            _isSaving.update { true }
            try {
                withRenderedBitmap(renderParams) { bitmap ->
                    shareProvider.cacheImage(
                        image = bitmap,
                        imageInfo = bitmap.imageInfo(outputFormat)
                    )?.let { onComplete(it.toUri()) }
                }
            } finally {
                _isSaving.update { false }
            }
        }
    }

    fun cancelSaving() {
        savingJob = null
        _isSaving.update { false }
    }

    private fun updateParams(transform: CodePreviewParams.() -> CodePreviewParams) {
        val previousParams = params
        val updatedParams = previousParams.transform()
        if (updatedParams == previousParams) return
        beginPendingHistoryTransaction()
        setParams(updatedParams)
        schedulePendingHistoryCommit()
        registerChanges()
    }

    private fun setParams(updated: CodePreviewParams) {
        val previous = params
        _params.value = updated
        if (previous.copy(outputFormat = updated.outputFormat) != updated) {
            updatePreview()
        }
    }

    private fun updatePreview(debounce: Boolean = true) {
        val renderParams = params
        previewJob = componentScope.launch {
            if (debounce) delay(100)
            val bitmap = withContext(defaultDispatcher) {
                val highlightedCode = getHighlightedCode(renderParams)
                renderCodePreviewBitmap(
                    params = renderParams,
                    highlightedCode = highlightedCode,
                    maxBitmapPixels = 2_000_000f
                )
            }
            ensureActive()
            if (params.copy(outputFormat = renderParams.outputFormat) == renderParams) {
                _previewBitmap.value = bitmap
            }
        }
    }

    private suspend fun renderBitmap(renderParams: CodePreviewParams): Bitmap =
        withContext(defaultDispatcher) {
            renderCodePreviewBitmap(
                params = renderParams,
                highlightedCode = getHighlightedCode(renderParams)
            )
        }

    private suspend fun <T> withRenderedBitmap(
        renderParams: CodePreviewParams,
        action: suspend (Bitmap) -> T
    ): T = action(renderBitmap(renderParams))

    private suspend fun getHighlightedCode(
        renderParams: CodePreviewParams
    ): AnnotatedString = highlightMutex.withLock {
        val key = renderParams.highlightKey
        highlightedSnapshot?.takeIf { it.key == key }?.let { return@withLock it.code }

        val engine = highlightEngine ?: HighlightEngine(appContext).also {
            highlightEngine = it
        }
        val highlightedCode = engine.highlight(
            code = renderParams.code,
            language = renderParams.language.highlightKey,
            theme = renderParams.theme.highlightTheme()
        ).getOrNull()?.annotated ?: AnnotatedString(renderParams.code)

        highlightedSnapshot = HighlightedSnapshot(
            key = key,
            code = highlightedCode
        )
        highlightedCode
    }

    private fun Bitmap.imageInfo(imageFormat: ImageFormat) = ImageInfo(
        width = width,
        height = height,
        imageFormat = imageFormat
    )

    private val CodePreviewParams.highlightKey: HighlightKey
        get() = HighlightKey(code, language, theme)

    private data class HighlightedSnapshot(
        val key: HighlightKey,
        val code: AnnotatedString
    )

    private data class HighlightKey(
        val code: String,
        val language: CodeLanguage,
        val theme: CodePreviewTheme
    )

    @Composable
    override fun Content() = CodePreviewContent(this)
}
