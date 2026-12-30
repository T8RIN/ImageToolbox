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

package com.t8rin.imagetoolbox.feature.apng_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ApngBox
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.formatTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object ApngToolsHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 166,
            id = "apng-workflow",
            title = R.string.help_tip_apng_workflow_title,
            subtitle = R.string.help_tip_apng_workflow_subtitle,
            icon = Icons.Outlined.ApngBox,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ApngToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_apng_workflow_page_title,
                    description = R.string.help_tip_apng_workflow_description,
                    steps = listOf(
                        R.string.help_tip_apng_workflow_step_1,
                        R.string.help_tip_apng_workflow_step_2,
                        R.string.help_tip_apng_workflow_step_3
                    )
                )
            )
        ),
        tip(
            order = 217,
            id = "apng-extract-frames",
            title = R.string.apng_type_to_image,
            subtitle = R.string.apng_type_to_image_sub,
            icon = ApngToolsScreen.Type.ApngToImage().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ApngToolsScreen(type = ApngToolsScreen.Type.ApngToImage()),
            description = R.string.help_tip_apng_extract_frames_description,
            steps = listOf(
                R.string.help_tip_apng_extract_frames_step_1,
                R.string.help_tip_apng_extract_frames_step_2,
                R.string.help_tip_apng_extract_frames_step_3
            )
        ),
        tip(
            order = 218,
            id = "apng-from-images",
            title = R.string.apng_type_to_apng,
            subtitle = R.string.apng_type_to_apng_sub,
            icon = ApngToolsScreen.Type.ImageToApng().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ApngToolsScreen(type = ApngToolsScreen.Type.ImageToApng()),
            description = R.string.help_tip_apng_from_images_description,
            steps = listOf(
                R.string.help_tip_apng_from_images_step_1,
                R.string.help_tip_apng_from_images_step_2,
                R.string.help_tip_apng_from_images_step_3
            )
        ),
        tip(
            order = 219,
            id = "apng-merge-clips",
            title = R.string.apng_type_merge,
            subtitle = R.string.apng_type_merge_sub,
            icon = ApngToolsScreen.Type.MergeApng().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ApngToolsScreen(type = ApngToolsScreen.Type.MergeApng()),
            description = R.string.help_tip_apng_merge_clips_description,
            steps = listOf(
                R.string.help_tip_apng_merge_clips_step_1,
                R.string.help_tip_apng_merge_clips_step_2,
                R.string.help_tip_animation_rife,
                R.string.help_tip_apng_merge_clips_step_3
            )
        ),
        tip(
            order = 220,
            id = "apng-to-gif",
            title = R.string.apng_type_to_gif,
            subtitle = R.string.apng_type_to_gif_sub,
            icon = ApngToolsScreen.Type.ApngToGif().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ApngToolsScreen(type = ApngToolsScreen.Type.ApngToGif()),
            description = R.string.help_tip_apng_to_gif_description,
            steps = listOf(
                R.string.help_tip_apng_to_gif_step_1,
                R.string.help_tip_apng_to_gif_step_2,
                R.string.help_tip_apng_to_gif_step_3
            )
        ),
        tip(
            order = 221,
            id = "apng-to-webp",
            title = R.string.apng_type_to_webp,
            subtitle = R.string.apng_type_to_webp_sub,
            icon = ApngToolsScreen.Type.ApngToWebp().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ApngToolsScreen(type = ApngToolsScreen.Type.ApngToWebp()),
            description = R.string.help_tip_apng_to_webp_description,
            steps = listOf(
                R.string.help_tip_apng_to_webp_step_1,
                R.string.help_tip_apng_to_webp_step_2,
                R.string.help_tip_apng_to_webp_step_3
            )
        ),
        tip(
            order = 222,
            id = "apng-to-jxl",
            title = R.string.apng_type_to_jxl,
            subtitle = R.string.apng_type_to_jxl_sub,
            icon = ApngToolsScreen.Type.ApngToJxl().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = ApngToolsScreen(type = ApngToolsScreen.Type.ApngToJxl()),
            description = R.string.help_tip_apng_to_jxl_description,
            steps = listOf(
                R.string.help_tip_apng_to_jxl_step_1,
                R.string.help_tip_apng_to_jxl_step_2,
                R.string.help_tip_apng_to_jxl_step_3
            )
        ),
        formatTip(
            order = 392,
            id = "format-apng",
            title = R.string.help_tip_format_apng_title,
            subtitle = R.string.help_tip_format_apng_subtitle,
            description = R.string.help_tip_format_apng_description,
            steps = listOf(
                R.string.help_tip_format_apng_step_1,
                R.string.help_tip_format_apng_step_2,
                R.string.help_tip_format_apng_step_3
            ),
            deepLink = ApngToolsScreen()
        )
    )

}