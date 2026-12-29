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
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterValues
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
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
    fun concurrentEditsKeepFavoritesHistoryAndTemplateLayers() = withProvider(
        block = { provider ->
            val lut = VideoParams.Filters.Lut(
                path = "content://samples/amber.cube",
                table = VideoParams.Filters.Lut.Table(
                    size = 2,
                    colors = IntArray(8)
                )
            )
            val layers = listOf(
                VideoFilter(
                    type = Type.Glow,
                    amount = 35,
                    id = 1
                ),
                VideoFilter(
                    type = Type.CubeLut,
                    lut = lut,
                    id = 2
                ),
                VideoFilter(
                    type = Type.Glow,
                    amount = 75,
                    enabled = false,
                    id = 3
                )
            )
            coroutineScope {
                launch {
                    provider.saveTemplate(
                        name = "Amber",
                        layers = layers
                    )
                }
                launch { provider.toggleFavorite(Type.Glow) }
                launch { provider.addRecent(listOf(Type.CubeLut)) }
            }
            val library = provider.library.first()
            assertEquals(layers.map { it.forTemplate() }, library.templates.getValue("Amber"))
            assertEquals(listOf(Type.Glow), library.favorites)
            assertEquals(listOf(Type.CubeLut), library.recent)

            provider.deleteTemplate("Amber")
            provider.toggleFavorite(Type.Glow)
            val remaining = provider.library.first()
            assertTrue(remaining.templates.isEmpty())
            assertTrue(remaining.favorites.isEmpty())
            assertEquals(library.recent, remaining.recent)
        }
    )

    @Test
    fun reusingAFilterMovesItToTheFrontWithoutGrowingHistory() = withProvider(
        block = { provider ->
            val types = Type.entries.take(22)
            provider.addRecent(types)
            val recent = types.takeLast(20).reversed()
            assertEquals(recent, provider.library.first().recent)

            val reused = recent.last()
            provider.addRecent(listOf(reused, reused))
            assertEquals(listOf(reused) + recent.dropLast(1), provider.library.first().recent)
        }
    )

    @Test
    fun reorderingFavoritesKeepsNewBookmarksAndSkipsRemovedFilters() = withProvider(
        block = { provider ->
            val favorites = listOf(Type.Glow, Type.Sepia, Type.Sketch)
            favorites.forEach { provider.toggleFavorite(it) }
            provider.toggleFavorite(Type.Sepia)
            provider.toggleFavorite(Type.Denoise)
            provider.reorderFavorites(favorites.reversed())
            assertEquals(
                listOf(Type.Sketch, Type.Glow, Type.Denoise),
                provider.library.first().favorites
            )
        }
    )

    @Test
    fun editingATemplateKeepsItsPositionAndUpdatesOnlyItsLayers() = withProvider(
        block = { provider ->
            val layers = listOf(VideoFilter(Type.Glow), VideoFilter(Type.Sepia))
            provider.saveTemplate(
                name = "Original",
                layers = layers
            )
            provider.saveTemplate(
                name = "Copy",
                layers = layers
            )
            provider.saveTemplate(
                name = "Edited",
                layers = layers.reversed(),
                originalName = "Original"
            )
            val templates = provider.library.first().templates
            assertEquals(listOf("Edited", "Copy"), templates.keys.toList())
            assertEquals(layers.reversed(), templates.getValue("Edited"))
            assertEquals(layers, templates.getValue("Copy"))

            provider.saveTemplate(
                name = "Edited",
                layers = layers,
                originalName = "Edited"
            )
            assertEquals(layers, provider.library.first().templates.getValue("Edited"))
        }
    )

    @Test
    fun qrRestoresOneChainWithoutLocalFiles() = withProvider(
        block = { provider ->
            val layers = listOf(
                VideoFilter(
                    type = Type.Sketch,
                    amount = 5
                ),
                VideoFilter(
                    type = Type.Glow,
                    amount = 36,
                    enabled = false
                ),
                VideoFilter(
                    type = Type.CubeLut,
                    enabled = false
                )
            )
            val code = requireNotNull(
                provider.templateString(
                    name = "Эскиз",
                    layers = layers
                )
            )
            assertEquals(0, provider.importTemplate(code.take(32)))
            assertEquals(0, provider.importTemplate("https://example.org"))
            assertTrue(provider.library.first().templates.isEmpty())
            assertEquals(1, provider.importTemplate(code))
            assertEquals(mapOf("Эскиз" to layers), provider.library.first().templates)

            val lut = VideoParams.Filters.Lut(path = "content://samples/amber.cube")
            assertNull(
                provider.templateString(
                    name = "Amber",
                    layers = listOf(
                        VideoFilter(
                            type = Type.CubeLut,
                            lut = lut
                        )
                    )
                )
            )
        }
    )

    @Test
    fun importingSelectedTemplatesPreservesParametersAndLocalPreferences() =
        withProvider(
            block = { provider ->
                val layers = listOf(
                    VideoFilter(
                        type = Type.Glow,
                        amount = 36,
                        enabled = false
                    ),
                    VideoFilter(
                        type = Type.GaussianBlur,
                        parameters = FilterValues.gaussianBlur(
                            radius = 8f,
                            sigma = 3.5f,
                            edgeMode = BlurEdgeMode.Wrap
                        )
                    )
                )
                val selected = mapOf("Warm" to layers, "Soft" to layers.reversed())
                selected.forEach { [name, filters] ->
                    provider.saveTemplate(
                        name = name,
                        layers = filters
                    )
                }
                provider.saveTemplate(
                    name = "Other",
                    layers = listOf(VideoFilter(Type.Sepia))
                )
                provider.toggleFavorite(Type.Sepia)
                provider.addRecent(listOf(Type.FilmGrain))
                val output = ByteArrayOutputStream()
                provider.exportTemplates(
                    templates = selected,
                    destination = StreamWriteable(output)
                )
                provider.deleteTemplates(selected.keys.toList())
                assertEquals(listOf("Other"), provider.library.first().templates.keys.toList())

                val archive = output.toByteArray()
                repeat(2) {
                    assertEquals(2, provider.importArchive(archive.inputStream()))
                }
                val restored = provider.library.first()
                assertEquals(listOf("Other", "Warm", "Soft"), restored.templates.keys.toList())
                assertEquals(selected, restored.templates.filterKeys { it in selected })
                assertEquals(listOf(Type.Sepia), restored.favorites)
                assertEquals(listOf(Type.FilmGrain), restored.recent)
            }
        )

    @Test
    fun cancellingAnImportBeforePublishingKeepsExistingTemplates() = withProvider(
        block = { provider ->
            provider.saveTemplate("Original", listOf(VideoFilter(Type.Sepia)))
            val original = provider.library.first()
            val output = ByteArrayOutputStream()
            provider.exportTemplates(
                templates = mapOf("Imported" to listOf(VideoFilter(Type.Glow, amount = 36))),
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
            assertEquals(original, provider.library.first())
        }
    )

    @Test
    fun archiveEmbedsSharedLutOnceWithoutExposingItsSourcePath() = runBlocking {
        val lut = VideoParams.Filters.Lut(path = "content://samples/private.cube")
        val layer = VideoFilter(
            type = Type.CubeLut,
            lut = lut
        )
        val output = ByteArrayOutputStream()
        val cube = "LUT_3D_SIZE 2\n" + "0 0 0\n".repeat(8)
        testJsonParser().writeVideoFilterTemplates(
            templates = mapOf("First" to listOf(layer), "Second" to listOf(layer)),
            output = output,
            openLut = { cube.byteInputStream() }
        )
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            assertEquals("video_filter_templates.json", zip.nextEntry.name)
            val json = zip.readBytes().decodeToString()
            assertTrue(lut.path !in json)
            assertEquals("lut_0.cube", zip.nextEntry.name)
            assertEquals(cube, zip.readBytes().decodeToString())
            assertNull(zip.nextEntry)
        }
    }

    @Test
    fun archiveCannotLoadLocalMediaOrDropIncompleteLayers() = withProvider(
        block = { provider ->
            val key = VideoFilter.ChromaKey(backgroundUri = "content://private/video")
            val invalid = listOf(
                VideoFilter(Type.CubeLut),
                VideoFilter(
                    type = Type.ChromaKey,
                    chromaKey = key
                ),
                VideoFilter(
                    type = Type.CubeLut,
                    lut = VideoParams.Filters.Lut("file:///private/example.cube")
                ),
                VideoFilter(
                    type = Type.CubeLut,
                    lut = VideoParams.Filters.Lut("lut_0.cube")
                ),
                VideoFilter(
                    type = Type.Denoise,
                    detail = 100
                )
            )
            invalid.forEach { layer ->
                val library = VideoFilterLibrary(
                    templates = mapOf(
                        "First" to listOf(VideoFilter(Type.Glow)),
                        "Second" to listOf(layer)
                    )
                )
                val json = requireNotNull(testJsonParser().encodeVideoFilterLibrary(library))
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
                assertTrue(result.exceptionOrNull() is IllegalArgumentException)
            }
            assertTrue(provider.library.first().templates.isEmpty())
        }
    )

    @Test
    fun templateRestoresEditedParameters() = withProvider(
        block = { provider ->
            val dark = ColorModel(0xFF193948.toInt())
            val light = ColorModel(0xFFF7C958.toInt())
            val parameters = mapOf(
                Type.Grayscale to FilterValues.grayscale(
                    colorRed = 0.2f,
                    colorGreen = 0.7f,
                    colorBlue = 0.1f
                ),
                Type.Saturation to FilterValues.saturation(
                    strength = 1.2f,
                    enableTonemapping = false
                ),
                Type.WhiteBalance to FilterValues.whiteBalance(
                    temperature = 5100f,
                    tint = -12f
                ),
                Type.ColorBalance to FilterValues.colorBalance(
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
                Type.Levels to FilterValues.levels(
                    lowInput = 0.1f,
                    highInput = 0.9f,
                    lowOutput = 0.2f,
                    highOutput = 0.8f
                ),
                Type.Haze to FilterValues.haze(
                    distance = 0.3f,
                    slope = -0.1f
                ),
                Type.Monochrome to FilterValues.monochrome(
                    intensity = 0.6f,
                    color = dark
                ),
                Type.Vignette to FilterValues.vignette(
                    start = 0.4f,
                    end = 0.9f,
                    color = dark
                ),
                Type.FilmGrain to FilterValues.filmGrain(
                    size = 3f,
                    intensity = 0.4f,
                    sizeVariation = 0.3f,
                    exposureDependence = 0.1f,
                    colorGrain = 0.25f,
                    seed = 12
                ),
                Type.Bloom to FilterValues.bloom(
                    threshold = 0.4f,
                    intensity = 0.7f,
                    radius = 17,
                    softKnee = 0.3f,
                    exposure = 0.1f,
                    gamma = 0.8f
                ),
                Type.Crosshatch to FilterValues.crosshatch(
                    spacing = 0.024f,
                    lineWidth = 0.004f
                ),
                Type.Toon to FilterValues.toon(
                    threshold = 0.35f,
                    quantizationLevels = 8f
                ),
                Type.FalseColor to FilterValues.falseColor(
                    darkColor = dark,
                    lightColor = light
                ),
                Type.Swirl to FilterValues.swirlDistortion(
                    radius = 0.45f,
                    angle = 0.8f,
                    centerX = 0.1f,
                    centerY = 0.6f
                ),
                Type.Bulge to FilterValues.bulgeDistortion(
                    radius = 0.3f,
                    scale = 0.8f
                ),
                Type.GlassSphere to FilterValues.glassSphereRefraction(
                    radius = 0.3f,
                    refractiveIndex = 0.8f
                ),
                Type.Refraction to FilterValues.sphereRefraction(
                    radius = 0.1f,
                    refractiveIndex = 0.9f
                ),
                Type.Kaleidoscope to FilterValues.kaleidoscope(
                    angle = 0.2f,
                    angle2 = 0.3f,
                    centreX = 0.4f,
                    centreY = 0.6f,
                    sides = 7,
                    radius = 0.2f
                ),
                Type.CrtCurvature to FilterValues.crtCurvature(
                    curvature = 0.1f,
                    vignette = 0.35f,
                    chroma = 0.01f
                ),
                Type.BilateralBlur to FilterValues.bilaterialBlur(
                    radius = 6,
                    spatialSigma = 8f,
                    rangeSigma = 1.5f,
                    edgeMode = BlurEdgeMode.Clamp
                ),
                Type.GaussianBlur to FilterValues.gaussianBlur(
                    radius = 12f,
                    sigma = 4.5f,
                    edgeMode = BlurEdgeMode.Wrap
                ),
                Type.MotionBlur to FilterValues.motionBlur(
                    kernelSize = 11,
                    angle = 70f,
                    edgeMode = BlurEdgeMode.Reflect
                ),
                Type.ZoomBlur to FilterValues.zoomBlur(
                    blurCenterX = 0.3f,
                    blurCenterY = 0.9f,
                    blurSize = 2f
                ),
                Type.TiltShift to FilterValues.radialTiltShift(
                    blurRadius = 11f,
                    sigma = 6f,
                    anchorX = 0.3f,
                    anchorY = 0.7f,
                    holeRadius = 0.4f
                ),
                Type.Vhs to FilterValues.vhs(
                    seed = 5f,
                    strength = 2f
                ),
                Type.Glitch to FilterValues.glitch(
                    amount = 12f,
                    seed = 8f,
                    repeatCount = 4f
                ),
                Type.Dilation to FilterValues.dilation(
                    justSize = 13f,
                    useCircleKernel = false
                ),
                Type.Erode to FilterValues.erode(
                    justSize = 5f,
                    useCircleKernel = false
                ),
                Type.CirclePixelation to FilterValues.circlePixelation(layers = 42f),
                Type.DiamondDithering to FilterValues.diamondDithering(
                    threshold = 127f,
                    grayscale = true
                ),
                Type.DistortPerspective to FilterValues.distortPerspective(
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
            val layers = parameters.map { [type, value] ->
                VideoFilter(
                    type = type,
                    parameters = value
                )
            }
            provider.saveTemplate(
                name = "Edited",
                layers = layers
            )
            provider.toggleFavorite(Type.GaussianBlur)
            val restored = provider.library.first().templates.getValue("Edited")
            assertEquals(layers.map { it.type }, restored.map { it.type })
            layers.zip(restored).forEach { [original, saved] ->
                assertEquals(original.type.name, original, saved)
            }
        }
    )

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