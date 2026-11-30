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

import android.graphics.Color
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.request.allowHardware
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.t8rin.imagetoolbox.core.data.coil.SvgFetcher
import com.t8rin.imagetoolbox.core.data.saving.io.UriWriteable
import com.t8rin.imagetoolbox.core.data.testImageGetter
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.svg_editor.presentation.screenLogic.SvgEditorComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SvgEditorRegressionTest {

    @Test
    fun correctedSourceUpdatesPreviewAndSavesAsSvg() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val input = File.createTempFile("svg-editor-input", ".svg", context.cacheDir)
        val output = File.createTempFile("svg-editor-output", ".svg", context.cacheDir)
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
        val imageGetter = testImageGetter(
            context = context,
            imageLoader = loader,
            appScope = object : AppScope {
                override val coroutineContext = this@runBlocking.coroutineContext
            },
            dispatchers = TestDispatchers
        )
        try {
            val component = withContext(Dispatchers.Main) {
                lifecycle.resume()
                SvgEditorComponent(
                    DefaultComponentContext(lifecycle),
                    uri(input),
                    {},
                    files,
                    imageGetter,
                    TestDispatchers
                )
            }

            suspend fun checkPreview(color: Int) {
                await {
                    val bitmap = component.previewBitmap
                    component.previewError != null ||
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

            withContext(Dispatchers.Main) { component.updateSource(edited) }
            checkPreview(Color.BLUE)
            withContext(Dispatchers.Main) { component.saveSvg(uri(output)) }
            await { !component.isSaving }
            assertFalse(component.haveChanges)
            assertEquals(edited, output.readText(Charsets.UTF_16))
            assertEquals(original, input.readText(Charsets.UTF_16))

            withContext(Dispatchers.Main) { component.updateSource(svg) }
            checkPreview(Color.RED)
        } finally {
            withContext(Dispatchers.Main) { lifecycle.destroy() }
            loader.shutdown()
            input.delete()
            output.delete()
        }
    }
}