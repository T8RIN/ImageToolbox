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

package com.t8rin.imagetoolbox.feature.palette_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.PaletteSwatch
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class PaletteToolsScreen(
    val uri: Uri? = null
) : Screen.Tool(
    id = 12,
    title = R.string.palette_tools,
    subtitle = R.string.palette_tools_sub
) {
    override val group get() = Group.Image
    override val order get() = 10
    override val simpleName get() = "Palette_Tools"
    override val icon get() = Icons.Outlined.PaletteSwatch
    override val twoToneIcon get() = Icons.TwoTone.PaletteSwatch
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_palette_tools)

    override fun ScreenInput.addScreens() {
        singleImage?.add(35, PaletteToolsScreen(firstUri))
    }
}