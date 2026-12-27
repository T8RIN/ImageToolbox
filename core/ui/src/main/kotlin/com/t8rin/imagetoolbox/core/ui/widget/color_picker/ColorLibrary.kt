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

package com.t8rin.imagetoolbox.core.ui.widget.color_picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.colors.parser.ColorWithName
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggle
import com.t8rin.imagetoolbox.core.domain.utils.update
import com.t8rin.imagetoolbox.core.ui.utils.helper.toHex
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import com.t8rin.imagetoolbox.core.utils.appContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ColorLibrary @Inject constructor(
    fileController: FileController,
    appScope: AppScope
) {
    private val favorites = fileController.savable(
        scope = appScope,
        initial = FavoriteColors()
    )
    val favoriteColors get() = favorites.get().colors

    private val custom = fileController.savable(
        scope = appScope,
        initial = CustomColors()
    )
    val customColors by derivedStateOf {
        custom.get().colors.mapValues { [argb, name] ->
            ColorWithName(
                color = Color(argb),
                name = name,
                isCustom = true
            )
        }
    }

    fun toggleFavorite(color: ColorWithName) {
        favorites.update { it.copy(colors = it.colors.toggle(color.favoriteKey)) }
    }

    fun save(color: Color, name: String) {
        custom.update {
            it.copy(colors = it.colors + (color.toArgb() to name.trim()))
        }
    }
}

val ColorWithName.favoriteKey: String
    get() = if (isCustom) color.toHex() else name

private data class FavoriteColors(
    val colors: Set<String> = emptySet()
)

private data class CustomColors(
    val colors: Map<Int, String> = emptyMap()
)

@Composable
internal fun rememberColorLibrary() = remember {
    appContext.entryPoint<ColorLibraryEntryPoint>().colorLibrary
}

@Composable
internal fun rememberFavoriteLibraryColors(): List<Color> {
    val library = rememberColorLibrary()
    val names = library.favoriteColors
    val custom = library.customColors
    val builtIn = ColorNameParser.colorNames
    val colors by produceState(emptyList<Color>(), names, custom, builtIn) {
        value = if (names.isEmpty()) emptyList() else withContext(Dispatchers.Default) {
            (custom.values.asSequence() + builtIn.values)
                .filter { it.favoriteKey in names }
                .sortedBy { it.name }
                .map { it.color }
                .toList()
        }
    }
    return colors
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface ColorLibraryEntryPoint {
    val colorLibrary: ColorLibrary
}