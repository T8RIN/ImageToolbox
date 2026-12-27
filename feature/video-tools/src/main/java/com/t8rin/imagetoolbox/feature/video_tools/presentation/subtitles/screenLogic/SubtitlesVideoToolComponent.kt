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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.subtitles.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

class SubtitlesVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.Subtitles,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.Subtitles>(
    screen = screen,
    initialUris = listOfNotNull(screen.uri),
    initialParams = VideoParams.Subtitles(),
    multiple = false,
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    private val _filename = mutableStateOf<String?>(null)
    val filename by _filename

    private var subtitleJob: Job? by smartJob()

    override val canProcess: Boolean get() = params.file != null

    override fun setUris(files: List<Uri>) {
        subtitleJob?.cancel()
        super.setUris(files)
        if (params.file == null) _filename.value = null
    }

    fun selectSubtitles(uri: Uri) {
        subtitleJob = componentScope.launch {
            runSuspendCatching {
                val name = withContext(ioDispatcher) { uri.filename() }
                when (name?.substringAfterLast('.')?.lowercase()) {
                    "srt", "vtt", "webvtt", "ssa", "ass" -> {
                        _filename.value = name
                        updateParams(
                            params.copy(
                                file = uri.toString(),
                                offsetMs = 0
                            )
                        )
                    }

                    else -> AppToastHost.showFailureToast(
                        getString(R.string.unsupported_type, name.orEmpty())
                    )
                }
            }.onFailure(AppToastHost::showFailureToast)
        }
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.Subtitles,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): SubtitlesVideoToolComponent
    }
}