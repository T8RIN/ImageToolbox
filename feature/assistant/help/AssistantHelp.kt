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

package com.t8rin.imagetoolbox.feature.assistant.presentation

import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageSearch
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.modelTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object AssistantHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 121,
            id = "assistant-workflow",
            title = R.string.help_tip_assistant_workflow_title,
            subtitle = R.string.help_tip_assistant_workflow_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AssistantScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_assistant_workflow_title,
                    description = R.string.help_tip_assistant_workflow_description,
                    steps = listOf(
                        R.string.help_tip_assistant_workflow_step_1,
                        R.string.help_tip_assistant_workflow_step_2,
                        R.string.help_tip_assistant_workflow_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_assistant_workflow_page_2_title,
                    description = R.string.help_tip_assistant_workflow_page_2_description,
                    steps = listOf(
                        R.string.help_tip_assistant_workflow_page_2_step_1,
                        R.string.help_tip_assistant_workflow_page_2_step_2,
                        R.string.help_tip_assistant_workflow_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 122,
            id = "assistant-gallery-search",
            title = R.string.help_tip_assistant_gallery_title,
            subtitle = R.string.help_tip_assistant_gallery_description,
            icon = Icons.Outlined.ImageSearch,
            category = HelpCategory.AiTools,
            deepLink = AssistantScreen(),
            steps = listOf(
                R.string.help_tip_assistant_gallery_setup,
                R.string.help_tip_assistant_gallery_refine,
                R.string.help_tip_assistant_gallery_results
            )
        ),
        HelpTip(
            order = 123,
            id = "assistant-models",
            title = R.string.help_tip_assistant_models_title,
            subtitle = R.string.help_tip_assistant_models_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AssistantScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_assistant_models_title,
                    description = R.string.help_tip_assistant_models_description,
                    steps = listOf(
                        R.string.help_tip_assistant_models_step_1,
                        R.string.help_tip_assistant_models_step_2,
                        R.string.help_tip_assistant_models_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_assistant_models_page_2_title,
                    description = R.string.help_tip_assistant_models_page_2_description,
                    steps = listOf(
                        R.string.help_tip_assistant_models_page_2_step_1,
                        R.string.help_tip_assistant_models_page_2_step_2,
                        R.string.help_tip_assistant_models_page_2_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_assistant_models_page_3_title,
                    description = R.string.help_tip_assistant_models_page_3_description,
                    steps = listOf(
                        R.string.help_tip_assistant_models_page_3_step_1,
                        R.string.help_tip_assistant_models_page_3_step_2,
                        R.string.help_tip_assistant_models_ram,
                        R.string.help_tip_assistant_models_page_3_step_3
                    )
                )
            )
        ),
        tip(
            order = 124,
            id = "assistant-images",
            title = R.string.help_tip_assistant_images_title,
            subtitle = R.string.help_tip_assistant_images_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AssistantScreen(),
            description = R.string.help_tip_assistant_images_description,
            steps = listOf(
                R.string.help_tip_assistant_images_step_1,
                R.string.help_tip_assistant_images_step_2,
                R.string.help_tip_assistant_images_step_3
            )
        ),
        tip(
            order = 125,
            id = "assistant-downloads",
            title = R.string.help_tip_assistant_downloads_title,
            subtitle = R.string.help_tip_assistant_downloads_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AssistantScreen(),
            description = R.string.help_tip_assistant_downloads_description,
            steps = listOf(
                R.string.help_tip_assistant_downloads_step_1,
                R.string.help_tip_assistant_downloads_step_2,
                R.string.help_tip_assistant_downloads_step_3
            )
        )
    ) + modelTips()

    private fun modelTips(): List<HelpTip> = buildList {
        AssistantModel.entries.forEach { variant ->
            val description = when (variant) {
                AssistantModel.Lite -> R.string.help_tip_assistant_models_step_1
                AssistantModel.Advanced -> R.string.help_tip_assistant_models_step_2
                AssistantModel.Max -> R.string.help_tip_assistant_models_step_3
                AssistantModel.VisionLite -> R.string.help_tip_assistant_models_page_2_step_1
                AssistantModel.VisionAdvanced -> R.string.help_tip_assistant_models_page_2_step_2
                AssistantModel.VisionMax -> R.string.help_tip_assistant_models_page_2_step_3
            }
            add(modelTip(410, "assistant-${variant.id}", variant.displayName, description, AssistantScreen()))
        }
    }

}