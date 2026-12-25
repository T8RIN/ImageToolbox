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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.t8rin.curves.ImageCurvesEditorState
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.draw.domain.DrawLineStyle
import com.t8rin.imagetoolbox.feature.draw.domain.DrawMode
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.UiPathPaint
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.DrawRenderCache
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.applySpotHeal
import com.t8rin.imagetoolbox.feature.draw.presentation.components.utils.detectFaceRegions
import com.t8rin.imagetoolbox.feature.erase_background.domain.AutoBackgroundRemover
import com.t8rin.imagetoolbox.feature.erase_background.domain.model.BgModelType
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.ImageLayerTool
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal class ImageLayerEditor(
    val layerId: Long,
    val tool: ImageLayerTool,
    settings: SettingsState
) {
    private val _filters = mutableStateOf(listOf<UiFilter<*>>())
    val filters by _filters

    private val _curves = mutableStateOf(ImageCurvesEditorState.Default)
    val curves by _curves

    private val _autoErasedBitmap = mutableStateOf<Bitmap?>(null)
    val autoErasedBitmap by _autoErasedBitmap

    private val _isErasing = mutableStateOf(false)
    val isErasing by _isErasing

    private val _paths = mutableStateOf(listOf<UiPathPaint>())
    val paths by _paths

    private val _lastPaths = mutableStateOf(listOf<UiPathPaint>())
    val lastPaths by _lastPaths

    private val _undonePaths = mutableStateOf(listOf<UiPathPaint>())
    val undonePaths by _undonePaths

    private val _drawMode = mutableStateOf<DrawMode>(DrawMode.Pen)
    val drawMode by _drawMode

    private val _drawPathMode =
        mutableStateOf(DrawPathMode.fromOrdinal(settings.defaultDrawPathMode))
    val drawPathMode by _drawPathMode

    private val _drawLineStyle = mutableStateOf<DrawLineStyle>(DrawLineStyle.None)
    val drawLineStyle by _drawLineStyle

    private val _isDetectingFaces = mutableStateOf(false)
    val isDetectingFaces by _isDetectingFaces

    private val applySpotHealManually = settings.applySpotHealManually
    val drawRenderCache = DrawRenderCache()

    fun updateFilters(value: List<UiFilter<*>>) {
        _filters.value = value
    }

    fun <T : Any> updateFilter(value: T, index: Int) {
        _filters.value = filters.toMutableList().apply {
            this[index] = runCatching { this[index].copy(value) }.getOrElse {
                AppToastHost.showFailureToast(it)
                this[index].newInstance()
            }
        }
    }

    fun removeFilterAt(index: Int) {
        _filters.update { it.toMutableList().apply { removeAt(index) } }
    }

    fun addFilter(filter: UiFilter<*>) {
        _filters.update { it + filter }
    }

    fun updateCurves(value: ImageCurvesEditorState) {
        _curves.value = value
    }

    fun resetCurves() {
        updateCurves(ImageCurvesEditorState.Default)
    }

    suspend fun autoEraseBackground(
        modelType: BgModelType,
        refineEdges: Boolean,
        remover: AutoBackgroundRemover<Bitmap>,
        getImage: suspend () -> Bitmap?
    ) {
        _isErasing.value = true
        try {
            runSuspendCatching {
                val image = getImage() ?: return
                suspendCancellableCoroutine { continuation ->
                    remover.removeBackgroundFromImage(
                        image = image,
                        modelType = modelType,
                        refineEdges = refineEdges,
                        onSuccess = continuation::resume,
                        onFailure = continuation::resumeWithException
                    )
                }
            }.onSuccess {
                _autoErasedBitmap.value = it
                clearErasing(false)
                AppToastHost.showConfetti()
            }.onFailure(AppToastHost::showFailureToast)
        } finally {
            _isErasing.value = false
        }
    }

    fun resetAutoErasing() {
        _autoErasedBitmap.value = null
        clearErasing(false)
    }

    fun updateDrawMode(value: DrawMode) {
        _drawMode.value = value
    }

    fun updateDrawPathMode(value: DrawPathMode) {
        _drawPathMode.value = value
    }

    fun updateDrawLineStyle(value: DrawLineStyle) {
        _drawLineStyle.value = value
    }

    fun addPath(path: UiPathPaint) {
        val entry = if (applySpotHealManually && path.drawMode is DrawMode.SpotHeal) {
            path.copy(isPendingSpotHeal = true)
        } else path
        _paths.update { it + entry }
        _undonePaths.value = emptyList()
    }

    fun removePath(path: UiPathPaint) {
        _paths.update { it - path }
    }

    fun clearErasing(canUndo: Boolean) {
        _lastPaths.value = if (canUndo) paths else emptyList()
        _paths.value = emptyList()
        _undonePaths.value = emptyList()
    }

    fun undo() {
        if (paths.isEmpty()) {
            _paths.value = lastPaths
            _lastPaths.value = emptyList()
        } else {
            _undonePaths.update { it + paths.last() }
            _paths.update { it.dropLast(1) }
        }
    }

    fun redo() {
        val path = undonePaths.lastOrNull() ?: return
        _paths.update { it + path }
        _undonePaths.update { it.dropLast(1) }
    }

    fun applySpotHeal() {
        val applied = paths.applySpotHeal(drawMode)
        if (applied == paths) return
        _paths.value = applied
        _undonePaths.value = emptyList()
    }

    suspend fun detectFaces(
        bitmap: Bitmap,
        useYuNet: Boolean,
        dispatcher: CoroutineContext
    ) {
        val mode = drawMode
        val currentPaths = paths
        _isDetectingFaces.value = true
        try {
            runSuspendCatching {
                withContext(dispatcher) { bitmap.detectFaceRegions(mode, useYuNet) }
            }.onSuccess {
                if (currentPaths != paths || mode != drawMode) return@onSuccess
                if (it == null) AppToastHost.showToast(R.string.faces_not_found)
                else addPath(it)
            }.onFailure(AppToastHost::showFailureToast)
        } finally {
            _isDetectingFaces.value = false
        }
    }
}