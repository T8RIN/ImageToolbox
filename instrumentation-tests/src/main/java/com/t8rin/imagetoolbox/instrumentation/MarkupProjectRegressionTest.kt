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

import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import com.t8rin.imagetoolbox.core.data.di.JsonModule
import com.t8rin.imagetoolbox.core.data.json.MoshiParser
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.markup_layers.data.AndroidMarkupLayersApplier
import com.t8rin.imagetoolbox.feature.markup_layers.data.project.MarkupMapper
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.LayersRenderer
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupProjectResult
import com.t8rin.imagetoolbox.feature.markup_layers.domain.ProjectBackground
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MarkupProjectRegressionTest {

    @get:Rule
    val temporary = TemporaryFolder()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val imageLoader = ImageLoader.Builder(context).build()
    private val isolatedContext = object : ContextWrapper(context) {
        override fun getFilesDir(): File = temporary.root
    }
    private val applier = AndroidMarkupLayersApplier(
        context = isolatedContext,
        dispatchersHolder = TestDispatchers,
        mapper = MarkupMapper(testProxy<SettingsManager> { name, _ -> error(name) }),
        renderer = LayersRenderer(isolatedContext, imageLoader, TestDispatchers),
        jsonParser = MoshiParser(JsonModule.moshi())
    )

    @After
    fun tearDown() = imageLoader.shutdown()

    @Test
    fun opens420ArchiveWithItsEmbeddedBackgroundAndTextLayer() = runBlocking {
        val archive = temporary.newFile("markup-4.2.0.itp")
        val bitmap = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
            setPixel(3, 2, Color.TRANSPARENT)
        }
        try {
            archive.outputStream().createZip { zip ->
                zip.putEntry("project.json") { it.write(projectJson().toByteArray()) }
                zip.putEntry("assets/background.png") {
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            val result = applier.openProject(archive.toUri().toString())
            assertTrue(result.toString(), result is MarkupProjectResult.Success)
            val project = (result as MarkupProjectResult.Success).project
            val background = project.background as ProjectBackground.Image
            val restored = checkNotNull(
                context.contentResolver.openInputStream(background.uri.toUri())?.use {
                    BitmapFactory.decodeStream(it)
                }
            )
            try {
                assertTrue(bitmap.sameAs(restored))
            } finally {
                restored.recycle()
            }

            assertEquals(2, project.layers.size)
            val (backgroundLayer, textLayer) = project.layers
            assertTrue(backgroundLayer.isBackground && backgroundLayer.isLocked)
            assertEquals(background.uri, (backgroundLayer.type as LayerType.Picture.Image).imageData.toString())
            assertEquals("Photo caption", (textLayer.type as LayerType.Text).text)
            assertEquals(15f, textLayer.position.rotation, 0f)
            assertEquals(0.75f, textLayer.position.alpha, 0f)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun reportsInvalidProjectDataInsideAValidZip() = runBlocking {
        val archive = temporary.newFile("invalid.itp")
        archive.outputStream().createZip { zip ->
            zip.putEntry("project.json") { it.write("{}".toByteArray()) }
        }

        val result = applier.openProject(archive.toUri().toString())
        assertTrue(result.toString(), result is MarkupProjectResult.Error.InvalidProjectFile)
    }

    @Test
    fun reportsUnsupportedProjectVersion() = runBlocking {
        val archive = temporary.newFile("newer.itp")
        archive.outputStream().createZip { zip ->
            zip.putEntry("project.json") { it.write(projectJson(version = 99).toByteArray()) }
        }

        val result = applier.openProject(archive.toUri().toString())
        assertTrue(result.toString(), result is MarkupProjectResult.Error.UnsupportedVersion)
        assertEquals(99, (result as MarkupProjectResult.Error.UnsupportedVersion).version)
    }

    private companion object {
        fun projectJson(version: Int = 1) = """
            {"version":$version,"background":{"type":"Image","assetPath":"assets/background.png"},
             "layers":[{"type":"Text","text":{
                 "color":-1,"size":18,"backgroundColor":0,"text":"Photo caption",
                 "decorations":[],"alignment":"Center"
             },"position":{
                 "scale":1,"rotation":15,"offsetX":0,"offsetY":0,"alpha":0.75,
                 "canvasWidth":4,"canvasHeight":3,"coerceToBounds":true,"isVisible":true
             }}],"lastLayers":[],"undoneLayers":[]}
        """.trimIndent()
    }
}