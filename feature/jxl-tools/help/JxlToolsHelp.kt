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

package com.t8rin.imagetoolbox.feature.jxl_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object JxlToolsHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 168,
            id = "jxl-workflow",
            title = R.string.help_tip_jxl_workflow_title,
            subtitle = R.string.help_tip_jxl_workflow_subtitle,
            icon = Icons.Filled.Jxl,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_jxl_workflow_page_title,
                    description = R.string.help_tip_jxl_workflow_description,
                    steps = listOf(
                        R.string.help_tip_jxl_workflow_step_1,
                        R.string.help_tip_jxl_workflow_step_2,
                        R.string.help_tip_jxl_workflow_step_3
                    )
                )
            )
        ),
        tip(
            order = 231,
            id = "jxl-extract-frames",
            title = R.string.jxl_type_to_images,
            subtitle = R.string.jxl_type_to_images_sub,
            icon = JxlToolsScreen.Type.JxlToImage().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.JxlToImage()),
            description = R.string.help_tip_jxl_extract_frames_description,
            steps = listOf(
                R.string.help_tip_jxl_extract_frames_step_1,
                R.string.help_tip_jxl_extract_frames_step_2,
                R.string.help_tip_jxl_extract_frames_step_3
            )
        ),
        tip(
            order = 232,
            id = "jxl-from-images",
            title = R.string.jxl_type_to_jxl,
            subtitle = R.string.jxl_type_to_jxl_sub,
            icon = JxlToolsScreen.Type.ImageToJxl().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.ImageToJxl()),
            description = R.string.help_tip_jxl_from_images_description,
            steps = listOf(
                R.string.help_tip_jxl_from_images_step_1,
                R.string.help_tip_jxl_from_images_step_2,
                R.string.help_tip_jxl_from_images_step_3
            )
        ),
        tip(
            order = 233,
            id = "jxl-merge-clips",
            title = R.string.jxl_type_merge,
            subtitle = R.string.jxl_type_merge_sub,
            icon = JxlToolsScreen.Type.MergeJxl().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.MergeJxl()),
            description = R.string.help_tip_jxl_merge_clips_description,
            steps = listOf(
                R.string.help_tip_jxl_merge_clips_step_1,
                R.string.help_tip_jxl_merge_clips_step_2,
                R.string.help_tip_jxl_merge_clips_step_3
            )
        ),
        tip(
            order = 234,
            id = "jxl-to-gif",
            title = R.string.jxl_type_to_gif,
            subtitle = R.string.jxl_type_to_gif_sub,
            icon = JxlToolsScreen.Type.JxlToGif().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.JxlToGif()),
            description = R.string.help_tip_jxl_to_gif_description,
            steps = listOf(
                R.string.help_tip_jxl_to_gif_step_1,
                R.string.help_tip_jxl_to_gif_step_2,
                R.string.help_tip_jxl_to_gif_step_3
            )
        ),
        tip(
            order = 235,
            id = "jxl-to-apng",
            title = R.string.jxl_type_to_apng,
            subtitle = R.string.jxl_type_to_apng_sub,
            icon = JxlToolsScreen.Type.JxlToApng().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.JxlToApng()),
            description = R.string.help_tip_jxl_to_apng_description,
            steps = listOf(
                R.string.help_tip_jxl_to_apng_step_1,
                R.string.help_tip_jxl_to_apng_step_2,
                R.string.help_tip_jxl_to_apng_step_3
            )
        ),
        tip(
            order = 236,
            id = "jxl-to-webp",
            title = R.string.jxl_type_to_webp,
            subtitle = R.string.jxl_type_to_webp_sub,
            icon = JxlToolsScreen.Type.JxlToWebp().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.JxlToWebp()),
            description = R.string.help_tip_jxl_to_webp_description,
            steps = listOf(
                R.string.help_tip_jxl_to_webp_step_1,
                R.string.help_tip_jxl_to_webp_step_2,
                R.string.help_tip_jxl_to_webp_step_3
            )
        ),
        tip(
            order = 237,
            id = "jpeg-to-jxl-reconstruction",
            title = R.string.jpeg_type_to_jxl,
            subtitle = R.string.jpeg_type_to_jxl_sub,
            icon = JxlToolsScreen.Type.JpegToJxl().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.JpegToJxl()),
            description = R.string.help_tip_jpeg_to_jxl_reconstruction_description,
            steps = listOf(
                R.string.help_tip_jpeg_to_jxl_reconstruction_step_1,
                R.string.help_tip_jpeg_to_jxl_reconstruction_step_2,
                R.string.help_tip_jpeg_to_jxl_reconstruction_step_3
            )
        ),
        tip(
            order = 238,
            id = "jxl-to-jpeg-reconstruction",
            title = R.string.jxl_type_to_jpeg,
            subtitle = R.string.jxl_type_to_jpeg_sub,
            icon = JxlToolsScreen.Type.JxlToJpeg().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = JxlToolsScreen(type = JxlToolsScreen.Type.JxlToJpeg()),
            description = R.string.help_tip_jxl_to_jpeg_reconstruction_description,
            steps = listOf(
                R.string.help_tip_jxl_to_jpeg_reconstruction_step_1,
                R.string.help_tip_jxl_to_jpeg_reconstruction_step_2,
                R.string.help_tip_jxl_to_jpeg_reconstruction_step_3
            )
        )
    )

}