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

package com.t8rin.imagetoolbox.feature.load_net_image.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageDownload
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import kotlinx.serialization.Serializable

@Serializable
data class LoadNetImageScreen(
    val url: String = ""
) : Screen.Tool(
    id = 10,
    title = R.string.load_image_from_net,
    subtitle = R.string.load_image_from_net_sub
) {
    override val group get() = Group.Image
    override val order get() = 11
    override val simpleName get() = "Load_Net_Image"
    override val icon get() = Icons.Outlined.ImageDownload
    override val twoToneIcon get() = Icons.TwoTone.ImageDownload
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_load_net_image)

    override fun ScreenInput.addScreens() {
        text?.let { primary.add(2, LoadNetImageScreen(it)) }
    }
}