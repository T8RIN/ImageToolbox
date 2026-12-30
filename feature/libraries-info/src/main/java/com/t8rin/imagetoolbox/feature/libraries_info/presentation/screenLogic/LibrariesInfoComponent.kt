/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2024 T8RIN (Malik Mukhametzyanov)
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

package com.t8rin.imagetoolbox.feature.libraries_info.presentation.screenLogic

import androidx.compose.runtime.Composable
import com.arkivanov.decompose.ComponentContext
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.util.htmlReadyLicenseContent
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.feature.libraries_info.presentation.LibrariesInfoContent
import com.t8rin.imagetoolbox.feature.libraries_info.presentation.LibrariesInfoScreen
import com.t8rin.imagetoolbox.feature.libraries_info.presentation.components.link
import com.t8rin.imagetoolbox.library_details.presentation.LibraryDetailsScreen
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class LibrariesInfoComponent @AssistedInject constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    @Assisted private val onNavigate: (Screen) -> Unit,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    override val screen get() = LibrariesInfoScreen

    fun selectLibrary(library: Library) {
        onNavigate(
            LibraryDetailsScreen(
                name = library.name,
                htmlDescription = library.licenses.joinToString("\n\n") {
                    it.htmlReadyLicenseContent
                        .orEmpty()
                        .trimIndent()
                },
                link = library.link()
            )
        )
    }

    @Composable
    override fun Content() = LibrariesInfoContent(this)

}