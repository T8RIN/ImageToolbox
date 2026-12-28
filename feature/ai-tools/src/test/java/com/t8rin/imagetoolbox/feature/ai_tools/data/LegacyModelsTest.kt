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

package com.t8rin.imagetoolbox.feature.ai_tools.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files

class LegacyModelsTest {

    @get:Rule
    val files = TemporaryFolder()

    private fun install(path: String) = files.root.resolve(path).apply {
        parentFile?.mkdirs()
        writeText("weights")
    }

    @Test
    fun removesOldDownloadsOnlyOnce() {
        val old = listOf(
            "ai_models/x4v3.onnx",
            "ai_models/import.ORT",
            "ai_models/assistant/max/text.onnx",
            "ai_models/assistant/max/text.onnx.data",
            "ai_models/assistant/max/tokenizer.json",
            "ai_models/assistant/max/.verified",
            "ai_models/paddleocr/English/rec.onnx",
            "ai_models/paddleocr/English/ppocrv5_dict.txt",
            "onnx/diffusion/imported-1/unet/model.onnx",
            "onnx/diffusion/imported-1/unet/weights.pb",
            "gallery-ocr/0.1.0/models/router/script-line.onnx",
            "gallery-ocr/0.1.0/languages/tessdata/eng.traineddata"
        ).map(::install)

        assertTrue(files.root.removeLegacyModels())
        assertTrue(old.none { it.exists() })
        assertFalse(files.root.removeLegacyModels())
    }

    @Test
    fun preservesCurrentModelsAndTheirSharedFiles() {
        val keep = listOf(
            "ai_models/x4v3.tflite",
            "ai_models/assistant/lite/model.litertlm",
            "ai_models/assistant/lite/.verified",
            "ai_models/clip_search/visual_quant.tflite",
            "ai_models/clip_search/vocab.txt",
            "ai_models/diffusion/model/weights.pb",
            "gallery-ocr/0.2.0/models/detector/pp-ocrv5-mobile-det.tflite",
            "assistant/conversation.json",
            "face_detection_yunet_2026may.tflite",
            "imports/original.onnx"
        ).map(::install)
        val encoder = install("ai_models/clip_search/visual_quant.onnx")
        val assistant = install("ai_models/assistant/lite/model.onnx")

        assertTrue(files.root.removeLegacyModels())
        assertFalse(encoder.exists())
        assertFalse(assistant.exists())
        assertTrue(keep.all { it.readText() == "weights" })
    }

    @Test
    fun cleansInterruptedDownloadsWithoutRequestingAnotherDownload() {
        val leftovers = listOf(
            "ai_models/assistant/.lite.download/model.onnx.data",
            "ai_models/assistant/.lite.download/tokenizer_config.json",
            "ai_models/.download-portrait.ort.123.tmp",
            "ai_models/Unlimited-SVG/unlimited_svg_q4.onnx123.download",
            "gallery-ocr/0.1.0.tmp/models/router/script-line.onnx"
        ).map(::install)
        val current = install("ai_models/.download-portrait.tflite.123.tmp")

        assertFalse(files.root.removeLegacyModels())
        assertTrue(leftovers.none { it.exists() })
        assertTrue(current.isFile)
    }

    @Test
    fun doesNotFollowLinkedDirectories() {
        val original = install("originals/model.onnx")
        val link = files.newFolder("ai_models").resolve("linked")
        Files.createSymbolicLink(link.toPath(), original.toPath().parent)

        assertFalse(files.root.removeLegacyModels())
        assertTrue(original.isFile)
    }

    @Test
    fun noNoticeForEmptyInstallOrBundledModel() {
        assertFalse(files.root.removeLegacyModels())
        val bundled = install("ai_models/u2netp.onnx")
        assertFalse(files.root.removeLegacyModels())
        assertFalse(bundled.exists())
    }
}