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

package com.t8rin.imagetoolbox.core.ksp.processor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ScreenProcessorTest {

    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun `catalog and assisted factories compile across modules and supply the root provider`() {
        val ui = screens()
        ui.processSuccessfully()
        ui.compile()

        val catalog = ui.generatedSources.single().readText()
        assertTrue("Screen.Tools," in catalog)
        assertTrue("Screen.Tools.Crop()" in catalog)
        assertTrue("copy(uris = uris)" in catalog)
        assertTrue("if (uris.isEmpty()) this else uris.singleOrNull()?.let { copy(uri = it) }" in catalog)
        assertFalse("Screen.Main" in catalog)

        val feature = fixture(ui.classes)
        feature.source(
            "Components.kt",
            """
            package sample

            import com.arkivanov.decompose.ComponentContext
            import $navigation.Screen
            import $navigation.ScreenComponent
            import $navigation.ScreenHost
            import dagger.assisted.Assisted
            import dagger.assisted.AssistedInject

            class Main @AssistedInject constructor(
                @Assisted val host: ScreenHost
            ) : ScreenComponent {
                override val screen get() = Screen.Main
            }

            class Merge @AssistedInject constructor(
                @Assisted override val screen: Screen.Merge,
                @Assisted val host: ScreenHost
            ) : ScreenComponent

            class Hub @AssistedInject constructor(
                @Assisted val componentContext: ComponentContext,
                val dependency: String
            ) : ScreenComponent {
                override val screen get() = Screen.Tools
            }

            class Editor @AssistedInject constructor(
                @Assisted override val screen: Screen.Tools.Crop,
                @Assisted val onGoBack: () -> Unit,
                @Assisted val onNavigate: (Screen) -> Unit
            ) : ScreenComponent

            class Sheet @AssistedInject constructor()
            """
        )
        feature.processSuccessfully()
        feature.compile()

        val factories = feature.generatedSources.associateBy { it.name }
        assertEquals(
            setOf(
                "MainScreenFactory.kt",
                "MergeScreenFactory.kt",
                "ToolsScreenFactory.kt",
                "Tools_CropScreenFactory.kt"
            ),
            factories.keys
        )
        val main = factories.getValue("MainScreenFactory.kt").readText()
        assertTrue("host: ScreenHost" in main)
        assertFalse("screen:" in main)
        val merge = factories.getValue("MergeScreenFactory.kt").readText()
        assertTrue("host: ScreenHost" in merge)
        assertTrue("screen: Screen.Merge" in merge)
        val hub = factories.getValue("ToolsScreenFactory.kt").readText()
        assertTrue("@dagger.assisted.AssistedFactory" in hub)
        assertFalse("screen:" in hub)
        assertFalse("host:" in hub)
        assertFalse("dependency:" in hub)
        assertTrue("screen: Screen.Tools.Crop" in factories.getValue("Tools_CropScreenFactory.kt").readText())

        val root = fixture(ui.classes, feature.classes)
        root.source("RootComponent.kt", "package $presentation.screenLogic\nclass RootComponent")
        root.processSuccessfully()
        root.compile()

        val provider = root.generatedSources.single().readText()
        assertTrue("fun createChild(" in provider)
        assertTrue("host: ScreenHost" in provider)
        assertTrue("host = host" in provider)
        assertTrue("screen = config" in provider)
        assertTrue("componentContext = componentContext" in provider)
        assertTrue("onGoBack = host::navigateBack" in provider)
        assertTrue("if (config.replaceOnNavigate) host::replaceTo else host::navigateTo" in provider)
    }

    @Test
    fun `root reports the exact screen without a component`() {
        val ui = screens()
        ui.compile()
        val root = fixture(ui.classes)
        root.source("RootComponent.kt", "package $presentation.screenLogic\nclass RootComponent")

        root.assertError("Missing ScreenComponent for Screen.Main")
    }

    @Test
    fun `single input also works for a non-null URI with a default`() {
        val ui = fixture()
        ui.source("Uri.kt", "package android.net\nclass Uri")
        ui.source(
            "Screen.kt",
            """
            package $navigation
            import android.net.Uri

            sealed class Screen {
                open val group: Int? = null
                data class Edit(val uri: Uri = Uri()) : Screen() {
                    override val group = 1
                }
            }
            """
        )

        ui.processSuccessfully()
        ui.compile()
        assertTrue("copy(uri = it)" in ui.generatedSources.single().readText())
    }

    private fun fixture(vararg dependencies: File) =
        KspFixture(temporary, ScreenProcessor(), *dependencies)

    private fun screens() = fixture().apply {
        source("Uri.kt", "package android.net\nclass Uri")
        source("ComponentContext.kt", "package com.arkivanov.decompose\ninterface ComponentContext")
        source("Inject.kt", "package javax.inject\nannotation class Inject")
        source(
            "Assisted.kt",
            """
            package dagger.assisted
            @Target(AnnotationTarget.VALUE_PARAMETER) annotation class Assisted
            annotation class AssistedInject
            annotation class AssistedFactory
            """
        )
        source(
            "Screen.kt",
            """
            package $navigation
            typealias Uri = android.net.Uri

            interface ScreenComponent { val screen: Screen }

            interface ScreenHost {
                fun navigateBack()
                fun navigateTo(screen: Screen)
                fun replaceTo(screen: Screen)
            }

            sealed class Screen {
                open val group: Int? = null
                val replaceOnNavigate = false
                object Main : Screen()
                data class Merge(val uri: String = "", val uris: List<Uri>? = null) : Screen() {
                    override val group = 1
                }
                object Tools : Screen() {
                    override val group = 1
                    data class Crop(val uri: Uri? = null) : Screen() {
                        override val group = 1
                    }
                }
            }
            """
        )
    }

    private val navigation = "com.t8rin.imagetoolbox.core.ui.utils.navigation"
    private val presentation = "com.t8rin.imagetoolbox.feature.root.presentation"
}