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

package com.t8rin.imagetoolbox.feature.delete_exif.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Exif
import com.t8rin.imagetoolbox.core.resources.icons.ExifEdit
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object DeleteExifHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 172,
            id = "exif-removal",
            title = R.string.help_tip_exif_removal_title,
            subtitle = R.string.help_tip_exif_removal_subtitle,
            icon = Icons.Outlined.Exif,
            category = HelpCategory.FilesAndMetadata,
            deepLink = DeleteExifScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_exif_removal_page_title,
                    description = R.string.help_tip_exif_removal_description,
                    steps = listOf(
                        R.string.help_tip_exif_removal_step_1,
                        R.string.help_tip_exif_removal_presets,
                        R.string.help_tip_exif_removal_step_2,
                        R.string.help_tip_exif_removal_step_3
                    )
                )
            )
        ),
        tip(
            order = 173,
            id = "exif-replacement",
            title = R.string.replace_exif,
            subtitle = R.string.exif_generation_settings,
            icon = Icons.Outlined.ExifEdit,
            category = HelpCategory.FilesAndMetadata,
            deepLink = DeleteExifScreen(),
            description = R.string.help_tip_exif_replacement_description,
            steps = listOf(
                R.string.help_tip_exif_replacement_template,
                R.string.help_tip_exif_replacement_step
            ),
            isCompleteWorkflow = true
        )
    )

}