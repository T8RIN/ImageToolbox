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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.freeze.screenLogic

import android.graphics.Bitmap
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.sourcePosition
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject

class FreezeVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.Freeze,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.Freeze>(
    screen = screen,
    initialUris = listOfNotNull(screen.uri),
    initialParams = VideoParams.Freeze(),
    multiple = false,
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    override val canProcess: Boolean get() = params.image != null

    fun freeze(positionMs: Long) = loadExtra(
        block = {
            val uri = selectedUri ?: return@loadExtra
            val source = info ?: return@loadExtra
            val position = params.sourcePosition(positionMs).coerceIn(0, source.durationMs - 1)
            val image = cacheFrame(
                uri = uri,
                positionMs = position,
                size = maxOf(source.width, source.height),
                format = ImageFormat.Png.Lossless
            )
            updateParams(
                params.copy(
                    positionMs = position,
                    image = requireNotNull(image)
                )
            )
        }
    )

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.Freeze,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): FreezeVideoToolComponent
    }
}