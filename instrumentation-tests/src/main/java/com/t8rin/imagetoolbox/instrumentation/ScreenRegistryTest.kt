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

package com.t8rin.imagetoolbox.instrumentation

import android.net.Uri
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.internal.runner.ClassPathScanner
import androidx.test.platform.app.InstrumentationRegistry
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.router.stack.replaceCurrent
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenRegistryEntryPoint
import com.t8rin.imagetoolbox.core.ui.utils.navigation.assistantContext
import com.t8rin.imagetoolbox.feature.assistant.di.AssistantEntryPoint
import com.t8rin.imagetoolbox.feature.assistant.presentation.AssistantScreen
import com.t8rin.imagetoolbox.feature.crop.presentation.CropScreen
import com.t8rin.imagetoolbox.feature.easter_egg.presentation.EasterEggScreen
import com.t8rin.imagetoolbox.feature.filters.presentation.FilterScreen
import com.t8rin.imagetoolbox.feature.gif_tools.presentation.GifToolsScreen
import com.t8rin.imagetoolbox.feature.help.presentation.HelpScreen
import com.t8rin.imagetoolbox.feature.libraries_info.presentation.LibrariesInfoScreen
import com.t8rin.imagetoolbox.feature.main.presentation.MainScreen
import com.t8rin.imagetoolbox.feature.media_picker.presentation.GalleryScreen
import com.t8rin.imagetoolbox.feature.mesh_gradients.presentation.MeshGradientsScreen
import com.t8rin.imagetoolbox.feature.screenshot_framing.presentation.ScreenshotFramingScreen
import com.t8rin.imagetoolbox.feature.screenshot_framing.presentation.screenLogic.ScreenshotFramingComponent
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsCategoryScreen
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsScreen
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.ThemeEditorScreen
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.ArcadeStatisticsScreen
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.StorageUsageScreen
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.UsageStatisticsScreen
import com.t8rin.imagetoolbox.feature.video_tools.presentation.VideoToolsScreen
import com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.screenLogic.PreviewVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.trim.screenLogic.TrimVideoToolComponent
import com.t8rin.imagetoolbox.library_details.presentation.LibraryDetailsScreen
import com.t8rin.imagetoolbox.presentation.app_logs.AppLogsScreen
import com.t8rin.imagetoolbox.texture_generation.presentation.TextureGenerationScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class ScreenRegistryTest {

    private val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
    private val screenRegistry = targetContext.entryPoint<ScreenRegistryEntryPoint>().screenRegistry

    @Test
    fun catalogReusesRegistryListsAndRestoresEveryToolWithItsKey() {
        val entries = Screen.entries
        assertSame(screenRegistry.entries, entries)
        assertSame(screenRegistry.typedEntries, Screen.typedEntries)

        val restored = roundTrip(entries)
        assertEquals(entries, restored)
        assertEquals(entries.map { it.id }, restored.map { it.id }.distinct())
        assertEquals(entries.map { it.simpleName }, restored.map { it.simpleName }.distinct())
    }

    @Test
    fun helpTipsKeepTheirRegisteredDestinations() {
        val help = targetContext.entryPoint<AssistantEntryPoint>().helpRepository

        fun assertLink(tipId: String, id: Int, simpleName: String) {
            val screen = Screen.entries.single { it.id == id }
            assertEquals(tipId, simpleName, screen.simpleName)
            assertEquals(tipId, screen, help.getTip(tipId)?.deepLink)
        }

        assertLink("screenshot-framing", 83, "Screenshot_Framing")
        assertLink("code-preview", 80, "Code_Preview")
        assertLink("color-tools", 30, "Color_Tools")
        assertLink("emoji-kitchen", 84, "Emoji_Kitchen")
        assertLink("fractal-generation", 82, "Fractal_Generation")
        assertLink("color-library-search", 43, "ColorLibrary")
        assertLink("shader-studio", 68, "Shader_Studio")
        assertLink("noise-generation", 32, "Noise_Generation")
        assertLink("wallpaper-export", 40, "Wallpapers_Export")
    }

    @Test
    fun helpStartsWithGeneralGuidesAndPrioritizesWorkflows() {
        val help = targetContext.entryPoint<AssistantEntryPoint>().helpRepository
        val gettingStarted = help.getTipsForCategory(HelpCategory.GettingStarted)
        assertEquals(
            listOf("choose-tool", "tool-shortcuts", "import-save-share"),
            gettingStarted.take(3).map { it.id }
        )

        val gif = GifToolsScreen()
        val imageToGif = GifToolsScreen(type = GifToolsScreen.Type.ImageToGif())
        assertEquals("gif-workflow", help.tips.first { it.deepLink == gif }.id)
        assertEquals("gif-from-images", help.tips.first { it.deepLink == imageToGif }.id)
    }

    @Test
    fun helpContributorsKeepUniqueIdsAndDestinationArguments() {
        val tips = targetContext.entryPoint<AssistantEntryPoint>().helpRepository.tips
        assertEquals(tips.size, tips.distinctBy { it.id }.size)

        val expected = mapOf(
            "gif-workflow" to GifToolsScreen(),
            "logs-feedback" to AppLogsScreen,
            "gif-extract-frames" to GifToolsScreen(type = GifToolsScreen.Type.GifToImage()),
            "format-gif" to GifToolsScreen(),
            "video-trim" to VideoToolsScreen.Trim(),
            "filter-hdr" to FilterScreen(FilterScreen.Type.Basic(filterKey = "hdr")),
            "texture-Maze" to TextureGenerationScreen(preset = "Maze"),
            "model-RIFE" to GifToolsScreen(type = GifToolsScreen.Type.ImageToGif())
        )
        val selected = tips.filter { it.id in expected }
        assertEquals(expected, selected.associate { it.id to it.deepLink })

        val links = tips.mapNotNull { it.deepLink }
        assertEquals(links, roundTrip(links))
    }

    @Test
    fun registeredScreensCreateTheirComponentsAndAssistantContexts() {
        val host = Host()
        val screens = screenRegistry.entries + listOfNotNull(
            MainScreen,
            SettingsScreen(),
            SettingsCategoryScreen(SettingsGroup.PrimaryCustomization.id),
            LibraryDetailsScreen("Toolbox", "Test library", null),
            LibrariesInfoScreen,
            AppLogsScreen,
            HelpScreen(),
            AssistantScreen(),
            UsageStatisticsScreen,
            StorageUsageScreen,
            ArcadeStatisticsScreen,
            ThemeEditorScreen(),
            EasterEggScreen,
            MeshGradientsScreen,
            GalleryScreen.takeUnless { it in screenRegistry.entries }
        )

        val app = targetContext.applicationInfo
        val routes = ClassPathScanner(listOf(app.sourceDir) + app.splitSourceDirs.orEmpty())
            .getClassPathEntries { name ->
                name.startsWith("com.t8rin.imagetoolbox.") && name.substringBefore('$').endsWith("Screen")
            }
            .mapNotNullTo(mutableSetOf()) { name ->
                val type = Class.forName(name, false, targetContext.classLoader)
                type.takeIf { it.superclass == Screen.Tool::class.java || it.superclass == Screen.Page::class.java }
            }
        assertEquals(routes, screens.mapTo(mutableSetOf()) { it.javaClass })

        screens.forEach { screen ->
            withComponentContext { context ->
                val child = screenRegistry.createChild(screen, host, context)
                assertEquals(screen.simpleName, screen, child.screen)
                val source = if (screen is SettingsCategoryScreen) SettingsScreen() else screen
                assertEquals(
                    screen.simpleName,
                    source.simpleName,
                    child.assistantContext().source?.simpleName
                )
            }
        }
    }

    @Test
    fun childNavigationStaysInTheStackThatCreatedIt() = withComponentContext { context ->
        fun stack(host: Host, key: String) = context.childStack(
            source = host.navigation,
            initialStack = { listOf(MainScreen) },
            saveStack = screenRegistry::saveStack,
            restoreStack = screenRegistry::restoreStack,
            key = key,
            childFactory = { screen, childContext ->
                screenRegistry.createChild(screen, host, childContext)
            }
        )

        val first = stack(Host(), "first")
        val host = Host()
        val second = stack(host, "second")
        host.navigateToNew(ScreenshotFramingScreen())
        val framing = second.value.active.instance as ScreenshotFramingComponent
        framing.onNavigate(VideoToolsScreen.Trim())
        val trim = second.value.active.instance as TrimVideoToolComponent
        trim.onNavigate(VideoToolsScreen.Preview())
        assertEquals(
            listOf(MainScreen, ScreenshotFramingScreen(), VideoToolsScreen.Preview()),
            second.value.items.map { it.configuration }
        )

        val preview = second.value.active.instance as PreviewVideoToolComponent
        preview.onGoBack()
        assertSame(framing, second.value.active.instance)
        framing.onGoBack()
        assertEquals(listOf(MainScreen), second.value.items.map { it.configuration })
        assertEquals(listOf(MainScreen), first.value.items.map { it.configuration })
    }

    @Test
    fun stackRestoresModesAndAssistantSourcesWithSelectedUris() {
        val uri = "content://images/screenshots/1".toUri()
        val framing = ScreenshotFramingScreen(listOf(uri))
        val entry = screenRegistry.entries.single { it is ScreenshotFramingScreen }
        assertEquals(framing, screenRegistry.withInput(entry, listOf(uri)))

        val filter = FilterScreen(FilterScreen.Type.Basic(listOf(uri), filterKey = "opacity"))
        val stack = listOf(
            MainScreen,
            filter,
            AssistantScreen(filter.assistantContext(listOf(uri))),
            framing,
            AssistantScreen(framing.assistantContext(listOf(uri))),
            AssistantScreen(CropScreen(uri).assistantContext())
        )
        assertEquals(stack, roundTrip(stack))
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun roundTrip(stack: List<Screen>): List<Screen> {
        val serializer = SerializableContainer.serializer()
        val output = ByteArrayOutputStream()
        Json.encodeToStream(serializer, screenRegistry.saveStack(stack), output)
        val state = Json.decodeFromStream(serializer, output.toByteArray().inputStream())
        return screenRegistry.restoreStack(state)
    }

    private fun withComponentContext(
        block: (ComponentContext) -> Unit
    ) = runBlocking(Dispatchers.Main) {
        val lifecycle = LifecycleRegistry()
        lifecycle.create()
        try {
            block(DefaultComponentContext(lifecycle))
        } finally {
            lifecycle.destroy()
        }
    }

    private class Host : ScreenHost {
        val navigation = StackNavigation<Screen>()
        override val isUpdateAvailable = MutableValue(false)
        override val onTryGetUpdate: (Boolean) -> Unit = {}

        override fun updateUris(uris: List<Uri>) = Unit
        override fun navigateTo(screen: Screen) = navigation.pushNew(screen)
        override fun navigateToNew(screen: Screen) = navigation.pushNew(screen)
        override fun replaceTo(screen: Screen) = navigation.replaceCurrent(screen)
        override fun navigateBack() = navigation.pop()
    }
}