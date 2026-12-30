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

package com.t8rin.imagetoolbox.feature.limits_resize.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object LimitResizeHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 39,
            id = "limit-resize",
            title = R.string.help_tip_limit_resize_title,
            subtitle = R.string.help_tip_limit_resize_subtitle,
            icon = Icons.Outlined.ImageResize,
            category = HelpCategory.ImageEditing,
            deepLink = LimitResizeScreen(),
            pageTitle = R.string.help_tip_limit_resize_page_title,
            description = R.string.help_tip_limit_resize_description,
            steps = listOf(
                R.string.help_tip_limit_resize_step_1,
                R.string.help_tip_limit_resize_step_2,
                R.string.help_tip_limit_resize_step_3
            )
        ),
        tip(
            order = 43,
            id = "limit-resize-modes",
            title = R.string.help_tip_limit_resize_modes_title,
            subtitle = R.string.help_tip_limit_resize_modes_subtitle,
            icon = Icons.Outlined.ImageResize,
            category = HelpCategory.ImageEditing,
            deepLink = LimitResizeScreen(),
            pageTitle = R.string.help_tip_limit_resize_modes_page_title,
            description = R.string.help_tip_limit_resize_modes_description,
            steps = listOf(
                R.string.help_tip_limit_resize_modes_step_1,
                R.string.help_tip_limit_resize_modes_step_2,
                R.string.help_tip_limit_resize_modes_step_3
            )
        )
    )

}