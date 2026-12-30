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

package com.t8rin.imagetoolbox.feature.recognize.text.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.modelTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip
import com.t8rin.neural_tools.ocr.PaddleOCR

internal object RecognizeTextHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 97,
            id = "ocr",
            title = R.string.help_tip_ocr_title,
            subtitle = R.string.help_tip_ocr_subtitle,
            icon = Icons.Outlined.TextSearch,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_ocr_page_title,
                    description = R.string.help_tip_ocr_description,
                    steps = listOf(
                        R.string.help_tip_ocr_step_1,
                        R.string.help_tip_ocr_step_2,
                        R.string.help_tip_ocr_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_ocr_page_2_title,
                    description = R.string.help_tip_ocr_page_2_description,
                    steps = listOf(
                        R.string.help_tip_ocr_page_2_step_1,
                        R.string.help_tip_ocr_page_2_step_2,
                        R.string.help_tip_ocr_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 98,
            id = "ocr-preprocessing",
            title = R.string.help_tip_ocr_preprocessing_title,
            subtitle = R.string.help_tip_ocr_preprocessing_subtitle,
            icon = Icons.Outlined.TextSearch,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(),
            pageTitle = R.string.help_tip_ocr_preprocessing_page_title,
            description = R.string.help_tip_ocr_preprocessing_description,
            steps = listOf(
                R.string.help_tip_ocr_preprocessing_step_1,
                R.string.help_tip_ocr_preprocessing_step_2,
                R.string.help_tip_ocr_preprocessing_step_3
            )
        ),
        tip(
            order = 99,
            id = "ocr-language-data",
            title = R.string.help_tip_ocr_language_data_title,
            subtitle = R.string.help_tip_ocr_language_data_subtitle,
            icon = Icons.Outlined.TextSearch,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(),
            pageTitle = R.string.help_tip_ocr_language_data_page_title,
            description = R.string.help_tip_ocr_language_data_description,
            steps = listOf(
                R.string.help_tip_ocr_language_data_step_1,
                R.string.help_tip_ocr_engine,
                R.string.help_tip_ocr_language_data_step_2,
                R.string.help_tip_ocr_segmentation,
                R.string.help_tip_ocr_custom,
                R.string.help_tip_ocr_language_data_step_3
            )
        ),
        tip(
            order = 100,
            id = "searchable-pdf",
            title = R.string.help_tip_searchable_pdf_title,
            subtitle = R.string.help_tip_searchable_pdf_subtitle,
            icon = RecognizeTextScreen.Type.WriteToSearchablePdf().icon,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(type = RecognizeTextScreen.Type.WriteToSearchablePdf()),
            pageTitle = R.string.help_tip_searchable_pdf_page_title,
            description = R.string.help_tip_searchable_pdf_description,
            steps = listOf(
                R.string.help_tip_searchable_pdf_step_1,
                R.string.help_tip_searchable_pdf_step_2,
                R.string.help_tip_searchable_pdf_step_3
            )
        ),
        tip(
            order = 139,
            id = "ai-ocr",
            title = R.string.help_tip_ai_ocr_title,
            subtitle = R.string.help_tip_ai_ocr_subtitle,
            icon = Icons.Outlined.TextSearch,
            category = HelpCategory.AiTools,
            deepLink = RecognizeTextScreen(),
            description = R.string.help_tip_ai_ocr_description,
            steps = listOf(
                R.string.help_tip_ai_ocr_step_1,
                R.string.help_tip_ai_ocr_step_2,
                R.string.help_tip_ai_ocr_step_3
            )
        ),
        tip(
            order = 241,
            id = "ocr-extract-preview",
            title = R.string.recognize_text,
            subtitle = R.string.recognize_text_sub,
            icon = RecognizeTextScreen.Type.Extraction().icon,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(type = RecognizeTextScreen.Type.Extraction()),
            description = R.string.help_tip_ocr_extract_preview_description,
            steps = listOf(
                R.string.help_tip_ocr_extract_preview_step_1,
                R.string.help_tip_ocr_extract_preview_step_2,
                R.string.help_tip_ocr_extract_preview_step_3,
                R.string.help_tip_ocr_select_text
            )
        ),
        tip(
            order = 242,
            id = "ocr-latex",
            title = R.string.help_tip_ocr_latex_title,
            subtitle = R.string.help_tip_ocr_latex_description,
            icon = RecognizeTextScreen.Type.Extraction().icon,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(type = RecognizeTextScreen.Type.Extraction()),
            steps = listOf(
                R.string.help_tip_ocr_latex_step_1,
                R.string.help_tip_ocr_latex_step_2,
                R.string.help_tip_ocr_latex_step_3
            )
        ),
        tip(
            order = 243,
            id = "ocr-batch-text-file",
            title = R.string.ocr_write_to_file,
            subtitle = R.string.ocr_write_to_file_sub,
            icon = RecognizeTextScreen.Type.WriteToFile().icon,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(type = RecognizeTextScreen.Type.WriteToFile()),
            description = R.string.help_tip_ocr_batch_text_file_description,
            steps = listOf(
                R.string.help_tip_ocr_batch_text_file_step_1,
                R.string.help_tip_ocr_batch_text_file_step_2,
                R.string.help_tip_ocr_batch_text_file_step_3
            )
        ),
        tip(
            order = 244,
            id = "ocr-image-metadata",
            title = R.string.ocr_write_to_metadata,
            subtitle = R.string.ocr_write_to_metadata_sub,
            icon = RecognizeTextScreen.Type.WriteToMetadata().icon,
            category = HelpCategory.TextAndData,
            deepLink = RecognizeTextScreen(type = RecognizeTextScreen.Type.WriteToMetadata()),
            description = R.string.help_tip_ocr_image_metadata_description,
            steps = listOf(
                R.string.help_tip_ocr_image_metadata_step_1,
                R.string.help_tip_ocr_image_metadata_step_2,
                R.string.help_tip_ocr_image_metadata_step_3
            )
        )
    ) + modelTips()

    private fun modelTips(): List<HelpTip> = buildList {
        val ocr = RecognizeTextScreen(type = RecognizeTextScreen.Type.Extraction())
        add(modelTip(409, "Tesseract", "Tesseract", R.string.help_tip_ai_ocr_step_1, ocr))
        add(modelTip(409, "Pix2Text", "Pix2Text INT8", R.string.help_tip_model_pix2text, ocr))
        PaddleOCR.Model.entries.forEach { variant ->
            val description = when (variant) {
                PaddleOCR.Model.CJK -> R.string.help_tip_model_cjk
                PaddleOCR.Model.Korean -> R.string.help_tip_model_korean
                PaddleOCR.Model.Latin -> R.string.help_tip_model_latin
                PaddleOCR.Model.EastSlavic -> R.string.help_tip_model_east_slavic
                PaddleOCR.Model.Thai -> R.string.help_tip_model_thai
                PaddleOCR.Model.Greek -> R.string.help_tip_model_greek
                PaddleOCR.Model.English -> R.string.help_tip_model_english
                PaddleOCR.Model.Cyrillic -> R.string.help_tip_model_cyrillic
                PaddleOCR.Model.Arabic -> R.string.help_tip_model_arabic
                PaddleOCR.Model.Devanagari -> R.string.help_tip_model_devanagari
                PaddleOCR.Model.Tamil -> R.string.help_tip_model_tamil
                PaddleOCR.Model.Telugu -> R.string.help_tip_model_telugu
                PaddleOCR.Model.UniversalV6 -> R.string.help_tip_ai_ocr_step_3
            }
            val title = when (variant) {
                PaddleOCR.Model.UniversalV6 -> "PaddleOCRv6 · Universal"
                PaddleOCR.Model.CJK -> "PaddleOCRv5 · Universal (CJK)"
                else -> "PaddleOCRv5 · ${variant.title}"
            }
            add(modelTip(409, "PaddleOCR-${variant.name}", title, description, ocr))
        }
    }

}