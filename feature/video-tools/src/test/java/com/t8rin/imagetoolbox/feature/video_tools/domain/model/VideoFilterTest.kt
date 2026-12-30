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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.DenoiseFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GeneratedVideoFilterRegistry
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MotionBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.MotionHeatmapFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ToneCurvesFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.needsHistory
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.data.utils.serialization.VideoFilterSerialization
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiCubeLutFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGaussianBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSepiaFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFilterTest {

    private val video = VideoInfo(
        width = 320,
        height = 240,
        durationMs = 8000,
        fps = 25f
    )

    @Test
    fun chainRangeResolvesForTheSelectedVideoWithoutChangingTheFilters() {
        val filters = VideoParams.Filters(
            filters = listOf(
                UiGaussianBlurFilter(),
                UiSepiaFilter()
            ),
            range = VideoRange(3000)
        )
        val params: VideoParams = filters
        assertEquals(
            VideoRange(
                startMs = 3000,
                endMs = 8000
            ),
            params.range?.resolve(video)
        )
        assertEquals(
            VideoRange(
                startMs = 1960,
                endMs = 2000
            ),
            params.range?.resolve(video.copy(durationMs = 2000))
        )
        assertNull(filters.copy(range = null).range)
        assertEquals(VideoRange(3000), filters.range)
    }

    @Test
    fun changingVisibilityPreservesThePreviousFilter() {
        val original = UiSepiaFilter()
        val filter = original.toUiFilter()
        filter.isVisible = false

        val updated = filter.copy(filter.value)

        assertTrue(original.isVisible)
        assertFalse(updated.isVisible)
        assertEquals(original.value, updated.value)
    }

    @Test
    fun previewCopiesRestoreVisibilityWithoutChangingTheSourceOrLosingErrors() {
        val filter = GlowFilter(VideoFilterValues.glow(0.8f)).toUiFilter()
        filter.isVisible = false
        filter.pushError("preview")

        val copy = filter.toUiFilter()
        val selected = filter.toUiFilter(preserveVisibility = false)
        assertFalse(filter.isVisible)
        assertFalse(copy.isVisible)
        assertTrue(selected.isVisible)
        assertEquals(filter.value, selected.value)
        assertEquals(filter.error, selected.error)
    }

    @Test
    fun reorderingDuplicateFiltersPreservesTheChainRange() {
        val original = GlowFilter(VideoFilterValues.glow(0.5f)).toUiFilter()
        val duplicate = original.copy(original.value)
        assertEquals(original.value, duplicate.value)
        assertNotSame(original, duplicate)
        val lut = UiCubeLutFilter()
        val chain = VideoParams.Filters(
            filters = listOf(original, duplicate, lut),
            range = VideoRange(
                startMs = 400,
                endMs = 800
            )
        )
        val items = chain.filters.associateBy { it.toUiFilter() }
        assertEquals(3, items.size)
        val [first, second, third] = items.keys.toList()
        val moved = chain.copy(
            filters = listOf(second, third, first).map(items::getValue)
        )
        assertSame(duplicate, moved.filters[0])
        assertSame(lut, moved.filters[1])
        assertSame(original, moved.filters[2])
        assertEquals(chain.range, moved.range)
    }

    @Test
    fun localTemplatesPersistOrderParametersAndChromaBackgroundUri() {
        val filters = listOf(
            GlowFilter(VideoFilterValues.glow(0.8f)).toUiFilter().apply { isVisible = false },
            MotionBlurFilter(
                value = VideoFilterValues.motionBlur(
                    angle = 295f,
                    edgeMode = BlurEdgeMode.Wrap,
                    kernelSize = 15
                )
            ),
            ToneCurvesFilter(
                value = VideoFilterValues.toneCurves(
                    controlPoints = listOf(
                        listOf(0f, 0f, 0.25f, 0.16f, 0.75f, 0.84f, 1f, 1f),
                        listOf(0f, 1f, 1f, 0f)
                    )
                )
            ),
            MotionHeatmapFilter(
                value = VideoFilterValues.motionHeatmap(
                    sensitivity = 42,
                    trailMs = 1720,
                    opacity = 76,
                    palette = GradientPalette.Custom(GradientPalette.Fire.colors.reversed())
                )
            ),
            ChromaKeyFilter(
                value = ChromaKeyFilterCodec.Default.copy(
                    tolerance = 25,
                    background = FileModel("content://media/backdrop")
                )
            ),
            GlowFilter(VideoFilterValues.glow(0.5f)),
            DenoiseFilter(VideoFilterValues.denoise(strength = 0.8f, radius = 4))
        )
        val templates = listOf(TemplateFilter("film", filters))
        val serialization = VideoFilterSerialization(GeneratedVideoFilterCatalog)
        val encoded = serialization.encodeTemplates(templates)
        assertTrue("v1|" in encoded)
        val restored = serialization.decodeTemplates(encoded).single()
        assertEquals("film", restored.name)
        val chain = restored.filters.map { it as VideoFilter<*> }
        assertEquals(
            filters.map { it.toUiFilter().serializationKey },
            chain.map { it.toUiFilter().serializationKey }
        )
        assertTrue(chain.all { it.isVisible })
        assertEquals(filters.map { it.toUiFilter().value }, chain.map { it.value })
        val key = chain.filterIsInstance<VideoFilter.ChromaKey>().single()
        assertEquals("content://media/backdrop", key.value.background.uri)
        assertFalse(VideoParams.Filters(chain).ready)
    }

    @Test
    fun chromaRebuildsOnlyWhenItsMediaSourceOrPlacementChanges() {
        val background = VideoClip(
            info = video,
            uri = "video"
        )
        val params = ChromaKeyFilterCodec.Default.copy(background = FileModel(background.uri))
        val key = ChromaKeyFilter(params).toUiFilter()
        val color = key.copy(params.copy(background = FileModel("")))
        val hidden = key.copy(params).apply { isVisible = false }
        val filters = VideoParams.Filters(listOf(key, color), background = background)
        assertTrue(filters.multiVideo)
        assertTrue(filters.ready)
        assertFalse(filters.copy(filters = listOf(key, key)).ready)
        assertTrue(filters.copy(filters = listOf(hidden, key)).ready)
        assertEquals(0, filters.backgroundIndex)
        assertEquals(filters.compositionKey, filters.copy(showOriginal = true).compositionKey)
        val edited = key.copy(params.copy(softness = 25))
        assertEquals(
            filters.compositionKey,
            filters.copy(
                filters = listOf(edited, color),
                range = VideoRange(
                    startMs = 100,
                    endMs = 500
                )
            ).compositionKey
        )
        val cropped = key.copy(params.copy(crop = false))
        assertFalse(
            filters.compositionKey == filters.copy(filters = listOf(cropped, color)).compositionKey
        )
        val moved = filters.copy(filters = listOf(color, key))
        assertEquals(1, moved.backgroundIndex)
        assertFalse(filters.compositionKey == moved.compositionKey)
        assertFalse(filters.copy(filters = listOf(hidden, color)).multiVideo)
    }

    @Test
    fun videoCatalogIgnoresPhotoFilters() {
        assertNull(GeneratedVideoFilterCatalog.create(Filter.CubeLut::class, null))
    }

    @Test
    fun catalogAndRegistryAgreeOnEveryFilterAndItsPlaybackBehavior() {
        val registrations = GeneratedVideoFilterRegistry.registrations
        val byType = registrations.associateBy { it.type }
        val catalog = GeneratedVideoFilterCatalog.registrations
        assertEquals(registrations.size, byType.size)
        assertEquals(registrations.size, catalog.size)
        assertEquals(byType.keys, catalog.map { it.type }.toSet())

        for (entry in catalog) {
            val registration = byType.getValue(entry.type)
            val filter = entry.create(null)
            val effect = filter.transformation
            assertEquals(entry.key, registration.storedKey)
            assertEquals(entry.key, registration.implementation, effect::class)
            assertEquals(entry.key, filter.value, effect.value)
            assertSame(entry.key, effect, effect.transformation)
            assertEquals(
                entry.key,
                GeneratedVideoFilterRegistry.cacheKey(filter),
                GeneratedVideoFilterRegistry.cacheKey(effect)
            )
            assertEquals(entry.key, effect is MatrixFilter, filter is VideoFilter.Matrix<*>)
            assertEquals(entry.key, effect.isAnimatedFilter, filter.isAnimatedFilter)
            if (effect.needsHistory) {
                assertEquals(
                    entry.key,
                    effect !is VideoFilter.Deinterlace,
                    filter.isAnimatedFilter
                )
            }
        }
    }

    @Test
    fun slidersAndIntervalsKeepTheCompositionAndChangingStructureRebuildsIt() {
        for (registration in GeneratedVideoFilterCatalog.registrations) {
            val filter = registration.create(null)
            val params = VideoParams.Filters(listOf(filter))
            val number = filter.singleNumber
            val value = if (number != null) {
                val range = requireNotNull(filter.schema.parameters).controls.single().valueRange
                assertTrue(registration.key, number in range)
                val target = if (number == range.start) range.endInclusive else range.start
                filter.withSingleNumber(target)
            } else filter.value
            val edited = filter.copy(value).apply { isVisible = false }
            val adjusted = params.copy(
                filters = listOf(edited),
                range = VideoRange(
                    startMs = 300,
                    endMs = 1000
                )
            )
            assertEquals(params.compositionKey, adjusted.compositionKey)
            assertFalse(adjusted.ready)
            assertEquals(registration.type != VideoFilter.CubeLut::class, params.ready)
            val twoFilters = VideoParams.Filters(listOf(filter, filter))
            assertFalse(params.compositionKey == twoFilters.compositionKey)
        }
    }
}