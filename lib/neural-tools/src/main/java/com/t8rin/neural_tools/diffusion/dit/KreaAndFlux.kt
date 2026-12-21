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

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtSession
import ai.onnxruntime.platform.Fp16Conversions
import com.t8rin.neural_tools.diffusion.DiffusionModel
import com.t8rin.neural_tools.runCancellable
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp

private suspend fun TransformerPipeline.encodeText(tokens: LongArray): FloatArray = tensors {
    val flux = model == DiffusionModel.Flux3Klein
    val length = tokens.size
    val drop = if (flux) 0 else 34
    val parts = if (flux) 8 else 12
    val padded = tokens.indexOf(QwenTokenizer.PAD).let { if (it == -1) length else it }
    val positions = RotaryEmbedding(length)
    val mask = FloatArray(length * length)
    val state = FloatArray(length * 2560)
    RandomAccessFile(directory.resolve("text_encoder/vocab.f16"), "r").use { file ->
        val bytes = ByteArray(2560 * 2)
        val row = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        tokens.forEachIndexed { i, token ->
            positions.axis(if (i < padded) i.toFloat() else 1f, 64, 5e6f)
            mask.fill(-10000f, i * length + minOf(i + 1, padded), (i + 1) * length)
            file.seek(token * bytes.size)
            file.readFully(bytes)
            for (j in 0 until 2560) state[i * 2560 + j] = Fp16Conversions.fp16ToFloat(row[j])
        }
    }
    val cos = floats(positions.cosine, 1, length, 1, 64)
    val sin = floats(positions.sine, 1, length, 1, 64)
    val bias = floats(mask, length, length)
    val embeddings = FloatArray((length - drop) * parts * 2560)
    var part = 0
    var x = state
    repeat(if (flux) 32 else 35) { i ->
        x = tensors {
            keep(open("text_encoder/b$i")).evaluate(
                "x" to floats(x, 1, length, 2560),
                "cos" to cos,
                "sin" to sin,
                "bias" to bias
            ).values("out")
        }
        val collect = if (flux) i % 4 == 3 else i % 3 == 1
        if (collect) {
            for (j in drop until length) {
                val offset = ((j - drop) * parts + part) * 2560
                x.copyInto(embeddings, offset, j * 2560, (j + 1) * 2560)
            }
            part++
        }
    }
    embeddings
}

private fun timeEmbedding(sigma: Float): FloatArray {
    val embedding = RotaryEmbedding(1, 128)
    embedding.axis(sigma * 1000, 128)
    return embedding.cosine + embedding.sine
}

private class Blocks(
    private val layers: List<OrtSession>,
    private val cosine: OnnxTensor,
    private val sine: OnnxTensor
) {
    suspend fun apply(input: OnnxTensor, modulation: OnnxTensor): FloatArray {
        var result: OrtSession.Result? = null
        try {
            var x = input
            for (layer in layers) {
                val next = layer.runCancellable(
                    mapOf("x" to x, "mod" to modulation, "cos" to cosine, "sin" to sine)
                )
                result?.close()
                result = next
                x = next.tensor("out")
            }
            return checkNotNull(result).values("out")
        } finally {
            result?.close()
        }
    }
}

private suspend fun TransformerSession.blocks(
    pipeline: TransformerPipeline,
    name: String,
    depth: Int,
    positions: RotaryEmbedding
): Blocks {
    val length = positions.cosine.size / 64
    return Blocks(
        layers = List(depth) { keep(pipeline.open("transformer/$name$it")) },
        cosine = floats(positions.cosine, 1, length, 1, 64),
        sine = floats(positions.sine, 1, length, 1, 64)
    )
}

internal suspend fun TransformerPipeline.krea(
    tokens: LongArray,
    noise: FloatArray,
    reference: FloatArray?,
    start: Int
) = tensors {
    val length = tokens.size - 34
    val text = tensors {
        keep(open("transformer/text")).evaluate(
            "x" to floats(encodeText(tokens), length, 12, 2560)
        ).values("out")
    }
    val positions = RotaryEmbedding(length + count)
    repeat(length) { positions.axis(0f, 64) }
    repeat(count) {
        positions.axis(0f, 16, 1000f)
        positions.axis((it / columns).toFloat(), 24, 1000f)
        positions.axis((it % columns).toFloat(), 24, 1000f)
    }
    val first = keep(open("transformer/first"))
    val head = keep(open("transformer/head"))
    val network = blocks(this@krea, "b", 28, positions)
    val [states, hiddenStates] = jointInput(length + count, 6144)
    states.put(text)
    denoise(noise, schedule(8, exp(1.15)), start, reference) { sigma, _ ->
        tensors {
            val input = first.evaluate(
                "x" to floats(noise, 1, count, 64),
                "time" to floats(timeEmbedding(sigma), 1, 1, 256)
            )
            states.position(text.size)
            states.put(input.values("out"))
            val hidden = network.apply(hiddenStates, input.tensor("mod"))
            head.evaluate(
                "x" to floats(hidden.copyOfRange(text.size, hidden.size), 1, count, 6144),
                "t" to input.tensor("t")
            ).values("out")
        }
    }
}

private fun RotaryEmbedding.fluxPosition(y: Int, x: Int, index: Int) {
    axis(0f, 16)
    axis(y * 0.5f, 16)
    axis(x * 0.5f, 16)
    axis(index.toFloat(), 16)
}

internal suspend fun TransformerPipeline.flux3(
    tokens: LongArray,
    noise: FloatArray,
    reference: FloatArray?
) = tensors {
    val length = tokens.size
    val total = length + if (reference == null) count else 2 * count
    val embeddings = encodeText(tokens)
    val text = open("transformer/txt").use {
        it.evaluate("x" to floats(embeddings, 1, length, 20480)).tensor("out")
    }
    val photo = reference?.let {
        open("transformer/image_cond").use { encoder ->
            encoder.evaluate("x" to floats(it, 1, count, 128)).tensor("out")
        }
    }
    val imagePositions = RotaryEmbedding(count)
    val photoPositions = RotaryEmbedding(if (photo == null) 0 else count)
    val textPositions = RotaryEmbedding(length)
    repeat(count) {
        imagePositions.fluxPosition(it / columns, it % columns, 0)
        if (photo != null) photoPositions.fluxPosition(it / columns, it % columns, -1)
    }
    repeat(length) { textPositions.fluxPosition(0, 0, it) }
    val jointPositions = RotaryEmbedding(total).apply {
        append(imagePositions)
        append(photoPositions)
        append(textPositions)
    }
    val input = keep(open("transformer/image"))
    val time = keep(open("transformer/time"))
    val head = keep(open("transformer/head"))
    val imageBlocks = blocks(this@flux3, "image", 5, imagePositions)
    val photoBlocks = photo?.let { blocks(this@flux3, "image_cond", 5, photoPositions) }
    val textBlocks = blocks(this@flux3, "txt", 5, textPositions)
    val joint = blocks(this@flux3, "joint", 28, jointPositions)
    val [states, hiddenStates] = jointInput(total, 3072)
    val [modulation, jointModulation] = jointInput(total, 9216)
    denoise(noise, schedule(16, 16.0)) { sigma, next ->
        tensors {
            val times = timeEmbedding(sigma) + timeEmbedding(0f) + timeEmbedding(next)
            val vectors = time.evaluate("times" to floats(times, 3, 256))
            val image = input.evaluate("x" to floats(noise, 1, count, 128)).tensor("out")
            states.clear()
            modulation.clear()
            suspend fun stream(blocks: Blocks, data: OnnxTensor, name: String) {
                val early = vectors.values("early_$name")
                val single = vectors.values("single_$name")
                val x = blocks.apply(data, floats(early, 1, 1, 9216))
                states.put(x)
                repeat(x.size / 3072) { modulation.put(single) }
            }
            stream(imageBlocks, image, "image")
            if (photo != null && photoBlocks != null) stream(photoBlocks, photo, "image_cond")
            stream(textBlocks, text, "txt")
            val hidden = joint.apply(hiddenStates, jointModulation)
            head.evaluate(
                "x" to floats(hidden.copyOf(count * 3072), 1, count, 3072),
                "vec" to vectors.tensor("vec")
            ).values("out")
        }
    }
}