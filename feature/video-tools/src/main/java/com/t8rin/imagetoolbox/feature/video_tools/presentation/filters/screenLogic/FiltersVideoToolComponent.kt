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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.filters.presentation.widget.addFilters.AddFiltersSheetComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject

class FiltersVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.Filters,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    addFiltersSheetComponentFactory: AddFiltersSheetComponent.Factory,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.Filters>(
    screen = screen,
    initialUris = screen.uris,
    initialParams = VideoParams.Filters(),
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    internal val addFiltersSheetComponent by lazy {
        addFiltersSheetComponentFactory(componentContext.childContext("addFiltersVideo"))
    }

    override val canProcess: Boolean get() = !params.useLut || params.lut != null

    internal fun selectLut(uri: Uri) = loadExtra {
        val lut = videoManager.readLut(uri.toString())
        updateParams(params.copy(lut = lut))
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.Filters,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): FiltersVideoToolComponent
    }
}