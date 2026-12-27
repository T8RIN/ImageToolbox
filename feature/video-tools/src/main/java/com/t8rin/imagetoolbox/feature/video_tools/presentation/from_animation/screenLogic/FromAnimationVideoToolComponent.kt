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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.from_animation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.audio.loadAudio
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlin.math.roundToLong

class FromAnimationVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.FromAnimation,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.FromAnimation>(
    screen = screen,
    initialUris = screen.uris,
    initialParams = VideoParams.FromAnimation(),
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

    override fun setUris(files: List<Uri>) {
        super.setUris(files)
        if (params.soundtrack == null) _filename.value = null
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

    override fun paramsFor(uri: Uri?): VideoParams.FromAnimation {
        val value = super.paramsFor(uri)
        val source = sources[uri] ?: return value
        val audio = value.soundtrack ?: return value
        val duration = value.durationMs(source)
        return if (audio.offsetMs < duration) value
        else value.copy(soundtrack = audio.copy(offsetMs = duration - 1))
    }

    fun removeAudio() {
        _filename.value = null
        updateParams(params.copy(soundtrack = null))
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.FromAnimation,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): FromAnimationVideoToolComponent
    }
}

internal fun VideoParams.FromAnimation.durationMs(info: VideoInfo): Long {
    val duration = if (fps > 0) info.durationMs * info.fps.toDouble() / fps
    else info.durationMs.toDouble()
    return (duration * repeats * if (boomerang) 2 else 1).roundToLong().coerceAtLeast(1)
}