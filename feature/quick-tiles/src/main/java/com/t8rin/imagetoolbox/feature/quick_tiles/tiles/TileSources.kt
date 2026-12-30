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

package com.t8rin.imagetoolbox.feature.quick_tiles.tiles

import android.net.Uri
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileSource

fun Screen.tileSources(): List<TileSource> = buildList {
    add(TileSource.Tool)
    if (id in screenshotTools) {
        add(TileSource.Screenshot)
        add(TileSource.Clipboard)
    }
}

private val screenshotTools by lazy {
    ScreenInput(
        uris = listOf(Uri.EMPTY),
        extraDataType = null,
        includeAllModes = false,
        getExtension = { "png" }
    ).screens.mapTo(mutableSetOf()) { it.id }
}