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
import com.t8rin.neural_tools.withCancellableRunOptions
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp

private const val ENCODER = "text_encoder/onnx"
private const val DIM = 4096
private const val PREFIX = 14

private fun causalMask(length: Int, image: Int = -1, count: Int = 0): FloatArray {
    val mask = FloatArray(length * length)
    for (i in 0 until length) {
        val end = if (i in image until image + count) image + count else i + 1
        mask.fill(-10000f, i * length + end, (i + 1) * length)
    }
    return mask
}

private suspend fun TransformerPipeline.vision(rgb: FloatArray) = tensors {
    val patches = FloatArray(count * 1536)
    val indices = LongArray(count * 4)
    val weights = FloatArray(count * 4)
    val positions = RotaryEmbedding(count, 36)
    // The vision encoder merges each group of four adjacent 16x16 patches.
    for (i in 0 until count) {
        val row = i / (columns * 2) * 2 + i % 4 / 2
        val col = i / 4 % (columns / 2) * 2 + i % 2
        var offset = i * 1536
        repeat(3) { channel ->
            repeat(2) {
                repeat(16) { y ->
                    val start = (channel * height + row * 16 + y) * width + col * 16
                    rgb.copyInto(patches, offset, start, start + 16)
                    offset += 16
                }
            }
        }
        val y = row * 47f / (rows - 1)
        val x = col * 47f / (columns - 1)
        val dy = y - y.toInt()
        val dx = x - x.toInt()
        repeat(4) { j ->
            val r = minOf(y.toInt() + j / 2, 47)
            val c = minOf(x.toInt() + j % 2, 47)
            indices[j * count + i] = (r * 48 + c).toLong()
            weights[j * count + i] =
                (if (j < 2) 1 - dy else dy) * (if (j % 2 == 0) 1 - dx else dx)
        }
        positions.axis(row.toFloat(), 18)
        positions.axis(col.toFloat(), 18)
    }
    val result = keep(open("$ENCODER/vision_encoder_fp16")).evaluate(
        "pixel_values" to half(patches, count, 1536),
        "pos_idx" to ids(indices, 4, count),
        "pos_w" to half(weights, 4, count),
        "rope_cos" to floats(positions.cosine, count, 36),
        "rope_sin" to floats(positions.sine, count, 36)
    )
    result.values("image_embeds") to result.values("deepstack_embeds")
}

private suspend fun TransformerPipeline.encodeText(
    tokens: LongArray,
    offset: Int,
    rgb: FloatArray?
): FloatArray = tensors {
    val patches = count / 4
    val length = if (rgb == null) tokens.size else tokens.size + patches - 1
    val input = if (rgb == null) tokens else LongArray(length) {
        when {
            it < offset -> tokens[it]
            it < offset + patches -> QwenTokenizer.IMAGE
            else -> tokens[it - patches + 1]
        }
    }
    var state = tensors {
        keep(open("$ENCODER/embed_tokens_q4")).evaluate(
            "input_ids" to ids(input, 1, length)
        ).values("inputs_embeds")
    }
    val deep = rgb?.let {
        val [image, features] = vision(it)
        image.copyInto(state, offset * DIM)
        features
    }
    val positions = RotaryEmbedding(length)
    var position = 0
    repeat(length) { i ->
        val patch = i - offset
        val photo = rgb != null && patch in 0 until patches
        repeat(64) { j ->
            val delta = when {
                !photo || j >= 60 -> 0
                j % 3 == 1 -> patch / (columns / 2)
                j % 3 == 2 -> patch % (columns / 2)
                else -> 0
            }
            positions.add((position + delta).toFloat(), j, 64, 5e6f)
        }
        if (!photo) position++
        else if (patch == patches - 1) position += maxOf(rows, columns) / 2
    }
    val cos = floats(positions.cosine, length, 64)
    val sin = floats(positions.sine, length, 64)
    val bias = half(causalMask(length), length, length)
    repeat(36) { layer ->
        val number = layer.toString().padStart(2, '0')
        state = tensors {
            keep(open("$ENCODER/layer_${number}_q4f16")).evaluate(
                "hidden_states" to half(state, 1, length, DIM),
                "rope_cos" to cos,
                "rope_sin" to sin,
                "attention_bias" to bias
            ).values("out_hidden_states")
        }
        if (layer < 3 && deep != null) {
            for (j in 0 until patches * DIM) {
                state[offset * DIM + j] += deep[layer * patches * DIM + j]
            }
        }
    }
    val hidden = state.copyOfRange(PREFIX * DIM, state.size)
    keep(open("transformer/text_proj")).evaluate(
        "text_embeds" to half(hidden, 1, length - PREFIX, DIM)
    ).values("text_tokens")
}

private suspend fun TransformerPipeline.encodePhoto(rgb: FloatArray): FloatArray = tensors {
    val rgba = FloatArray(4 * width * height) { if (it < rgb.size) (rgb[it] + 1) / 2 else 1f }
    val latents = keep(open("vae/onnx/encoder_model_fp16")).evaluate(
        "rgba" to half(rgba, 1, 4, height, width)
    ).values("latents")
    FloatArray(count * 64) { latents[it % 64 * count + it / 64] }
}

private fun RotaryEmbedding.coordinate(time: Int, y: Int, x: Int) {
    axis(time.toFloat(), 8)
    axis(y.toFloat(), 28)
    axis(x.toFloat(), 28)
}

private fun TransformerPipeline.imagePositions(rope: RotaryEmbedding, time: Int) {
    repeat(count) {
        rope.coordinate(time, it / columns - (rows + 1) / 2, it % columns - (columns + 1) / 2)
    }
}

private fun TransformerPipeline.sigmas(): FloatArray {
    if (model == DiffusionModel.QwenImageTurbo) {
        return floatArrayOf(
            1f, 0.978453f, 0.95418f, 0.926626f, 0.89508f, 0.845148f, 0.704534f, 0.414568f, 0f
        )
    }
    val values = schedule(20, exp(0.5 + (count - 256) * 0.4 / (8192 - 256)))
    val scale = 0.98f / (1 - values[19])
    for (i in 0 until 20) values[i] = 1 - (1 - values[i]) * scale
    return values
}

internal suspend fun TransformerPipeline.qwenImage(
    tokens: LongArray,
    noise: FloatArray,
    source: FloatArray?
): FloatArray {
    val image = tokens.indexOf(QwenTokenizer.IMAGE)
    val text = encodeText(tokens, image, source)
    val offset = if (image < 0) -1 else image - PREFIX
    val reference = source?.let { encodePhoto(it) } ?: FloatArray(noise.size)
    tensors {
        val step = keep(open("transformer/step_embed"))
        val head = keep(open("transformer/head"))
        suspend fun TransformerSession.embed(values: FloatArray, sigma: Float) = step.evaluate(
            "latents" to half(values, 1, count, 64),
            "sigma" to floats(floatArrayOf(sigma), 1)
        )

        val condition = embed(reference, 0f)
        val prefix = if (offset == -1) text else {
            text.copyOfRange(0, offset * DIM) + condition.values("img_tokens") +
                    text.copyOfRange((offset + count / 4) * DIM, text.size)
        }
        val length = prefix.size / DIM
        val positions = RotaryEmbedding(length)
        var time = 0
        var index = 0
        while (index < length) {
            if (index == offset) {
                imagePositions(positions, time)
                time += maxOf(rows, columns)
                index += count
            } else {
                positions.coordinate(time, time, time)
                time++
                index++
            }
        }
        val target = RotaryEmbedding(count)
        imagePositions(target, time)
        val prefixCos = floats(positions.cosine, length, 64)
        val prefixSin = floats(positions.sine, length, 64)
        val cos = floats(target.cosine, count, 64)
        val sin = floats(target.sine, count, 64)
        val mask = half(causalMask(length, offset, if (offset < 0) 0 else count), length, length)
        val bias = half(FloatArray(count * (length + count)), count, length + count)
        val empty = ByteBuffer.allocateDirect(2).order(ByteOrder.nativeOrder()).asShortBuffer()
        empty.limit(0)
        val past = half(empty, 1, 32, 0, 128)
        val mod = condition.values("modulation")
        val prefixMod = half(mod.copyOfRange(16384, mod.size), 1, 16384)

        // The text and reference keys and values stay fixed across all denoising steps.
        var hidden = half(prefix, 1, length, DIM)
        val layers = List(32) { i ->
            val layer = keep(open("transformer/b$i"))
            val result = layer.evaluate(
                "hidden_states" to hidden,
                "modulation" to prefixMod,
                "rope_cos" to prefixCos,
                "rope_sin" to prefixSin,
                "past_key" to past,
                "past_value" to past,
                "attention_bias" to mask
            )
            hidden = result.tensor("out_hidden_states")
            layer to result
        }
        denoise(noise, sigmas()) { sigma, _ ->
            tensors {
                val input = embed(noise, sigma)
                val modulation = half(input.values("modulation").copyOf(16384), 1, 16384)
                var x = input.tensor("img_tokens")
                var previous: OrtSession.Result? = null
                try {
                    for ([layer, cache] in layers) {
                        val args = mapOf(
                            "hidden_states" to x,
                            "modulation" to modulation,
                            "rope_cos" to cos,
                            "rope_sin" to sin,
                            "past_key" to cache.tensor("present_key"),
                            "past_value" to cache.tensor("present_value"),
                            "attention_bias" to bias
                        )
                        val next = withCancellableRunOptions(OrtSession.Result::close) {
                            layer.run(args, setOf("out_hidden_states"), it)
                        }
                        previous?.close()
                        previous = next
                        x = next.tensor("out_hidden_states")
                    }
                    val scale = input.values("out_scale")
                    head.evaluate(
                        "hidden_states" to x,
                        "out_scale" to half(scale, 1, DIM)
                    ).values("velocity")
                } finally {
                    previous?.close()
                }
            }
        }
    }

    return tensors {
        val latents = FloatArray(noise.size) { noise[it % count * 64 + it / count] }
        val rgba = keep(open("vae/onnx/decoder_model_fp16")).evaluate(
            "latents" to half(latents, 1, 64, rows, columns)
        ).values("rgba")
        FloatArray(width * height * 3) { 2 * rgba[it] - 1 }
    }
}