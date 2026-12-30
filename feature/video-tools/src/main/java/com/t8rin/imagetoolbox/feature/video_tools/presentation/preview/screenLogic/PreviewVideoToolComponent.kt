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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.screenLogic

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.domain.model.SortType
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.utils.listFilesInDirectoryProgressive
import com.t8rin.imagetoolbox.core.utils.mimeType
import com.t8rin.imagetoolbox.core.utils.sortedByType
import com.t8rin.imagetoolbox.feature.video_tools.presentation.VideoToolsScreen
import com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.PreviewVideoToolContent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext

class PreviewVideoToolComponent @AssistedInject internal constructor(
    @Assisted override val screen: VideoToolsScreen.Preview,
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val shareProvider: ShareProvider,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    private val _uris = mutableStateOf(screen.uris.orEmpty())
    val uris by _uris

    private val _selection = mutableStateOf<ImageFrames>(ImageFrames.ManualSelection(emptyList()))
    val selection by _selection

    val selectedUris by derivedStateOf { selection.selectFrom(uris) }

    private val _folderLoadingCount = mutableStateOf<Int?>(null)
    val folderLoadingCount by _folderLoadingCount

    fun updateSelection(selection: ImageFrames) {
        _selection.value = selection
    }

    fun updateUris(uris: List<Uri>) {
        _uris.value = uris
        updateSelection(ImageFrames.ManualSelection(emptyList()))
    }

    fun addUris(uris: List<Uri>) {
        updateUris((this.uris + uris).distinct())
    }

    fun sortUris(sortType: SortType) {
        _folderLoadingCount.value = null
        debouncedImageCalculation(delay = 100) {
            updateUris(uris.sortedByType(sortType))
        }
    }

    fun updateUrisFromTree(uri: Uri) {
        _folderLoadingCount.value = 0
        debouncedImageCalculation(delay = 100) {
            var count = 0
            val videos = withContext(ioDispatcher) {
                uri.listFilesInDirectoryProgressive()
                    .filter { it.mimeType()?.startsWith("video/") == true }
                    .onEach { _folderLoadingCount.value = ++count }
                    .toList()
            }
            if (videos.isNotEmpty()) updateUris(videos)
        }
    }

    fun shareVideos(uris: List<Uri> = selectedUris) = componentScope.launch {
        shareProvider.shareUris(uris.map(Uri::toString))
        AppToastHost.showConfetti()
    }

    @Composable
    override fun Content() = PreviewVideoToolContent(this)
}