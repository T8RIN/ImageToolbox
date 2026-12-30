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

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.t8rin.imagetoolbox.core.data.testDispatchersHolder
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.AndroidVideoFilterParamsInteractor
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.readVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.data.utils.serialization.VideoFilterSerialization
import com.t8rin.imagetoolbox.feature.video_tools.data.writeVideoFilterTemplates
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSepiaFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.createUiVideoFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream

class VideoFilterTemplateRegressionTest {

    private val serialization = VideoFilterSerialization(GeneratedVideoFilterCatalog)

    @get:Rule
    val temporary = TemporaryFolder()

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
            assertTrue(saved.isVisible)
        }
    }

    @Test
    fun allSupportedFilterParametersSurviveTemplateSerialization() {
        val filters = supported.mapIndexed { index, registration ->
            val filter = registration.create(null)
            filter.isVisible = index % 2 == 0
            assertTrue(registration.key, filter.canUseTemplate)
            val number = filter.singleNumber ?: return@mapIndexed filter
            val range = requireNotNull(filter.schema.parameters).controls.single().valueRange
            val updated = if (number == range.start) range.endInclusive else range.start
            filter.copy(filter.withSingleNumber(updated))
        }
        val template = TemplateFilter("All", filters)
        val encoded = serialization.encodeTemplates(listOf(template))
        val restored = serialization.decodeTemplates(encoded)
        assertTemplate(template, restored.single())
    }

    @Test
    fun archiveRestoresAllSupportedFiltersInOrder() = runBlocking {
        val filters = supported.map { it.create(null) }
        val template = TemplateFilter("All", filters)
        val output = ByteArrayOutputStream()
        serialization.writeVideoFilterTemplates(listOf(template), output)
        val imported = serialization.readVideoFilterTemplates(output.toByteArray().inputStream())
        assertTemplate(template, imported.single())
    }

    @Test
    fun importingTheSameNameKeepsDifferentFilterOrderAndIgnoresVisibility() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO)
        try {
            val interactor = AndroidVideoFilterParamsInteractor(
                serialization = serialization,
                dataStore = PreferenceDataStoreFactory.create(scope = scope) {
                    temporary.root.resolve("filters.preferences_pb")
                },
                dispatchersHolder = testDispatchersHolder()
            )
            val original = TemplateFilter("Film", listOf(UiGlowFilter(), UiSepiaFilter()))
            val reordered = original.copy(filters = original.filters.reversed())
            val hidden = original.copy(
                filters = listOf(UiGlowFilter().apply { isVisible = false }, UiSepiaFilter())
            )
            interactor.addTemplateFilter(original)
            for (template in listOf(original, reordered, hidden)) {
                val code = requireNotNull(interactor.convertTemplateFilterToString(template))
                assertEquals(1, interactor.addTemplateFilterFromString(code))
            }

            val saved = interactor.getTemplateFilters().first()
            assertEquals(2, saved.size)
            assertTemplate(original, saved.first())
            assertTemplate(reordered.copy(name = saved[1].name), saved[1])
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun chromaKeyStoresTheSelectedBackgroundUri() {
        val uri = "content://samples/background"
        val filter = ChromaKeyFilter(
            value = ChromaKeyFilterCodec.Default.copy(crop = false, background = FileModel(uri))
        )
        val template = TemplateFilter("Chroma", listOf(filter))
        val encoded = serialization.encodeTemplates(listOf(template))
        val restored = serialization.decodeTemplates(encoded)
        val saved = restored.single().filters.single() as VideoFilter.ChromaKey
        assertEquals(uri, saved.value.background.uri)
        assertFalse(saved.value.crop)
    }

    @Test
    fun loadedLookupFiltersAreReadyForPreviewButExcludedFromTemplates() {
        for (type in lookups) {
            val lut = VideoParams.Filters.Lut(size = 2, colors = IntArray(8))
            val uri = "content://samples/lookup"
            val value = if (type == VideoFilter.CubeLut::class) {
                VideoFilterValues.cubeLut(FileModel(uri), intensity = 1f)
            } else VideoFilterValues.lut512x512(ImageModel(uri), intensity = 1f)

            val filter = createUiVideoFilter(type, value)
            assertTrue(VideoParams.Filters(listOf(filter), luts = mapOf(uri to lut)).ready)
            assertFalse(filter.canUseTemplate)
            val template = TemplateFilter("Custom", listOf(filter))
            assertThrows(IllegalArgumentException::class.java) {
                serialization.encodeTemplates(listOf(template))
            }
        }
    }
}