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

package com.t8rin.neural_tools.search

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.t8rin.neural_tools.CpuModel
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.NeuralTool
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.Closeable
import java.io.File
import java.lang.ref.SoftReference

/**
 * OpenAI CLIP ViT-B/32 visual encoder (MIT), with multilingual DistilBERT text embeddings (Apache-2.0).
 * https://github.com/openai/CLIP
 * https://huggingface.co/Xenova/clip-vit-base-patch32/tree/d15189d7028b43f1d3e65039190477f6af591c2a
 * https://huggingface.co/sentence-transformers/clip-ViT-B-32-multilingual-v1/tree/58edf8cada9e398793dca955574a48cbb7f18be2
 *
 * Sessions are owned by the caller and must be opened off the main thread and closed after use.
 */
object ClipImageSearch : NeuralTool() {
    const val TEXT_CONTEXT_LENGTH = ClipTokenizer.CONTEXT_LENGTH

    private const val IMAGE = "visual_quant.tflite"
    private const val TEXT = "textual_multilingual_quant.tflite"
    private const val VOCABULARY = "vocab.txt"

    private val models by lazy {
        ModelFiles(
            "clip",
            ModelFiles.Model(
                name = IMAGE,
                size = 91_720_320L,
                sha256 = "c64e49d52da94b1d4491294b50b22c1536b5852fd84a2f3f4a9a9e942b89fe7a"
            ),
            ModelFiles.Model(
                name = TEXT,
                size = 137_186_120L,
                sha256 = "2fb4b8c0e06a60eecab1910a2c7c397d29b9c3f349173d8cce3519e40b69df34"
            ),
            ModelFiles.Model(
                name = VOCABULARY,
                size = 995_526L,
                sha256 = "fe0fda7c425b48c516fc8f160d594c8022a0808447475c1a7c6d6479763f310c"
            ),
            directoryOverride = File(context.filesDir, "ai_models/clip_search")
        )
    }

    private var tokenizer = SoftReference<ClipTokenizer>(null)

    val installedSize get() = models.installedSize

    fun isDownloaded(): Boolean = models.isDownloaded()

    suspend fun download(onProgress: suspend (Float) -> Unit) = models.download(onProgress)

    fun deleteModels() {
        tokenizer.clear()
        models.delete()
        LiteRtSession.clearCache(models.model(IMAGE).sha256)
        LiteRtSession.clearCache(models.model(TEXT).sha256)
    }

    fun openImageEncoder(): ImageEncoder {
        check(isDownloaded()) { "CLIP models are not downloaded" }
        return ImageEncoder(LiteRtSession(models, IMAGE, threads = 6, cacheWeights = true))
    }

    fun openTextEncoder(): TextEncoder {
        check(isDownloaded()) { "CLIP models are not downloaded" }
        val tokenizer = tokenizer.get() ?: models.file(VOCABULARY).useLines { lines ->
            val vocabulary = HashMap<String, Int>()
            lines.forEachIndexed { index, token -> vocabulary[token] = index }
            ClipTokenizer(vocabulary).also { this.tokenizer = SoftReference(it) }
        }
        return TextEncoder(
            session = CpuModel(models, TEXT, threads = 6),
            tokenizer = tokenizer
        )
    }

    class ImageEncoder internal constructor(
        private val session: LiteRtSession
    ) : Closeable {

        suspend fun encode(bitmap: Bitmap): FloatArray {
            currentCoroutineContext().ensureActive()
            val embedding = session.run(preprocess(bitmap))
            currentCoroutineContext().ensureActive()
            return embedding.normalizeClipEmbedding()
        }

        override fun close() = session.close()

        private fun preprocess(bitmap: Bitmap): FloatArray {
            val result = createBitmap(IMAGE_SIZE, IMAGE_SIZE)
            try {
                // Resize the shorter side to 224, then take the centered 224 x 224 crop.
                val scale = IMAGE_SIZE.toFloat() / minOf(bitmap.width, bitmap.height)
                val width = (bitmap.width * scale).toInt().coerceAtLeast(IMAGE_SIZE)
                val height = (bitmap.height * scale).toInt().coerceAtLeast(IMAGE_SIZE)
                val left = (IMAGE_SIZE - width) / 2f
                val top = (IMAGE_SIZE - height) / 2f
                Canvas(result).drawBitmap(
                    bitmap,
                    null,
                    RectF(left, top, left + width, top + height),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                val pixels = IntArray(IMAGE_SIZE * IMAGE_SIZE)
                result.getPixels(pixels, 0, IMAGE_SIZE, 0, 0, IMAGE_SIZE, IMAGE_SIZE)
                return FloatArray(pixels.size * 3).apply {
                    pixels.forEachIndexed { index, pixel ->
                        this[index] = ((pixel shr 16 and 0xff) / 255f - 0.48145467f) / 0.26862955f
                        this[index + pixels.size] =
                            ((pixel shr 8 and 0xff) / 255f - 0.4578275f) / 0.2613026f
                        this[index + pixels.size * 2] =
                            ((pixel and 0xff) / 255f - 0.40821072f) / 0.2757771f
                    }
                }
            } finally {
                result.recycle()
            }
        }

        private companion object {
            const val IMAGE_SIZE = 224
        }
    }

    class TextEncoder internal constructor(
        private val session: CpuModel,
        private val tokenizer: ClipTokenizer
    ) : Closeable {

        suspend fun encode(text: String): FloatArray {
            currentCoroutineContext().ensureActive()
            val tokens = tokenizer.encode(text).inputIds
            session.resizeInput("input", intArrayOf(1, 1, 1, tokens.size))
            val input = FloatArray(tokens.size) { tokens[it].toFloat() }
            val embedding = session.run(input) { it.single().readFloat() }
            currentCoroutineContext().ensureActive()
            return embedding.normalizeClipEmbedding()
        }

        override fun close() = session.close()
    }
}