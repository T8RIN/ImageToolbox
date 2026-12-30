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

package com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic

import androidx.compose.runtime.Composable
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.settings.presentation.model.key
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.navigation.AssistantContext
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenHost
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsCategoryContent
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsContent
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsScreen
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class SettingsScreenComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted override val screen: SettingsScreen,
    @Assisted host: ScreenHost,
    settingsComponentFactory: SettingsComponent.Factory
) : ScreenComponent {

    private val component = settingsComponentFactory(
        componentContext = componentContext,
        onTryGetUpdate = host.onTryGetUpdate,
        onNavigate = host::navigateToNew,
        isUpdateAvailable = host.isUpdateAvailable,
        onGoBack = host::navigateBack,
        initialSearchQuery = screen.searchQuery,
        targetSetting = screen.targetSetting
    )

    override fun assistantContext() = AssistantContext(
        source = SettingsScreen(component.searchKeyword, component.targetSetting),
        settingKey = (component.filteredSettings?.singleOrNull()?.second
            ?: component.targetSetting)?.key()
    )

    @Composable
    override fun Content() {
        val settingsState = LocalSettingsState.current
        val category = settingsState.settingsGroups.firstOrNull {
            component.targetSetting in it.settingsList
        }.takeIf { settingsState.useCategorizedSettings }

        if (category != null) {
            SettingsCategoryContent(component, category.id)
        } else {
            SettingsContent(component)
        }
    }
}