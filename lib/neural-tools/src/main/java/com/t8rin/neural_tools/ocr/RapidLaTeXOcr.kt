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

package com.t8rin.neural_tools.ocr

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.core.graphics.scale
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.imageTensor
import com.t8rin.neural_tools.openImageSession
import com.t8rin.neural_tools.runCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.channelFlow
import org.json.JSONObject
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.roundToInt

object RapidLaTeXOcr {
    private const val RESIZER = "image_resizer.onnx"
    private const val ENCODER = "encoder.onnx"
    private const val DECODER = "decoder.onnx"
    private const val TOKENIZER = "tokenizer.json"
    private const val MAX_WIDTH = 672
    private const val MAX_HEIGHT = 192
    private const val STEP = 32
    private const val MAX_TOKENS = 512

    private val files = ModelFiles(
        "latex-ocr",
        ModelFiles.Model(RESIZER, 38_967_751),
        ModelFiles.Model(ENCODER, 89_008_136),
        ModelFiles.Model(DECODER, 50_952_726),
        ModelFiles.Model(TOKENIZER, 24_174)
    )

    fun isDownloaded() = files.isDownloaded()

    fun startDownload() = channelFlow {
        files.download {
            send(
                DownloadProgress(
                    currentPercent = it,
                    currentTotalSize = files.totalSize
                )
            )
        }
    }

    suspend fun recognize(source: Bitmap): String {
        val bitmap = cropFormula(source) ?: return ""
        try {
            val input = resizeFormula(bitmap)
            val context = openImageSession(files.file(ENCODER)).use { session ->
                input.tensor().use { tensor ->
                    session.runCancellable(mapOf("input" to tensor)).use { output ->
                        val encoded = output[0] as OnnxTensor
                        OnnxTensor.createTensor(
                            OrtEnvironment.getEnvironment(),
                            encoded.floatBuffer,
                            encoded.info.shape
                        )
                    }
                }
            }
            val ids = context.use { decode(it) }
            val vocab = JSONObject(files.file(TOKENIZER).readText())
                .getJSONObject("model").getJSONObject("vocab")
            val tokens = vocab.keys().asSequence().associateBy { vocab.getInt(it).toLong() }
            return ids.asSequence().filter { it > 2L }.mapNotNull(tokens::get)
                .joinToString("")
                .replace('Ġ', ' ').replace('Ċ', '\n').replace('č', '\r')
                .toByteArray(Charsets.ISO_8859_1).decodeToString()
                .trim()
        } finally {
            if (bitmap !== source) bitmap.recycle()
        }
    }

    private suspend fun cropFormula(source: Bitmap): Bitmap? {
        val scale = minOf(1f, 1600f / maxOf(source.width, source.height))
        val bitmap = source.scale(
            (source.width * scale).roundToInt().coerceAtLeast(1),
            (source.height * scale).roundToInt().coerceAtLeast(1)
        )
        try {
            val grayscale = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(grayscale, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            val job = currentCoroutineContext()
            val whiteOnTransparent = bitmap.hasAlpha() && grayscale.all { color ->
                Color.alpha(color) == 0 || (color or Color.BLACK) == Color.WHITE
            }
            val background = if (whiteOnTransparent) 0 else 255
            var min = 255
            var max = 0
            var sum = 0L
            for (y in 0 until bitmap.height) {
                job.ensureActive()
                for (x in 0 until bitmap.width) {
                    val index = y * bitmap.width + x
                    val color = grayscale[index]
                    val alpha = Color.alpha(color)
                    val luminance = (Color.red(color) * 0.299f + Color.green(color) * 0.587f +
                            Color.blue(color) * 0.114f).roundToInt()
                    val gray = (luminance * alpha + background * (255 - alpha) + 127) / 255
                    grayscale[index] = gray
                    min = minOf(min, gray)
                    max = maxOf(max, gray)
                    sum += gray
                }
            }
            if (max == min) return null
            val invert = 2 * sum < (max + min).toLong() * grayscale.size
            val bounds = Rect(bitmap.width, bitmap.height, 0, 0)
            for (y in 0 until bitmap.height) {
                job.ensureActive()
                for (x in 0 until bitmap.width) {
                    val index = y * bitmap.width + x
                    val normalized = (grayscale[index] - min) * 255 / (max - min)
                    val value = if (invert) 255 - normalized else normalized
                    if (value < 128) {
                        bounds.left = minOf(bounds.left, x)
                        bounds.top = minOf(bounds.top, y)
                        bounds.right = maxOf(bounds.right, x + 1)
                        bounds.bottom = maxOf(bounds.bottom, y + 1)
                    }
                    grayscale[index] = Color.rgb(value, value, value)
                }
            }
            return Bitmap.createBitmap(
                grayscale, bounds.top * bitmap.width + bounds.left, bitmap.width,
                bounds.width(), bounds.height(), Bitmap.Config.ARGB_8888
            )
        } finally {
            if (bitmap !== source) bitmap.recycle()
        }
    }

    private suspend fun resizeFormula(bitmap: Bitmap): FormulaInput =
        openImageSession(files.file(RESIZER)).use { session ->
            var scale =
                minOf(1f, MAX_WIDTH.toFloat() / bitmap.width, MAX_HEIGHT.toFloat() / bitmap.height)
            var input = prepare(bitmap, scale)
            repeat(10) {
                val predicted = input.tensor().use { tensor ->
                    session.runCancellable(mapOf("input" to tensor)).use {
                        val logits = (it[0] as OnnxTensor).floatBuffer
                        (argmax(logits, 0, logits.limit()) + 1) * STEP
                    }
                }
                if (predicted == input.width) return@use input
                val next = minOf(
                    scale * predicted / input.width,
                    MAX_WIDTH.toFloat() / bitmap.width,
                    MAX_HEIGHT.toFloat() / bitmap.height
                )
                val resized = prepare(bitmap, next)
                if (resized.width == input.width && resized.height == input.height) return@use input
                input = resized
                scale = next
            }
            input
        }

    private fun prepare(bitmap: Bitmap, scale: Float): FormulaInput {
        val width = (bitmap.width * scale).roundToInt().coerceIn(1, MAX_WIDTH)
        val height = (bitmap.height * scale).roundToInt().coerceIn(1, MAX_HEIGHT)
        val paddedWidth = (width + STEP - 1) / STEP * STEP
        val paddedHeight = (height + STEP - 1) / STEP * STEP
        val pixels = IntArray(width * height)
        val scaled = bitmap.scale(width, height)
        try {
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
        val values = FloatArray(paddedWidth * paddedHeight) { (1f - 0.7931f) / 0.1738f }
        for (y in 0 until height) {
            for (x in 0 until width) {
                values[y * paddedWidth + x] =
                    (Color.red(pixels[y * width + x]) / 255f - 0.7931f) / 0.1738f
            }
        }
        return FormulaInput(paddedWidth, paddedHeight, values)
    }

    private suspend fun decode(context: OnnxTensor): List<Long> =
        openImageSession(files.file(DECODER)).use { session ->
            val env = OrtEnvironment.getEnvironment()
            val tokens = mutableListOf(1L)
            repeat(MAX_TOKENS) {
                val next = OnnxTensor.createTensor(
                    env, LongBuffer.wrap(tokens.toLongArray()), longArrayOf(1, tokens.size.toLong())
                ).use { input ->
                    OnnxTensor.createTensor(env, arrayOf(BooleanArray(tokens.size) { true }))
                        .use { mask ->
                            session.runCancellable(
                                mapOf(
                                    "x" to input,
                                    "mask" to mask,
                                    "context" to context
                                )
                            )
                                .use { result ->
                                    val logits = result[0] as OnnxTensor
                                    val size = logits.info.shape.last().toInt()
                                    val values = logits.floatBuffer
                                    argmax(values, values.limit() - size, size).toLong()
                                }
                        }
                }
                if (next == 2L) return@use tokens
                tokens += next
            }
            tokens
        }

    private fun argmax(values: FloatBuffer, offset: Int, count: Int): Int {
        var best = 0
        for (index in 1 until count) {
            if (values[offset + index] > values[offset + best]) best = index
        }
        return best
    }

    private class FormulaInput(val width: Int, val height: Int, val values: FloatArray) {
        fun tensor() = imageTensor(values, 1, 1, height, width)
    }
}
