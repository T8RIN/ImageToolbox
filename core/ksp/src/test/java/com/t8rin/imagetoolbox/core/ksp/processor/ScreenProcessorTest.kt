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
import java.net.URLClassLoader

class ScreenProcessorTest {

    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun `features register nested tools and pages from a compiled API`() {
        val ui = screens()
        ui.processSuccessfully()
        ui.compile()
        assertTrue(ui.generatedSources.isEmpty())

        val api = fixture(ui.classes)
        api.source(
            "Routes.kt",
            """
            package routes

            import $navigation.Screen
            import $navigation.Uri
            import kotlinx.serialization.KSerializer
            import kotlinx.serialization.Serializable

            typealias CropRoute = ToolsScreen.Crop
            typealias Navigate<T> = (T) -> Unit

            @Serializable
            data object MainScreen : Screen.Page() {
                fun serializer() = KSerializer<MainScreen>()
            }

            @Serializable
            data class AssistantScreen(val uri: Uri) : Screen.Page() {
                companion object {
                    fun serializer() = KSerializer<AssistantScreen>()
                }
            }

            @Serializable
            data class MergeScreen(val uri: String = "", val uris: List<Uri>? = null) : Screen.Tool() {
                companion object {
                    fun serializer() = KSerializer<MergeScreen>()
                }
            }

            @Serializable
            data object ToolsScreen : Screen.Tool() {
                fun serializer() = KSerializer<ToolsScreen>()

                @Serializable
                data class Crop(val uri: Uri? = null) : Screen.Tool() {
                    override val replaceOnNavigate get() = true

                    companion object {
                        fun serializer() = KSerializer<Crop>()
                    }
                }
            }
            """
        )
        api.compile()

        val feature = fixture(ui.classes, api.classes)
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

            class AssistantComponent @AssistedInject constructor(
                @Assisted override val screen: routes.AssistantScreen
            ) : ScreenComponent

            class Main @AssistedInject constructor(
                @Assisted val host: ScreenHost
            ) : ScreenComponent {
                override val screen get() = routes.MainScreen
            }

            class Merge @AssistedInject constructor(
                @Assisted override val screen: routes.MergeScreen,
                @Assisted val host: ScreenHost
            ) : ScreenComponent

            class Hub @AssistedInject constructor(
                @Assisted val componentContext: ComponentContext,
                val dependency: String
            ) : ScreenComponent {
                override val screen get() = routes.ToolsScreen
            }

            typealias Back = () -> Unit

            class Editor @AssistedInject constructor(
                @Assisted val open: routes.Navigate<Screen>,
                @Assisted val context: ComponentContext,
                @Assisted val route: routes.CropRoute,
                @Assisted val close: Back,
                @Assisted val owner: ScreenHost
            ) : ScreenComponent {
                override val screen get() = route
            }

            class Sheet @AssistedInject constructor()
            """
        )
        feature.processSuccessfully()
        val factories = feature.generatedSources.associateBy { it.name }
        assertEquals(
            setOf(
                "AssistantScreenFactory.kt",
                "MainScreenFactory.kt",
                "MergeScreenFactory.kt",
                "ToolsScreenFactory.kt",
                "ToolsScreen_CropFactory.kt"
            ),
            factories.keys
        )
        val assistant = factories.getValue("AssistantScreenFactory.kt").readText()
        assertFalse("override val entry" in assistant)
        assertFalse("override fun withInput" in assistant)
        assertTrue("builder.subclass(routes.AssistantScreen::class, routes.AssistantScreen.serializer())" in assistant)
        val main = factories.getValue("MainScreenFactory.kt").readText()
        assertFalse("override val entry" in main)
        assertTrue("@dagger.multibindings.ClassKey(routes.MainScreen::class)" in main)
        assertTrue("`host` = host" in main)
        val merge = factories.getValue("MergeScreenFactory.kt").readText()
        assertTrue("`screen`: routes.MergeScreen" in merge)
        assertTrue("copy(uris = uris)" in merge)
        val hub = factories.getValue("ToolsScreenFactory.kt").readText()
        assertTrue("@dagger.assisted.AssistedFactory" in hub)
        assertTrue("override val entry: Screen get() = routes.ToolsScreen" in hub)
        assertFalse("dependency:" in hub)

        feature.source(
            "Check.kt",
            """
            package sample

            import android.net.Uri
            import com.arkivanov.decompose.ComponentContext
            import $navigation.Screen
            import $navigation.ScreenHost
            import routes.factories.ToolsScreen_CropFactory
            import routes.factories.ToolsScreen_CropModule

            fun checkRegistration() {
                var created = 0
                val registration = ToolsScreen_CropModule.registration {
                    created++
                    ToolsScreen_CropFactory(::Editor)
                }

                val entry = checkNotNull(registration.entry)
                val uri = Uri()
                val crop = routes.ToolsScreen.Crop(uri)
                check(entry == routes.ToolsScreen.Crop())
                check(registration.withInput(crop, emptyList()) == crop)
                check(registration.withInput(entry, listOf(uri)) == crop)
                check(registration.withInput(entry, listOf(uri, uri)) == null)
                check(created == 0)

                val host = object : ScreenHost {
                    var back = false
                    var replacement: Screen? = null
                    override fun navigateBack() { back = true }
                    override fun navigateTo(screen: Screen) = error("Expected replaceTo")
                    override fun replaceTo(screen: Screen) { replacement = screen }
                }
                val context = object : ComponentContext {}
                val editor = registration.create(crop, host, context) as Editor
                check(created == 1)
                check(editor.screen === crop)
                check(editor.context === context)
                check(editor.owner === host)
                editor.open(routes.MainScreen)
                check(host.replacement == routes.MainScreen)
                editor.close()
                check(host.back)
            }
            """
        )
        feature.compile()
        val urls = arrayOf(ui.classes, api.classes, feature.classes).map { it.toURI().toURL() }.toTypedArray()
        URLClassLoader(urls, javaClass.classLoader).use { loader ->
            loader.loadClass("sample.CheckKt").getMethod("checkRegistration").invoke(null)
        }

        val consumer = fixture(ui.classes, api.classes, feature.classes)
        consumer.source(
            "AssistantEntryPoint.kt",
            """
            package app

            interface AssistantEntryPoint {
                val factory: routes.factories.AssistantScreenFactory
            }
            """
        )
        consumer.processSuccessfully()
        consumer.compile()
        assertTrue(consumer.generatedSources.isEmpty())
    }

    @Test
    fun `local tools register serializers and use independent packages for equal names`() {
        val feature = screens()
        feature.source("Tool.kt", tool)
        feature.source("Component.kt", component)
        feature.source(
            "OtherTool.kt",
            """
            package other

            import $navigation.Screen
            import $navigation.ScreenComponent
            import dagger.assisted.AssistedInject
            import kotlinx.serialization.Serializable

            @Serializable
            data object EditScreen : Screen.Tool() {
                fun serializer() = kotlinx.serialization.KSerializer<EditScreen>()
            }

            class AnotherComponent @AssistedInject constructor() : ScreenComponent {
                override val screen get() = EditScreen
            }
            """
        )
        feature.processSuccessfully()
        feature.compile()

        assertEquals(2, feature.generatedSources.size)
        assertTrue(feature.generatedSources.all { it.name == "EditScreenFactory.kt" })
        val local = feature.generatedSources.single { it.readText().startsWith("package sample.factories") }.readText()
        assertTrue("override val entry: Screen get() = sample.EditScreen()" in local)
        assertTrue("copy(uri = it)" in local)
        assertTrue("builder.subclass(sample.EditScreen::class, sample.EditScreen.serializer())" in local)
        assertTrue(feature.generatedSources.any { "ClassKey(other.EditScreen::class)" in it.readText() })
    }

    @Test
    fun `assisted parameter names do not select callback behavior`() {
        val feature = screens()
        feature.source("Tool.kt", tool)
        feature.source(
            "Component.kt",
            """
            package sample

            import $navigation.Screen
            import $navigation.ScreenComponent
            import dagger.assisted.Assisted
            import dagger.assisted.AssistedInject

            class Editor @AssistedInject constructor(
                @Assisted val onGoBack: (Screen) -> Unit,
                @Assisted val `return`: () -> Unit,
                @Assisted override val screen: EditScreen
            ) : ScreenComponent
            """
        )
        feature.processSuccessfully()
        feature.compile()
        val factory = feature.generatedSources.single().readText()
        assertTrue("`onGoBack` = if (screen.replaceOnNavigate) host::replaceTo else host::navigateTo" in factory)
        assertTrue("`return` = host::navigateBack" in factory)
    }

    @Test
    fun `unsupported assisted callbacks fail during processing`() {
        listOf("(EditScreen) -> Unit", "() -> Boolean", "(() -> Unit)?", "suspend () -> Unit").forEach { type ->
            val feature = screens()
            feature.source("Tool.kt", tool)
            feature.source(
                "Component.kt",
                component.replace("EditScreen", "EditScreen, @Assisted val onGoBack: $type")
            )
            feature.assertError("Unsupported @Assisted parameter onGoBack")
        }
    }

    @Test
    fun `two callbacks of the same type are ambiguous`() {
        val feature = screens()
        feature.source("Tool.kt", tool)
        feature.source(
            "Component.kt",
            component.replace(
                "EditScreen",
                "EditScreen, @Assisted val back: () -> Unit, @Assisted val cancel: () -> Unit"
            )
        )
        feature.assertError("Duplicate @Assisted parameter of type")
    }

    @Test
    fun `incremental changes keep the route paired with its component`() {
        val feature = screens()
        feature.source("Tool.kt", tool)
        feature.source("Component.kt", component)
        feature.processSuccessfully("Tool.kt", "Component.kt")

        feature.source("Unrelated.kt", "package sample\nclass Unrelated")
        feature.processSuccessfully("Unrelated.kt")

        feature.source("Tool.kt", tool.replace("val uri: Uri = Uri()", "val uris: List<Uri> = emptyList()"))
        feature.processSuccessfully("Tool.kt")
        assertTrue("copy(uris = uris)" in feature.generatedSources.single().readText())

        feature.source("Component.kt", component.replace("fun value() = 1", "fun value() = 2"))
        feature.processSuccessfully("Component.kt")
        assertTrue("copy(uris = uris)" in feature.generatedSources.single().readText())

        feature.removeSource("Component.kt")
        feature.assertError("Missing ScreenComponent for sample.EditScreen", "Component.kt")
    }

    @Test
    fun `local tool requires a component`() {
        val feature = screens()
        feature.source("Tool.kt", tool)
        feature.assertError("Missing ScreenComponent for sample.EditScreen")
    }

    @Test
    fun `missing component is reported for a nested local page`() {
        val feature = screens()
        feature.source(
            "Nested.kt",
            """
            package sample

            import $navigation.Screen
            import kotlinx.serialization.Serializable

            object Outer {
                object Inner {
                    @Serializable
                    data class Detail(val id: Int) : Screen.Page()
                }
            }
            """
        )
        feature.assertError("Missing ScreenComponent for sample.Outer.Inner.Detail")
    }

    @Test
    fun `local tool requires serialization`() {
        val feature = screens()
        feature.source("Tool.kt", tool.replace("@Serializable", ""))
        feature.source("Component.kt", component)
        feature.assertError("Missing @Serializable on EditScreen")
    }

    @Test
    fun `catalog entries can be created without an input`() {
        val feature = screens()
        feature.source("Tool.kt", tool.replace("val uri: Uri = Uri()", "val uri: Uri"))
        feature.source("Component.kt", component)
        feature.assertError("Screen.entries requires a default value for EditScreen.uri")
    }

    @Test
    fun `two components cannot register the same route`() {
        val feature = screens()
        feature.source("Tool.kt", tool)
        feature.source("Component.kt", component)
        feature.source("Duplicate.kt", component.replace("class Editor", "class Duplicate"))
        feature.assertError("Duplicate component for sample.EditScreen")
    }

    private val navigation = "com.t8rin.imagetoolbox.core.ui.utils.navigation"

    private val tool = """
        package sample

        import $navigation.Screen
        import kotlinx.serialization.Serializable

        typealias Uri = android.net.Uri

        @Serializable
        data class EditScreen(val uri: Uri = Uri()) : Screen.Tool() {
            companion object {
                fun serializer() = kotlinx.serialization.KSerializer<EditScreen>()
            }
        }
    """

    private val component = """
        package sample

        import $navigation.ScreenComponent
        import dagger.assisted.Assisted
        import dagger.assisted.AssistedInject

        class Editor @AssistedInject constructor(
            @Assisted override val screen: EditScreen
        ) : ScreenComponent {
            fun value() = 1
        }
    """

    private fun fixture(vararg dependencies: File) =
        KspFixture(temporary, ScreenProcessor(), *dependencies)

    private fun screens() = fixture().apply {
        source("Uri.kt", "package android.net\nclass Uri")
        source("ComponentContext.kt", "package com.arkivanov.decompose\ninterface ComponentContext")
        source("Provider.kt", "package javax.inject\nfun interface Provider<T> { fun get(): T }")
        source("Dagger.kt", "package dagger\nannotation class Module\nannotation class Provides")
        source("Hilt.kt", "package dagger.hilt\nannotation class InstallIn(val value: kotlin.reflect.KClass<*>)")
        source("Singleton.kt", "package dagger.hilt.components\ninterface SingletonComponent")
        source(
            "Bindings.kt",
            """
            package dagger.multibindings
            annotation class IntoMap
            annotation class ClassKey(val value: kotlin.reflect.KClass<*>)
            """
        )
        source(
            "Serialization.kt",
            """
            package kotlinx.serialization
            annotation class Serializable
            class KSerializer<T>
            """
        )
        source(
            "Serializers.kt",
            """
            package kotlinx.serialization.modules
            class PolymorphicModuleBuilder<T : Any> {
                fun <S : T> subclass(type: kotlin.reflect.KClass<S>, serializer: kotlinx.serialization.KSerializer<S>) {}
            }
            """
        )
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

            interface ScreenRegistration {
                val entry: Screen? get() = null
                fun withInput(screen: Screen, uris: List<Uri>): Screen? = null
                fun registerSerializers(builder: kotlinx.serialization.modules.PolymorphicModuleBuilder<Screen>) {}
                fun create(
                    screen: Screen,
                    host: ScreenHost,
                    componentContext: com.arkivanov.decompose.ComponentContext
                ): ScreenComponent
            }

            sealed class Screen {
                abstract class Tool : Screen()
                abstract class Page : Screen()
                open val replaceOnNavigate get() = false
            }
            """
        )
    }
}