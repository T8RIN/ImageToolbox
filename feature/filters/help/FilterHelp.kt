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

package com.t8rin.imagetoolbox.feature.filters.presentation

import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip
import com.t8rin.imagetoolbox.core.utils.appContext

internal object FilterHelp : HelpContributor {

    override fun tips() = listOf(
        HelpTip(
            order = 47,
            id = "filters",
            title = R.string.help_tip_filters_title,
            subtitle = R.string.help_tip_filters_subtitle,
            icon = Icons.Outlined.AutoFixHigh,
            category = HelpCategory.ImageEditing,
            deepLink = FilterScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_filters_page_title,
                    description = R.string.help_tip_filters_description,
                    steps = listOf(
                        R.string.help_tip_filters_step_1,
                        R.string.help_tip_filters_step_2,
                        R.string.help_tip_filters_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_filters_page_2_title,
                    description = R.string.help_tip_filters_page_2_description,
                    steps = listOf(
                        R.string.help_tip_filters_page_2_step_1,
                        R.string.help_tip_filters_page_2_step_2,
                        R.string.help_tip_filters_page_2_step_3
                    )
                )
            )
        ),
        tip(
            order = 48,
            id = "filter-order",
            title = R.string.help_tip_filter_order_title,
            subtitle = R.string.help_tip_filter_order_subtitle,
            icon = Icons.Outlined.AutoFixHigh,
            category = HelpCategory.ImageEditing,
            deepLink = FilterScreen(),
            pageTitle = R.string.help_tip_filter_order_page_title,
            description = R.string.help_tip_filter_order_description,
            steps = listOf(
                R.string.help_tip_filter_order_step_1,
                R.string.help_tip_filter_order_step_2,
                R.string.help_tip_filter_order_step_3
            )
        ),
        HelpTip(
            order = 49,
            id = "gmic-filters",
            title = R.string.help_tip_gmic_filters_title,
            subtitle = R.string.help_tip_gmic_filters_subtitle,
            icon = Icons.Outlined.AutoFixHigh,
            category = HelpCategory.ImageEditing,
            deepLink = FilterScreen(),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_gmic_filters_page_title,
                    description = R.string.help_tip_gmic_filters_description,
                    steps = listOf(
                        R.string.help_tip_gmic_filters_step_1,
                        R.string.help_tip_gmic_filters_step_2,
                        R.string.help_tip_gmic_filters_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gmic_filters_page_2_title,
                    description = R.string.help_tip_gmic_filters_page_2_description,
                    steps = listOf(
                        R.string.help_tip_gmic_filters_page_2_step_1,
                        R.string.help_tip_gmic_filters_page_2_step_2,
                        R.string.help_tip_gmic_filters_page_2_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gmic_filters_page_3_title,
                    description = R.string.help_tip_gmic_filters_page_3_description,
                    steps = listOf(
                        R.string.help_tip_gmic_filters_page_3_step_1,
                        R.string.help_tip_gmic_filters_page_3_step_2,
                        R.string.help_tip_gmic_filters_page_3_step_3
                    )
                )
            )
        ),
        tip(
            order = 239,
            id = "filters-whole-images",
            title = R.string.full_filter,
            subtitle = R.string.full_filter_sub,
            icon = FilterScreen.Type.Basic().icon,
            category = HelpCategory.ImageEditing,
            deepLink = FilterScreen(type = FilterScreen.Type.Basic()),
            description = R.string.help_tip_filters_whole_images_description,
            steps = listOf(
                R.string.help_tip_filters_whole_images_step_1,
                R.string.help_tip_filters_whole_images_step_2,
                R.string.help_tip_filters_whole_images_step_3
            )
        ),
        tip(
            order = 240,
            id = "filters-local-masks",
            title = R.string.mask_filter,
            subtitle = R.string.mask_filter_sub,
            icon = FilterScreen.Type.Masking().icon,
            category = HelpCategory.ImageEditing,
            deepLink = FilterScreen(type = FilterScreen.Type.Masking()),
            description = R.string.help_tip_filters_local_masks_description,
            steps = listOf(
                R.string.help_tip_filters_local_masks_step_1,
                R.string.help_tip_filters_local_masks_step_2,
                R.string.help_tip_filters_local_masks_step_3
            )
        ),
        tip(
            order = 368,
            id = "image-opacity",
            title = R.string.help_tip_image_opacity_title,
            subtitle = R.string.help_tip_image_opacity_subtitle,
            icon = Icons.Outlined.AutoFixHigh,
            category = HelpCategory.ImageEditing,
            deepLink = FilterScreen(type = FilterScreen.Type.Basic(filterKey = "opacity")),
            description = R.string.help_tip_image_opacity_description,
            steps = listOf(
                R.string.help_tip_image_opacity_step_1,
                R.string.help_tip_image_opacity_step_2,
                R.string.help_tip_image_opacity_step_3
            )
        )
    ) + filterTips()

    private fun filterTips() = UiFilter.groups.flatMap { group ->
        group.filters(canAddTemplates = true).map { filter ->
            val key = appContext.resources.getResourceEntryName(filter.title)
            tip(
                order = 399,
                id = "filter-$key",
                title = filter.title,
                searchKeywords = buildList {
                    filter.schema.parameters?.controls?.forEach { control ->
                        control.title?.let(::add)
                        addAll(control.options)
                    }
                },
                subtitle = group.title,
                icon = group.icon,
                category = HelpCategory.Filters,
                deepLink = FilterScreen(FilterScreen.Type.Basic(filterKey = key)),
                pageTitle = filter.title,
                description = filter.helpDescription,
                steps = emptyList()
            )
        }
    }

}