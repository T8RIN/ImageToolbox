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

package com.t8rin.imagetoolbox.feature.base64_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Base64
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object Base64ToolsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 104,
            id = "base64-checksum",
            title = R.string.help_tip_base64_checksum_title,
            subtitle = R.string.help_tip_base64_checksum_subtitle,
            icon = Icons.Outlined.Base64,
            category = HelpCategory.TextAndData,
            deepLink = Base64ToolsScreen(),
            pageTitle = R.string.help_tip_base64_checksum_page_title,
            description = R.string.help_tip_base64_checksum_description,
            steps = listOf(
                R.string.help_tip_base64_checksum_step_1,
                R.string.help_tip_base64_checksum_step_2,
                R.string.help_tip_base64_checksum_step_3
            )
        ),
        HelpTip(
            order = 176,
            id = "base64-workflow",
            title = R.string.help_tip_base64_workflow_title,
            subtitle = R.string.help_tip_base64_workflow_subtitle,
            icon = Icons.Outlined.Base64,
            category = HelpCategory.TextAndData,
            deepLink = Base64ToolsScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_base64_workflow_page_title,
                    description = R.string.help_tip_base64_workflow_description,
                    steps = listOf(
                        R.string.help_tip_base64_workflow_step_1,
                        R.string.help_tip_base64_workflow_step_2,
                        R.string.help_tip_base64_workflow_step_3
                    )
                )
            )
        )
    )

}