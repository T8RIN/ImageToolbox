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

import androidx.compose.runtime.Composable
import kotlinx.serialization.Serializable
import android.net.Uri as AndroidUri

/**
 * KSP matches the `@Assisted` parameters of an `@AssistedInject` constructor by type.
 * Pass the concrete route or return an object route from [screen].
 * Optional parameters are `ComponentContext`, [ScreenHost], `() -> Unit` for Back
 * and `(Screen) -> Unit` for navigation. Each type can occur once.
 */
interface ScreenComponent {

    val screen: Screen

    @Composable
    fun Content()

    fun assistantContext(): AssistantContext = screen.assistantContext()

}

@Serializable
data class AssistantContext(
    val source: Screen? = null,
    val settingKey: String? = null,
    val parameters: Map<String, String> = emptyMap(),
    val selectedUris: List<Uri> = emptyList()
)

fun Screen.assistantContext(
    uris: List<AndroidUri>? = null,
    vararg parameters: Pair<String, Any?>
): AssistantContext = AssistantContext(
    source = this,
    selectedUris = uris.orEmpty().filter { it != AndroidUri.EMPTY }.distinct(),
    parameters = buildMap {
        put("toolKey", simpleName)
        parameters.forEach { [key, value] ->
            value?.let { put(key, it.toString()) }
        }
    }
)