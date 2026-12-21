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

package com.t8rin.neural_tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.core.content.edit
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.TensorBuffer
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.File
import java.nio.FloatBuffer
import java.security.MessageDigest
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import kotlin.math.abs

class LiteRtSession private constructor(
    private val name: String,
    private val checksum: String,
    private val file: File?,
    val requestedThreads: Int
) : Closeable {

    constructor(file: File, checksum: String, threads: Int = 0) : this(
        file.name,
        checksum,
        file,
        threads
    )

    internal constructor(asset: String, checksum: String) : this(asset, checksum, null, 0)

    private val context = NeuralTool.application
    private val settings = context.getSharedPreferences("litert", Context.MODE_PRIVATE)
    private val version = "2.5.0-${Build.FINGERPRINT.hashCode()}"
    private val key = "$version-$checksum"
    private val worker = Executors.newSingleThreadExecutor()
    private val threads = Runtime.getRuntime().availableProcessors()
        .coerceIn(1, requestedThreads.takeIf { it > 0 } ?: 4)
    private var engine: Engine? = null
    private var interpreter: Interpreter? = null

    fun run(
        input: FloatArray,
        shape: IntArray? = null,
        control: FloatArray? = null,
        inputName: String = "input"
    ): FloatArray = try {
        // Keep creation, invocation and destruction on the same thread for OpenGL.
        worker.submit<FloatArray> {
            if (file != null && engine == null && interpreter == null) verifyModel(file)

            if (file != null && name == "birefnet_swin_tiny_v2.tflite") {
                // Delegation keeps the deformable convolution samples alive across partitions.
                val model = interpreter ?: Interpreter(
                    file,
                    Interpreter.Options().setNumThreads(threads).setUseXNNPACK(false)
                ).also { interpreter = it }
                val output = FloatArray(model.getOutputTensor(0).numElements())
                model.run(FloatBuffer.wrap(input), FloatBuffer.wrap(output))
                return@submit output
            }

            if (file != null && (
                        name.startsWith("ddcolor_") ||
                                name == "dehazeformer_t.tflite" ||
                                name == "docshadow_sd7k.tflite"
                        )
            ) {
                // CompiledModel 2.5.0 retains the initial allocation for data-dependent outputs.
                val model = interpreter ?: Interpreter(
                    file,
                    Interpreter.Options().setNumThreads(threads)
                ).also { interpreter = it }
                model.resizeInput(0, requireNotNull(shape))
                val output = FloatArray(shape[1] * shape[2] * 3)
                model.run(FloatBuffer.wrap(input), FloatBuffer.wrap(output))
                val expected = if (name.startsWith("ddcolor_")) {
                    intArrayOf(1, 3, shape[1], shape[2])
                } else intArrayOf(1, shape[1], shape[2], 3)
                check(model.getOutputTensor(0).shape().contentEquals(expected))
                return@submit output
            }

            val verified = settings.getBoolean(key, false)
            if (!verified) {
                if (settings.contains(key)) return@submit runOnCpu(input, shape, control, inputName)
                // A native driver crash can terminate the process before we catch an exception.
                settings.edit(commit = true) { putBoolean(key, false) }
            }

            val result = try {
                engine(Accelerator.GPU).run(input, shape, control, inputName).also { values ->
                    check(values.all { it.isFinite() }) { "Invalid GPU result for $name" }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                blockGpu(error)
                return@submit runOnCpu(input, shape, control, inputName)
            } catch (error: LinkageError) {
                blockGpu(error)
                return@submit runOnCpu(input, shape, control, inputName)
            }

            if (verified) return@submit result

            val reference = Engine(Accelerator.CPU).use { it.run(input, shape, control, inputName) }
            if (!matches(reference, result)) {
                blockGpu(IllegalStateException("GPU output differs for $name"))
                return@submit reference
            }

            settings.edit { putBoolean(key, true) }
            "GPU output verified for $name".makeLog(TAG)
            result
        }.get()
    } catch (error: ExecutionException) {
        throw error.cause ?: error
    }

    private fun engine(accelerator: Accelerator): Engine {
        engine?.let {
            if (it.accelerator == accelerator) return it
            it.close()
            engine = null
        }
        return Engine(accelerator).also { engine = it }
    }

    private fun runOnCpu(
        input: FloatArray,
        shape: IntArray?,
        control: FloatArray?,
        inputName: String
    ): FloatArray =
        engine(Accelerator.CPU).run(input, shape, control, inputName)

    private fun blockGpu(error: Throwable) {
        settings.edit { putBoolean(key, false) }
        error.makeLog(TAG, Logger.Level.Warn)
        engine?.close()
        engine = null
    }

    private fun verifyModel(file: File) {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        check(digest.digest().toHexString() == checksum) { "Invalid checksum for $name" }
    }

    @Synchronized
    override fun close() {
        if (worker.isShutdown) return
        worker.execute {
            interpreter?.close()
            interpreter = null
            engine?.close()
            engine = null
        }
        worker.shutdown()
    }

    private inner class Engine(val accelerator: Accelerator) : Closeable {

        private val options = CompiledModel.Options(accelerator).apply {
            cpuOptions = CompiledModel.CpuOptions(numThreads = threads)
            if (accelerator == Accelerator.GPU) {
                val directory = File(context.codeCacheDir, "litert/$version").apply(File::mkdirs)
                gpuOptions = CompiledModel.GpuOptions(
                    precision = CompiledModel.GpuOptions.Precision.FP16,
                    priority = CompiledModel.GpuOptions.Priority.NORMAL,
                    serializationDir = directory.absolutePath,
                    modelCacheKey = checksum,
                    serializeProgramCache = true
                )
            }
        }
        private val model = if (file != null) {
            CompiledModel.create(file.absolutePath, options)
        } else {
            CompiledModel.create(context.assets, name, options)
        }

        private var size: IntArray? = null
        private var inputs = emptyList<TensorBuffer>()
        private var outputs = emptyList<TensorBuffer>()

        fun run(
            input: FloatArray,
            shape: IntArray?,
            control: FloatArray?,
            inputName: String
        ): FloatArray {
            if (shape != null && !shape.contentEquals(size)) {
                releaseBuffers()
                model.resizeInputTensor(inputName, shape)
                size = shape
            }
            if (inputs.isEmpty()) {
                inputs = model.createInputBuffers()
                val fullGpu = accelerator == Accelerator.GPU && model.isNonCpuFullyAccelerated()
                "$name backend=$accelerator fullGpu=$fullGpu threads=$threads".makeLog(TAG)
            }
            if (outputs.isEmpty()) outputs = model.createOutputBuffers()
            check(inputs.size == if (control == null) 1 else 2)
            inputs[0].writeFloat(input)
            if (control != null) inputs[1].writeFloat(control)
            model.run(inputs, outputs)
            return outputs.single().readFloat()
        }

        private fun releaseBuffers() {
            inputs.forEach(TensorBuffer::close)
            outputs.forEach(TensorBuffer::close)
            inputs = emptyList()
            outputs = emptyList()
        }

        override fun close() {
            releaseBuffers()
            model.close()
        }
    }

    internal companion object {
        private const val TAG = "LiteRT"

        fun matches(reference: FloatArray, result: FloatArray): Boolean {
            if (reference.size != result.size || result.isEmpty()) return false
            var error = 0.0
            for (index in result.indices) {
                val delta = abs(reference[index] - result[index])
                if (!delta.isFinite() || delta > 0.1f) return false
                error += delta
            }
            return error / result.size < 0.003
        }
    }
}

internal fun Bitmap.toRgbInput(): FloatArray {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    val input = FloatArray(pixels.size * 3)
    pixels.forEachIndexed { index, color ->
        input[index * 3] = Color.red(color) / 255f
        input[index * 3 + 1] = Color.green(color) / 255f
        input[index * 3 + 2] = Color.blue(color) / 255f
    }
    return input
}