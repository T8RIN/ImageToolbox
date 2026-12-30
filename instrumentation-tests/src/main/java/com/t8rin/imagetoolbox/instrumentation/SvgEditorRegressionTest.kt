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

import android.graphics.Color
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.request.Options
import coil3.request.allowHardware
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.t8rin.imagetoolbox.core.data.coil.SvgFetcher
import com.t8rin.imagetoolbox.core.data.saving.io.UriWriteable
import com.t8rin.imagetoolbox.core.data.testImageGetter
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.editor.screenLogic.SvgEditorComponent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SvgEditorRegressionTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val unusedShareProvider = testProxy<ShareProvider> { name, _ -> error(name) }

    @Test
    fun onlySvgRootsAreMappedToTheSvgFetcher() {
        val options = Options(context)
        listOf(
            "<html><svg/></html>",
            "<!-- <svg/> --><rss/>",
            "<svg-icon/>",
            "<svg xmlns='urn:other'/>",
            "content://files/image.svg"
        ).forEach { assertNull(it, SvgFetcher.mapper.map(it, options)) }

        val svg =
            "<?xml version='1.0'?><!-- prolog --><v:svg xmlns:v='http://www.w3.org/2000/svg'/>"
        assertEquals(svg, SvgFetcher.mapper.map(svg, options)?.text)
        assertEquals("<svg/>", SvgFetcher.mapper.map("<svg/>", options)?.text)
    }

    @Test
    fun creatingAnSvgStartsAnEditableDocumentWithItsOwnHistory() = runBlocking {
        withEditor { component ->
            assertFalse(component.hasDocument)
            assertEquals("", component.source)
            assertNull(component.previewBitmap)
            assertNull(component.previewError)
            assertFalse(component.canSave)
            assertFalse(component.canUndo)
            assertFalse(component.haveChanges)

            withContext(Dispatchers.Main) { component.createSvg() }
            await { component.previewBitmap != null || component.previewError != null }
            assertNull(component.previewError)
            assertTrue(component.hasDocument)
            assertTrue(component.canSave)
            assertFalse(component.haveChanges)
            assertFalse(component.canUndo)
            val initial = component.source
            val edited = "$initial\n<!-- edit -->"
            withContext(Dispatchers.Main) { component.updateSource(edited) }
            assertTrue(component.haveChanges)
            assertTrue(component.canUndo)

            withContext(Dispatchers.Main) { component.undo() }
            assertEquals(initial, component.source)
            assertFalse(component.haveChanges)
            assertTrue(component.canRedo)
            withContext(Dispatchers.Main) { component.redo() }
            assertEquals(edited, component.source)
            assertTrue(component.haveChanges)

            withContext(Dispatchers.Main) { component.updateSource("<svg") }
            await { component.previewError != null }
            withContext(Dispatchers.Main) {
                component.createSvg()
                assertNull(component.previewError)
                assertFalse(component.canUndo)
            }
        }
    }

    @Test
    fun correctedSourceUpdatesPreviewAndSavesAsSvg() = runBlocking {
        val input = File.createTempFile("svg-editor-input", ".svg", context.cacheDir)
        val output = File.createTempFile("svg-editor-output", ".svg", context.cacheDir)
        val cached = File.createTempFile("svg-editor-cache", ".svg", context.cacheDir)
        fun uri(file: File) = FileProvider.getUriForFile(
            context, context.getString(R.string.file_provider), file
        )

        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 16 16">
                <defs><rect id="ё" width="16" height="16" fill="#ff0000"/></defs>
                <use xlink:href="#&#x451;"/>
            </svg>
        """.trimIndent()
        val original = "<?xml version='1.0' encoding='UTF-16'?>\n<!-- ${"x".repeat(1200)} -->\n$svg"
        input.writeText(original, Charsets.UTF_16)
        val shared = CompletableDeferred<Pair<String, ByteArray>>()
        val shareProvider = object : ShareProvider by unusedShareProvider {
            override suspend fun cacheByteArray(byteArray: ByteArray, filename: String): String {
                assertEquals(input.name, filename)
                cached.writeBytes(byteArray)
                return uri(cached).toString()
            }

            override suspend fun shareByteArray(
                byteArray: ByteArray,
                filename: String,
                onComplete: () -> Unit
            ) {
                shared.complete(filename to byteArray)
                onComplete()
            }
        }
        try {
            withEditor(uri(input), shareProvider) { component ->
                suspend fun checkPreview(color: Int) {
                    await {
                        val bitmap = component.previewBitmap
                        bitmap?.getPixel(bitmap.width / 2, bitmap.height / 2) == color
                    }
                    assertNull(component.previewError)
                }

                checkPreview(Color.RED)
                assertEquals(original, component.source)
                assertEquals(input.name, component.filename)
                assertFalse(component.haveChanges)

                val edited = original.replace("#ff0000", "#0000ff")
                withContext(Dispatchers.Main) { component.updateSource(edited) }
                checkPreview(Color.BLUE)
                assertTrue(component.haveChanges)

                val incomplete = edited.removeSuffix("</svg>")
                withContext(Dispatchers.Main) { component.updateSource(incomplete) }
                await { component.previewError != null }
                assertNull(component.previewBitmap)
                assertEquals(incomplete, component.source)

                withContext(Dispatchers.Main) {
                    val previousError = component.previewError
                    component.updateSource(original)
                    assertEquals(previousError, component.previewError)
                    component.updateSource(edited)
                    assertEquals(previousError, component.previewError)
                }
                checkPreview(Color.BLUE)
                withContext(Dispatchers.Main) { component.shareSvg() }
                await { shared.isCompleted && !component.isSaving }
                val [filename, bytes] = shared.await()
                assertEquals(input.name, filename)
                assertArrayEquals(edited.toByteArray(Charsets.UTF_16), bytes)
                assertTrue(component.haveChanges)

                val editUri = CompletableDeferred<Uri>()
                withContext(Dispatchers.Main) { component.cacheSvg { editUri.complete(it) } }
                await { editUri.isCompleted && !component.isSaving }
                assertEquals(uri(cached), editUri.await())
                assertArrayEquals(edited.toByteArray(Charsets.UTF_16), cached.readBytes())
                assertTrue(component.haveChanges)

                withContext(Dispatchers.Main) { component.saveSvg(uri(output)) }
                await { !component.isSaving }
                assertFalse(component.haveChanges)
                assertEquals(edited, output.readText(Charsets.UTF_16))
                assertEquals(original, input.readText(Charsets.UTF_16))

                withContext(Dispatchers.Main) { component.updateSource(svg) }
                checkPreview(Color.RED)
            }
        } finally {
            input.delete()
            output.delete()
            cached.delete()
        }
    }

    private suspend fun withEditor(
        initialUri: Uri? = null,
        shareProvider: ShareProvider = unusedShareProvider,
        action: suspend (SvgEditorComponent) -> Unit
    ) {
        val unused = testProxy<FileController> { name, _ -> error(name) }
        val files = object : FileController by unused {
            override suspend fun readBytes(uri: String): ByteArray =
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() }
                    ?: ByteArray(0)

            override suspend fun writeBytes(
                uri: String,
                block: suspend (Writeable) -> Unit
            ): SaveResult {
                block(UriWriteable(Uri.parse(uri), context))
                return SaveResult.Success(savingPath = uri)
            }
        }
        val lifecycle = LifecycleRegistry()
        val loader = ImageLoader.Builder(context)
            .components { add(SvgFetcher) }
            .allowHardware(false)
            .build()
        val testScope = currentCoroutineContext()
        val imageGetter = testImageGetter(
            context = context,
            imageLoader = loader,
            appScope = object : AppScope {
                override val coroutineContext = testScope
            },
            dispatchers = TestDispatchers
        )
        try {
            val component = withContext(Dispatchers.Main) {
                lifecycle.resume()
                SvgEditorComponent(
                    DefaultComponentContext(lifecycle),
                    SvgToolsScreen.Editor(initialUri),
                    {},
                    {},
                    files,
                    imageGetter,
                    shareProvider,
                    TestDispatchers
                )
            }

            action(component)
        } finally {
            withContext(Dispatchers.Main) { lifecycle.destroy() }
            loader.shutdown()
        }
    }
}
