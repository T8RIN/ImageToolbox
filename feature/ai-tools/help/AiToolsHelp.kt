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

package com.t8rin.imagetoolbox.feature.ai_tools.presentation

import com.t8rin.imagetoolbox.core.domain.utils.Flavor
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.components.icon
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.components.title

internal object AiToolsHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 1,
            id = "depth-effects",
            title = R.string.help_tip_depth_effects_title,
            subtitle = R.string.help_tip_depth_effects_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_depth_effects_title,
                    description = R.string.help_tip_depth_effects_description,
                    steps = listOf(
                        R.string.help_tip_depth_effects_step_1,
                        R.string.help_tip_depth_effects_step_2,
                        R.string.help_tip_depth_effects_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_depth_effects_page_2_title,
                    description = R.string.help_tip_depth_effects_page_2_description,
                    steps = listOf(
                        R.string.help_tip_depth_effects_page_2_step_1,
                        R.string.help_tip_depth_effects_page_2_step_2,
                        R.string.help_tip_depth_effects_page_2_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_depth_effects_page_3_title,
                    description = R.string.help_tip_depth_effects_page_3_description,
                    steps = listOf(
                        R.string.help_tip_depth_effects_page_3_step_1,
                        R.string.help_tip_depth_effects_page_3_step_2,
                        R.string.help_tip_depth_effects_stereo,
                        R.string.help_tip_depth_effects_page_3_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 118,
            id = "ai-models",
            title = R.string.help_tip_ai_models_title,
            subtitle = R.string.help_tip_ai_models_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_ai_models_page_title,
                    description = R.string.help_tip_ai_models_description,
                    steps = listOf(
                        R.string.help_tip_ai_models_step_1,
                        R.string.help_tip_ai_models_ram,
                        R.string.help_tip_ai_models_step_2,
                        R.string.help_tip_ai_models_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_ai_models_page_2_title,
                    description = R.string.help_tip_ai_models_page_2_description,
                    steps = listOf(
                        R.string.help_tip_ai_models_page_2_step_1,
                        R.string.help_tip_ai_models_page_2_step_2,
                        R.string.help_tip_ai_models_page_2_step_3
                    )
                )
            )
        ),
        HelpTip(
            order = 120,
            id = "ai-parameters",
            title = R.string.help_tip_ai_parameters_title,
            subtitle = R.string.help_tip_ai_parameters_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_ai_parameters_page_title,
                    description = R.string.help_tip_ai_parameters_description,
                    steps = listOf(
                        R.string.help_tip_ai_parameters_step_1,
                        R.string.help_tip_ai_parameters_step_2,
                        R.string.help_tip_ai_parameters_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_ai_parameters_page_2_title,
                    description = R.string.help_tip_ai_parameters_page_2_description,
                    steps = listOf(
                        R.string.help_tip_ai_parameters_page_2_step_1,
                        R.string.help_tip_ai_parameters_page_2_step_2,
                        R.string.help_tip_ai_parameters_page_2_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_ai_parameters_page_3_title,
                    description = R.string.help_tip_ai_parameters_page_3_description,
                    steps = listOf(
                        R.string.help_tip_ai_parameters_page_3_step_1,
                        R.string.help_tip_ai_parameters_page_3_step_2,
                        R.string.help_tip_ai_parameters_page_3_step_3
                    )
                )
            )
        ),
        tip(
            order = 126,
            id = "ai-upscaling",
            title = R.string.help_tip_ai_upscaling_title,
            subtitle = R.string.help_tip_ai_upscaling_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_upscaling_description,
            steps = listOf(
                R.string.help_tip_ai_upscaling_step_1,
                R.string.help_tip_ai_upscaling_step_2,
                R.string.help_tip_ai_upscaling_step_3
            )
        ),
        tip(
            order = 127,
            id = "ai-cleanup",
            title = R.string.help_tip_ai_cleanup_title,
            subtitle = R.string.help_tip_ai_cleanup_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_cleanup_description,
            steps = listOf(
                R.string.help_tip_ai_cleanup_step_1,
                R.string.help_tip_ai_cleanup_models,
                R.string.help_tip_ai_cleanup_step_2,
                R.string.help_tip_ai_cleanup_step_3
            )
        ),
        tip(
            order = 128,
            id = "ai-scratches",
            title = R.string.help_tip_ai_scratches_title,
            subtitle = R.string.help_tip_ai_scratches_description,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            steps = listOf(
                R.string.help_tip_ai_scratches_step_1,
                R.string.help_tip_ai_scratches_step_2,
                R.string.help_tip_ai_scratches_step_3
            )
        ),
        tip(
            order = 129,
            id = "ai-colorization",
            title = R.string.help_tip_ai_colorization_title,
            subtitle = R.string.help_tip_ai_colorization_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_colorization_description,
            steps = listOf(
                R.string.help_tip_ai_colorization_step_1,
                R.string.help_tip_ai_colorization_step_2,
                R.string.help_tip_ai_colorization_step_3
            )
        ),
        tip(
            order = 130,
            id = "ai-face-restoration",
            title = R.string.help_tip_ai_face_restoration_title,
            subtitle = R.string.help_tip_ai_face_restoration_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_face_restoration_description,
            steps = listOf(
                R.string.help_tip_ai_face_restoration_step_1,
                R.string.help_tip_ai_face_restoration_step_2,
                R.string.help_tip_ai_face_restoration_step_3
            )
        ),
        tip(
            order = 131,
            id = "ai-dehaze",
            title = R.string.help_tip_ai_dehaze_title,
            subtitle = R.string.help_tip_ai_dehaze_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_dehaze_description,
            steps = listOf(
                R.string.help_tip_ai_dehaze_step_1,
                R.string.help_tip_ai_dehaze_step_2,
                R.string.help_tip_ai_dehaze_step_3
            )
        ),
        tip(
            order = 132,
            id = "ai-document-cleanup",
            title = R.string.help_tip_ai_document_cleanup_title,
            subtitle = R.string.help_tip_ai_document_cleanup_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_document_cleanup_description,
            steps = listOf(
                R.string.help_tip_ai_document_cleanup_step_1,
                R.string.help_tip_ai_document_cleanup_step_2,
                R.string.help_tip_ai_document_cleanup_step_3
            )
        ),
        tip(
            order = 133,
            id = "ai-line-art",
            title = R.string.help_tip_ai_line_art_title,
            subtitle = R.string.help_tip_ai_line_art_description,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            steps = listOf(
                R.string.help_tip_ai_line_art_step_1,
                R.string.help_tip_ai_line_art_step_2,
                R.string.help_tip_ai_line_art_step_3
            )
        ),
        tip(
            order = 134,
            id = "ai-style-transfer",
            title = R.string.help_tip_ai_style_transfer_title,
            subtitle = R.string.help_tip_ai_style_transfer_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_style_transfer_description,
            steps = listOf(
                R.string.help_tip_ai_style_transfer_step_1,
                R.string.help_tip_ai_style_transfer_step_2,
                R.string.help_tip_ai_style_transfer_step_3
            )
        ),
        HelpTip(
            order = 135,
            id = "ai-detection",
            title = R.string.help_tip_ai_detection_title,
            subtitle = R.string.help_tip_ai_detection_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_ai_detection_title,
                    description = R.string.help_tip_ai_detection_description,
                    steps = listOf(
                        R.string.help_tip_ai_detection_step_1,
                        R.string.help_tip_ai_detection_step_2,
                        R.string.help_tip_ai_detection_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_ai_detection_page_2_title,
                    description = R.string.help_tip_ai_detection_page_2_description,
                    steps = listOf(
                        R.string.help_tip_ai_detection_page_2_step_1,
                        R.string.help_tip_ai_detection_page_2_step_2,
                        R.string.help_tip_ai_detection_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 137,
            id = "ai-diffusion",
            title = R.string.help_tip_ai_diffusion_title,
            subtitle = R.string.help_tip_ai_diffusion_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.AiTools,
            deepLink = AiToolsScreen(),
            description = R.string.help_tip_ai_diffusion_description,
            steps = buildList {
                add(R.string.help_tip_ai_diffusion_step_1)
                add(R.string.help_tip_ai_diffusion_source)
                add(R.string.help_tip_ai_diffusion_step_2)
                add(R.string.help_tip_ai_diffusion_step_3)
                if (!Flavor.isFoss()) add(R.string.help_tip_ai_diffusion_market)
            }
        ),
        HelpTip(
            order = 143,
            id = "ai-stability",
            title = R.string.help_tip_ai_stability_title,
            subtitle = R.string.help_tip_ai_stability_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.Troubleshooting,
            deepLink = AiToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_ai_stability_page_title,
                    description = R.string.help_tip_ai_stability_description,
                    steps = listOf(
                        R.string.help_tip_ai_stability_step_1,
                        R.string.help_tip_ai_stability_step_2,
                        R.string.help_tip_ai_stability_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_ai_stability_page_2_title,
                    description = R.string.help_tip_ai_stability_page_2_description,
                    steps = listOf(
                        R.string.help_tip_ai_stability_page_2_step_1,
                        R.string.help_tip_ai_stability_page_2_step_2,
                        R.string.help_tip_ai_stability_page_2_step_3
                    )
                )
            )
        )
    ) + modelTips()

    private fun modelTips() = NeuralModel.entries.map { model ->
        val type = requireNotNull(model.type)
        tip(
            order = 401,
            id = "model-${model.name}",
            title = type.title(),
            subtitle = type.title(),
            description = requireNotNull(model.description),
            titleOverride = model.title,
            icon = type.icon(),
            category = HelpCategory.AiModels,
            deepLink = AiToolsScreen(),
            steps = emptyList()
        )
    }

}