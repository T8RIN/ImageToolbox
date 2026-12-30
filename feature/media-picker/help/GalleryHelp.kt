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

package com.t8rin.imagetoolbox.feature.media_picker.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImagesMode
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.modelTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object GalleryHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 140,
            id = "ai-gallery",
            title = R.string.help_tip_ai_gallery_title,
            subtitle = R.string.help_tip_ai_gallery_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = GalleryScreen,
            description = R.string.help_tip_ai_gallery_description,
            steps = listOf(
                R.string.help_tip_ai_gallery_step_1,
                R.string.help_tip_ai_gallery_step_2,
                R.string.help_tip_ai_gallery_step_3
            )
        ),
        HelpTip(
            order = 174,
            id = "gallery-workflow",
            title = R.string.help_tip_gallery_workflow_title,
            subtitle = R.string.help_tip_gallery_workflow_subtitle,
            icon = Icons.Outlined.ImagesMode,
            category = HelpCategory.GettingStarted,
            deepLink = GalleryScreen,
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_gallery_workflow_page_title,
                    description = R.string.help_tip_gallery_workflow_description,
                    steps = listOf(
                        R.string.help_tip_gallery_workflow_step_1,
                        R.string.help_tip_gallery_workflow_order,
                        R.string.help_tip_gallery_range,
                        R.string.help_tip_gallery_workflow_step_2,
                        R.string.help_tip_gallery_workflow_step_3,
                        R.string.help_tip_gallery_workflow_grid_settings,
                        R.string.help_tip_gallery_workflow_fast_scroll
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_library_title,
                    description = R.string.help_tip_gallery_library_description,
                    steps = listOf(
                        R.string.help_tip_gallery_library_favorites,
                        R.string.help_tip_gallery_library_trash
                    )
                )
            )
        ),
        modelTip(408, "ArcFace", "ArcFace", R.string.help_tip_model_arcface, GalleryScreen),
        modelTip(408, "CLIP", "CLIP ViT-B/32", R.string.help_tip_model_clip, GalleryScreen),
        modelTip(
            408,
            "DistilBERT",
            "Multilingual DistilBERT",
            R.string.help_tip_model_distilbert,
            GalleryScreen
        ),
        modelTip(408, "PPOCR", "PP-OCRv5 Mobile Det", R.string.help_tip_model_ppocr, GalleryScreen),
        modelTip(
            408,
            "ScriptLine",
            "OCR Kit · script-line",
            R.string.help_tip_model_script_line,
            GalleryScreen
        )
    )

}