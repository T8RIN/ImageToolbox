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

package com.t8rin.imagetoolbox.feature.apng_tools.presentation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Apng
import com.t8rin.imagetoolbox.core.resources.icons.ApngBox
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.CompareArrows
import com.t8rin.imagetoolbox.core.resources.icons.Gif
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.resources.icons.Webp
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApngToolsScreen(
    @SerialName("dataType") override val type: Type? = null
) : Screen.Tool(
    id = 21,
    title = R.string.apng_tools,
    subtitle = R.string.apng_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 15
    override val simpleName get() = "APNG_Tools"
    override val icon get() = Icons.Outlined.ApngBox
    override val twoToneIcon get() = Icons.TwoTone.ApngBox
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_apng_tools)

    override fun ScreenInput.addScreens() {
        if (extraDataType != null) return

        images(single = 37, multiple = 30) { ApngToolsScreen(Type.ImageToApng(uris)) }
        singleImage?.apply {
            if (firstFormat == ImageFormatGroup.Png) {
                add(45, ApngToolsScreen(Type.ApngToImage(firstUri)))
                add(45, ApngToolsScreen(Type.ApngToGif(uris)))
                add(45, ApngToolsScreen(Type.ApngToWebp(uris)))
            }
        }
        multipleImages?.apply {
            if (extensions.all { "png" in it }) {
                add(33, ApngToolsScreen(Type.ApngToGif(uris)))
                add(33, ApngToolsScreen(Type.ApngToWebp(uris)))
            }
        }
        if (includeAllModes && commonFormat == ImageFormatGroup.Png) {
            extra.add(2, ApngToolsScreen(Type.ApngToJxl(uris)))
            extra.add(2, ApngToolsScreen(Type.MergeApng(uris)))
        }
    }

    @Serializable
    sealed class Type(
        @StringRes override val title: Int,
        @StringRes override val subtitle: Int
    ) : Screen.Mode {

        override val icon: ImageVector
            get() = when (this) {
                is ApngToImage -> Icons.Outlined.ArtTrack
                is ApngToGif -> Icons.Rounded.Gif
                is ApngToJxl -> Icons.Filled.Jxl
                is ApngToWebp -> Icons.Rounded.Webp
                is ImageToApng -> Icons.Rounded.Apng
                is MergeApng -> Icons.Rounded.CompareArrows
            }

        @Serializable
        data class ApngToImage(
            val apngUri: Uri? = null
        ) : Type(
            title = R.string.apng_type_to_image,
            subtitle = R.string.apng_type_to_image_sub
        )

        @Serializable
        data class ImageToApng(
            val imageUris: List<Uri>? = null
        ) : Type(
            title = R.string.apng_type_to_apng,
            subtitle = R.string.apng_type_to_apng_sub
        )

        @Serializable
        data class ApngToJxl(
            val apngUris: List<Uri>? = null
        ) : Type(
            title = R.string.apng_type_to_jxl,
            subtitle = R.string.apng_type_to_jxl_sub
        )

        @Serializable
        data class ApngToGif(
            val apngUris: List<Uri>? = null
        ) : Type(
            title = R.string.apng_type_to_gif,
            subtitle = R.string.apng_type_to_gif_sub
        )

        @Serializable
        data class ApngToWebp(
            val apngUris: List<Uri>? = null
        ) : Type(
            title = R.string.apng_type_to_webp,
            subtitle = R.string.apng_type_to_webp_sub
        )

        @Serializable
        data class MergeApng(
            val apngUris: List<Uri>? = null
        ) : Type(
            title = R.string.apng_type_merge,
            subtitle = R.string.apng_type_merge_sub
        )

        companion object {
            val entries by lazy {
                listOf(
                    ImageToApng(),
                    ApngToImage(),
                    ApngToGif(),
                    ApngToWebp(),
                    ApngToJxl(),
                    MergeApng()
                )
            }
        }
    }
}