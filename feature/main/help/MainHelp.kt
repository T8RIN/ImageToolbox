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

package com.t8rin.imagetoolbox.feature.main.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Brick
import com.t8rin.imagetoolbox.core.resources.icons.Lightbulb
import com.t8rin.imagetoolbox.core.resources.icons.PushPin
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object MainHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            id = "choose-tool",
            title = R.string.help_tip_choose_tool_title,
            subtitle = R.string.help_tip_choose_tool_subtitle,
            icon = Icons.Outlined.Lightbulb,
            category = HelpCategory.GettingStarted,
            deepLink = MainScreen,
            pageTitle = R.string.help_tip_choose_tool_page_title,
            description = R.string.help_tip_choose_tool_description,
            steps = listOf(
                R.string.help_tip_choose_tool_step_1,
                R.string.help_tip_choose_tool_step_2,
                R.string.help_tip_choose_tool_step_3
            )
        ),
        tip(
            id = "tool-shortcuts",
            title = R.string.help_tip_tool_shortcuts_title,
            subtitle = R.string.help_tip_tool_shortcuts_subtitle,
            icon = Icons.Outlined.PushPin,
            category = HelpCategory.GettingStarted,
            deepLink = MainScreen,
            description = R.string.help_tip_tool_shortcuts_description,
            steps = listOf(
                R.string.help_tip_tool_shortcuts_step_1,
                R.string.help_tip_tool_shortcuts_step_2,
                R.string.help_tip_tool_shortcuts_step_3,
                R.string.help_tip_tool_shortcuts_step_4
            )
        ),
        tip(
            id = "custom-quick-tile",
            title = R.string.quick_settings_tile,
            subtitle = R.string.quick_tile_sub,
            icon = Icons.Outlined.Brick,
            category = HelpCategory.GettingStarted,
            deepLink = MainScreen,
            steps = listOf(
                R.string.help_quick_tile_create,
                R.string.help_quick_tile_input,
                R.string.help_quick_tile_add,
                R.string.help_quick_tile_remove
            )
        )
    )

}