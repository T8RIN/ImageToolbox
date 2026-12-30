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

package com.t8rin.imagetoolbox.feature.multi_frame_fusion.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.JoinInner
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class MultiFrameFusionScreen(
    val uris: List<Uri>? = null
) : Screen.Tool(
    id = 77,
    title = R.string.multi_frame_fusion,
    subtitle = R.string.multi_frame_fusion_sub
) {
    override val group get() = Group.Create
    override val order get() = 14
    override val simpleName get() = "Multi_Frame_Fusion"
    override val icon get() = Icons.Outlined.JoinInner
    override val twoToneIcon get() = Icons.TwoTone.JoinInner
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_multi_frame_fusion)

    override fun ScreenInput.addScreens() {
        images(single = 20, multiple = 21) { MultiFrameFusionScreen(uris) }
    }
}