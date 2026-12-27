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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.screenLogic

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.model.VideoFrameStyle
import com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.model.VideoFrameStyles
import com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.model.toStyle
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject

class FramingVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.Framing,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.Framing>(
    screen = screen,
    initialUris = screen.uris,
    initialParams = VideoParams.Framing(),
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    private var savedStyles by fileController.savable(
        scope = componentScope,
        initial = VideoFrameStyles()
    )

    internal val styles get() = savedStyles.styles.toList()

    internal fun saveStyle(name: String) {
        val title = name.trim()
        if (title.isEmpty()) return

        savedStyles = VideoFrameStyles(
            styles = mapOf(title to params.toStyle()) +
                    savedStyles.styles.filterKeys { !it.equals(title, ignoreCase = true) }
        )
    }

    internal fun deleteStyle(name: String) {
        savedStyles = VideoFrameStyles(styles = savedStyles.styles - name)
    }

    internal fun applyStyle(style: VideoFrameStyle) = updateParams(style.toParams())

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.Framing,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): FramingVideoToolComponent
    }
}