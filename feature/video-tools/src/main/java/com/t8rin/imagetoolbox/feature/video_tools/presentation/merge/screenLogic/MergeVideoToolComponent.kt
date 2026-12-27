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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.merge.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoTransition
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoSequenceComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.loadAudio
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject

class MergeVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.Merge,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : VideoSequenceComponent<VideoParams.Merge>(
    screen = screen,
    initialUris = screen.uris,
    initialParams = VideoParams.Merge(),
    withClips = VideoParams.Merge::withClips,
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

    override val canProcess: Boolean get() = uris.isNotEmpty()
    override val isMuted: Boolean
        get() = params.soundtrack.audio == null && (params.mute || params.clips.none { it.hasAudio })

    override fun setUris(files: List<Uri>) {
        val previous = params
        super.setUris(files)
        if (uris.isNotEmpty() && previous.overrides.size != params.overrides.size) {
            updateParams(params)
        }
        if (params.soundtrack.audio == null) _filename.value = null
    }

    fun updateTransition(
        after: String,
        transform: VideoTransition.() -> VideoTransition
    ) {
        updateParams(
            params.withTransition(
                after = after,
                transform = transform
            )
        )
    }

    fun selectAudio(uri: Uri) = loadExtra(
        block = {
            val [name, selection] = videoManager.loadAudio(
                uri = uri,
                previous = params.soundtrack
            )
            _filename.value = name
            updateParams(params.copy(soundtrack = selection))
        }
    )

    fun removeAudio() {
        _filename.value = null
        updateParams(params.copy(soundtrack = VideoParams.ReplaceAudio()))
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.Merge,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): MergeVideoToolComponent
    }
}