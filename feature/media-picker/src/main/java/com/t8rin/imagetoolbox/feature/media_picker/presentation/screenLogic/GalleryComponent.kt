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

package com.t8rin.imagetoolbox.feature.media_picker.presentation.screenLogic

import androidx.compose.runtime.Composable
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenHost
import com.t8rin.imagetoolbox.feature.media_picker.presentation.GalleryScreen
import com.t8rin.imagetoolbox.feature.media_picker.presentation.components.MediaPickerRootContentEmbeddable
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class GalleryComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted host: ScreenHost,
    mediaPickerComponentFactory: MediaPickerComponent.Factory
) : ScreenComponent {

    override val screen get() = GalleryScreen

    private val component = mediaPickerComponentFactory(
        componentContext = componentContext,
        onGoBack = host::navigateBack,
        onPicked = host::updateUris,
        isGalleryMode = true
    )

    @Composable
    override fun Content() = MediaPickerRootContentEmbeddable(component)
}