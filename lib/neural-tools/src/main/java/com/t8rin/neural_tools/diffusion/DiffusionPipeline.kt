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

package com.t8rin.neural_tools.diffusion

import android.util.LruCache
import com.t8rin.litert.FloatModel
import com.t8rin.neural_tools.openLiteRtInterpreter
import com.t8rin.neural_tools.runCancellable
import com.t8rin.neural_tools.withCancellableInference
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.Buffer
import java.nio.FloatBuffer
import java.util.Random
import kotlin.math.abs

internal class DiffusionPipeline(
    private val directory: File,
    private val model: DiffusionModel,
    threads: Int,
    private val brush: File?
) {
    val powerPaint = brush != null || model == DiffusionModel.PowerPaint

    private val threads = threads.takeIf { it > 0 } ?: 4
    private val lightning = model == DiffusionModel.SdxlLightning
    private val vaeScale = if (model.isSdxl) 0.13025f else 0.18215f

    private fun open(name: String, folder: File = directory) = openLiteRtInterpreter(
        file = folder.resolve("$name/model.tflite"),
        threads = threads
    )

    private fun openFloatModel(name: String) = FloatModel(
        file = directory.resolve("$name/model.tflite"),
        threads = Runtime.getRuntime().availableProcessors().coerceIn(1, threads)
    )

    private fun Interpreter.values(index: Int = 0): FloatArray {
        val buffer = getOutputTensor(index).asReadOnlyBuffer().asFloatBuffer()
        return FloatArray(buffer.remaining()).also { buffer.get(it) }
    }

    private suspend fun Interpreter.encode(ids: FloatArray): FloatArray = runCancellable {
        runForMultipleInputsOutputs(arrayOf(FloatBuffer.wrap(ids)), emptyMap())
        values()
    }

    private class Embedding(
        val hidden: FloatArray,
        val pooled: FloatArray? = null,
        val brush: FloatArray? = null
    )

    private suspend fun Interpreter.encodeImage(
        tile: DiffusionTile,
        input: FloatArray
    ): FloatArray {
        val moments = runCancellable(
            input = input,
            shape = intArrayOf(1, 3, tile.height, tile.width),
            outputSize = tile.area * 8
        )
        return FloatArray(tile.area * 4) { moments[it] * vaeScale }
    }

    private suspend fun encodeSdxl(ids: FloatArray): Embedding {
        val first = open("text_encoder").use { it.encode(ids) }
        // The second CLIP encoder pads with zero after the end token.
        ids.fill(0f, ids.indexOfFirst { it == 49407f } + 1)
        return open("text_encoder_2").use { encoder ->
            val second = encoder.encode(ids)
            val hidden = FloatArray(77 * 2048)
            repeat(77) { i ->
                first.copyInto(hidden, i * 2048, i * 768, (i + 1) * 768)
                second.copyInto(hidden, i * 2048 + 768, i * 1280, (i + 1) * 1280)
            }
            Embedding(hidden, encoder.values(1))
        }
    }

    private suspend fun encodeText(params: DiffusionParams): Pair<Embedding, Embedding?> {
        val brushNet = brush != null
        val useGuidance =
            !lightning && params.guidance != 1f && params.prompt != params.negativePrompt
        val positiveKey = TextKey(model, params.prompt, brushNet, false)
        val negativeKey = TextKey(model, params.negativePrompt, brushNet, powerPaint)
        val positive = textCache.get(positiveKey)
        val negative = if (useGuidance) textCache.get(negativeKey) else null
        if (positive != null && (!useGuidance || negative != null)) return positive to negative

        val tokenizer = ClipBpeTokenizer(directory.resolve("tokenizer"))
        if (model.isSdxl) {
            suspend fun encode(key: TextKey) = encodeSdxl(tokenizer.encode(key.prompt))
                .also { textCache.put(key, it) }

            val prompt = positive ?: encode(positiveKey)
            val excluded = if (useGuidance) negative ?: encode(negativeKey) else null
            return prompt to excluded
        }

        // Each task occupies ten CLIP vectors, in context, shape, object order.
        val task = if (powerPaint) 49408..49417 else IntRange.EMPTY
        val excludedTask = if (powerPaint) 49428..49437 else IntRange.EMPTY
        val promptIds = if (brushNet) {
            tokenizer.encode("${params.prompt} empty scene")
        } else tokenizer.encode(params.prompt, task)
        val negativeIds = if (useGuidance && negative == null) {
            tokenizer.encode(params.negativePrompt, if (brushNet) IntRange.EMPTY else excludedTask)
        } else null

        val [hidden, negativeHidden] = open("text_encoder").use { encoder ->
            val hidden = positive?.hidden ?: encoder.encode(promptIds)
            hidden to negativeIds?.let { encoder.encode(it) }
        }
        // The separate BrushNet encoder only needs the learned task, independent of the prompt.
        val [positiveBrush, negativeBrush] = if (brush != null) {
            open("brush_encoder", brush).use { encoder ->
                val states = positive?.brush ?: encoder.encode(tokenizer.encode("", task))
                states to negativeIds?.let { encoder.encode(tokenizer.encode("", excludedTask)) }
            }
        } else null to null

        val prompt = positive ?: Embedding(hidden, brush = positiveBrush).also {
            textCache.put(positiveKey, it)
        }
        val excluded = negative ?: negativeHidden?.let {
            Embedding(it, brush = negativeBrush).also { value -> textCache.put(negativeKey, value) }
        }
        return prompt to excluded
    }

    private suspend fun FloatModel.predict(
        sample: FloatArray,
        time: FloatArray,
        text: Embedding,
        tile: DiffusionTile
    ): FloatArray {
        val zero = floatArrayOf(0f)
        val conditions = Array(inputCount - 1) { index ->
            when (index) {
                0 -> time
                1 -> text.hidden
                else -> zero
            }
        }
        return withCancellableInference { signal ->
            runCancellable(
                signal,
                sample,
                intArrayOf(1, model.channels, tile.rows, tile.columns),
                intArrayOf(1, 4, tile.rows, tile.columns),
                *conditions
            )
        }
    }

    private suspend fun Interpreter.predict(
        sample: FloatArray,
        time: FloatArray,
        text: Embedding,
        tile: DiffusionTile,
        brushNet: Interpreter?
    ): FloatArray {
        val inputs = Array<Buffer>(inputTensorCount) { index ->
            when (index) {
                0 -> FloatBuffer.wrap(sample, 0, model.channels * tile.area).slice()
                1 -> FloatBuffer.wrap(time)
                2 -> FloatBuffer.wrap(text.hidden)
                else -> FloatBuffer.allocate(1)
            }
        }
        if (text.pooled != null) {
            val ratio = 1024f / maxOf(tile.height, tile.width)
            val h = tile.height * ratio
            val w = tile.width * ratio
            inputs[3] = FloatBuffer.wrap(text.pooled)
            inputs[4] = FloatBuffer.wrap(floatArrayOf(h, w, 0f, 0f, h, w))
        }
        if (brushNet != null && text.brush != null) {
            brushNet.runCancellable {
                resizeInput(0, intArrayOf(1, 9, tile.rows, tile.columns))
                runForMultipleInputsOutputs(
                    arrayOf(
                        FloatBuffer.wrap(sample),
                        FloatBuffer.wrap(time),
                        FloatBuffer.wrap(text.brush)
                    ),
                    emptyMap()
                )
            }
            repeat(brushNet.outputTensorCount) { index ->
                val residual = brushNet.getOutputTensor(index)
                resizeInput(index + 3, residual.shape())
                inputs[index + 3] = residual.asReadOnlyBuffer()
            }
        }
        return runCancellable {
            resizeInput(0, intArrayOf(1, model.channels, tile.rows, tile.columns))
            runForMultipleInputsOutputs(inputs, emptyMap())
            values()
        }
    }

    private class Window(
        val tile: DiffusionTile,
        val mask: FloatArray
    ) {
        val noise = FloatArray(tile.area * 4)
        val latent = FloatArray(noise.size)
        var original: FloatArray? = null
        var context: FloatArray? = null

        fun maskPixels(input: FloatArray, threshold: Float, fill: Float) {
            val area = tile.width * tile.height
            for (y in 0 until tile.height) {
                for (x in 0 until tile.width) {
                    val index = y / VAE_FACTOR * tile.columns + x / VAE_FACTOR
                    if (mask[index] <= threshold) continue
                    val i = y * tile.width + x
                    input[i] = fill
                    input[i + area] = fill
                    input[i + area * 2] = fill
                }
            }
        }

        fun sample(channels: Int, threshold: Float, blank: FloatArray?): FloatArray {
            val sample = FloatArray(channels * tile.area)
            latent.copyInto(sample)
            context?.let {
                // The inpaint graph needs a binary mask. Only the scheduler uses the feather.
                for (i in mask.indices) {
                    if (mask[i] > threshold) sample[tile.area * 4 + i] = 1f
                }
                it.copyInto(sample, tile.area * 5)
            }
            if (blank != null) {
                sample.fill(1f, tile.area * 4, tile.area * 5)
                blank.copyInto(sample, tile.area * 5)
            }
            return sample
        }

        // Mean difference between adjacent pixels in one VAE cell, in [-1, 1] RGB.
        private fun variation(pixels: FloatArray, index: Int): Float {
            val left = index % tile.columns * VAE_FACTOR
            val top = index / tile.columns * VAE_FACTOR
            var sum = 0f
            for (y in top + 1 until top + VAE_FACTOR step 2) {
                for (x in left + 1 until left + VAE_FACTOR step 2) {
                    repeat(3) { channel ->
                        val i = (channel * tile.height + y) * tile.width + x
                        sum += abs(pixels[i] - pixels[i - 1]) +
                                abs(pixels[i] - pixels[i - tile.width])
                    }
                }
            }
            return sum / (6 * (VAE_FACTOR / 2) * (VAE_FACTOR / 2))
        }

        fun smoothMargins(values: FloatArray, pixels: FloatArray) {
            // Suppress repeated patches on gradients without smoothing water or foliage.
            val source = values.copyOf()
            for (i in mask.indices) {
                if (mask[i] <= 0.5f) continue
                val weight = (2f * mask[i] - 1f) * (1f - variation(pixels, i) / 0.02f)
                if (weight <= 0f) continue
                val row = i / tile.columns
                val column = i % tile.columns
                repeat(4) { channel ->
                    val offset = channel * tile.area
                    var sum = 0f
                    var count = 0
                    for (y in maxOf(0, row - 1)..minOf(tile.rows - 1, row + 1)) {
                        for (x in maxOf(0, column - 1)..minOf(tile.columns - 1, column + 1)) {
                            sum += source[offset + y * tile.columns + x]
                            count++
                        }
                    }
                    values[offset + i] += weight * (sum / count - source[offset + i])
                }
            }
        }
    }

    suspend fun run(
        params: DiffusionParams,
        tiles: List<DiffusionTile>,
        mask: (DiffusionTile) -> FloatArray?,
        pixels: ((DiffusionTile) -> FloatArray)?,
        strength: Int? = null,
        outpaint: Boolean = false,
        smoothBackground: Boolean = false,
        onProgress: (Int, Int) -> Unit,
        onResult: suspend (DiffusionTile, FloatArray) -> Unit
    ) {
        val windows = tiles.mapNotNull { tile ->
            currentCoroutineContext().ensureActive()
            mask(tile)?.let { Window(tile, it) }
        }
        if (windows.isEmpty()) return

        // Four trailing Euler steps in normalized latent space use the same deterministic update.
        val scheduler = DdimScheduler(model, params)
        val startStep = strength?.let(scheduler::startStep) ?: 0
        val total = (scheduler.steps - startStep) * windows.size
        onProgress(0, total)
        val random = params.seed?.let { Random(it.toLong()) } ?: Random()
        val canvas = DiffusionCanvas(windows.map { it.tile })
        for (i in canvas.values.indices) canvas.values[i] = random.nextGaussian().toFloat()
        for (window in windows) {
            canvas.read(window.tile, window.noise)
            if (strength == null) window.noise.copyInto(window.latent)
        }

        val [positive, negative] = encodeText(params)
        val channels = if (brush == null) model.channels else 9
        // BrushNet needs to see lines crossing the edge. Mask a cell if its center
        // is outside the photo (two cells of overlap plus half a cell over a four-cell ramp).
        val threshold = when {
            params.prompt.isNotBlank() -> 0f
            brush != null -> 2.5f / 4f
            powerPaint -> 0.25f
            else -> 0.5f
        }
        val blank = if (channels == 9 || pixels != null) {
            open("vae_encoder").use { encoder ->
                if (pixels != null) {
                    for (window in windows) {
                        val tile = window.tile
                        val input = pixels(tile)
                        val original = encoder.encodeImage(tile, input)
                        window.original = original
                        if (smoothBackground && (brush != null || lightning)) {
                            // Black padding around a gradient can turn into a picture frame.
                            // Keep the color context and let the mask guide BrushNet instead.
                            window.smoothMargins(original, input)
                            if (brush != null) {
                                window.context = original
                            } else {
                                // Lightning has no conditioning image. Retain some of the gradient
                                // during the first of its two outpaint steps.
                                for (i in window.mask.indices) window.mask[i] *= 0.5f
                            }
                        } else if (outpaint && channels == 9) {
                            val fill = if (brush != null) -1f else 0f
                            window.maskPixels(input, threshold, fill)
                            window.context = encoder.encodeImage(tile, input)
                        }
                        scheduler.addNoise(startStep, original, window.noise, window.latent)
                    }
                }
                if (!outpaint && channels == 9) {
                    // An inpainting model expects four extra image channels even with a full mask.
                    val tile = windows.first().tile
                    encoder.encodeImage(tile, FloatArray(3 * tile.width * tile.height))
                } else null
            }
        } else null

        suspend fun denoise(
            predict: suspend (FloatArray, FloatArray, Embedding, DiffusionTile) -> FloatArray
        ) {
            var completed = 0
            for (step in startStep until scheduler.steps) {
                val time = floatArrayOf(scheduler.timestep(step).toFloat())
                for (window in windows) {
                    val tile = window.tile
                    val sample = window.sample(channels, threshold, blank)
                    val conditional = predict(sample, time, positive, tile)
                    scheduler.advance(
                        index = step,
                        latent = window.latent,
                        positive = conditional,
                        negative = negative?.let {
                            predict(sample, time, it, tile)
                        } ?: conditional,
                        guidance = params.guidance,
                        original = window.original,
                        noise = window.noise,
                        mask = window.mask
                    )
                    onProgress(++completed, total)
                }
                if (windows.size > 1) {
                    canvas.beginStep()
                    for (window in windows) canvas.write(window.tile, window.latent)
                    for (window in windows) canvas.read(window.tile, window.latent)
                }
            }
        }

        if (model == DiffusionModel.AbsoluteReality && brush == null) {
            openFloatModel("unet").use { unet ->
                denoise { sample, time, text, tile ->
                    unet.predict(sample, time, text, tile)
                }
            }
            openFloatModel("vae_decoder").use { decoder ->
                forEachLatent(windows) { tile, latent, shape ->
                    val rgb = withCancellableInference { signal ->
                        decoder.runCancellable(
                            signal = signal,
                            input = latent,
                            shape = shape,
                            outputShape = intArrayOf(1, 3, tile.height, tile.width)
                        )
                    }
                    onResult(tile, rgb)
                }
            }
        } else {
            open("unet").use { unet ->
                brush?.let { open("brushnet", it) }.use { brushNet ->
                    denoise { sample, time, text, tile ->
                        unet.predict(sample, time, text, tile, brushNet)
                    }
                }
            }
            open("vae_decoder").use { decoder ->
                forEachLatent(windows) { tile, latent, shape ->
                    val rgb = decoder.runCancellable(
                        input = latent,
                        shape = shape,
                        outputSize = tile.width * tile.height * 3
                    )
                    onResult(tile, rgb)
                }
            }
        }
    }

    private inline fun forEachLatent(
        windows: List<Window>,
        action: (DiffusionTile, FloatArray, IntArray) -> Unit
    ) {
        for (window in windows) {
            val tile = window.tile
            val latent = window.latent
            for (i in latent.indices) latent[i] /= vaeScale
            val shape = intArrayOf(1, 4, tile.rows, tile.columns)
            action(tile, latent, shape)
        }
    }

    private data class TextKey(
        val model: DiffusionModel,
        val prompt: String,
        val brushNet: Boolean,
        val excludedTask: Boolean
    )

    private companion object {
        val textCache = LruCache<TextKey, Embedding>(2)
    }
}