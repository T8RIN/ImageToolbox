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

package com.t8rin.neural_tools.diffusion.dit

import ai.onnxruntime.OrtSession
import com.t8rin.neural_tools.diffusion.DiffusionModel
import com.t8rin.neural_tools.diffusion.DiffusionParams
import com.t8rin.neural_tools.openImageSession
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import kotlin.math.exp
import kotlin.math.roundToInt

internal class TransformerPipeline(
    val directory: File,
    val model: DiffusionModel,
    val width: Int,
    val height: Int,
    private val threads: Int,
    private val onProgress: (Int, Int) -> Unit
) {
    val columns = width / 16
    val rows = height / 16
    val count = columns * rows

    suspend fun open(path: String): OrtSession {
        currentCoroutineContext().ensureActive()
        return openImageSession(
            file = directory.resolve("$path.onnx"),
            intraOpThreads = (threads.takeIf { it > 0 } ?: 4)
                .coerceAtMost(Runtime.getRuntime().availableProcessors())
        ) {
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
            setMemoryPatternOptimization(false)
            setCPUArenaAllocator(false)
            addConfigEntry("session.intra_op.allow_spinning", "0")
        }
    }

    suspend fun run(
        params: DiffusionParams,
        source: FloatArray?,
        strength: Int
    ): FloatArray {
        val steps = model.steps(params)
        val start = if (source != null && !model.usesInstructions) {
            steps - (steps * strength / 100f).roundToInt().coerceIn(1, steps)
        } else 0
        onProgress(0, steps - start)
        val tokens = QwenTokenizer(directory).encode(model, params.prompt, source != null)
        val random = params.seed?.let { Random(it.toLong()) } ?: Random()
        val tokenSize = if (model.channels == 32) 128 else 64
        val noise = FloatArray(count * tokenSize) {
            random.nextGaussian().toFloat()
        }
        when (model) {
            DiffusionModel.QwenImage, DiffusionModel.QwenImageTurbo -> {
                return qwenImage(tokens, noise, source)
            }

            DiffusionModel.ZImageTurbo -> return zImage(tokens, noise, source, start)
        }

        val bn = if (model == DiffusionModel.Krea2Turbo) null else {
            val data = directory.resolve("vae/bn.dat").readBytes()
            val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
            FloatArray(256).also(buffer::get)
        }
        val reference = source?.let { encodeImage(it, bn) }
        when (model) {
            DiffusionModel.Flux3Klein -> flux3(tokens, noise, reference)
            DiffusionModel.Krea2Turbo -> krea(tokens, noise, reference, start)
            else -> klein(tokens, noise, reference)
        }
        return decodeImage(noise, bn)
    }

    suspend fun denoise(
        noise: FloatArray,
        sigmas: FloatArray,
        start: Int = 0,
        reference: FloatArray? = null,
        predict: suspend (Float, Float) -> FloatArray
    ) {
        if (reference != null) {
            val sigma = sigmas[start]
            for (i in noise.indices) noise[i] = noise[i] * sigma + reference[i] * (1f - sigma)
        }
        for (i in start until sigmas.lastIndex) {
            val delta = sigmas[i + 1] - sigmas[i]
            val prediction = predict(sigmas[i], sigmas[i + 1])
            for (j in noise.indices) noise[j] += delta * prediction[j]
            onProgress(i + 1 - start, sigmas.lastIndex - start)
        }
    }

    // Pack each 2x2 latent patch into one token, with the channels first inside the patch.
    private fun latentIndex(token: Int, channel: Int): Int {
        val x = token % columns * 2 + channel % 2
        val y = token / columns * 2 + channel % 4 / 2
        return (channel / 4 * rows * 2 + y) * columns * 2 + x
    }

    private suspend fun encodeImage(pixels: FloatArray, bn: FloatArray?): FloatArray = tensors {
        val latents = if (bn == null) {
            keep(open("vae/encoder")).evaluate(
                "x" to floats(pixels, 1, 3, height, width)
            ).values("out")
        } else {
            keep(open("vae_encoder/model")).evaluate(
                "image" to half(pixels, 1, 3, height, width)
            ).values("latents")
        }
        val channels = model.channels * 4
        FloatArray(count * channels) {
            val c = it % channels
            val v = latents[latentIndex(it / channels, c)]
            if (bn == null) v else (v - bn[c]) / bn[channels + c]
        }
    }

    private suspend fun decodeImage(noise: FloatArray, bn: FloatArray?): FloatArray = tensors {
        val channels = model.channels * 4
        val latents = FloatArray(noise.size)
        for (i in noise.indices) {
            val c = i % channels
            latents[latentIndex(i / channels, c)] =
                if (bn == null) noise[i] else noise[i] * bn[channels + c] + bn[c]
        }
        if (bn == null) {
            keep(open("vae/decoder")).evaluate(
                "x" to floats(latents, 1, model.channels, height / 8, width / 8)
            ).values("out")
        } else {
            keep(open("vae_decoder/model")).evaluate(
                "latents" to half(latents, 1, model.channels, height / 8, width / 8)
            ).values("image")
        }
    }
}

internal fun schedule(steps: Int, shift: Double) = FloatArray(steps + 1) {
    val t = (steps - it) * shift
    (t / (t + it)).toFloat()
}

private suspend fun TransformerPipeline.klein(
    tokens: LongArray,
    noise: FloatArray,
    reference: FloatArray?
) = tensors {
    val small = model == DiffusionModel.Flux2Klein4B
    val length = tokens.size
    val mask = LongArray(length) { if (tokens[it] == QwenTokenizer.PAD) 0 else 1 }
    val encoder = if (small) "text_encoder/model" else "text_encoder/text_encoder_q4"
    val text = open(encoder).use {
        it.evaluate(
            "input_ids" to ids(tokens, 1, length),
            "attention_mask" to ids(mask, 1, length)
        ).tensor("prompt_embeds")
    }
    val transformer = keep(open(if (small) "transformer/model" else "transformer/transformer_q4"))
    val size = if (reference == null) count else count * 2
    val image = LongArray(size * 4)
    for (i in 0 until size) {
        image[4 * i] = if (i < count) 0 else 10
        image[4 * i + 1] = (i % count / columns).toLong()
        image[4 * i + 2] = (i % columns).toLong()
    }
    val positions = LongArray(length * 4)
    for (i in 0 until length) positions[4 * i + 3] = i.toLong()
    val imageIds = if (small) ids(image, 1, size, 4) else ids(image, size, 4)
    val textIds = if (small) ids(positions, 1, length, 4) else ids(positions, length, 4)

    val m10 = 8.73809524e-5 * count + 1.89833333
    val m200 = 0.00016927 * count + 0.45666666
    val shift = exp(m10 + (m200 - m10) * (4 - 10) / 190.0)
    denoise(noise, schedule(4, shift)) { sigma, _ ->
        tensors {
            val input = if (reference == null) noise else noise + reference
            val time = floatArrayOf(sigma)
            transformer.evaluate(
                "hidden_states" to if (small) half(input, 1, size, 128) else floats(
                    input,
                    1,
                    size,
                    128
                ),
                "encoder_hidden_states" to text,
                "timestep" to if (small) half(time, 1) else floats(time, 1),
                "img_ids" to imageIds,
                "txt_ids" to textIds
            ).values("noise_pred")
        }
    }
}

private suspend fun TransformerPipeline.zImage(
    tokens: LongArray,
    noise: FloatArray,
    pixels: FloatArray?,
    start: Int
): FloatArray {
    val reference = pixels?.let {
        tensors {
            val latents = keep(open("vae/encoder")).evaluate(
                "image" to half(it, 1, 3, height, width)
            ).values("latents")
            FloatArray(noise.size) { i -> (latents[i] - 0.1159f) * 0.3611f }
        }
    }
    val shape = intArrayOf(1, 16, height / 8, width / 8)
    tensors {
        val text = open("onnx/text_encoder_q4f16").use {
            it.evaluate(
                "input_ids" to ids(tokens, 1, tokens.size),
                "attention_mask" to ids(LongArray(tokens.size) { 1 }, 1, tokens.size)
            ).tensor("encoder_hidden_states")
        }
        val transformer = keep(open("onnx/transformer_q4f16"))
        denoise(noise, schedule(8, 3.0), start, reference) { sigma, _ ->
            tensors {
                val prediction = transformer.evaluate(
                    "hidden_states" to half(noise, *shape),
                    "encoder_hidden_states" to text,
                    "timestep" to half(floatArrayOf(1f - sigma), 1)
                ).values("sample")
                for (i in prediction.indices) prediction[i] = -prediction[i]
                prediction
            }
        }
    }
    for (i in noise.indices) noise[i] = noise[i] / 0.3611f + 0.1159f
    return tensors {
        keep(open("vae/decoder32")).evaluate("latent_sample" to half(noise, *shape))
            .values("sample")
    }
}