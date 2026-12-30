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

package com.t8rin.imagetoolbox.feature.limits_resize.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class LimitResizeScreen(
    val uris: List<Uri>? = null
) : Screen.Tool(
    id = 15,
    title = R.string.limits_resize,
    subtitle = R.string.limits_resize_sub
) {
    override val group get() = Group.Edit
    override val order get() = 7
    override val simpleName get() = "Limit_Resize"
    override val icon get() = Icons.Outlined.ImageResize
    override val twoToneIcon get() = Icons.TwoTone.ImageResize
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_limit_resize)

    override fun ScreenInput.addScreens() {
        images(single = 42, multiple = 25) { LimitResizeScreen(uris) }
    }
}