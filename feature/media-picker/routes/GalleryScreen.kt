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

package com.t8rin.imagetoolbox.feature.media_picker.presentation

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImagesMode
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import kotlinx.serialization.Serializable

@Serializable
data object GalleryScreen : Screen.Tool(
    id = 81,
    title = R.string.gallery_picker,
    subtitle = R.string.custom_gallery_sub
) {
    override val group get() = Group.Image
    override val order get() = 6
    override val simpleName get() = "Gallery"
    override val icon get() = Icons.Outlined.ImagesMode
    override val twoToneIcon get() = Icons.TwoTone.ImagesMode
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_gallery)
    override val canExpandSettings get() = false

    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.O)
    override val isAvailable get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
}