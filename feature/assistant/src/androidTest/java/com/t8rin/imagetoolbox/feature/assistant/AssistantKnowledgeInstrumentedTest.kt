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

import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.presentation.model.Setting
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup
import com.t8rin.imagetoolbox.core.settings.presentation.model.key
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.matchesSearchQuery
import com.t8rin.imagetoolbox.core.ui.utils.navigation.searchText
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.AiToolsScreen
import com.t8rin.imagetoolbox.feature.apng_tools.presentation.ApngToolsScreen
import com.t8rin.imagetoolbox.feature.archive_tools.presentation.ArchiveToolsScreen
import com.t8rin.imagetoolbox.feature.assistant.di.AssistantEntryPoint
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantAnswer
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantReference
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantRequest
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantScreenContext
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantTool
import com.t8rin.imagetoolbox.feature.assistant.presentation.AssistantScreen
import com.t8rin.imagetoolbox.feature.audio_cover_extractor.ui.AudioCoverExtractorScreen
import com.t8rin.imagetoolbox.feature.checksum_tools.presentation.ChecksumToolsScreen
import com.t8rin.imagetoolbox.feature.compare.presentation.CompareScreen
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.CompressionLabScreen
import com.t8rin.imagetoolbox.feature.crop.presentation.CropScreen
import com.t8rin.imagetoolbox.feature.delete_exif.presentation.DeleteExifScreen
import com.t8rin.imagetoolbox.feature.draw.presentation.DrawScreen
import com.t8rin.imagetoolbox.feature.edit_exif.presentation.EditExifScreen
import com.t8rin.imagetoolbox.feature.erase_background.presentation.EraseBackgroundScreen
import com.t8rin.imagetoolbox.feature.filters.presentation.FilterScreen
import com.t8rin.imagetoolbox.feature.format_conversion.presentation.FormatConversionScreen
import com.t8rin.imagetoolbox.feature.gif_tools.presentation.GifToolsScreen
import com.t8rin.imagetoolbox.feature.image_stitch.presentation.ImageStitchingScreen
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.JxlToolsScreen
import com.t8rin.imagetoolbox.feature.libraries_info.presentation.LibrariesInfoScreen
import com.t8rin.imagetoolbox.feature.main.presentation.MainScreen
import com.t8rin.imagetoolbox.feature.media_picker.presentation.GalleryScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.RecognizeTextScreen
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsScreen
import com.t8rin.imagetoolbox.feature.single_edit.presentation.SingleEditScreen
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.SvgToolsScreen
import com.t8rin.imagetoolbox.feature.tiff_tools.presentation.TiffToolsScreen
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.UsageStatisticsScreen
import com.t8rin.imagetoolbox.feature.video_tools.presentation.VideoToolsScreen
import com.t8rin.imagetoolbox.feature.webp_tools.presentation.WebpToolsScreen
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.WeightResizeScreen
import com.t8rin.imagetoolbox.presentation.app_logs.AppLogsScreen
import com.t8rin.imagetoolbox.texture_generation.domain.model.TextureFilterType
import com.t8rin.imagetoolbox.texture_generation.presentation.TextureGenerationScreen
import com.t8rin.imagetoolbox.texture_generation.presentation.components.parameterTitles
import com.t8rin.imagetoolbox.texture_generation.presentation.components.titleRes
import com.t8rin.neural_tools.ocr.PaddleOCR
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.system.measureNanoTime

@RunWith(AndroidJUnit4::class)
class AssistantKnowledgeInstrumentedTest {
    private val services = InstrumentationRegistry.getInstrumentation().targetContext
        .entryPoint<AssistantEntryPoint>()
    private val knowledge = services.knowledge

    @Test
    fun originalQuestionKeepsThePrivacyGoalWhenEnglishNormalizationUsesFacialDetails() =
        runBlocking {
            val answer = knowledge.retrieve(
                AssistantRequest("¿Cómo puedo ocultar las caras en una foto?", language = "es"),
                queries = listOf("hide facial details in a photo")
            )
            assertEquals(listOf("face-privacy"), answer.references.map { it.tipId })
            assertTrue(answer.tools.any { knowledge.resolveTool(it) is DrawScreen })
        }

    @Test
    fun imageDescriptionsDoNotRetrieveEditingInstructionsFromOneSharedWord() = runBlocking {
        val coverage =
            InstrumentationRegistry.getArguments().getString("minimumCoverage")?.toDouble() ?: 0.75
        val failures = mutableListOf<String>()
        listOf(
            "Что изображено на фотографии? Ответь кратко по-русски.",
            "What animals are visible, and what are they lying on?",
            "Describe the vehicle and the scene around it. Keep it brief."
        ).forEach { query ->
            val answer = knowledge.retrieve(
                AssistantRequest(query),
                queries = listOf(query),
                minimumCoverage = coverage
            )
            if (answer.references.isNotEmpty() || answer.tools.isNotEmpty() || answer.settings.isNotEmpty()) {
                failures.add("$query: $answer")
            }
        }
        val query = "Как уменьшить эту фотографию до 700 КБ?"
        val answer = knowledge.retrieve(
            AssistantRequest(query),
            queries = listOf(query),
            minimumCoverage = coverage
        )
        if (answer.tools.none { knowledge.resolveTool(it) is WeightResizeScreen }) failures.add("$query: $answer")
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun theRetrievedPageSurvivesTranslationOfTheQuestionAndDocumentation() = runBlocking {
        val tip = requireNotNull(services.helpRepository.getTip("gallery-search"))
        val pageIndex =
            tip.pages.indexOfFirst { it.title == R.string.help_tip_gallery_search_page_5_title }
        assertTrue(pageIndex > 0)
        val page = tip.pages[pageIndex]
        val request = AssistantRequest(
            services.resources.getStringLocalized(page.title, "en"),
            language = "en"
        )
        val retrieved = knowledge.retrieve(request)
        val reference = retrieved.references.first { it.tipId == tip.id }
        assertEquals(pageIndex, reference.pageIndex)
        val grounding = knowledge.grounding(
            request.copy(query = "Remove prepared search data", language = "ru"),
            retrieved.copy(references = listOf(reference))
        )
        assertTrue(
            grounding,
            grounding.contains(services.resources.getStringLocalized(page.description, "ru"))
        )
        assertFalse(
            grounding,
            grounding.contains(
                services.resources.getStringLocalized(
                    tip.pages.first().description,
                    "ru"
                )
            )
        )
        val translated = knowledge.documentation(request.copy(language = "ru"), reference)
        assertEquals(pageIndex, translated.references.single().pageIndex)
        assertTrue(
            translated.text,
            translated.text.contains(services.resources.getStringLocalized(page.description, "ru"))
        )
    }

    @Test
    fun explicitQueriesUseTheirActualLanguage() = runBlocking {
        val request = AssistantRequest("Как уменьшить фото до 700 КБ?", language = "ru")
        listOf("How to reduce a photo to 700 KB?", request.query).forEach { query ->
            val answer = knowledge.retrieve(request, queries = listOf(query))
            assertTrue(query, answer.tools.any { knowledge.resolveTool(it) is WeightResizeScreen })
        }
        val french = knowledge.retrieve(
            AssistantRequest("Combien font 17 fois 6 ?"),
            queries = listOf("Combien font 17 fois 6 ?")
        )
        assertTrue(
            french.toString(),
            french.references.isEmpty() && french.tools.isEmpty() && french.settings.isEmpty()
        )
    }

    @Test
    fun translatedWorkflowQueriesKeepTheirRequestedDestination() = runBlocking {
        listOf(
            Triple("كيف أحول الصورة إلى PNG؟", "convert image to PNG", FormatConversionScreen()),
            Triple(
                "画像の背景を透明にするには？",
                "make image background transparent",
                EraseBackgroundScreen()
            )
        ).forEach { [question, query, destination] ->
            val answer = knowledge.retrieve(AssistantRequest(question), queries = listOf(query))
            val first = answer.references.firstOrNull()
            assertEquals(
                "$question: $answer",
                destination,
                first?.let { services.helpRepository.getTip(it.tipId)?.deepLink })
        }
    }

    @Test
    fun modelNamesFindTheWorkflowThatUsesThem() = runBlocking {
        val failures = mutableListOf<String>()
        listOf(
            "Как распознать формулу LaTeX?" to "ocr-latex",
            "Pix2Text INT8" to "ocr-latex",
            "Как убрать царапины со старого фото?" to "ai-scratches",
            "Informative Drawings" to "ai-line-art",
            "Изображения в GIF с RIFE" to "gif-from-images",
            "LightGlue" to "stitching-modes",
            "ViTMatte" to "background-edges",
            "Compare images with LPIPS" to "compare-preview",
            "LPIPS в лаборатории сжатия" to "compression-lab"
        ).forEach { [query, tipId] ->
            val answer = knowledge.retrieve(AssistantRequest(query), queries = listOf(query))
            val ids = answer.references.map { it.tipId }
            if (tipId !in ids) failures.add("$query -> $ids")
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun transparencyFactsComeFromTheActualExportCapabilities() = runBlocking {
        val request =
            AssistantRequest("Which image formats preserve transparency?", language = "en")
        val answer = knowledge.retrieve(request, queries = listOf(request.query))
        val formats = capabilityLine(knowledge.grounding(request, answer), "en")
        assertTrue(formats, formats.contains("PNG"))
        assertFalse(formats, formats.contains("JPEG"))
        assertFalse(formats, formats.contains("JPG"))
        assertFalse(formats, formats.contains("DjVu"))
    }

    @Test
    fun conversionGuidesDoNotDiscardTheRequestedCapabilityFacts() = runBlocking {
        val request =
            AssistantRequest("¿Qué formatos de imagen admite ImageToolbox?", language = "es")
        val answer = knowledge.retrieve(
            request,
            queries = listOf("What image formats does ImageToolbox support?")
        )
        assertTrue(knowledge.grounding(request, answer).contains("AVIF"))
        assertTrue(knowledge.grounding(request, answer).contains("TIFF"))
        val followUp =
            AssistantRequest("¿Y cuáles de ellos conservan la transparencia?", language = "es")
        val alpha =
            knowledge.retrieve(followUp, queries = listOf("And which of them retain transparency?"))
        val formats = capabilityLine(knowledge.grounding(followUp, alpha), "es")
        assertTrue(formats, formats.contains("PNG"))
        assertTrue(formats, formats.contains("WEBP"))
        assertFalse(formats, formats.contains("JPEG"))
    }

    @Test
    fun gpsRemovalFindsMetadataToolsFromCompleteQuestions() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val report = JSONArray()
        val failures = mutableListOf<String>()
        listOf(
            "How do I remove GPS data from a photo?",
            "Remove GPS data from a photo"
        ).forEach { query ->
            val request =
                AssistantRequest("Wie entferne ich GPS-Daten aus einem Foto?", language = "de")
            val answer = knowledge.retrieve(request, queries = listOf(query))
            report.put(
                JSONObject().put("query", query)
                    .put("references", JSONArray(answer.references.map { it.tipId }))
            )
            if (answer.tools.none {
                    knowledge.resolveTool(it) is EditExifScreen || knowledge.resolveTool(
                        it
                    ) is DeleteExifScreen
                }) failures.add(query)
        }
        File(app.cacheDir, "assistant-gps-retrieval.json").writeText(report.toString(2))
        assertTrue(failures.toString(), failures.isEmpty())
    }

    @Test
    fun selectedFileModifiersDoNotHideTheRequestedSizeLimit() = runBlocking {
        val request = AssistantRequest(
            "Как сжать выбранное фото до 500 КБ?",
            AssistantScreenContext(
                selectedUris = listOf("content://assistant-test/photo"),
                parameters = mapOf("selectedImageInfo" to "image/jpeg, 4032x3024, 5000000 bytes")
            )
        )
        val answer = knowledge.retrieve(request)
        assertTrue(
            answer.toString(),
            answer.tools.any { knowledge.resolveTool(it) == WeightResizeScreen() })
    }

    @Test
    fun definitionsRetrieveTheDocumentedConcepts() = runBlocking {
        listOf(
            "EXIF" to setOf(
                DeleteExifScreen().simpleName,
                EditExifScreen().simpleName
            ),
            "checksums" to setOf(ChecksumToolsScreen().simpleName)
        ).forEach { [question, tools] ->
            val answer = knowledge.retrieve(AssistantRequest(question))
            assertTrue("$question: $answer", answer.tools.any { it.key in tools })
            assertTrue(question, answer.references.isNotEmpty())
        }
    }

    @Test
    fun retrievesInstalledHelpInRussianAndEnglish() = runBlocking {
        listOf(
            "Как удалить фон изображения?",
            "How do I remove an image background?"
        ).forEach { query ->
            val answer = knowledge.retrieve(AssistantRequest(query))
            assertTrue(
                answer.references.toString(),
                answer.references.any { "background" in it.tipId })
            assertTrue(answer.tools.any { it.key == EraseBackgroundScreen().simpleName })
            if (query.first() == 'К') {
                assertTrue(
                    answer.references.first().text,
                    answer.references.first().text.any { it in 'А'..'я' })
            } else {
                assertTrue(
                    answer.references.first().text,
                    answer.references.first().text.contains("background", ignoreCase = true)
                )
            }
        }
    }

    @Test
    fun facePrivacyQuestionsFindDrawingAndInstructionsForEveryModel() = runBlocking {
        listOf(
            "как мне замазать лица",
            "Как скрыть лицо на фотографии?",
            "Как размыть лица?",
            "Как запикселить лица?",
            "Как закрыть номер машины?",
            "Как закрасить текст?",
            "How do I blur faces?",
            "How can I hide a face?",
            "Pixelate faces in a photo",
            "How do I redact a license plate?"
        ).forEach { query ->
            val request = AssistantRequest(query)
            val answer = knowledge.retrieve(request, listOf("hide faces privacy blur pixelation"))
            assertEquals(query, "face-privacy", answer.references.firstOrNull()?.tipId)
            assertTrue("$query: $answer", answer.tools.any {
                knowledge.resolveTool(it) == DrawScreen()
            })
            assertTrue("$query: $answer", answer.settings.isEmpty())
            AssistantModel.entries.forEach { model ->
                val grounding = knowledge.grounding(request, answer, model)
                if (model == AssistantModel.Max) {
                    assertTrue(
                        "$query/$model: $grounding",
                        Regex(
                            "размыт|пиксел|непрозрач|blur|pixel|opaque",
                            RegexOption.IGNORE_CASE
                        ).containsMatchIn(grounding)
                    )
                } else {
                    assertTrue("$query/$model: $grounding", grounding.contains("YuNet"))
                    assertTrue("$query/$model: $grounding", grounding.contains("UltraFace"))
                }
                assertFalse("$query/$model: $grounding", grounding.contains("Задай только"))
                assertFalse("$query/$model: $grounding", grounding.contains("Ask only"))
            }
        }
    }

    @Test
    fun retrievesRelevantDocumentationForMultipleTopics() = runBlocking {
        val pdf = knowledge.retrieve(
            AssistantRequest("Как сделать PDF с OCR?"),
            sources = listOf("searchable-pdf")
        )
        assertEquals("searchable-pdf", pdf.references.first().tipId)
        val compression = knowledge.retrieve(
            AssistantRequest("Сожми фотографии до 500 КБ"),
            listOf("image file size compression")
        )
        assertEquals("resize-by-file-size", compression.references.first().tipId)
        val exif = knowledge.retrieve(
            AssistantRequest("Удали EXIF из выбранных фотографий"),
            listOf("remove image EXIF metadata")
        )
        assertTrue(exif.references.toString(), exif.references.any { it.tipId == "exif-removal" })
        val combined = knowledge.retrieve(
            AssistantRequest("Удали фон, затем сожми фотографии до 500 КБ."),
            listOf("remove restore background", "image file size compression")
        )
        assertTrue(
            combined.references.toString(),
            combined.references.any { it.tipId == "background-remover" })
        assertTrue(
            combined.references.toString(),
            combined.references.any { it.tipId == "resize-by-file-size" })
    }

    @Test
    fun aBatchRemovalFollowUpKeepsTheRemovalTool() = runBlocking {
        val request =
            AssistantRequest("А это можно сделать с несколькими файлами сразу?", language = "ru")
        val answer = knowledge.retrieve(request, listOf("batch edit photos with EXIF removal"))
        assertEquals("exif-removal", answer.references.first().tipId)
        val source = knowledge.documentation(request, answer.references.first(), workflow = true)
        assertTrue(source.tools.any { knowledge.resolveTool(it) is DeleteExifScreen })
        assertTrue(
            source.text.contains(
                services.resources.getStringLocalized(
                    R.string.delete_exif,
                    "ru"
                )
            )
        )
    }

    @Test
    fun completeInstructionsDoNotRepeatTheBaseToolGuide() = runBlocking {
        val request = AssistantRequest("Как скрыть лица?", language = "ru")
        val source = knowledge.retrieve(request, sources = listOf("face-privacy"))
        val documented =
            knowledge.documentation(request, source.references.single(), workflow = true)
        assertEquals(listOf("face-privacy"), documented.references.map { it.tipId })
        assertTrue(
            documented.text.contains(
                services.resources.getStringLocalized(
                    R.string.help_tip_face_privacy_step_1,
                    "ru"
                )
            )
        )
        assertTrue(documented.tools.any { knowledge.resolveTool(it) is DrawScreen })
    }

    @Test
    fun ambiguousRetrievalKeepsTheRequestedOutputAmongItsCandidates() = runBlocking {
        val answer = knowledge.retrieve(
            AssistantRequest("Как сделать PDF с поиском по тексту из сканов?", language = "ru"),
            listOf("create a PDF with OCR text from scanned images"),
            candidateLimit = 3
        )
        assertTrue(answer.references.size in 2..3)
        assertTrue(answer.references.any { it.tipId == "searchable-pdf" })
    }

    @Test
    fun compressionQuestionsFindTheActualToolAndHelpWithoutRequiringASize() = runBlocking {
        val context = AssistantScreenContext(
            selectedUris = listOf(
                "content://media/external/images/media/1",
                "content://media/external/images/media/2"
            )
        )
        listOf(
            "как сжать фото", "Как сжимать фотографии?", "Сожми фотографию", "Сжми фото",
            "Ужать изображение", "Как уменьшить вес фотографии?", "Как уменьшить размер файла?",
            "How can I compress a photo?"
        ).forEach { query ->
            val request = AssistantRequest(query, context)
            val answer = knowledge.retrieve(request, listOf("image file size compression"))
            assertEquals(query, "resize-by-file-size", answer.references.first().tipId)
            assertEquals(query, listOf("resize-by-file-size"), answer.references.map { it.tipId })
            assertEquals(
                query,
                listOf(WeightResizeScreen().simpleName),
                answer.tools.map { it.key })
            val language = if (query.startsWith("How")) "en" else "ru"
            val grounding = knowledge.grounding(request, answer)
            assertTrue(
                grounding,
                grounding.contains(
                    services.resources.getStringLocalized(
                        R.string.by_bytes_resize,
                        language
                    )
                )
            )
        }
    }

    @Test
    fun specificCompressionToolsKeepTheirDocumentedDestination() = runBlocking {
        val lab = knowledge.retrieve(AssistantRequest("Compression Lab"))
        assertTrue(lab.tools.any { it.key == CompressionLabScreen().simpleName })
        listOf("Compression Lab", "Compress PDF", "Сжать PDF").forEach { query ->
            val answer = knowledge.retrieve(AssistantRequest(query))
            assertFalse(query, answer.references.any { it.tipId == "resize-by-file-size" })
            assertFalse(query, answer.tools.any { it.key == WeightResizeScreen().simpleName })
        }
    }

    @Test
    fun explainsActualSettingAndExcludesImageUrisFromGrounding() = runBlocking {
        val setting = Setting.DeleteOriginalsAfterSave
        val uri = "content://media/external/images/media/private_assistant_fixture"
        val request = AssistantRequest(
            "Где находится эта настройка?",
            AssistantScreenContext(
                toolId = WeightResizeScreen().id,
                settingKey = setting.key(),
                selectedUris = listOf(uri),
                parameters = mapOf("maxBytes" to "512000", "privateMetadata" to "PRIVATE_DATA")
            ),
            language = "ru"
        )
        val answer = knowledge.retrieve(request)
        assertTrue(
            knowledge.grounding(request, answer)
                .contains(services.resources.getStringLocalized(setting.title, "ru"))
        )
        val grounding = knowledge.grounding(request, knowledge.retrieve(request))
        assertFalse(grounding.contains(uri))
        assertFalse(grounding.contains("PRIVATE_DATA"))
        assertFalse(grounding.contains("known-tip-id"))
        assertFalse(grounding.contains("\"text\":\"answer\""))
        assertTrue(grounding.contains("512000"))
    }

    @Test
    fun formatFactsRemainAvailableWithRetrievedHelp() = runBlocking {
        val request = AssistantRequest("А какие из них сохраняют прозрачность?", language = "ru")
        val answer = knowledge.retrieve(
            request,
            queries = listOf("Which image formats preserve transparency?")
        )
        AssistantModel.entries.forEach { model ->
            val grounding = knowledge.grounding(request, answer, model)
            assertTrue(grounding, grounding.contains("PNG"))
            assertTrue(grounding, grounding.contains("WEBP"))
            assertFalse(grounding, capabilityLine(grounding, "ru").contains("JPEG"))
        }
    }

    @Test
    fun missingDocumentationDoesNotDiscardCurrentEditingOrSettingContext() {
        listOf(
            AssistantScreenContext(toolId = WeightResizeScreen().id),
            AssistantScreenContext(settingKey = Setting.DeleteOriginalsAfterSave.key()),
            AssistantScreenContext(selectedUris = listOf("content://assistant-test/photo"))
        ).forEach { context ->
            val prompt = knowledge.grounding(
                AssistantRequest("What should I change here?", context),
                AssistantAnswer(text = "")
            )
            assertFalse(prompt, prompt.contains("No matching app information"))
            assertTrue(prompt, prompt.contains("CONTEXT:"))
            assertFalse(prompt, prompt.contains("Что вы хотите сделать с изображением"))
        }
    }

    @Test
    fun groundingKeepsTheSourceFactsForKnownGenerationRequests() = runBlocking {
        AssistantApplicationFixtures.requests.forEach { [name, request] ->
            val facts = when (name) {
                "ru_open_background", "en_open_background" -> listOf(
                    R.string.help_tip_background_remover_description,
                    R.string.help_tip_background_remover_step_1,
                    R.string.help_tip_background_remover_step_2,
                    R.string.help_tip_background_remover_step_3
                )

                "ru_compress_500kb", "ru_compress_question", "en_compress_question" -> listOf(
                    R.string.help_tip_resize_by_file_size_description,
                    R.string.help_tip_resize_by_file_size_step_1,
                    R.string.help_tip_resize_by_file_size_step_2,
                    R.string.help_tip_resize_by_file_size_step_3
                )

                "en_searchable_pdf" -> listOf(
                    R.string.help_tip_searchable_pdf_description,
                    R.string.help_tip_searchable_pdf_step_1,
                    R.string.help_tip_searchable_pdf_step_2,
                    R.string.help_tip_searchable_pdf_step_3
                )

                "en_remove_exif" -> listOf(
                    R.string.help_tip_exif_removal_description,
                    R.string.help_tip_exif_removal_step_1,
                    R.string.help_tip_exif_removal_step_2,
                    R.string.help_tip_exif_removal_step_3
                )

                "ru_background_then_compress" -> listOf(
                    R.string.help_tip_background_remover_description,
                    R.string.help_tip_background_remover_step_1,
                    R.string.help_tip_background_remover_step_2,
                    R.string.help_tip_background_remover_step_3,
                    R.string.help_tip_resize_by_file_size_description,
                    R.string.help_tip_resize_by_file_size_step_1,
                    R.string.help_tip_resize_by_file_size_step_2,
                    R.string.help_tip_resize_by_file_size_step_3
                )

                else -> error("Unknown generation fixture")
            }
            val language = if (name.startsWith("ru_")) "ru" else "en"
            val queries = when (name) {
                "ru_open_background", "en_open_background" -> listOf("remove restore background")
                "ru_compress_500kb", "ru_compress_question", "en_compress_question" -> listOf("image file size compression")
                "en_searchable_pdf" -> listOf("create searchable PDF OCR")
                "en_remove_exif" -> listOf("remove image EXIF metadata")
                "ru_background_then_compress" -> listOf(
                    "remove restore background",
                    "image file size compression"
                )

                else -> error("Unknown generation fixture")
            }
            val sources = if (name == "en_searchable_pdf") listOf("searchable-pdf") else emptyList()
            val grounding =
                knowledge.grounding(
                    request.copy(language = language),
                    knowledge.retrieve(request, queries, sources)
                )
            facts.forEach { resource ->
                val text = services.resources.getStringLocalized(resource, language)
                assertTrue("$name omitted source facts: $text", grounding.contains(text))
            }
        }
    }

    @Test
    fun groundingDoesNotPrefillEveryRelatedTipForASingleTool() = runBlocking {
        val request = AssistantRequest("Открой удаление фона.")
        val retrieved = knowledge.retrieve(request, listOf("remove restore background"))
        val grounding = knowledge.grounding(request, retrieved)
        assertEquals(listOf("background-remover"), retrieved.references.map { it.tipId })
        assertEquals(listOf(EraseBackgroundScreen().simpleName), retrieved.tools.map { it.key })
        assertTrue(grounding, grounding.length < 2500)
        assertTrue(
            grounding,
            grounding.contains(
                services.resources.getStringLocalized(
                    EraseBackgroundScreen().title,
                    "ru"
                )
            )
        )
        retrieved.references.drop(1).forEach { reference ->
            assertFalse(grounding, grounding.contains(reference.title))
        }
    }

    @Test
    fun groundingNamesActualToolsWithoutPromisingActionButtons() = runBlocking {
        listOf(
            "как сжать фото" to "ru",
            "How can I compress a photo?" to "en"
        ).forEach { [query, language] ->
            val request = AssistantRequest(query, language = language)
            val answer = knowledge.retrieve(request, listOf("image file size compression"))
            val grounding = knowledge.grounding(request, answer)
            val title = services.resources.getStringLocalized(R.string.by_bytes_resize, language)
            assertEquals(query, knowledge.userPrompt(request, answer))
            assertTrue(grounding, grounding.contains("Tool: $title"))
            assertFalse(grounding, grounding.contains("Available action"))
            assertFalse(grounding, grounding.contains("buttons"))
            assertFalse(grounding, grounding.contains("open_tool"))
        }
    }

    @Test
    fun everyCatalogToolIsDiscoverableInBothLanguagesIncludingCollidingIds() = runBlocking {
        val catalog = Screen.typedEntries.flatMap { it.entries }
            .plus(PdfToolsScreen.options)
            .plus(VideoToolsScreen.options)
            .plus(SvgToolsScreen.options)
            .distinctBy { it.simpleName }
        val failures = mutableListOf<String>()
        listOf("en", "ru").forEach { language ->
            catalog.forEach { screen ->
                val title = services.resources.getStringLocalized(screen.title, language)
                val answer = knowledge.retrieve(AssistantRequest(title, language = language))
                val destinations = answer.tools.mapNotNull(knowledge::resolveTool)
                if (destinations.none { it.simpleName == screen.simpleName }) {
                    failures.add("$language/$title (${screen.simpleName}): ${destinations.map { it.simpleName }}")
                }
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun videoGuidesOpenTheirOwnToolFromLocalizedTitles() = runBlocking {
        val screens = VideoToolsScreen.options + VideoToolsScreen
        val tips = services.helpRepository.tips.filter { it.id.startsWith("video-") }
        assertEquals(screens.size, tips.size)
        for (screen in screens) {
            val tip = tips.single { it.deepLink == screen }
            assertEquals(tip, services.helpRepository.getTip(tip.id))
            assertEquals(screen.title, tip.title)
            for (language in listOf("en", "ru")) {
                val title = services.resources.getStringLocalized(tip.title, language)
                val answer = knowledge.retrieve(
                    request = AssistantRequest(
                        query = title,
                        language = language
                    )
                )
                val tool = answer.tools.firstOrNull { it.helpTipId == tip.id }
                assertEquals(title, screen, tool?.let(knowledge::resolveTool))
                assertTrue(title, answer.references.any { it.tipId == tip.id })
            }
        }
    }

    @Test
    fun videoSearchMatchesLocalizedControls() {
        val filters = VideoToolsScreen.Filters()
        val controls = listOf(
            VideoToolsScreen.Trim() to R.string.video_fast_trim,
            VideoToolsScreen.Merge() to R.string.video_transition_duration,
            VideoToolsScreen.DualCrop() to R.string.vertical,
            VideoToolsScreen.DualCrop() to R.string.horizontal,
            VideoToolsScreen.Repair() to R.string.video_repair_reference,
            VideoToolsScreen.Overlay() to R.string.video_sticker,
            VideoToolsScreen.Visualizer() to R.string.video_radial_spectrum,
            filters to R.string.video_chroma_key,
            filters to R.string.video_filter_deinterlace,
            filters to R.string.video_filter_temporal_denoise,
            filters to R.string.cube_lut
        )
        for ([screen, control] in controls) {
            val english = services.resources.getStringLocalized(control, "en")
            assertTrue(english, screen.matchesSearchQuery(english))
            for (language in listOf("ru", "es", "ja")) {
                val query = services.resources.getStringLocalized(control, language)
                val text = screen.searchText(
                    resolveString = { services.resources.getStringLocalized(it, language) }
                )
                assertTrue(query, text.contains(query))
            }
        }
        assertTrue(filters.matchesSearchQuery("denoise VIDEO"))
        assertFalse(FilterScreen().matchesSearchQuery("temporal denoise video"))
    }

    @Test
    fun namedFiltersKeepVideoAndPhotoDestinationsSeparate() = runBlocking {
        val video = VideoToolsScreen.Filters()
        val photo = FilterScreen(type = FilterScreen.Type.Basic(filterKey = "contrast"))
        val queries = listOf(
            Triple("en", "How do I add a contrast filter to my video?", video),
            Triple("ru", "Как добавить фильтр «Контраст» на видео?", video),
            Triple("es", "¿Cómo uso los filtros de vídeo?", video),
            Triple("en", "How do I add a contrast filter to my photo?", photo),
            Triple("ru", "Как добавить фильтр «Контраст» на фото?", photo)
        )
        for ([language, query, destination] in queries) {
            val answer = knowledge.retrieve(
                request = AssistantRequest(
                    query = query,
                    language = language
                )
            )
            assertEquals(query, listOf(destination), answer.tools.map(knowledge::resolveTool))
            assertTrue(query, answer.references.isNotEmpty())
            for (reference in answer.references) {
                assertEquals(
                    query,
                    destination,
                    services.helpRepository.getTip(reference.tipId)?.deepLink
                )
            }
        }
    }

    @Test
    fun everyAvailableSettingHasAStableLinkAndCatalogTitle() = runBlocking {
        val settings = SettingsGroup.entries.flatMap { it.settingsList }.distinct()
        val failures = mutableListOf<String>()
        listOf("en", "ru").forEach { language ->
            settings.forEach { setting ->
                val title = services.resources.getStringLocalized(setting.title, language)
                val answer = knowledge.retrieve(AssistantRequest(title, language = language))
                if (answer.settings.none { it.key == setting.key() }) {
                    failures.add("$language/$title (${setting.key()}): ${answer.settings.map { it.key }}")
                }
                assertTrue(
                    title,
                    answer.settings.any { it.key == setting.key() && it.title == title })
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun preciseSettingNamesAreNotReplacedByShorterTitles() = runBlocking {
        listOf("Cache limit", "Where is Cache limit?", "Лимит кэша").forEach { query ->
            val answer = knowledge.retrieve(AssistantRequest(query))
            assertEquals(
                "$query; language=${knowledge.detectLanguage(AssistantRequest(query))}; settings=${answer.settings}",
                Setting.CacheAutoClearLimit.key(),
                answer.settings.firstOrNull()?.key
            )
        }
        listOf("Where can I change the language?", "Где изменить язык?").forEach { query ->
            val answer = knowledge.retrieve(AssistantRequest(query))
            assertEquals(query, Setting.ChangeLanguage.key(), answer.settings.firstOrNull()?.key)
        }
    }

    @Test
    fun naturalToggleQuestionsFindTheOriginalFileDeletionSetting() = runBlocking {
        val setting = Setting.DeleteOriginalsAfterSave
        listOf(
            "Где выключить удаление оригиналов после сохранения?" to "ru",
            "Как отключить удаление исходных файлов после сохранения?" to "ru",
            "Where can I turn off deleting original files after saving?" to "en",
            "How do I disable deleting original files after saving?" to "en"
        ).forEach { [query, language] ->
            val request = AssistantRequest(query, language = language)
            val answer = knowledge.retrieve(request)
            assertEquals(query, listOf(setting.key()), answer.settings.map { it.key })
            assertTrue(query, answer.tools.isEmpty())
            val prompt = knowledge.grounding(request, answer)
            assertTrue(
                prompt,
                prompt.contains(services.resources.getStringLocalized(setting.title, language))
            )
            assertTrue(
                prompt,
                prompt.contains(
                    services.resources.getStringLocalized(
                        checkNotNull(setting.subtitle),
                        language
                    )
                )
            )
            val path = listOf(R.string.settings, R.string.folder, setting.title)
                .joinToString(" > ") { services.resources.getStringLocalized(it, language) }
            assertTrue(prompt, prompt.contains(path))
            assertTrue(prompt, prompt.contains("Current and default values are unknown"))
            assertTrue(knowledge.userPrompt(request, answer).startsWith(query))
        }
    }

    @Test
    fun documentedModesRetainTheirActualDestinationAndTitle() = runBlocking {
        val request = AssistantRequest("Create a searchable PDF with OCR")
        val answer = knowledge.retrieve(request, sources = listOf("searchable-pdf"))
        val tool = answer.tools.first { it.key == RecognizeTextScreen().simpleName }
        val destination =
            services.helpRepository.getTip(checkNotNull(tool.helpTipId))?.deepLink as RecognizeTextScreen
        assertTrue(destination.type is RecognizeTextScreen.Type.WriteToSearchablePdf)
        assertEquals(
            services.resources.getStringLocalized(
                checkNotNull(destination.type).title,
                "en"
            ), tool.title
        )
    }

    @Test
    fun helpForServiceScreensUsesTheDocumentTitleInGrounding() {
        listOf(
            "choose-tool" to MainScreen,
            "logs-feedback" to AppLogsScreen
        ).forEach { [id, screen] ->
            val tip = checkNotNull(services.helpRepository.getTip(id))
            assertEquals(screen, tip.deepLink)
            val page = tip.pages.first()
            val title = services.resources.getStringLocalized(tip.title, "en")
            val description = services.resources.getStringLocalized(page.description, "en")
            val answer = AssistantAnswer(
                text = "",
                references = listOf(
                    AssistantReference(
                        title = title,
                        text = services.resources.getStringLocalized(
                            page.title,
                            "en"
                        ) + "\n\n" + description,
                        tipId = id,
                        categoryKey = tip.category.key
                    )
                )
            )
            val prompt = knowledge.grounding(AssistantRequest(title, language = "en"), answer)
            assertTrue(prompt, prompt.contains("Help:\n$title\n"))
            assertTrue(prompt, prompt.contains(description))
        }
    }

    @Test
    fun photoOnlyRequestsReceiveUsefulEditsWithoutPretendingToSeePixels() = runBlocking {
        val request = AssistantRequest(
            "",
            AssistantScreenContext(
                selectedUris = listOf("content://media/private-photo"),
                parameters = mapOf("selectedImageInfo" to "1: 4000×3000px, image/jpeg, 4.2 MB")
            )
        )
        val answer = knowledge.retrieve(request)
        assertTrue(answer.tools.toString(), answer.tools.any { it.key == CropScreen().simpleName })
        assertTrue(
            answer.tools.toString(),
            answer.tools.any { it.key == WeightResizeScreen().simpleName })
        AssistantModel.entries.forEach { model ->
            val prompt = knowledge.grounding(request, answer, model)
            assertTrue(prompt, prompt.contains("4000×3000px"))
            assertTrue(prompt, prompt.contains("not image pixels"))
            assertTrue(prompt, answer.tools.all { prompt.contains(it.title) })
            assertFalse(prompt, prompt.contains("content://"))
        }
    }

    @Test
    fun visionGroundingUsesPixelsOnlyWhenAnImageWasPrepared() = runBlocking {
        val request = AssistantRequest(
            "Придумай подпись к фото",
            AssistantScreenContext(selectedUris = listOf("content://private/photo"))
        )
        val answer = knowledge.retrieve(request)
        AssistantModel.entries.filter { it.supportsVision }.forEach { model ->
            val prompt = knowledge.grounding(request, answer, model, hasImage = true)
            assertTrue(prompt, prompt.contains("visible details"))
            assertTrue(prompt, prompt.contains("Earlier attachments are"))
            assertFalse(prompt, prompt.contains("not image pixels"))
            assertFalse(
                prompt,
                prompt.contains("Name the matching ImageToolbox tool or setting first")
            )
            assertFalse(prompt, prompt.contains("content://private/photo"))
            val withoutImage = knowledge.grounding(request, answer, model)
            assertTrue(withoutImage, withoutImage.contains("not image pixels"))
        }
        val textOnly = knowledge.grounding(request, answer, AssistantModel.Lite, hasImage = true)
        assertTrue(textOnly, textOnly.contains("not image pixels"))
    }

    @Test
    fun visionPhotoPromptStillProvidesActualEditingTools() = runBlocking {
        listOf("en", "ru").forEach { language ->
            val request = AssistantRequest(
                query = "",
                context = AssistantScreenContext(selectedUris = listOf("content://private/photo")),
                language = language
            )
            val answer = knowledge.retrieve(request)
            assertTrue(answer.tools.any { it.key == CropScreen().simpleName })
            assertTrue(answer.tools.any { it.key == SingleEditScreen().simpleName })
            assertEquals(request.query, knowledge.userPrompt(request, answer))
        }
    }

    @Test
    fun fileOnlyRequestsSuggestToolsForTheMeasuredMimeType() = runBlocking {
        listOf(
            "application/pdf" to listOf(
                PdfToolsScreen.Compress(),
                PdfToolsScreen.ExtractPages(),
                PdfToolsScreen.Metadata()
            ),
            "audio/mpeg" to listOf(AudioCoverExtractorScreen()),
            "application/zip" to listOf(ArchiveToolsScreen())
        ).forEach { [mime, expected] ->
            listOf("en", "ru").forEach { language ->
                val request = AssistantRequest(
                    query = "",
                    context = AssistantScreenContext(
                        selectedUris = listOf("content://media/private-file"),
                        parameters = mapOf("selectedImageInfo" to "1: $mime, 4000000 bytes")
                    ),
                    language = language
                )
                val answer = knowledge.retrieve(request)
                assertEquals(
                    mime,
                    expected.map { it.simpleName }.toSet(),
                    answer.tools.map { it.key }.toSet()
                )
                val prompt = knowledge.grounding(request, answer)
                assertTrue(prompt, prompt.contains("Files: 1"))
                assertFalse(
                    prompt,
                    Regex("^Images:", RegexOption.MULTILINE).containsMatchIn(prompt)
                )
                assertFalse(prompt, prompt.contains("content://"))
            }
        }
    }

    @Test
    fun detailedHelpPagesMatchRealControlsWithoutAddingCatalogCards() {
        listOf(
            "depth-effects",
            "pdf-compression",
            "pdf-annotation-cleanup",
            "metadata-editing",
            "cache-cleanup"
        )
            .forEach { id ->
                val tip = checkNotNull(services.helpRepository.getTip(id))
                assertEquals(id, 3, tip.pages.first().steps.size)
                assertTrue(id, tip.deepLink != null)
            }
        val summaries = services.helpRepository.tips.filter { tip ->
            tip.pages.all { it.steps.isEmpty() && it.description == tip.subtitle }
        }
        assertTrue(summaries.map { it.id }.toString(), summaries.isEmpty())
        val report = JSONObject()
            .put(
                "detailedTips",
                services.helpRepository.tips.count { tip -> tip.pages.any { it.steps.isNotEmpty() } })
            .put("newDetailedTips", 5)
            .put("catalogToolSummaries", summaries.count { it.deepLink !is SettingsScreen })
            .put("catalogSettingSummaries", summaries.count { it.deepLink is SettingsScreen })
        File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "assistant-knowledge-coverage.json"
        )
            .writeText(report.toString(2))
    }

    @Test
    fun aiHelpDescribesAllAssistantModelsAndRecentFunctions() {
        val models = checkNotNull(services.helpRepository.getTip("assistant-models"))
        val guides = listOf(
            "assistant-workflow", "assistant-models", "assistant-images", "assistant-downloads",
            "ai-upscaling", "ai-cleanup", "ai-colorization", "ai-face-restoration", "ai-dehaze",
            "ai-document-cleanup", "ai-style-transfer", "ai-detection", "ai-background-models",
            "ai-inpainting",
            "ai-diffusion",
            "ai-ocr",
            "ai-gallery",
            "depth-effects",
            "ai-parameters"
        ).map { checkNotNull(services.helpRepository.getTip(it)) }
        listOf("en", "ru").forEach { language ->
            fun text(ids: List<Int>) = ids.joinToString(" ") {
                services.resources.getStringLocalized(it, language)
            }

            val modelText = text(models.pages.flatMap { listOf(it.description) + it.steps })
            AssistantModel.entries.forEach { model ->
                assertTrue("$language: ${model.displayName}", modelText.contains(model.displayName))
            }
            val content =
                text(guides.flatMap { it.pages }.flatMap { listOf(it.description) + it.steps })
            listOf(
                "GFPGAN", "DehazeFormer-T", "DocShadow", "UVDOC", "LaMa", "DDColor",
                "SCUNet", "FBCNN", "MicroAST", "AesFA", "VGG19", "Depth Anything 3", "Mirage",
                "PaddleOCR v6", "RealVis 5.1", "epiCRealism", "DreamShaper 8", "Anything V5"
            ).forEach { name -> assertTrue("$language: $name", content.contains(name)) }
            guides.forEach { guide ->
                assertEquals(guide.id, "ai-tools", guide.category.key)
                assertTrue(guide.id, guide.deepLink != null)
                guide.pages.forEach { page ->
                    assertTrue(guide.id, page.steps.isNotEmpty())
                    assertTrue(
                        guide.id,
                        text(listOf(page.title, page.description) + page.steps).isNotBlank()
                    )
                }
            }
        }
    }

    @Test
    fun assistantFindsGuidesForItsModelsAndRecentAiTools() = runBlocking {
        listOf(
            Triple("Which Assistant model uses Qwen3.5 9B?", "assistant-models", "en"),
            Triple("Как восстановить лицо через GFPGAN?", "ai-face-restoration", "ru"),
            Triple("How do I remove haze with DehazeFormer-T?", "ai-dehaze", "en"),
            Triple("Как убрать тени с документа через DocShadow?", "ai-document-cleanup", "ru"),
            Triple("How do I use VGG19 style transfer?", "ai-style-transfer", "en")
        ).forEach { [query, tipId, language] ->
            val answer = knowledge.retrieve(AssistantRequest(query, language = language))
            assertTrue(
                "$query: ${answer.references.map { it.tipId }}",
                answer.references.any { it.tipId == tipId }
            )
        }
    }

    @Test
    fun newerToolsRetrieveTheirDocumentedControls() = runBlocking {
        listOf(
            Triple("How do I create a depth mask?", "create depth mask", "depth-effects"),
            Triple(
                "How do I remove links from a PDF?",
                "remove PDF links",
                "pdf-annotation-cleanup"
            ),
            Triple(
                "Как изменить отдельный тег EXIF?",
                "edit individual EXIF tag",
                "metadata-editing"
            )
        ).forEach { [query, goal, tipId] ->
            val answer = knowledge.retrieve(AssistantRequest(query), queries = listOf(goal))
            assertTrue(
                "$query: ${answer.references.map { it.tipId }}",
                answer.references.any { it.tipId == tipId })
        }
    }

    @Test
    fun everyToolModeAndSettingHasSubstantiveLinkedHelp() {
        val catalog = Screen.typedEntries.flatMap { it.entries }
            .plus(PdfToolsScreen.options)
            .plus(VideoToolsScreen.options)
            .plus(SvgToolsScreen.options)
            .plus(listOf(AssistantScreen(), UsageStatisticsScreen, LibrariesInfoScreen))
            .distinctBy { it.simpleName }
        val modes = FilterScreen.Type.entries.map { FilterScreen(it) } +
                RecognizeTextScreen.Type.entries.map { RecognizeTextScreen(it) } +
                GifToolsScreen.Type.entries.map { GifToolsScreen(it) } +
                ApngToolsScreen.Type.entries.map { ApngToolsScreen(it) } +
                WebpToolsScreen.Type.entries.map { WebpToolsScreen(it) } +
                TiffToolsScreen.Type.entries.map { TiffToolsScreen(it) } +
                JxlToolsScreen.Type.entries.map { JxlToolsScreen(it) }
        val settings = SettingsGroup.entries.flatMap { it.settingsList }.distinct()
        val tips = services.helpRepository.tips.filter { tip ->
            tip.pages.any { page ->
                page.steps.isNotEmpty() &&
                        listOf("ru", "en").all { language ->
                            (listOf(page.description) + page.steps).all {
                                services.resources.getStringLocalized(it, language).isNotBlank()
                            }
                        }
            }
        }
        val missingTools = catalog.filter { screen ->
            tips.none { it.deepLink?.simpleName == screen.simpleName }
        }.map { it.simpleName }
        val missingModes = modes.filter { screen -> tips.none { it.deepLink == screen } }
            .map { it.toString() }
        val missingSettings = settings.filter { setting ->
            tips.none { (it.deepLink as? SettingsScreen)?.targetSetting == setting }
        }.map { it.key() }
        val report = JSONObject()
            .put("detailedTips", tips.size)
            .put("catalogTools", catalog.size)
            .put("toolModes", modes.size)
            .put("settings", settings.size)
            .put("missingTools", JSONArray(missingTools))
            .put("missingModes", JSONArray(missingModes))
            .put("missingSettings", JSONArray(missingSettings))
        File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "assistant-linked-help-coverage.json"
        ).writeText(report.toString(2))
        assertTrue(
            report.toString(2),
            missingTools.isEmpty() && missingModes.isEmpty() && missingSettings.isEmpty()
        )
    }

    @Test
    fun practicalQuestionsRetrieveDocumentedToolsAndSettings() = runBlocking {
        val toolQuestions = listOf(
            Triple("Как сделать GIF из фото?", "images to GIF animation", GifToolsScreen()),
            Triple(
                "How do I make a GIF from photos?",
                "images to GIF animation",
                GifToolsScreen()
            ),
            Triple("Зачем Flatten PDF?", "Flatten PDF", PdfToolsScreen.Flatten()),
            Triple("Why should I flatten a PDF?", "Flatten PDF", PdfToolsScreen.Flatten()),
            Triple(
                "Как рассчитать контрольную сумму файла?",
                "calculate file checksum",
                ChecksumToolsScreen()
            ),
            Triple(
                "How do I compare file checksums?",
                "compare file checksums",
                ChecksumToolsScreen()
            )
        )
        val settingQuestions = listOf(
            "Можно сохранить дату при очистке EXIF?" to Setting.KeepDateTime,
            "Can I keep dates when clearing EXIF?" to Setting.KeepDateTime,
            "Почему неактивен лимит кэша?" to Setting.CacheAutoClearLimit,
            "Why is the cache limit disabled?" to Setting.CacheAutoClearLimit
        )
        val failures = mutableListOf<String>()
        toolQuestions.forEach { [query, goal, screen] ->
            val answer = knowledge.retrieve(AssistantRequest(query), queries = listOf(goal))
            if (answer.tools.none { it.key == screen.simpleName } || answer.references.none {
                    services.helpRepository.getTip(it.tipId)?.deepLink?.simpleName == screen.simpleName
                }) {
                failures.add("$query: ${answer.tools}, ${answer.references.map { it.tipId }}")
            }
        }
        settingQuestions.forEach { [query, setting] ->
            val request = AssistantRequest(query)
            val sources = services.helpRepository.tips.filter {
                (it.deepLink as? SettingsScreen)?.targetSetting == setting
            }.take(1).map { it.id }
            val answer = knowledge.retrieve(request, sources = sources)
            if (answer.settings.none { it.key == setting.key() } || answer.references.none {
                    (services.helpRepository.getTip(it.tipId)?.deepLink as? SettingsScreen)?.targetSetting == setting
                }) {
                failures.add("$query: ${answer.settings}, ${answer.references.map { it.tipId }}")
            }
            val prompt = knowledge.grounding(request, answer)
            if ("Help:" !in prompt) failures.add("$query: no documented instructions in grounding")
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun animationCreationAndFrameExtractionUseTheirOwnDocumentedModes() = runBlocking {
        listOf(
            Triple(
                "Из фоток сделать анимашку",
                "convert image sequence to GIF animation",
                "gif-from-images"
            ),
            Triple(
                "Create a GIF animation from several images",
                "images to GIF animation",
                "gif-from-images"
            ),
            Triple(
                "Extract frames from a GIF",
                "GIF to images extract frames",
                "gif-extract-frames"
            )
        ).forEach { [question, query, expected] ->
            val request = AssistantRequest(question)
            val answer = knowledge.retrieve(request, queries = listOf(query))
            assertEquals(question, expected, answer.references.firstOrNull()?.tipId)
            val documented =
                knowledge.documentation(request, answer.references.first(), workflow = true)
            assertEquals(question, expected, documented.references.first().tipId)
            assertTrue(documented.text.startsWith("### "))
            assertTrue(documented.references.first().text.contains("\n\n1. "))
        }
    }

    @Test
    fun followUpQuestionsStayInTheCurrentDocumentedMode() = runBlocking {
        listOf("ru", "en").forEach { language ->
            listOf(
                Triple(
                    GifToolsScreen(GifToolsScreen.Type.ImageToGif()),
                    GifToolsScreen.Type.ImageToGif().title,
                    if (language == "ru") "Как поменять задержку между кадрами?" else "How do I change the delay between frames?"
                ),
                Triple(
                    RecognizeTextScreen(RecognizeTextScreen.Type.WriteToSearchablePdf()),
                    RecognizeTextScreen.Type.WriteToSearchablePdf().title,
                    if (language == "ru") "Как выбрать язык распознавания?" else "How do I choose the recognition language?"
                )
            ).forEach { [screen, modeTitle, query] ->
                val mode = services.resources.getStringLocalized(modeTitle, language)
                val request = AssistantRequest(
                    query,
                    AssistantScreenContext(
                        toolId = screen.id,
                        parameters = mapOf("toolKey" to screen.simpleName, "mode" to mode)
                    ),
                    language
                )
                val answer = knowledge.retrieve(request)
                val linkedModes =
                    answer.references.map { services.helpRepository.getTip(it.tipId)?.deepLink }
                assertTrue("$query: $linkedModes", linkedModes.any { it == screen })
                assertTrue(query, answer.settings.isEmpty())
                assertTrue(query, answer.tools.all { it.key == screen.simpleName })
                assertTrue(query, knowledge.grounding(request, answer).contains(mode))
            }
        }
    }

    @Test
    fun aCurrentToolDoesNotHideExplicitApplicationSettings() = runBlocking {
        val screen = GifToolsScreen(GifToolsScreen.Type.ImageToGif())
        val context = AssistantScreenContext(
            toolId = screen.id,
            parameters = mapOf(
                "toolKey" to screen.simpleName,
                "mode" to services.resources.getStringLocalized(
                    GifToolsScreen.Type.ImageToGif().title,
                    "en"
                )
            )
        )
        listOf(
            Triple(
                "Где выключить удаление оригиналов после сохранения?",
                "delete originals after save",
                Setting.DeleteOriginalsAfterSave
            ),
            Triple(
                "How do I clear cache automatically when too large?",
                "automatic cache clearing",
                Setting.AutoCacheClear
            )
        ).forEach { [query, goal, setting] ->
            val answer =
                knowledge.retrieve(AssistantRequest(query, context), queries = listOf(goal))
            assertTrue("$query: $answer", answer.settings.any { it.key == setting.key() })
            assertTrue("$query: $answer", answer.tools.none { it.key == screen.simpleName })
            if (setting == Setting.AutoCacheClear) {
                assertTrue(query, answer.references.any { it.text.contains("Cache limit") })
            }
        }
    }

    @Test
    fun recordsColdAndWarmRetrievalForTheInstalledHelpCorpus() = runBlocking {
        if (InstrumentationRegistry.getArguments().getString("exportCorpus") == "true") {
            val corpus = JSONObject()
            listOf("en", "ru", "fr").forEach { language ->
                fun string(id: Int) = services.resources.getStringLocalized(id, language)
                corpus.put(language, JSONArray().apply {
                    services.helpRepository.tips.forEach { tip ->
                        val screen = tip.deepLink
                        val setting = (screen as? SettingsScreen)?.targetSetting
                        val destinationResources =
                            if (setting != null) listOfNotNull(setting.title, setting.subtitle)
                            else listOfNotNull(
                                screen?.title?.takeIf { it != 0 },
                                screen?.subtitle?.takeIf { it != 0 })
                        tip.pages.forEach { page ->
                            val titles = listOf(tip.title, page.title) + listOfNotNull(
                                setting?.title ?: screen?.title?.takeIf { it != 0 })
                            put(
                                JSONObject().put("id", tip.id).put("destination", screen.toString())
                                    .put(
                                        "title",
                                        titles.map(::string).distinct().joinToString("\n")
                                    )
                                    .put(
                                        "text",
                                        (listOf(
                                            tip.title,
                                            tip.subtitle,
                                            page.title,
                                            page.description
                                        ) + page.steps + destinationResources).joinToString(
                                            " ",
                                            transform = ::string
                                        )
                                    )
                            )
                        }
                    }
                })
            }
            File(
                InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
                "assistant-search-corpus.json"
            ).writeText(corpus.toString())
        }
        val report = JSONArray()
        listOf("ru", "en").forEach { language ->
            val instance = services.knowledge
            val request = AssistantRequest(
                if (language == "ru") "Как сделать GIF из фото?" else "How do I make a GIF from photos?",
                language = language
            )
            val cold = measureNanoTime { instance.retrieve(request) } / 1_000_000.0
            val warm = List(5) { measureNanoTime { instance.retrieve(request) } / 1_000_000.0 }
            val answer = instance.retrieve(request)
            assertTrue(answer.toString(), answer.references.isNotEmpty())
            report.put(
                JSONObject()
                    .put("language", language)
                    .put("tips", services.helpRepository.tips.size)
                    .put("coldMs", cold)
                    .put("warmMs", JSONArray(warm))
                    .put("promptCharacters", knowledge.grounding(request, answer).length)
            )
        }
        File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "assistant-help-retrieval-timing.json"
        ).writeText(report.toString(2))
    }

    @Test
    fun disablingShadowsFindsTheActualAppearanceSwitches() = runBlocking {
        val shadows = setOf(
            Setting.ContainerShadows, Setting.AppBarShadows, Setting.SliderShadows,
            Setting.SwitchShadows, Setting.FABShadows, Setting.ButtonShadows
        ).map { it.key() }
        listOf("Как выключить тени?", "How do I turn off shadows?").forEach { query ->
            val answer = knowledge.retrieve(AssistantRequest(query))
            assertTrue("$query: $answer", answer.settings.isNotEmpty())
            assertTrue("$query: $answer", answer.settings.all { it.key in shadows })
            assertTrue("$query: $answer", answer.references.isNotEmpty())
            assertTrue("$query: $answer", answer.tools.isEmpty())
        }
    }

    @Test
    fun photoOpacityUsesTheDocumentedFilterInsteadOfAnApplicationSetting() = runBlocking {
        listOf(
            "ru" to "Как изменить прозрачность у фото?",
            "en" to "How do I change a photo's opacity?"
        ).forEach { [language, query] ->
            val request = AssistantRequest(query, language = language)
            val answer = knowledge.retrieve(request)
            assertTrue("$query: $answer", answer.settings.isEmpty())
            assertTrue("$query: $answer", answer.references.any {
                services.helpRepository.getTip(it.tipId)?.deepLink ==
                        FilterScreen(FilterScreen.Type.Basic(filterKey = "opacity"))
            })
            assertTrue("$query: $answer", answer.tools.any {
                knowledge.resolveTool(it) == FilterScreen(FilterScreen.Type.Basic(filterKey = "opacity"))
            })
            val prompt = knowledge.grounding(request, answer)
            assertTrue(
                query,
                prompt.contains(services.resources.getStringLocalized(R.string.opacity, language))
            )
        }
    }

    @Test
    fun resolvingAFilterKeepsTheSelectionAndFilterKey() = runBlocking {
        val tool = AssistantTool("Filter", "Opacity", "", filterKey = "opacity")
        val uris = listOf("file:///first.png", "file:///second.jpg")
        assertEquals(
            FilterScreen(FilterScreen.Type.Basic(uris.map { it.toUri() }, tool.filterKey)),
            knowledge.resolveTool(tool, uris)
        )
        assertEquals(knowledge.resolveTool(tool), knowledge.resolveTool(tool, emptyList()))
    }

    @Test
    fun namedFiltersResolveToValidatedConfiguredTools() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val filters = UiFilter.groups.flatMap { it.filters(canAddTemplates = true) }
            .filter {
                context.resources.getResourceEntryName(it.title) in setOf(
                    "opacity",
                    "contrast",
                    "brightness"
                )
            }
        assertTrue(filters.toString(), filters.size >= 3)
        listOf("ru", "en").forEach { language ->
            filters.forEach { filter ->
                val title = services.resources.getStringLocalized(filter.title, language)
                val key = context.resources.getResourceEntryName(filter.title)
                val query =
                    if (language == "ru") "Добавить фильтр $title" else "Add the $title filter"
                val answer = knowledge.retrieve(AssistantRequest(query, language = language))
                val tool = answer.tools.firstOrNull { it.filterKey == key }
                assertTrue("$query: $answer", tool != null)
                assertEquals(
                    FilterScreen(FilterScreen.Type.Basic(filterKey = key)),
                    knowledge.resolveTool(checkNotNull(tool))
                )
                assertTrue("$query: $answer", answer.references.isNotEmpty())
                assertTrue("$query: $answer", answer.references.all {
                    services.helpRepository.getTip(it.tipId)?.deepLink ==
                            FilterScreen(FilterScreen.Type.Basic(filterKey = key))
                })
                assertTrue(
                    query,
                    knowledge.grounding(AssistantRequest(query, language = language), answer)
                        .contains("Tool: $title")
                )
            }
        }
        assertEquals(
            null,
            knowledge.resolveTool(
                AssistantTool(
                    "Filter",
                    "Unknown",
                    "",
                    filterKey = "made_up_filter"
                )
            )
        )
    }

    @Test
    fun everyTextureHasLocalizedControlsAndOpensItsPreset() {
        val repository = services.helpRepository
        val category = checkNotNull(repository.getCategory("textures"))
        val cards = repository.getTipsForCategory(category)
        assertEquals(TextureFilterType.entries.size, cards.size)
        val descriptions = listOf("en", "ru").associateWith { mutableSetOf<String>() }
        TextureFilterType.entries.forEach { type ->
            val card = checkNotNull(repository.getTip("texture-${type.name}"))
            assertEquals(category, card.category)
            assertEquals(type.titleRes(), card.title)
            assertEquals(TextureGenerationScreen(preset = type.name), card.deepLink)
            val controls = card.searchKeywords
            assertEquals(type.parameterTitles(), controls)
            assertTrue(type.name, controls.isNotEmpty())
            val page = card.pages.single()
            val ids = controls + listOf(card.title, card.subtitle, page.description) + page.steps
            descriptions.forEach { (language, seen) ->
                val description = services.resources.getStringLocalized(page.description, language)
                assertTrue(
                    "Duplicate texture description for $type/$language",
                    seen.add(description)
                )
                ids.forEach {
                    assertTrue(
                        "$type/$language/$it",
                        services.resources.getStringLocalized(it, language).isNotBlank()
                    )
                }
            }
        }
    }

    @Test
    fun everyNeuralModelHasItsOwnHelpCard() {
        val repository = services.helpRepository
        val category = checkNotNull(repository.getCategory("ai-models"))
        val tips = repository.getTipsForCategory(category)
        assertEquals(tips.size, tips.distinctBy { it.id }.size)
        NeuralModel.entries.forEach { model ->
            val tip = checkNotNull(repository.getTip("model-${model.name}"))
            assertEquals(category, tip.category)
            assertEquals(model.title, tip.titleOverride)
            assertEquals(model.description, tip.pages.single().description)
            assertEquals(AiToolsScreen(), tip.deepLink)
        }
    }

    @Test
    fun modelsOutsideAiToolsHaveCardsInTheirOwnTools() {
        val repository = services.helpRepository
        val category = checkNotNull(repository.getCategory("ai-models"))
        val tips = repository.getTipsForCategory(category)
        val ocr = RecognizeTextScreen(type = RecognizeTextScreen.Type.Extraction())
        val models = buildMap {
            put("LaMa", DrawScreen())
            put("ALIKED", ImageStitchingScreen())
            put("LightGlue", ImageStitchingScreen())
            put("MobileSAM", EraseBackgroundScreen())
            put("ViTMatte", EraseBackgroundScreen())
            put("LPIPS", CompareScreen())
            put("RIFE", GifToolsScreen(type = GifToolsScreen.Type.ImageToGif()))
            put("UltraFace", DrawScreen())
            put("YuNet", DrawScreen())
            put("ArcFace", GalleryScreen)
            put("CLIP", GalleryScreen)
            put("DistilBERT", GalleryScreen)
            put("PP-OCRv5", GalleryScreen)
            put("script-line", GalleryScreen)
            put("Pix2Text", ocr)
            put("Tesseract", ocr)
            AssistantModel.entries.forEach { put(it.displayName, AssistantScreen()) }
        }
        models.forEach { [name, screen] ->
            val tip = tips.single { it.titleOverride?.contains(name, ignoreCase = true) == true }
            assertEquals(name, screen, tip.deepLink)
        }
        PaddleOCR.Model.entries.forEach { variant ->
            val tip = tips.single { it.id == "model-PaddleOCR-${variant.name}" }
            assertTrue(tip.titleOverride.orEmpty().contains(variant.title))
            assertEquals(ocr, tip.deepLink)
        }
    }

    @Test
    fun everyFilterHasLocalizedHelpForItsConfiguredDestination() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val filters = UiFilter.groups.flatMap { it.filters(canAddTemplates = true) }
            .associateBy { context.resources.getResourceEntryName(it.title) }
        filters.forEach { [key, filter] ->
            val tip = services.helpRepository.getTip("filter-$key")
            assertTrue("Missing filter help: $key", tip != null)
            assertEquals(
                key,
                FilterScreen(FilterScreen.Type.Basic(filterKey = key)),
                checkNotNull(tip).deepLink
            )
            filter.schema.parameters?.controls?.forEach { control ->
                control.title?.let { assertTrue(key, it in tip.searchKeywords) }
                assertTrue(key, tip.searchKeywords.containsAll(control.options))
            }
            listOf("ru", "en").forEach { language ->
                val title = services.resources.getStringLocalized(filter.title, language)
                assertTrue("$key/$language", tip.pages.any { page ->
                    val description =
                        services.resources.getStringLocalized(page.description, language)
                    description.isNotBlank() && description != title
                })
            }
        }
    }

    @Test
    fun exactToolAndSettingTitlesDoNotSelectAFilter() = runBlocking {
        listOf("ru", "en").forEach { language ->
            val filterToolTitle =
                services.resources.getStringLocalized(FilterScreen().title, language)
            val toolAnswer =
                knowledge.retrieve(AssistantRequest(filterToolTitle, language = language))
            assertTrue(
                toolAnswer.toString(),
                toolAnswer.tools.any { it.key == FilterScreen().simpleName })
            assertTrue(toolAnswer.toString(), toolAnswer.tools.all { it.filterKey == null })
            listOf(Setting.ContainerShadows, Setting.ColorBlindScheme).forEach { setting ->
                val title = services.resources.getStringLocalized(setting.title, language)
                val answer = knowledge.retrieve(AssistantRequest(title, language = language))
                assertTrue("$title: $answer", answer.settings.any { it.key == setting.key() })
                assertTrue("$title: $answer", answer.tools.isEmpty())
            }
        }
    }

    @Test
    fun aFollowUpAboutTheSelectedFilterUsesItsOwnDescription() = runBlocking {
        listOf(
            "ru" to "Что делает этот фильтр?",
            "en" to "What does this filter do?"
        ).forEach { [language, query] ->
            val request = AssistantRequest(
                query,
                AssistantScreenContext(
                    toolId = FilterScreen().id,
                    parameters = mapOf(
                        "toolKey" to FilterScreen().simpleName,
                        "mode" to services.resources.getStringLocalized(
                            R.string.full_filter,
                            language
                        ),
                        "filterKey" to "contrast"
                    )
                ),
                language
            )
            val answer = knowledge.retrieve(request)
            assertTrue("$query: $answer", answer.tools.any { it.filterKey == "contrast" })
            assertTrue("$query: $answer", answer.references.isNotEmpty())
            assertTrue("$query: $answer", answer.references.all {
                services.helpRepository.getTip(it.tipId)?.deepLink ==
                        FilterScreen(FilterScreen.Type.Basic(filterKey = "contrast"))
            })
            assertTrue("$query: $answer", answer.settings.isEmpty())
        }
    }

    @Test
    fun describedEffectsFindFiltersWithoutKnowingTheirNames() = runBlocking {
        listOf(
            "Как убрать пурпурные ореолы?" to setOf("gmic_filter_unpurple"),
            "How can I remove purple fringes?" to setOf("gmic_filter_unpurple"),
            "Какой из фильтров убирает пурпурные ореолы?" to setOf("gmic_filter_unpurple"),
            "Which filters reduce purple fringes?" to setOf("gmic_filter_unpurple"),
            "Как перенести цвета с другого фото?" to setOf(
                "palette_transfer",
                "palette_transfer_variant"
            ),
            "How can I transfer colors from another photo?" to setOf(
                "palette_transfer",
                "palette_transfer_variant"
            )
        ).forEach { [query, expectedKeys] ->
            val request = AssistantRequest(query)
            val answer = knowledge.retrieve(request)
            val tool = answer.tools.firstOrNull { it.filterKey in expectedKeys }
            assertTrue("$query: $answer", tool != null)
            val destination = knowledge.resolveTool(checkNotNull(tool))
            assertEquals(
                query,
                FilterScreen(FilterScreen.Type.Basic(filterKey = tool.filterKey)),
                destination
            )
            assertTrue("$query: $answer", answer.settings.isEmpty())
            val reference = answer.references.firstOrNull {
                services.helpRepository.getTip(it.tipId)?.deepLink == destination
            }
            assertTrue("$query: $answer", reference != null)
            assertTrue(
                query,
                knowledge.grounding(request, answer).contains("Tool: ${tool.title}")
            )
        }
    }

    @Test
    fun practicalGenerationQuestionsRetrieveTheExactDocumentedModeAndFilters() = runBlocking {
        listOf(
            "Как собрать GIF из нескольких фотографий и настроить задержку кадров?" to
                    GifToolsScreen(GifToolsScreen.Type.ImageToGif()),
            "Как затемнить края фото и оставить центр светлым?" to
                    FilterScreen(FilterScreen.Type.Basic(filterKey = "vignette")),
            "What do radius and sigma do in Gaussian blur?" to
                    FilterScreen(FilterScreen.Type.Basic(filterKey = "gaussian_blur"))
        ).forEach { [query, destination] ->
            val request = AssistantRequest(query)
            val answer = knowledge.retrieve(request)
            assertTrue(
                "$query: $answer",
                answer.tools.any { knowledge.resolveTool(it) == destination })
            assertTrue("$query: $answer", answer.references.any {
                services.helpRepository.getTip(it.tipId)?.deepLink == destination
            })
            assertTrue("$query: $answer", answer.settings.isEmpty())
            if (destination is GifToolsScreen) {
                assertTrue(query, knowledge.grounding(request, answer).contains("FPS"))
            }
        }
    }

    private fun capabilityLine(grounding: String, language: String): String {
        val label =
            services.resources.getStringLocalized(R.string.assistant_alpha_formats_fact, language)
        return grounding.lineSequence().first { it.startsWith("$label:") }
    }

}
