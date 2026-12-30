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

package com.t8rin.imagetoolbox.collage_maker.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Collage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object CollageMakerHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 62,
            id = "collage-stitch-stack",
            title = R.string.help_tip_collage_stitch_stack_title,
            subtitle = R.string.help_tip_collage_stitch_stack_subtitle,
            icon = Icons.Outlined.Collage,
            category = HelpCategory.ImageEditing,
            deepLink = CollageMakerScreen(),
            pageTitle = R.string.help_tip_collage_stitch_stack_page_title,
            description = R.string.help_tip_collage_stitch_stack_description,
            steps = listOf(
                R.string.help_tip_collage_stitch_stack_step_1,
                R.string.help_tip_collage_stitch_stack_step_2,
                R.string.help_tip_collage_stitch_stack_step_3
            )
        ),
        tip(
            order = 63,
            id = "collage-projects",
            title = R.string.help_tip_collage_project_title,
            subtitle = R.string.collage_maker_sub,
            icon = Icons.Outlined.Collage,
            category = HelpCategory.ImageEditing,
            deepLink = CollageMakerScreen(),
            steps = listOf(
                R.string.help_tip_collage_layout,
                R.string.help_tip_collage_slots,
                R.string.help_tip_collage_spacing,
                R.string.help_tip_collage_transitions,
                R.string.help_tip_collage_styles,
                R.string.help_tip_collage_project
            )
        )
    )

}