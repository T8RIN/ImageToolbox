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

package com.t8rin.imagetoolbox.feature.edit_exif.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ExifEdit
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object EditExifHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 4,
            id = "metadata-editing",
            title = R.string.edit_exif,
            subtitle = R.string.help_tip_metadata_editing_subtitle,
            icon = Icons.Outlined.ExifEdit,
            category = HelpCategory.FilesAndMetadata,
            deepLink = EditExifScreen(),
            description = R.string.help_tip_metadata_editing_description,
            steps = listOf(
                R.string.help_tip_metadata_editing_step_1,
                R.string.help_tip_metadata_editing_step_2,
                R.string.help_tip_metadata_editing_step_3
            )
        ),
        tip(
            order = 70,
            id = "exif-privacy",
            title = R.string.help_tip_exif_privacy_title,
            subtitle = R.string.help_tip_exif_privacy_subtitle,
            icon = Icons.Outlined.ExifEdit,
            category = HelpCategory.FilesAndMetadata,
            deepLink = EditExifScreen(),
            pageTitle = R.string.help_tip_exif_privacy_page_title,
            description = R.string.help_tip_exif_privacy_description,
            steps = listOf(
                R.string.help_tip_exif_privacy_step_1,
                R.string.help_tip_exif_privacy_step_2,
                R.string.help_tip_exif_privacy_step_3
            )
        ),
        tip(
            order = 71,
            id = "metadata-dates-location",
            title = R.string.help_tip_metadata_dates_location_title,
            subtitle = R.string.help_tip_metadata_dates_location_subtitle,
            icon = Icons.Outlined.ExifEdit,
            category = HelpCategory.FilesAndMetadata,
            deepLink = EditExifScreen(),
            pageTitle = R.string.help_tip_metadata_dates_location_page_title,
            description = R.string.help_tip_metadata_dates_location_description,
            steps = listOf(
                R.string.help_tip_metadata_dates_location_step_1,
                R.string.help_tip_metadata_dates_location_step_2,
                R.string.help_tip_metadata_dates_location_step_3
            )
        )
    )

}