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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggle
import com.t8rin.imagetoolbox.core.domain.utils.update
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
class ColorLibraryFavorites @Inject constructor(
    fileController: FileController,
    appScope: AppScope
) {
    private val favorites = fileController.savable(
        scope = appScope,
        initial = FavoriteColors()
    )
    val names get() = favorites.get().colors

    fun toggle(name: String) {
        favorites.update { it.copy(colors = it.colors.toggle(name)) }
    }
}

private data class FavoriteColors(
    val colors: Set<String> = emptySet()
)

@Composable
internal fun rememberFavoriteLibraryColors(): List<Color> {
    val favorites = remember {
        appContext.entryPoint<ColorLibraryEntryPoint>().colorLibraryFavorites
    }
    val names = favorites.names
    val colors by produceState(emptyList<Color>(), names) {
        value = if (names.isEmpty()) emptyList() else withContext(Dispatchers.Default) {
            ColorNameParser.colorNames.values
                .filter { it.name in names }
                .sortedBy { it.name }
                .map { it.color }
        }
    }
    return colors
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface ColorLibraryEntryPoint {
    val colorLibraryFavorites: ColorLibraryFavorites
}