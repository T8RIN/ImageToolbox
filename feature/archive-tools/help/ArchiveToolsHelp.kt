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

package com.t8rin.imagetoolbox.feature.archive_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FolderZip
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object ArchiveToolsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 105,
            id = "cipher-zip",
            title = R.string.help_tip_cipher_zip_title,
            subtitle = R.string.help_tip_cipher_zip_subtitle,
            icon = Icons.Outlined.FolderZip,
            category = HelpCategory.TextAndData,
            deepLink = ArchiveToolsScreen(),
            pageTitle = R.string.help_tip_cipher_zip_page_title,
            description = R.string.help_tip_cipher_zip_description,
            steps = listOf(
                R.string.help_tip_cipher_zip_step_1,
                R.string.help_tip_cipher_zip_step_2,
                R.string.help_tip_cipher_zip_step_3
            )
        ),
        HelpTip(
            order = 175,
            id = "archive-workflow",
            title = R.string.help_tip_archive_workflow_title,
            subtitle = R.string.help_tip_archive_workflow_subtitle,
            icon = Icons.Outlined.FolderZip,
            category = HelpCategory.TextAndData,
            deepLink = ArchiveToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_archive_workflow_page_title,
                    description = R.string.help_tip_archive_workflow_description,
                    steps = listOf(
                        R.string.help_tip_archive_workflow_step_1,
                        R.string.help_tip_archive_workflow_level,
                        R.string.help_tip_archive_workflow_step_2,
                        R.string.help_tip_archive_folders,
                        R.string.help_tip_archive_workflow_step_3
                    )
                )
            )
        )
    )

}