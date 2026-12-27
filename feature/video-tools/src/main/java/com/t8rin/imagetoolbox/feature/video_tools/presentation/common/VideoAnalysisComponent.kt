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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.flow.collectLatest

abstract class VideoAnalysisComponent<P : VideoParams, A : Any> internal constructor(
    screen: Screen,
    initialUris: List<Uri>?,
    initialParams: P,
    componentContext: ComponentContext,
    onGoBack: () -> Unit,
    onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<P>(
    screen = screen,
    initialUris = initialUris,
    initialParams = initialParams,
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    private val analyses = mutableStateMapOf<Pair<Uri, Int>, A>()
    private val currentProgress = mutableFloatStateOf(0f)
    private val completed by derivedStateOf {
        val key = params.analysisKey()
        uris.count { it to key in analyses }
    }

    internal val hasPendingAnalysis get() = completed < uris.size
    internal val analysisProgress: Float
        get() = (completed + currentProgress.floatValue) / uris.size.coerceAtLeast(1)

    protected open fun P.analysisKey(): Int = 0
    protected open fun P.canExport(): Boolean = true
    protected abstract fun P.withAnalysis(value: A?): P
    protected abstract suspend fun analyze(uri: Uri, onProgress: (Float) -> Unit): A

    override val canProcess: Boolean
        get() {
            return !hasPendingAnalysis && (params.canExport() || uris.any { it != selectedUri && paramsFor(it).canExport() })
        }

    override val requests: List<List<Uri>>
        get() = uris.filter { paramsFor(it).canExport() }.map(::listOf)

    init {
        componentScope.launch {
            snapshotFlow { nextAnalysis() }.collectLatest { next ->
                currentProgress.floatValue = 0f
                if (next == null || next != nextAnalysis()) return@collectLatest
                val uri = next.first
                val result = runSuspendCatching {
                    analyze(
                        uri = uri,
                        onProgress = { currentProgress.floatValue = it }
                    )
                }
                if (next != nextAnalysis()) return@collectLatest
                currentProgress.floatValue = 0f
                result.onSuccess {
                    analyses[next] = it
                }.onFailure {
                    AppToastHost.showFailureToast(it)
                    removeUri(uri)
                }
            }
        }
    }

    private fun nextAnalysis(): Pair<Uri, Int>? {
        if (isImageLoading || info == null) return null
        val key = params.analysisKey()
        return uris.firstOrNull { it to key !in analyses }?.let { it to key }
    }

    override fun setUris(files: List<Uri>) {
        super.setUris(files)
        val retained = uris.toSet()
        analyses.keys.removeAll { it.first !in retained }
    }

    override fun paramsFor(uri: Uri?): P {
        val value = super.paramsFor(uri)
        return value.withAnalysis(uri?.let { analyses[it to value.analysisKey()] })
    }

    override fun updateParams(value: P) {
        super.updateParams(value.withAnalysis(null))
    }
}