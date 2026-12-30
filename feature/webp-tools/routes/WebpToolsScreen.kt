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

package com.t8rin.imagetoolbox.feature.webp_tools.presentation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Apng
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.CompareArrows
import com.t8rin.imagetoolbox.core.resources.icons.Gif
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.resources.icons.Webp
import com.t8rin.imagetoolbox.core.resources.icons.WebpBox
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WebpToolsScreen(
    @SerialName("dataType") override val type: Type? = null
) : Screen.Tool(
    id = 31,
    title = R.string.webp_tools,
    subtitle = R.string.webp_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 16
    override val simpleName get() = "WEBP_Tools"
    override val icon get() = Icons.Outlined.WebpBox
    override val twoToneIcon get() = Icons.TwoTone.WebpBox
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_webp_tools)

    override fun ScreenInput.addScreens() {
        if (extraDataType != null) return

        singleImage?.apply {
            if (firstFormat == ImageFormatGroup.Webp) {
                add(45, WebpToolsScreen(Type.WebpToImage(firstUri)))
                add(45, WebpToolsScreen(Type.WebpToGif(uris)))
                add(45, WebpToolsScreen(Type.WebpToApng(uris)))
            }
        }
        multipleImages?.apply {
            add(31, WebpToolsScreen(Type.ImageToWebp(uris)))
            if (extensions.all { "webp" in it }) {
                add(34, WebpToolsScreen(Type.WebpToGif(uris)))
                add(34, WebpToolsScreen(Type.WebpToApng(uris)))
            }
        }
        if (includeAllModes && commonFormat == ImageFormatGroup.Webp) {
            extra.add(2, WebpToolsScreen(Type.WebpToJxl(uris)))
            extra.add(2, WebpToolsScreen(Type.MergeWebp(uris)))
        }
    }

    @Serializable
    sealed class Type(
        @StringRes override val title: Int,
        @StringRes override val subtitle: Int
    ) : Screen.Mode {

        override val icon: ImageVector
            get() = when (this) {
                is WebpToImage -> Icons.Outlined.ArtTrack
                is WebpToGif -> Icons.Rounded.Gif
                is WebpToApng -> Icons.Rounded.Apng
                is WebpToJxl -> Icons.Filled.Jxl
                is ImageToWebp -> Icons.Rounded.Webp
                is MergeWebp -> Icons.Rounded.CompareArrows
            }

        @Serializable
        data class WebpToImage(
            val webpUri: Uri? = null
        ) : Type(
            title = R.string.webp_type_to_image,
            subtitle = R.string.webp_type_to_image_sub
        )

        @Serializable
        data class ImageToWebp(
            val imageUris: List<Uri>? = null
        ) : Type(
            title = R.string.webp_type_to_webp,
            subtitle = R.string.webp_type_to_webp_sub
        )

        @Serializable
        data class WebpToGif(
            val webpUris: List<Uri>? = null
        ) : Type(
            title = R.string.webp_type_to_gif,
            subtitle = R.string.webp_type_to_gif_sub
        )

        @Serializable
        data class WebpToApng(
            val webpUris: List<Uri>? = null
        ) : Type(
            title = R.string.webp_type_to_apng,
            subtitle = R.string.webp_type_to_apng_sub
        )

        @Serializable
        data class WebpToJxl(
            val webpUris: List<Uri>? = null
        ) : Type(
            title = R.string.webp_type_to_jxl,
            subtitle = R.string.webp_type_to_jxl_sub
        )

        @Serializable
        data class MergeWebp(
            val webpUris: List<Uri>? = null
        ) : Type(
            title = R.string.webp_type_merge,
            subtitle = R.string.webp_type_merge_sub
        )

        companion object {
            val entries by lazy {
                listOf(
                    ImageToWebp(),
                    WebpToImage(),
                    WebpToGif(),
                    WebpToApng(),
                    WebpToJxl(),
                    MergeWebp()
                )
            }
        }
    }
}