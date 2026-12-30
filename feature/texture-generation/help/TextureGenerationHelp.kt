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

package com.t8rin.imagetoolbox.texture_generation.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Brick
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip
import com.t8rin.imagetoolbox.texture_generation.domain.model.TextureFilterType
import com.t8rin.imagetoolbox.texture_generation.presentation.components.categoryTitle
import com.t8rin.imagetoolbox.texture_generation.presentation.components.helpDescription
import com.t8rin.imagetoolbox.texture_generation.presentation.components.parameterTitles
import com.t8rin.imagetoolbox.texture_generation.presentation.components.titleRes

internal object TextureGenerationHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 50,
            id = "texture-generation",
            title = R.string.help_tip_texture_generation_title,
            subtitle = R.string.help_tip_texture_generation_subtitle,
            icon = Icons.Outlined.Brick,
            category = HelpCategory.CreativeTools,
            deepLink = TextureGenerationScreen(),
            pageTitle = R.string.help_tip_texture_generation_page_title,
            description = R.string.help_tip_texture_generation_description,
            steps = listOf(
                R.string.help_tip_texture_generation_step_1,
                R.string.help_tip_texture_generation_step_2,
                R.string.help_tip_texture_generation_geometry,
                R.string.help_tip_texture_generation_variation,
                R.string.help_tip_texture_generation_step_3
            )
        )
    ) + textureTips()

    private fun textureTips() = TextureFilterType.entries.map { type ->
        tip(
            order = 400,
            id = "texture-${type.name}",
            title = type.titleRes(),
            subtitle = type.categoryTitle,
            icon = Icons.Outlined.Brick,
            category = HelpCategory.Textures,
            deepLink = TextureGenerationScreen(preset = type.name),
            searchKeywords = type.parameterTitles(),
            description = type.helpDescription,
            steps = when {
                type.isRaymarch -> listOf(R.string.help_tip_texture_camera)
                type == TextureFilterType.Maze -> listOf(R.string.help_tip_texture_maze_algorithm)
                else -> emptyList()
            }
        )
    }

}