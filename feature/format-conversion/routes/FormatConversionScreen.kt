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

package com.t8rin.imagetoolbox.feature.format_conversion.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageConvert
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class FormatConversionScreen(
    val uris: List<Uri>? = null
) : Screen.Tool(
    id = 25,
    title = R.string.format_conversion,
    subtitle = R.string.format_conversion_sub
) {
    override val group get() = Group.Edit
    override val order get() = 3
    override val simpleName get() = "Convert"
    override val icon get() = Icons.Outlined.ImageConvert
    override val twoToneIcon get() = Icons.TwoTone.ImageConvert
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_format_conversion)

    override fun ScreenInput.addScreens() {
        images(single = 3, multiple = 3) { FormatConversionScreen(uris) }
    }
}