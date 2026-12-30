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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.URLClassLoader

class HelpContributorProcessorTest {

    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun `only local contributors are bound to the Hilt set`() {
        val ui = fixture()
        ui.processSuccessfully()
        assertTrue(ui.generatedSources.isEmpty())
        ui.compile()

        val dependency = KspFixture(temporary, HelpContributorProcessor(), ui.classes)
        dependency.source("GifHelp.kt", contributor("Gif"))
        dependency.processSuccessfully()
        dependency.compile()

        val feature = KspFixture(temporary, HelpContributorProcessor(), ui.classes, dependency.classes)
        feature.source("CropHelp.kt", contributor("Crop"))
        feature.source("Other.kt", "package other\ninterface HelpContributor\nobject Other : HelpContributor")
        feature.processSuccessfully()
        val module = feature.generatedSources.single().readText()
        assertTrue("@dagger.Module" in module)
        assertTrue("@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)" in module)
        assertTrue("@dagger.Provides" in module)
        assertTrue("@dagger.multibindings.IntoSet" in module)

        feature.source(
            "Check.kt",
            """
            package sample

            fun checkRegistration() {
                val contributor = CropHelpModule.contributor()
                check(contributor === CropHelp)
                check(contributor.tips() == listOf("Crop"))
            }
            """
        )
        feature.compile()
        val urls = arrayOf(ui.classes, dependency.classes, feature.classes).map { it.toURI().toURL() }.toTypedArray()
        URLClassLoader(urls, javaClass.classLoader).use { loader ->
            loader.loadClass("sample.CheckKt").getMethod("checkRegistration").invoke(null)
        }
    }

    @Test
    fun `incremental edits preserve unrelated registrations`() {
        val feature = fixture()
        feature.source("Crop.kt", contributor("Crop"))
        feature.source("Gif.kt", contributor("Gif"))
        feature.processSuccessfully("Crop.kt", "Gif.kt")
        feature.source("Crop.kt", contributor("Edit"))
        feature.processSuccessfully("Crop.kt")
        assertEquals(
            setOf("GifHelpModule.kt", "EditHelpModule.kt"),
            feature.generatedSources.map { it.name }.toSet()
        )
        feature.removeSource("Crop.kt")
        feature.processSuccessfully("Crop.kt")
        assertEquals("GifHelpModule.kt", feature.generatedSources.single().name)
    }

    @Test
    fun `contributors must be visible objects`() {
        for (invalid in listOf("private object", "class")) {
            val feature = fixture()
            feature.source("Crop.kt", contributor("Crop").replace("internal object", invalid))
            feature.assertError("HelpContributor requires a visible object")
        }
    }

    private val help = "com.t8rin.imagetoolbox.core.ui.utils.help"

    private fun contributor(name: String) = """
        package sample

        import $help.HelpContributor as Contributor

        internal object ${name}Help : Contributor {
            override fun tips() = listOf("$name")
        }
    """

    private fun fixture() = KspFixture(temporary, HelpContributorProcessor()).apply {
        source("Help.kt", "package $help\ninterface HelpContributor { fun tips(): List<String> }")
        source("Dagger.kt", "package dagger\nannotation class Module\nannotation class Provides")
        source("Hilt.kt", "package dagger.hilt\nannotation class InstallIn(val value: kotlin.reflect.KClass<*>)")
        source("Singleton.kt", "package dagger.hilt.components\ninterface SingletonComponent")
        source("Bindings.kt", "package dagger.multibindings\nannotation class IntoSet")
    }
}