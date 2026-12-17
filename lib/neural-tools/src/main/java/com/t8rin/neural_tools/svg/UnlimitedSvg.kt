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

package com.t8rin.neural_tools.svg

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtException
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.withCancellableRunOptions
import com.t8rin.trickle.UnlimitedSvgOps
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

object UnlimitedSvg {
    const val SIZE = 2048
    private const val ENCODER = "enc256.onnx"
    private const val DECODER = "unlimited_svg_q4.onnx"
    private const val TOKENS = "tokens.bin"
    private const val HIDDEN_SIZE = 1280
    private const val VOCAB_SIZE = 129280
    private const val MAX_TOKENS = 12288
    private const val SVG_END = 127986

    val model: DownloadableModel
        field = ModelFiles(
            "Unlimited-SVG",
            ModelFiles.Model(
                ENCODER, 1_327_404,
                sha256 = "90064a4a2a94e1af94125c1ae38593644545f4dc75a182baae7f5a72b688aef9"
            ),
            ModelFiles.Model(
                "vision_encoder_fp16.onnx_data", 838_978_560,
                sha256 = "c729b01eee0a6f5db4b084b9deb118800dfc57c130c36bdde5c32733b3101f4e"
            ),
            ModelFiles.Model(
                DECODER, 118_175,
                sha256 = "040e10c94dd634f786dff07b6d2a3f280b2b951f8e8d146617f9986b83cba6b1"
            ),
            ModelFiles.Model(
                "embed_tokens_q4.onnx_data", 103_424_000,
                sha256 = "df0af26c3fa33ec1d5e6279ddea9cfaf5e655dbcdb39f1ec59a2e33815413f86"
            ),
            ModelFiles.Model(
                "decoder_model_merged_q4.onnx_data", 1_750_711_296,
                sha256 = "6412dc6c9f9c817c1c0f22ff81f94e5848ca79b9a854ed4afead70828db21da3"
            ),
            ModelFiles.Model(
                TOKENS, 1_076_681,
                sha256 = "f67a207cbc7a7e5c992b9fc7b9581eaa742a3eac57fde4b73da3813fd9668ebb"
            )
        )

    private val environment get() = OrtEnvironment.getEnvironment()
    private val lock = Mutex()

    suspend fun trace(
        bitmap: Bitmap,
        onProgress: (Int) -> Unit
    ): ByteArray = lock.withLock {
        try {
            val features = encode(bitmap)
            currentCoroutineContext().ensureActive()
            onProgress(0)
            withSession(DECODER) { decoder ->
                decode(features, decoder, onProgress)
            }
        } catch (error: OrtException) {
            val message = error.message.orEmpty()
            if ("bad_alloc" in message || "Failed to allocate memory" in message ||
                "Memory allocation failed" in message || "Cannot allocate memory" in message
            ) {
                throw OutOfMemoryError().initCause(error)
            }
            throw error
        }
    }

    // SessionOptions owns the custom operator library and must outlive the encoder.
    private inline fun <T> withSession(name: String, block: (OrtSession) -> T): T =
        OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(4)
            options.setCPUArenaAllocator(name == DECODER)
            options.setMemoryPatternOptimization(false)
            options.addConfigEntry("mlas.disable_kleidiai", "1")
            if (name == ENCODER) {
                options.registerCustomOpLibrary(UnlimitedSvgOps.libraryPath)
            } else {
                options.addConfigEntry("session.prepack.enable_parallel", "1")
            }
            environment.createSession(model.file(name).path, options).use(block)
        }

    private fun buffer(size: Int): ByteBuffer =
        ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder())

    private suspend fun encode(bitmap: Bitmap): FloatBuffer {
        val scale = SIZE.toFloat() / maxOf(bitmap.width, bitmap.height)
        val x = (SIZE - bitmap.width * scale) / 2
        val y = (SIZE - bitmap.height * scale) / 2
        val bounds = RectF(x, y, SIZE - x, SIZE - y)
        val area = SIZE * SIZE
        val input = buffer(3 * area * Float.SIZE_BYTES).asFloatBuffer()
        val square = createBitmap(SIZE, SIZE)
        try {
            Canvas(square).apply {
                drawColor(Color.rgb(127, 127, 127))
                drawRect(bounds, Paint().apply { color = Color.WHITE })
                drawBitmap(bitmap, null, bounds, Paint(Paint.FILTER_BITMAP_FLAG))
            }
            val row = IntArray(SIZE)
            for (j in 0 until SIZE) {
                currentCoroutineContext().ensureActive()
                square.getPixels(row, 0, SIZE, 0, j, SIZE, 1)
                for (i in row.indices) {
                    val p = j * SIZE + i
                    input.put(p, Color.red(row[i]) / 127.5f - 1f)
                    input.put(p + area, Color.green(row[i]) / 127.5f - 1f)
                    input.put(p + 2 * area, Color.blue(row[i]) / 127.5f - 1f)
                }
            }
        } finally {
            square.recycle()
        }
        val shape = longArrayOf(1, 3, SIZE.toLong(), SIZE.toLong())
        return OnnxTensor.createTensor(environment, input, shape).use { tensor ->
            withSession(ENCODER) { session ->
                session.runCancellable(mapOf("pixel_values" to tensor)).use {
                    (it[0] as OnnxTensor).floatBuffer
                }
            }
        }
    }

    private suspend fun decode(
        features: FloatBuffer,
        decoder: OrtSession,
        onProgress: (Int) -> Unit
    ): ByteArray {
        val patches = features.remaining() / HIDDEN_SIZE
        val length = patches + 3
        val capacity = length + MAX_TOKENS
        val position = buffer(Int.SIZE_BYTES).asIntBuffer()
        val next = buffer(Long.SIZE_BYTES).asLongBuffer()
        val inputs = mutableMapOf<String, OnnxTensor>()
        val outputs = mutableMapOf<String, OnnxTensor>()
        val pages = mutableListOf<UnlimitedSvgOps.Cache>()
        val vocabulary = ByteBuffer.wrap(model.file(TOKENS).readBytes())
        val offsets = IntArray(VOCAB_SIZE) {
            val size = vocabulary.short.toInt() and 0xffff
            val start = vocabulary.position()
            vocabulary.position(start + size)
            start
        }
        val svg = ByteArrayOutputStream()
        try {
            inputs["length"] = OnnxTensor.createTensor(environment, position, longArrayOf())
            inputs["image"] = OnnxTensor.createTensor(
                environment,
                features,
                longArrayOf(1, patches.toLong(), HIDDEN_SIZE.toLong())
            )
            inputs["ids"] =
                OnnxTensor.createTensor(environment, arrayOf(longArrayOf(0, 125430, 28)))
            val token = OnnxTensor.createTensor(environment, next, longArrayOf(1, 1))
            outputs["token"] = token
            // Share each KV cache between input and output. Only the used pages become resident.
            val shape = longArrayOf(1, 10, capacity.toLong(), 128)
            for (name in decoder.inputNames) {
                if (!name.startsWith("past_key_values.")) continue
                val page = UnlimitedSvgOps.allocateCache(capacity * HIDDEN_SIZE * Float.SIZE_BYTES)
                pages.add(page)
                val tensor =
                    OnnxTensor.createTensor(environment, page.buffer.asFloatBuffer(), shape)
                inputs[name] = tensor
                outputs[name.replace("past_key_values", "present")] = tensor
            }
            val context = currentCoroutineContext()
            return withCancellableRunOptions { options ->
                repeat(MAX_TOKENS) { step ->
                    context.ensureActive()
                    position.put(0, length + step)
                    decoder.run(inputs, emptySet(), outputs, options).close()
                    context.ensureActive()
                    val id = next[0].toInt()
                    val offset = offsets[id]
                    val size = vocabulary.getShort(offset - 2).toInt() and 0xffff
                    svg.write(vocabulary.array(), offset, size)
                    onProgress(step + 1)
                    if (id == SVG_END) return@withCancellableRunOptions svg.toByteArray()
                    if (id == 1) error("Incomplete SVG")
                    if (step == 0) {
                        // The image is consumed once. Feed the previous token directly into the next run.
                        inputs.put("ids", token)?.close()
                        val empty = OnnxTensor.createTensor(
                            environment,
                            buffer(0).asFloatBuffer(),
                            longArrayOf(1, 0, HIDDEN_SIZE.toLong())
                        )
                        inputs.put("image", empty)?.close()
                    }
                }
                error("Unlimited-SVG token limit reached")
            }
        } finally {
            (inputs.values + outputs.values).distinct().forEach { it.close() }
            pages.forEach { it.close() }
        }
    }
}