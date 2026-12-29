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

package com.t8rin.imagetoolbox.feature.video_tools.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.t8rin.imagetoolbox.core.data.saving.io.StreamWriteable
import com.t8rin.imagetoolbox.core.data.testDispatchersHolder
import com.t8rin.imagetoolbox.core.data.testJsonParser
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.transformation.EmptyTransformation
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GaussianBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.newFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.withLut
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.withValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class AndroidVideoFilterProviderTest {

    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun concurrentEditsKeepFavoritesHistoryAndTemplates() = withProvider(
        block = { provider ->
            val filters = listOf(
                GlowFilter(VideoFilterValues.glow(0.35f)),
                VideoFilter.Sepia::class.newFilter(),
                GlowFilter(VideoFilterValues.glow(0.75f)).toUiFilter().apply { isVisible = false }
            )
            val template = TemplateFilter("Amber", filters)
            val favorite = VideoFilter.LUT512x512::class.newFilter()
            val recent = VideoFilter.CubeLut::class.newFilter()
            coroutineScope {
                launch { provider.saveTemplate(template) }
                launch { provider.toggleFavorite(favorite) }
                launch { provider.addRecent(listOf(recent)) }
            }
            assertTemplates(listOf(template), provider.getTemplateFilters().first())
            assertFilters(listOf(favorite), provider.getFavoriteFilters().first())
            assertFilters(listOf(recent), provider.getRecentFilters().first())

            provider.deleteTemplate("Amber")
            provider.toggleFavorite(favorite)
            assertTrue(provider.getTemplateFilters().first().isEmpty())
            assertTrue(provider.getFavoriteFilters().first().isEmpty())
            assertFilters(listOf(recent), provider.getRecentFilters().first())
        }
    )

    @Test
    fun hiddenFiltersSkipThumbnailProcessing() = withProvider(
        block = { provider ->
            val filter = VideoFilter.Glow::class.newFilter().apply { isVisible = false }
            assertTrue(provider.thumbnail(filter) is EmptyTransformation<*>)
        }
    )

    @Test
    fun favoritesAndRecentFiltersRestoreDefaultsRegardlessOfEditedParameters() = withProvider(
        block = { provider ->
            val edited = GlowFilter(VideoFilterValues.glow(0.23f)).toUiFilter().apply {
                isVisible = false
            }
            val default = VideoFilter.Glow::class.newFilter()
            provider.toggleFavorite(edited)
            provider.addRecent(listOf(default, edited))
            assertFilters(listOf(default), provider.getFavoriteFilters().first())
            assertFilters(listOf(default), provider.getRecentFilters().first())
            provider.toggleFavorite(default)
            assertTrue(provider.getFavoriteFilters().first().isEmpty())
        }
    )

    @Test
    fun reusingAFilterMovesItToTheFrontWithoutGrowingHistory() = withProvider(
        block = { provider ->
            val filters = GeneratedVideoFilterCatalog.registrations.take(22).map { it.create(null) }
            provider.addRecent(filters)
            val recent = filters.takeLast(20).reversed()
            assertFilters(recent, provider.getRecentFilters().first())

            val reused = recent.last()
            provider.addRecent(listOf(reused, reused))
            assertFilters(listOf(reused) + recent.dropLast(1), provider.getRecentFilters().first())
        }
    )

    @Test
    fun reorderingFavoritesKeepsNewBookmarksAndSkipsRemovedFilters() = withProvider(
        block = { provider ->
            val glow = VideoFilter.Glow::class.newFilter()
            val sepia = VideoFilter.Sepia::class.newFilter()
            val sketch = VideoFilter.Sketch::class.newFilter()
            val denoise = VideoFilter.Denoise::class.newFilter()
            val favorites = listOf(glow, sepia, sketch)
            favorites.forEach { provider.toggleFavorite(it) }
            provider.toggleFavorite(sepia)
            provider.toggleFavorite(denoise)
            provider.reorderFavorites(favorites.reversed())
            assertFilters(
                listOf(sketch, glow, denoise),
                provider.getFavoriteFilters().first()
            )
        }
    )

    @Test
    fun editingATemplateKeepsItsPositionAndUpdatesOnlyItsFilters() = withProvider(
        block = { provider ->
            val filters = listOf(
                VideoFilter.Glow::class.newFilter(),
                VideoFilter.Sepia::class.newFilter()
            )
            val original = TemplateFilter("Original", filters)
            val copy = original.copy(name = "Copy")
            val edited = TemplateFilter("Edited", filters.reversed())
            provider.saveTemplate(original)
            provider.saveTemplate(copy)
            provider.saveTemplate(edited, originalName = original.name)
            assertTemplates(listOf(edited, copy), provider.getTemplateFilters().first())

            val reordered = edited.copy(filters = filters)
            provider.saveTemplate(reordered, originalName = edited.name)
            assertTemplates(listOf(reordered, copy), provider.getTemplateFilters().first())

            val hidden = VideoFilter.Glow::class.newFilter().apply { isVisible = false }
            val updated = reordered.copy(filters = listOf(hidden, filters.last()))
            provider.saveTemplate(updated, originalName = reordered.name)
            assertTemplates(listOf(updated, copy), provider.getTemplateFilters().first())
        }
    )

    @Test
    fun qrRestoresOneChainWithoutLocalFiles() = withProvider(
        block = { provider ->
            val filters = listOf(
                VideoFilter.Sketch::class.newFilter(),
                GlowFilter(VideoFilterValues.glow(0.36f)).toUiFilter().apply { isVisible = false },
                VideoFilter.ChromaKey::class.newFilter()
            )
            val template = TemplateFilter("Эскиз", filters)
            val code = requireNotNull(provider.templateString(template))
            assertEquals(0, provider.importTemplate(code.take(32)))
            assertEquals(0, provider.importTemplate("https://example.org"))
            assertTrue(provider.getTemplateFilters().first().isEmpty())
            assertEquals(1, provider.importTemplate(code))
            assertTemplates(listOf(template), provider.getTemplateFilters().first())
        }
    )

    @Test
    fun lookupFiltersAreRejectedEvenWhenDisabled() = withProvider(
        block = { provider ->
            val parser = testJsonParser()
            val original = TemplateFilter("Original", listOf(VideoFilter.Glow::class.newFilter()))
            provider.saveTemplate(original)
            val lookups = listOf(
                VideoFilter.CubeLut::class.newFilter(),
                VideoFilter.LUT512x512::class.newFilter()
            )
            for (lookup in lookups) {
                val loaded = lookup.withLut(VideoParams.Filters.Lut("content://samples/private"))
                val hidden = loaded.withValue(loaded.value).apply { isVisible = false }
                for (filter in listOf(lookup, loaded, hidden)) {
                    val template = TemplateFilter("Edited", original.filters + filter)
                    val templates = listOf(template)
                    assertNull(parser.encodeVideoFilterTemplates(templates))
                    assertNull(provider.templateString(template))
                    val save = runCatching {
                        provider.saveTemplate(template, originalName = original.name)
                    }
                    assertTrue(save.exceptionOrNull() is IllegalArgumentException)
                    val export = runCatching {
                        provider.exportTemplates(
                            templates = templates,
                            destination = StreamWriteable(ByteArrayOutputStream())
                        )
                    }
                    assertTrue(export.exceptionOrNull() is IllegalArgumentException)
                }
            }
            assertTemplates(listOf(original), provider.getTemplateFilters().first())
        }
    )

    @Test
    fun importingSelectedTemplatesPreservesParametersAndLocalPreferences() =
        withProvider(
            block = { provider ->
                val filters = listOf(
                    GlowFilter(VideoFilterValues.glow(0.36f)).toUiFilter().apply {
                        isVisible = false
                    },
                    GaussianBlurFilter(
                        value = VideoFilterValues.gaussianBlur(
                            radius = 8f,
                            sigma = 3.5f,
                            edgeMode = BlurEdgeMode.Wrap
                        )
                    )
                )
                val selected = listOf(
                    TemplateFilter("Warm", filters),
                    TemplateFilter("Soft", filters.reversed())
                )
                selected.forEach { provider.saveTemplate(it) }
                val other = TemplateFilter("Other", listOf(VideoFilter.Sepia::class.newFilter()))
                provider.saveTemplate(other)
                provider.toggleFavorite(VideoFilter.Sepia::class.newFilter())
                provider.addRecent(listOf(VideoFilter.FilmGrain::class.newFilter()))
                val output = ByteArrayOutputStream()
                provider.exportTemplates(
                    templates = selected,
                    destination = StreamWriteable(output)
                )
                provider.deleteTemplates(selected.map { it.name })
                assertTemplates(listOf(other), provider.getTemplateFilters().first())

                val archive = output.toByteArray()
                repeat(2) {
                    assertEquals(2, provider.importArchive(archive.inputStream()))
                }
                assertTemplates(listOf(other) + selected, provider.getTemplateFilters().first())
                assertTrue(provider.getFavoriteFilters().first().single() is VideoFilter.Sepia)
                assertTrue(provider.getRecentFilters().first().single() is VideoFilter.FilmGrain)
            }
        )

    @Test
    fun cancellingAnImportBeforePublishingKeepsExistingTemplates() = withProvider(
        block = { provider ->
            val original = TemplateFilter("Original", listOf(VideoFilter.Sepia::class.newFilter()))
            provider.saveTemplate(original)
            val output = ByteArrayOutputStream()
            val imported = TemplateFilter(
                name = "Imported",
                filters = listOf(GlowFilter(VideoFilterValues.glow(0.36f)))
            )
            provider.exportTemplates(
                templates = listOf(imported),
                destination = StreamWriteable(output)
            )
            coroutineScope {
                val job = launch {
                    val importJob = currentCoroutineContext().job
                    val archive = object : ByteArrayInputStream(output.toByteArray()) {
                        override fun close() {
                            super.close()
                            importJob.cancel()
                        }
                    }
                    provider.importArchive(archive)
                }
                job.join()
                assertTrue(job.isCancelled)
            }
            assertTemplates(listOf(original), provider.getTemplateFilters().first())
        }
    )

    @Test
    fun archiveContainsOnlyTheTemplateManifest() {
        val templates = listOf(TemplateFilter("First", listOf(VideoFilter.Glow::class.newFilter())))
        val output = ByteArrayOutputStream()
        val parser = testJsonParser()
        parser.writeVideoFilterTemplates(
            templates = templates,
            output = output
        )
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            assertEquals("video_filter_templates.json", zip.nextEntry.name)
            val json = zip.readBytes().decodeToString()
            assertTrue("\"favorites\"" !in json && "\"recent\"" !in json)
            assertTemplates(templates, requireNotNull(parser.decodeVideoFilterTemplates(json)))
            assertNull(zip.nextEntry)
        }
    }

    @Test
    fun chromaBackgroundStaysLocal() = withProvider(
        block = { provider ->
            val params = ChromaKeyFilterCodec.Default.copy(
                background = FileModel("content://private/video")
            )
            val template = TemplateFilter("Local", listOf(ChromaKeyFilter(params)))
            provider.saveTemplate(template)
            val templates = listOf(template)
            assertTemplates(templates, provider.getTemplateFilters().first())
            assertNull(provider.templateString(template))
            val export = runCatching {
                provider.exportTemplates(templates, StreamWriteable(ByteArrayOutputStream()))
            }
            assertTrue(export.exceptionOrNull() is IllegalArgumentException)
        }
    )

    @Test
    fun archiveCannotLoadLocalMediaOrDropIncompleteFilters() = withProvider(
        block = { provider ->
            val glow = VideoFilter.Glow::class.newFilter().serializationKey
            val invalid = listOf(
                VideoFilter.CubeLut::class.newFilter().serializationKey to "v1|",
                VideoFilter.LUT512x512::class.newFilter().serializationKey to "v1|",
                VideoFilter.ChromaKey::class.newFilter().serializationKey to
                        "v1|background=Y29udGVudDovL3ByaXZhdGUvdmlkZW8=",
                VideoFilter.Denoise::class.newFilter().serializationKey to
                        "v1|radius=MTAw",
                VideoFilter.ColorBalance::class.newFilter().serializationKey to
                        "v1|adjustments=MA==",
                glow to "v1|amount=~",
                glow to "v1|amount=MA==|amount=MQ==",
                glow to "v1|unknown=MA==",
                glow to "v1|amount=YmFk",
                "Unknown" to "v1|"
            )
            for ([name, value] in invalid) {
                val json = """
                    {
                        "First": [{"name":"$glow","isVisible":true,"value":"v1|amount=MC41"}],
                        "Second": [{"name":"$name","isVisible":false,"value":"$value"}]
                    }
                """.trimIndent()
                val output = ByteArrayOutputStream()
                output.createZip(
                    block = { zip ->
                        zip.putEntry(
                            name = "video_filter_templates.json",
                            input = json.byteInputStream()
                        )
                    }
                )
                val result =
                    runCatching { provider.importArchive(output.toByteArray().inputStream()) }
                assertTrue("$name $value", result.exceptionOrNull() is IllegalArgumentException)
            }
            assertTrue(provider.getTemplateFilters().first().isEmpty())
        }
    )

    @Test
    fun templateRestoresEditedParameters() = withProvider(
        block = { provider ->
            val dark = ColorModel(0xFF193948.toInt())
            val light = ColorModel(0xFFF7C958.toInt())
            val parameters = mapOf(
                VideoFilter.Grayscale::class to VideoFilterValues.grayscale(
                    colorRed = 0.2f,
                    colorGreen = 0.7f,
                    colorBlue = 0.1f
                ),
                VideoFilter.Saturation::class to VideoFilterValues.saturation(
                    strength = 1.2f,
                    enableTonemapping = false
                ),
                VideoFilter.WhiteBalance::class to VideoFilterValues.whiteBalance(
                    temperature = 5100f,
                    tint = -12f
                ),
                VideoFilter.ColorBalance::class to VideoFilterValues.colorBalance(
                    adjustments = floatArrayOf(
                        -0.2f,
                        0f,
                        0.3f,
                        0.15f,
                        -0.1f,
                        0f,
                        0.3f,
                        0.25f,
                        -0.7f
                    )
                ),
                VideoFilter.Levels::class to VideoFilterValues.levels(
                    lowInput = 0.1f,
                    highInput = 0.9f,
                    lowOutput = 0.2f,
                    highOutput = 0.8f
                ),
                VideoFilter.Haze::class to VideoFilterValues.haze(
                    distance = 0.3f,
                    slope = -0.1f
                ),
                VideoFilter.Monochrome::class to VideoFilterValues.monochrome(
                    intensity = 0.6f,
                    color = dark
                ),
                VideoFilter.Vignette::class to VideoFilterValues.vignette(
                    start = 0.4f,
                    end = 0.9f,
                    color = dark
                ),
                VideoFilter.FilmGrain::class to VideoFilterValues.filmGrain(
                    size = 3f,
                    intensity = 0.4f,
                    sizeVariation = 0.3f,
                    exposureDependence = 0.1f,
                    colorGrain = 0.25f,
                    seed = 12
                ),
                VideoFilter.Bloom::class to VideoFilterValues.bloom(
                    threshold = 0.4f,
                    intensity = 0.7f,
                    radius = 17,
                    softKnee = 0.3f,
                    exposure = 0.1f,
                    gamma = 0.8f
                ),
                VideoFilter.Crosshatch::class to VideoFilterValues.crosshatch(
                    spacing = 0.024f,
                    lineWidth = 0.004f
                ),
                VideoFilter.Toon::class to VideoFilterValues.toon(
                    threshold = 0.35f,
                    quantizationLevels = 8f
                ),
                VideoFilter.FalseColor::class to VideoFilterValues.falseColor(
                    darkColor = dark,
                    lightColor = light
                ),
                VideoFilter.Swirl::class to VideoFilterValues.swirl(
                    radius = 0.45f,
                    angle = 0.8f,
                    centerX = 0.1f,
                    centerY = 0.6f
                ),
                VideoFilter.Bulge::class to VideoFilterValues.bulge(
                    radius = 0.3f,
                    scale = 0.8f
                ),
                VideoFilter.GlassSphere::class to VideoFilterValues.glassSphere(
                    radius = 0.3f,
                    refractiveIndex = 0.8f
                ),
                VideoFilter.Refraction::class to VideoFilterValues.refraction(
                    radius = 0.1f,
                    refractiveIndex = 0.9f
                ),
                VideoFilter.Kaleidoscope::class to VideoFilterValues.kaleidoscope(
                    angle = 0.2f,
                    angle2 = 0.3f,
                    centreX = 0.4f,
                    centreY = 0.6f,
                    sides = 7,
                    radius = 0.2f
                ),
                VideoFilter.CrtCurvature::class to VideoFilterValues.crtCurvature(
                    curvature = 0.1f,
                    vignette = 0.35f,
                    chroma = 0.01f
                ),
                VideoFilter.BilateralBlur::class to VideoFilterValues.bilateralBlur(
                    radius = 6,
                    spatialSigma = 8f,
                    rangeSigma = 1.5f,
                    edgeMode = BlurEdgeMode.Clamp
                ),
                VideoFilter.GaussianBlur::class to VideoFilterValues.gaussianBlur(
                    radius = 12f,
                    sigma = 4.5f,
                    edgeMode = BlurEdgeMode.Wrap
                ),
                VideoFilter.MotionBlur::class to VideoFilterValues.motionBlur(
                    kernelSize = 11,
                    angle = 70f,
                    edgeMode = BlurEdgeMode.Reflect
                ),
                VideoFilter.ZoomBlur::class to VideoFilterValues.zoomBlur(
                    blurCenterX = 0.3f,
                    blurCenterY = 0.9f,
                    blurSize = 2f
                ),
                VideoFilter.TiltShift::class to VideoFilterValues.tiltShift(
                    blurRadius = 11f,
                    sigma = 6f,
                    anchorX = 0.3f,
                    anchorY = 0.7f,
                    holeRadius = 0.4f
                ),
                VideoFilter.Vhs::class to VideoFilterValues.vhs(
                    seed = 2.5f,
                    strength = 2f
                ),
                VideoFilter.Glitch::class to VideoFilterValues.glitch(
                    amount = 12f,
                    seed = 8f,
                    repeatCount = 4f
                ),
                VideoFilter.Dilation::class to VideoFilterValues.dilation(
                    justSize = 13f,
                    useCircleKernel = false
                ),
                VideoFilter.Erode::class to VideoFilterValues.erode(
                    justSize = 5f,
                    useCircleKernel = false
                ),
                VideoFilter.CirclePixelation::class to VideoFilterValues.circlePixelation(
                    layers = 42f
                ),
                VideoFilter.DiamondDithering::class to VideoFilterValues.diamondDithering(
                    threshold = 127f,
                    grayscale = true
                ),
                VideoFilter.DistortPerspective::class to VideoFilterValues.distortPerspective(
                    topLeft = OffsetModel(
                        x = 0.2f,
                        y = 0f
                    ),
                    topRight = OffsetModel(
                        x = 0.8f,
                        y = 0f
                    ),
                    bottomLeft = OffsetModel(
                        x = 0f,
                        y = 1f
                    ),
                    bottomRight = OffsetModel(
                        x = 1f,
                        y = 1f
                    ),
                    clip = true
                )
            )
            val filters = parameters.map { [type, value] ->
                GeneratedVideoFilterCatalog.create(type, value)
            }
            val template = TemplateFilter("Edited", filters)
            provider.saveTemplate(template)
            provider.toggleFavorite(VideoFilter.GaussianBlur::class.newFilter())
            assertTemplates(listOf(template), provider.getTemplateFilters().first())
        }
    )

    @Test
    fun templatesRestoreEditorsFromEverySerializableTransformation() = runBlocking {
        val filters = GeneratedVideoFilterCatalog.registrations
            .map { it.create(null) }
            .filter { it.canUseTemplate }
        val template = TemplateFilter("All", filters.map { it.transformation })
        val output = ByteArrayOutputStream()
        val parser = testJsonParser()
        parser.writeVideoFilterTemplates(listOf(template), output)
        val restored = parser.readVideoFilterTemplates(output.toByteArray().inputStream())
        assertEquals(TemplateFilter("All", filters), restored.single())
    }

    private fun assertTemplates(expected: List<TemplateFilter>, actual: List<TemplateFilter>) {
        assertEquals(expected.map { it.name }, actual.map { it.name })
        expected.zip(actual).forEach { [original, saved] ->
            assertFilters(original.filters, saved.filters)
        }
    }

    private fun assertFilters(expected: List<Filter<*>>, actual: List<Filter<*>>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { [original, saved] ->
            val key = (original as VideoFilter<*>).toUiFilter().serializationKey
            assertEquals(key, (saved as VideoFilter<*>).toUiFilter().serializationKey)
            assertEquals(key, original.value, saved.value)
            assertEquals(key, original.isVisible, saved.isVisible)
        }
    }

    private fun withProvider(block: suspend (AndroidVideoFilterProvider) -> Unit) = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + Job())
        val store = PreferenceDataStoreFactory.create(scope = scope) {
            temporary.root.resolve("filters.preferences_pb")
        }
        try {
            withTimeout(10_000) {
                block(
                    AndroidVideoFilterProvider(
                        dataStore = store,
                        jsonParser = testJsonParser(),
                        dispatchersHolder = testDispatchersHolder()
                    )
                )
            }
        } finally {
            scope.cancel()
        }
    }
}