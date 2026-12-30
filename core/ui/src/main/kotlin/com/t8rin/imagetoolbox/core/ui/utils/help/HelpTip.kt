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

package com.t8rin.imagetoolbox.core.ui.utils.help

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.ImageConvert
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen

data class HelpTip(
    val id: String,
    val title: Int,
    val subtitle: Int,
    val icon: ImageVector,
    val category: HelpCategory,
    val pages: List<HelpPage>,
    val deepLink: Screen? = null,
    val isCompleteWorkflow: Boolean = false,
    val titleOverride: String? = null,
    val searchKeywords: List<Int> = emptyList(),
    val order: Int = Int.MAX_VALUE
)

fun tip(
    id: String,
    @StringRes title: Int,
    @StringRes subtitle: Int,
    icon: ImageVector,
    category: HelpCategory,
    @StringRes pageTitle: Int = title,
    @StringRes description: Int = subtitle,
    steps: List<Int>,
    deepLink: Screen? = null,
    isCompleteWorkflow: Boolean = false,
    titleOverride: String? = null,
    searchKeywords: List<Int> = emptyList(),
    order: Int = Int.MAX_VALUE
) = HelpTip(
    id = id,
    title = title,
    subtitle = subtitle,
    icon = icon,
    category = category,
    pages = listOf(
        HelpPage(
            title = pageTitle,
            description = description,
            steps = steps
        )
    ),
    deepLink = deepLink,
    isCompleteWorkflow = isCompleteWorkflow,
    titleOverride = titleOverride,
    searchKeywords = searchKeywords,
    order = order
)

fun formatTip(
    order: Int,
    id: String,
    @StringRes title: Int,
    @StringRes subtitle: Int,
    @StringRes description: Int,
    steps: List<Int>,
    deepLink: Screen
) = tip(
    order = order,
    id = id,
    title = title,
    subtitle = subtitle,
    icon = Icons.Outlined.ImageConvert,
    category = HelpCategory.ImageFormats,
    description = description,
    steps = steps,
    deepLink = deepLink
)

fun modelTip(
    order: Int,
    id: String,
    title: String,
    @StringRes description: Int,
    screen: Screen
) = tip(
    order = order,
    id = "model-$id",
    title = screen.title,
    subtitle = screen.title,
    description = description,
    titleOverride = title,
    icon = screen.icon ?: Icons.Outlined.Neurology,
    category = HelpCategory.AiModels,
    deepLink = screen,
    steps = emptyList()
)