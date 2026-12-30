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

package com.t8rin.imagetoolbox.feature.help.data

import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.help.domain.HelpRepository
import javax.inject.Inject

internal class HelpRepositoryImpl @Inject constructor(
    contributors: Set<@JvmSuppressWildcards HelpContributor>
) : HelpRepository {

    override val categories: List<HelpCategory> = HelpCategory.entries

    override val tips: List<HelpTip> = contributors
        .map { it.tips() }
        .filter { it.isNotEmpty() }
        .sortedWith(compareBy(firstTipComparator) { it.first() })
        .flatten()
        .sortedBy { it.category in referenceCategories }

    private val tipsById = buildMap {
        tips.forEach { tip ->
            check(put(tip.id, tip) == null) { "Duplicate help tip ${tip.id}" }
        }
    }

    override fun getTipsForCategory(category: HelpCategory): List<HelpTip> = tips.filter {
        it.category == category
    }

    override fun getTip(id: String): HelpTip? = tipsById[id]

    override fun getCategory(categoryKey: String): HelpCategory? = categories.firstOrNull {
        it.key == categoryKey
    }

    private companion object {
        val firstTipComparator = compareBy<HelpTip>(
            HelpTip::category,
            { it.deepLink?.isStackRoot != true },
            { it.deepLink is Screen.Page },
            { it.deepLink?.id },
            HelpTip::id
        )

        val referenceCategories = setOf(
            HelpCategory.Filters,
            HelpCategory.Textures,
            HelpCategory.AiModels
        )
    }
}