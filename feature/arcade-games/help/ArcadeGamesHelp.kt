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

package com.t8rin.imagetoolbox.feature.arcade_games.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.StadiaController
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object ArcadeGamesHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 29,
            id = "arcade-games",
            title = R.string.arcade_games,
            subtitle = R.string.arcade_games_sub,
            icon = Icons.Outlined.StadiaController,
            category = HelpCategory.GettingStarted,
            deepLink = ArcadeGamesScreen(),
            steps = listOf(
                R.string.help_tip_arcade_games,
                R.string.help_tip_arcade_catalog,
                R.string.help_tip_arcade_statistics
            )
        )
    )

}