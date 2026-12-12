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
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.openImageSession
import com.t8rin.neural_tools.runCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.LongBuffer

object Pix2TextOcr {
    private const val ENCODER = "encoder_model_quantized.onnx"
    private const val DECODER = "decoder_model_quantized.onnx"
    private const val DECODER_WITH_PAST = "decoder_with_past_model_quantized.onnx"
    private const val TOKENIZER = "tokenizer.json"
    private const val SIDE = 384
    private const val AREA = SIDE * SIDE
    private const val EOS = 2
    private const val MAX_TOKENS = 512

    private val files = ModelFiles(
        "pix2text-mfr-int8-kv",
        ModelFiles.Model(
            name = ENCODER,
            size = 23_895_824,
            sha256 = "7a1a0b2152f4b2fc0ab86ca1de47224724e4198ba237f3d75650175427184d12"
        ),
        ModelFiles.Model(
            name = DECODER,
            size = 9_294_554,
            sha256 = "e13b85a47701d8a45754a92109eea0e064d167808f34b64e3ee4a58d672d106d"
        ),
        ModelFiles.Model(
            name = DECODER_WITH_PAST,
            size = 8_021_211,
            sha256 = "8c872acc11d0d8dbb7a07f1da49942456c5cdd5c2fda90fdea2b56c7a35af8e1"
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
        val image = prepare(source) ?: return ""
        val encoded = image.use { tensor ->
            openImageSession(files.file(ENCODER)).use { session ->
                session.runCancellable(mapOf("pixel_values" to tensor))
            }
        }
        val first = encoded.use { result ->
            openImageSession(files.file(DECODER)).use { decoder ->
                token(EOS).use { input ->
                    decoder.runCancellable(
                        mapOf(
                            "input_ids" to input,
                            "encoder_hidden_states" to result[0] as OnnxTensor
                        )
                    )
                }
            }
        }
        return first.use {
            openImageSession(files.file(DECODER_WITH_PAST)).use { step ->
                decode(first, step)
            }
        }
    }

    private suspend fun prepare(source: Bitmap): OnnxTensor? {
        val scaled = source.scale(SIDE, SIDE)
        val buffer = ByteBuffer.allocateDirect(3 * AREA * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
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
                    buffer.put(index, channel(r, alpha))
                    buffer.put(index + AREA, channel(g, alpha))
                    buffer.put(index + 2 * AREA, channel(b, alpha))
                }
            }
        } finally {
            if (scaled !== source) scaled.recycle()
        }
        if (minimum == maximum) return null
        if (2 * sum < (minimum + maximum).toLong() * AREA) {
            for (i in 0 until buffer.capacity()) buffer.put(i, -buffer[i])
        }
        return OnnxTensor.createTensor(
            OrtEnvironment.getEnvironment(), buffer, longArrayOf(1, 3, SIDE.toLong(), SIDE.toLong())
        )
    }

    private fun channel(value: Int, alpha: Int): Float {
        val opacity = alpha / 255f
        return (value * opacity + 255f * (1f - opacity)) / 255f * 2f - 1f
    }

    private fun token(id: Int): OnnxTensor = OnnxTensor.createTensor(
        OrtEnvironment.getEnvironment(),
        LongBuffer.wrap(longArrayOf(id.toLong())),
        longArrayOf(1, 1)
    )

    private suspend fun decode(first: OrtSession.Result, decoder: OrtSession): String {
        val stream = ByteArrayOutputStream()
        val cache = decoder.inputNames
            .filter { it.startsWith("past_key_values.") }
            .associateWith { it.replaceFirst("past_key_values.", "present.") }
        val inputs = HashMap<String, OnnxTensor>()
        var previous = first
        val job = currentCoroutineContext()
        try {
            for (length in 1..MAX_TOKENS) {
                job.ensureActive()
                val scores = (previous.get("logits").get() as OnnxTensor).floatBuffer
                var best = 0
                for (i in 1 until scores.limit()) {
                    if (scores[i] > scores[best]) best = i
                }
                if (best == EOS) break
                if (best >= 5) withContext(Dispatchers.IO) {
                    stream.write(vocabulary[best])
                }
                if (length == MAX_TOKENS) break
                // Cross-attention tensors belong to the first result for the whole sequence.
                for ([input, output] in cache) {
                    val owner = if (".encoder." in input) first else previous
                    inputs[input] = owner.get(output).get() as OnnxTensor
                }
                val next = token(best).use { id ->
                    inputs["input_ids"] = id
                    decoder.runCancellable(inputs)
                }
                if (previous !== first) previous.close()
                previous = next
            }
            return withContext(Dispatchers.IO) {
                stream.toString("UTF-8")
            }.trim()
        } finally {
            if (previous !== first) previous.close()
        }
    }
}