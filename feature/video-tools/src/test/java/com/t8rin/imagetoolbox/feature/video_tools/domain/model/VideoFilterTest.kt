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

import com.t8rin.imagetoolbox.core.data.testJsonParser
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterValues
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.feature.video_tools.data.decodeVideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.data.encodeVideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun chainRangeResolvesForTheSelectedVideoWithoutChangingTheLayers() {
        val filters = VideoParams.Filters(
            layers = listOf(VideoFilter(Type.GaussianBlur), VideoFilter(Type.Sepia)),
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
    fun reorderingDuplicateLayersPreservesTheChainRange() {
        val original = VideoFilter(
            type = Type.GaussianBlur,
            id = 1
        )
        val duplicate = original.copy(
            id = 2,
            amount = 25
        )
        val lut = VideoFilter(
            type = Type.CubeLut,
            id = 3
        )
        val chain = VideoParams.Filters(
            layers = listOf(original, duplicate, lut),
            range = VideoRange(
                startMs = 400,
                endMs = 800
            )
        )
        val first = chain.reordered(listOf(2L, 3L, 1L))
        assertEquals(listOf(duplicate, lut, original), first.layers)
        val moved = first.reordered(listOf(3L, 1L, 2L))
        assertEquals(listOf(lut, original, duplicate), moved.layers)
        assertEquals(chain.range, moved.range)
        assertEquals(0L, moved.layers[1].forTemplate().id)
    }

    @Test
    fun templatesPersistOrderValuesAndPathsButNotPixelsOrSourceFiles() {
        val lut = VideoParams.Filters.Lut(
            path = "file:///example.cube",
            table = VideoParams.Filters.Lut.Table(
                size = 2,
                colors = IntArray(8)
            )
        )
        val layers = listOf(
            VideoFilter(
                type = Type.Glow,
                amount = 80,
                detail = 8,
                enabled = false
            ),
            VideoFilter(
                type = Type.CubeLut,
                amount = 75,
                lut = lut
            ),
            VideoFilter(
                type = Type.MotionBlur,
                parameters = FilterValues.motionBlur(
                    angle = -65f,
                    edgeMode = BlurEdgeMode.Wrap,
                    kernelSize = 15
                )
            ),
            VideoFilter(
                type = Type.ToneCurves,
                controlPoints = listOf(
                    listOf(0f, 0f, 0.25f, 0.16f, 0.75f, 0.84f, 1f, 1f),
                    listOf(0f, 1f, 1f, 0f)
                )
            ),
            VideoFilter(
                type = Type.MotionHeatmap,
                heatmap = VideoFilter.Heatmap(
                    sensitivity = 42,
                    trailMs = 1720,
                    opacity = 76,
                    palette = GradientPalette.Custom(GradientPalette.Fire.colors.reversed())
                )
            ),
            VideoFilter(
                type = Type.ChromaKey,
                chromaKey = VideoFilter.ChromaKey(
                    tolerance = 25,
                    background = VideoClip(
                        info = video,
                        uri = "content://media/backdrop"
                    )
                )
            ),
            VideoFilter(
                type = Type.Glow,
                amount = 50
            )
        )
        val data = VideoFilterLibrary(
            favorites = listOf(Type.Glow, Type.TemporalDenoise),
            recent = listOf(Type.CubeLut),
            templates = mapOf("film" to layers.map { it.forTemplate() })
        )
        val parser = testJsonParser()
        val encoded = requireNotNull(parser.encodeVideoFilterLibrary(data))
        assertFalse("range" in encoded)
        assertFalse("table" in encoded)
        val restored = requireNotNull(parser.decodeVideoFilterLibrary(encoded))
        assertEquals(data, restored)
        val chain = restored.templates.getValue("film")
        assertEquals(layers.map { it.type }, chain.map { it.type })
        assertEquals(lut.path, chain[1].lut?.path)
        assertNull(chain[1].lut?.table)
        assertEquals(layers[2].parameters, chain[2].parameters)
        assertEquals(layers[3].controlPoints, chain[3].controlPoints)
        assertEquals("content://media/backdrop", chain[5].chromaKey?.backgroundUri)
        assertNull(chain[5].chromaKey?.background)
        assertFalse(VideoParams.Filters(chain.takeLast(2)).ready)
    }

    @Test
    fun chromaRebuildsOnlyWhenItsMediaSourceOrPlacementChanges() {
        val background = VideoClip(
            info = video,
            uri = "video"
        )
        val params = VideoFilter.ChromaKey(background = background)
        val key = VideoFilter(
            type = Type.ChromaKey,
            chromaKey = params
        )
        val color = VideoFilter(Type.ChromaKey)
        val filters = VideoParams.Filters(listOf(key, color))
        assertTrue(filters.multiVideo)
        assertTrue(filters.ready)
        assertFalse(filters.copy(layers = listOf(key, key)).ready)
        assertTrue(filters.copy(layers = listOf(key.copy(enabled = false), key)).ready)
        assertEquals(0, filters.backgroundIndex)
        assertEquals(filters.compositionKey, filters.copy(showOriginal = true).compositionKey)
        val edited = key.copy(chromaKey = params.copy(softness = 25))
        assertEquals(
            filters.compositionKey,
            filters.copy(
                layers = listOf(edited, color),
                range = VideoRange(
                    startMs = 100,
                    endMs = 500
                )
            ).compositionKey
        )
        val cropped = key.copy(chromaKey = params.copy(crop = false))
        assertFalse(filters.compositionKey == filters.copy(layers = listOf(cropped, color)).compositionKey)
        val moved = filters.copy(layers = listOf(color, key))
        assertEquals(1, moved.backgroundIndex)
        assertFalse(filters.compositionKey == moved.compositionKey)
        assertFalse(filters.copy(layers = listOf(key.copy(enabled = false), color)).multiVideo)
    }

    @Test
    fun slidersAndIntervalsKeepTheCompositionAndChangingStructureRebuildsIt() {
        for (type in Type.entries) {
            val layer = VideoFilter(type)
            assertTrue(layer.amount in type.limits)
            assertTrue(layer.detail in type.detailLimits)
            val params = VideoParams.Filters(listOf(layer))
            val edited = layer.copy(
                enabled = false,
                amount = type.limits.first,
                detail = type.detailLimits.last
            )
            val adjusted = params.copy(
                layers = listOf(edited),
                range = VideoRange(
                    startMs = 300,
                    endMs = 1000
                )
            )
            assertEquals(params.compositionKey, adjusted.compositionKey)
            assertFalse(adjusted.ready)
            assertEquals(type != Type.CubeLut, params.ready)
            assertFalse(params.compositionKey == VideoParams.Filters(listOf(layer, layer)).compositionKey)
        }
    }
}