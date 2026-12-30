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

package com.t8rin.imagetoolbox.feature.assistant

import android.app.Notification
import android.app.NotificationManager
import android.content.ContextWrapper
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.getSystemService
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.t8rin.imagetoolbox.core.data.testDispatchersHolder
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.di.SettingsStateEntryPoint
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.presentation.model.Setting
import com.t8rin.imagetoolbox.core.settings.presentation.model.key
import com.t8rin.imagetoolbox.feature.apng_tools.presentation.ApngToolsScreen
import com.t8rin.imagetoolbox.feature.assistant.data.AndroidAssistantRepository
import com.t8rin.imagetoolbox.feature.assistant.di.AssistantEntryPoint
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantAnswer
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantConversationStore
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGalleryQuery
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGalleryResult
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGallerySearch
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantKnowledge
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantMessage
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantRepository
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantRequest
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantScreenContext
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantSearchIndex
import com.t8rin.imagetoolbox.feature.assistant.presentation.AssistantScreen
import com.t8rin.imagetoolbox.feature.assistant.presentation.screenLogic.AssistantComponent
import com.t8rin.imagetoolbox.feature.checksum_tools.presentation.ChecksumToolsScreen
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.CompressionLabScreen
import com.t8rin.imagetoolbox.feature.delete_exif.presentation.DeleteExifScreen
import com.t8rin.imagetoolbox.feature.draw.presentation.DrawScreen
import com.t8rin.imagetoolbox.feature.edit_exif.presentation.EditExifScreen
import com.t8rin.imagetoolbox.feature.erase_background.presentation.EraseBackgroundScreen
import com.t8rin.imagetoolbox.feature.gif_tools.presentation.GifToolsScreen
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.RecognizeTextScreen
import com.t8rin.imagetoolbox.feature.webp_tools.presentation.WebpToolsScreen
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.WeightResizeScreen
import com.t8rin.neural_tools.assistant.AssistantModels
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AssistantRepositoryInstrumentedTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext
    private val services = app.entryPoint<AssistantEntryPoint>()
    private val directory = File(app.cacheDir, "assistant_repository_${System.nanoTime()}")
        .apply { check(mkdirs()) }
    private val context = object : ContextWrapper(app) {
        override fun getFilesDir(): File = directory
    }
    private val store = createConversationStore(context)
    private val appSettings = app.entryPoint<SettingsStateEntryPoint>().settingsManager
    private val settingsState = MutableStateFlow(
        appSettings.settingsState.value.copy(
            isAiAssistantEnabled = true,
            isAiAssistantSetupComplete = true,
            aiAssistantModel = AssistantModel.Lite
        )
    )
    private val settings = object : SettingsManager by appSettings {
        override val settingsState = this@AssistantRepositoryInstrumentedTest.settingsState
        override suspend fun getSettingsState() = settingsState.value
    }
    private val scope = object : AppScope {
        override val coroutineContext = Dispatchers.Main.immediate + SupervisorJob()
    }
    private val dispatchers = testDispatchersHolder()
    private val retrievedQueries = mutableListOf<List<String>>()
    private var lastGrounding = ""
    private val started = CompletableDeferred<Unit>()
    private val reply = CompletableDeferred<AssistantAnswer>()
    private val gallery = AssistantGalleryResult(1, AssistantGalleryQuery(filename = "photo.png"))
    private val fixture = AssistantMessage(
        1, "Найди photo.png", AssistantAnswer("Фото", gallery = gallery), AssistantScreenContext()
    )
    private var active = false
    private var serviceStarts = 0
    private var serviceStops = 0
    private var catalogCalls = 0
    private var repository: AndroidAssistantRepository? = null
    private val lifecycles = mutableListOf<LifecycleRegistry>()

    private suspend fun create(
        realService: Boolean = false,
        conversationStore: AssistantConversationStore = store
    ): AndroidAssistantRepository {
        store.load()
        store.update { listOf(fixture) }
        store.save()
        val service = if (realService) services.keepAliveService else KeepAliveService.EMPTY
        val keepAlive = object : KeepAliveService by service {
            override fun updateOrStart(title: String, description: String, progress: Float) {
                active = true
                serviceStarts++
                service.updateOrStart(title, description, progress)
            }

            override fun stop(removeNotification: Boolean) {
                active = false
                serviceStops++
                service.stop(removeNotification)
            }
        }
        return withContext(Dispatchers.Main) {
            AndroidAssistantRepository(
                knowledge = object : AssistantKnowledge by services.knowledge {
                    override fun grounding(
                        request: AssistantRequest,
                        answer: AssistantAnswer,
                        model: AssistantModel,
                        hasImage: Boolean,
                        includeToolGuide: Boolean
                    ): String = services.knowledge.grounding(
                        request,
                        answer,
                        model,
                        hasImage,
                        includeToolGuide
                    )
                        .also { lastGrounding = it }

                    override suspend fun retrieve(
                        request: AssistantRequest,
                        queries: List<String>,
                        sources: List<String>,
                        minimumCoverage: Double?,
                        definition: Boolean,
                        candidateLimit: Int?
                    ): AssistantAnswer {
                        retrievedQueries.add(queries)
                        return services.knowledge.retrieve(
                            request,
                            queries,
                            sources,
                            minimumCoverage,
                            definition,
                            candidateLimit
                        )
                    }
                },
                store = conversationStore,
                gallerySearch = object : AssistantGallerySearch by services.gallerySearch {
                    override suspend fun catalog(question: String): com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGalleryCatalog {
                        catalogCalls++
                        return services.gallerySearch.catalog(question)
                    }

                    override fun isCurrent(sessionId: Long) = true

                    override suspend fun retry(sessionId: Long): AssistantAnswer {
                        started.complete(Unit)
                        return reply.await()
                    }
                },
                settings = settings,
                resources = services.resources,
                imageGetter = services.assistantImageGetter,
                keepAliveService = keepAlive,
                appScope = scope,
                dispatchers = dispatchers
            ).also { repository = it }
        }.also { withTimeout(10_000) { it.isLoading.first { loading -> !loading } } }
    }

    private suspend fun component(repository: AndroidAssistantRepository): AssistantComponent =
        withContext(Dispatchers.Main) {
            val lifecycle = LifecycleRegistry().also(lifecycles::add)
            AssistantComponent(
                DefaultComponentContext(lifecycle), AssistantScreen(), {}, {},
                services.knowledge, repository, settings, scope, dispatchers
            )
        }

    @After
    fun tearDown() = runBlocking {
        withContext(Dispatchers.Main) {
            lifecycles.forEach { it.destroy() }
            repository?.stop()
        }
        repository?.let { withTimeout(10_000) { it.isGenerating.first { busy -> !busy } } }
        scope.cancel()
        shell("input keyevent KEYCODE_WAKEUP")
        directory.deleteRecursively()
        Unit
    }

    @Test
    fun keepsGeneratingWithNotificationAfterClosingTheChatAndLockingTheScreen() = runBlocking {
        app.startActivity(
            checkNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        val repository = create(realService = true)
        val first = component(repository)
        withContext(Dispatchers.Main) { first.regenerate() }
        withTimeout(5_000) { started.await() }
        val manager = checkNotNull(app.getSystemService<NotificationManager>())
        val title = services.resources.getString(R.string.ai_assistant)
        waitUntil("Assistant foreground notification was not shown", timeoutMillis = 15_000) {
            manager.activeNotifications.any {
                it.notification.extras.getString(Notification.EXTRA_TITLE) == title &&
                        it.notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0
            }
        }
        withContext(Dispatchers.Main) { lifecycles.first().destroy() }
        shell("input keyevent KEYCODE_HOME")
        shell("input keyevent KEYCODE_SLEEP")
        val power = checkNotNull(app.getSystemService<PowerManager>())
        waitUntil("Emulator screen did not turn off") { !power.isInteractive }
        assertTrue(repository.isGenerating.value)
        assertTrue(active)
        val reopened = component(repository)
        assertTrue(reopened.isGenerating)
        withContext(Dispatchers.Main) {
            reopened.newConversation()
            assertFalse(reopened.send("Еще один запрос"))
        }
        assertEquals(1, repository.messages.value.size)
        reply.complete(AssistantAnswer("Готово", gallery = gallery))
        withTimeout(10_000) { repository.isGenerating.first { busy -> !busy } }
        withContext(Dispatchers.Main) {
            waitUntil("Reopened chat did not receive generation completion") { !reopened.isGenerating }
            assertEquals("Готово", reopened.messages.single().answer.text)
        }
        assertFalse(active)
        assertEquals(1, serviceStarts)
        assertEquals(1, serviceStops)
        assertEquals(repository.messages.value, createConversationStore(context).load())
        waitUntil("Assistant foreground notification was not removed") {
            manager.activeNotifications.none {
                it.notification.extras.getString(Notification.EXTRA_TITLE) == title
            }
        }
    }

    @Test
    fun unrelatedQuestionsFinishQuicklyAndDoNotBreakTheNextAppQuestion() = runBlocking {
        app.startActivity(
            checkNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        instrumentation.waitForIdleSync()
        val modelFilter = InstrumentationRegistry.getArguments().getString("helpModels")?.split(',')
        val installed = AssistantModels().installations(verifyFiles = false).filter {
            it.installed && !it.variant.supportsVision && (modelFilter == null || it.variant.id in modelFilter)
        }
        assumeTrue("Install a text model before testing replies", installed.isNotEmpty())
        val report = JSONArray()
        val failures = mutableListOf<String>()
        try {
            installed.forEach { state ->
                settingsState.value = settingsState.value.copy(aiAssistantModel = state.variant)
                val repository = create()
                val component = component(repository)
                withContext(Dispatchers.Main) { component.newConversation() }
                val selectedCases =
                    InstrumentationRegistry.getArguments().getString("recoveryCases")?.split(',')
                        ?.map(String::toInt)
                val questions = listOf(
                    "Напиши стихотворение про осень.",
                    "Write a recipe for chocolate cake.",
                    "как мне замазать лица"
                )
                questions.forEachIndexed { index, question ->
                    if (selectedCases != null && index !in selectedCases) return@forEachIndexed
                    val started = System.nanoTime()
                    withContext(Dispatchers.Main) { assertTrue(component.send(question)) }
                    withTimeout(125_000) {
                        repository.messages.first { messages ->
                            messages.lastOrNull()?.let {
                                it.answer.text.isNotBlank() || it.error != null
                            } == true
                        }
                    }
                    val firstTextMs = (System.nanoTime() - started) / 1_000_000
                    withTimeout(125_000) { repository.isGenerating.first { !it } }
                    val message = repository.messages.value.last()
                    val totalMs = (System.nanoTime() - started) / 1_000_000
                    val record =
                        JSONObject().put("model", state.variant.id).put("question", question)
                            .put("firstTextMs", firstTextMs).put("totalMs", totalMs)
                            .put("answer", message.answer.text).put("error", message.error)
                            .put("sources", JSONArray(message.answer.references.map { it.tipId }))
                    report.put(record)
                    println("AssistantRecovery $record")
                    File(app.cacheDir, "assistant-recovery-quality.json").writeText(
                        report.toString(
                            2
                        )
                    )
                    val text = message.answer.text
                    val valid = message.error == null && text.isNotBlank() && text.length < 1600 &&
                            !Regex("(.{8,80})\\1{3,}").containsMatchIn(text) &&
                            if (index != questions.lastIndex) {
                                text.length < 450 &&
                                        totalMs < if (state.variant == AssistantModel.Max) 120_000 else 60_000
                            } else {
                                message.answer.references.any { it.tipId == "face-privacy" } &&
                                        Regex(
                                            "рисован|размыт|пиксел",
                                            RegexOption.IGNORE_CASE
                                        ).containsMatchIn(text) &&
                                        !text.contains("Что вы хотите сделать", true) &&
                                        totalMs < if (state.variant == AssistantModel.Max) 120_000 else 90_000
                            }
                    if (!valid) failures.add(record.toString())
                }
                withContext(Dispatchers.Main) { lifecycles.last().destroy() }
            }
            assertTrue(failures.joinToString("\n"), failures.isEmpty())
        } finally {
            File(app.cacheDir, "assistant-recovery-quality.json").writeText(report.toString(2))
        }
    }

    @Test
    fun generalAppQuestionsAndFollowUpsDoNotBecomeScopeNotices() = runBlocking {
        app.startActivity(
            checkNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName)).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
        )
        instrumentation.waitForIdleSync()
        val modelFilter = InstrumentationRegistry.getArguments().getString("helpModels")?.split(',')
        val installed = AssistantModels().installations(verifyFiles = false).filter {
            it.installed && !it.variant.supportsVision && (modelFilter == null || it.variant.id in modelFilter)
        }
        assumeTrue("Install a text model before testing replies", installed.isNotEmpty())
        val report = JSONArray()
        val failures = mutableListOf<String>()
        try {
            installed.forEach { state ->
                settingsState.value = settingsState.value.copy(aiAssistantModel = state.variant)
                val repository = create()
                val component = component(repository)
                withContext(Dispatchers.Main) {
                    store.update {
                        listOf(
                            AssistantMessage(
                                1, "Какие форматы поддерживает приложение?",
                                AssistantAnswer(
                                    services.resources.getStringLocalized(
                                        R.string.assistant_scope,
                                        "ru"
                                    )
                                ), AssistantScreenContext()
                            )
                        )
                    }
                }
                val questions = listOf(
                    "А какие форматы поддерживает тулбокс?",
                    "А какие из них сохраняют прозрачность?",
                    "А что ещё умеет это приложение?"
                )
                val selected =
                    InstrumentationRegistry.getArguments().getString("capabilityCases")?.split(',')
                        ?.map(String::toInt)
                questions.forEachIndexed { index, question ->
                    if (selected != null && index !in selected) return@forEachIndexed
                    val started = System.nanoTime()
                    withContext(Dispatchers.Main) { assertTrue(component.send(question)) }
                    var firstVisibleMs: Long? = null
                    val visibility = launch {
                        repository.messages.first { it.lastOrNull()?.answer?.text?.isNotBlank() == true }
                        firstVisibleMs = (System.nanoTime() - started) / 1_000_000
                    }
                    withTimeout(125_000) { repository.isGenerating.first { !it } }
                    visibility.cancel()
                    val message = repository.messages.value.last()
                    val record =
                        JSONObject().put("model", state.variant.id).put("question", question)
                            .put("answer", message.answer.text).put("error", message.error)
                            .put("sources", JSONArray(message.answer.references.map { it.tipId }))
                            .put("scopeNotice", message.answer.isScopeNotice)
                            .put("firstVisibleMs", firstVisibleMs)
                            .put("totalMs", (System.nanoTime() - started) / 1_000_000)
                    report.put(record)
                    File(
                        app.cacheDir,
                        "assistant-capabilities-quality.json"
                    ).writeText(report.toString(2))
                    val text = message.answer.text
                    val terms = AssistantSearchIndex.tokens(text).toSet()
                    val documentedFeature =
                        (message.answer.tools.map { it.title } + message.answer.references.map { it.title })
                            .any {
                                AssistantSearchIndex.tokens(it).distinct()
                                    .count(terms::contains) >= 2
                            }
                    val useful = when (index) {
                        0 -> listOf("PNG", "JPEG|JPG", "WebP").count {
                            Regex(
                                it,
                                RegexOption.IGNORE_CASE
                            ).containsMatchIn(text)
                        } >= 2

                        1 -> Regex(
                            "PNG|WebP|AVIF",
                            RegexOption.IGNORE_CASE
                        ).containsMatchIn(text) && Regex(
                            "прозрач|alpha",
                            RegexOption.IGNORE_CASE
                        ).containsMatchIn(text)

                        else -> Regex(
                            "обрез|размер|фильтр|конвер|формат|сжат|resize|crop|convert",
                            RegexOption.IGNORE_CASE
                        ).containsMatchIn(text) ||
                                documentedFeature
                    }
                    if (message.error != null || message.answer.isScopeNotice || !useful || text.isBlank()) failures.add(
                        record.toString()
                    )
                }
                withContext(Dispatchers.Main) { lifecycles.last().destroy() }
            }
            assertTrue(failures.joinToString("\n"), failures.isEmpty())
        } finally {
            File(app.cacheDir, "assistant-capabilities-quality.json").writeText(report.toString(2))
        }
    }

    @Test
    fun understandsEditingRequestsAndFollowUpsWithoutTopicAliases() = runBlocking {
        val modelFilter = InstrumentationRegistry.getArguments().getString("helpModels")?.split(',')
        val installed = AssistantModels().installations(verifyFiles = false)
            .filter {
                it.installed && it.variant in setOf(
                    AssistantModel.Lite,
                    AssistantModel.Advanced,
                    AssistantModel.Max
                ) && (modelFilter == null || it.variant.id in modelFilter)
            }
        assumeTrue("Install a text model before testing help replies", installed.isNotEmpty())
        val requests = listOf(
            "Хочу скрыть лица на снимке" to setOf(DrawScreen().simpleName),
            "Подскажи, фотка слишком тяжёлая для отправки, что сделать?" to setOf(
                WeightResizeScreen().simpleName, CompressionLabScreen().simpleName
            ),
            "Нужно скопировать текст со скана в заметки" to setOf(RecognizeTextScreen().simpleName),
            "Как сделать PDF с поиском по тексту из сканов?" to setOf("searchable-pdf"),
            "Хочу чтобы фон стал прозрачным" to setOf(EraseBackgroundScreen().simpleName),
            "Из фоток сделать анимашку" to setOf(
                GifToolsScreen().simpleName,
                ApngToolsScreen().simpleName,
                WebpToolsScreen().simpleName
            ),
            "Как настроить автоматическую очистку кэша?" to setOf(Setting.AutoCacheClear.key()),
            "Надо стереть из фотки данные о месте съёмки" to setOf(
                DeleteExifScreen().simpleName,
                EditExifScreen().simpleName
            ),
            "А это можно сделать с несколькими файлами сразу?" to setOf(
                DeleteExifScreen().simpleName,
                EditExifScreen().simpleName
            )
        )
        val brief = InstrumentationRegistry.getArguments().getString("helpBrief") == "true"
        val selectedCases = InstrumentationRegistry.getArguments().getString("helpCases")
            ?.split(',')?.map { it.toInt() }?.toSet()
        require(selectedCases == null || selectedCases.any { it in requests.indices })
        val report = JSONArray()
        val failures = mutableListOf<String>()
        try {
            installed.forEach { state ->
                settingsState.value = settingsState.value.copy(aiAssistantModel = state.variant)
                val repository = create()
                val component = component(repository)
                requests.forEachIndexed { index, [question, tools] ->
                    if (selectedCases != null && index !in selectedCases) return@forEachIndexed
                    val started = System.nanoTime()
                    withContext(Dispatchers.Main) {
                        if (index != requests.lastIndex) component.newConversation()
                        assertTrue(
                            question,
                            component.send(if (brief) "$question Ответь кратко, до трёх предложений." else question)
                        )
                        assertTrue(repository.isGenerating.value)
                        assertEquals(null, repository.error.value)
                    }
                    withTimeout(240_000) { repository.isGenerating.first { busy -> !busy } }
                    val message = repository.messages.value.last()
                    report.put(
                        JSONObject().put("model", state.variant.id).put("question", question)
                            .put("totalMs", (System.nanoTime() - started) / 1_000_000)
                            .put("answer", message.answer.text).put("error", message.error)
                            .put("queries", JSONArray(retrievedQueries.lastOrNull().orEmpty()))
                            .put("sources", JSONArray(message.answer.references.map { it.tipId }))
                    )
                    File(
                        app.cacheDir,
                        "assistant-help-usability.json"
                    ).writeText(report.toString(2))
                    val plainTextRecognition = index != 2 ||
                            message.answer.tools.mapNotNull(services.knowledge::resolveTool).any {
                                it is RecognizeTextScreen && it.type !is RecognizeTextScreen.Type.WriteToSearchablePdf &&
                                        it.type !is RecognizeTextScreen.Type.WriteToMetadata
                            } && Regex("OCR|распозн", RegexOption.IGNORE_CASE).containsMatchIn(
                        message.answer.text
                    )
                    val batchCleanup = index != requests.lastIndex ||
                            AssistantSearchIndex<Unit>(emptyList(), "ru").containsTitle(
                                message.answer.text,
                                services.resources.getStringLocalized(R.string.delete_exif, "ru")
                            )
                    if (!batchCleanup || !plainTextRecognition || message.error != null || message.answer.text.isBlank() ||
                        message.answer.text.contains(
                            "Что вы хотите сделать с изображением",
                            true
                        ) ||
                        (message.answer.tools.map { it.key } + message.answer.settings.map { it.key } +
                                message.answer.references.map { it.tipId }).none { it in tools }
                    ) {
                        failures.add(message.toString())
                    }
                }
                withContext(Dispatchers.Main) { lifecycles.last().destroy() }
            }
            assertTrue(failures.joinToString("\n"), failures.isEmpty())
        } finally {
            File(app.cacheDir, "assistant-help-usability.json").writeText(report.toString(2))
        }
    }

    @Test
    fun realModelAnswersReachTheChatBeforeGenerationFinishes() = runBlocking {
        val selected = InstrumentationRegistry.getArguments().getString("helpModels")?.split(',')
        val installed = AssistantModels().installations(false).filter {
            it.installed && (selected == null || it.variant.id in selected)
        }
        assumeTrue(installed.isNotEmpty())
        val report = JSONArray()
        try {
            installed.forEach { state ->
                settingsState.value = settingsState.value.copy(aiAssistantModel = state.variant)
                val repository = create()
                val component = component(repository)
                val repeats =
                    InstrumentationRegistry.getArguments().getString("streamRepeats")?.toInt() ?: 1
                require(repeats in 1..2)
                repeat(repeats) { iteration ->
                    withContext(Dispatchers.Main) { component.newConversation() }
                    val startedAt = System.nanoTime()
                    val updates = mutableListOf<Pair<Long, String>>()
                    val collector = launch(Dispatchers.Main.immediate) {
                        repository.messages.collect { messages ->
                            val text = messages.lastOrNull()?.answer?.text.orEmpty()
                            if (repository.isGenerating.value && text.isNotBlank() && updates.lastOrNull()?.second != text) {
                                updates.add((System.nanoTime() - startedAt) / 1_000_000 to text)
                            }
                        }
                    }
                    try {
                        val capabilities = InstrumentationRegistry.getArguments()
                            .getString("streamCapabilities") != "false"
                        val question = if (capabilities) "Что ты умеешь? Дай возможности списком."
                        else "Объясни, почему лёд плавает в воде. Ответь кратко."
                        withContext(Dispatchers.Main) { assertTrue(component.send(question)) }
                        withTimeout(185_000) { repository.isGenerating.first { !it } }
                        val message = repository.messages.value.last()
                        report.put(JSONObject().apply {
                            put("model", state.variant.id)
                            put("repeat", iteration)
                            put("firstTextMs", updates.firstOrNull()?.first)
                            put("totalMs", (System.nanoTime() - startedAt) / 1_000_000)
                            put("updates", updates.size)
                            put("firstText", updates.firstOrNull()?.second)
                            put("text", message.answer.text)
                            put("error", message.error)
                        })
                        assertEquals(message.error, null, message.error)
                        assertTrue(
                            "${state.variant.id}: no incremental text: $updates",
                            updates.size >= 3
                        )
                        assertTrue(updates.first().second.length < message.answer.text.length)
                        assertTrue(updates.none {
                            it.second.contains("<tool_call>") || it.second.trimStart()
                                .startsWith("{\"action\"")
                        })
                        if (capabilities) {
                            val expected = services.knowledge.capabilities(
                                AssistantRequest(
                                    question,
                                    language = "ru"
                                ), state.variant
                            ).text
                            assertEquals(expected, message.answer.text)
                            assertTrue(updates.all { expected.startsWith(it.second) })
                        }
                        withContext(Dispatchers.Main) {
                            assertEquals(message.answer.text, component.messages.last().answer.text)
                        }
                    } finally {
                        collector.cancel()
                    }
                }
            }
        } finally {
            File(app.cacheDir, "assistant-streaming.json").writeText(report.toString(2))
        }
    }

    @Test
    fun multilingualAnswersUseTheRightToolsAndKeepFollowUps() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        val selected = args.getString("helpModels")?.split(',')
        val cases = args.getString("multilingualCases")?.split(',')?.map(String::toInt)
        val installed = AssistantModels().installations(verifyFiles = false).filter {
            it.installed && (args.getString("includeVision") == "true" || !it.variant.supportsVision) && (selected == null || it.variant.id in selected)
        }
        assumeTrue(installed.isNotEmpty())
        val manual =
            args.getString("manualCases")?.let { JSONArray(File(app.cacheDir, it).readText()) }
        val questions = manual?.let { values ->
            List(values.length()) {
                values.getJSONObject(it).getString("question")
            }
        } ?: listOf(
            "¿Cómo puedo ocultar las caras en una foto?",
            "Wie verkleinere ich ein Foto auf 500 KB?",
            "画像の背景を透明にするには？",
            "¿Qué formatos de imagen admite ImageToolbox?",
            "¿Y cuáles de ellos conservan la transparencia?",
            "كيف أحول الصورة إلى PNG؟",
            "Pourquoi le ciel est-il bleu ?",
            "¿Cuánto es 17 por 6?",
            "Hi",
            "Привет",
            "Write a haiku about autumn",
            "Расскажи короткую сказку про кота",
            "Как изменить отдельный тег EXIF?",
            "Explain checksums",
            "How do I make a GIF from photos?"
        )
        val report = JSONArray()
        val failures = mutableListOf<String>()
        try {
            installed.forEach { state ->
                settingsState.value = settingsState.value.copy(aiAssistantModel = state.variant)
                val repository = create()
                val component = component(repository)
                val preparationStarted = System.nanoTime()
                if (args.getString("coldStart") != "true") repository.prepareModel(state.variant)
                val preparationMs = (System.nanoTime() - preparationStarted) / 1_000_000
                questions.forEachIndexed { index, question ->
                    if (cases != null && index !in cases) return@forEachIndexed
                    if (if (manual != null) !manual.getJSONObject(index)
                            .optBoolean("continue") else index != 4
                    ) withContext(Dispatchers.Main) {
                        component.newConversation()
                        assertTrue(
                            "The previous conversation was not cleared",
                            repository.messages.value.isEmpty()
                        )
                        assertEquals(null, services.gallerySearch.currentQuery())
                    }
                    manual?.getJSONObject(index)?.optString("image")?.takeIf { it.isNotBlank() }
                        ?.let { fixture ->
                            val image = File(app.cacheDir, fixture)
                            if (image.isFile) {
                                withContext(Dispatchers.Main) {
                                    component.updateSelectedUris(listOf(image.toURI().toString()))
                                }
                                return@let
                            }
                            val bitmap = android.graphics.Bitmap.createBitmap(
                                384,
                                384,
                                android.graphics.Bitmap.Config.ARGB_8888
                            )
                            android.graphics.Canvas(bitmap).apply {
                                drawColor(android.graphics.Color.WHITE)
                                val paint = android.graphics.Paint().apply {
                                    color =
                                        if (fixture == "red-circle") android.graphics.Color.RED else android.graphics.Color.BLUE
                                }
                                if (fixture == "red-circle") drawCircle(
                                    192f,
                                    192f,
                                    128f,
                                    paint
                                ) else drawRect(64f, 64f, 320f, 320f, paint)
                            }
                            val file = File(app.cacheDir, "assistant-probe-image-$index.png")
                            file.outputStream().use {
                                bitmap.compress(
                                    android.graphics.Bitmap.CompressFormat.PNG,
                                    100,
                                    it
                                )
                            }
                            bitmap.recycle()
                            withContext(Dispatchers.Main) {
                                component.updateSelectedUris(
                                    listOf(
                                        file.toURI().toString()
                                    )
                                )
                            }
                        }
                    val startedAt = System.nanoTime()
                    val retrievalStart = retrievedQueries.size
                    val catalogStart = catalogCalls
                    lastGrounding = ""
                    withContext(Dispatchers.Main) { assertTrue(component.send(question)) }
                    withTimeout(185_000) {
                        repository.messages.first { messages ->
                            messages.lastOrNull()
                                ?.let { it.answer.text.isNotBlank() || it.error != null } == true
                        }
                    }
                    val firstTextMs = (System.nanoTime() - startedAt) / 1_000_000
                    withTimeout(185_000) { repository.isGenerating.first { !it } }
                    val message = repository.messages.value.last()
                    val text = message.answer.text
                    val ids = message.answer.references.map { it.tipId }
                    val useful = if (manual != null) {
                        val expected = manual.getJSONObject(index)
                        (!expected.has("reference") || expected.getString("reference") in ids) &&
                                (!expected.has("forbidden") || expected.getJSONArray("forbidden")
                                    .let { values ->
                                        (0 until values.length()).none {
                                            text.contains(
                                                values.getString(
                                                    it
                                                ), true
                                            )
                                        }
                                    }) &&
                                (!expected.has("tool") || message.answer.tools.any {
                                    services.knowledge.resolveTool(
                                        it
                                    )?.simpleName == expected.getString("tool")
                                }) &&
                                (!expected.has("contains") || text.contains(
                                    expected.getString("contains"),
                                    true
                                )) &&
                                (!expected.has("containsAny") || expected.getJSONArray("containsAny")
                                    .let { values ->
                                        (0 until values.length()).any {
                                            text.contains(
                                                values.getString(
                                                    it
                                                ), true
                                            )
                                        }
                                    }) &&
                                (!expected.optBoolean("noSources") || ids.isEmpty()) &&
                                (!expected.optBoolean("cyrillic") || text.any {
                                    Character.UnicodeScript.of(
                                        it.code
                                    ) == Character.UnicodeScript.CYRILLIC
                                })
                    } else when (index) {
                        0 -> "face-privacy" in ids
                        1 -> "resize-by-file-size" in ids && "500" in text
                        2 -> message.answer.tools.any { services.knowledge.resolveTool(it) is EraseBackgroundScreen } && text.any {
                            Character.UnicodeScript.of(it.code) in setOf(
                                Character.UnicodeScript.HIRAGANA,
                                Character.UnicodeScript.KATAKANA,
                                Character.UnicodeScript.HAN
                            )
                        }

                        3 -> listOf("PNG", "JPEG", "JPG", "WebP").count {
                            text.contains(
                                it,
                                true
                            )
                        } >= 2

                        4 -> text.contains("PNG", true) || text.contains("WebP", true)
                        6 -> text.contains("bleu", true) && ids.isEmpty()
                        7 -> text.contains("102") && ids.isEmpty()
                        8, 9, 10, 11 -> ids.isEmpty() && message.answer.tools.isEmpty() &&
                                message.answer.settings.isEmpty()

                        12 -> message.answer.tools.any { it.key == EditExifScreen().simpleName }
                        13 -> message.answer.tools.any { it.key == ChecksumToolsScreen().simpleName }
                        14 -> message.answer.tools.any { it.key == GifToolsScreen().simpleName }
                        else -> text.contains("PNG", true) && text.any {
                            Character.UnicodeScript.of(
                                it.code
                            ) == Character.UnicodeScript.ARABIC
                        }
                    }
                    val expectedLanguage =
                        services.knowledge.detectLanguage(AssistantRequest(question))
                            ?.substringBefore('-')
                    val answerLanguage = services.knowledge.detectLanguage(AssistantRequest(text))
                        ?.substringBefore('-')
                    val languageMatches =
                        expectedLanguage == null || answerLanguage == null || expectedLanguage == answerLanguage
                    val protocolFree = !text.contains("<think>") && !text.contains("</think>")
                    val record =
                        JSONObject().put("model", state.variant.id).put("question", question)
                            .put("answer", text).put("error", message.error)
                            .put("references", JSONArray(ids))
                            .put("tools", JSONArray(message.answer.tools.map { it.key }))
                            .put(
                                "helpQueries",
                                JSONArray(retrievedQueries.drop(retrievalStart).flatten())
                            )
                            .put("totalMs", (System.nanoTime() - startedAt) / 1_000_000)
                            .put("firstTextMs", firstTextMs)
                            .put("preparationMs", preparationMs)
                            .put("catalogCalls", catalogCalls - catalogStart)
                            .put("grounding", lastGrounding)
                            .put("expectedLanguage", expectedLanguage)
                            .put("answerLanguage", answerLanguage)
                            .put("languageMatches", languageMatches)
                            .put("protocolFree", protocolFree)
                            .put(
                                "passed",
                                useful && languageMatches && protocolFree && catalogCalls == catalogStart && message.error == null && message.answer.gallery == null && text.isNotBlank() && !com.t8rin.imagetoolbox.feature.assistant.domain.AssistantCommand.isInternalReply(
                                    text
                                )
                            )
                    report.put(record)
                    File(
                        app.cacheDir,
                        "assistant-multilingual-answers.json"
                    ).writeText(report.toString(2))
                    if (!record.getBoolean("passed")) failures.add(record.toString())
                }
                withContext(Dispatchers.Main) { lifecycles.last().destroy() }
            }
        } finally {
            File(app.cacheDir, "assistant-multilingual-answers.json").writeText(report.toString(2))
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun aNewConversationUsesTheCompletedRepositoryState() = runBlocking {
        val repository = create()
        withContext(Dispatchers.Main) { repository.regenerate() }
        withTimeout(5_000) { started.await() }
        val component = component(repository)
        reply.complete(AssistantAnswer("Готово", gallery = gallery))
        withTimeout(10_000) { repository.isGenerating.first { !it } }
        withContext(Dispatchers.Main) {
            component.newConversation()
            assertTrue(repository.messages.value.isEmpty())
            assertEquals(null, services.gallerySearch.currentQuery())
        }
    }

    @Test
    fun clearingHistorySurvivesClosingTheChatWhileSaving() = runBlocking {
        val finish = CompletableDeferred<Unit>()
        val saved = CompletableDeferred<Unit>()
        val repository = create(
            conversationStore = object : AssistantConversationStore by store {
                override suspend fun save() {
                    started.complete(Unit)
                    finish.await()
                    store.save()
                    saved.complete(Unit)
                }
            }
        )
        val component = component(repository)
        withContext(Dispatchers.Main) { component.newConversation() }
        withTimeout(5_000) { started.await() }
        withContext(Dispatchers.Main) { lifecycles.single().destroy() }
        finish.complete(Unit)
        withTimeout(5_000) { saved.await() }
        assertTrue(createConversationStore(context).load().isEmpty())
    }

    @Test
    fun stopDuringInitialSavePersistsThePendingMessage() = runBlocking {
        val repository = create(
            conversationStore = object : AssistantConversationStore by store {
                override suspend fun save() {
                    if (started.complete(Unit)) awaitCancellation()
                    store.save()
                }
            }
        )
        withContext(Dispatchers.Main) { repository.regenerate() }
        withTimeout(5_000) { started.await() }
        withContext(Dispatchers.Main) { repository.stop() }
        withTimeout(5_000) { repository.isGenerating.first { !it } }
        assertTrue(repository.messages.value.single().answer.text.isEmpty())
        assertEquals(repository.messages.value, createConversationStore(context).load())
        assertEquals(1, serviceStops)
    }

    @Test
    fun stopKeepsTheMessageWithoutAnErrorAndReleasesTheService() = runBlocking {
        val repository = create()
        withContext(Dispatchers.Main) { repository.regenerate() }
        withTimeout(5_000) { started.await() }
        assertEquals(AssistantRepository.Progress.FindingPhotos, repository.progress.value)
        withContext(Dispatchers.Main) { repository.stop() }
        withTimeout(10_000) { repository.isGenerating.first { busy -> !busy } }
        assertEquals(null, repository.messages.value.single().error)
        assertEquals(repository.messages.value, createConversationStore(context).load())
        assertEquals(null, repository.progress.value)
        assertFalse(active)
        assertEquals(1, serviceStops)
    }

    @Test
    fun disablingAssistantWhileTheChatIsClosedStopsGeneration() = runBlocking {
        val repository = create()
        val component = component(repository)
        withContext(Dispatchers.Main) { component.regenerate() }
        withTimeout(5_000) { started.await() }
        withContext(Dispatchers.Main) {
            lifecycles.single().destroy()
            settingsState.value = settingsState.value.copy(isAiAssistantEnabled = false)
        }
        withTimeout(10_000) { repository.isGenerating.first { busy -> !busy } }
        assertEquals(null, repository.messages.value.single().error)
        assertEquals(null, repository.progress.value)
        assertFalse(active)
    }

    @Test
    fun failedHistorySaveKeepsTheAnswerAndStopsTheService() = runBlocking {
        val repository = create(
            conversationStore = object : AssistantConversationStore by store {
                override suspend fun save() {
                    if (messages.value.single().answer.text.isEmpty()) store.save()
                    else error("Failed to save the answer")
                }
            }
        )
        withContext(Dispatchers.Main) { repository.regenerate() }
        withTimeout(5_000) { started.await() }
        val answer = AssistantAnswer("Готово", gallery = gallery)
        reply.complete(answer)
        withTimeout(10_000) { repository.isGenerating.first { !it } }

        assertEquals(answer, repository.messages.value.single().answer)
        assertEquals(
            services.resources.getString(R.string.assistant_history_save_error),
            repository.error.value
        )
        assertEquals(null, repository.progress.value)
        assertFalse(active)
        assertEquals(1, serviceStops)
    }

    @Test
    fun failedGenerationSavesTheErrorAndReleasesTheService() = runBlocking {
        val repository = create()
        withContext(Dispatchers.Main) { repository.regenerate() }
        withTimeout(5_000) { started.await() }
        reply.completeExceptionally(IllegalStateException("Search failed"))
        withTimeout(10_000) { repository.isGenerating.first { busy -> !busy } }
        assertEquals(
            services.resources.getString(R.string.assistant_generation_error),
            repository.messages.value.single().error
        )
        assertEquals(repository.messages.value, createConversationStore(context).load())
        assertEquals(null, repository.progress.value)
        assertFalse(active)
        assertEquals(1, serviceStops)
    }

    private suspend fun waitUntil(
        description: String,
        timeoutMillis: Long = 5_000,
        condition: () -> Boolean
    ) {
        assertTrue(description, withTimeoutOrNull(timeoutMillis) {
            while (!condition()) delay(20)
            true
        } == true)
    }

    private fun shell(command: String): String =
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command)
        ).bufferedReader().use { it.readText() }
}
