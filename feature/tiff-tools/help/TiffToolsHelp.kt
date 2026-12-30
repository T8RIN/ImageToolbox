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

package com.t8rin.imagetoolbox.feature.tiff_tools.presentation

import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object TiffToolsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 223,
            id = "tiff-extract-pages",
            title = R.string.tiff_type_to_image,
            subtitle = R.string.tiff_type_to_image_sub,
            icon = TiffToolsScreen.Type.TiffToImage().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = TiffToolsScreen(type = TiffToolsScreen.Type.TiffToImage()),
            description = R.string.help_tip_tiff_extract_pages_description,
            steps = listOf(
                R.string.help_tip_tiff_extract_pages_step_1,
                R.string.help_tip_tiff_extract_pages_step_2,
                R.string.help_tip_tiff_extract_pages_step_3
            )
        ),
        tip(
            order = 224,
            id = "tiff-from-images",
            title = R.string.tiff_type_to_tiff,
            subtitle = R.string.tiff_type_to_tiff_sub,
            icon = TiffToolsScreen.Type.ImageToTiff().icon,
            category = HelpCategory.FilesAndMetadata,
            deepLink = TiffToolsScreen(type = TiffToolsScreen.Type.ImageToTiff()),
            description = R.string.help_tip_tiff_from_images_description,
            steps = listOf(
                R.string.help_tip_tiff_from_images_step_1,
                R.string.help_tip_tiff_from_images_step_2,
                R.string.help_tip_tiff_from_images_step_3
            )
        )
    )

}