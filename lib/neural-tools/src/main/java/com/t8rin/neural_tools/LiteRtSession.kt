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
import android.os.Build
import android.os.StatFs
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
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import kotlin.math.abs

class LiteRtSession private constructor(
    private val file: File,
    val checksum: String,
    val requestedThreads: Int,
    private val models: ModelFiles?,
    private val cacheWeights: Boolean = false
) : Closeable, NeuralTool() {

    constructor(file: File, checksum: String, threads: Int = 0) : this(
        file, checksum, threads, null
    )

    internal constructor(
        models: ModelFiles,
        name: String,
        threads: Int = 0,
        cacheWeights: Boolean = false
    ) : this(models.file(name), models.model(name).sha256, threads, models, cacheWeights)

    private val name = file.name
    private val settings = context.getSharedPreferences("litert", Context.MODE_PRIVATE)

    private val isAiDetector = name.startsWith("ai_detector_")
    private val isArcFace = name == "arcface.tflite"
    private val isDepth = name.startsWith("depth_anything_")
    private val isQuantizedDepth = name == "depth_anything_v3_large_int4.tflite" ||
            name == "depth_anything_v3_mono_large_q4.tflite"
    private val isSmallModel = file.length() <= 32L * 1024 * 1024

    private val floatModelThreads = FLOAT_MODEL_THREADS[name]
    private val threads = Runtime.getRuntime().availableProcessors().coerceIn(
        1,
        when {
            requestedThreads > 0 -> requestedThreads
            isQuantizedDepth || isArcFace -> 6
            else -> floatModelThreads ?: 4
        }
    )

    private val gpuPrecision = if (isAiDetector || name in FP32_MODELS) {
        CompiledModel.GpuOptions.Precision.FP32
    } else CompiledModel.GpuOptions.Precision.FP16
    private val version = "$runtimeVersion-$gpuPrecision"
    private val key = "$version-$checksum"

    private val useGpu: Boolean
        get() = !isArcFace && NeuralTool.useGpu()

    private val canVerifyGpu by lazy {
        val memory = ActivityManager.MemoryInfo().apply {
            context.getSystemService<ActivityManager>()?.getMemoryInfo(this)
        }
        !memory.lowMemory && memory.availMem > memory.threshold
    }

    val needsGpuVerification: Boolean
        get() = floatModelThreads == null && useGpu && !settings.contains(key) && canVerifyGpu

    val isUsingGpu: Boolean
        get() = engine?.accelerator == Accelerator.GPU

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

    private val worker = Executors.newSingleThreadExecutor()
    private var engine: Engine? = null
    private var interpreter: Interpreter? = null
    private var cpuModel: FloatModel? = null

    @Synchronized
    fun prepare(dynamicDepth: Boolean = false) {
        if (worker.isShutdown) return

        worker.execute {
            if (engine != null || cpuModel != null) return@execute
            val useFloatModel = floatModelThreads != null || dynamicDepth
            if (!useFloatModel && (!useGpu || !settings.getBoolean(key, false))) return@execute
            try {
                verifyModel()
                if (useFloatModel) floatModel()
                else engine(Accelerator.GPU)
            } catch (error: Exception) {
                error.makeLog(TAG, Logger.Level.Warn)
            } catch (error: LinkageError) {
                if (useFloatModel) error.makeLog(TAG, Logger.Level.Warn) else blockGpu(error)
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
        worker.submit<FloatArray> {
            if (engine == null && interpreter == null && cpuModel == null) {
                verifyModel()
            }

            when {
                name == "birefnet_swin_tiny_v2.tflite" -> {
                    runBiRefNet(input)
                }

                shape != null && (floatModelThreads != null || isDepth) -> {
                    runFloatModel(
                        input = input,
                        shape = shape
                    )
                }

                else -> {
                    runCompiled(
                        input = input,
                        shape = shape,
                        control = control,
                        inputName = inputName,
                        verificationTile = verificationTile
                    )
                }
            }
        }.get()
    } catch (error: ExecutionException) {
        throw error.cause ?: error
    }

    private fun runBiRefNet(input: FloatArray): FloatArray {
        val model = interpreter ?: Interpreter(
            file,
            Interpreter.Options().setNumThreads(threads).setUseXNNPACK(false)
        ).also { interpreter = it }
        val output = FloatArray(model.getOutputTensor(0).numElements())
        model.run(FloatBuffer.wrap(input), FloatBuffer.wrap(output))
        return output
    }

    private fun floatModel() = cpuModel ?: FloatModel(file, threads).also { cpuModel = it }

    private fun runFloatModel(input: FloatArray, shape: IntArray): FloatArray {
        val model = floatModel()
        val outputShape = when {
            name.startsWith("ddcolor_") -> intArrayOf(1, 3, shape[1], shape[2])
            name.startsWith("depth_anything_v2_") -> intArrayOf(1, shape[1], shape[2], 1)
            isDepth -> intArrayOf(1, 2, shape[1], shape[2])
            else -> shape
        }
        return model.run(input, shape, outputShape)
    }

    private fun canVerifyInParallel(verificationTile: Boolean, inputSize: Int): Boolean {
        if (verificationTile) return isSmallModel && inputSize <= 128 * 128 * 3
        return name in PARALLEL_VERIFICATION_MODELS
    }

    private fun runCompiled(
        input: FloatArray,
        shape: IntArray?,
        control: FloatArray?,
        inputName: String,
        verificationTile: Boolean
    ): FloatArray {
        fun Engine.infer() = run(input, shape, control, inputName)
        fun cpuReference() = Engine(Accelerator.CPU).use { it.infer() }

        val verified = settings.getBoolean(key, false)
        if (!useGpu || (!verified && (settings.contains(key) || !canVerifyGpu))) {
            return engine(Accelerator.CPU).infer()
        }

        if (!verified) settings.edit(commit = true) { putBoolean(key, false) }

        val pending = if (!verified && canVerifyInParallel(verificationTile, input.size)) {
            CompletableFuture.supplyAsync { cpuReference() }
        } else null

        fun fallback(error: Throwable): FloatArray {
            blockGpu(error)
            return pending?.get() ?: engine(Accelerator.CPU).infer()
        }

        val result = try {
            engine(Accelerator.GPU).infer().also { values ->
                check(values.all { it.isFinite() }) { "Invalid GPU result for $name" }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return fallback(error)
        } catch (error: LinkageError) {
            return fallback(error)
        }

        if (verified) return result

        val reference = pending?.get() ?: cpuReference()
        if (!matches(reference, result)) {
            blockGpu(IllegalStateException("GPU output differs for $name"))
            return reference
        }

        settings.edit { putBoolean(key, true) }
        "GPU output verified for $name".makeLog(TAG)
        return result
    }

    private fun engine(accelerator: Accelerator): Engine {
        engine?.let {
            if (it.accelerator == accelerator) return it
            it.close()
            engine = null
        }
        val sharedKey = "$key-shared"
        return if (accelerator == Accelerator.GPU && settings.getBoolean(sharedKey, true)) {
            try {
                Engine(accelerator, shareConstants = true)
            } catch (error: LiteRtException) {
                Engine(accelerator).also {
                    error.makeLog(TAG, Logger.Level.Warn)
                    settings.edit { putBoolean(sharedKey, false) }
                }
            }
        } else {
            Engine(accelerator, cacheWeights = cacheWeights)
        }.also { engine = it }
    }

    private fun blockGpu(error: Throwable) {
        settings.edit { putBoolean(key, false) }
        error.makeLog(TAG, Logger.Level.Warn)
        engine?.close()
        engine = null
        clearCache(checksum)
    }

    private fun verifyModel() {
        val valid = models?.let { it.isValid(it.model(name)) } ?: (file.modelSha256() == checksum)
        check(valid) { "Invalid checksum for $name" }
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
        shareConstants: Boolean? = null,
        cacheWeights: Boolean = false
    ) : Closeable {

        private val options = CompiledModel.Options(accelerator).apply {
            cpuOptions = CompiledModel.CpuOptions(
                numThreads = threads,
                xnnPackFlags = if (isQuantizedDepth && accelerator == Accelerator.CPU) {
                    QUANTIZED_DEPTH_FLAGS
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
        private val model = if (cacheWeights && accelerator == Accelerator.CPU) {
            openWithWeightCache(file, checksum, options)
        } else CompiledModel.create(file.absolutePath, options)

        val hasSmallInput: Boolean
            get() = size?.all { it in 1..256 } == true

        private var size: IntArray? = null
        private val buffers = ModelBuffers(model)

        fun run(
            input: FloatArray,
            shape: IntArray?,
            control: FloatArray?,
            inputName: String
        ): FloatArray {
            if (shape != null && !shape.contentEquals(size)) {
                buffers.close()
                model.resizeInputTensor(inputName, shape)
                size = shape.copyOf()
            }
            if (buffers.allocate()) {
                if (shape != null && accelerator == Accelerator.GPU) {
                    val bytes = model.getInputBufferRequirements(inputName).bufferSize
                    check(bytes >= input.size * Float.SIZE_BYTES) { "Insufficient GPU buffer for $name" }
                }
                val fullGpu = accelerator == Accelerator.GPU && model.isNonCpuFullyAccelerated()
                "$name backend=$accelerator fullGpu=$fullGpu threads=$threads".makeLog(TAG)
            }
            val values = if (control == null) arrayOf(input) else arrayOf(input, control)
            return buffers.run(values).single().readFloat()
        }

        override fun close() {
            buffers.close()
            model.close()
        }
    }

    companion object : NeuralTool() {
        private const val TAG = "LiteRT"
        private const val QUANTIZED_DEPTH_FLAGS = 0x4B

        private val FLOAT_MODEL_THREADS = mapOf(
            "scunet_gray_25_fp16.tflite" to 6,
            "scunet_gray_50_fp16.tflite" to 6,
            "dehazeformer_t.tflite" to 6,
            "depth_anything_v3_small_int8.tflite" to 6,
            "depth_anything_v3_base_int4.tflite" to 6,
            "ddcolor_paper_tiny.tflite" to 6,
            "zero_dcepp.tflite" to 4,
            "docshadow_sd7k.tflite" to 4,
            "ddcolor_modelscope.tflite" to 4,
            "ddcolor_artistic.tflite" to 4
        )

        private val PARALLEL_VERIFICATION_MODELS = setOf(
            "uvdoc_grid.tflite",
            "modnet_portrait_matting.tflite",
            "ai_detector_resnet50_fp32.tflite"
        )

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

        private val runtimeVersion get() = "2.5.0-${Build.FINGERPRINT.hashCode()}"

        internal fun openWithWeightCache(
            file: File,
            checksum: String,
            options: CompiledModel.Options
        ): CompiledModel {
            val directory = cacheDirectory(checksum)
            val weights = File(directory, "$runtimeVersion.xnn")
            if (!weights.isFile) {
                val hasSpace = (directory.isDirectory || directory.mkdirs()) &&
                        StatFs(directory.path).availableBytes >= file.length() * 2
                if (!hasSpace) return CompiledModel.create(file.absolutePath, options)
            }

            val cpu = options.cpuOptions
            options.cpuOptions = cpu?.copy(xnnPackWeightCachePath = weights.absolutePath)
            return try {
                CompiledModel.create(file.absolutePath, options)
            } catch (error: LiteRtException) {
                error.makeLog(TAG, Logger.Level.Warn)
                weights.delete()
                options.cpuOptions = cpu
                CompiledModel.create(file.absolutePath, options)
            }
        }

        private fun cacheDirectory(checksum: String) =
            File(context.codeCacheDir, "litert/$checksum")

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

internal class CpuModel private constructor(
    private val model: CompiledModel
) : Closeable {
    constructor(file: File, threads: Int) : this(
        CompiledModel.create(file.absolutePath, options(threads))
    )

    constructor(models: ModelFiles, name: String, threads: Int) : this(
        LiteRtSession.openWithWeightCache(
            file = models.file(name),
            checksum = models.model(name).sha256,
            options = options(threads)
        )
    )

    constructor(asset: String, threads: Int, context: Context) : this(
        CompiledModel.create(context.assets, asset, options(threads))
    )

    private val shapes = mutableMapOf<String, IntArray>()
    private val buffers = ModelBuffers(model)

    fun resizeInput(name: String, shape: IntArray) {
        if (shape.contentEquals(shapes[name])) return
        buffers.close()
        model.resizeInputTensor(name, shape)
        shapes[name] = shape.copyOf()
    }

    fun <T> run(vararg values: FloatArray, read: (List<TensorBuffer>) -> T): T {
        buffers.allocate()
        return read(buffers.run(values))
    }

    override fun close() {
        buffers.close()
        model.close()
    }

    private companion object {
        fun options(threads: Int) = CompiledModel.Options(Accelerator.CPU).apply {
            cpuOptions = CompiledModel.CpuOptions(
                numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, threads)
            )
        }
    }
}

private class ModelBuffers(private val model: CompiledModel) : Closeable {
    private var inputs = emptyList<TensorBuffer>()
    private var outputs = emptyList<TensorBuffer>()

    fun allocate(): Boolean {
        if (inputs.isNotEmpty()) return false
        outputs = model.createOutputBuffers()
        try {
            inputs = model.createInputBuffers()
        } catch (error: Throwable) {
            close()
            throw error
        }
        return true
    }

    fun run(values: Array<out FloatArray>): List<TensorBuffer> {
        check(inputs.size == values.size)
        values.forEachIndexed { index, value -> inputs[index].writeFloat(value) }
        model.run(inputs, outputs)
        return outputs
    }

    override fun close() {
        inputs.forEach(TensorBuffer::close)
        outputs.forEach(TensorBuffer::close)
        inputs = emptyList()
        outputs = emptyList()
    }
}