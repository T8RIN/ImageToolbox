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

package com.t8rin.imagetoolbox.feature.jxl_tools.presentation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Animation
import com.t8rin.imagetoolbox.core.resources.icons.Apng
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.CompareArrows
import com.t8rin.imagetoolbox.core.resources.icons.Gif
import com.t8rin.imagetoolbox.core.resources.icons.Jpg
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.resources.icons.Webp
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JxlToolsScreen(
    @SerialName("dataType") override val type: Type? = null
) : Screen.Tool(
    id = 23,
    title = R.string.jxl_tools,
    subtitle = R.string.jxl_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 14
    override val simpleName get() = "JXL_Tools"
    override val icon get() = Icons.Filled.Jxl
    override val twoToneIcon get() = Icons.Filled.Jxl
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_jxl_tools)

    override fun ScreenInput.addScreens() {
        if (extraDataType != null) return

        images(single = 38, multiple = 29) { JxlToolsScreen(Type.ImageToJxl(uris)) }
        singleImage?.apply {
            when (firstFormat) {
                ImageFormatGroup.Jpg -> add(45, JxlToolsScreen(Type.JpegToJxl(uris)))
                ImageFormatGroup.Jxl -> {
                    add(45, JxlToolsScreen(Type.JxlToJpeg(uris)))
                    add(45, JxlToolsScreen(Type.JxlToImage(firstUri)))
                }

                else -> Unit
            }
        }
        multipleImages?.apply {
            if (extensions.any { "jpg" in it || "jpeg" in it }) {
                add(28, JxlToolsScreen(Type.JpegToJxl(uris)))
            } else if (extensions.any { "jxl" in it }) {
                add(28, JxlToolsScreen(Type.JxlToJpeg(uris)))
                add(28, JxlToolsScreen(Type.JxlToImage(firstUri)))
            }
        }
        if (includeAllModes && commonFormat == ImageFormatGroup.Jxl) {
            extra.add(2, JxlToolsScreen(Type.JxlToGif(uris)))
            extra.add(2, JxlToolsScreen(Type.JxlToApng(uris)))
            extra.add(2, JxlToolsScreen(Type.JxlToWebp(uris)))
            extra.add(2, JxlToolsScreen(Type.MergeJxl(uris)))
        }
    }

    @Serializable
    sealed class Type(
        @StringRes override val title: Int,
        @StringRes override val subtitle: Int
    ) : Screen.Mode {

        override val icon: ImageVector
            get() = when (this) {
                is ImageToJxl -> Icons.Rounded.Animation
                is JpegToJxl -> Icons.Filled.Jxl
                is JxlToImage -> Icons.Outlined.ArtTrack
                is JxlToJpeg -> Icons.Outlined.Jpg
                is JxlToGif -> Icons.Rounded.Gif
                is JxlToApng -> Icons.Rounded.Apng
                is JxlToWebp -> Icons.Rounded.Webp
                is MergeJxl -> Icons.Rounded.CompareArrows
            }

        val isOverwriteBlocked: Boolean
            get() = when (this) {
                is JpegToJxl,
                is JxlToJpeg,
                is JxlToGif,
                is JxlToApng,
                is JxlToWebp -> true

                is JxlToImage,
                is ImageToJxl,
                is MergeJxl -> false
            }

        @Serializable
        data class JxlToJpeg(
            val jxlImageUris: List<Uri>? = null
        ) : Type(
            title = R.string.jxl_type_to_jpeg,
            subtitle = R.string.jxl_type_to_jpeg_sub
        )

        @Serializable
        data class JpegToJxl(
            val jpegImageUris: List<Uri>? = null
        ) : Type(
            title = R.string.jpeg_type_to_jxl,
            subtitle = R.string.jpeg_type_to_jxl_sub
        )

        @Serializable
        data class JxlToImage(
            val jxlUri: Uri? = null
        ) : Type(
            title = R.string.jxl_type_to_images,
            subtitle = R.string.jxl_type_to_images_sub
        )

        @Serializable
        data class ImageToJxl(
            val imageUris: List<Uri>? = null
        ) : Type(
            title = R.string.jxl_type_to_jxl,
            subtitle = R.string.jxl_type_to_jxl_sub
        )

        @Serializable
        data class JxlToGif(
            val jxlUris: List<Uri>? = null
        ) : Type(
            title = R.string.jxl_type_to_gif,
            subtitle = R.string.jxl_type_to_gif_sub
        )

        @Serializable
        data class JxlToApng(
            val jxlUris: List<Uri>? = null
        ) : Type(
            title = R.string.jxl_type_to_apng,
            subtitle = R.string.jxl_type_to_apng_sub
        )

        @Serializable
        data class JxlToWebp(
            val jxlUris: List<Uri>? = null
        ) : Type(
            title = R.string.jxl_type_to_webp,
            subtitle = R.string.jxl_type_to_webp_sub
        )

        @Serializable
        data class MergeJxl(
            val jxlUris: List<Uri>? = null
        ) : Type(
            title = R.string.jxl_type_merge,
            subtitle = R.string.jxl_type_merge_sub
        )

        companion object {
            val entries by lazy {
                listOf(
                    JpegToJxl(),
                    JxlToJpeg(),
                    JxlToImage(),
                    ImageToJxl(),
                    JxlToGif(),
                    JxlToApng(),
                    JxlToWebp(),
                    MergeJxl()
                )
            }
        }
    }
}