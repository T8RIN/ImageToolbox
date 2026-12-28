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

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.openLiteRtInterpreter
import com.t8rin.neural_tools.runCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.ByteArrayOutputStream
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

object Pix2TextOcr {
    private const val ENCODER = "encoder_model_quantized.tflite"
    private const val DECODER = "decoder_model_quantized.tflite"
    private const val DECODER_WITH_PAST = "decoder_with_past_model_quantized.tflite"
    private const val TOKENIZER = "tokenizer.json"
    private const val SIDE = 384
    private const val AREA = SIDE * SIDE
    private const val EOS = 2
    private const val MAX_TOKENS = 512

    private val files = ModelFiles(
        "pix2text-mfr-int8-kv",
        ModelFiles.Model(
            name = ENCODER,
            size = 24_022_768L,
            sha256 = "15147cf76627a3fa2d341fffa9516a1ece0b5a1c4a16e2316db9e5d0d797b3ea"
        ),
        ModelFiles.Model(
            name = DECODER,
            size = 8_851_440L,
            sha256 = "5d50c85844e15d67317bfe61cfc28f35ea91486ddcb496a61be6537e0e8d0887"
        ),
        ModelFiles.Model(
            name = DECODER_WITH_PAST,
            size = 8_092_296L,
            sha256 = "cd25b84449a3b7595bae48723ce2e44cac62c750f50d79b71eb33251cfb27f7d"
        ),
        ModelFiles.Model(
            name = TOKENIZER,
            size = 39_161,
            sha256 = "3e2ab757277d22639bec28c9d7972e352d3d1dba223051fa674002dc5ab64df3"
        )
    )

    private val vocabulary by lazy {
        val vocab = JSONObject(files.file(TOKENIZER).readText())
            .getJSONObject("model").getJSONObject("vocab")
        // Inverse byte-to-Unicode map used by the ByteLevel tokenizer.
        val alphabet = ByteArray(324)
        var next = 256
        for (byte in 0..255) {
            val literal = byte in 33..126 || byte in 161..172 || byte in 174..255
            alphabet[if (literal) byte else next++] = byte.toByte()
        }
        Array(vocab.length()) { byteArrayOf() }.apply {
            for (token in vocab.keys()) {
                this[vocab.getInt(token)] = ByteArray(token.length) { alphabet[token[it].code] }
            }
        }
    }

    val installedSize get() = files.installedSize

    fun isDownloaded() = files.isDownloaded()

    suspend fun deleteModel() = files.deleteModel()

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
        val image = prepare(source) ?: return ""
        val encoded = LiteRtSession(files, ENCODER, threads = 6, cacheWeights = true).use {
            it.run(image)
        }
        currentCoroutineContext().ensureActive()
        return openLiteRtInterpreter(files.file(DECODER)).use { first ->
            first.runCancellable {
                runForMultipleInputsOutputs(
                    arrayOf(
                        FloatBuffer.wrap(floatArrayOf(EOS.toFloat())),
                        FloatBuffer.wrap(encoded)
                    ),
                    emptyMap()
                )
            }
            val token = first.nextToken()
            if (token == EOS) return ""
            openLiteRtInterpreter(files.file(DECODER_WITH_PAST)).use { step ->
                decode(first, step, token)
            }
        }
    }

    private suspend fun prepare(source: Bitmap): FloatArray? {
        val scaled = source.scale(SIDE, SIDE)
        val buffer = FloatArray(3 * AREA)
        val row = IntArray(SIDE)
        val job = currentCoroutineContext()
        var minimum = 255
        var maximum = 0
        var sum = 0L
        try {
            val whiteOnTransparent = scaled.hasAlpha() && (0 until SIDE).all { y ->
                scaled.getPixels(row, 0, SIDE, 0, y, SIDE, 1)
                row.all { Color.alpha(it) == 0 || (it or Color.BLACK) == Color.WHITE }
            }
            for (y in 0 until SIDE) {
                job.ensureActive()
                scaled.getPixels(row, 0, SIDE, 0, y, SIDE, 1)
                for (x in row.indices) {
                    val pixel = if (whiteOnTransparent) row[x] and Color.BLACK else row[x]
                    val alpha = Color.alpha(pixel)
                    val index = y * SIDE + x
                    val r = Color.red(pixel)
                    val g = Color.green(pixel)
                    val b = Color.blue(pixel)
                    val gray = 255 - (255 - (r * 299 + g * 587 + b * 114) / 1000) * alpha / 255
                    minimum = minOf(gray, minimum)
                    maximum = maxOf(gray, maximum)
                    sum += gray
                    buffer[index] = channel(r, alpha)
                    buffer[index + AREA] = channel(g, alpha)
                    buffer[index + 2 * AREA] = channel(b, alpha)
                }
            }
        } finally {
            if (scaled !== source) scaled.recycle()
        }
        if (minimum == maximum) return null
        if (2 * sum < (minimum + maximum).toLong() * AREA) {
            for (i in buffer.indices) buffer[i] = -buffer[i]
        }
        return buffer
    }

    private fun channel(value: Int, alpha: Int): Float {
        val opacity = alpha / 255f
        return (value * opacity + 255f * (1f - opacity)) / 255f * 2f - 1f
    }

    private fun Interpreter.nextToken(): Int {
        val scores = getOutputTensor(getOutputIndex("logits")).asReadOnlyBuffer().asFloatBuffer()
        var best = 0
        for (i in 1 until scores.limit()) {
            if (scores[i] > scores[best]) best = i
        }
        return best
    }

    private suspend fun decode(
        first: Interpreter,
        step: Interpreter,
        firstToken: Int
    ): String {
        val dictionary = withContext(Dispatchers.IO) { vocabulary }
        val stream = ByteArrayOutputStream()
        val job = currentCoroutineContext()
        val token = FloatBuffer.allocate(1)
        val inputs = Array<Buffer>(step.inputTensorCount) { token }
        val cache = mutableMapOf<Int, ByteBuffer>()
        val names = Array(step.inputTensorCount) { index ->
            step.getInputTensor(index).name().replaceFirst("past_key_values.", "present.")
        }
        for (index in 1 until inputs.size) {
            val name = names[index]
            if (".encoder." in name) {
                inputs[index] = first.getOutputTensor(first.getOutputIndex(name)).asReadOnlyBuffer()
            } else {
                cache[index] = ByteBuffer.allocateDirect(MAX_TOKENS * 8 * 32 * Float.SIZE_BYTES)
            }
        }

        var next = firstToken
        for (length in 1..MAX_TOKENS) {
            job.ensureActive()
            if (next >= 5) stream.write(dictionary[next])
            if (length == MAX_TOKENS) break

            val previous = if (length == 1) first else step
            for ([index, buffer] in cache) {
                val slot = previous.getOutputIndex(names[index])
                buffer.clear()
                buffer.put(previous.getOutputTensor(slot).asReadOnlyBuffer())
                buffer.flip()
                inputs[index] = buffer.slice().order(ByteOrder.nativeOrder())
            }
            val shape = intArrayOf(1, 8, length, 32)
            for (index in cache.keys) step.resizeInput(index, shape)
            token.put(0, next.toFloat())
            inputs.forEach { it.rewind() }
            step.runForMultipleInputsOutputs(inputs, emptyMap())
            next = step.nextToken()
            if (next == EOS) break
        }
        return stream.toString("UTF-8").trim()
    }
}