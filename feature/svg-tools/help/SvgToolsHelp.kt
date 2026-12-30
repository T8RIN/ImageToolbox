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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Bolt
import com.t8rin.imagetoolbox.core.resources.icons.RebaseEdit
import com.t8rin.imagetoolbox.core.resources.icons.VectorPolyline
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.formatTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object SvgToolsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 145,
            id = "svg-optimizer",
            title = R.string.svg_optimizer,
            subtitle = R.string.svg_optimizer_sub,
            icon = Icons.Outlined.Bolt,
            category = HelpCategory.CreativeTools,
            deepLink = SvgToolsScreen.Optimizer(),
            description = R.string.help_tip_svg_optimizer_description,
            steps = listOf(
                R.string.help_tip_svg_optimizer_step_1,
                R.string.help_tip_svg_optimizer_step_2
            )
        ),
        tip(
            order = 146,
            id = "svg-editor",
            title = R.string.svg_editor,
            subtitle = R.string.svg_editor_sub,
            icon = Icons.Outlined.RebaseEdit,
            category = HelpCategory.CreativeTools,
            deepLink = SvgToolsScreen.Editor(),
            description = R.string.help_tip_svg_editor_description,
            steps = listOf(
                R.string.help_tip_svg_editor_step_1,
                R.string.help_tip_svg_editor_step_2,
                R.string.help_tip_svg_editor_step_3
            )
        ),
        HelpTip(
            order = 147,
            id = "svg-ascii",
            title = R.string.help_tip_svg_ascii_title,
            subtitle = R.string.help_tip_svg_ascii_subtitle,
            icon = Icons.Outlined.VectorPolyline,
            category = HelpCategory.CreativeTools,
            deepLink = SvgToolsScreen.ImagesToSvg(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_svg_ascii_page_title,
                    description = R.string.help_tip_svg_ascii_description,
                    steps = listOf(
                        R.string.help_tip_svg_ascii_step_1,
                        R.string.help_tip_svg_ascii_step_2,
                        R.string.help_tip_svg_ascii_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_svg_ascii_page_2_title,
                    description = R.string.help_tip_svg_ascii_page_2_description,
                    steps = listOf(
                        R.string.help_tip_svg_ascii_page_2_step_1,
                        R.string.help_tip_svg_ascii_palette,
                        R.string.help_tip_svg_ascii_page_2_step_2,
                        R.string.help_tip_svg_ascii_curves,
                        R.string.help_tip_unlimited_svg,
                        R.string.help_tip_svg_ascii_page_2_step_3
                    )
                )
            )
        ),
        formatTip(
            order = 393,
            id = "format-svg",
            title = R.string.help_tip_format_svg_title,
            subtitle = R.string.help_tip_format_svg_subtitle,
            description = R.string.help_tip_format_svg_description,
            steps = listOf(
                R.string.help_tip_format_svg_step_1,
                R.string.help_tip_format_svg_step_2,
                R.string.help_tip_format_svg_step_3
            ),
            deepLink = SvgToolsScreen
        )
    )

}