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

package com.t8rin.imagetoolbox.feature.resize_convert.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.MultipleImageEdit
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class ResizeAndConvertScreen(
    val uris: List<Uri>? = null
) : Screen.Tool(
    id = 1,
    title = R.string.resize_and_convert,
    subtitle = R.string.resize_and_convert_sub
) {
    override val group get() = Group.Edit
    override val order get() = 2
    override val simpleName get() = "Resize_And_Convert"
    override val icon get() = Icons.Outlined.MultipleImageEdit
    override val twoToneIcon get() = Icons.TwoTone.MultipleImageEdit
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_resize_and_convert)

    override fun ScreenInput.addScreens() {
        images(single = 2, multiple = 1) { ResizeAndConvertScreen(uris) }
    }
}