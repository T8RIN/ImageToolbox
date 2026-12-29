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

import com.t8rin.imagetoolbox.core.data.testJsonParser
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.decodeVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.encodeVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.data.readVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.data.writeVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.withLut
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.withValue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class VideoFilterTemplateRegressionTest {

    private val lookups = setOf(VideoFilter.CubeLut::class, VideoFilter.LUT512x512::class)

    private val supported = GeneratedVideoFilterCatalog.registrations.filter { it.type !in lookups }

    private fun assertTemplate(
        expected: TemplateFilter,
        actual: TemplateFilter
    ) {
        assertEquals(expected.name, actual.name)
        assertEquals(expected.filters.size, actual.filters.size)
        for ([index, filter] in expected.filters.withIndex()) {
            val saved = actual.filters[index]
            assertEquals(filter::class, saved::class)
            assertEquals(filter.value, saved.value)
            assertEquals(filter.isVisible, saved.isVisible)
        }
    }

    @Test
    fun allSupportedFilterParametersSurviveTemplateSerialization() {
        val parser = testJsonParser()
        val filters = supported.mapIndexed { index, registration ->
            val filter = registration.create(null)
            filter.isVisible = index % 2 == 0
            assertTrue(registration.key, filter.canUseTemplate)
            val number = filter.singleNumber ?: return@mapIndexed filter
            val range = filter.parameters.controls.single().valueRange
            val updated = if (number == range.start) range.endInclusive else range.start
            filter.withValue(filter.withSingleNumber(updated))
        }
        val template = TemplateFilter("All", filters)
        val json = requireNotNull(parser.encodeVideoFilterTemplates(listOf(template)))
        val restored = requireNotNull(parser.decodeVideoFilterTemplates(json, strict = true))
        assertTemplate(template, restored.single())
    }

    @Test
    fun archiveRestoresAllSupportedFiltersInOrder() = runBlocking {
        val parser = testJsonParser()
        val filters = supported.map { it.create(null) }
        val template = TemplateFilter("All", filters)
        val output = ByteArrayOutputStream()
        parser.writeVideoFilterTemplates(listOf(template), output)
        val imported = parser.readVideoFilterTemplates(output.toByteArray().inputStream())
        assertTemplate(template, imported.single())
    }

    @Test
    fun chromaKeyStoresTheSelectedBackgroundUri() {
        val parser = testJsonParser()
        val uri = "content://samples/background"
        val filter = ChromaKeyFilter(
            value = ChromaKeyFilterCodec.Default.copy(crop = false, background = FileModel(uri))
        )
        val template = TemplateFilter("Chroma", listOf(filter))
        val json = requireNotNull(parser.encodeVideoFilterTemplates(listOf(template)))
        val restored = requireNotNull(parser.decodeVideoFilterTemplates(json, strict = true))
        val saved = restored.single().filters.single() as VideoFilter.ChromaKey
        assertEquals(uri, saved.value.background.uri)
        assertFalse(saved.value.crop)
    }

    @Test
    fun loadedLookupFiltersAreReadyForPreviewButExcludedFromTemplates() {
        val parser = testJsonParser()
        for (type in lookups) {
            val lut = VideoParams.Filters.Lut(
                path = "content://samples/lookup",
                table = VideoParams.Filters.Lut.Table(
                    size = 2,
                    colors = IntArray(8)
                )
            )
            val filter = type.newFilter().withLut(lut)
            assertTrue(VideoParams.Filters(listOf(filter)).ready)
            assertFalse(filter.canUseTemplate)
            val template = TemplateFilter("Custom", listOf(filter))
            assertNull(parser.encodeVideoFilterTemplates(listOf(template)))
        }
    }
}