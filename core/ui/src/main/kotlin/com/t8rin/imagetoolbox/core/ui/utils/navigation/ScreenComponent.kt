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

package com.t8rin.imagetoolbox.core.ui.utils.navigation

import android.net.Uri
import androidx.compose.runtime.Composable

/**
 * KSP binds an `@AssistedInject` component to its concrete `@Assisted screen` type.
 * For an object route, return the object from [screen] instead.
 * Other supported `@Assisted` parameters are `componentContext`, `onGoBack`,
 * `onNavigate` and `host` ([ScreenHost]).
 */
interface ScreenComponent {

    val screen: Screen

    @Composable
    fun Content()

    fun assistantScreen(): Screen.Assistant = screen.assistantScreen()

}

fun Screen.assistantScreen(
    uris: List<Uri>? = null,
    vararg parameters: Pair<String, Any?>
): Screen.Assistant = Screen.Assistant(
    source = this,
    selectedUris = uris.orEmpty().filter { it != Uri.EMPTY }.distinct(),
    parameters = buildMap {
        put("toolKey", simpleName)
        parameters.forEach { [key, value] ->
            value?.let { put(key, it.toString()) }
        }
    }
)