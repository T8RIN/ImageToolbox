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

package com.t8rin.imagetoolbox.color_library.presentation.screenLogic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import com.arkivanov.decompose.ComponentContext
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.colors.parser.ColorWithName
import com.t8rin.imagetoolbox.color_library.presentation.ColorLibraryContent
import com.t8rin.imagetoolbox.color_library.presentation.ColorLibraryScreen
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.toHex
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.widget.color_picker.ColorLibrary
import com.t8rin.imagetoolbox.core.ui.widget.color_picker.favoriteKey
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class ColorLibraryComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    private val library: ColorLibrary,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    override val screen get() = ColorLibraryScreen

    private var baseColors: List<ColorWithName> = emptyList()

    private val _colors: MutableState<List<ColorWithName>> = mutableStateOf(emptyList())
    val colors by _colors

    private val _searchKeyword: MutableState<String> = mutableStateOf("")
    val searchKeyword by _searchKeyword

    val favoriteColors get() = library.favoriteColors

    init {
        componentScope.launch {
            combine(
                snapshotFlow { ColorNameParser.colorNames }.map { colors ->
                    colors.values.sortedBy { it.name }
                },
                snapshotFlow { library.customColors },
                snapshotFlow { favoriteColors }
            ) { colors, custom, favorite ->
                val all = custom.values.sortedBy { it.name } + colors
                if (favorite.isEmpty()) return@combine all

                val [favorites, others] = all.partition { it.favoriteKey in favorite }
                favorites + others
            }.flowOn(defaultDispatcher).collectLatest {
                baseColors = it
                updateSearch()
            }
        }
    }

    fun updateSearch(keyword: String) {
        _searchKeyword.value = keyword

        if (keyword.isBlank()) {
            updateSearch()
            return
        }

        debouncedImageCalculation(
            delay = 350,
            action = { updateSearch() }
        )
    }

    private fun updateSearch() {
        if (searchKeyword.isBlank()) {
            _colors.value = baseColors
        } else {
            _colors.value = baseColors.filter {
                it.name.contains(
                    other = searchKeyword,
                    ignoreCase = true
                ) || searchKeyword.contains(
                    other = it.name,
                    ignoreCase = true
                ) || it.color.toHex().contains(
                    other = searchKeyword,
                    ignoreCase = true
                )
            }
        }
    }

    fun clearSearch() {
        updateSearch("")
    }

    fun toggleFavoriteColor(color: ColorWithName) {
        library.toggleFavorite(color)
    }

    @Composable
    override fun Content() = ColorLibraryContent(this)

}