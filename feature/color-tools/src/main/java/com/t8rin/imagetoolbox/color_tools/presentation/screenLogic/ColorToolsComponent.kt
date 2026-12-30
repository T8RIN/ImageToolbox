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

package com.t8rin.imagetoolbox.color_tools.presentation.screenLogic

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import com.arkivanov.decompose.ComponentContext
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.imagetoolbox.color_tools.presentation.ColorToolsContent
import com.t8rin.imagetoolbox.color_tools.presentation.ColorToolsScreen
import com.t8rin.imagetoolbox.core.data.utils.outputStream
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.update
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.palette.Palette
import com.t8rin.palette.PaletteFormat
import com.t8rin.palette.getCoder
import com.t8rin.palette.toPaletteColor
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.withContext

class ColorToolsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    private val fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    override val screen get() = ColorToolsScreen

    private val _selectedColor: MutableState<Color> = mutableStateOf(Color.Unspecified)
    val selectedColor: Color by _selectedColor

    private val _isPinned = fileController.savable(
        delay = 750,
        scope = componentScope,
        initial = false,
        key = "ColorToolsComponent"
    )
    val isPinned: Boolean by _isPinned

    fun updateIsPinned(isPinned: Boolean) {
        _isPinned.update { isPinned }
    }

    fun updateSelectedColor(newColor: Color) {
        _selectedColor.update { newColor }
    }

    fun savePalette(
        uri: Uri,
        title: String,
        colors: List<Color>,
        format: PaletteFormat,
        includeNames: Boolean
    ) {
        trackProgress {
            val palette = withContext(defaultDispatcher) {
                Palette(
                    name = title,
                    colors = colors.map { color ->
                        color.toPaletteColor(
                            name = if (includeNames) ColorNameParser.parseColorName(color) else ""
                        )
                    }
                )
            }
            fileController.writeBytes(uri.toString()) { output ->
                output.outputStream().use { stream ->
                    format.getCoder().encode(
                        palette = palette,
                        output = stream
                    )
                }
            }.also(::parseFileSaveResult)
        }
    }

    @Composable
    override fun Content() = ColorToolsContent(this)

}