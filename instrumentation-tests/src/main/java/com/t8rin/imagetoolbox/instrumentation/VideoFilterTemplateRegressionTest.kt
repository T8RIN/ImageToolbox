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

import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.data.testJsonParser
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.video_tools.data.decodeVideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.lookupTable
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.readLookupBitmap
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.readCubeLut
import com.t8rin.imagetoolbox.feature.video_tools.data.encodeVideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.data.readVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.data.writeVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream

class VideoFilterTemplateRegressionTest {

    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun allFilterParametersSurviveTemplateSerialization() {
        val parser = testJsonParser()
        val layers = VideoFilter.Type.entries.map { type ->
            val layer = type.newFilter()
            val editor = UiVideoFilter(layer)
            val number = editor.singleNumber ?: return@map layer
            val range = requireNotNull(editor.schema.parameters).controls.single().valueRange
            editor.withSingleNumber(if (number == range.start) range.endInclusive else range.start)
        }
        val library = VideoFilterLibrary(templates = mapOf("All" to layers))
        val json = requireNotNull(parser.encodeVideoFilterLibrary(library))
        val restored = requireNotNull(parser.decodeVideoFilterLibrary(json, strict = true))
        assertEquals(library, restored)
    }

    @Test
    fun customLookupRestoresTheSamePixelsFromTheSharedPng() = runBlocking(Dispatchers.IO) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val parser = testJsonParser()
        val source = temporary.newFile("source.webp")
        context.resources.openRawResource(R.drawable.lookup_amatorka).use { input ->
            source.outputStream().use { input.copyTo(it) }
        }
        val path = source.toUri().toString()
        val expected = path.readLookupBitmap().lookupTable()
        val layer = VideoFilter(
            VideoFilter.Type.LUT512x512,
            amount = 42,
            lut = VideoParams.Filters.Lut(path)
        )
        val output = ByteArrayOutputStream()
        parser.writeVideoFilterTemplates(
            templates = mapOf("Custom" to listOf(layer)),
            output = output,
            openLut = { error("Unexpected CUBE file") }
        )
        assertTrue(source.delete())

        val imported = parser.readVideoFilterTemplates(output.toByteArray().inputStream()) {
            temporary.newFile("imported.$it")
        }
        val restored = imported.getValue("Custom").single()
        val restoredPath = requireNotNull(restored.lut).path
        assertEquals(temporary.root.resolve("imported.png").toUri().toString(), restoredPath)
        assertEquals(42, restored.amount)
        assertArrayEquals(expected.colors, restoredPath.readLookupBitmap().lookupTable().colors)
    }

    @Test
    fun sharedCubeLutCanBeRestoredWithoutTheOriginalFile() = runBlocking(Dispatchers.IO) {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val parser = testJsonParser()
        val source = temporary.newFile("blue.cube")
        source.writeText(
            """
                LUT_3D_SIZE 2
                0 0 0
                0 0 1
                0 1 0
                0 1 1
                1 0 0
                1 0 1
                1 1 0
                1 1 1
            """.trimIndent()
        )
        val lut = VideoParams.Filters.Lut(
            path = source.toUri().toString(),
            table = source.reader().use { it.readCubeLut() }
        )
        val layer = VideoFilter(VideoFilter.Type.CubeLut, amount = 65, lut = lut)
        val output = ByteArrayOutputStream()
        parser.writeVideoFilterTemplates(
            templates = mapOf("Blue" to listOf(layer), "Soft" to listOf(layer.copy(amount = 25))),
            output = output,
            openLut = { requireNotNull(resolver.openInputStream(it.toUri())) }
        )
        assertTrue(source.delete())

        val imported = parser.readVideoFilterTemplates(output.toByteArray().inputStream()) {
            temporary.newFile("imported.cube")
        }
        val restored = imported.getValue("Blue").single()
        val path = requireNotNull(restored.lut).path
        assertEquals(temporary.root.resolve("imported.cube").toUri().toString(), path)
        assertEquals(restored.copy(amount = 25), imported.getValue("Soft").single())
        val table =
            requireNotNull(resolver.openInputStream(path.toUri())).reader().use { it.readCubeLut() }
        assertArrayEquals(requireNotNull(lut.table).colors, table.colors)
    }
}