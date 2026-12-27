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
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoClip
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams

abstract class VideoSequenceComponent<P : VideoParams.Sequence> internal constructor(
    screen: Screen,
    initialUris: List<Uri>?,
    initialParams: P,
    private val withClips: P.(List<VideoClip>) -> P,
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

    val firstInfo: VideoInfo? get() = uris.firstOrNull()?.let(sources::get)
    override val requests: List<List<Uri>> get() = listOf(uris)
    override val saveMultiple: Boolean get() = false
    override val canProcess: Boolean get() = uris.size >= 2

    override fun paramsFor(uri: Uri?): P {
        val value = super.paramsFor(uri)
        val clips = value.clips.associateBy { it.uri }
        return value.withClips(
            uris.mapNotNull { input ->
                val source = sources[input] ?: return@mapNotNull null
                val key = input.toString()
                clips[key]?.takeIf { it.info === source } ?: VideoClip(
                    info = source,
                    uri = key
                )
            }
        )
    }

    fun updateClip(clip: VideoClip) {
        updateParams(params.withClips(params.clips.map { if (it.uri == clip.uri) clip else it }))
    }

    fun removeAt(index: Int) {
        if (uris.size <= 1 || index !in uris.indices) return
        removeUri(uris[index])
    }
}