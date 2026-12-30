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

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.consumeRequired
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import javax.inject.Inject
import javax.inject.Singleton
import android.net.Uri as AndroidUri

@Singleton
class ScreenRegistry @Inject constructor(
    private val registrations: Map<Class<*>, @JvmSuppressWildcards ScreenRegistration>
) {

    private val registeredScreens by lazy { registrations.values.mapNotNull { it.entry } }

    val entries by lazy {
        registeredScreens.filter { it.isAvailable }.sortedBy { it.id }
    }

    private val groups by lazy {
        entries.groupBy { it.group }.mapValues { [_, screens] ->
            screens.sortedWith(compareBy(Screen::order, Screen::id))
        }
    }

    val typedEntries by lazy { toScreenGroups() }
    val featuresCount get() = registeredScreens.size + FEATURES_WITHOUT_SCREEN

    internal fun inGroup(group: Group): List<Screen> = groups[group].orEmpty()

    fun createChild(
        screen: Screen,
        host: ScreenHost,
        componentContext: ComponentContext
    ): ScreenComponent = registrations.getValue(screen.javaClass).create(
        screen = screen,
        host = host,
        componentContext = componentContext
    )

    fun withInput(
        screen: Screen,
        uris: List<AndroidUri>
    ): Screen? = registrations[screen.javaClass]?.withInput(screen, uris)

    private val stackSerializer by lazy { ListSerializer(Screen.serializer()) }

    private val json by lazy {
        Json {
            allowStructuredMapKeys = true
            serializersModule = SerializersModule {
                polymorphic(Screen::class) {
                    registrations.values.forEach { it.registerSerializers(this) }
                }
            }
        }
    }

    fun saveStack(stack: List<Screen>): SerializableContainer = SerializableContainer(
        json.encodeToJsonElement(stackSerializer, stack),
        JsonElement.serializer()
    )

    fun restoreStack(state: SerializableContainer): List<Screen> = json.decodeFromJsonElement(
        stackSerializer,
        state.consumeRequired(JsonElement.serializer())
    )

    private companion object {
        const val FEATURES_WITHOUT_SCREEN = 53
    }

}