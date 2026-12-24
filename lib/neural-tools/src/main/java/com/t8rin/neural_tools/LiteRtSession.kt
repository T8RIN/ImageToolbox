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

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.core.content.edit
import androidx.core.content.getSystemService
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.LiteRtException
import com.google.ai.edge.litert.TensorBuffer
import com.t8rin.litert.FloatModel
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.File
import java.nio.FloatBuffer
import java.security.MessageDigest
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import kotlin.math.abs

class LiteRtSession private constructor(
    private val name: String,
    val checksum: String,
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
    private val isAiDetector = name.startsWith("ai_detector_")
    private val gpuPrecision = if (isAiDetector || name in FP32_MODELS) {
        CompiledModel.GpuOptions.Precision.FP32
    } else CompiledModel.GpuOptions.Precision.FP16
    private val version = "2.5.0-${Build.FINGERPRINT.hashCode()}-$gpuPrecision"
    private val key = "$version-$checksum"

    private val isQuantizedDepth = name == "depth_anything_v3_large_int4.tflite" ||
            name == "depth_anything_v3_mono_large_q4.tflite"
    private val floatModelThreads = when (name) {
        "scunet_gray_25_fp16.tflite",
        "scunet_gray_50_fp16.tflite",
        "dehazeformer_t.tflite",
        "depth_anything_v3_small_int8.tflite",
        "depth_anything_v3_base_int4.tflite",
        "ddcolor_paper_tiny.tflite" -> 6

        "zero_dcepp.tflite",
        "docshadow_sd7k.tflite",
        "ddcolor_modelscope.tflite",
        "ddcolor_artistic.tflite" -> 4
        else -> null
    }

    val isUsingGpu: Boolean
        get() = engine?.accelerator == Accelerator.GPU

    private val isSmallModel = file != null && file.length() <= 32L * 1024 * 1024

    val canKeepGpuSession: Boolean
        get() {
            if (!isUsingGpu || !settings.getBoolean(key, false)) return false
            if (!isAiDetector) return isSmallModel && engine?.hasSmallInput == true

            val manager = context.getSystemService<ActivityManager>() ?: return false
            if (manager.isLowRamDevice) return false
            val memory = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(memory)
            return !memory.lowMemory
        }

    private val useGpu: Boolean
        get() = name != "version-RFB-320.tflite" && name != "arcface.tflite" && NeuralTool.useGpu()

    val needsGpuVerification: Boolean
        get() = floatModelThreads == null && useGpu && !settings.contains(key)

    private val worker = Executors.newSingleThreadExecutor()
    private val threads = Runtime.getRuntime().availableProcessors().coerceIn(
        1,
        when {
            requestedThreads > 0 -> requestedThreads
            isQuantizedDepth || name == "arcface.tflite" -> 6
            else -> floatModelThreads ?: 4
        }
    )
    private var engine: Engine? = null
    private var interpreter: Interpreter? = null
    private var cpuModel: FloatModel? = null

    @Synchronized
    fun prepare(dynamicDepth: Boolean = false) {
        if (worker.isShutdown) return

        worker.execute {
            if (engine != null || cpuModel != null || file == null) return@execute
            try {
                if (floatModelThreads != null || dynamicDepth) {
                    verifyModel(file)
                    cpuModel = FloatModel(file, threads)
                } else if (useGpu && settings.getBoolean(key, false)) {
                    verifyModel(file)
                    engine(Accelerator.GPU)
                }
            } catch (error: Exception) {
                error.makeLog(TAG, Logger.Level.Warn)
            } catch (error: LinkageError) {
                if (floatModelThreads == null && !dynamicDepth) blockGpu(error)
                else error.makeLog(TAG, Logger.Level.Warn)
            }
        }
    }

    fun run(
        input: FloatArray,
        shape: IntArray? = null,
        control: FloatArray? = null,
        inputName: String = "input",
        verificationTile: Boolean = false
    ): FloatArray = try {
        // Keep creation, invocation and destruction on the same thread for OpenGL.
        worker.submit<FloatArray> {
            if (file != null && engine == null && interpreter == null && cpuModel == null) {
                verifyModel(file)
            }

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

            val dynamicDepth = shape != null && name.startsWith("depth_anything_")
            if (file != null && (floatModelThreads != null || dynamicDepth)) {
                // CompiledModel 2.5.0 retains the initial allocation for data-dependent outputs.
                requireNotNull(shape)
                val model = cpuModel ?: FloatModel(file, threads).also { cpuModel = it }
                val outputShape = when {
                    name.startsWith("ddcolor_") -> intArrayOf(1, 3, shape[1], shape[2])
                    name.startsWith("depth_anything_v2_") -> intArrayOf(1, shape[1], shape[2], 1)
                    dynamicDepth -> intArrayOf(1, 2, shape[1], shape[2])
                    else -> shape
                }
                return@submit model.run(input, shape, outputShape)
            }

            if (!useGpu) {
                return@submit runOnCpu(input, shape, control, inputName)
            }

            val verified = settings.getBoolean(key, false)
            if (!verified) {
                if (settings.contains(key)) {
                    return@submit runOnCpu(input, shape, control, inputName)
                }

                // A native driver crash can terminate the process before we catch an exception.
                settings.edit(commit = true) { putBoolean(key, false) }
            }

            fun cpuReference() = Engine(Accelerator.CPU).use {
                it.run(input, shape, control, inputName)
            }

            // Overlap the reference run with GPU compilation only where peak memory stays low.
            val parallelCheck = if (verificationTile) {
                isSmallModel && input.size <= 128 * 128 * 3
            } else {
                name == "uvdoc_grid.tflite" || name == "modnet_portrait_matting.tflite" ||
                        name == "ai_detector_resnet50_fp32.tflite"
            }
            val pending = if (!verified && parallelCheck) {
                CompletableFuture.supplyAsync { cpuReference() }
            } else null

            val result = try {
                engine(Accelerator.GPU).run(input, shape, control, inputName).also { values ->
                    check(values.all { it.isFinite() }) { "Invalid GPU result for $name" }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                blockGpu(error)
                return@submit pending?.get() ?: runOnCpu(input, shape, control, inputName)
            } catch (error: LinkageError) {
                blockGpu(error)
                return@submit pending?.get() ?: runOnCpu(input, shape, control, inputName)
            }

            if (verified) return@submit result

            val reference = pending?.get() ?: cpuReference()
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
        val sharedKey = "$key-shared"
        val next = if (accelerator == Accelerator.GPU && settings.getBoolean(sharedKey, true)) {
            try {
                Engine(accelerator, shareConstants = true)
            } catch (error: LiteRtException) {
                // OpenGL can run the same graph without constant tensor sharing.
                Engine(accelerator).also {
                    error.makeLog(TAG, Logger.Level.Warn)
                    settings.edit { putBoolean(sharedKey, false) }
                }
            }
        } else Engine(accelerator)

        engine = next
        return next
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
        clearCache(checksum)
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
            cpuModel?.close()
            cpuModel = null
            interpreter?.close()
            interpreter = null
            engine?.close()
            engine = null
        }
        worker.shutdown()
    }

    private inner class Engine(
        val accelerator: Accelerator,
        shareConstants: Boolean? = null
    ) : Closeable {

        private val options = CompiledModel.Options(accelerator).apply {
            cpuOptions = CompiledModel.CpuOptions(
                numThreads = threads,
                xnnPackFlags = if (isQuantizedDepth && accelerator == Accelerator.CPU) {
                    // QS8, QU8, dynamic fully connected layers and latest XNNPACK operators.
                    0x4B
                } else null
            )
            if (accelerator == Accelerator.GPU) {
                val directory = cacheDirectory(checksum).resolve(version).apply(File::mkdirs)
                gpuOptions = CompiledModel.GpuOptions(
                    precision = gpuPrecision,
                    priority = CompiledModel.GpuOptions.Priority.NORMAL,
                    serializationDir = directory.absolutePath,
                    modelCacheKey = if (shareConstants == true) "$checksum-shared" else checksum,
                    constantTensorSharing = shareConstants,
                    serializeProgramCache = true
                )
            }
        }
        private val model = if (file != null) {
            CompiledModel.create(file.absolutePath, options)
        } else {
            CompiledModel.create(context.assets, name, options)
        }

        val hasSmallInput: Boolean
            get() = size?.all { it in 1..256 } == true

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
                // Requesting the outputs makes LiteRT update allocations after resizeInputTensor.
                outputs = model.createOutputBuffers()
                inputs = model.createInputBuffers()
                if (shape != null && accelerator == Accelerator.GPU) {
                    val bytes = model.getInputBufferRequirements(inputName).bufferSize
                    check(bytes >= input.size * Float.SIZE_BYTES) { "Insufficient GPU buffer for $name" }
                }
                val fullGpu = accelerator == Accelerator.GPU && model.isNonCpuFullyAccelerated()
                "$name backend=$accelerator fullGpu=$fullGpu threads=$threads".makeLog(TAG)
            }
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

    companion object {
        private const val TAG = "LiteRT"
        private val FP32_MODELS = setOf(
            "u2net.tflite",
            "u2netp.tflite",
            "uvdoc_grid.tflite",
            "modnet_portrait_matting.tflite",
            "style_mobilenet.tflite",
            "transformer_separable.tflite",
            "aesfa_style.tflite",
            "aesfa_transform.tflite",
            "RealESRGAN_x2plus.tflite",
            "2xVHS2HD-RealPLKSR.tflite",
            "deblurring_nafnet_2025may.tflite",
            "restormer_deraining.tflite"
        )

        private fun cacheDirectory(checksum: String) =
            File(NeuralTool.application.codeCacheDir, "litert/$checksum")

        fun clearCache(checksum: String) {
            if (checksum.length == 64 && checksum.all { it in '0'..'9' || it in 'a'..'f' }) {
                cacheDirectory(checksum).deleteRecursively()
            }
        }

        internal fun matches(reference: FloatArray, result: FloatArray): Boolean {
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

internal class CpuModel(file: File, threads: Int) : Closeable {
    private val model = CompiledModel.create(
        file.absolutePath,
        CompiledModel.Options(Accelerator.CPU).apply {
            cpuOptions = CompiledModel.CpuOptions(
                numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, threads)
            )
        }
    )
    private val shapes = mutableMapOf<String, IntArray>()
    private var inputs = emptyList<TensorBuffer>()
    private var outputs = emptyList<TensorBuffer>()

    fun resizeInput(name: String, shape: IntArray) {
        if (shape.contentEquals(shapes[name])) return
        releaseBuffers()
        model.resizeInputTensor(name, shape)
        shapes[name] = shape
    }

    fun <T> run(vararg values: FloatArray, read: (List<TensorBuffer>) -> T): T {
        if (inputs.isEmpty()) {
            // Output allocation applies pending resizes before the input buffers are created.
            outputs = model.createOutputBuffers()
            try {
                inputs = model.createInputBuffers()
            } catch (error: Throwable) {
                releaseBuffers()
                throw error
            }
        }
        values.forEachIndexed { index, value -> inputs[index].writeFloat(value) }
        model.run(inputs, outputs)
        return read(outputs)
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