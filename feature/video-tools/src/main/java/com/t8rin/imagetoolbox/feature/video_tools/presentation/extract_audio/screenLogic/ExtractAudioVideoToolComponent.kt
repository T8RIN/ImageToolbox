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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.extract_audio.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.originalAudioOutput
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject

class ExtractAudioVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.ExtractAudio,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.ExtractAudio>(
    screen = screen,
    initialUris = screen.uris,
    initialParams = VideoParams.ExtractAudio(),
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    override val canProcess: Boolean get() = audioTrackCount > 0

    val formats: List<AudioFormat>
        get() {
            val formats = videoManager.capabilities.audioFormats
            return if (canCopy(params.track)) listOf(AudioFormat.Original) + formats else formats
        }

    private fun canCopy(track: Int): Boolean =
        sources.isNotEmpty() && sources.values.all { it.originalAudioOutput(track) != null }

    override fun paramsFor(uri: Uri?): VideoParams.ExtractAudio {
        val value = super.paramsFor(uri)
        val track = value.track.takeIf { it in 0 until audioTrackCount } ?: 0
        val format = if (value.format == AudioFormat.Original && !canCopy(track)) {
            AudioFormat.M4a
        } else value.format
        return value.copy(
            track = track,
            format = format
        )
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.ExtractAudio,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): ExtractAudioVideoToolComponent
    }
}