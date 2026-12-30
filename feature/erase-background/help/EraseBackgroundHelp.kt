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

package com.t8rin.imagetoolbox.feature.erase_background.presentation

import com.t8rin.imagetoolbox.core.domain.utils.Flavor
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Eraser
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.modelTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object EraseBackgroundHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 55,
            id = "background-remover",
            title = R.string.help_tip_background_remover_title,
            subtitle = R.string.help_tip_background_remover_subtitle,
            icon = Icons.Rounded.Eraser,
            category = HelpCategory.ImageEditing,
            deepLink = EraseBackgroundScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_background_remover_page_title,
                    description = R.string.help_tip_background_remover_description,
                    steps = listOf(
                        R.string.help_tip_background_remover_step_1,
                        R.string.help_tip_background_remover_step_2,
                        R.string.help_tip_background_remover_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_background_remover_page_2_title,
                    description = R.string.help_tip_background_remover_page_2_description,
                    steps = listOf(
                        R.string.help_tip_background_remover_page_2_step_1,
                        R.string.help_tip_background_remover_page_2_step_2,
                        R.string.help_tip_background_remover_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 56,
            id = "background-edges",
            title = R.string.help_tip_background_edges_title,
            subtitle = R.string.help_tip_background_edges_subtitle,
            icon = Icons.Rounded.Eraser,
            category = HelpCategory.ImageEditing,
            deepLink = EraseBackgroundScreen(),
            pageTitle = R.string.help_tip_background_edges_page_title,
            description = R.string.help_tip_background_edges_description,
            steps = listOf(
                R.string.help_tip_background_edges_step_1,
                R.string.help_tip_background_edges_refine,
                R.string.help_tip_background_edges_vitmatte,
                R.string.help_tip_background_edges_step_2,
                R.string.help_tip_background_edges_step_3
            )
        ),
        tip(
            order = 136,
            id = "ai-background-models",
            title = R.string.help_tip_ai_background_models_title,
            subtitle = R.string.help_tip_ai_background_models_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = EraseBackgroundScreen(),
            description = R.string.help_tip_ai_background_models_description,
            steps = listOf(
                R.string.help_tip_ai_background_models_step_1,
                R.string.help_tip_ai_background_models_step_2,
                R.string.help_tip_ai_background_models_step_3
            )
        ),
        tip(
            order = 187,
            id = "transparent-output",
            title = R.string.help_tip_transparent_output_title,
            subtitle = R.string.help_tip_transparent_output_subtitle,
            icon = Icons.Rounded.Eraser,
            category = HelpCategory.Troubleshooting,
            deepLink = EraseBackgroundScreen(),
            pageTitle = R.string.help_tip_transparent_output_page_title,
            description = R.string.help_tip_transparent_output_description,
            steps = listOf(
                R.string.help_tip_transparent_output_step_1,
                R.string.help_tip_transparent_output_step_2,
                R.string.help_tip_transparent_output_step_3
            )
        )
    ) + modelTips()

    private fun modelTips(): List<HelpTip> = buildList {
        val background = EraseBackgroundScreen()
        add(modelTip(406, "MobileSAM", "MobileSAM", R.string.help_tip_ai_background_models_step_2, background))
        add(modelTip(406, "ViTMatte", "ViTMatte Small", R.string.help_tip_background_edges_vitmatte, background))
        if (!Flavor.isFoss()) {
            add(
                modelTip(
                    406,
                    "MLKitSubject",
                    "ML Kit Subject Segmentation",
                    R.string.help_tip_model_subject,
                    background
                )
            )
            add(
                modelTip(
                    406,
                    "MLKitSelfie",
                    "ML Kit Selfie Segmentation",
                    R.string.help_tip_model_selfie,
                    background
                )
            )
        }
    }

}