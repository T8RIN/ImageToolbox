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

package com.t8rin.imagetoolbox.feature.usage_statistics.presentation.screenLogic

import androidx.compose.runtime.Composable
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.games.domain.ArcadeStatisticsRepository
import com.t8rin.imagetoolbox.core.games.domain.model.ArcadeGame
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.feature.arcade_games.presentation.ArcadeGamesScreen
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.ArcadeStatisticsContent
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.ArcadeStatisticsScreen
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class ArcadeStatisticsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    @Assisted private val onNavigate: (Screen) -> Unit,
    private val repository: ArcadeStatisticsRepository,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    override val screen get() = ArcadeStatisticsScreen

    val statistics = repository.statistics.stateIn(
        scope = componentScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    fun openGame(game: ArcadeGame) = onNavigate(ArcadeGamesScreen(game.name))

    fun resetStatistics() {
        componentScope.launch { repository.resetStatistics() }
    }

    @Composable
    override fun Content() = ArcadeStatisticsContent(this)
}
