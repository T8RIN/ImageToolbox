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

package com.t8rin.imagetoolbox.feature.help.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.File
import com.t8rin.imagetoolbox.core.resources.icons.Help
import com.t8rin.imagetoolbox.core.resources.icons.LabelPercent
import com.t8rin.imagetoolbox.core.resources.icons.MultipleImageEdit
import com.t8rin.imagetoolbox.core.resources.icons.PhotoSizeSelectSmall
import com.t8rin.imagetoolbox.core.resources.icons.Share
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object GeneralHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 17,
            id = "import-save-share",
            title = R.string.help_tip_import_save_share_title,
            subtitle = R.string.help_tip_import_save_share_subtitle,
            icon = Icons.Outlined.MultipleImageEdit,
            category = HelpCategory.GettingStarted,
            pageTitle = R.string.help_tip_import_save_share_page_title,
            description = R.string.help_tip_import_save_share_description,
            steps = listOf(
                R.string.help_tip_import_save_share_step_1,
                R.string.help_tip_import_save_share_step_2,
                R.string.help_tip_import_save_share_step_3
            )
        ),
        tip(
            order = 20,
            id = "presets-settings",
            title = R.string.help_tip_presets_settings_title,
            subtitle = R.string.help_tip_presets_settings_subtitle,
            icon = Icons.Outlined.LabelPercent,
            category = HelpCategory.GettingStarted,
            pageTitle = R.string.help_tip_presets_settings_page_title,
            description = R.string.help_tip_presets_settings_description,
            steps = listOf(
                R.string.help_tip_presets_settings_step_1,
                R.string.help_tip_presets_settings_step_2,
                R.string.help_tip_presets_settings_step_3
            )
        ),
        HelpTip(
            order = 73,
            id = "filenames",
            title = R.string.help_tip_filenames_title,
            subtitle = R.string.help_tip_filenames_subtitle,
            icon = Icons.Outlined.File,
            category = HelpCategory.FilesAndMetadata,
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_filenames_page_title,
                    description = R.string.help_tip_filenames_description,
                    steps = listOf(
                        R.string.help_tip_filenames_step_1,
                        R.string.help_tip_filenames_step_2,
                        R.string.help_tip_filenames_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_filenames_page_2_title,
                    description = R.string.help_tip_filenames_page_2_description,
                    steps = listOf(
                        R.string.help_tip_filenames_page_2_step_1,
                        R.string.help_tip_filenames_page_2_step_2,
                        R.string.help_tip_filenames_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 78,
            id = "save-vs-share",
            title = R.string.help_tip_save_vs_share_title,
            subtitle = R.string.help_tip_save_vs_share_subtitle,
            icon = Icons.Outlined.Share,
            category = HelpCategory.FilesAndMetadata,
            pageTitle = R.string.help_tip_save_vs_share_page_title,
            description = R.string.help_tip_save_vs_share_description,
            steps = listOf(
                R.string.help_tip_save_vs_share_step_1,
                R.string.help_tip_save_vs_share_step_2,
                R.string.help_tip_save_vs_share_step_3
            )
        ),
        tip(
            order = 149,
            id = "generated-asset-resolution",
            title = R.string.help_tip_generated_asset_resolution_title,
            subtitle = R.string.help_tip_generated_asset_resolution_subtitle,
            icon = Icons.Outlined.PhotoSizeSelectSmall,
            category = HelpCategory.CreativeTools,
            pageTitle = R.string.help_tip_generated_asset_resolution_page_title,
            description = R.string.help_tip_generated_asset_resolution_description,
            steps = listOf(
                R.string.help_tip_generated_asset_resolution_step_1,
                R.string.help_tip_generated_asset_resolution_step_2,
                R.string.help_tip_generated_asset_resolution_step_3
            )
        ),
        HelpTip(
            order = 183,
            id = "large-files",
            title = R.string.help_tip_large_files_title,
            subtitle = R.string.help_tip_large_files_subtitle,
            icon = Icons.Outlined.Help,
            category = HelpCategory.Troubleshooting,
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_large_files_page_title,
                    description = R.string.help_tip_large_files_description,
                    steps = listOf(
                        R.string.help_tip_large_files_step_1,
                        R.string.help_tip_large_files_step_2,
                        R.string.help_tip_large_files_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_large_files_page_2_title,
                    description = R.string.help_tip_large_files_page_2_description,
                    steps = listOf(
                        R.string.help_tip_large_files_page_2_step_1,
                        R.string.help_tip_large_files_page_2_step_2,
                        R.string.help_tip_large_files_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 188,
            id = "sharing-import",
            title = R.string.help_tip_sharing_import_title,
            subtitle = R.string.help_tip_sharing_import_subtitle,
            icon = Icons.Outlined.Share,
            category = HelpCategory.Troubleshooting,
            pageTitle = R.string.help_tip_sharing_import_page_title,
            description = R.string.help_tip_sharing_import_description,
            steps = listOf(
                R.string.help_tip_sharing_import_step_1,
                R.string.help_tip_sharing_import_step_2,
                R.string.help_tip_sharing_import_step_3
            )
        )
    )

}