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

package com.t8rin.imagetoolbox.feature.help.presentation.screenLogic

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.settings.domain.SettingsInteractor
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.searchText
import com.t8rin.imagetoolbox.feature.help.domain.HelpRepository
import com.t8rin.imagetoolbox.feature.help.domain.model.HelpCategory
import com.t8rin.imagetoolbox.feature.help.domain.model.HelpTip
import com.t8rin.imagetoolbox.feature.help.presentation.components.HelpState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.Locale

class HelpComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted("categoryName") initialCategory: String?,
    @Assisted("tipId") initialTipId: String?,
    @Assisted val showButtonHint: Boolean,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    helpRepository: HelpRepository,
    resourceManager: ResourceManager,
    private val settingsInteractor: SettingsInteractor,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ResourceManager by resourceManager {

    private val baseTips: List<HelpTip> = initialCategory
        ?.let(helpRepository::getCategory)
        ?.let(helpRepository::getTipsForCategory)
        ?: helpRepository.tips

    private val _isSearching: MutableState<Boolean> = mutableStateOf(false)
    val isSearching by _isSearching

    private val _searchKeyword: MutableState<String> = mutableStateOf("")
    val searchKeyword by _searchKeyword

    private val _filteredTips: MutableState<List<HelpTip>> = mutableStateOf(baseTips)
    val filteredTips by _filteredTips

    val state: HelpState = run {
        initialTipId?.let(helpRepository::getTip)?.let {
            return@run HelpState.TutorialDetails(it)
        }

        initialCategory?.let(helpRepository::getCategory)?.let {
            return@run HelpState.TutorialCategory(it)
        }

        HelpState.Categories(helpRepository.categories)
    }

    fun openCategory(category: HelpCategory) {
        onNavigate(
            Screen.Help(
                categoryName = category.key
            )
        )
    }

    fun openTip(tip: HelpTip) {
        onNavigate(
            Screen.Help(
                categoryName = tip.category.key,
                tipId = tip.id
            )
        )
    }

    fun dismissHelpTipsButtonHint(hideButton: Boolean) {
        componentScope.launch {
            settingsInteractor.dismissHelpTipsButtonHint(hideButton)
        }
    }

    fun updateIsSearching(isSearching: Boolean) {
        _isSearching.value = isSearching
        if (!isSearching) updateSearch("")
    }

    fun updateSearch(keyword: String) {
        _searchKeyword.value = keyword
        if (keyword.isBlank()) {
            cancelImageLoading()
            _filteredTips.value = baseTips
            return
        }

        debouncedImageCalculation(delay = 350) {
            val query = keyword.trim()
            val words = query.split(Regex("\\s+"))
            val tips = baseTips.filter {
                currentCoroutineContext().ensureActive()
                it.matchesSearch(words)
            }.sortedByDescending { it.titleOverride.equals(query, ignoreCase = true) }
            if (keyword == searchKeyword) _filteredTips.value = tips
        }
    }

    private fun HelpTip.matchesSearch(words: List<String>): Boolean {
        val resources = buildSet {
            add(title)
            add(subtitle)
            add(category.title)
            add(category.subtitle)
            addAll(searchKeywords)
            pages.forEach { page ->
                add(page.title)
                add(page.description)
                addAll(page.steps)
            }
            (deepLink as? Screen.Settings)?.targetSetting?.let { setting ->
                add(setting.title)
                setting.subtitle?.let(::add)
                SettingsGroup.entries.firstOrNull { setting in it.settingsList }?.let {
                    add(it.titleId)
                }
            }
        }
        val text = resources.joinToString(" ") {
            getString(it) + " " + getStringLocalized(it, Locale.ENGLISH.language)
        } + " " + deepLink?.searchText(::getString).orEmpty() + " " +
                deepLink?.searchText { getStringLocalized(it, Locale.ENGLISH.language) }.orEmpty()

        return words.all {
            text.contains(it, ignoreCase = true) || titleOverride?.contains(
                it,
                ignoreCase = true
            ) == true
        }
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            @Assisted("categoryName")
            initialCategory: String?,
            @Assisted("tipId")
            initialTipId: String?,
            showButtonHint: Boolean,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): HelpComponent
    }
}
