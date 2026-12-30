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

@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")

package com.t8rin.imagetoolbox.instrumentation

import android.net.Uri
import android.os.Looper
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.model.FileSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgOptimizerParams
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgPlugin
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.SvgPluginParam
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.screenLogic.SvgOptimizerComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SvgOptimizerRegressionTest {

    private val input = """
        <?xml version="1.0" encoding="UTF-16"?>
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16">
            <metadata>Описание</metadata>
            <rect width="16" height="16" fill="#ff0000"/>
        </svg>
    """.trimIndent()

    @Test
    fun optimizerRestoresOptionsAndSelection() = runBlocking {
        val first = Uri.parse("file:///first.svg")
        val second = Uri.parse("file:///second.svg")
        withOptimizer(listOf(first)) { component, saved ->
            val defaults = component.params
            val custom = defaults.copy(
                plugins = defaults.plugins - SvgPlugin.RemoveMetadata,
                pretty = true,
                crlf = true,
                finalNewline = true,
                indent = 2
            )
            withContext(Dispatchers.Main) {
                component.updateParams(custom)
                component.addUris(listOf(second, first))
                component.removeUri(first)
                component.undo()
                assertEquals(listOf(first, second), component.uris)
                component.undo()
                assertEquals(listOf(first), component.uris)
                component.undo()
                assertEquals(defaults, component.params)
                component.redo()
                assertEquals(custom, component.params)
                component.save(null)
            }
            await { !component.isSaving }
            assertEquals("first.svg", saved.single().filename)
            val text = saved.single().data.decodeToString()
            assertTrue(text.contains("\r\n  <metadata>\r\n    Описание\r\n  </metadata>"))
            assertTrue(text.endsWith("\r\n"))
            assertFalse(component.haveChanges)
        }
    }

    @Test
    fun batchOptimizationContinuesAfterInvalidSvg() = runBlocking {
        val inputs = listOf("first", "invalid", "last").map { Uri.parse("file:///$it.svg") }
        withOptimizer(inputs) { component, saved ->
            withContext(Dispatchers.Main) { component.save(null) }
            await { !component.isSaving }
            assertEquals(3, component.done)
            assertEquals(listOf("first.svg", "last.svg"), saved.map { it.filename })
            saved.forEach {
                val svg = it.data.decodeToString()
                assertFalse(svg.contains("metadata"))
                assertTrue(svg.contains("<path"))
            }
        }
    }

    @Test
    fun pluginOptionsAndDataUriOutputAreApplied() {
        val params = SvgOptimizerParams.Default.copy(
            plugins = setOf(SvgPlugin.AddAttributesToSVGElement, SvgPlugin.AddClassesToSVGElement)
        )
        assertFalse(params.isValid)
        val configured = params
            .withParam(SvgPlugin.AddAttributesToSVGElement, SvgPluginParam.Attributes, "role=img")
            .withParam(SvgPlugin.AddClassesToSVGElement, SvgPluginParam.ClassNames, "first, second")
        assertTrue(configured.isValid)
        val text = configured.optimizeSvg("<svg/>", "test.svg")
        assertTrue(text.contains("role=\"img\""))
        assertTrue(text.contains("class=\"first second\""))
        val encoded = configured.copy(output = SvgOptimizerParams.Output.Encoded)
        assertTrue(encoded.encode(text).decodeToString().startsWith("data:image/svg+xml,%3Csvg"))
        assertEquals("txt", encoded.output.extension)
    }

    private suspend fun withOptimizer(
        uris: List<Uri>,
        action: suspend (SvgOptimizerComponent, List<FileSaveTarget>) -> Unit
    ) {
        val saved = mutableListOf<FileSaveTarget>()
        val files = testProxy<FileController> { method, args ->
            when (method) {
                "readBytes" -> if (args.first().toString().endsWith("invalid.svg")) {
                    "<html/>".encodeToByteArray()
                } else input.toByteArray(Charsets.UTF_16)

                "save" -> {
                    assertFalse(Looper.getMainLooper().isCurrentThread)
                    saved.add(args.first() as FileSaveTarget)
                    SaveResult.Success(savingPath = "")
                }

                else -> error(method)
            }
        }
        val names = testProxy<FilenameCreator> { method, args ->
            when (method) {
                "getFilename" -> args.first().toString().substringAfterLast('/')
                "constructImageFilename" -> (args.first() as ImageSaveTarget)
                    .originalUri.substringAfterLast('/')

                else -> error(method)
            }
        }
        val lifecycle = LifecycleRegistry()
        try {
            val component = withContext(Dispatchers.Main) {
                lifecycle.resume()
                SvgOptimizerComponent(
                    DefaultComponentContext(lifecycle),
                    SvgToolsScreen.Optimizer(uris),
                    {},
                    {},
                    files,
                    names,
                    testProxy<ShareProvider> { name, _ -> error(name) },
                    TestDispatchers
                )
            }
            action(component, saved)
        } finally {
            withContext(Dispatchers.Main) { lifecycle.destroy() }
        }
    }
}