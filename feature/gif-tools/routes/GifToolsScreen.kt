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

package com.t8rin.imagetoolbox.feature.gif_tools.presentation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Apng
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.CompareArrows
import com.t8rin.imagetoolbox.core.resources.icons.Gif
import com.t8rin.imagetoolbox.core.resources.icons.GifBox
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.resources.icons.Webp
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GifToolsScreen(
    @SerialName("dataType") override val type: Type? = null
) : Screen.Tool(
    id = 20,
    title = R.string.gif_tools,
    subtitle = R.string.gif_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 8
    override val simpleName get() = "GIF_Tools"
    override val icon get() = Icons.Outlined.GifBox
    override val twoToneIcon get() = Icons.TwoTone.GifBox
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_gif_tools)

    override fun ScreenInput.addScreens() {
        images(single = 30, multiple = 19) { GifToolsScreen(Type.ImageToGif(uris)) }
        if (extraDataType != ExtraDataType.Gif) return

        primary.add(1, GifToolsScreen(Type.GifToImage(firstUri)))
        primary.add(2, GifToolsScreen(Type.GifToApng(uris)))
        primary.add(3, GifToolsScreen(Type.GifToJxl(uris)))
        primary.add(4, GifToolsScreen(Type.GifToWebp(uris)))
        if (includeAllModes) extra.add(1, GifToolsScreen(Type.MergeGif(uris)))
    }

    @Serializable
    sealed class Type(
        @StringRes override val title: Int,
        @StringRes override val subtitle: Int
    ) : Screen.Mode {

        override val icon: ImageVector
            get() = when (this) {
                is MergeGif -> Icons.Rounded.CompareArrows
                is GifToImage -> Icons.Outlined.ArtTrack
                is GifToApng -> Icons.Rounded.Apng
                is GifToJxl -> Icons.Filled.Jxl
                is ImageToGif -> Icons.Rounded.Gif
                is GifToWebp -> Icons.Rounded.Webp
            }

        @Serializable
        data class GifToImage(
            val gifUri: Uri? = null
        ) : Type(
            title = R.string.gif_type_to_image,
            subtitle = R.string.gif_type_to_image_sub
        )

        @Serializable
        data class MergeGif(
            val gifUris: List<Uri>? = null
        ) : Type(
            title = R.string.gif_type_merge,
            subtitle = R.string.gif_type_merge_sub
        )

        @Serializable
        data class ImageToGif(
            val imageUris: List<Uri>? = null
        ) : Type(
            title = R.string.gif_type_to_gif,
            subtitle = R.string.gif_type_to_gif_sub
        )

        @Serializable
        data class GifToJxl(
            val gifUris: List<Uri>? = null
        ) : Type(
            title = R.string.gif_type_to_jxl,
            subtitle = R.string.gif_type_to_jxl_sub
        )

        @Serializable
        data class GifToApng(
            val gifUris: List<Uri>? = null
        ) : Type(
            title = R.string.gif_type_to_apng,
            subtitle = R.string.gif_type_to_apng_sub
        )

        @Serializable
        data class GifToWebp(
            val gifUris: List<Uri>? = null
        ) : Type(
            title = R.string.gif_type_to_webp,
            subtitle = R.string.gif_type_to_webp_sub
        )

        companion object {
            val entries by lazy {
                listOf(
                    ImageToGif(),
                    GifToImage(),
                    GifToApng(),
                    GifToJxl(),
                    GifToWebp(),
                    MergeGif(),
                )
            }
        }
    }
}