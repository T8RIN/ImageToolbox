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

package com.t8rin.imagetoolbox.feature.ai_tools.domain.model

import com.t8rin.neural_tools.diffusion.DiffusionModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NeuralModelImportTest {
    private val unknown = "0".repeat(64)

    @Test
    fun renamedModelIsRecognizedByDigest() {
        val model = requireNotNull(NeuralModel.find("contour.tflite"))
        assertSame(
            model,
            NeuralModel.forImport("copy.tflite", model.checksum!!, model.downloadSize)
        )
        assertThrows(IllegalArgumentException::class.java) {
            NeuralModel.forImport("unknown.bin", unknown, model.downloadSize)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NeuralModel.forImport(model.name, unknown, model.downloadSize)
        }
    }

    @Test
    fun diffusionArchivesMatchTheCatalogAndRequireZipImport() {
        val models = NeuralModel.entries.filter { it.type == NeuralModel.Type.DIFFUSION }
        assertEquals(
            DiffusionModel.entries - DiffusionModel.PowerPaintV2,
            models.map { it.diffusion })
        assertEquals(
            listOf(DiffusionModel.PowerPaint, DiffusionModel.SdxlInpainting),
            models.filterNot { it.canGenerate }.map { it.diffusion }
        )
        for (model in models) {
            val diffusion = requireNotNull(model.diffusion)
            assertSame(model, NeuralModel.find("${diffusion.id}.zip"))
            assertEquals(diffusion.downloadUrl, model.downloadUrl)
            assertEquals(diffusion.title, model.title)
            assertEquals(diffusion.downloadSize, model.downloadSize)
            assertTrue(requireNotNull(model.speed).speedValue > 0f)
            assertThrows(IllegalArgumentException::class.java) {
                NeuralModel.forImport("copy.tflite", model.checksum!!, diffusion.archiveSize)
            }
        }
    }

    @Test
    fun generatorOnlyModelsRequireInstructionsForPhotoEdits() {
        val models = NeuralModel.entries.filterNot { it.canProcess }
        assertEquals(7, models.size)
        val photo = DiffusionOptions(sourceUri = "content://photo")
        val edit = photo.copy(params = photo.params.copy(prompt = "Make the car red"))
        for (model in models) {
            val diffusion = requireNotNull(model.diffusion)
            assertTrue(model.canGenerate)
            assertFalse(DiffusionOptions().canGenerate(diffusion))
            assertTrue(edit.canGenerate(diffusion))
            assertEquals(
                diffusion == DiffusionModel.ZImageTurbo || diffusion == DiffusionModel.Krea2Turbo,
                photo.canGenerate(diffusion)
            )
        }
        assertTrue(photo.canGenerate(DiffusionModel.EpicRealism))
    }

    @Test
    fun renamedDenoiserKeepsItsTileLimit() {
        val denoiser = requireNotNull(NeuralModel.find("scunet_color_15_fp16.tflite"))
        val model = NeuralModel.forImport("copy.tflite", denoiser.checksum!!, denoiser.downloadSize)
        assertEquals(256, model.fixedTileSize)
        assertEquals("scunet_color_15_fp16.tflite", model.name)
        assertThrows(IllegalArgumentException::class.java) {
            NeuralModel.forImport(model.name, unknown, 100)
        }
    }

    @Test
    fun renamedGrayscaleDenoiserKeepsDynamicTiles() {
        for (level in listOf(25, 50)) {
            val denoiser = requireNotNull(NeuralModel.find("scunet_gray_${level}_fp16.tflite"))
            val model =
                NeuralModel.forImport("copy.tflite", denoiser.checksum!!, denoiser.downloadSize)
            assertNull(model.fixedTileSize)
            assertEquals(512, model.maxChunkSize)
            assertFalse(model.channelsFirstOutput)

            val params = SavableNeuralParams.Default
            assertEquals(256, params.withAuxiliaryImage(null, model).chunkSize)
            assertEquals(
                512,
                params.copy(chunkSize = 512).withAuxiliaryImage(null, model).chunkSize
            )
        }
    }

    @Test
    fun renamedDenoiserKeepsVariableTileSize() {
        val denoiser = requireNotNull(NeuralModel.find("nafnet_sidd_width32.tflite"))
        val model = NeuralModel.forImport("copy.tflite", denoiser.checksum!!, denoiser.downloadSize)
        assertNull(model.fixedTileSize)
        assertEquals("nafnet_sidd_width32.tflite", model.name)
    }

    @Test
    fun customModelsKeepTheirOwnNameAndDigest() {
        val model = NeuralModel.forImport("folder/test.tflite", unknown, 512)
        assertTrue(model.isImported)
        assertEquals("test.tflite", model.name)
        assertEquals(unknown, model.checksum)
        assertThrows(IllegalArgumentException::class.java) {
            NeuralModel.forImport(null, unknown, 0)
        }
    }
}
