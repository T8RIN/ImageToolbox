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

import android.content.Context
import android.content.res.Configuration
import android.util.TypedValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.assistant.di.AssistantEntryPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

@RunWith(AndroidJUnit4::class)
class HelpResourcesInstrumentedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun selectsTranslationsAndFallsBackToEnglish() {
        val resources = context.entryPoint<AssistantEntryPoint>().resources
        listOf(
            "ru" to "Выберите правильный инструмент",
            "en" to "Choose the right tool",
            "ar" to "اختر الأداة المناسبة",
            "zh-TW" to "選擇正確的工具",
            "zu" to "Choose the right tool",
            "ru" to "Выберите правильный инструмент"
        ).forEach { [language, title] ->
            assertEquals(
                language,
                title,
                localizedContext(language).getString(R.string.help_tip_choose_tool_title)
            )
            assertEquals(
                language,
                title,
                resources.getStringLocalized(R.string.help_tip_choose_tool_title, language)
            )
        }
    }

    @Test
    fun resolvesHelpAndFilterDescriptionsForEveryTranslation() {
        val languages = listOf(
            "en", "ar", "be", "bn", "ca", "cs", "da", "de", "es", "et", "fa", "fi",
            "fil", "fr", "hi", "hu", "id", "it", "he", "ja", "kk", "ko", "lt", "nl",
            "pl", "pt-BR", "ro", "ru", "sk", "sr", "sv", "ta", "te", "th", "tr",
            "uk", "vi", "zh-CN", "zh-TW"
        )
        val baseline = localizedContext("en").resources
        val indices = R.string::class.java.fields.filter {
            it.name.startsWith("help_tip_") || it.name.startsWith("filter_help_")
        }.map {
            val marker = baseline.getText(it.getInt(null))
            assertEquals('\uE001', marker[0])
            marker[1] - '\uE000'
        }.distinct().sorted()
        assertTrue(indices.isNotEmpty())
        assertEquals(indices.indices.toList(), indices)

        languages.forEach { language ->
            val localizedContext = localizedContext(language)
            val resources = localizedContext.resources
            val strings = resources.openRawResource(R.raw.help_texts).bufferedReader().use {
                it.readText().split('\u0000')
            }
            assertEquals(language, indices.size, strings.size)
            assertTrue(language, strings.none { it.isBlank() })
            listOf(
                R.string.help_tip_choose_tool_title,
                R.string.help_tip_choose_tool_description,
                R.string.help_tip_choose_tool_step_1,
                R.string.help_tip_video_preview_step_1,
                R.string.help_tip_pdf_markup_step_2,
                R.string.help_tip_setting_use_gpu_step,
                R.string.filter_help_aces_filmic_tone_mapping
            ).forEach { id ->
                val index = resources.getText(id)[1] - '\uE000'
                assertEquals(language, strings[index], localizedContext.getString(id))
            }
            listOf(R.string.close, R.string.scan_barcode).forEach { id ->
                assertEquals(language, localizedContext.getString(id), resources.getText(id).toString())
            }
        }
    }

    @Test
    fun preservesFormattingOfPackedStrings() {
        val manager = context.entryPoint<AssistantEntryPoint>().resources
        listOf("en", "ru").forEach { language ->
            val localizedContext = localizedContext(language)
            val resources = localizedContext.resources
            val expected = if (language == "ru") "Точность: 95%" else "Accuracy: 95%"
            assertEquals(expected, resources.getString(R.string.accuracy, "95%"))
            assertEquals(expected, localizedContext.getString(R.string.accuracy, "95%"))
            assertEquals(
                resources.getString(R.string.download_description, "12 MB", "Tesseract"),
                localizedContext.getString(R.string.download_description, "12 MB", "Tesseract")
            )
            assertEquals(
                resources.getString(R.string.download_description, "12 MB", "Tesseract"),
                manager.getStringLocalized(
                    R.string.download_description,
                    language,
                    "12 MB",
                    "Tesseract"
                )
            )
        }
    }

    @Test
    fun packagesHelpAsCompressedRawResources() {
        ZipFile(context.applicationInfo.sourceDir).use { apk ->
            listOf("en", "ru", "ar", "zh-TW").forEach { language ->
                val value = TypedValue().also {
                    localizedContext(language).resources.getValue(R.raw.help_texts, it, true)
                }
                val entry = checkNotNull(apk.getEntry(value.string.toString()))
                assertEquals(language, ZipEntry.DEFLATED, entry.method)
                assertTrue(language, entry.compressedSize < entry.size)
            }
        }
    }

    @Test
    fun formatHelpCoversEveryExportFormatAndResolvesBothLanguages() {
        val repository = context.entryPoint<AssistantEntryPoint>().helpRepository
        val formats = mapOf(
            "jpeg" to listOf(ImageFormat.Jpg, ImageFormat.Jpeg, ImageFormat.Jhm17),
            "mozjpeg" to listOf(ImageFormat.MozJpeg),
            "jpegli" to listOf(ImageFormat.Jpegli),
            "png" to listOf(ImageFormat.Png.Lossless),
            "png-lossy" to listOf(ImageFormat.Png.Lossy),
            "oxipng" to listOf(ImageFormat.Png.OxiPNG),
            "imagequant" to listOf(ImageFormat.Png.ImageQuant),
            "webp" to listOf(ImageFormat.Webp.Lossless, ImageFormat.Webp.Lossy),
            "avif" to listOf(ImageFormat.Avif.LosslessAv1, ImageFormat.Avif.LossyAv1),
            "av2" to listOf(ImageFormat.Avif.LosslessAv2, ImageFormat.Avif.LossyAv2),
            "heic" to listOf(
                ImageFormat.Heic.Lossless, ImageFormat.Heic.Lossy,
                ImageFormat.Heic.HeifLossless, ImageFormat.Heic.HeifLossy
            ),
            "vvc" to listOf(ImageFormat.Heic.VvcLossless, ImageFormat.Heic.VvcLossy),
            "jxl" to listOf(ImageFormat.Jxl.Lossless, ImageFormat.Jxl.Lossy),
            "jixel" to listOf(ImageFormat.Jxl.JixelLossless, ImageFormat.Jxl.JixelLossy),
            "jp2" to listOf(ImageFormat.Jpeg2000.Jp2),
            "j2k" to listOf(ImageFormat.Jpeg2000.J2k),
            "tiff" to listOf(ImageFormat.Tiff, ImageFormat.Tif),
            "bmp" to listOf(ImageFormat.Bmp),
            "qoi" to listOf(ImageFormat.Qoi),
            "ico" to listOf(ImageFormat.Ico),
            "gif" to listOf(ImageFormat.Gif)
        )
        assertEquals(ImageFormat.entries.toSet(), formats.values.flatten().toSet())
        val ids = formats.keys + listOf("apng", "svg", "pdf", "raw", "psd", "djvu")
        ids.forEach { id ->
            val tip = requireNotNull(repository.getTip("format-$id"))
            assertEquals("image-formats", tip.category.key)
            assertTrue(id, tip.deepLink != null)
            assertEquals(3, tip.pages.single().steps.size)
            listOf("en", "ru").forEach { language ->
                val localized = localizedContext(language)
                val resources = listOf(tip.title, tip.subtitle) + tip.pages.flatMap {
                    listOf(it.title, it.description) + it.steps
                }
                resources.forEach { resource ->
                    val text = localized.getString(resource)
                    assertTrue("$language: $id", text.isNotBlank())
                    assertTrue("$language: $id: $text", !text.startsWith('\uE001'))
                }
            }
        }
    }

    private fun localizedContext(language: String): Context = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
        }
    )
}