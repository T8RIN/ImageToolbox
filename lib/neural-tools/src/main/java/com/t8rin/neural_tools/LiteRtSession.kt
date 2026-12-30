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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.File
import java.nio.FloatBuffer
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.time.Duration.Companion.nanoseconds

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
    private val gpuKey = "fast-$key"
    private val gpuShapeKey = "$gpuKey-shape"

    val canUseGpu: Boolean
        get() = floatModelThreads == null && useGpu &&
                settings.getBoolean(gpuKey, settings.getBoolean(key, true))

    val needsGpuVerification: Boolean
        get() = canUseGpu && !settings.contains(gpuKey)

    private val useGpu: Boolean
        get() = !isArcFace && NeuralTool.useGpu()

    private fun hasVerificationMemory(bytes: Long): Boolean {
        val memory = ActivityManager.MemoryInfo().apply {
            context.getSystemService<ActivityManager>()?.getMemoryInfo(this)
        }
        val runtime = Runtime.getRuntime()
        val available = runtime.maxMemory() - runtime.totalMemory() + runtime.freeMemory()
        return !memory.lowMemory && memory.availMem - memory.threshold > bytes && available > bytes
    }

    val isUsingGpu: Boolean
        get() = engine?.accelerator == Accelerator.GPU

    val canKeepGpuSession: Boolean
        get() {
            if (!isAiDetector) {
                return isSmallModel && engine?.hasSmallInput == true &&
                        (verifyingGpu.get() === this || isUsingGpu && settings.getBoolean(
                            gpuKey,
                            false
                        ))
            }
            if (!isUsingGpu || !settings.getBoolean(gpuKey, false)) return false

            val manager = context.getSystemService<ActivityManager>() ?: return false
            if (manager.isLowRamDevice) return false
            val memory = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(memory)
            return !memory.lowMemory
        }

    private var worker = Executors.newSingleThreadExecutor()
    private var idle = false

    @Volatile
    private var engine: Engine? = null
    private var interpreter: Interpreter? = null
    private var cpuModel: FloatModel? = null

    @Synchronized
    fun prepare(dynamicDepth: Boolean = false) {
        if (worker.isShutdown) return

        idle = false
        worker.execute {
            if (engine != null || cpuModel != null) return@execute
            val useFloatModel = floatModelThreads != null || dynamicDepth
            if (!useFloatModel && (!useGpu || !settings.getBoolean(gpuKey, false))) return@execute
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

    @Synchronized
    private fun submit(inference: () -> FloatArray) = worker.submit<FloatArray>(inference).also {
        idle = false
    }

    fun run(
        input: FloatArray,
        shape: IntArray? = null,
        control: FloatArray? = null,
        inputName: String = "input",
        verificationTile: Boolean = false,
        firstTile: Boolean = true,
        lastTile: Boolean = true
    ): FloatArray = try {
        submit {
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
                        verificationTile = verificationTile,
                        firstTile = firstTile,
                        lastTile = lastTile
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

    private fun runCompiled(
        input: FloatArray,
        shape: IntArray?,
        control: FloatArray?,
        inputName: String,
        verificationTile: Boolean,
        firstTile: Boolean,
        lastTile: Boolean
    ): FloatArray {
        fun Engine.infer() = run(input, shape, control, inputName)

        fun inferGpu(reference: FloatArray? = null): FloatArray = try {
            engine(Accelerator.GPU).infer().also { values ->
                if (reference == null) {
                    check(values.all { it.isFinite() }) { "Invalid GPU result for $name" }
                } else {
                    check(matches(reference, values)) { "GPU output differs for $name" }
                    markGpuVerified(shape)
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            blockGpu(error)
            reference ?: engine(Accelerator.CPU).infer()
        } catch (error: LinkageError) {
            blockGpu(error)
            reference ?: engine(Accelerator.CPU).infer()
        }

        if (!useGpu) return engine(Accelerator.CPU).infer()

        val verified = if (firstTile) settings.getBoolean(gpuKey, false) else isUsingGpu
        if (verified) {
            if (!verificationTile || settings.getString(
                    gpuShapeKey,
                    null
                ) == shape.contentToString()
            ) {
                return inferGpu()
            }
        } else if (!verificationTile && !lastTile || !needsGpuVerification) {
            return engine(Accelerator.CPU).infer()
        }

        val cpu = engine(Accelerator.CPU)
        if (verifyingGpu.get() != null) return cpu.infer()
        val started = System.nanoTime()
        val result = cpu.infer()
        val elapsed = System.nanoTime() - started
        val bytes =
            (input.size.toLong() + (control?.size ?: 0) + 2L * result.size) * Float.SIZE_BYTES
        if (!hasVerificationMemory(bytes) || !verifyingGpu.compareAndSet(null, this)) return result

        if (verificationTile) {
            try {
                if (!verified && !needsGpuVerification) return result
                settings.edit(commit = true) { putBoolean(gpuKey, false) }
                return inferGpu(result)
            } catch (error: OutOfMemoryError) {
                blockGpu(error)
                return result
            } finally {
                verifyingGpu.set(null)
            }
        }

        try {
            verifyGpu(
                input = input.copyOf(),
                shape = shape?.copyOf(),
                control = control?.copyOf(),
                inputName = inputName,
                reference = result.copyOf(),
                cpuTime = elapsed
            )
        } catch (error: OutOfMemoryError) {
            verifyingGpu.set(null)
            error.makeLog(TAG, Logger.Level.Warn)
        }
        return result
    }

    private fun releaseCpu() {
        val release = synchronized(this) {
            idle = true
            if (worker.isShutdown) null else worker.submit {
                if (engine?.accelerator == Accelerator.CPU) {
                    engine?.close()
                    engine = null
                }
            }
        }
        if (release == null) worker.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS)
        else release.get()
    }

    private fun verifyGpu(
        input: FloatArray,
        shape: IntArray?,
        control: FloatArray?,
        inputName: String,
        reference: FloatArray,
        cpuTime: Long
    ) {
        val probe = Executors.newSingleThreadExecutor()
        CoroutineScope(probe.asCoroutineDispatcher()).launch {
            var retained = false
            try {
                // Keep the CPU session warm if another image follows immediately.
                pendingOperations.debounce(cpuTime.nanoseconds).first { it == 0 }
                releaseCpu()
                if (!needsGpuVerification) return@launch
                val bytes = reference.size.toLong() * Float.SIZE_BYTES
                fun canContinue() =
                    useGpu && pendingOperations.value == 0 && hasVerificationMemory(bytes)
                if (!canContinue()) return@launch
                verifyModel()
                settings.edit(commit = true) { putBoolean(gpuKey, false) }

                val gpu = openGpuEngine()
                try {
                    fun measure(): Long {
                        val started = System.nanoTime()
                        val result = gpu.run(input, shape, control, inputName)
                        val elapsed = System.nanoTime() - started
                        check(matches(reference, result)) { "GPU output differs for $name" }
                        return elapsed
                    }

                    val gpuTime = if (canContinue()) {
                        measure()
                        if (canContinue()) measure() else null
                    } else null
                    if (gpuTime == null || !file.isFile || !canContinue()) {
                        settings.edit { remove(gpuKey) }
                        return@launch
                    }

                    if (gpuTime < cpuTime) {
                        synchronized(this@LiteRtSession) {
                            // LiteRT must run on the same thread that opened the GPU model.
                            if (idle && !worker.isShutdown) {
                                worker.shutdown()
                                worker = probe
                                engine = gpu
                                retained = true
                            }
                            markGpuVerified(shape)
                        }
                    }
                    "GPU verification for $name CPU=${cpuTime / 1_000_000}ms GPU=${gpuTime / 1_000_000}ms".makeLog(
                        TAG
                    )
                } finally {
                    if (!retained) gpu.close()
                }
            } catch (error: Exception) {
                error.makeLog(TAG, Logger.Level.Warn)
            } catch (error: LinkageError) {
                error.makeLog(TAG, Logger.Level.Warn)
            } catch (error: OutOfMemoryError) {
                error.makeLog(TAG, Logger.Level.Warn)
            } finally {
                if (!retained) probe.shutdown()
                verifyingGpu.set(null)
            }
        }
    }

    private fun markGpuVerified(shape: IntArray?) {
        settings.edit {
            putBoolean(gpuKey, true)
            if (shape != null) putString(gpuShapeKey, shape.contentToString())
        }
    }

    private fun engine(accelerator: Accelerator): Engine {
        engine?.let {
            if (it.accelerator == accelerator) return it
            it.close()
            engine = null
        }
        return if (accelerator == Accelerator.GPU) {
            openGpuEngine()
        } else {
            Engine(accelerator, cacheWeights = cacheWeights)
        }.also { engine = it }
    }

    private fun openGpuEngine(): Engine {
        val sharedKey = "$key-shared"
        if (!settings.getBoolean(sharedKey, true)) return Engine(Accelerator.GPU)
        return try {
            Engine(Accelerator.GPU, shareConstants = true)
        } catch (error: LiteRtException) {
            Engine(Accelerator.GPU).also {
                error.makeLog(TAG, Logger.Level.Warn)
                settings.edit { putBoolean(sharedKey, false) }
            }
        }
    }

    private fun blockGpu(error: Throwable) {
        settings.edit { putBoolean(gpuKey, false) }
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

        private val verifyingGpu = AtomicReference<LiteRtSession>()
        private val pendingOperations = MutableStateFlow(0)

        fun deferGpuVerificationUntil(job: Job) {
            pendingOperations.update { it + 1 }
            job.invokeOnCompletion { pendingOperations.update { it - 1 } }
        }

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
            "2x_Text2HD_v.1-RealPLKSR.tflite",
            "1xDeH264_realplksr.tflite",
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