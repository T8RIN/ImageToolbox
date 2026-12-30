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

@file:Suppress("PLUGIN_IS_NOT_ENABLED")

package com.t8rin.imagetoolbox.core.ui.utils.navigation

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.games.presentation.components.utils.ArcadeGameRegistry
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Album
import com.t8rin.imagetoolbox.core.resources.icons.AnimatedImages
import com.t8rin.imagetoolbox.core.resources.icons.Animation
import com.t8rin.imagetoolbox.core.resources.icons.Apng
import com.t8rin.imagetoolbox.core.resources.icons.ApngBox
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.Ascii
import com.t8rin.imagetoolbox.core.resources.icons.AudioFile
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Base64
import com.t8rin.imagetoolbox.core.resources.icons.Bolt
import com.t8rin.imagetoolbox.core.resources.icons.Brick
import com.t8rin.imagetoolbox.core.resources.icons.BubbleDelete
import com.t8rin.imagetoolbox.core.resources.icons.Build
import com.t8rin.imagetoolbox.core.resources.icons.CenterFocusStrong
import com.t8rin.imagetoolbox.core.resources.icons.ClosedCaptionAdd
import com.t8rin.imagetoolbox.core.resources.icons.Collage
import com.t8rin.imagetoolbox.core.resources.icons.Compare
import com.t8rin.imagetoolbox.core.resources.icons.CompareArrows
import com.t8rin.imagetoolbox.core.resources.icons.Compress
import com.t8rin.imagetoolbox.core.resources.icons.Counter
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.Curve
import com.t8rin.imagetoolbox.core.resources.icons.DarkMode
import com.t8rin.imagetoolbox.core.resources.icons.DeleteSweep
import com.t8rin.imagetoolbox.core.resources.icons.DocumentScanner
import com.t8rin.imagetoolbox.core.resources.icons.Draw
import com.t8rin.imagetoolbox.core.resources.icons.Encrypted
import com.t8rin.imagetoolbox.core.resources.icons.Eraser
import com.t8rin.imagetoolbox.core.resources.icons.EvShadow
import com.t8rin.imagetoolbox.core.resources.icons.Exif
import com.t8rin.imagetoolbox.core.resources.icons.ExifEdit
import com.t8rin.imagetoolbox.core.resources.icons.Eyedropper
import com.t8rin.imagetoolbox.core.resources.icons.FamilyStar
import com.t8rin.imagetoolbox.core.resources.icons.FilePresent
import com.t8rin.imagetoolbox.core.resources.icons.FileRename
import com.t8rin.imagetoolbox.core.resources.icons.FilterBAndW
import com.t8rin.imagetoolbox.core.resources.icons.FilterFrames
import com.t8rin.imagetoolbox.core.resources.icons.FindInPage
import com.t8rin.imagetoolbox.core.resources.icons.FolderZip
import com.t8rin.imagetoolbox.core.resources.icons.FormatPaintVariant
import com.t8rin.imagetoolbox.core.resources.icons.Gif
import com.t8rin.imagetoolbox.core.resources.icons.GifBox
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.resources.icons.GridOn
import com.t8rin.imagetoolbox.core.resources.icons.HashTag
import com.t8rin.imagetoolbox.core.resources.icons.HorizontalSplit
import com.t8rin.imagetoolbox.core.resources.icons.HouseholdSupplies
import com.t8rin.imagetoolbox.core.resources.icons.Hub
import com.t8rin.imagetoolbox.core.resources.icons.ImageCombine
import com.t8rin.imagetoolbox.core.resources.icons.ImageConvert
import com.t8rin.imagetoolbox.core.resources.icons.ImageDownload
import com.t8rin.imagetoolbox.core.resources.icons.ImageEdit
import com.t8rin.imagetoolbox.core.resources.icons.ImageOverlay
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.resources.icons.ImageSearch
import com.t8rin.imagetoolbox.core.resources.icons.ImageWeight
import com.t8rin.imagetoolbox.core.resources.icons.ImagesMode
import com.t8rin.imagetoolbox.core.resources.icons.JoinInner
import com.t8rin.imagetoolbox.core.resources.icons.Jpg
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.resources.icons.KeyVariant
import com.t8rin.imagetoolbox.core.resources.icons.Labs
import com.t8rin.imagetoolbox.core.resources.icons.Landscape
import com.t8rin.imagetoolbox.core.resources.icons.Manga
import com.t8rin.imagetoolbox.core.resources.icons.MotionPhotosAuto
import com.t8rin.imagetoolbox.core.resources.icons.MotionPhotosOn
import com.t8rin.imagetoolbox.core.resources.icons.Movie
import com.t8rin.imagetoolbox.core.resources.icons.MultipleImageEdit
import com.t8rin.imagetoolbox.core.resources.icons.MusicAdd
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.resources.icons.NoiseAlt
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.PaletteSwatch
import com.t8rin.imagetoolbox.core.resources.icons.Panorama
import com.t8rin.imagetoolbox.core.resources.icons.PauseCircle
import com.t8rin.imagetoolbox.core.resources.icons.Pdf
import com.t8rin.imagetoolbox.core.resources.icons.Preview
import com.t8rin.imagetoolbox.core.resources.icons.Print
import com.t8rin.imagetoolbox.core.resources.icons.QrCode
import com.t8rin.imagetoolbox.core.resources.icons.RebaseEdit
import com.t8rin.imagetoolbox.core.resources.icons.Repeat
import com.t8rin.imagetoolbox.core.resources.icons.ReplaceAudio
import com.t8rin.imagetoolbox.core.resources.icons.Rotate90Cw
import com.t8rin.imagetoolbox.core.resources.icons.Scanner
import com.t8rin.imagetoolbox.core.resources.icons.Scissors
import com.t8rin.imagetoolbox.core.resources.icons.ScissorsSmall
import com.t8rin.imagetoolbox.core.resources.icons.ShieldLock
import com.t8rin.imagetoolbox.core.resources.icons.Speed
import com.t8rin.imagetoolbox.core.resources.icons.SplitAlt
import com.t8rin.imagetoolbox.core.resources.icons.Stacks
import com.t8rin.imagetoolbox.core.resources.icons.StadiaController
import com.t8rin.imagetoolbox.core.resources.icons.Stylus
import com.t8rin.imagetoolbox.core.resources.icons.Svg
import com.t8rin.imagetoolbox.core.resources.icons.SwapVerticalCircle
import com.t8rin.imagetoolbox.core.resources.icons.TagText
import com.t8rin.imagetoolbox.core.resources.icons.Terminal
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.resources.icons.Texture
import com.t8rin.imagetoolbox.core.resources.icons.Tiff
import com.t8rin.imagetoolbox.core.resources.icons.TiffBox
import com.t8rin.imagetoolbox.core.resources.icons.Unarchive
import com.t8rin.imagetoolbox.core.resources.icons.VectorPolyline
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.resources.icons.VideoSettings
import com.t8rin.imagetoolbox.core.resources.icons.ViewQuilt
import com.t8rin.imagetoolbox.core.resources.icons.VolumeOff
import com.t8rin.imagetoolbox.core.resources.icons.WallArt
import com.t8rin.imagetoolbox.core.resources.icons.WallpaperAlt
import com.t8rin.imagetoolbox.core.resources.icons.Watermark
import com.t8rin.imagetoolbox.core.resources.icons.WatermarkAlt
import com.t8rin.imagetoolbox.core.resources.icons.Waves
import com.t8rin.imagetoolbox.core.resources.icons.Webp
import com.t8rin.imagetoolbox.core.resources.icons.WebpBox
import com.t8rin.imagetoolbox.core.settings.presentation.model.Setting
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import android.net.Uri as AndroidUri

@Serializable
@Stable
@Immutable
sealed class Screen(
    open val id: Int,
    @StringRes val title: Int,
    @StringRes val subtitle: Int
) {

    abstract val simpleName: String

    open val icon: ImageVector? get() = null
    open val twoToneIcon: ImageVector? get() = null
    open val isBetaFeature: Boolean get() = false
    open val canExpandSettings: Boolean get() = id >= 0
    open val replaceOnNavigate: Boolean get() = group == Group.Pdf || group == Group.Video

    internal open val acceptsImages: Boolean get() = false
    internal open val group: Group? get() = null
    internal open val order: Int get() = Int.MAX_VALUE
    internal open val searchKeywordsRes: List<Int> get() = emptyList()

    @Serializable
    data class LibraryDetails(
        val name: String,
        val htmlDescription: String,
        val link: String?
    ) : Screen(
        id = -5,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Library_Details"
    }

    @Serializable
    data object LibrariesInfo : Screen(
        id = -4,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Libraries_Info"
    }

    @Serializable
    data object AppLogs : Screen(
        id = -6,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "App_Logs"
    }

    @Serializable
    data class Help(
        val categoryName: String? = null,
        val tipId: String? = null,
        val showButtonHint: Boolean = false
    ) : Screen(
        id = -7,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Help_Tips"
    }

    @Serializable
    data class Assistant(
        val source: Screen? = null,
        val settingKey: String? = null,
        val parameters: Map<String, String> = emptyMap(),
        val selectedUris: List<Uri> = emptyList()
    ) : Screen(
        id = -10,
        title = R.string.ai_assistant,
        subtitle = R.string.ai_assistant_subtitle
    ) {
        override val simpleName get() = "AI_Assistant"
        override val icon get() = Icons.Outlined.Neurology
        override val twoToneIcon get() = Icons.TwoTone.Neurology
    }

    @Serializable
    data object UsageStatistics : Screen(
        id = -8,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Usage_Statistics"
    }

    @Serializable
    data object StorageUsage : Screen(
        id = -13,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Storage_Usage"
    }

    @Serializable
    data object ArcadeStatistics : Screen(
        id = -11,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Arcade_Statistics"
    }

    @Serializable
    data class Settings(
        val searchQuery: String = "",
        val targetSetting: Setting? = null
    ) : Screen(
        id = -3,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Settings"
    }

    @Serializable
    data class SettingsCategory(
        val categoryId: Int
    ) : Screen(
        id = -9,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Settings_Category"
    }

    @Serializable
    data class ThemeEditor(
        val importUri: String? = null
    ) : Screen(
        id = -12,
        title = R.string.app_themes,
        subtitle = 0
    ) {
        override val simpleName get() = "Theme_Editor"
    }

    @Serializable
    data object EasterEgg : Screen(
        id = -2,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Easter_Egg"
    }

    @Serializable
    data object Main : Screen(
        id = -1,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Main"
    }

    @Serializable
    data class SingleEdit(
        val uri: Uri? = null
    ) : Screen(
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
    }

    @Serializable
    data class ResizeAndConvert(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 1,
        title = R.string.resize_and_convert,
        subtitle = R.string.resize_and_convert_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 2
        override val simpleName get() = "Resize_And_Convert"
        override val icon get() = Icons.Outlined.MultipleImageEdit
        override val twoToneIcon get() = Icons.TwoTone.MultipleImageEdit
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_resize_and_convert)
    }

    @Serializable
    data class WeightResize(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 2,
        title = R.string.by_bytes_resize,
        subtitle = R.string.by_bytes_resize_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 6
        override val simpleName get() = "Resize_By_Bytes"
        override val icon get() = Icons.Outlined.ImageWeight
        override val twoToneIcon get() = Icons.TwoTone.ImageWeight
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_weight_resize)
    }

    @Serializable
    data class Crop(
        val uri: Uri? = null
    ) : Screen(
        id = 3,
        title = R.string.crop,
        subtitle = R.string.crop_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 4
        override val simpleName get() = "Crop"
        override val icon get() = Icons.Rounded.CropSmall
        override val twoToneIcon get() = Icons.TwoTone.CropSmall
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_crop)
    }

    @Serializable
    data class Filter(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 4,
        title = R.string.filter,
        subtitle = R.string.filter_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 1
        override val simpleName get() = "Filter"
        override val icon get() = Icons.Outlined.AutoFixHigh
        override val twoToneIcon get() = Icons.TwoTone.AutoFixHigh
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_filter)

        @Serializable
        sealed class Type(
            @StringRes val title: Int,
            @StringRes val subtitle: Int
        ) {

            val icon: ImageVector
                get() = when (this) {
                    is Masking -> Icons.Outlined.Texture
                    is Basic -> Icons.Outlined.AutoFixHigh
                }

            @Serializable
            data class Masking(
                val uri: Uri? = null
            ) : Type(
                title = R.string.mask_filter,
                subtitle = R.string.mask_filter_sub
            )

            @Serializable
            data class Basic(
                val uris: List<Uri>? = null,
                val filterKey: String? = null
            ) : Type(
                title = R.string.full_filter,
                subtitle = R.string.full_filter_sub
            )

            companion object {
                val entries by lazy {
                    listOf(
                        Basic(),
                        Masking()
                    )
                }
            }
        }
    }

    @Serializable
    data class Draw(
        val uri: Uri? = null
    ) : Screen(
        id = 5,
        title = R.string.draw,
        subtitle = R.string.draw_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 2
        override val simpleName get() = "Draw"
        override val icon get() = Icons.Outlined.Draw
        override val twoToneIcon get() = Icons.TwoTone.Draw
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_draw)
    }

    @Serializable
    data class Cipher(
        val uri: Uri? = null
    ) : Screen(
        id = 6,
        title = R.string.cipher,
        subtitle = R.string.cipher_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 9
        override val simpleName get() = "Cipher"
        override val icon get() = Icons.Outlined.Encrypted
        override val twoToneIcon get() = Icons.TwoTone.Encrypted
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_cipher)
    }

    @Serializable
    data class EraseBackground(
        val uri: Uri? = null
    ) : Screen(
        id = 7,
        title = R.string.background_remover,
        subtitle = R.string.background_remover_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 3
        override val simpleName get() = "Erase_Background"
        override val icon get() = Icons.Rounded.Eraser
        override val twoToneIcon get() = Icons.TwoTone.Eraser
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_erase_background)
    }

    @Serializable
    data class ImagePreview(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 8,
        title = R.string.image_preview,
        subtitle = R.string.image_preview_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 7
        override val simpleName get() = "Image_Preview"
        override val icon get() = Icons.Outlined.Landscape
        override val twoToneIcon get() = Icons.TwoTone.Landscape
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_image_preview)
    }

    @Serializable
    data class ImageStitching(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 9,
        title = R.string.image_stitching,
        subtitle = R.string.image_stitching_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 9
        override val simpleName get() = "Image_Stitching"
        override val icon get() = Icons.Rounded.ImageCombine
        override val twoToneIcon get() = Icons.TwoTone.ImageCombine
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_image_stitching)
    }

    @Serializable
    data class LoadNetImage(
        val url: String = ""
    ) : Screen(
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
    }

    @Serializable
    data class PickColorFromImage(
        val uri: Uri? = null
    ) : Screen(
        id = 11,
        title = R.string.pick_color,
        subtitle = R.string.pick_color_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 1
        override val simpleName get() = "Pick_Color_From_Image"
        override val icon get() = Icons.Outlined.Eyedropper
        override val twoToneIcon get() = Icons.TwoTone.Eyedropper
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_pick_color_from_image)
    }

    @Serializable
    data class PaletteTools(
        val uri: Uri? = null
    ) : Screen(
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
    }

    @Serializable
    data class DeleteExif(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 13,
        title = R.string.delete_exif,
        subtitle = R.string.delete_exif_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 9
        override val simpleName get() = "Delete_Exif"
        override val icon get() = Icons.Outlined.Exif
        override val twoToneIcon get() = Icons.TwoTone.Exif
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_delete_exif)
    }

    @Serializable
    data class Compare(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 14,
        title = R.string.compare,
        subtitle = R.string.compare_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 3
        override val simpleName get() = "Compare"
        override val icon get() = Icons.Outlined.Compare
        override val twoToneIcon get() = Icons.TwoTone.Compare
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_compare)
    }

    @Serializable
    data class LimitResize(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 15,
        title = R.string.limits_resize,
        subtitle = R.string.limits_resize_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 7
        override val simpleName get() = "Limit_Resize"
        override val icon get() = Icons.Outlined.ImageResize
        override val twoToneIcon get() = Icons.TwoTone.ImageResize
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_limit_resize)
    }

    @Serializable
    data object VideoTools : Screen(
        id = 93,
        title = R.string.video_tools,
        subtitle = R.string.video_tools_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 2
        override val simpleName get() = "Video_Tools"
        override val icon get() = Icons.Outlined.VideoLibrary
        override val twoToneIcon get() = Icons.TwoTone.VideoLibrary
        override val searchKeywordsRes
            get() = listOf(
                R.string.edit,
                R.string.video_filters,
                R.string.convert_video,
                R.string.trim_video,
                R.string.merge_video
            )

        val options: List<Screen> get() = Group.Video.screens

        fun options(uris: List<AndroidUri>?): List<Screen> {
            if (uris == null) return options

            return options.mapNotNull { screen ->
                when (screen) {
                    is FromAnimation, is AudioToVideo, is MotionPhoto -> screen.takeIf { uris.isEmpty() }
                    else -> screen.withInput(uris)
                }
            }
        }

        @Serializable
        data class Preview(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 136,
            title = R.string.video_preview,
            subtitle = R.string.video_preview_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 5
            override val simpleName get() = "VideoTools_Preview"
            override val icon get() = Icons.Outlined.Preview
            override val twoToneIcon get() = Icons.TwoTone.Preview
            override val searchKeywordsRes
                get() = listOf(
                    R.string.search_keywords_image_preview,
                    R.string.play,
                    R.string.help_tip_video_preview_step_1
                )
            override val replaceOnNavigate get() = false
        }

        @Serializable
        data class Trim(
            val uri: Uri? = null
        ) : Screen(
            id = 94,
            title = R.string.trim_video,
            subtitle = R.string.trim_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 1
            override val simpleName get() = "VideoTools_Trim"
            override val icon get() = Icons.Rounded.Scissors
            override val twoToneIcon get() = Icons.TwoTone.Scissors
            override val searchKeywordsRes
                get() = listOf(
                    R.string.cut,
                    R.string.video_fast_trim,
                    R.string.video_add_range,
                    R.string.video_remove_range
                )
        }

        @Serializable
        data class Crop(
            val uri: Uri? = null
        ) : Screen(
            id = 95,
            title = R.string.crop_video,
            subtitle = R.string.crop_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 2
            override val simpleName get() = "VideoTools_Crop"
            override val icon get() = Icons.Rounded.CropSmall
            override val twoToneIcon get() = Icons.TwoTone.CropSmall
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_crop, R.string.video_keep_ratio)
        }

        @Serializable
        data class Speed(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 96,
            title = R.string.change_video_speed,
            subtitle = R.string.change_video_speed_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 11
            override val simpleName get() = "VideoTools_Speed"
            override val icon get() = Icons.Outlined.Speed
            override val twoToneIcon get() = Icons.TwoTone.Speed
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_constant_speed,
                    R.string.video_variable_speed,
                    R.string.video_start_speed,
                    R.string.video_end_speed,
                    R.string.video_pitch
                )
        }

        @Serializable
        data class Merge(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 97,
            title = R.string.merge_video,
            subtitle = R.string.merge_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 9
            override val simpleName get() = "VideoTools_Merge"
            override val icon get() = Icons.Rounded.ImageCombine
            override val twoToneIcon get() = Icons.TwoTone.ImageCombine
            override val searchKeywordsRes
                get() = listOf(
                    R.string.transition,
                    R.string.video_transition_duration,
                    R.string.video_slide_duration,
                    R.string.video_pick_audio
                )
        }

        @Serializable
        data class Split(
            val uri: Uri? = null
        ) : Screen(
            id = 98,
            title = R.string.split_video,
            subtitle = R.string.split_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 10
            override val simpleName get() = "VideoTools_Split"
            override val icon get() = Icons.Outlined.SplitAlt
            override val twoToneIcon get() = Icons.TwoTone.SplitAlt
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_split_points,
                    R.string.video_parts,
                    R.string.video_add_point
                )
        }

        @Serializable
        data class Compress(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 99,
            title = R.string.compress_video,
            subtitle = R.string.compress_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 6
            override val simpleName get() = "VideoTools_Compress"
            override val icon get() = Icons.Rounded.Compress
            override val twoToneIcon get() = Icons.TwoTone.Compress
            override val searchKeywordsRes
                get() = listOf(
                    R.string.search_keywords_weight_resize,
                    R.string.video_target_size,
                    R.string.video_bitrate
                )
        }

        @Serializable
        data class Resize(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 100,
            title = R.string.resize_video,
            subtitle = R.string.resize_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 8
            override val simpleName get() = "VideoTools_Resize"
            override val icon get() = Icons.Outlined.ImageResize
            override val twoToneIcon get() = Icons.TwoTone.ImageResize
            override val searchKeywordsRes
                get() = listOf(
                    R.string.resolution,
                    R.string.scale,
                    R.string.video_keep_ratio
                )
        }

        @Serializable
        data class Rotate(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 101,
            title = R.string.rotate_flip_video,
            subtitle = R.string.rotate_flip_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 12
            override val simpleName get() = "VideoTools_Rotate"
            override val icon get() = Icons.Outlined.Rotate90Cw
            override val twoToneIcon get() = Icons.TwoTone.Rotate90Cw
            override val searchKeywordsRes
                get() = listOf(
                    R.string.rotation,
                    R.string.orientation,
                    R.string.video_flip_h,
                    R.string.video_flip_v
                )
        }

        @Serializable
        data class Reverse(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 102,
            title = R.string.reverse_loop_video,
            subtitle = R.string.reverse_loop_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 14
            override val simpleName get() = "VideoTools_Reverse"
            override val icon get() = Icons.Rounded.Repeat
            override val twoToneIcon get() = Icons.Rounded.Repeat
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_reverse_audio,
                    R.string.video_loop_pause,
                    R.string.video_hold_end
                )
        }

        @Serializable
        data class Mute(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 103,
            title = R.string.mute_video,
            subtitle = R.string.mute_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 23
            override val simpleName get() = "VideoTools_Mute"
            override val icon get() = Icons.Outlined.VolumeOff
            override val twoToneIcon get() = Icons.TwoTone.VolumeOff
            override val searchKeywordsRes
                get() = listOf(
                    R.string.audio,
                    R.string.video_audio_track,
                    R.string.video_volume
                )
        }

        @Serializable
        data class ExtractAudio(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 104,
            title = R.string.extract_audio,
            subtitle = R.string.extract_audio_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 25
            override val simpleName get() = "VideoTools_ExtractAudio"
            override val icon get() = Icons.Outlined.AudioFile
            override val twoToneIcon get() = Icons.TwoTone.AudioFile
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_audio_track,
                    R.string.video_audio_codec,
                    R.string.video_sample_rate
                )
        }

        @Serializable
        data class ReplaceAudio(
            val uri: Uri? = null
        ) : Screen(
            id = 105,
            title = R.string.replace_audio,
            subtitle = R.string.replace_audio_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 26
            override val simpleName get() = "VideoTools_ReplaceAudio"
            override val icon get() = Icons.Rounded.ReplaceAudio
            override val twoToneIcon get() = Icons.Rounded.ReplaceAudio
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_pick_audio,
                    R.string.video_loop_audio,
                    R.string.video_original_volume
                )
        }

        @Serializable
        data class Watermark(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 106,
            title = R.string.watermark_video,
            subtitle = R.string.watermark_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 21
            override val simpleName get() = "VideoTools_Watermark"
            override val icon get() = Icons.Outlined.Watermark
            override val twoToneIcon get() = Icons.TwoTone.Watermark
            override val searchKeywordsRes
                get() = listOf(
                    R.string.search_keywords_watermarking,
                    R.string.video_y_position
                )
        }

        @Serializable
        data class Repair(
            val uri: Uri? = null
        ) : Screen(
            id = 134,
            title = R.string.video_repair,
            subtitle = R.string.video_repair_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 37
            override val simpleName get() = "VideoTools_Repair"
            override val icon get() = Icons.Outlined.Build
            override val twoToneIcon get() = Icons.TwoTone.Build
            override val searchKeywordsRes get() = listOf(R.string.video_repair_reference)
        }

        @Serializable
        data class Metadata(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 107,
            title = R.string.metadata,
            subtitle = R.string.video_metadata_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 38
            override val simpleName get() = "VideoTools_Metadata"
            override val icon get() = Icons.Outlined.TagText
            override val twoToneIcon get() = Icons.TwoTone.TagText
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_artist,
                    R.string.video_album,
                    R.string.video_genre,
                    R.string.video_year,
                    R.string.video_comment
                )
        }

        @Serializable
        data class Images(
            val uri: Uri? = null
        ) : Screen(
            id = 108,
            title = R.string.video_to_images,
            subtitle = R.string.video_to_images_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 29
            override val simpleName get() = "VideoTools_Images"
            override val icon get() = Icons.Outlined.ArtTrack
            override val twoToneIcon get() = Icons.TwoTone.ArtTrack
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_selected_frames,
                    R.string.video_all_frames,
                    R.string.video_frame_interval
                )
        }

        @Serializable
        data class ContactSheet(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 109,
            title = R.string.video_contact_sheet,
            subtitle = R.string.video_contact_sheet_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 30
            override val simpleName get() = "VideoTools_ContactSheet"
            override val icon get() = Icons.Outlined.GridOn
            override val twoToneIcon get() = Icons.TwoTone.GridOn
            override val searchKeywordsRes get() = listOf(R.string.video_timestamps, R.string.frames)
        }

        @Serializable
        data class Subtitles(
            val uri: Uri? = null
        ) : Screen(
            id = 110,
            title = R.string.add_subtitles,
            subtitle = R.string.add_subtitles_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 22
            override val simpleName get() = "VideoTools_Subtitles"
            override val icon get() = Icons.Outlined.ClosedCaptionAdd
            override val twoToneIcon get() = Icons.TwoTone.ClosedCaptionAdd
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_pick_subtitles,
                    R.string.video_y_position,
                    R.string.font_size
                )
        }

        @Serializable
        data class Convert(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 111,
            title = R.string.convert_video,
            subtitle = R.string.convert_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 7
            override val simpleName get() = "VideoTools_Convert"
            override val icon get() = Icons.Outlined.VideoSettings
            override val twoToneIcon get() = Icons.TwoTone.VideoSettings
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_codec,
                    R.string.video_profile,
                    R.string.video_audio_codec,
                    R.string.video_keyframe_interval,
                    R.string.video_convert_to_sdr
                )
        }

        @Serializable
        data class ToAnimation(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 112,
            title = R.string.video_to_animation,
            subtitle = R.string.video_to_animation_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 31
            override val simpleName get() = "VideoTools_ToAnimation"
            override val icon get() = Icons.Outlined.AnimatedImages
            override val twoToneIcon get() = Icons.TwoTone.AnimatedImages
            override val searchKeywordsRes
                get() = listOf(
                    R.string.frames,
                    R.string.video_max_fps,
                    R.string.frame_delay
                )
        }

        @Serializable
        data class FromAnimation(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 113,
            title = R.string.animation_to_video,
            subtitle = R.string.animation_to_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 32
            override val simpleName get() = "VideoTools_FromAnimation"
            override val icon get() = Icons.Outlined.Movie
            override val twoToneIcon get() = Icons.TwoTone.Movie
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_original_timing,
                    R.string.frame_delay,
                    R.string.video_max_fps
                )
        }

        @Serializable
        data class Adjust(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 114,
            title = R.string.video_adjust,
            subtitle = R.string.video_adjust_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 4
            override val simpleName get() = "VideoTools_Adjust"
            override val icon get() = Icons.Outlined.PaletteSwatch
            override val twoToneIcon get() = Icons.TwoTone.PaletteSwatch
            override val searchKeywordsRes
                get() = listOf(
                    R.string.exposure,
                    R.string.highlights,
                    R.string.shadows,
                    R.string.contrast,
                    R.string.saturation
                )
        }

        @Serializable
        data class Filters(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 115,
            title = R.string.video_filters,
            subtitle = R.string.video_filters_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 3
            override val simpleName get() = "VideoTools_Filters"
            override val icon get() = Icons.Outlined.AutoFixHigh
            override val twoToneIcon get() = Icons.TwoTone.AutoFixHigh
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_chroma_key,
                    R.string.video_heatmap,
                    R.string.video_filter_deinterlace,
                    R.string.video_filter_temporal_denoise,
                    R.string.type_denoise,
                    R.string.cube_lut
                )
        }

        @Serializable
        data class Framing(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 125,
            title = R.string.video_framing,
            subtitle = R.string.video_framing_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 20
            override val simpleName get() = "VideoTools_Framing"
            override val icon get() = Icons.Outlined.FilterFrames
            override val twoToneIcon get() = Icons.TwoTone.FilterFrames
            override val searchKeywordsRes
                get() = listOf(
                    R.string.border_thickness,
                    R.string.border_color,
                    R.string.frame_color
                )
        }

        @Serializable
        data class Silence(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 129,
            title = R.string.video_silence,
            subtitle = R.string.video_silence_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 27
            override val simpleName get() = "VideoTools_Silence"
            override val icon get() = Icons.Outlined.NoiseAlt
            override val twoToneIcon get() = Icons.TwoTone.NoiseAlt
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_silence_minimum,
                    R.string.video_silence_padding,
                    R.string.video_skip_silence,
                    R.string.threshold
                )
        }

        @Serializable
        data class Visualizer(
            val uri: Uri? = null
        ) : Screen(
            id = 130,
            title = R.string.video_visualizer,
            subtitle = R.string.video_visualizer_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 34
            override val simpleName get() = "VideoTools_Visualizer"
            override val icon get() = Icons.Rounded.Waves
            override val twoToneIcon get() = Icons.Rounded.Waves
            override val searchKeywordsRes
                get() = listOf(
                    R.string.waveform,
                    R.string.video_radial_spectrum,
                    R.string.video_spectrum_bands
                )
        }

        @Serializable
        data class MotionPhotoCreator(
            val uri: Uri? = null
        ) : Screen(
            id = 131,
            title = R.string.video_motion_photo_creator,
            subtitle = R.string.video_motion_photo_creator_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 36
            override val simpleName get() = "VideoTools_MotionPhotoCreator"
            override val icon get() = Icons.Rounded.MotionPhotosAuto
            override val twoToneIcon get() = Icons.TwoTone.MotionPhotosAuto
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_motion_cover,
                    R.string.video_selected_frames
                )
        }

        @Serializable
        data class Stabilizer(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 132,
            title = R.string.video_stabilizer,
            subtitle = R.string.video_stabilizer_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 13
            override val simpleName get() = "VideoTools_Stabilizer"
            override val icon get() = Icons.Rounded.CenterFocusStrong
            override val twoToneIcon get() = Icons.TwoTone.CenterFocusStrong
            override val searchKeywordsRes get() = listOf(R.string.video_camera_smoothing, R.string.auto_crop)
        }

        @Serializable
        data class Fade(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 117,
            title = R.string.video_fade,
            subtitle = R.string.video_fade_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 15
            override val simpleName get() = "VideoTools_Fade"
            override val icon get() = Icons.Outlined.Gradient
            override val twoToneIcon get() = Icons.TwoTone.Gradient
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_fade_in,
                    R.string.video_fade_out,
                    R.string.video_fade_audio
                )
        }

        @Serializable
        data class Volume(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 118,
            title = R.string.video_adjust_audio,
            subtitle = R.string.video_volume_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 24
            override val simpleName get() = "VideoTools_Volume"
            override val icon get() = Icons.Outlined.GraphicEq
            override val twoToneIcon get() = Icons.Outlined.GraphicEq
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_semitones,
                    R.string.video_audio_channels,
                    R.string.video_stereo,
                    R.string.video_mono,
                    R.string.video_fade_audio
                )
        }

        @Serializable
        data class AudioToVideo(
            val uri: Uri? = null
        ) : Screen(
            id = 119,
            title = R.string.video_audio_to_video,
            subtitle = R.string.video_audio_to_video_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 33
            override val simpleName get() = "VideoTools_AudioToVideo"
            override val icon get() = Icons.Rounded.MusicAdd
            override val twoToneIcon get() = Icons.Rounded.MusicAdd
            override val searchKeywordsRes get() = listOf(R.string.video_pick_audio, R.string.video_motion_cover)
        }

        @Serializable
        data class Overlay(
            val uri: Uri? = null
        ) : Screen(
            id = 120,
            title = R.string.video_overlay,
            subtitle = R.string.video_overlay_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 17
            override val simpleName get() = "VideoTools_Overlay"
            override val icon get() = Icons.Outlined.ImageOverlay
            override val twoToneIcon get() = Icons.TwoTone.ImageOverlay
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_sticker,
                    R.string.video_overlay_start,
                    R.string.video_overlay_duration
                )
        }

        @Serializable
        data class DualCrop(
            val uri: Uri? = null
        ) : Screen(
            id = 133,
            title = R.string.video_dual_crop,
            subtitle = R.string.video_dual_crop_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 18
            override val simpleName get() = "VideoTools_DualCrop"
            override val icon get() = Icons.Rounded.HorizontalSplit
            override val twoToneIcon get() = Icons.Rounded.HorizontalSplit
            override val searchKeywordsRes get() = listOf(R.string.vertical, R.string.horizontal)
        }

        @Serializable
        data class Collage(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 121,
            title = R.string.video_collage,
            subtitle = R.string.video_collage_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 19
            override val simpleName get() = "VideoTools_Collage"
            override val icon get() = Icons.Outlined.Collage
            override val twoToneIcon get() = Icons.TwoTone.Collage
            override val searchKeywordsRes
                get() = listOf(
                    R.string.search_keywords_collage_maker,
                    R.string.horizontal,
                    R.string.vertical
                )
        }

        @Serializable
        data class MotionPhoto(
            val uri: Uri? = null
        ) : Screen(
            id = 122,
            title = R.string.video_motion_photo,
            subtitle = R.string.video_motion_photo_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 35
            override val simpleName get() = "VideoTools_MotionPhoto"
            override val icon get() = Icons.Outlined.MotionPhotosOn
            override val twoToneIcon get() = Icons.TwoTone.MotionPhotosOn
            override val searchKeywordsRes get() = listOf(R.string.video_motion_cover, R.string.extract)
        }

        @Serializable
        data class Freeze(
            val uri: Uri? = null
        ) : Screen(
            id = 123,
            title = R.string.video_freeze,
            subtitle = R.string.video_freeze_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 16
            override val simpleName get() = "VideoTools_Freeze"
            override val icon get() = Icons.Outlined.PauseCircle
            override val twoToneIcon get() = Icons.TwoTone.PauseCircle
            override val searchKeywordsRes
                get() = listOf(
                    R.string.video_freeze_here,
                    R.string.video_freeze_duration
                )
        }

        @Serializable
        data class ExtractSubtitles(
            val uri: Uri? = null
        ) : Screen(
            id = 124,
            title = R.string.video_extract_subtitles,
            subtitle = R.string.video_extract_subtitles_sub
        ) {
            override val group get() = Group.Video
            override val order get() = 28
            override val simpleName get() = "VideoTools_ExtractSubtitles"
            override val icon get() = Icons.Outlined.TextSearch
            override val twoToneIcon get() = Icons.TwoTone.TextSearch
            override val searchKeywordsRes get() = listOf(R.string.video_subtitle_track, R.string.export)
        }
    }

    @Serializable
    data object PdfTools : Screen(
        id = 16,
        title = R.string.pdf_tools,
        subtitle = R.string.pdf_tools_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 1
        override val simpleName get() = "PDF_Tools"
        override val icon get() = Icons.Outlined.Pdf
        override val twoToneIcon get() = Icons.TwoTone.Pdf
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_tools)

        val options: List<Screen> get() = Group.Pdf.screens

        fun options(
            uris: List<AndroidUri>?,
            includeAllModes: Boolean = false
        ): List<Screen> {
            if (uris == null) return options

            return options.mapNotNull { screen ->
                when (screen) {
                    is ImagesToPdf, is PalettePdfTool -> screen.takeIf { uris.size <= 1 }
                    is PdfContactSheet -> screen.takeIf { uris.size <= 1 }?.copy(uris = uris)
                    is ComparePdf -> screen.takeIf { uris.size <= 2 || includeAllModes }?.copy(uris = uris)
                    else -> screen.withInput(uris)
                }
            }
        }

        @Serializable
        data class Merge(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 45,
            title = R.string.merge_pdf,
            subtitle = R.string.merge_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 5
            override val simpleName get() = "PdfTools_Merge"
            override val icon get() = Icons.Rounded.ImageCombine
            override val twoToneIcon get() = Icons.TwoTone.ImageCombine
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_merge)
        }

        @Serializable
        data class Split(
            val uri: Uri? = null
        ) : Screen(
            id = 58,
            title = R.string.split_pdf,
            subtitle = R.string.split_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 6
            override val simpleName get() = "PdfTools_Split"
            override val icon get() = Icons.Outlined.SplitAlt
            override val twoToneIcon get() = Icons.TwoTone.SplitAlt
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_split)
        }

        @Serializable
        data class Rotate(
            val uri: Uri? = null
        ) : Screen(
            id = 47,
            title = R.string.rotate_pdf,
            subtitle = R.string.rotate_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 8
            override val simpleName get() = "PdfTools_Rotate"
            override val icon get() = Icons.Outlined.Rotate90Cw
            override val twoToneIcon get() = Icons.TwoTone.Rotate90Cw
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_rotate)
        }

        @Serializable
        data class Rearrange(
            val uri: Uri? = null
        ) : Screen(
            id = 59,
            title = R.string.rearrange_pdf,
            subtitle = R.string.rearrange_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 9
            override val simpleName get() = "PdfTools_Rearrange"
            override val icon get() = Icons.Outlined.SwapVerticalCircle
            override val twoToneIcon get() = Icons.TwoTone.SwapVerticalCircle
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_rearrange)
        }

        @Serializable
        data class PageNumbers(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 50,
            title = R.string.page_numbers,
            subtitle = R.string.page_numbers_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 11
            override val simpleName get() = "PdfTools_PageNumbers"
            override val icon get() = Icons.Outlined.Counter
            override val twoToneIcon get() = Icons.TwoTone.Counter
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_page_numbers)
        }

        @Serializable
        data class OCR(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 62,
            title = R.string.pdf_to_text,
            subtitle = R.string.pdf_to_text_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 25
            override val simpleName get() = "PdfTools_OCR"
            override val icon get() = Icons.Outlined.FindInPage
            override val twoToneIcon get() = Icons.TwoTone.FindInPage
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_ocr)
        }

        @Serializable
        data class Watermark(
            val uri: Uri? = null
        ) : Screen(
            id = 51,
            title = R.string.watermark_pdf,
            subtitle = R.string.watermark_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 12
            override val simpleName get() = "PdfTools_Watermark"
            override val icon get() = Icons.Outlined.WatermarkAlt
            override val twoToneIcon get() = Icons.TwoTone.WatermarkAlt
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_watermark)
        }

        @Serializable
        data class Signature(
            val uri: Uri? = null
        ) : Screen(
            id = 54,
            title = R.string.signature,
            subtitle = R.string.signature_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 13
            override val simpleName get() = "PdfTools_Signature"
            override val icon get() = Icons.Outlined.Stylus
            override val twoToneIcon get() = Icons.TwoTone.Stylus
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_signature)
        }

        @Serializable
        data class Markup(
            val uri: Uri? = null
        ) : Screen(
            id = 44,
            title = R.string.pdf_markup,
            subtitle = R.string.pdf_markup_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 4
            override val simpleName get() = "PdfTools_Markup"
            override val icon get() = Icons.Outlined.Draw
            override val twoToneIcon get() = Icons.TwoTone.Draw
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_markup)
        }

        @Serializable
        data class Protect(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 53,
            title = R.string.protect_pdf,
            subtitle = R.string.protect_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 20
            override val simpleName get() = "PdfTools_Protect"
            override val icon get() = Icons.Outlined.ShieldLock
            override val twoToneIcon get() = Icons.TwoTone.ShieldLock
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_protect)
        }

        @Serializable
        data class Unlock(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 86,
            title = R.string.unlock_pdf,
            subtitle = R.string.unlock_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 21
            override val simpleName get() = "PdfTools_Unlock"
            override val icon get() = Icons.Outlined.KeyVariant
            override val twoToneIcon get() = Icons.TwoTone.KeyVariant
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_unlock)
        }

        @Serializable
        data class Compress(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 67,
            title = R.string.compress_pdf,
            subtitle = R.string.compress_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 14
            override val simpleName get() = "PdfTools_Compress"
            override val icon get() = Icons.Outlined.Bolt
            override val twoToneIcon get() = Icons.TwoTone.Bolt
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_compress)
        }

        @Serializable
        data class Grayscale(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 56,
            title = R.string.grayscale,
            subtitle = R.string.grayscale_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 18
            override val simpleName get() = "PdfTools_Grayscale"
            override val icon get() = Icons.Rounded.FilterBAndW
            override val twoToneIcon get() = Icons.TwoTone.FilterBAndW
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_grayscale)
        }

        @Serializable
        data class Repair(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 52,
            title = R.string.repair_pdf,
            subtitle = R.string.repair_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 19
            override val simpleName get() = "PdfTools_Repair"
            override val icon get() = Icons.Outlined.Build
            override val twoToneIcon get() = Icons.TwoTone.Build
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_repair)
        }

        @Serializable
        data class Metadata(
            val uri: Uri? = null
        ) : Screen(
            id = 61,
            title = R.string.metadata,
            subtitle = R.string.metadata_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 23
            override val simpleName get() = "PdfTools_Metadata"
            override val icon get() = Icons.Outlined.TagText
            override val twoToneIcon get() = Icons.TwoTone.TagText
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_metadata)
        }

        @Serializable
        data class RemovePages(
            val uri: Uri? = null
        ) : Screen(
            id = 46,
            title = R.string.remove_pages_pdf,
            subtitle = R.string.remove_pages_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 7
            override val simpleName get() = "PdfTools_RemovePages"
            override val icon get() = Icons.Outlined.DeleteSweep
            override val twoToneIcon get() = Icons.TwoTone.DeleteSweep
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_remove_pages)
        }

        @Serializable
        data class Crop(
            val uri: Uri? = null
        ) : Screen(
            id = 48,
            title = R.string.crop_pdf,
            subtitle = R.string.crop_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 10
            override val simpleName get() = "PdfTools_Crop"
            override val icon get() = Icons.Rounded.CropSmall
            override val twoToneIcon get() = Icons.TwoTone.CropSmall
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_crop)
        }

        @Serializable
        data class Flatten(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 63,
            title = R.string.flatten_pdf,
            subtitle = R.string.flatten_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 16
            override val simpleName get() = "PdfTools_Flatten"
            override val icon get() = Icons.Outlined.Panorama
            override val twoToneIcon get() = Icons.TwoTone.Panorama
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_flatten)
        }

        @Serializable
        data class ExtractImages(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 49,
            title = R.string.extract_images,
            subtitle = R.string.extract_images_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 24
            override val simpleName get() = "PdfTools_ExtractImages"
            override val icon get() = Icons.Outlined.Unarchive
            override val twoToneIcon get() = Icons.TwoTone.Unarchive
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_extract_images)
        }

        @Serializable
        data class ZipConvert(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 87,
            title = R.string.zip_pdf,
            subtitle = R.string.zip_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 26
            override val simpleName get() = "PdfTools_ZipConvert"
            override val icon get() = Icons.Outlined.FolderZip
            override val twoToneIcon get() = Icons.TwoTone.FolderZip
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_zip_convert)
        }

        @Serializable
        data class ComicToPdf(
            val uri: Uri? = null
        ) : Screen(
            id = 135,
            title = R.string.comic_to_pdf,
            subtitle = R.string.comic_to_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 32
            override val simpleName get() = "PdfTools_ComicToPdf"
            override val icon get() = Icons.Outlined.Manga
            override val twoToneIcon get() = Icons.TwoTone.Manga
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_comic_to_pdf)
        }

        @Serializable
        data class Print(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 55,
            title = R.string.print_pdf,
            subtitle = R.string.print_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 17
            override val simpleName get() = "PdfTools_Print"
            override val icon get() = Icons.Outlined.Print
            override val twoToneIcon get() = Icons.TwoTone.Print
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_print)
        }

        @Serializable
        data class Preview(
            val uri: Uri? = null
        ) : Screen(
            id = 64,
            title = R.string.preview_pdf,
            subtitle = R.string.preview_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 1
            override val simpleName get() = "PdfTools_Preview"
            override val icon get() = Icons.Outlined.Preview
            override val twoToneIcon get() = Icons.TwoTone.Preview
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_preview)
        }

        @Serializable
        data class ImagesToPdf(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 65,
            title = R.string.images_to_pdf,
            subtitle = R.string.images_to_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 2
            override val simpleName get() = "PdfTools_ImagesToPdf"
            override val icon get() = Icons.Outlined.Scanner
            override val twoToneIcon get() = Icons.TwoTone.Scanner
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_images_to_pdf)
        }

        @Serializable
        data class ExtractPages(
            val uri: Uri? = null
        ) : Screen(
            id = 66,
            title = R.string.pdf_to_images,
            subtitle = R.string.pdf_to_images_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 3
            override val simpleName get() = "PdfTools_ExtractPages"
            override val icon get() = Icons.Outlined.ArtTrack
            override val twoToneIcon get() = Icons.TwoTone.ArtTrack
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_extract_pages)
        }

        @Serializable
        data class RemoveAnnotations(
            val uri: Uri? = null
        ) : Screen(
            id = 60,
            title = R.string.remove_annotations,
            subtitle = R.string.remove_annotations_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 15
            override val simpleName get() = "PdfTools_RemoveAnnotations"
            override val icon get() = Icons.Outlined.BubbleDelete
            override val twoToneIcon get() = Icons.TwoTone.BubbleDelete
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_remove_annotations)
        }

        @Serializable
        data class PdfContactSheet(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 79,
            title = R.string.pdf_contact_sheet,
            subtitle = R.string.pdf_contact_sheet_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 27
            override val simpleName get() = "PdfTools_PdfContactSheet"
            override val icon get() = Icons.Outlined.GridOn
            override val twoToneIcon get() = Icons.TwoTone.GridOn
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_contact_sheet)
        }

        @Serializable
        data class ComparePdf(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 75,
            title = R.string.compare_pdf,
            subtitle = R.string.compare_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 29
            override val simpleName get() = "PdfTools_Compare"
            override val icon get() = Icons.Outlined.Compare
            override val twoToneIcon get() = Icons.TwoTone.Compare
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_compare)
        }

        @Serializable
        data class ResizePdfPages(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 76,
            title = R.string.resize_pdf_pages,
            subtitle = R.string.resize_pdf_pages_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 30
            override val simpleName get() = "PdfTools_ResizePages"
            override val icon get() = Icons.Outlined.ImageResize
            override val twoToneIcon get() = Icons.TwoTone.ImageResize
            override val searchKeywordsRes
                get() = listOf(
                    R.string.page_size,
                    R.string.width,
                    R.string.height,
                    R.string.scale
                )
        }

        @Serializable
        data class SanitizePdf(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 88,
            title = R.string.sanitize_pdf,
            subtitle = R.string.sanitize_pdf_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 31
            override val simpleName get() = "PdfTools_Sanitize"
            override val icon get() = Icons.Outlined.HouseholdSupplies
            override val twoToneIcon get() = Icons.TwoTone.HouseholdSupplies
            override val searchKeywordsRes
                get() = listOf(
                    R.string.pdf_forms,
                    R.string.pdf_attachments,
                    R.string.pdf_scripts,
                    R.string.metadata
                )
        }

        @Serializable
        data class DarkMode(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 57,
            title = R.string.pdf_dark_mode,
            subtitle = R.string.pdf_dark_mode_sub
        ) {
            override val group get() = Group.Pdf
            override val order get() = 22
            override val simpleName get() = "PdfTools_DarkMode"
            override val icon get() = Icons.Outlined.DarkMode
            override val twoToneIcon get() = Icons.TwoTone.DarkMode
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_dark_mode)
        }
    }

    @Serializable
    data class RecognizeText(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 17,
        title = R.string.recognize_text,
        subtitle = R.string.recognize_text_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 2
        override val simpleName get() = "Recognize_Text"
        override val icon get() = Icons.Outlined.TextSearch
        override val twoToneIcon get() = Icons.TwoTone.TextSearch
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_recognize_text)

        @Serializable
        sealed class Type(
            @StringRes val title: Int,
            @StringRes val subtitle: Int
        ) {

            val icon: ImageVector
                get() = when (this) {
                    is Extraction -> Icons.Outlined.TextSearch
                    is WriteToFile -> Icons.Outlined.FilePresent
                    is WriteToMetadata -> Icons.Outlined.Exif
                    is WriteToSearchablePdf -> Icons.Outlined.Pdf
                }

            @Serializable
            data class Extraction(
                val uri: Uri? = null
            ) : Type(
                title = R.string.recognize_text,
                subtitle = R.string.recognize_text_sub
            )

            @Serializable
            data class WriteToFile(
                val uris: List<Uri>? = null
            ) : Type(
                title = R.string.ocr_write_to_file,
                subtitle = R.string.ocr_write_to_file_sub
            )

            @Serializable
            data class WriteToMetadata(
                val uris: List<Uri>? = null
            ) : Type(
                title = R.string.ocr_write_to_metadata,
                subtitle = R.string.ocr_write_to_metadata_sub
            )

            @Serializable
            data class WriteToSearchablePdf(
                val uris: List<Uri>? = null
            ) : Type(
                title = R.string.ocr_write_to_searchable_pdf,
                subtitle = R.string.ocr_write_to_searchable_pdf_sub
            )

            companion object {
                val entries by lazy {
                    listOf(
                        Extraction(),
                        WriteToFile(),
                        WriteToMetadata(),
                        WriteToSearchablePdf()
                    )
                }
            }
        }
    }

    @Serializable
    data class GradientMaker(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 18,
        title = R.string.gradient_maker,
        subtitle = R.string.gradient_maker_sub,
    ) {
        override val group get() = Group.Create
        override val order get() = 13
        override val simpleName get() = "Gradient_Maker"
        override val icon get() = Icons.Outlined.Gradient
        override val twoToneIcon get() = Icons.TwoTone.Gradient
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_gradient_maker)
    }

    @Serializable
    data class Watermarking(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 19,
        title = R.string.watermarking,
        subtitle = R.string.watermarking_sub,
    ) {
        override val group get() = Group.Create
        override val order get() = 12
        override val simpleName get() = "Watermarking"
        override val icon get() = Icons.Outlined.Watermark
        override val twoToneIcon get() = Icons.TwoTone.Watermark
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_watermarking)
    }

    @Serializable
    data class GifTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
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

        @Serializable
        sealed class Type(
            @StringRes val title: Int,
            @StringRes val subtitle: Int
        ) {

            val icon: ImageVector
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

    @Serializable
    data class ApngTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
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

        @Serializable
        sealed class Type(
            @StringRes val title: Int,
            @StringRes val subtitle: Int
        ) {

            val icon: ImageVector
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

    @Serializable
    data class ArchiveTools(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 22,
        title = R.string.archive_tools,
        subtitle = R.string.archive_tools_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 12
        override val simpleName get() = "ArchiveTools"
        override val icon get() = Icons.Outlined.FolderZip
        override val twoToneIcon get() = Icons.TwoTone.FolderZip
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_zip)
    }

    @Serializable
    data class JxlTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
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

        @Serializable
        sealed class Type(
            @StringRes val title: Int,
            @StringRes val subtitle: Int
        ) {

            val icon: ImageVector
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

    @Serializable
    data class FormatConversion(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 25,
        title = R.string.format_conversion,
        subtitle = R.string.format_conversion_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 3
        override val simpleName get() = "Convert"
        override val icon get() = Icons.Outlined.ImageConvert
        override val twoToneIcon get() = Icons.TwoTone.ImageConvert
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_format_conversion)
    }

    @Serializable
    data object DocumentScanner : Screen(
        id = 26,
        title = R.string.document_scanner,
        subtitle = R.string.document_scanner_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 3
        override val simpleName get() = "Document_Scanner"
        override val icon get() = Icons.Outlined.DocumentScanner
        override val twoToneIcon get() = Icons.TwoTone.DocumentScanner
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_document_scanner)
    }

    @Serializable
    data class ScanQrCode(
        val qrCodeContent: String? = null,
        val uriToAnalyze: Uri? = null
    ) : Screen(
        id = 27,
        title = R.string.qr_code,
        subtitle = R.string.barcodes_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 4
        override val simpleName get() = "QR_Code"
        override val icon get() = Icons.Outlined.QrCode
        override val twoToneIcon get() = Icons.TwoTone.QrCode
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_scan_qr_code)
    }

    @Serializable
    data class ImageStacking(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 28,
        title = R.string.image_stacking,
        subtitle = R.string.image_stacking_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 10
        override val simpleName get() = "Image_Stacking"
        override val icon get() = Icons.Outlined.ImageOverlay
        override val twoToneIcon get() = Icons.TwoTone.ImageOverlay
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_image_stacking)
    }

    @Serializable
    data class ImageSplitting(
        val uri: Uri? = null
    ) : Screen(
        id = 29,
        title = R.string.image_splitting,
        subtitle = R.string.image_splitting_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 11
        override val simpleName get() = "Image_Splitting"
        override val icon get() = Icons.Outlined.SplitAlt
        override val twoToneIcon get() = Icons.TwoTone.SplitAlt
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_image_splitting)
    }

    @Serializable
    data object ColorTools : Screen(
        id = 30,
        title = R.string.color_tools,
        subtitle = R.string.color_tools_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 5
        override val simpleName get() = "Color_Tools"
        override val icon get() = Icons.Outlined.Palette
        override val twoToneIcon get() = Icons.TwoTone.Palette
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_color_tools)
    }

    @Serializable
    data class WebpTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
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

        @Serializable
        sealed class Type(
            @StringRes val title: Int,
            @StringRes val subtitle: Int
        ) {

            val icon: ImageVector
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

    @Serializable
    data object NoiseGeneration : Screen(
        id = 32,
        title = R.string.noise_generation,
        subtitle = R.string.noise_generation_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 18
        override val simpleName get() = "Noise_Generation"
        override val icon get() = Icons.Outlined.NoiseAlt
        override val twoToneIcon get() = Icons.TwoTone.NoiseAlt
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_noise_generation)
    }

    @Serializable
    data class CollageMaker(
        val uris: List<Uri>? = null,
        val projectUri: Uri? = null
    ) : Screen(
        id = 33,
        title = R.string.collage_maker,
        subtitle = R.string.collage_maker_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 7
        override val simpleName get() = "Collage_Maker"
        override val icon get() = Icons.Outlined.Collage
        override val twoToneIcon get() = Icons.TwoTone.Collage
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_collage_maker)
    }

    @Serializable
    data class MarkupLayers(
        val uri: Uri? = null
    ) : Screen(
        id = 34,
        title = R.string.markup_layers,
        subtitle = R.string.markup_layers_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 4
        override val simpleName get() = "Markup_Layers"
        override val icon get() = Icons.Outlined.Stacks
        override val twoToneIcon get() = Icons.TwoTone.Stacks
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_markup_layers)
    }

    @Serializable
    data class Base64Tools(
        val uri: Uri? = null
    ) : Screen(
        id = 35,
        title = R.string.base_64_tools,
        subtitle = R.string.base_64_tools_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 9
        override val simpleName get() = "Base64_Tools"
        override val icon get() = Icons.Outlined.Base64
        override val twoToneIcon get() = Icons.TwoTone.Base64
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_base64_tools)
    }

    @Serializable
    data class ChecksumTools(
        val uri: Uri? = null,
    ) : Screen(
        id = 36,
        title = R.string.checksum_tools,
        subtitle = R.string.checksum_tools_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 10
        override val simpleName get() = "Checksum_Tools"
        override val icon get() = Icons.Rounded.HashTag
        override val twoToneIcon get() = Icons.Rounded.HashTag
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_checksum_tools)
    }

    @Serializable
    data object MeshGradients : Screen(
        id = -5,
        title = 0,
        subtitle = 0
    ) {
        override val simpleName get() = "Mesh_Gradients"
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_mesh_gradients)
    }

    @Serializable
    data class EditExif(
        val uri: Uri? = null,
    ) : Screen(
        id = 37,
        title = R.string.edit_exif_screen,
        subtitle = R.string.edit_exif_screen_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 8
        override val simpleName get() = "Edit_EXIF"
        override val icon get() = Icons.Outlined.ExifEdit
        override val twoToneIcon get() = Icons.TwoTone.ExifEdit
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_edit_exif)
    }

    @Serializable
    data class ImageCutter(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 38,
        title = R.string.image_cutting,
        subtitle = R.string.image_cutting_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 5
        override val simpleName get() = "Image_Cutting"
        override val icon get() = Icons.Outlined.ScissorsSmall
        override val twoToneIcon get() = Icons.TwoTone.ScissorsSmall
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_image_cutter)
    }

    @Serializable
    data class AudioCoverExtractor(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 39,
        title = R.string.audio_cover_extractor,
        subtitle = R.string.audio_cover_extractor_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 18
        override val simpleName get() = "Audio_Cover_Extractor"
        override val icon get() = Icons.Outlined.Album
        override val twoToneIcon get() = Icons.TwoTone.Album
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_audio_cover_extractor)
    }

    @Serializable
    data object WallpapersExport : Screen(
        id = 40,
        title = R.string.wallpapers_export,
        subtitle = R.string.wallpapers_export_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 8
        override val simpleName get() = "Wallpapers_Export"
        override val icon get() = Icons.Outlined.WallpaperAlt
        override val twoToneIcon get() = Icons.TwoTone.WallpaperAlt
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_wallpapers_export)
    }

    @Serializable
    data class AsciiArt(
        val uri: Uri? = null,
    ) : Screen(
        id = 41,
        title = R.string.ascii_art,
        subtitle = R.string.ascii_art_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 13
        override val simpleName get() = "Ascii_Art"
        override val icon get() = Icons.Outlined.Ascii
        override val twoToneIcon get() = Icons.Outlined.Ascii
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_ascii_art)
    }

    @Serializable
    data class AiTools(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 42,
        title = R.string.ai_tools,
        subtitle = R.string.ai_tools_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 5
        override val simpleName get() = "Ai_Tools"
        override val icon get() = Icons.Outlined.Neurology
        override val twoToneIcon get() = Icons.TwoTone.Neurology
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_ai_tools)
    }

    @Serializable
    data object ColorLibrary : Screen(
        id = 43,
        title = R.string.color_library,
        subtitle = R.string.color_library_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 6
        override val simpleName get() = "ColorLibrary"
        override val icon get() = Icons.Outlined.FormatPaintVariant
        override val twoToneIcon get() = Icons.TwoTone.FormatPaintVariant
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_color_library)
        override val canExpandSettings get() = false
    }

    @Serializable
    data object ShaderStudio : Screen(
        id = 68,
        title = R.string.shader_studio,
        subtitle = R.string.shader_studio_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 15
        override val simpleName get() = "Shader_Studio"
        override val icon get() = Icons.Rounded.EvShadow
        override val twoToneIcon get() = Icons.TwoTone.EvShadow
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_shader_studio)
    }

    @Serializable
    data class TextureGeneration(
        val preset: String? = null
    ) : Screen(
        id = 69,
        title = R.string.texture_generation,
        subtitle = R.string.texture_generation_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 19
        override val simpleName get() = "Texture_Generation"
        override val icon get() = Icons.Outlined.Brick
        override val twoToneIcon get() = Icons.TwoTone.Brick
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_texture_generation)
    }

    @Serializable
    data class BatchRename(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 70,
        title = R.string.batch_rename,
        subtitle = R.string.batch_rename_sub
    ) {
        override val group get() = Group.Edit
        override val order get() = 10
        override val simpleName get() = "Batch_Rename"
        override val icon get() = Icons.Outlined.FileRename
        override val twoToneIcon get() = Icons.TwoTone.FileRename
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_batch_rename)
    }

    @Serializable
    data class DuplicateFinder(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 71,
        title = R.string.duplicate_finder,
        subtitle = R.string.duplicate_finder_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 5
        override val simpleName get() = "Duplicate_Finder"
        override val icon get() = Icons.Outlined.ImageSearch
        override val twoToneIcon get() = Icons.TwoTone.ImageSearch
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_duplicate_finder)
    }

    @Serializable
    data class Curves(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 72,
        title = R.string.tone_curves,
        subtitle = R.string.tone_curves_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 6
        override val simpleName get() = "Tone_Curves"
        override val icon get() = Icons.Outlined.Curve
        override val twoToneIcon get() = Icons.TwoTone.Curve
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_tone_curves)
    }

    @Serializable
    data class Photomosaic(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 73,
        title = R.string.photomosaic,
        subtitle = R.string.photomosaic_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 8
        override val simpleName get() = "Photomosaic"
        override val icon get() = Icons.Outlined.ViewQuilt
        override val twoToneIcon get() = Icons.TwoTone.ViewQuilt
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_photomosaic)
    }

    @Serializable
    data class MultiFrameFusion(
        val uris: List<Uri>? = null
    ) : Screen(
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
    }

    @Serializable
    data class CompressionLab(
        val uri: Uri? = null
    ) : Screen(
        id = 78,
        title = R.string.compression_lab,
        subtitle = R.string.compression_lab_sub
    ) {
        override val group get() = Group.Image
        override val order get() = 4
        override val simpleName get() = "Compression_Lab"
        override val icon get() = Icons.Rounded.Labs
        override val twoToneIcon get() = Icons.TwoTone.Labs
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_compression_lab)
    }

    @Serializable
    data class PalettePdfTool(
        val uri: Uri? = null,
        val isPaletteFile: Boolean? = null,
        val paletteFormat: String? = null
    ) : Screen(
        id = 74,
        title = R.string.palette_pdf,
        subtitle = R.string.palette_pdf_sub
    ) {
        override val group get() = Group.Pdf
        override val order get() = 28
        override val simpleName get() = "Palette_PDF"
        override val icon get() = Icons.Outlined.PaletteSwatch
        override val twoToneIcon get() = Icons.TwoTone.PaletteSwatch
        override val searchKeywordsRes
            get() = listOf(
                R.string.palette_pdf_show_names,
                R.string.palette_pdf_show_hex,
                R.string.palette_pdf_color_spacing,
                R.string.palette_pdf_page_margin
            )
        override val replaceOnNavigate get() = false
    }

    @Serializable
    data object CodePreview : Screen(
        id = 80,
        title = R.string.code_preview_generator,
        subtitle = R.string.code_preview_generator_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 16
        override val simpleName get() = "Code_Preview"
        override val icon get() = Icons.Outlined.Terminal
        override val twoToneIcon get() = Icons.TwoTone.Terminal
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_code_preview)
    }

    @Serializable
    data object Gallery : Screen(
        id = 81,
        title = R.string.gallery_picker,
        subtitle = R.string.custom_gallery_sub
    ) {
        override val group get() = Group.Image.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.O }
        override val order get() = 6
        override val simpleName get() = "Gallery"
        override val icon get() = Icons.Outlined.ImagesMode
        override val twoToneIcon get() = Icons.TwoTone.ImagesMode
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_gallery)
        override val canExpandSettings get() = false
    }

    @Serializable
    data object FractalGeneration : Screen(
        id = 82,
        title = R.string.fractal_generation,
        subtitle = R.string.fractal_generation_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 20
        override val simpleName get() = "Fractal_Generation"
        override val icon get() = Icons.Outlined.Hub
        override val twoToneIcon get() = Icons.TwoTone.Hub
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_fractal_generation)
    }

    @Serializable
    data class ScreenshotFraming(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 83,
        title = R.string.screenshot_framing,
        subtitle = R.string.screenshot_framing_sub
    ) {
        override val group get() = Group.Create
        override val order get() = 17
        override val acceptsImages get() = true
        override val simpleName get() = "Screenshot_Framing"
        override val icon get() = Icons.Outlined.WallArt
        override val twoToneIcon get() = Icons.TwoTone.WallArt
        override val searchKeywordsRes get() = listOf(R.string.screenshot_framing_search)
    }

    @Serializable
    data object EmojiKitchen : Screen(
        id = 84,
        title = R.string.emoji_kitchen,
        subtitle = R.string.emoji_kitchen_description
    ) {
        override val group get() = Group.Tools
        override val order get() = 7
        override val simpleName get() = "Emoji_Kitchen"
        override val icon get() = Icons.Outlined.FamilyStar
        override val twoToneIcon get() = Icons.TwoTone.FamilyStar
        override val searchKeywordsRes get() = listOf(R.string.emoji_kitchen_search_keywords)
    }

    @Serializable
    data class ArcadeGames(
        val game: String? = null
    ) : Screen(
        id = 85,
        title = R.string.arcade_games,
        subtitle = R.string.arcade_games_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 19
        override val simpleName get() = "Arcade_Games"
        override val icon get() = Icons.Outlined.StadiaController
        override val twoToneIcon get() = Icons.TwoTone.StadiaController
        override val searchKeywordsRes get() = ArcadeGameRegistry.games.map { it.title }
        override val canExpandSettings get() = false
    }

    @Serializable
    data object SvgTools : Screen(
        id = 91,
        title = R.string.svg_tools,
        subtitle = R.string.svg_tools_sub
    ) {
        override val group get() = Group.Tools
        override val order get() = 11
        override val simpleName get() = "SVG_Tools"
        override val icon get() = Icons.Outlined.Svg
        override val twoToneIcon get() = Icons.Outlined.Svg
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_tools)

        val options: List<Screen> get() = Group.Svg.screens

        fun options(uris: List<AndroidUri>?): List<Screen> {
            if (uris == null) return options

            return options.mapNotNull { screen ->
                when (screen) {
                    is ImagesToSvg -> null
                    is Editor -> uris.singleOrNull()?.let(::Editor)
                    else -> screen.withInput(uris)
                }
            }
        }

        @Serializable
        data class ImagesToSvg(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 24,
            title = R.string.images_to_svg,
            subtitle = R.string.images_to_svg_sub
        ) {
            override val group get() = Group.Svg
            override val order get() = 1
            override val simpleName get() = "Svg"
            override val icon get() = Icons.Outlined.VectorPolyline
            override val twoToneIcon get() = Icons.TwoTone.VectorPolyline
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_maker)
        }

        @Serializable
        data class Editor(
            val uri: Uri? = null
        ) : Screen(
            id = 89,
            title = R.string.svg_editor,
            subtitle = R.string.svg_editor_sub
        ) {
            override val group get() = Group.Svg
            override val order get() = 2
            override val simpleName get() = "SVG_Editor"
            override val icon get() = Icons.Outlined.RebaseEdit
            override val twoToneIcon get() = Icons.TwoTone.RebaseEdit
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_editor)
        }

        @Serializable
        data class Optimizer(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 92,
            title = R.string.svg_optimizer,
            subtitle = R.string.svg_optimizer_sub
        ) {
            override val group get() = Group.Svg
            override val order get() = 3
            override val simpleName get() = "SVG_Optimizer"
            override val icon get() = Icons.Outlined.Bolt
            override val twoToneIcon get() = Icons.TwoTone.Bolt
            override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_optimizer)
        }
    }

    @Serializable
    data class TiffTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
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

        @Serializable
        sealed class Type(
            @StringRes val title: Int,
            @StringRes val subtitle: Int
        ) {

            val icon: ImageVector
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

    companion object : ScreenConstants by ScreenConstants

}

data class ScreenGroup(
    val entries: List<Screen>,
    @StringRes val title: Int,
    val selectedIcon: ImageVector,
    val baseIcon: ImageVector
) {
    fun icon(isSelected: Boolean) = if (isSelected) selectedIcon else baseIcon
}