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

package com.t8rin.imagetoolbox.feature.single_edit.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageEdit
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class SingleEditScreen(
    val uri: Uri? = null
) : Screen.Tool(
    id = 0,
    title = R.string.single_edit,
    subtitle = R.string.single_edit_sub
) {
    override val group get() = Group.Edit
    override val order get() = 1
    override val simpleName get() = "Single_Edit"
    override val icon get() = Icons.Outlined.ImageEdit
    override val twoToneIcon get() = Icons.TwoTone.ImageEdit
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_single_edit)

    override fun ScreenInput.addScreens() {
        singleImage?.add(1, SingleEditScreen(firstUri))
    }
}