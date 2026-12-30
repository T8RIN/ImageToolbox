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

package com.t8rin.imagetoolbox.feature.gradient_maker.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class GradientMakerScreen(
    val uris: List<Uri>? = null
) : Screen.Tool(
    id = 18,
    title = R.string.gradient_maker,
    subtitle = R.string.gradient_maker_sub,
) {
    override val group get() = Group.Create
    override val order get() = 13
    override val simpleName get() = "Gradient_Maker"
    override val icon get() = Icons.Outlined.Gradient
    override val twoToneIcon get() = Icons.TwoTone.Gradient
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_gradient_maker)

    override fun ScreenInput.addScreens() {
        images(single = 24, multiple = 13) { GradientMakerScreen(uris) }
    }
}