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

package com.t8rin.imagetoolbox.feature.webp_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.WebpBox
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object WebpToolsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 83,
            id = "animated-formats",
            title = R.string.help_tip_animated_formats_title,
            subtitle = R.string.help_tip_animated_formats_subtitle,
            icon = Icons.Outlined.WebpBox,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(),
            pageTitle = R.string.help_tip_animated_formats_page_title,
            description = R.string.help_tip_animated_formats_description,
            steps = listOf(
                R.string.help_tip_animated_formats_step_1,
                R.string.help_tip_animated_formats_step_2,
                R.string.help_tip_animated_formats_step_3
            )
        ),
        HelpTip(
            order = 167,
            id = "webp-workflow",
            title = R.string.help_tip_webp_workflow_title,
            subtitle = R.string.help_tip_webp_workflow_subtitle,
            icon = Icons.Outlined.WebpBox,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_webp_workflow_page_title,
                    description = R.string.help_tip_webp_workflow_description,
                    steps = listOf(
                        R.string.help_tip_webp_workflow_step_1,
                        R.string.help_tip_webp_workflow_step_2,
                        R.string.help_tip_webp_workflow_step_3
                    )
                )
            )
        ),
        tip(
            order = 225,
            id = "webp-extract-frames",
            title = R.string.webp_type_to_image,
            subtitle = R.string.webp_type_to_image_sub,
            icon = WebpToolsScreen.Type.WebpToImage().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(type = WebpToolsScreen.Type.WebpToImage()),
            description = R.string.help_tip_webp_extract_frames_description,
            steps = listOf(
                R.string.help_tip_webp_extract_frames_step_1,
                R.string.help_tip_webp_extract_frames_step_2,
                R.string.help_tip_webp_extract_frames_step_3
            )
        ),
        tip(
            order = 226,
            id = "webp-from-images",
            title = R.string.webp_type_to_webp,
            subtitle = R.string.webp_type_to_webp_sub,
            icon = WebpToolsScreen.Type.ImageToWebp().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(type = WebpToolsScreen.Type.ImageToWebp()),
            description = R.string.help_tip_webp_from_images_description,
            steps = listOf(
                R.string.help_tip_webp_from_images_step_1,
                R.string.help_tip_webp_from_images_step_2,
                R.string.help_tip_webp_from_images_step_3
            )
        ),
        tip(
            order = 227,
            id = "webp-merge-clips",
            title = R.string.webp_type_merge,
            subtitle = R.string.webp_type_merge_sub,
            icon = WebpToolsScreen.Type.MergeWebp().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(type = WebpToolsScreen.Type.MergeWebp()),
            description = R.string.help_tip_webp_merge_clips_description,
            steps = listOf(
                R.string.help_tip_webp_merge_clips_step_1,
                R.string.help_tip_webp_merge_clips_step_2,
                R.string.help_tip_animation_rife,
                R.string.help_tip_webp_merge_clips_step_3
            )
        ),
        tip(
            order = 228,
            id = "webp-to-gif",
            title = R.string.webp_type_to_gif,
            subtitle = R.string.webp_type_to_gif_sub,
            icon = WebpToolsScreen.Type.WebpToGif().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(type = WebpToolsScreen.Type.WebpToGif()),
            description = R.string.help_tip_webp_to_gif_description,
            steps = listOf(
                R.string.help_tip_webp_to_gif_step_1,
                R.string.help_tip_webp_to_gif_step_2,
                R.string.help_tip_webp_to_gif_step_3
            )
        ),
        tip(
            order = 229,
            id = "webp-to-apng",
            title = R.string.webp_type_to_apng,
            subtitle = R.string.webp_type_to_apng_sub,
            icon = WebpToolsScreen.Type.WebpToApng().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(type = WebpToolsScreen.Type.WebpToApng()),
            description = R.string.help_tip_webp_to_apng_description,
            steps = listOf(
                R.string.help_tip_webp_to_apng_step_1,
                R.string.help_tip_webp_to_apng_step_2,
                R.string.help_tip_webp_to_apng_step_3
            )
        ),
        tip(
            order = 230,
            id = "webp-to-jxl",
            title = R.string.webp_type_to_jxl,
            subtitle = R.string.webp_type_to_jxl_sub,
            icon = WebpToolsScreen.Type.WebpToJxl().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = WebpToolsScreen(type = WebpToolsScreen.Type.WebpToJxl()),
            description = R.string.help_tip_webp_to_jxl_description,
            steps = listOf(
                R.string.help_tip_webp_to_jxl_step_1,
                R.string.help_tip_webp_to_jxl_step_2,
                R.string.help_tip_webp_to_jxl_step_3
            )
        )
    )

}