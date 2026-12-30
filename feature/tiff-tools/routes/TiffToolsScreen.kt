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

package com.t8rin.imagetoolbox.feature.tiff_tools.presentation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.Tiff
import com.t8rin.imagetoolbox.core.resources.icons.TiffBox
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TiffToolsScreen(
    @SerialName("dataType") override val type: Type? = null
) : Screen.Tool(
    id = 90,
    title = R.string.tiff_tools,
    subtitle = R.string.tiff_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 17
    override val simpleName get() = "TIFF_Tools"
    override val icon get() = Icons.Outlined.TiffBox
    override val twoToneIcon get() = Icons.TwoTone.TiffBox
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_tiff_tools)

    override fun ScreenInput.addScreens() {
        images(single = 28, multiple = 32) { TiffToolsScreen(Type.ImageToTiff(uris)) }
        singleImage?.apply {
            if (firstFormat == ImageFormatGroup.Tiff) {
                add(45, TiffToolsScreen(Type.TiffToImage(firstUri)))
            }
        }
    }

    @Serializable
    sealed class Type(
        @StringRes override val title: Int,
        @StringRes override val subtitle: Int
    ) : Screen.Mode {

        override val icon: ImageVector
            get() = when (this) {
                is TiffToImage -> Icons.Outlined.ArtTrack
                is ImageToTiff -> Icons.Rounded.Tiff
            }

        @Serializable
        data class TiffToImage(
            val tiffUri: Uri? = null
        ) : Type(
            title = R.string.tiff_type_to_image,
            subtitle = R.string.tiff_type_to_image_sub
        )

        @Serializable
        data class ImageToTiff(
            val imageUris: List<Uri>? = null
        ) : Type(
            title = R.string.tiff_type_to_tiff,
            subtitle = R.string.tiff_type_to_tiff_sub
        )

        companion object {
            val entries by lazy {
                listOf(
                    ImageToTiff(),
                    TiffToImage()
                )
            }
        }
    }
}