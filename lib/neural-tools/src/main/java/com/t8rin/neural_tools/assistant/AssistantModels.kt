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

package com.t8rin.neural_tools.assistant

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Process
import android.os.StatFs
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.core.graphics.scale
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.BackendType
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.ExperimentalFlags
import com.google.ai.edge.litertlm.LiteRtLmJniException
import com.google.ai.edge.litertlm.Modality
import com.google.ai.edge.litertlm.ModelInfo
import com.google.ai.edge.litertlm.RepetitionPenaltyConfig
import com.google.ai.edge.litertlm.ResponseFormat
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import com.t8rin.imagetoolbox.core.domain.HF_ASSISTANT_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.ModelFiles
import com.t8rin.neural_tools.NeuralTool
import com.t8rin.neural_tools.modelSha256
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

class AssistantModels : NeuralTool() {

    class InputTooLongException(val tokenCount: Int) : IllegalArgumentException(
        "Assistant input exceeds $MAX_PROMPT_TOKENS tokens: $tokenCount"
    )

    enum class Phase {
        Missing, Downloading, Verifying, Installed, Error
    }

    data class ModelState(
        val variant: AssistantModel,
        val installed: Boolean,
        val downloadSize: Long?,
        val installedSize: Long,
        val phase: Phase = if (installed) Phase.Installed else Phase.Missing,
        val error: String? = null,
        val progress: Float? = null
    )

    val states: StateFlow<List<ModelState>> = _states.asStateFlow()

    private val runtimeLock = Mutex()
    private val nativeLock = Any()

    @Volatile
    private var generationJob: Job? = null

    private var activeConversation: Conversation? = null
    private var activeModel: Engine? = null
    private var preparedConversation: PreparedConversation? = null

    private class PreparedConversation(
        val prefix: String,
        val config: ConversationConfig,
        val conversation: Conversation
    )

    @Volatile
    private var activeVariant: AssistantModel? = null

    private val directory: File
        get() = File(context.filesDir, "ai_models/assistant")

    suspend fun installations(
        verifyFiles: Boolean = true
    ): List<ModelState> = withContext(Dispatchers.IO) {
        AssistantModel.entries.forEach { variant ->
            val lock = packageLocks.getValue(variant)
            while (!lock.tryLock()) {
                if (!verifyFiles) return@forEach
                val state = states.value.single { it.variant == variant }
                if (state.phase != Phase.Verifying || state.progress != null) return@forEach
                states.first { items ->
                    items.single { it.variant == variant }.let {
                        it.phase != Phase.Verifying || it.progress != null
                    }
                }
            }
            var result = states.value.single { it.variant == variant }
            try {
                val modelPackage = AssistantModelFiles[variant]
                val installed = if (verifyFiles) {
                    updateState(variant) { it.copy(phase = Phase.Verifying) }
                    recover(variant, modelPackage)
                } else {
                    listOf(
                        directory.resolve(variant.id),
                        directory.resolve(".${variant.id}.previous")
                    )
                        .any { folder ->
                            val file = folder.resolve(modelPackage.name)
                            file.isFile && file.length() == modelPackage.size
                        }
                }
                result = ModelState(
                    variant,
                    installed,
                    modelPackage.size,
                    if (installed) modelPackage.size else 0L
                )
            } finally {
                updateState(variant) { result }
                lock.unlock()
            }
        }
        states.value
    }

    suspend fun download(
        variant: AssistantModel,
        onProgress: suspend (DownloadProgress) -> Unit
    ) = withContext(Dispatchers.IO) {
        val job = checkNotNull(currentCoroutineContext()[Job])
        val previous = downloadJobs.putIfAbsent(variant, job)
        if (previous != null) {
            previous.join()
            val state = states.value.single { it.variant == variant }
            check(state.installed) { "Assistant model download did not finish" }
            onProgress(DownloadProgress(1f, checkNotNull(state.downloadSize)))
            return@withContext
        }
        try {
            packageLocks.getValue(variant).withLock {
                downloadPackage(variant, onProgress)
            }
        } finally {
            downloadJobs.remove(variant, job)
        }
    }

    fun cancelDownload(variant: AssistantModel) {
        downloadJobs[variant]?.cancel(CancellationException("Assistant model download cancelled"))
    }

    private suspend fun downloadPackage(
        variant: AssistantModel,
        onProgress: suspend (DownloadProgress) -> Unit
    ) {
        val modelPackage = AssistantModelFiles[variant]
        val staging = directory.resolve(".${variant.id}.download")
        val target = directory.resolve(variant.id)
        try {
            updateState(variant) { it.copy(phase = Phase.Verifying, progress = 0f) }
            if (recover(variant, modelPackage)) {
                updateState(variant) {
                    ModelState(
                        variant,
                        true,
                        modelPackage.size,
                        modelPackage.size
                    )
                }
                onProgress(DownloadProgress(1f, modelPackage.size))
                return
            }
            check(staging.mkdirs() || staging.isDirectory)
            checkNotNull(staging.listFiles()).forEach { file ->
                currentCoroutineContext().ensureActive()
                if (file.name != modelPackage.name) check(file.deleteRecursively())
            }
            if (!isInstalled(staging, modelPackage)) {
                val file = staging.resolve(modelPackage.name)
                check(!file.exists() || file.delete())
                updateState(variant) {
                    ModelState(
                        variant,
                        false,
                        modelPackage.size,
                        0L,
                        Phase.Downloading,
                        progress = 0f
                    )
                }
                onProgress(DownloadProgress(0f, modelPackage.size))
                downloader.download(
                    url = "$HF_ORIGIN$HF_ASSISTANT_PATH".replace(
                        "*", "v1/${variant.id}/${modelPackage.name}?download=true"
                    ),
                    destinationPath = file.absolutePath,
                    onProgress = {
                        currentCoroutineContext().ensureActive()
                        val progress = it.currentPercent.coerceIn(0f, 1f)
                        updateState(variant) { state -> state.copy(progress = progress) }
                        onProgress(DownloadProgress(progress, modelPackage.size))
                    }
                )
                updateState(variant) { it.copy(phase = Phase.Verifying) }
                verify(staging, modelPackage)
            }
            onProgress(DownloadProgress(1f, modelPackage.size))
            currentCoroutineContext().ensureActive()
            runtimeLock.withLock {
                if (activeVariant == variant) closeModel()
                install(staging, target)
                cacheDirectory(variant).deleteRecursively()
            }
            updateState(variant) { ModelState(variant, true, modelPackage.size, modelPackage.size) }
        } catch (cancelled: CancellationException) {
            updateState(variant) {
                it.copy(
                    phase = if (it.installed) Phase.Installed else Phase.Missing,
                    error = null,
                    progress = null
                )
            }
            throw cancelled
        } catch (error: Exception) {
            updateState(variant) {
                it.copy(
                    phase = Phase.Error,
                    error = error.message,
                    progress = null
                )
            }
            throw error
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun delete(variant: AssistantModel) {
        if (activeVariant == variant) cancel()
        withContext(Dispatchers.IO) {
            packageLocks.getValue(variant).withLock {
                runtimeLock.withLock {
                    if (activeVariant == variant) closeModel()
                    listOf(".${variant.id}.previous", ".${variant.id}.download", variant.id)
                        .forEach { name ->
                            val target = directory.resolve(name)
                            check(!target.exists() || target.deleteRecursively())
                        }
                    cacheDirectory(variant).deleteRecursively()
                    verified.clear()
                    updateState(variant) {
                        it.copy(
                            installed = false,
                            installedSize = 0L,
                            phase = Phase.Missing,
                            error = null
                        )
                    }
                }
            }
        }
    }

    suspend fun prepare(
        variant: AssistantModel,
        maxOutputTokens: Int = MAX_OUTPUT_TOKENS,
        prefix: (() -> String)? = null
    ) = withContext(Dispatchers.Default) {
        check(isSupported()) { unsupportedReason.orEmpty() }
        packageLocks.getValue(variant).withLock {
            check(withContext(Dispatchers.IO) { recover(variant, AssistantModelFiles[variant]) }) {
                "Assistant model files are missing or invalid"
            }
            runtimeLock.withLock {
                if (prefix != null && variant == AssistantModel.Max && activeVariant != variant &&
                    (!useGpu() || gpuModality(variant, AssistantModelFiles[variant].size) == null)
                ) return@withContext

                loadModel(variant)
                val engine = checkNotNull(activeModel)
                if (prefix != null && engine.engineConfig.backend is Backend.GPU && generationJob == null) {
                    currentCoroutineContext().ensureActive()
                    val instruction = prefix()
                    val config = conversationConfig(variant, maxOutputTokens, true)
                    val prepared = preparedConversation
                    if (prepared?.prefix == instruction && prepared.config == config) return@withContext
                    preparedConversation = null
                    prepared?.conversation?.close()
                    val conversation = probeGpu(gpuKey(variant, Modality.TEXT)) {
                        engine.createConversation(
                            config.copy(
                                systemInstruction = Contents.of(instruction),
                                prefillPrefaceOnInit = true
                            )
                        )
                    }
                    preparedConversation = PreparedConversation(instruction, config, conversation)
                }
            }
        }
    }

    private val preferences by lazy {
        context.getSharedPreferences("litert", Context.MODE_PRIVATE)
    }

    private fun cacheDirectory(variant: AssistantModel) =
        File(context.codeCacheDir, "assistant/${variant.id}")

    private val EngineConfig.gpuModality: Modality?
        get() = when {
            backend is Backend.GPU -> Modality.TEXT
            visionBackend is Backend.GPU -> Modality.VISION
            else -> null
        }

    private fun gpuKey(variant: AssistantModel, modality: Modality): String {
        val key =
            "lm-$RUNTIME_VERSION-${Build.FINGERPRINT.hashCode()}-${AssistantModelFiles[variant].sha256}"
        return if (modality == Modality.VISION) "$key-vision" else key
    }

    private inline fun <T> probeGpu(key: String, action: () -> T): T {
        if (preferences.contains(key)) return action()

        // Only a native crash should leave this temporary block in place.
        preferences.edit(commit = true) { putBoolean(key, false) }
        return try {
            action()
        } finally {
            preferences.edit { remove(key) }
        }
    }

    private fun gpuModality(variant: AssistantModel, size: Long): Modality? {
        if (!variant.supportsVision && variant != AssistantModel.Max) return Modality.TEXT

        val memory = ActivityManager.MemoryInfo().apply {
            context.getSystemService<ActivityManager>()?.getMemoryInfo(this)
        }
        if (memory.lowMemory) return null

        val available = memory.availMem - maxOf(memory.threshold, 1024L * 1024 * 1024)
        return when {
            // Max uses about 5.8 GiB on GPU with a 4096-token KV cache.
            variant == AssistantModel.Max -> Modality.TEXT.takeIf { available >= size + size / 3 }
            // The INT8 vision bundles use FP32 activations for text on GPU.
            available >= size * Float.SIZE_BYTES -> Modality.TEXT
            variant != AssistantModel.VisionMax && available >= size -> Modality.VISION
            else -> null
        }
    }

    @OptIn(ExperimentalApi::class)
    private suspend fun loadModel(variant: AssistantModel, allowGpu: Boolean = useGpu()) {
        val model = AssistantModelFiles[variant]
        val folder = directory.resolve(variant.id)
        withContext(Dispatchers.IO) { verify(folder, model) }
        if (activeVariant != variant) closeModel()
        val active = activeModel?.engineConfig?.gpuModality
        val modality = if (allowGpu) {
            (active ?: gpuModality(variant, model.size))?.takeIf {
                preferences.getBoolean(gpuKey(variant, it), true)
            }
        } else null
        if (activeModel != null) {
            if (active == modality) return
            closeModel()
        }

        val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        val cpu = Backend.CPU(threadCount = threads)
        val path = folder.resolve(model.name).absolutePath
        val cache = cacheDirectory(variant).resolve(model.sha256)
        val cachePath = if ((cache.isDirectory || cache.mkdirs()) &&
            StatFs(cache.path).availableBytes + cache.walk().filter { it.isFile }
                .sumOf { it.length() } >= model.size
        ) cache.absolutePath else ":nocache"

        fun initialize(backend: Backend): Engine {
            val config = EngineConfig(
                modelPath = path,
                backend = if (modality == Modality.TEXT) backend else cpu,
                visionBackend = when {
                    !variant.supportsVision -> null
                    modality == Modality.VISION -> backend
                    else -> cpu
                },
                maxNumTokens = MAX_PROMPT_TOKENS + MAX_OUTPUT_TOKENS,
                maxNumImages = if (variant.supportsVision) MAX_IMAGES else null,
                cacheDir = cachePath
            )
            val engine = Engine(config)
            if (variant == AssistantModel.Max && backend is Backend.CPU) {
                val previous = ExperimentalFlags.enableYnnpack
                try {
                    ExperimentalFlags.enableYnnpack = true
                    engine.initialize()
                } finally {
                    ExperimentalFlags.enableYnnpack = previous
                }
            } else engine.initialize()

            if (config.visionBackend is Backend.GPU) {
                // LiteRT compiles the vision encoder when the first conversation is created.
                try {
                    engine.createConversation(
                        conversationConfig(variant, MAX_OUTPUT_TOKENS, false)
                    ).close()
                } catch (error: Exception) {
                    engine.close()
                    throw error
                }
            }
            return engine
        }

        val started = System.nanoTime()
        ExperimentalFlags.enableBenchmark = true
        val key = modality?.let { gpuKey(variant, it) }
        val gpu = modality != null && ModelInfo.from(path).use {
            BackendType.GPU in it.supportedBackends(modality)
        }
        if (key != null && !gpu) preferences.edit { putBoolean(key, false) }
        currentCoroutineContext().ensureActive()
        val engine = if (gpu && key != null) {
            try {
                probeGpu(key) { initialize(Backend.GPU()) }
            } catch (error: Exception) {
                preferences.edit { putBoolean(key, false) }
                error.makeLog(TAG)
                currentCoroutineContext().ensureActive()
                initialize(cpu)
            }
        } else initialize(cpu)
        activeModel = engine
        activeVariant = variant
        makeLog(
            tag = TAG,
            data = "model=${variant.id} backend=${engine.engineConfig.backend?.name} vision=${engine.engineConfig.visionBackend?.name} modelInitMs=${(System.nanoTime() - started) / 1_000_000} threads=$threads"
        )
    }

    suspend fun generate(
        variant: AssistantModel,
        prompt: String,
        images: List<Bitmap> = emptyList(),
        maxOutputTokens: Int = MAX_OUTPUT_TOKENS,
        repetitionPenalty: Double = 1.0,
        stopOnRepetition: Boolean = true,
        responseGrammar: String? = null,
        thinking: Boolean = false,
        sample: Boolean = false,
        onToken: suspend (String) -> Unit
    ) = withContext(Dispatchers.Default) {
        check(isSupported()) { unsupportedReason.orEmpty() }
        require(prompt.isNotBlank())
        require(maxOutputTokens in 1..MAX_OUTPUT_TOKENS)
        require(images.size <= MAX_IMAGES) { "Assistant accepts one image per request" }
        require(images.isEmpty() || variant.supportsVision) { "This assistant model does not support images" }
        require(images.none { it.isRecycled }) { "Assistant image has already been recycled" }
        val job = currentCoroutineContext()[Job]
        synchronized(nativeLock) {
            check(generationJob == null) { "Assistant generation is already running" }
            generationJob = job
        }
        try {
            packageLocks.getValue(variant).withLock {
                runtimeLock.withLock {
                    try {
                        val loadStarted = System.nanoTime()
                        val previous = activeModel
                        loadModel(variant)
                        val cold = previous !== activeModel
                        makeLog(
                            tag = TAG,
                            data = "model=${variant.id} cold=$cold loadMs=${(System.nanoTime() - loadStarted) / 1_000_000} promptChars=${prompt.length} images=${images.size}"
                        )
                        currentCoroutineContext().ensureActive()
                        val input = if (variant.supportsVision) {
                            Normalizer.normalize(prompt, Normalizer.Form.NFC)
                        } else prompt
                        val config = conversationConfig(
                            variant, maxOutputTokens, responseGrammar != null, sample, thinking
                        )
                        val format = responseGrammar?.let { ResponseFormat.json(it) }
                        val penalty = if (repetitionPenalty == 1.0) null else {
                            RepetitionPenaltyConfig(repetitionPenalty = repetitionPenalty.toFloat())
                        }
                        var emitted = false
                        suspend fun run(): String {
                            currentCoroutineContext().ensureActive()
                            val prepared = preparedConversation
                            preparedConversation = null
                            val reuse = prepared?.takeIf {
                                images.isEmpty() && config == it.config && input.startsWith(it.prefix)
                            }
                            if (reuse == null) prepared?.conversation?.close()
                            val conversation = reuse?.conversation
                                ?: checkNotNull(activeModel).createConversation(config)
                            return conversation.use {
                                val text =
                                    if (reuse == null) input else input.drop(reuse.prefix.length)
                                streamTokens(
                                    it, contents(text, images.singleOrNull()), format, penalty,
                                    thinking, stopOnRepetition, reuse != null
                                ) { delta ->
                                    emitted = true
                                    onToken(delta)
                                }
                            }
                        }

                        val modality = activeModel?.engineConfig?.gpuModality
                        val key = modality?.let { gpuKey(variant, it) }
                        try {
                            val output = if (key != null) probeGpu(key) { run() } else run()
                            if (key != null && output.isNotBlank() &&
                                (modality == Modality.TEXT || images.isNotEmpty())
                            ) {
                                preferences.edit { putBoolean(key, true) }
                            }
                            output
                        } catch (error: LiteRtLmJniException) {
                            currentCoroutineContext().ensureActive()
                            val size = inputLimit.find(error.message.orEmpty())
                                ?.groupValues?.get(1)?.toIntOrNull()
                            if (size != null) throw InputTooLongException(size)
                            if (key == null) throw error
                            preferences.edit { putBoolean(key, false) }
                            if (emitted) throw error
                            error.makeLog(TAG)
                            closeModel()
                            loadModel(variant, allowGpu = false)
                            run()
                        }
                    } catch (error: Throwable) {
                        if (error !is InputTooLongException) closeModel()
                        throw error
                    }
                }
            }
        } finally {
            synchronized(nativeLock) { generationJob = null }
        }
    }

    private fun conversationConfig(
        variant: AssistantModel,
        maxOutputTokens: Int,
        enableResponseFormat: Boolean,
        sample: Boolean = false,
        thinking: Boolean = false
    ) = ConversationConfig(
        samplerConfig = if (sample) {
            SamplerConfig(
                topK = 20,
                topP = if (thinking) 0.95 else 0.8,
                temperature = if (thinking) 0.6 else 0.7
            )
        } else SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        channels = emptyList(),
        maxOutputToken = maxOutputTokens,
        thinkingConfig = ThinkingConfig(enableThinking = thinking),
        enableResponseFormat = enableResponseFormat,
        chatTemplate = template(variant)
    )

    private fun template(variant: AssistantModel): String {
        val image = if (variant == AssistantModel.VisionMax) "<|image|>"
        else "<|vision_start|><image_soft_token><|vision_end|>"
        // AssistantPrompt has already formatted the history and the generation prefix.
        return "{% for message in messages %}{% if message.content is string %}{{ message.content }}" +
                "{% else %}{% for part in message.content %}{% if part.type == 'image' %}" +
                "{{ '$image' }}{% else %}{{ part.text }}{% endif %}{% endfor %}{% endif %}{% endfor %}"
    }

    private fun contents(prompt: String, image: Bitmap?): Contents {
        if (image == null) return Contents.of(prompt)
        val marker = "<|vision_start|><|image_pad|><|vision_end|>"
        require(marker in prompt)
        val longestSide = maxOf(image.width, image.height)
        val scaled = if (longestSide > MAX_IMAGE_SIZE) {
            val scale = MAX_IMAGE_SIZE.toFloat() / longestSide
            image.scale(
                (image.width * scale).toInt().coerceAtLeast(1),
                (image.height * scale).toInt().coerceAtLeast(1)
            )
        } else image
        try {
            val output = ByteArrayOutputStream()
            check(scaled.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                "Cannot prepare image for assistant"
            }
            return Contents.of(
                Content.Text(prompt.substringBefore(marker)),
                Content.ImageBytes(output.toByteArray()),
                Content.Text(prompt.substringAfter(marker))
            )
        } finally {
            if (scaled !== image) scaled.recycle()
        }
    }

    @OptIn(ExperimentalApi::class)
    private suspend fun streamTokens(
        conversation: Conversation,
        contents: Contents,
        format: ResponseFormat?,
        penalty: RepetitionPenaltyConfig?,
        thinking: Boolean,
        stopOnRepetition: Boolean,
        prepared: Boolean,
        onToken: suspend (String) -> Unit
    ): String {
        val started = System.nanoTime()
        val prefixTokens = if (prepared) conversation.getTokenCount() else 0
        val output = StringBuilder()
        var inThought = thinking
        var firstTokenMs: Long? = null
        var promptTokens: Int? = null
        var repeated: Int? = null
        synchronized(nativeLock) { activeConversation = conversation }
        try {
            conversation.sendMessageStream(
                contents = contents,
                repetitionPenaltyConfig = penalty,
                responseFormat = format
            ).buffer(Channel.UNLIMITED).takeWhile { message ->
                currentCoroutineContext().ensureActive()
                if (promptTokens == null) {
                    val count = prefixTokens + conversation.getBenchmarkInfo().lastPrefillTokenCount
                    if (count > MAX_PROMPT_TOKENS) throw InputTooLongException(count)
                    promptTokens = count
                }
                var delta = message.toString()
                if (inThought) {
                    output.append(delta)
                    val end = output.indexOf("</think>")
                    if (end < 0) return@takeWhile true
                    delta = output.substring(end + "</think>".length)
                    output.clear()
                    inThought = false
                }
                if (delta.isNotEmpty()) {
                    if (firstTokenMs == null) firstTokenMs =
                        (System.nanoTime() - started) / 1_000_000
                    output.append(delta)
                    if (stopOnRepetition) {
                        repeated = repeatedAssistantSuffix(output)
                        if (repeated != null) return@takeWhile false
                    }
                    onToken(delta)
                }
                true
            }.collect()
            check(!inThought) { "Assistant did not complete reasoning within the output limit" }
            repeated?.let {
                conversation.cancelProcess()
                return output.substring(0, it).trimEnd()
            }
            val stats = conversation.getBenchmarkInfo()
            makeLog(
                tag = TAG,
                data = "promptTokens=$promptTokens outputTokens=${stats.lastDecodeTokenCount} firstTokenMs=$firstTokenMs totalMs=${(System.nanoTime() - started) / 1_000_000}"
            )
            return output.toString()
        } catch (error: Throwable) {
            runCatching { conversation.cancelProcess() }
            throw error
        } finally {
            synchronized(nativeLock) { activeConversation = null }
        }
    }

    fun cancel() {
        generationJob?.cancel(CancellationException("Assistant generation cancelled"))
        synchronized(nativeLock) { runCatching { activeConversation?.cancelProcess() } }
    }

    suspend fun release() {
        cancel()
        withContext(NonCancellable + Dispatchers.Default) {
            runtimeLock.withLock { closeModel() }
        }
    }

    private fun closeModel() {
        val model = activeModel
        activeModel = null
        activeVariant = null
        try {
            preparedConversation?.conversation?.close()
        } finally {
            preparedConversation = null
            model?.close()
        }
    }

    private fun install(staging: File, target: File) {
        val previous = directory.resolve(".${target.name}.previous")
        check(!previous.exists() || previous.deleteRecursively())
        val hadPrevious = target.exists()
        if (hadPrevious) check(target.renameTo(previous))
        if (!staging.renameTo(target)) {
            if (hadPrevious) check(previous.renameTo(target))
            error("Cannot install assistant model")
        }
        previous.deleteRecursively()
        verified.clear()
    }

    private suspend fun isInstalled(directory: File, modelPackage: ModelFiles.Model): Boolean {
        return try {
            verify(directory, modelPackage)
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun recover(
        variant: AssistantModel,
        modelPackage: ModelFiles.Model
    ): Boolean {
        val target = directory.resolve(variant.id)
        val previous = directory.resolve(".${variant.id}.previous")
        if (isInstalled(target, modelPackage)) {
            previous.deleteRecursively()
            return true
        }
        if (!isInstalled(previous, modelPackage)) return false
        runtimeLock.withLock {
            if (activeVariant == variant) closeModel()
            check(!target.exists() || target.deleteRecursively())
            check(previous.renameTo(target)) { "Cannot recover assistant model" }
            verified.clear()
        }
        return true
    }

    private suspend fun verify(directory: File, modelPackage: ModelFiles.Model) {
        val key = directory.absoluteFile to modelPackage
        val file = directory.resolve(modelPackage.name)
        check(file.isFile && file.length() == modelPackage.size) {
            "Invalid assistant model file: ${modelPackage.name}"
        }
        val signature = file.length() to file.lastModified()
        if (verified[key] == signature) return
        val marker = directory.resolve(".verified")
        val stamp =
            "${modelPackage.name}:${modelPackage.sha256}:${signature.first}:${signature.second}"
        if (marker.isFile && marker.length() == stamp.toByteArray().size.toLong() &&
            runCatching { marker.readText() == stamp }.getOrDefault(false)
        ) {
            verified[key] = signature
            return
        }
        val checksum = file.modelSha256 { currentCoroutineContext().ensureActive() }
        check(checksum == modelPackage.sha256) {
            "Assistant model checksum mismatch: ${modelPackage.name}"
        }
        verified[key] = signature
        runCatching {
            val temporary = File.createTempFile(".verified-", ".tmp", directory)
            try {
                temporary.writeText(stamp)
                check(temporary.renameTo(marker))
            } finally {
                temporary.delete()
            }
        }
    }

    private fun updateState(variant: AssistantModel, update: (ModelState) -> ModelState) {
        _states.update { states -> states.map { if (it.variant == variant) update(it) else it } }
    }

    companion object {
        const val RUNTIME_VERSION = "0.21.0"
        const val MAX_PROMPT_TOKENS = 3072
        const val MAX_OUTPUT_TOKENS = 1024
        const val MAX_IMAGES = 1
        const val MAX_IMAGE_SIZE = 1024

        private const val TAG = "AssistantInference"
        private val inputLimit = Regex("""maximum number of tokens allowed: (\d+) >=""")
        private val packageLocks = AssistantModel.entries.associateWith { Mutex() }
        private val downloadJobs = ConcurrentHashMap<AssistantModel, Job>()
        private val verified =
            ConcurrentHashMap<Pair<File, ModelFiles.Model>, Pair<Long, Long>>()
        private val _states = MutableStateFlow(
            AssistantModel.entries.map { ModelState(it, false, AssistantModelFiles[it].size, 0L) }
        )

        fun isSupported(): Boolean = Process.is64Bit() &&
                Build.SUPPORTED_64_BIT_ABIS.any { it == "arm64-v8a" || it == "x86_64" }

        val unsupportedReason: String?
            get() = if (isSupported()) null else "Local generation requires arm64-v8a or x86_64"
    }
}
