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

package com.t8rin.imagetoolbox.feature.gif_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.GifBox
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.formatTip
import com.t8rin.imagetoolbox.core.ui.utils.help.modelTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object GifToolsHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 165,
            id = "gif-workflow",
            title = R.string.help_tip_gif_workflow_title,
            subtitle = R.string.help_tip_gif_workflow_subtitle,
            icon = Icons.Outlined.GifBox,
            category = HelpCategory.FilesAndMetadata,
            deepLink = GifToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_gif_workflow_page_title,
                    description = R.string.help_tip_gif_workflow_description,
                    steps = listOf(
                        R.string.help_tip_gif_workflow_step_1,
                        R.string.help_tip_gif_workflow_step_2,
                        R.string.help_tip_gif_workflow_step_3
                    )
                )
            )
        ),
        tip(
            order = 211,
            id = "gif-extract-frames",
            title = R.string.gif_type_to_image,
            subtitle = R.string.gif_type_to_image_sub,
            icon = GifToolsScreen.Type.GifToImage().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = GifToolsScreen(type = GifToolsScreen.Type.GifToImage()),
            description = R.string.help_tip_gif_extract_frames_description,
            steps = listOf(
                R.string.help_tip_gif_extract_frames_step_1,
                R.string.help_tip_gif_extract_frames_step_2,
                R.string.help_tip_gif_extract_frames_step_3
            )
        ),
        tip(
            order = 212,
            id = "gif-from-images",
            title = R.string.gif_type_to_gif,
            subtitle = R.string.gif_type_to_gif_sub,
            icon = GifToolsScreen.Type.ImageToGif().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = GifToolsScreen(type = GifToolsScreen.Type.ImageToGif()),
            description = R.string.help_tip_gif_from_images_description,
            steps = listOf(
                R.string.help_tip_gif_from_images_step_1,
                R.string.help_tip_gif_from_images_step_2,
                R.string.help_tip_gif_from_images_timing,
                R.string.help_tip_gif_from_images_rife,
                R.string.help_tip_gif_from_images_step_3
            )
        ),
        tip(
            order = 213,
            id = "gif-merge-clips",
            title = R.string.gif_type_merge,
            subtitle = R.string.gif_type_merge_sub,
            icon = GifToolsScreen.Type.MergeGif().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = GifToolsScreen(type = GifToolsScreen.Type.MergeGif()),
            description = R.string.help_tip_gif_merge_clips_description,
            steps = listOf(
                R.string.help_tip_gif_merge_clips_step_1,
                R.string.help_tip_gif_merge_clips_step_2,
                R.string.help_tip_animation_rife,
                R.string.help_tip_gif_merge_clips_step_3
            )
        ),
        tip(
            order = 214,
            id = "gif-to-apng",
            title = R.string.gif_type_to_apng,
            subtitle = R.string.gif_type_to_apng_sub,
            icon = GifToolsScreen.Type.GifToApng().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = GifToolsScreen(type = GifToolsScreen.Type.GifToApng()),
            description = R.string.help_tip_gif_to_apng_description,
            steps = listOf(
                R.string.help_tip_gif_to_apng_step_1,
                R.string.help_tip_gif_to_apng_step_2,
                R.string.help_tip_gif_to_apng_step_3
            )
        ),
        tip(
            order = 215,
            id = "gif-to-webp",
            title = R.string.gif_type_to_webp,
            subtitle = R.string.gif_type_to_webp_sub,
            icon = GifToolsScreen.Type.GifToWebp().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = GifToolsScreen(type = GifToolsScreen.Type.GifToWebp()),
            description = R.string.help_tip_gif_to_webp_description,
            steps = listOf(
                R.string.help_tip_gif_to_webp_step_1,
                R.string.help_tip_gif_to_webp_step_2,
                R.string.help_tip_gif_to_webp_step_3
            )
        ),
        tip(
            order = 216,
            id = "gif-to-jxl",
            title = R.string.gif_type_to_jxl,
            subtitle = R.string.gif_type_to_jxl_sub,
            icon = GifToolsScreen.Type.GifToJxl().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = GifToolsScreen(type = GifToolsScreen.Type.GifToJxl()),
            description = R.string.help_tip_gif_to_jxl_description,
            steps = listOf(
                R.string.help_tip_gif_to_jxl_step_1,
                R.string.help_tip_gif_to_jxl_step_2,
                R.string.help_tip_gif_to_jxl_step_3
            )
        ),
        formatTip(
            order = 391,
            id = "format-gif",
            title = R.string.help_tip_format_gif_title,
            subtitle = R.string.help_tip_format_gif_subtitle,
            description = R.string.help_tip_format_gif_description,
            steps = listOf(
                R.string.help_tip_format_gif_step_1,
                R.string.help_tip_format_gif_step_2,
                R.string.help_tip_format_gif_step_3
            ),
            deepLink = GifToolsScreen()
        ),
        modelTip(
            405,
            "RIFE",
            "RIFE v4.9",
            R.string.help_tip_gif_from_images_rife,
            GifToolsScreen(type = GifToolsScreen.Type.ImageToGif())
        )
    )

}