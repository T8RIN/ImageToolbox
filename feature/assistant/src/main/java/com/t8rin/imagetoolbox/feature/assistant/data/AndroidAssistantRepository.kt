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

package com.t8rin.imagetoolbox.feature.assistant.data

import android.graphics.Bitmap
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.StorageItem
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.utils.fileSize
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.imagetoolbox.core.utils.mimeType
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantAnswer
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantCommand
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantConversationStore
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantFileSizePlan
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGalleryCatalog
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGalleryQuery
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGallerySearch
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantHelpSelection
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantImageReply
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantInterpretation
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantKnowledge
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantMessage
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantReference
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantRepository
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantRequest
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantScreenContext
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantCommandPrompt
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantGeneralPrompt
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantHelpReplyPrompt
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantImagePrompt
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantInterpretationPrefix
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantInterpretationPrompt
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantPrompt
import com.t8rin.imagetoolbox.feature.assistant.domain.assistantReplyPrompt
import com.t8rin.imagetoolbox.feature.assistant.domain.documentsSubject
import com.t8rin.imagetoolbox.feature.assistant.domain.preloadInterpretation
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.WeightResizeScreen
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.assistant.AssistantModels
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

internal class AndroidAssistantRepository @Inject constructor(
    private val knowledge: AssistantKnowledge,
    private val store: AssistantConversationStore,
    private val gallerySearch: AssistantGallerySearch,
    private val settings: SettingsManager,
    private val resources: ResourceManager,
    private val imageGetter: ImageGetter<Bitmap>,
    private val keepAliveService: KeepAliveService,
    private val appScope: AppScope,
    dispatchers: DispatchersHolder
) : AssistantRepository, DispatchersHolder by dispatchers {
    private val models = AssistantModels()

    private data class PreparedFiles(val context: AssistantScreenContext, val sizes: List<Long>)
    private var generation: Job? = null
    private var releaseJob: Job? = null
    private var releaseRequested = false

    override val messages = store.messages
    override val installations = models.states
    private val _isLoading = MutableStateFlow(true)
    override val isLoading = _isLoading.asStateFlow()
    private val _isCheckingModels = MutableStateFlow(true)
    override val isCheckingModels = _isCheckingModels.asStateFlow()
    private val _isGenerating = MutableStateFlow(false)
    override val isGenerating = _isGenerating.asStateFlow()
    private val _progress = MutableStateFlow<AssistantRepository.Progress?>(null)
    override val progress = _progress.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    override val error = _error.asStateFlow()

    private val enabled: Boolean
        get() = settings.settingsState.value.isAiAssistantEnabled

    private val selectedModel: AssistantModel
        get() = settings.settingsState.value.aiAssistantModel

    private val maxSelectedImages: Int
        get() = if (selectedModel.supportsVision) AssistantModels.MAX_IMAGES
        else AssistantRepository.MAX_SELECTED_IMAGES

    private val isBusy: Boolean
        get() = isLoading.value || isGenerating.value

    init {
        appScope.launch(uiDispatcher) {
            try {
                store.load()
                gallerySearch.restore(store.messages.value.mapNotNull { it.answer.gallery })
                refreshModels()
            } finally {
                _isLoading.value = false
            }
        }
        appScope.launch(uiDispatcher) {
            models.states.collect {
                if (it.any { state -> state.installed } &&
                    !settings.settingsState.value.isAiAssistantSetupComplete
                ) {
                    settings.setAiAssistantSetupComplete()
                }
            }
        }
        appScope.launch(uiDispatcher) {
            var model = selectedModel
            settings.settingsState.map { it.isAiAssistantEnabled to it.aiAssistantModel }
                .distinctUntilChanged().collect { [isEnabled, variant] ->
                    if (!isEnabled || model != variant) {
                        stop()
                        releaseWhenIdle()
                    }
                    model = variant
                    if (!isEnabled) AssistantModel.entries.forEach(models::cancelDownload)
                }
        }
    }

    override fun send(request: AssistantRequest): Boolean = send(request, null)

    private fun send(
        request: AssistantRequest,
        replaceMessageId: Long?,
        galleryAction: (suspend () -> AssistantAnswer)? = null
    ): Boolean {
        if (!appScope.isActive || isBusy) return false
        if (request.query.isBlank() && request.context.selectedUris.isEmpty()) return false
        if (request.query.length > AssistantRepository.MAX_QUERY_LENGTH) return false
        if (!enabled) {
            _error.value = resources.getString(R.string.assistant_enabled_required)
            return false
        }
        val variant = selectedModel
        val context = request.context.copy(
            selectedUris = request.context.selectedUris.distinct().take(maxSelectedImages)
        )
        if (galleryAction == null && !AssistantModels.isSupported()) {
            _error.value = resources.getString(R.string.assistant_model_unavailable)
            return false
        }

        if (!_isGenerating.compareAndSet(false, true)) return false

        _error.value = null
        _progress.value = AssistantRepository.Progress.PreparingModel
        releaseRequested = false
        val job = appScope.launch(uiDispatcher, start = CoroutineStart.LAZY) {
            try {
                generateReply(
                    request = request.copy(context = context),
                    variant = variant,
                    replaceMessageId = replaceMessageId,
                    galleryAction = galleryAction
                )
            } finally {
                keepAliveService.stop()
            }
        }
        generation = job
        job.invokeOnCompletion { cause ->
            generation = null
            _progress.value = null
            _isGenerating.value = false
            if (cause == null && galleryAction == null && variant.preloadInterpretation) {
                prepareNextReply(variant)
            }
        }
        job.start()
        return true
    }

    private fun prepareNextReply(model: AssistantModel) {
        appScope.launch(uiDispatcher) {
            if (releaseRequested || isBusy || !settings.settingsState.value.useGpu ||
                messages.value.lastOrNull()?.error != null
            ) return@launch

            try {
                prepareModel(model)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                failure.makeLog()
            }
        }
    }

    private suspend fun generateReply(
        request: AssistantRequest,
        variant: AssistantModel,
        replaceMessageId: Long?,
        galleryAction: (suspend () -> AssistantAnswer)?
    ) {
        val id = store.nextMessageId()
        var releaseModel = false
        try {
            store.update {
                it.filterNot { message -> message.id == replaceMessageId } + AssistantMessage(
                    id,
                    request.query,
                    AssistantAnswer(""),
                    request.context,
                    variant.id
                )
            }
            keepAliveService.updateOrStart(
                title = resources.getString(R.string.ai_assistant),
                description = resources.getString(R.string.assistant_thinking)
            )
            val answer = coroutineScope {
                generation = coroutineContext.job
                persistConversation()
                releaseJob?.join()
                if (galleryAction != null) {
                    _progress.value = AssistantRepository.Progress.FindingPhotos
                    galleryAction()
                } else {
                    withAssistantReplyTimeout(
                        firstTextTimeoutMillis = when (variant) {
                            AssistantModel.Max, AssistantModel.VisionMax -> MAX_FIRST_TEXT_TIMEOUT_MS
                            else -> FIRST_TEXT_TIMEOUT_MS
                        }
                    ) { onText ->
                        AnswerGeneration(variant, id, request, onText).run()
                    }
                }
            }
            updateMessage(id) { it.copy(answer = answer, error = null) }
        } catch (_: TimeoutCancellationException) {
            releaseModel = true
            makeLog(tag = "AssistantRequest", data = "model=${variant.id} stopped=timeout")
            updateMessage(id) {
                it.copy(error = resources.getString(R.string.assistant_generation_timeout))
            }
        } catch (cancelled: CancellationException) {
            releaseModel = true
            throw cancelled
        } catch (failure: Exception) {
            failure.makeLog()
            val error = when (failure) {
                is AssistantModels.InputTooLongException -> R.string.assistant_input_too_long
                is ImageLoadException -> R.string.assistant_image_load_error
                else -> {
                    releaseModel = true
                    R.string.assistant_generation_error
                }
            }
            updateMessage(id) { it.copy(error = resources.getString(error)) }
        } finally {
            finishGeneration(releaseModel)
        }
    }

    private suspend fun finishGeneration(releaseModel: Boolean) {
        try {
            persistConversation()
        } finally {
            if (releaseRequested || releaseModel) models.release()
        }
    }

    private fun recentHistory(skipCurrent: Boolean = false) = messages.value.asReversed()
        .asSequence()
        .drop(if (skipCurrent) 1 else 0)
        .filter {
            it.error == null && !it.answer.isScopeNotice &&
                    !AssistantCommand.isInternalReply(it.answer.text)
        }
        .take(2)
        .toList()
        .asReversed()

    private inner class AnswerGeneration(
        private val variant: AssistantModel,
        private val id: Long,
        private val originalRequest: AssistantRequest,
        private val onText: () -> Unit
    ) {
        private val started = System.nanoTime()
        private val referenceDate = LocalDate.now()
        private val smallModel =
            variant == AssistantModel.Lite || variant == AssistantModel.VisionLite
        private val answerTokens = AssistantModels.MAX_OUTPUT_TOKENS
        private val output = StringBuilder()
        private var retrieved = AssistantAnswer("")
        private var lastUpdate = 0L
        private var passes = 0
        private var firstTextMs: Long? = null

        suspend fun run(): AssistantAnswer {
            stage("prepare") { models.prepare(variant) }
            _progress.value =
                if (originalRequest.context.selectedUris.isNotEmpty() && variant.supportsVision) {
                    AssistantRepository.Progress.ReadingImage
                } else AssistantRepository.Progress.Interpreting
            val images = stage("images") { loadImages(variant, originalRequest.context) }
            val files = stage("fileInfo") { withFileInfo(originalRequest.context) }
            val request = originalRequest.copy(
                query = originalRequest.query.ifBlank {
                    resources.getString(
                        if (images.isNotEmpty()) R.string.assistant_vision_photo_prompt
                        else R.string.assistant_photo_prompt
                    )
                },
                context = files.context
            )
            updateMessage(id) { it.copy(context = request.context) }
            val history = recentHistory(skipCurrent = true)
            val inputLanguage =
                stage("language") { knowledge.detectLanguage(request.copy(language = null)) }
            val language = request.language?.takeIf(String::isNotBlank) ?: inputLanguage
            ?: history.asReversed().firstNotNullOfOrNull {
                knowledge.detectLanguage(AssistantRequest(it.question))
                    ?: knowledge.detectLanguage(AssistantRequest(it.answer.text))
            }
            val localized = request.copy(language = language)
            val fileSize =
                files.sizes.singleOrNull()?.takeIf { request.context.selectedUris.size == 1 }

            return try {
                val answer = if (images.isNotEmpty() || originalRequest.query.isBlank()) {
                    imageAnswer(localized, history, images, fileSize)
                } else {
                    textAnswer(localized, history, fileSize)
                }
                if (firstTextMs == null && answer.text.isNotBlank()) {
                    firstTextMs = elapsedMs()
                }
                answer
            } finally {
                makeLog(
                    tag = "AssistantRequest",
                    data = "model=${variant.id} passes=$passes firstTextMs=$firstTextMs totalMs=${elapsedMs()}"
                )
            }
        }

        private fun elapsedMs() = (System.nanoTime() - started) / 1_000_000

        private suspend fun <T> stage(name: String, action: suspend () -> T): T {
            val start = System.nanoTime()
            return try {
                action()
            } finally {
                makeLog(
                    tag = "AssistantRequest",
                    data = "model=${variant.id} stage=$name ms=${(System.nanoTime() - start) / 1_000_000}"
                )
            }
        }

        private suspend fun generateText(
            prompt: String,
            grammar: String? = null,
            tokens: Int = answerTokens,
            images: List<Bitmap> = emptyList(),
            sample: Boolean = false,
            preview: ((String) -> String)? = AssistantCommand::visibleText
        ): String {
            passes++
            output.clear()
            var lastText = ""
            val references = if (preview == null) emptyList() else {
                retrieved.references.distinctBy { it.tipId }
            }
            return stage("generation$passes") {
                models.generate(
                    variant = variant,
                    prompt = prompt,
                    images = images,
                    maxOutputTokens = tokens,
                    repetitionPenalty = if (sample) 1.05 else 1.0,
                    stopOnRepetition = grammar == null,
                    responseGrammar = grammar,
                    sample = sample
                ) { token ->
                    if (preview == null) return@generate
                    output.append(token)
                    val text = preview(output.toString())
                    if (text.isBlank()) return@generate
                    if (text != lastText) {
                        lastText = text
                        onText()
                    }
                    if (firstTextMs == null) {
                        firstTextMs = elapsedMs()
                        _progress.value = AssistantRepository.Progress.Answering
                    }
                    val now = System.nanoTime()
                    if (now - lastUpdate >= STREAM_UPDATE_INTERVAL_NS) {
                        lastUpdate = now
                        withContext(uiDispatcher) {
                            updateMessage(id) {
                                it.copy(
                                    answer = retrieved.copy(
                                        text = text,
                                        references = references
                                    )
                                )
                            }
                        }
                    }
                }
            }.trim()
        }

        private fun needsTranslation(
            target: Locale,
            answer: AssistantAnswer,
            english: AssistantAnswer
        ) = target.language.isNotBlank() && target.language != Locale.ENGLISH.language &&
                answer.text == english.text

        private suspend fun localizeFact(
            answer: AssistantAnswer,
            english: AssistantAnswer,
            targetLanguage: String?
        ): AssistantAnswer {
            val target = Locale.forLanguageTag(targetLanguage.orEmpty())
            if (!needsTranslation(target, answer, english)) return answer
            retrieved = answer
            _progress.value = AssistantRepository.Progress.Answering
            val text = AssistantCommand.visibleText(
                generateText(
                    assistantPrompt(
                        grounding = "Translate the supplied factual text into ${
                            target.getDisplayLanguage(
                                Locale.ENGLISH
                            )
                        }. Preserve its meaning and limits. Do not add claims, tools or instructions. Return only the translation.",
                        history = emptyList(),
                        question = english.text,
                        hasImage = false,
                        model = variant
                    ),
                    tokens = 192
                )
            ).trim()
            check(text.isNotEmpty()) { "Assistant returned no translation" }
            return answer.copy(text = text)
        }

        private suspend fun clarification(request: AssistantRequest) = localizeFact(
            knowledge.clarification(request),
            knowledge.clarification(request.copy(language = "en")),
            request.language
        )

        private suspend fun fileSizeAnswer(
            request: AssistantRequest,
            actualBytes: Long?
        ): AssistantAnswer? {
            if (actualBytes == null && !smallModel) return null
            val sizeTool =
                retrieved.tools.firstOrNull { knowledge.resolveTool(it) is WeightResizeScreen }
                    ?: return null
            val amounts = AssistantFileSizePlan.amounts(request).takeIf { it.isNotEmpty() }
                ?: return null
            _progress.value = AssistantRepository.Progress.Interpreting
            val plan = try {
                val response = generateText(
                    AssistantFileSizePlan.prompt(request, variant),
                    grammar = AssistantFileSizePlan.grammar(amounts),
                    tokens = 64,
                    preview = null
                )
                AssistantFileSizePlan.parse(response, amounts)
            } catch (failure: IllegalArgumentException) {
                failure.makeLog()
                null
            } ?: return null
            val limitBytes = plan.bytes
            if (actualBytes != null && actualBytes <= limitBytes) {
                return localizeFact(
                    knowledge.fileSizeFits(request, actualBytes, limitBytes, plan.label),
                    knowledge.fileSizeFits(
                        request.copy(language = "en"),
                        actualBytes,
                        limitBytes,
                        plan.label
                    ),
                    request.language
                )
            }
            val reference = retrieved.references.firstOrNull { it.tipId == sizeTool.helpTipId }
                ?: return null
            val source = localizeFact(
                knowledge.documentation(request, reference.copy(pageIndex = 0), workflow = true),
                knowledge.documentation(
                    request.copy(language = "en"),
                    reference.copy(pageIndex = 0),
                    workflow = true
                ),
                request.language
            )
            val maximum = limitBytes.toBigDecimal().divide(1024.toBigDecimal()).stripTrailingZeros()
                .toPlainString()
            val label = resources.getStringLocalized(R.string.max_bytes, request.language.orEmpty())
            return source.copy(text = "$label: $maximum\n\n${source.text}")
        }

        private suspend fun imageAnswer(
            request: AssistantRequest,
            history: List<AssistantMessage>,
            images: List<Bitmap>,
            fileSize: Long?
        ): AssistantAnswer {
            _progress.value = AssistantRepository.Progress.FindingHelp
            retrieved = stage("help") {
                knowledge.retrieve(
                    request.copy(query = originalRequest.query),
                    queries = listOf(originalRequest.query).filter(String::isNotBlank),
                    minimumCoverage = 0.75
                )
            }
            fileSizeAnswer(request, fileSize)?.let { return it }

            val hasImage = images.isNotEmpty()
            val description = hasImage && !hasHelp()
            val liteImage = description && variant == AssistantModel.VisionLite
            val prompt = if (liteImage) {
                AssistantImageReply.prompt(request, knowledge.context(request), variant)
            } else {
                val grounding = knowledge.grounding(
                    request,
                    retrieved,
                    variant,
                    hasImage = hasImage,
                    includeToolGuide = true
                )
                if (description) assistantImagePrompt(request, grounding, history, variant)
                else assistantReplyPrompt(
                    request,
                    grounding,
                    history,
                    hasImage = hasImage,
                    model = variant
                )
            }
            _progress.value = if (hasImage) AssistantRepository.Progress.ReadingImage
            else AssistantRepository.Progress.Answering

            val completed = generateText(
                prompt = prompt,
                images = images,
                tokens = if (liteImage) 192 else answerTokens
            )
            val text = if (liteImage) AssistantImageReply.parse(completed)
            else AssistantCommand.visibleText(completed).trim()
            return reply(text)
        }

        private fun hasHelp() = retrieved.references.isNotEmpty() ||
                retrieved.tools.isNotEmpty() || retrieved.settings.isNotEmpty()

        private fun reply(text: String, helpQuery: String? = retrieved.helpQuery): AssistantAnswer {
            check(text.isNotEmpty()) { "Assistant returned no user-facing answer" }
            return retrieved.copy(text = text, helpQuery = helpQuery)
        }

        private suspend fun documentationTopic(
            request: AssistantRequest,
            history: List<AssistantMessage>
        ): String? {
            val previous =
                history.lastOrNull { it.answer.references.isNotEmpty() }?.answer ?: return null
            return stage("historyTopic") {
                val source = knowledge.retrieve(
                    request.copy(language = "en"),
                    sources = previous.references.map { it.tipId }
                )
                buildList {
                    previous.helpQuery?.let { add("Resolved operation: $it") }
                    source.references.mapTo(this) { it.title }
                    source.tools.mapTo(this) { it.title }
                    source.settings.mapTo(this) { it.title }
                }.distinct().joinToString("; ")
            }
        }

        private suspend fun textAnswer(
            request: AssistantRequest,
            history: List<AssistantMessage>,
            fileSize: Long?
        ): AssistantAnswer {
            val current = gallerySearch.currentQuery()
            val topic = documentationTopic(request, history)
            val interpreted = generateText(
                assistantInterpretationPrompt(
                    request,
                    current,
                    variant,
                    documentationTopic = topic,
                    originalQuestion = request.query,
                    context = knowledge.context(request),
                    history = history
                ),
                grammar = AssistantInterpretation.grammar(variant),
                tokens = INTERPRETATION_TOKENS,
                preview = null
            )
            val interpretation = try {
                AssistantInterpretation.parse(interpreted)
            } catch (failure: IllegalArgumentException) {
                failure.makeLog()
                return clarification(request)
            }
            makeLog(
                tag = "AssistantRequest",
                data = "model=${variant.id} intent=${interpretation::class.simpleName} definition=${(interpretation as? AssistantInterpretation.Help)?.subject != null}"
            )
            return when (interpretation) {
                AssistantInterpretation.NextPage -> {
                    _progress.value = AssistantRepository.Progress.FindingPhotos
                    stage("morePhotos") { moreGalleryPhotos(request.language) }
                }

                AssistantInterpretation.Clarify -> clarification(request)
                is AssistantInterpretation.Formats -> knowledge.formats(
                    request,
                    interpretation.alpha
                )

                AssistantInterpretation.Capabilities -> localizeFact(
                    knowledge.capabilities(request, variant),
                    knowledge.capabilities(request.copy(language = "en"), variant),
                    request.language
                )

                AssistantInterpretation.Answer -> generalAnswer(request, history)
                is AssistantInterpretation.Help -> helpAnswer(
                    request,
                    history,
                    interpretation,
                    fileSize
                )

                AssistantInterpretation.Search -> photoAnswer(request, current, interpreted)
            }
        }

        private suspend fun generalAnswer(
            request: AssistantRequest,
            history: List<AssistantMessage>
        ): AssistantAnswer {
            val completed = generateText(
                prompt = assistantGeneralPrompt(
                    request = request,
                    history = history,
                    model = variant,
                    context = if (request.context.selectedUris.isEmpty()) "" else knowledge.context(
                        request
                    )
                ),
                sample = !smallModel,
                tokens = if (variant == AssistantModel.Lite) 192 else answerTokens
            )
            return reply(AssistantCommand.visibleText(completed).trim())
        }

        private suspend fun selectReference(
            request: AssistantRequest,
            query: String
        ): AssistantReference? {
            val references = retrieved.references
            if (!smallModel || references.size <= 1) return references.firstOrNull()

            return stage("helpSelection") {
                val selected = generateText(
                    prompt = AssistantHelpSelection.prompt(request, query, references, variant),
                    grammar = AssistantHelpSelection.grammar(references.size),
                    tokens = 8,
                    preview = null
                )
                AssistantHelpSelection.parse(selected, references)
            }
        }

        private suspend fun helpAnswer(
            request: AssistantRequest,
            history: List<AssistantMessage>,
            help: AssistantInterpretation.Help,
            fileSize: Long?
        ): AssistantAnswer {
            _progress.value = AssistantRepository.Progress.FindingHelp
            val subject = help.subject
            retrieved = stage("help") {
                if (subject != null) knowledge.retrieve(
                    request.copy(query = subject),
                    queries = listOf(help.query),
                    definition = true
                ) else knowledge.retrieve(
                    request,
                    queries = listOf(help.query),
                    candidateLimit = 3.takeIf { smallModel }
                )
            }
            if (!hasHelp()) return clarification(request)
            if (subject != null && !retrieved.documentsSubject(request, subject)) {
                return clarification(request)
            }

            if (subject == null) {
                val reference = selectReference(request, help.query)
                if (smallModel && reference != null) retrieved = stage("helpSource") {
                    knowledge.documentation(request, reference, workflow = true)
                }
                fileSizeAnswer(request, fileSize)?.let { return it.copy(helpQuery = help.query) }
                if (reference != null) {
                    if (smallModel) {
                        val english = knowledge.documentation(
                            request.copy(language = "en"),
                            reference,
                            workflow = true
                        )
                        return localizeFact(
                            retrieved,
                            english,
                            request.language
                        ).copy(helpQuery = help.query)
                    }
                    retrieved = stage("helpSource") {
                        knowledge.documentation(request, reference, workflow = true)
                    }.copy(text = "")
                }
            }
            _progress.value = AssistantRepository.Progress.Answering
            val completed = generateText(
                prompt = assistantHelpReplyPrompt(
                    request, retrieved, knowledge.context(request), history, variant,
                    definition = subject != null
                ),
                tokens = if (variant == AssistantModel.Lite) 192 else answerTokens
            )
            return reply(AssistantCommand.visibleText(completed).trim(), help.query)
        }

        private suspend fun photoAnswer(
            request: AssistantRequest,
            current: AssistantGalleryQuery?,
            interpreted: String
        ): AssistantAnswer {
            _progress.value = AssistantRepository.Progress.FindingPhotos
            val catalog = stage("catalog") {
                try {
                    gallerySearch.catalog(request.query).also { catalog ->
                        makeLog(
                            tag = "AssistantRequest",
                            data = "searchActive=${current != null} catalogPeople=${catalog.people.size} catalogAlbums=${catalog.albums.size} catalogFiles=${catalog.files.size}"
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    failure.makeLog()
                    AssistantGalleryCatalog()
                }
            }
            val completed = generateText(
                assistantCommandPrompt(
                    request,
                    current,
                    catalog,
                    variant,
                    originalQuestion = request.query,
                    exampleQuery = AssistantInterpretation.goal(interpreted) ?: request.query
                ),
                grammar = AssistantCommand.grammar(
                    current,
                    catalog,
                    request.query,
                    request.language,
                    model = variant
                ),
                tokens = 256,
                preview = null
            )
            val command = try {
                AssistantCommand.parse(completed, current, request.query, referenceDate)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                failure.makeLog()
                return AssistantAnswer(resources.getString(R.string.assistant_gallery_parse_error))
            }
            return when (command) {
                AssistantCommand.Action.MorePhotos -> stage("morePhotos") {
                    moreGalleryPhotos(request.language)
                }

                is AssistantCommand.Action.SearchPhotos -> stage("photos") {
                    gallerySearch.search(command.query, command.mode, id, request.language)
                }

                is AssistantCommand.Action.Answer -> AssistantAnswer(command.text)
            }
        }
    }

    private suspend fun moreGalleryPhotos(language: String? = null): AssistantAnswer =
        messages.value.dropLast(1)
        .lastOrNull { it.answer.gallery != null }?.answer?.gallery
            ?.let { gallerySearch.more(it.sessionId, language) }
            ?: AssistantAnswer(
                if (language.isNullOrBlank()) resources.getString(R.string.assistant_gallery_no_search)
                else resources.getStringLocalized(R.string.assistant_gallery_no_search, language)
            )

    private suspend fun withFileInfo(context: AssistantScreenContext): PreparedFiles =
        withContext(ioDispatcher) {
            val sizes = mutableListOf<Long>()
            val info = context.selectedUris.take(3).mapIndexedNotNull { index, selected ->
                val uri = selected.toUri()
                val mime = runCatching { uri.mimeType() }.getOrNull()
                val size = runCatching { uri.fileSize() }.getOrNull()?.takeIf { it > 0 }
                size?.let(sizes::add)
                val dimensions = if (mime?.startsWith("image/") == true) uri.imageSize() else null
                val details = listOfNotNull(
                    mime,
                    dimensions?.let { "${it.width}x${it.height}px" },
                    size?.let {
                        "file size: ${
                            String.format(
                                Locale.ROOT,
                                "%.1f",
                                it / 1024.0
                            )
                        } KiB ($it bytes)"
                    }
                )
                details.takeIf { it.isNotEmpty() }?.joinToString(prefix = "${index + 1}: ")
            }.joinToString("; ")
            PreparedFiles(
                context.copy(
                parameters = (context.parameters - "selectedImageInfo") +
                        if (info.isNotEmpty()) mapOf("selectedImageInfo" to info) else emptyMap()
                ), sizes
            )
        }

    private suspend fun loadImages(
        variant: AssistantModel,
        context: AssistantScreenContext
    ): List<Bitmap> {
        if (!variant.supportsVision) return emptyList()
        val uris = withContext(ioDispatcher) {
            context.selectedUris.filter { uri ->
                val mime = runCatching { uri.toUri().mimeType() }.getOrNull()
                mime == null || mime.startsWith("image/")
            }
        }
        return uris.map { uri ->
            try {
                imageGetter.getImage(data = uri, size = AssistantModels.MAX_IMAGE_SIZE)
                    ?: throw ImageLoadException()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                throw ImageLoadException(error)
            }
        }
    }

    private class ImageLoadException(cause: Exception? = null) : IllegalArgumentException(cause)

    override fun regenerate() {
        if (!appScope.isActive || !enabled || isBusy) return
        val last = messages.value.lastOrNull() ?: return
        val result = last.answer.gallery
        if (result != null && canContinueGallery(last)) {
            send(AssistantRequest(last.question, last.context), last.id) {
                gallerySearch.retry(result.sessionId)
            }
        } else {
            send(AssistantRequest(last.question, last.context), last.id)
        }
    }

    override fun newConversation() {
        if (!appScope.isActive || isBusy) return
        gallerySearch.clear()
        store.update { emptyList() }
        _error.value = null
        appScope.launch(uiDispatcher) { persistConversation() }
    }

    override fun stop() {
        models.cancel()
        generation?.cancel()
    }

    override fun releaseWhenIdle() {
        releaseRequested = true
        if (isGenerating.value) return
        val previous = releaseJob
        releaseJob = appScope.launch(uiDispatcher) {
            previous?.join()
            models.release()
        }
    }

    override fun canContinueGallery(message: AssistantMessage): Boolean =
        message.answer.gallery?.let { gallerySearch.isCurrent(it.sessionId) } == true &&
                messages.value.lastOrNull { it.answer.gallery != null }?.id == message.id

    override fun chooseGalleryPerson(message: AssistantMessage, personId: Long) {
        val result = message.answer.gallery ?: return
        if (!canContinueGallery(message)) return
        send(AssistantRequest(message.question, message.context), message.id) {
            gallerySearch.choosePerson(result.sessionId, personId)
        }
    }

    override suspend fun prepareModel(model: AssistantModel) {
        releaseJob?.join()
        if (!enabled || selectedModel != model) return
        releaseRequested = false
        try {
            if (model.preloadInterpretation) {
                val current = gallerySearch.currentQuery()
                val history = recentHistory()
                models.prepare(model, INTERPRETATION_TOKENS) {
                    assistantInterpretationPrefix(
                        model = model,
                        current = current,
                        hasDocumentation = history.any { it.answer.references.isNotEmpty() }
                    )
                }
            } else models.prepare(model)
        } finally {
            if (!isGenerating.value && (releaseRequested || !enabled || selectedModel != model)) {
                models.release()
            }
        }
    }

    override suspend fun downloadModel(model: AssistantModel) {
        models.download(model) {}
    }

    override fun cancelDownload(model: AssistantModel) {
        models.cancelDownload(model)
    }

    override suspend fun getStorageItems() = models.installations(verifyFiles = false)
        .filter { it.installed }
        .map { model ->
            StorageItem(
                group = StorageItem.Group.Models,
                title = model.variant.displayName,
                subtitle = resources.getString(R.string.ai_assistant),
                size = model.installedSize
            ) {
                if (!isBusy && !isDownloading(model.variant)) models.delete(model.variant)
            }
        }

    override fun deleteModel(model: AssistantModel) {
        if (isGenerating.value || isDownloading(model)) return
        appScope.launch(uiDispatcher) {
            try {
                models.delete(model)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                failure.makeLog()
                _error.value = resources.getString(R.string.something_went_wrong)
            }
            refreshModels()
        }
    }

    private fun isDownloading(model: AssistantModel): Boolean = installations.value.any {
        it.variant == model && it.phase in setOf(
            AssistantModels.Phase.Downloading,
            AssistantModels.Phase.Verifying
        )
    }

    private suspend fun refreshModels() {
        _isCheckingModels.value = true
        try {
            models.installations(verifyFiles = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            failure.makeLog()
            _error.value = failure.message
        } finally {
            _isCheckingModels.value = false
        }
    }

    private suspend fun persistConversation() {
        try {
            store.save()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            failure.makeLog()
            _error.value = resources.getString(R.string.assistant_history_save_error)
        }
    }

    private fun updateMessage(id: Long, update: (AssistantMessage) -> AssistantMessage) {
        store.update { messages -> messages.map { if (it.id == id) update(it) else it } }
    }

    private companion object {
        const val INTERPRETATION_TOKENS = 512
        const val FIRST_TEXT_TIMEOUT_MS = 240_000L
        const val MAX_FIRST_TEXT_TIMEOUT_MS = 360_000L
        const val STREAM_UPDATE_INTERVAL_NS = 40_000_000L

    }
}
