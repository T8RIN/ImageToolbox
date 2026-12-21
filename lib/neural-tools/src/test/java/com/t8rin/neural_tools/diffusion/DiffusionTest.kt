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

package com.t8rin.neural_tools.diffusion

import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DiffusionTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun importRejectsUnknownPathsIncompleteArchivesAndCorruptWeights() {
        val staging = temporaryFolder.newFolder()
        val graph = DiffusionModel.RealVis.files.first()
        for (entry in listOf("../outside", "LICENSE", graph.path)) {
            val archive = ByteArrayOutputStream()
            ZipOutputStream(archive).use {
                it.putNextEntry(ZipEntry(entry))
                if (entry == graph.path) it.write(ByteArray(graph.size.toInt()))
            }
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    extractDiffusionModel(
                        archive.toByteArray().inputStream(),
                        staging,
                        DiffusionModel.RealVis
                    )
                }
            }
        }
        assertFalse(temporaryFolder.root.resolve("outside").exists())
    }

    @Test
    fun importOnlyExtractsModelFiles() = runBlocking {
        val staging = temporaryFolder.newFolder()
        val path = "tokenizer/tokenizer.json"
        val bytes = "{}".toByteArray()
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
        val model = DiffusionModel(
            title = "Test",
            id = "test",
            archiveSize = 0L,
            channels = 32,
            files = listOf(ModelFile(path, bytes.size.toLong(), hash))
        )
        val archive = ByteArrayOutputStream()
        ZipOutputStream(archive).use { zip ->
            for (name in listOf("notes.txt", path, "tokenizer/config.json", "../outside")) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
            }
        }
        assertEquals(
            model,
            extractDiffusionModel(archive.toByteArray().inputStream(), staging, model)
        )
        assertEquals(staging.resolve(path), staging.walk().single { it.isFile })
        assertFalse(temporaryFolder.root.resolve("outside").exists())
    }

    @Test
    fun generatorKeepsNativeSizeUpTo1024() {
        for (model in DiffusionModel.entries.filter { it.isTransformer }) {
            for (size in listOf(
                IntegerSize(768, 513),
                IntegerSize(1024, 1024),
                IntegerSize(511, 1024)
            )) {
                assertEquals(size, model.renderSize(size))
            }
            assertEquals(IntegerSize(512, 1024), model.renderSize(IntegerSize(768, 1536)))
            assertEquals(IntegerSize(1024, 1), model.renderSize(IntegerSize(2048, 1)))
            assertFalse(model.canOutpaint)
        }
        val large = IntegerSize(1536, 1024)
        assertEquals(large, DiffusionModel.EpicRealism.renderSize(large))
        assertEquals(
            IntegerSize(768, 384),
            DiffusionModel.SdxlLightning.renderSize(IntegerSize(512, 256))
        )
    }

    @Test
    fun customArchivesAcceptOnlyPipelineFiles() {
        for (model in listOf(DiffusionModel.DreamShaper, DiffusionModel.SdxlInpainting)) {
            assertTrue(model.files.all { isDiffusionFile(it.path) })
        }
        assertFalse(isDiffusionFile("unet/../model.onnx"))
        assertFalse(isDiffusionFile("vae_encoder/model.onnx/extra"))
        assertFalse(isDiffusionFile("brush_encoder/model.onnx"))
        assertFalse(isDiffusionFile(nsfwModel.path))
        assertFalse(isDiffusionFile("model.json"))
    }

    @Test
    fun customModelsUseTheGraphLayoutWithoutCatalogAddons() {
        fun imported(model: DiffusionModel) = DiffusionModel(
            title = "Custom",
            id = "imported-test",
            archiveSize = 0,
            channels = model.channels,
            files = model.files
        )

        val sd = imported(DiffusionModel.DreamShaper)
        assertTrue(sd.canGenerate)
        assertFalse(sd.supportsPowerPaint)
        assertFalse(sd.isSdxl)

        val xl = imported(DiffusionModel.SdxlInpainting)
        assertTrue(xl.isSdxl)
        assertFalse(xl.canGenerate)
        assertTrue(imported(DiffusionModel.SdxlLightning).canGenerate)
    }

    @Test
    fun packagesContainBothExternalWeightsAndTokenizers() {
        assertEquals(9, DiffusionModel.RealVis.channels)
        assertEquals(4, DiffusionModel.EpicRealism.channels)
        for (model in DiffusionModel.entries - DiffusionModel.PowerPaintV2) {
            val paths = model.files.map { it.path }.toSet()
            assertEquals(model.files.size, paths.size)
            assertTrue(model.files.all { it.sha256.matches(Regex("[0-9a-f]{64}")) && it.size > 0 })
            if (model.isTransformer) {
                assertTrue("tokenizer/tokenizer.json" in paths)
                assertTrue(model.canGenerate)
                assertFalse(model.supportsPowerPaint)
                assertTrue(model.archiveSize > Int.MAX_VALUE)
                assertTrue(model.downloadPath.endsWith("/dit/${model.id}.zip"))
                continue
            }
            for (graph in listOf("unet", "text_encoder", "vae_encoder", "vae_decoder")) {
                assertTrue("$graph/model.onnx" in paths)
            }
            val weights = if (model.isSdxl) "model.onnx.data" else "model_int8.onnx.data"
            assertTrue("text_encoder/$weights" in paths)
            assertTrue("unet/$weights" in paths)
            if (model.isSdxl) {
                assertTrue("text_encoder_2/model.onnx" in paths)
                assertTrue("text_encoder_2/$weights" in paths)
            }
            assertTrue("tokenizer/vocab.json" in paths)
            assertTrue("tokenizer/merges.txt" in paths)
        }
    }

    @Test
    fun powerPaintSharesOneSetOfWeightsAcrossStandardSd15Models() {
        val addon = DiffusionModel.PowerPaintV2
        val bases = DiffusionModel.entries.filter { it.supportsPowerPaint }
        assertEquals(7, bases.size)
        val paths = addon.files.map { it.path }
        assertTrue("brush_encoder/model.onnx" in paths)
        assertTrue("brush_encoder/model_int8.onnx.data" in paths)
        assertEquals(1, paths.count { it == "unet/brush.data" })
        for (base in bases) {
            assertTrue("unet/${base.id}.onnx" in paths)
            assertEquals(4, base.channels)
            assertFalse(base.isSdxl)
        }
        assertEquals(bases.size + 3, paths.size)
        assertTrue(addon.size < DiffusionModel.EpicRealism.size)
    }

    @Test
    fun sdxlInpaintingUsesTheSelectedStepCountAndLeadingSchedule() {
        val model = DiffusionModel.SdxlInpainting
        assertFalse(model.canGenerate)
        assertTrue(model.isSdxl)
        assertEquals(9, model.channels)
        for (steps in listOf(2, 15, 20, 30, 50)) {
            val params = DiffusionParams(steps = steps)
            val background = DdimScheduler(model, params)
            val prompted = DdimScheduler(model, params.copy(prompt = "mountains"))
            for (scheduler in listOf(background, prompted)) {
                assertEquals(steps, scheduler.steps)
                assertEquals(1, scheduler.timestep(steps - 1))
                for (i in 1 until steps) {
                    assertTrue(scheduler.timestep(i) < scheduler.timestep(i - 1))
                }
            }
            assertEquals((steps - 1) * (1000 / steps) + 1, prompted.timestep(0))
            assertTrue(background.timestep(0) < prompted.timestep(0))
        }
    }

    @Test
    fun marginsRequireAtLeastOnePositiveSide() {
        assertTrue(OutpaintMargins(0, 1, 0, 0).isValid)
        assertFalse(OutpaintMargins(0, 0, 0, 0).isValid)
        assertFalse(OutpaintMargins(left = -1).isValid)
        assertFalse(OutpaintMargins(bottom = 2049).isValid)
    }

    @Test
    fun sourceStrengthSelectsTheDenoisingStepsAndInitialNoise() {
        val scheduler = DdimScheduler(20)
        assertEquals(19, scheduler.startStep(1))
        assertEquals(7, scheduler.startStep(65))
        assertEquals(0, scheduler.startStep(100))
        val latent = FloatArray(2)
        scheduler.addNoise(19, floatArrayOf(1f, 0f), floatArrayOf(0f, 1f), latent)
        assertTrue(latent[0] > latent[1])
        scheduler.addNoise(0, floatArrayOf(1f, 0f), floatArrayOf(0f, 1f), latent)
        assertTrue(latent[0] < latent[1])
    }

    @Test
    fun fourChannelBlendingRestoresAllUnmaskedChannelsAtFinalStep() {
        val scheduler = DdimScheduler(20)
        val noise = FloatArray(8) { 0.1f }
        val latent = noise.copyOf()
        val original = FloatArray(8) { it.toFloat() }
        val mask = floatArrayOf(0f, 1f)
        for (step in 0 until scheduler.steps) {
            if (step > 0) assertTrue(scheduler.timestep(step) < scheduler.timestep(step - 1))
            scheduler.advance(step, latent, noise, noise, 7.5f, original, noise, mask)
        }
        repeat(4) { channel ->
            val i = channel * 2
            assertEquals(original[i], latent[i], 0f)
            assertTrue(latent[i + 1].isFinite() && latent[i + 1] != original[i + 1])
        }
    }

    @Test
    fun softMaskReleasesTheSeamOnlyInLaterSteps() {
        val scheduler = DdimScheduler(4)
        val zeros = FloatArray(3)
        val latent = FloatArray(3)
        val original = FloatArray(3) { 1f }
        val mask = floatArrayOf(0f, 0.5f, 1f)

        scheduler.advance(0, latent, zeros, zeros, 1f, original, zeros, mask)
        assertTrue(latent[0] > 0f)
        assertEquals(latent[0], latent[1], 0f)
        assertEquals(0f, latent[2], 0f)

        latent.fill(0f)
        scheduler.advance(1, latent, zeros, zeros, 1f, original, zeros, mask)
        assertTrue(latent[1] > latent[2] && latent[1] < latent[0])

        latent.fill(0f)
        scheduler.advance(3, latent, zeros, zeros, 1f, original, zeros, mask)
        assertEquals(1f, latent[0], 0f)
        assertEquals(0f, latent[1], 0f)
    }

    @Test
    fun lightningUsesFourTrailingTimestepsAndLargerTiles() {
        val scheduler = DdimScheduler(DiffusionModel.SdxlLightning, DiffusionParams())
        assertEquals(listOf(999, 749, 499, 249), List(scheduler.steps, scheduler::timestep))
        val tiles =
            DiffusionTile.grid(IntegerSize(1408, 768), DiffusionModel.SdxlLightning.tileSize)
        assertEquals(2, tiles.size)
        assertEquals(768, tiles.first().width)
        assertEquals(128, tiles.last().overlapX)
        assertEquals(1408, tiles.last().left + tiles.last().width)
    }

    @Test
    fun gridCoversRequestedSizeWithoutGaps() {
        val default = DiffusionParams.DefaultSize
        assertEquals(IntegerSize(512, 512), default)
        assertEquals(1, DiffusionTile.grid(default).size)
        for (size in listOf(
            IntegerSize(1, 1),
            IntegerSize(577, 299),
            IntegerSize(1024, 769),
            IntegerSize(2048, 2048)
        )) {
            val tiles = DiffusionTile.grid(size)
            val columns = (size.width + VAE_FACTOR - 1) / VAE_FACTOR
            val rows = (size.height + VAE_FACTOR - 1) / VAE_FACTOR
            val covered = BooleanArray(columns * rows)
            for (tile in tiles) {
                assertTrue(tile.width in 64..512 && tile.width % 64 == 0)
                assertTrue(tile.height in 64..512 && tile.height % 64 == 0)
                assertEquals(0, tile.left % VAE_FACTOR)
                assertEquals(0, tile.top % VAE_FACTOR)
                if (tile.left > 0) assertTrue(tile.overlapX >= 128)
                if (tile.top > 0) assertTrue(tile.overlapY >= 128)
                for (y in tile.top / VAE_FACTOR until minOf(
                    rows,
                    (tile.top + tile.height) / VAE_FACTOR
                )) {
                    for (x in tile.left / VAE_FACTOR until minOf(
                        columns,
                        (tile.left + tile.width) / VAE_FACTOR
                    )) {
                        covered[y * columns + x] = true
                    }
                }
            }
            assertTrue(covered.all { it })
        }
    }

    @Test
    fun overlappingWindowsSharePredictionsAndIgnoreSkippedNeighbors() {
        val tiles = DiffusionTile.grid(IntegerSize(896, 512))
        val (left, right) = tiles
        val canvas = DiffusionCanvas(tiles)
        val a = FloatArray(4 * left.area)
        val b = FloatArray(4 * right.area) { 1f }
        canvas.beginStep()
        canvas.write(left, a)
        canvas.write(right, b)
        canvas.read(left, a)
        canvas.read(right, b)
        val overlap = right.overlapX / VAE_FACTOR
        repeat(overlap) { x ->
            assertEquals(a[left.columns - overlap + x], b[x], 0f)
            assertTrue(b[x] > 0f && b[x] < 1f)
            if (x > 0) assertTrue(b[x] > b[x - 1])
        }

        canvas.beginStep()
        canvas.write(right, FloatArray(b.size) { -1f })
        canvas.read(right, b)
        assertTrue(b.all { it == -1f })
    }
}