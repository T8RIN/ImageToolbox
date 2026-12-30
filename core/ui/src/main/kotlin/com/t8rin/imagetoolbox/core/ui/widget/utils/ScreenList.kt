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

package com.t8rin.imagetoolbox.core.ui.widget.utils

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getExtension
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput

fun List<Uri>.screensFor(
    extraDataType: ExtraDataType?,
    includeAllModes: Boolean = false
): List<Screen> = ScreenInput(
    uris = this,
    extraDataType = extraDataType,
    includeAllModes = includeAllModes,
    getExtension = { it.getExtension() }
).screens

fun Screen.withSelectedUris(uris: List<Uri>, extraDataType: ExtraDataType?): Screen {
    if (uris.isEmpty()) return this
    val mode = type
    fun matches(candidate: Screen) = candidate::class == this::class &&
            (mode == null || candidate.type?.javaClass == mode.javaClass)

    val target = uris.screensFor(extraDataType, includeAllModes = true).firstOrNull(::matches)
        ?: uris.take(1).screensFor(extraDataType, includeAllModes = true).firstOrNull(::matches)
        ?: return this

    return withSelection(target)
}

@Composable
internal fun List<Uri>.screenList(
    extraDataType: ExtraDataType?
): State<Pair<List<Screen>, List<Screen>>> {
    val uris = this
    val isPreview = LocalInspectionMode.current
    val baseScreens = remember(uris, extraDataType, isPreview) {
        if (isPreview) emptyList() else uris.screensFor(extraDataType)
    }
    val settingsState = LocalSettingsState.current
    val favoriteScreens = settingsState.favoriteScreenList
    val hiddenForShareScreens = settingsState.hiddenForShareScreens
    val screenOrder = settingsState.screenList

    return remember(baseScreens, favoriteScreens, hiddenForShareScreens, screenOrder) {
        derivedStateOf {
            val orderIndex = screenOrder.withIndex().associate { it.value to it.index }
            val favSet = favoriteScreens.toSet()
            val allScreens = baseScreens.sortedWith(
                compareByDescending<Screen> { it.id in favSet }
                    .thenBy { orderIndex[it.id] ?: Int.MAX_VALUE }
            )
            allScreens.partition { it.id !in hiddenForShareScreens }
        }
    }
}