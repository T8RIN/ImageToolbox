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
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.ChromaKeyFilterCodec
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GaussianBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GeneratedVideoFilterRegistry
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model.GlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import com.t8rin.imagetoolbox.feature.video_tools.data.utils.serialization.VideoFilterSerialization
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterValues
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiChromaKeyFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiColorBalanceFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiCubeLutFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiDenoiseFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiFilmGrainFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGaussianBlurFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiLUT512x512Filter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSepiaFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiSketchFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.createUiVideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.toUiFilter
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

class AndroidVideoFilterParamsInteractorTest {

    @get:Rule
    val temporary = TemporaryFolder()

    private val serialization = VideoFilterSerialization(GeneratedVideoFilterCatalog)

    @Test
    fun concurrentEditsKeepFavoritesHistoryAndTemplates() = withInteractor(
        block = { interactor ->
            val filters = listOf(
                GlowFilter(VideoFilterValues.glow(0.35f)),
                UiSepiaFilter(),
                GlowFilter(VideoFilterValues.glow(0.75f)).toUiFilter().apply { isVisible = false }
            )
            val template = TemplateFilter("Amber", filters)
            val favorite = UiLUT512x512Filter()
            val recent = UiCubeLutFilter()
            coroutineScope {
                launch { interactor.addTemplateFilter(template) }
                launch { interactor.toggleFavorite(favorite) }
                launch { interactor.addRecentFilters(listOf(recent)) }
            }
            assertTemplates(listOf(template), interactor.getTemplateFilters().first())
            assertFilters(listOf(favorite), interactor.getFavoriteFilters().first())
            assertFilters(listOf(recent), interactor.getRecentFilters().first())

            interactor.removeTemplateFilters(listOf("Amber"))
            interactor.toggleFavorite(favorite)
            assertTrue(interactor.getTemplateFilters().first().isEmpty())
            assertTrue(interactor.getFavoriteFilters().first().isEmpty())
            assertFilters(listOf(recent), interactor.getRecentFilters().first())
        }
    )

    @Test
    fun favoritesAndRecentFiltersRestoreDefaultsRegardlessOfEditedParameters() = withInteractor(
        block = { interactor ->
            val edited = GlowFilter(VideoFilterValues.glow(0.23f)).toUiFilter().apply {
                isVisible = false
            }
            val default = UiGlowFilter()
            interactor.toggleFavorite(edited)
            interactor.addRecentFilters(listOf(default, edited))
            assertFilters(listOf(default), interactor.getFavoriteFilters().first())
            assertFilters(listOf(default), interactor.getRecentFilters().first())
            interactor.toggleFavorite(default)
            assertTrue(interactor.getFavoriteFilters().first().isEmpty())
        }
    )

    @Test
    fun editorAndTransformationShareTheSameFavoriteAndRecentEntry() = withInteractor(
        block = { interactor ->
            val editor = UiGlowFilter()
            val transformation = GlowFilter(VideoFilterValues.glow(0.35f))
            interactor.toggleFavorite(editor)
            interactor.addRecentFilters(listOf(editor, transformation))
            assertFilters(listOf(editor), interactor.getFavoriteFilters().first())
            assertFilters(listOf(editor), interactor.getRecentFilters().first())
            interactor.toggleFavorite(transformation)
            assertTrue(interactor.getFavoriteFilters().first().isEmpty())
        }
    )

    @Test
    fun reusingAFilterMovesItToTheFrontWithoutGrowingHistory() = withInteractor(
        block = { interactor ->
            val filters = GeneratedVideoFilterCatalog.registrations.take(22).map { it.create(null) }
            interactor.addRecentFilters(filters)
            val recent = filters.takeLast(20).reversed()
            assertFilters(recent, interactor.getRecentFilters().first())

            val reused = recent.last()
            interactor.addRecentFilters(listOf(reused, reused))
            assertFilters(
                listOf(reused) + recent.dropLast(1),
                interactor.getRecentFilters().first()
            )
        }
    )

    @Test
    fun reorderingFavoritesKeepsNewBookmarksAndSkipsRemovedFilters() = withInteractor(
        block = { interactor ->
            val glow = UiGlowFilter()
            val sepia = UiSepiaFilter()
            val sketch = UiSketchFilter()
            val denoise = UiDenoiseFilter()
            val favorites = listOf(glow, sepia, sketch)
            favorites.forEach { interactor.toggleFavorite(it) }
            interactor.toggleFavorite(sepia)
            interactor.toggleFavorite(denoise)
            interactor.reorderFavoriteFilters(favorites.reversed())
            assertFilters(
                listOf(sketch, glow, denoise),
                interactor.getFavoriteFilters().first()
            )
        }
    )

    @Test
    fun editingATemplateKeepsItsPositionAndUpdatesOnlyItsFilters() = withInteractor(
        block = { interactor ->
            val filters = listOf(
                UiGlowFilter(),
                UiSepiaFilter()
            )
            val original = TemplateFilter("Original", filters)
            val copy = original.copy(name = "Copy")
            val edited = TemplateFilter("Edited", filters.reversed())
            interactor.addTemplateFilter(original)
            interactor.addTemplateFilter(copy)
            interactor.addTemplateFilter(original)
            assertTemplates(listOf(original, copy), interactor.getTemplateFilters().first())

            interactor.addTemplateFilter(edited, originalName = original.name)
            assertTemplates(listOf(edited, copy), interactor.getTemplateFilters().first())

            val reordered = edited.copy(filters = filters)
            interactor.addTemplateFilter(reordered, originalName = edited.name)
            assertTemplates(listOf(reordered, copy), interactor.getTemplateFilters().first())

            val hidden = UiGlowFilter().apply { isVisible = false }
            val updated = reordered.copy(filters = listOf(hidden, filters.last()))
            interactor.addTemplateFilter(updated, originalName = reordered.name)
            assertTemplates(listOf(updated, copy), interactor.getTemplateFilters().first())
        }
    )

    @Test
    fun templateNamesCanContainFilterSeparators() = withInteractor(
        block = { interactor ->
            val templates = listOf(
                TemplateFilter("Холод + свет\\тени", listOf(UiGlowFilter())),
                TemplateFilter("Цвет: 1, 2", listOf(UiSepiaFilter()))
            )
            templates.forEach { interactor.addTemplateFilter(it) }
            assertTemplates(templates, interactor.getTemplateFilters().first())
        }
    )

    @Test
    fun storedVideoFilterKeysAndTemplateParametersStayCompatible() {
        val key = "^^.feature.video_tools.presentation.filters.components.model.UiSepiaFilter"
        val stored = "Warm%20%2B%20Film+$key:SepiaParams:v1|strength=MC41"
        val template = TemplateFilter(
            name = "Warm + Film",
            filters = listOf(UiSepiaFilter().copy(VideoFilterValues.sepia(0.5f)))
        )

        assertFilters(listOf(UiSepiaFilter()), serialization.decodeFilters(key, false))
        assertTemplates(listOf(template), serialization.decodeTemplates(stored))
        assertEquals(stored, serialization.serializeTemplateFilter(template))
    }

    @Test
    fun templateRequiresParametersEvenWhenTheFilterHasDefaults() {
        val key = UiCubeLutFilter().serializationKey
        assertTrue(
            serialization.decodeFilters(key, false).single() is VideoFilter.CubeLut
        )
        val result = runCatching { serialization.decodeFilters(key, true) }
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun qrRestoresOneChainWithoutLocalFiles() = withInteractor(
        block = { interactor ->
            val filters = listOf(
                UiSketchFilter(),
                GlowFilter(VideoFilterValues.glow(0.36f)).toUiFilter().apply { isVisible = false },
                UiChromaKeyFilter()
            )
            val template = TemplateFilter("Эскиз", filters)
            val code = requireNotNull(interactor.convertTemplateFilterToString(template))
            assertEquals(0, interactor.addTemplateFilterFromString(code.take(32)))
            assertEquals(0, interactor.addTemplateFilterFromString("https://example.org"))
            assertTrue(interactor.getTemplateFilters().first().isEmpty())
            assertEquals(1, interactor.addTemplateFilterFromString(code))
            assertTemplates(listOf(template), interactor.getTemplateFilters().first())
        }
    )

    @Test
    fun lookupFiltersAreRejectedEvenWhenDisabled() = withInteractor(
        block = { interactor ->
            val original = TemplateFilter("Original", listOf(UiGlowFilter()))
            interactor.addTemplateFilter(original)
            val lookups = listOf(
                UiCubeLutFilter(),
                UiLUT512x512Filter()
            )
            for (lookup in lookups) {
                val uri = "content://samples/private"
                val value = if (lookup is VideoFilter.CubeLut) {
                    VideoFilterValues.cubeLut(FileModel(uri), intensity = 1f)
                } else VideoFilterValues.lut512x512(ImageModel(uri), intensity = 1f)

                val loaded = lookup.copy(value)
                val hidden = loaded.copy(loaded.value).apply { isVisible = false }
                for (filter in listOf(lookup, loaded, hidden)) {
                    val template = TemplateFilter("Edited", original.filters + filter)
                    val templates = listOf(template)
                    val encoded = runCatching { serialization.encodeTemplates(templates) }
                    assertTrue(encoded.exceptionOrNull() is IllegalArgumentException)
                    assertNull(interactor.convertTemplateFilterToString(template))
                    val save = runCatching {
                        interactor.addTemplateFilter(template, originalName = original.name)
                    }
                    assertTrue(save.exceptionOrNull() is IllegalArgumentException)
                    val export = runCatching {
                        interactor.exportTemplateFilters(
                            templateFilters = templates,
                            destination = StreamWriteable(ByteArrayOutputStream())
                        )
                    }
                    assertTrue(export.exceptionOrNull() is IllegalArgumentException)
                }
            }
            assertTemplates(listOf(original), interactor.getTemplateFilters().first())
        }
    )

    @Test
    fun importingSelectedTemplatesPreservesParametersAndLocalPreferences() =
        withInteractor(
            block = { interactor ->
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
                selected.forEach { interactor.addTemplateFilter(it) }
                val other = TemplateFilter("Other", listOf(UiSepiaFilter()))
                interactor.addTemplateFilter(other)
                interactor.toggleFavorite(UiSepiaFilter())
                interactor.addRecentFilters(listOf(UiFilmGrainFilter()))
                val output = ByteArrayOutputStream()
                interactor.exportTemplateFilters(
                    templateFilters = selected,
                    destination = StreamWriteable(output)
                )
                interactor.removeTemplateFilters(selected.map { it.name })
                assertTemplates(listOf(other), interactor.getTemplateFilters().first())

                val archive = output.toByteArray()
                repeat(2) {
                    assertEquals(2, interactor.importArchive(archive.inputStream()))
                }
                assertTemplates(listOf(other) + selected, interactor.getTemplateFilters().first())
                assertTrue(interactor.getFavoriteFilters().first().single() is VideoFilter.Sepia)
                assertTrue(interactor.getRecentFilters().first().single() is VideoFilter.FilmGrain)
            }
        )

    @Test
    fun cancellingAnImportBeforePublishingKeepsExistingTemplates() = withInteractor(
        block = { interactor ->
            val original = TemplateFilter("Original", listOf(UiSepiaFilter()))
            interactor.addTemplateFilter(original)
            val output = ByteArrayOutputStream()
            val imported = TemplateFilter(
                name = "Imported",
                filters = listOf(GlowFilter(VideoFilterValues.glow(0.36f)))
            )
            interactor.exportTemplateFilters(
                templateFilters = listOf(imported),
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
                    interactor.importArchive(archive)
                }
                job.join()
                assertTrue(job.isCancelled)
            }
            assertTemplates(listOf(original), interactor.getTemplateFilters().first())
        }
    )

    @Test
    fun archiveContainsOneFilePerTemplateInSelectionOrder() {
        val templates = listOf(
            TemplateFilter("First", listOf(UiGlowFilter().apply { isVisible = false })),
            TemplateFilter("Second", listOf(UiSepiaFilter()))
        )
        val output = ByteArrayOutputStream()
        serialization.writeVideoFilterTemplates(templates, output)
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            val restored = templates.mapIndexed { index, template ->
                assertEquals("${index + 1}_${template.name}.imtbx_template", zip.nextEntry.name)
                val content = zip.readBytes().decodeToString()
                assertEquals(serialization.encodeTemplateFilter(template), content)
                serialization.decodeTemplateFilter(content)
            }
            assertTemplates(templates, restored)
            assertNull(zip.nextEntry)
        }
    }

    @Test
    fun chromaBackgroundStaysLocal() = withInteractor(
        block = { interactor ->
            val params = ChromaKeyFilterCodec.Default.copy(
                background = FileModel("content://private/video")
            )
            val template = TemplateFilter("Local", listOf(ChromaKeyFilter(params)))
            interactor.addTemplateFilter(template)
            val templates = listOf(template)
            assertTemplates(templates, interactor.getTemplateFilters().first())
            assertNull(interactor.convertTemplateFilterToString(template))
            val export = runCatching {
                interactor.exportTemplateFilters(
                    templates,
                    StreamWriteable(ByteArrayOutputStream())
                )
            }
            assertTrue(export.exceptionOrNull() is IllegalArgumentException)
        }
    )

    @Test
    fun archiveCannotLoadLocalMediaOrDropIncompleteFilters() = withInteractor(
        block = { interactor ->
            val glow = UiGlowFilter().serializationKey
            val invalid = listOf(
                UiCubeLutFilter().serializationKey to "v1|",
                UiLUT512x512Filter().serializationKey to "v1|",
                UiChromaKeyFilter().serializationKey to
                        "v1|background=Y29udGVudDovL3ByaXZhdGUvdmlkZW8=",
                UiDenoiseFilter().serializationKey to
                        "v1|radius=MTAw",
                UiColorBalanceFilter().serializationKey to
                        "v1|adjustments=MA==",
                glow to "v1|amount=~",
                glow to "v1|amount=MA==|amount=MQ==",
                glow to "v1|unknown=MA==",
                glow to "v1|amount=YmFk",
                "Unknown" to "v1|"
            )
            val first = serialization.encodeTemplateFilter(
                TemplateFilter("First", listOf(GlowFilter(VideoFilterValues.glow(0.5f))))
            )
            val name = "Second"
            for ([key, value] in invalid) {
                val paramsKey = GeneratedVideoFilterRegistry.registrations
                    .firstOrNull { it.storedKey == key }?.paramsKey ?: "Unknown"
                val second = "https://github.com/T8RIN/ImageToolbox?$name+$key:$paramsKey:$value"
                val output = ByteArrayOutputStream()
                output.createZip { zip ->
                    zip.putEntry(name = "1_First.imtbx_template", input = first.byteInputStream())
                    zip.putEntry(name = "2_Second.imtbx_template", input = second.byteInputStream())
                }
                val result =
                    runCatching { interactor.importArchive(output.toByteArray().inputStream()) }
                assertTrue("$key $value", result.exceptionOrNull() is IllegalArgumentException)
                assertTrue(interactor.getTemplateFilters().first().isEmpty())
            }
        }
    )

    @Test
    fun templateRestoresEditedParameters() = withInteractor(
        block = { interactor ->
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
                createUiVideoFilter(type, value)
            }
            val template = TemplateFilter("Edited", filters)
            interactor.addTemplateFilter(template)
            interactor.toggleFavorite(UiGaussianBlurFilter())
            assertTemplates(listOf(template), interactor.getTemplateFilters().first())
        }
    )

    @Test
    fun templatesRestoreEditorsFromEverySerializableTransformation() = runBlocking {
        val filters = GeneratedVideoFilterCatalog.registrations
            .map { it.create(null) }
            .filter { it.canUseTemplate }
        val template = TemplateFilter("All", filters.map { it.transformation })
        val output = ByteArrayOutputStream()
        serialization.writeVideoFilterTemplates(listOf(template), output)
        val restored = serialization.readVideoFilterTemplates(output.toByteArray().inputStream())
        assertTemplates(listOf(TemplateFilter("All", filters)), restored)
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
            assertTrue(key, saved.isVisible)
        }
    }

    private fun withInteractor(
        block: suspend (AndroidVideoFilterParamsInteractor) -> Unit
    ) = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + Job())
        val store = PreferenceDataStoreFactory.create(scope = scope) {
            temporary.root.resolve("filters.preferences_pb")
        }
        try {
            withTimeout(10_000) {
                block(
                    AndroidVideoFilterParamsInteractor(
                        dataStore = store,
                        serialization = serialization,
                        dispatchersHolder = testDispatchersHolder()
                    )
                )
            }
        } finally {
            scope.cancel()
        }
    }
}