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

package com.t8rin.imagetoolbox.feature.resize_convert.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MultipleImageEdit
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object ResizeAndConvertHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 18,
            id = "batch-workflow",
            title = R.string.help_tip_batch_workflow_title,
            subtitle = R.string.help_tip_batch_workflow_subtitle,
            icon = Icons.Outlined.MultipleImageEdit,
            category = HelpCategory.GettingStarted,
            deepLink = ResizeAndConvertScreen(),
            pageTitle = R.string.help_tip_batch_workflow_page_title,
            description = R.string.help_tip_batch_workflow_description,
            steps = listOf(
                R.string.help_tip_batch_workflow_step_1,
                R.string.help_tip_batch_workflow_step_2,
                R.string.help_tip_batch_workflow_step_3
            )
        ),
        HelpTip(
            order = 37,
            id = "resize-convert",
            title = R.string.help_tip_resize_convert_title,
            subtitle = R.string.help_tip_resize_convert_subtitle,
            icon = Icons.Outlined.MultipleImageEdit,
            category = HelpCategory.ImageEditing,
            deepLink = ResizeAndConvertScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_resize_convert_page_title,
                    description = R.string.help_tip_resize_convert_description,
                    steps = listOf(
                        R.string.help_tip_resize_convert_step_1,
                        R.string.help_tip_resize_convert_step_2,
                        R.string.help_tip_resize_convert_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_resize_convert_page_2_title,
                    description = R.string.help_tip_resize_convert_page_2_description,
                    steps = listOf(
                        R.string.help_tip_resize_convert_page_2_step_1,
                        R.string.help_tip_resize_convert_page_2_step_2,
                        R.string.help_tip_resize_convert_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 44,
            id = "aspect-ratio-targets",
            title = R.string.help_tip_aspect_ratio_targets_title,
            subtitle = R.string.help_tip_aspect_ratio_targets_subtitle,
            icon = Icons.Outlined.MultipleImageEdit,
            category = HelpCategory.ImageEditing,
            deepLink = ResizeAndConvertScreen(),
            pageTitle = R.string.help_tip_aspect_ratio_targets_page_title,
            description = R.string.help_tip_aspect_ratio_targets_description,
            steps = listOf(
                R.string.help_tip_aspect_ratio_targets_step_1,
                R.string.help_tip_aspect_ratio_targets_step_2,
                R.string.help_tip_aspect_ratio_targets_step_3
            )
        ),
        tip(
            order = 45,
            id = "upscale-vs-resize",
            title = R.string.help_tip_upscale_vs_resize_title,
            subtitle = R.string.help_tip_upscale_vs_resize_subtitle,
            icon = Icons.Outlined.MultipleImageEdit,
            category = HelpCategory.ImageEditing,
            deepLink = ResizeAndConvertScreen(),
            pageTitle = R.string.help_tip_upscale_vs_resize_page_title,
            description = R.string.help_tip_upscale_vs_resize_description,
            steps = listOf(
                R.string.help_tip_upscale_vs_resize_step_1,
                R.string.help_tip_upscale_vs_resize_step_2,
                R.string.help_tip_upscale_vs_resize_step_3
            )
        ),
        tip(
            order = 82,
            id = "quality-vs-size",
            title = R.string.help_tip_quality_vs_size_title,
            subtitle = R.string.help_tip_quality_vs_size_subtitle,
            icon = Icons.Outlined.MultipleImageEdit,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ResizeAndConvertScreen(),
            pageTitle = R.string.help_tip_quality_vs_size_page_title,
            description = R.string.help_tip_quality_vs_size_description,
            steps = listOf(
                R.string.help_tip_quality_vs_size_step_1,
                R.string.help_tip_quality_vs_size_step_2,
                R.string.help_tip_quality_vs_size_step_3
            )
        )
    )

}