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

package com.t8rin.imagetoolbox.feature.checksum_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.HashTag
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object ChecksumToolsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 106,
            id = "checksums-for-names",
            title = R.string.help_tip_checksums_for_names_title,
            subtitle = R.string.help_tip_checksums_for_names_subtitle,
            icon = Icons.Rounded.HashTag,
            category = HelpCategory.TextAndData,
            deepLink = ChecksumToolsScreen(),
            pageTitle = R.string.help_tip_checksums_for_names_page_title,
            description = R.string.help_tip_checksums_for_names_description,
            steps = listOf(
                R.string.help_tip_checksums_for_names_step_1,
                R.string.help_tip_checksums_for_names_step_2,
                R.string.help_tip_checksums_for_names_step_3
            )
        ),
        tip(
            order = 107,
            id = "checksum-tool-tabs",
            title = R.string.help_tip_checksum_tool_tabs_title,
            subtitle = R.string.help_tip_checksum_tool_tabs_subtitle,
            icon = Icons.Rounded.HashTag,
            category = HelpCategory.TextAndData,
            deepLink = ChecksumToolsScreen(),
            pageTitle = R.string.help_tip_checksum_tool_tabs_page_title,
            description = R.string.help_tip_checksum_tool_tabs_description,
            steps = listOf(
                R.string.help_tip_checksum_tool_tabs_step_1,
                R.string.help_tip_checksum_tool_tabs_step_2,
                R.string.help_tip_checksum_tool_tabs_step_3
            )
        )
    )

}