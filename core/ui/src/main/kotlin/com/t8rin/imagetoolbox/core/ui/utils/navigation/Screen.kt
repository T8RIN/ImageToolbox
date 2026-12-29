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

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Animation
import com.t8rin.imagetoolbox.core.resources.icons.Apng
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.CompareArrows
import com.t8rin.imagetoolbox.core.resources.icons.Exif
import com.t8rin.imagetoolbox.core.resources.icons.FilePresent
import com.t8rin.imagetoolbox.core.resources.icons.Gif
import com.t8rin.imagetoolbox.core.resources.icons.Jpg
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.resources.icons.Pdf
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.resources.icons.Texture
import com.t8rin.imagetoolbox.core.resources.icons.Tiff
import com.t8rin.imagetoolbox.core.resources.icons.Webp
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

    val isBetaFeature: Boolean by lazy { isBetaFeature() }

    val simpleName: String by lazy { simpleName() }

    val icon: ImageVector? by lazy { icon() }

    val twoToneIcon: ImageVector? by lazy { twoToneIcon() }

    val canExpandSettings: Boolean by lazy { canExpandSettings() }

    @Serializable
    data class LibraryDetails(
        val name: String,
        val htmlDescription: String,
        val link: String?
    ) : Screen(
        id = -5,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data object LibrariesInfo : Screen(
        id = -4,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data object AppLogs : Screen(
        id = -6,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data class Help(
        val categoryName: String? = null,
        val tipId: String? = null,
        val showButtonHint: Boolean = false
    ) : Screen(
        id = -7,
        title = 0,
        subtitle = 0
    )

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
    )

    @Serializable
    data object UsageStatistics : Screen(
        id = -8,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data object StorageUsage : Screen(
        id = -13,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data object ArcadeStatistics : Screen(
        id = -11,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data class Settings(
        val searchQuery: String = "",
        val targetSetting: Setting? = null
    ) : Screen(
        id = -3,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data class SettingsCategory(
        val categoryId: Int
    ) : Screen(
        id = -9,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data class ThemeEditor(
        val importUri: String? = null
    ) : Screen(
        id = -12,
        title = R.string.app_themes,
        subtitle = 0
    )

    @Serializable
    data object EasterEgg : Screen(
        id = -2,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data object Main : Screen(
        id = -1,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data class SingleEdit(
        val uri: Uri? = null
    ) : Screen(
        id = 0,
        title = R.string.single_edit,
        subtitle = R.string.single_edit_sub
    )

    @Serializable
    data class ResizeAndConvert(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 1,
        title = R.string.resize_and_convert,
        subtitle = R.string.resize_and_convert_sub
    )

    @Serializable
    data class WeightResize(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 2,
        title = R.string.by_bytes_resize,
        subtitle = R.string.by_bytes_resize_sub
    )

    @Serializable
    data class Crop(
        val uri: Uri? = null
    ) : Screen(
        id = 3,
        title = R.string.crop,
        subtitle = R.string.crop_sub
    )

    @Serializable
    data class Filter(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 4,
        title = R.string.filter,
        subtitle = R.string.filter_sub
    ) {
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
    )

    @Serializable
    data class Cipher(
        val uri: Uri? = null
    ) : Screen(
        id = 6,
        title = R.string.cipher,
        subtitle = R.string.cipher_sub
    )

    @Serializable
    data class EraseBackground(
        val uri: Uri? = null
    ) : Screen(
        id = 7,
        title = R.string.background_remover,
        subtitle = R.string.background_remover_sub
    )

    @Serializable
    data class ImagePreview(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 8,
        title = R.string.image_preview,
        subtitle = R.string.image_preview_sub
    )

    @Serializable
    data class ImageStitching(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 9,
        title = R.string.image_stitching,
        subtitle = R.string.image_stitching_sub
    )

    @Serializable
    data class LoadNetImage(
        val url: String = ""
    ) : Screen(
        id = 10,
        title = R.string.load_image_from_net,
        subtitle = R.string.load_image_from_net_sub
    )

    @Serializable
    data class PickColorFromImage(
        val uri: Uri? = null
    ) : Screen(
        id = 11,
        title = R.string.pick_color,
        subtitle = R.string.pick_color_sub
    )

    @Serializable
    data class PaletteTools(
        val uri: Uri? = null
    ) : Screen(
        id = 12,
        title = R.string.palette_tools,
        subtitle = R.string.palette_tools_sub
    )

    @Serializable
    data class DeleteExif(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 13,
        title = R.string.delete_exif,
        subtitle = R.string.delete_exif_sub
    )

    @Serializable
    data class Compare(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 14,
        title = R.string.compare,
        subtitle = R.string.compare_sub
    )

    @Serializable
    data class LimitResize(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 15,
        title = R.string.limits_resize,
        subtitle = R.string.limits_resize_sub
    )

    @Serializable
    data object VideoTools : Screen(
        id = 93,
        title = R.string.video_tools,
        subtitle = R.string.video_tools_sub
    ) {
        val options: List<Screen> by lazy { options(null) }

        fun options(uris: List<AndroidUri>?): List<Screen> = buildList {
            val single = uris.isNullOrEmpty() || uris.size == 1
            val uri = uris?.singleOrNull()

            if (single) add(Trim(uri))
            if (single) add(Crop(uri))
            add(Filters(uris))
            add(Adjust(uris))
            add(Preview(uris))
            add(Compress(uris))
            add(Convert(uris))
            add(Resize(uris))
            add(Merge(uris))
            if (single) add(Split(uri))
            add(Speed(uris))
            add(Rotate(uris))
            add(Stabilizer(uris))
            add(Reverse(uris))
            add(Fade(uris))
            if (single) add(Freeze(uri))
            if (single) add(Overlay(uri))
            if (single) add(DualCrop(uri))
            add(Collage(uris))
            add(Framing(uris))
            add(Watermark(uris))
            if (single) add(Subtitles(uri))
            add(Mute(uris))
            add(Volume(uris))
            add(ExtractAudio(uris))
            if (single) add(ReplaceAudio(uri))
            add(Silence(uris))
            if (single) add(ExtractSubtitles(uri))
            if (single) add(Images(uri))
            add(ContactSheet(uris))
            add(ToAnimation(uris))
            if (uris.isNullOrEmpty()) add(FromAnimation())
            if (uris.isNullOrEmpty()) add(AudioToVideo())
            if (single) add(Visualizer(uri))
            if (uris.isNullOrEmpty()) add(MotionPhoto())
            if (single) add(MotionPhotoCreator(uri))
            if (single) add(Repair(uri))
            add(Metadata(uris))
        }

        @Serializable
        data class Preview(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 136,
            title = R.string.video_preview,
            subtitle = R.string.video_preview_sub
        )

        @Serializable
        data class Trim(
            val uri: Uri? = null
        ) : Screen(
            id = 94,
            title = R.string.trim_video,
            subtitle = R.string.trim_video_sub
        )

        @Serializable
        data class Crop(
            val uri: Uri? = null
        ) : Screen(
            id = 95,
            title = R.string.crop_video,
            subtitle = R.string.crop_video_sub
        )

        @Serializable
        data class Speed(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 96,
            title = R.string.change_video_speed,
            subtitle = R.string.change_video_speed_sub
        )

        @Serializable
        data class Merge(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 97,
            title = R.string.merge_video,
            subtitle = R.string.merge_video_sub
        )

        @Serializable
        data class Split(
            val uri: Uri? = null
        ) : Screen(
            id = 98,
            title = R.string.split_video,
            subtitle = R.string.split_video_sub
        )

        @Serializable
        data class Compress(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 99,
            title = R.string.compress_video,
            subtitle = R.string.compress_video_sub
        )

        @Serializable
        data class Resize(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 100,
            title = R.string.resize_video,
            subtitle = R.string.resize_video_sub
        )

        @Serializable
        data class Rotate(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 101,
            title = R.string.rotate_flip_video,
            subtitle = R.string.rotate_flip_video_sub
        )

        @Serializable
        data class Reverse(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 102,
            title = R.string.reverse_loop_video,
            subtitle = R.string.reverse_loop_video_sub
        )

        @Serializable
        data class Mute(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 103,
            title = R.string.mute_video,
            subtitle = R.string.mute_video_sub
        )

        @Serializable
        data class ExtractAudio(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 104,
            title = R.string.extract_audio,
            subtitle = R.string.extract_audio_sub
        )

        @Serializable
        data class ReplaceAudio(
            val uri: Uri? = null
        ) : Screen(
            id = 105,
            title = R.string.replace_audio,
            subtitle = R.string.replace_audio_sub
        )

        @Serializable
        data class Watermark(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 106,
            title = R.string.watermark_video,
            subtitle = R.string.watermark_video_sub
        )

        @Serializable
        data class Repair(
            val uri: Uri? = null
        ) : Screen(
            id = 134,
            title = R.string.video_repair,
            subtitle = R.string.video_repair_sub
        )

        @Serializable
        data class Metadata(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 107,
            title = R.string.metadata,
            subtitle = R.string.video_metadata_sub
        )

        @Serializable
        data class Images(
            val uri: Uri? = null
        ) : Screen(
            id = 108,
            title = R.string.video_to_images,
            subtitle = R.string.video_to_images_sub
        )

        @Serializable
        data class ContactSheet(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 109,
            title = R.string.video_contact_sheet,
            subtitle = R.string.video_contact_sheet_sub
        )

        @Serializable
        data class Subtitles(
            val uri: Uri? = null
        ) : Screen(
            id = 110,
            title = R.string.add_subtitles,
            subtitle = R.string.add_subtitles_sub
        )

        @Serializable
        data class Convert(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 111,
            title = R.string.convert_video,
            subtitle = R.string.convert_video_sub
        )

        @Serializable
        data class ToAnimation(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 112,
            title = R.string.video_to_animation,
            subtitle = R.string.video_to_animation_sub
        )

        @Serializable
        data class FromAnimation(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 113,
            title = R.string.animation_to_video,
            subtitle = R.string.animation_to_video_sub
        )

        @Serializable
        data class Adjust(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 114,
            title = R.string.video_adjust,
            subtitle = R.string.video_adjust_sub
        )

        @Serializable
        data class Filters(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 115,
            title = R.string.video_filters,
            subtitle = R.string.video_filters_sub
        )

        @Serializable
        data class Framing(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 125,
            title = R.string.video_framing,
            subtitle = R.string.video_framing_sub
        )

        @Serializable
        data class Silence(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 129,
            title = R.string.video_silence,
            subtitle = R.string.video_silence_sub
        )

        @Serializable
        data class Visualizer(
            val uri: Uri? = null
        ) : Screen(
            id = 130,
            title = R.string.video_visualizer,
            subtitle = R.string.video_visualizer_sub
        )

        @Serializable
        data class MotionPhotoCreator(
            val uri: Uri? = null
        ) : Screen(
            id = 131,
            title = R.string.video_motion_photo_creator,
            subtitle = R.string.video_motion_photo_creator_sub
        )

        @Serializable
        data class Stabilizer(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 132,
            title = R.string.video_stabilizer,
            subtitle = R.string.video_stabilizer_sub
        )

        @Serializable
        data class Fade(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 117,
            title = R.string.video_fade,
            subtitle = R.string.video_fade_sub
        )

        @Serializable
        data class Volume(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 118,
            title = R.string.video_adjust_audio,
            subtitle = R.string.video_volume_sub
        )

        @Serializable
        data class AudioToVideo(
            val uri: Uri? = null
        ) : Screen(
            id = 119,
            title = R.string.video_audio_to_video,
            subtitle = R.string.video_audio_to_video_sub
        )

        @Serializable
        data class Overlay(
            val uri: Uri? = null
        ) : Screen(
            id = 120,
            title = R.string.video_overlay,
            subtitle = R.string.video_overlay_sub
        )

        @Serializable
        data class DualCrop(
            val uri: Uri? = null
        ) : Screen(
            id = 133,
            title = R.string.video_dual_crop,
            subtitle = R.string.video_dual_crop_sub
        )

        @Serializable
        data class Collage(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 121,
            title = R.string.video_collage,
            subtitle = R.string.video_collage_sub
        )

        @Serializable
        data class MotionPhoto(
            val uri: Uri? = null
        ) : Screen(
            id = 122,
            title = R.string.video_motion_photo,
            subtitle = R.string.video_motion_photo_sub
        )

        @Serializable
        data class Freeze(
            val uri: Uri? = null
        ) : Screen(
            id = 123,
            title = R.string.video_freeze,
            subtitle = R.string.video_freeze_sub
        )

        @Serializable
        data class ExtractSubtitles(
            val uri: Uri? = null
        ) : Screen(
            id = 124,
            title = R.string.video_extract_subtitles,
            subtitle = R.string.video_extract_subtitles_sub
        )
    }

    @Serializable
    data object PdfTools : Screen(
        id = 16,
        title = R.string.pdf_tools,
        subtitle = R.string.pdf_tools_sub
    ) {
        val options: List<Screen> by lazy { options(null) }

        fun options(
            uris: List<AndroidUri>?,
            includeAllModes: Boolean = false
        ): List<Screen> = buildList {
            val count = uris?.size ?: 0
            val single = count <= 1
            val uri = uris?.singleOrNull()

            if (single) {
                add(Preview(uri))
                add(ImagesToPdf())
                add(ExtractPages(uri))
                add(Markup(uri))
            }
            add(Merge(uris))
            if (single) {
                add(Split(uri))
                add(RemovePages(uri))
                add(Rotate(uri))
                add(Rearrange(uri))
                add(Crop(uri))
            }
            add(PageNumbers(uris))
            if (single) {
                add(Watermark(uri))
                add(Signature(uri))
            }
            add(Compress(uris))
            if (single) add(RemoveAnnotations(uri))
            add(Flatten(uris))
            add(Print(uris))
            add(Grayscale(uris))
            add(Repair(uris))
            add(Protect(uris))
            add(Unlock(uris))
            add(DarkMode(uris))
            if (single) add(Metadata(uri))
            add(ExtractImages(uris))
            add(OCR(uris))
            add(ZipConvert(uris))
            if (single) {
                add(PdfContactSheet(uris))
                add(PalettePdfTool())
            }
            if (count <= 2 || includeAllModes) add(ComparePdf(uris))
            add(ResizePdfPages(uris))
            add(SanitizePdf(uris))
            if (single) add(ComicToPdf(uri))
        }

        @Serializable
        data class Merge(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 45,
            title = R.string.merge_pdf,
            subtitle = R.string.merge_pdf_sub
        )

        @Serializable
        data class Split(
            val uri: Uri? = null
        ) : Screen(
            id = 58,
            title = R.string.split_pdf,
            subtitle = R.string.split_pdf_sub
        )

        @Serializable
        data class Rotate(
            val uri: Uri? = null
        ) : Screen(
            id = 47,
            title = R.string.rotate_pdf,
            subtitle = R.string.rotate_pdf_sub
        )

        @Serializable
        data class Rearrange(
            val uri: Uri? = null
        ) : Screen(
            id = 59,
            title = R.string.rearrange_pdf,
            subtitle = R.string.rearrange_pdf_sub
        )

        @Serializable
        data class PageNumbers(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 50,
            title = R.string.page_numbers,
            subtitle = R.string.page_numbers_sub
        )

        @Serializable
        data class OCR(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 62,
            title = R.string.pdf_to_text,
            subtitle = R.string.pdf_to_text_sub
        )

        @Serializable
        data class Watermark(
            val uri: Uri? = null
        ) : Screen(
            id = 51,
            title = R.string.watermark_pdf,
            subtitle = R.string.watermark_pdf_sub
        )

        @Serializable
        data class Signature(
            val uri: Uri? = null
        ) : Screen(
            id = 54,
            title = R.string.signature,
            subtitle = R.string.signature_sub
        )

        @Serializable
        data class Markup(
            val uri: Uri? = null
        ) : Screen(
            id = 44,
            title = R.string.pdf_markup,
            subtitle = R.string.pdf_markup_sub
        )

        @Serializable
        data class Protect(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 53,
            title = R.string.protect_pdf,
            subtitle = R.string.protect_pdf_sub
        )

        @Serializable
        data class Unlock(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 86,
            title = R.string.unlock_pdf,
            subtitle = R.string.unlock_pdf_sub
        )

        @Serializable
        data class Compress(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 67,
            title = R.string.compress_pdf,
            subtitle = R.string.compress_pdf_sub
        )

        @Serializable
        data class Grayscale(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 56,
            title = R.string.grayscale,
            subtitle = R.string.grayscale_pdf_sub
        )

        @Serializable
        data class Repair(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 52,
            title = R.string.repair_pdf,
            subtitle = R.string.repair_pdf_sub
        )

        @Serializable
        data class Metadata(
            val uri: Uri? = null
        ) : Screen(
            id = 61,
            title = R.string.metadata,
            subtitle = R.string.metadata_pdf_sub
        )

        @Serializable
        data class RemovePages(
            val uri: Uri? = null
        ) : Screen(
            id = 46,
            title = R.string.remove_pages_pdf,
            subtitle = R.string.remove_pages_pdf_sub
        )

        @Serializable
        data class Crop(
            val uri: Uri? = null
        ) : Screen(
            id = 48,
            title = R.string.crop_pdf,
            subtitle = R.string.crop_pdf_sub
        )

        @Serializable
        data class Flatten(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 63,
            title = R.string.flatten_pdf,
            subtitle = R.string.flatten_pdf_sub
        )

        @Serializable
        data class ExtractImages(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 49,
            title = R.string.extract_images,
            subtitle = R.string.extract_images_sub
        )

        @Serializable
        data class ZipConvert(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 87,
            title = R.string.zip_pdf,
            subtitle = R.string.zip_pdf_sub
        )

        @Serializable
        data class ComicToPdf(
            val uri: Uri? = null
        ) : Screen(
            id = 135,
            title = R.string.comic_to_pdf,
            subtitle = R.string.comic_to_pdf_sub
        )

        @Serializable
        data class Print(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 55,
            title = R.string.print_pdf,
            subtitle = R.string.print_pdf_sub
        )

        @Serializable
        data class Preview(
            val uri: Uri? = null
        ) : Screen(
            id = 64,
            title = R.string.preview_pdf,
            subtitle = R.string.preview_pdf_sub
        )

        @Serializable
        data class ImagesToPdf(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 65,
            title = R.string.images_to_pdf,
            subtitle = R.string.images_to_pdf_sub
        )

        @Serializable
        data class ExtractPages(
            val uri: Uri? = null
        ) : Screen(
            id = 66,
            title = R.string.pdf_to_images,
            subtitle = R.string.pdf_to_images_sub
        )

        @Serializable
        data class RemoveAnnotations(
            val uri: Uri? = null
        ) : Screen(
            id = 60,
            title = R.string.remove_annotations,
            subtitle = R.string.remove_annotations_sub
        )

        @Serializable
        data class PdfContactSheet(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 79,
            title = R.string.pdf_contact_sheet,
            subtitle = R.string.pdf_contact_sheet_sub
        )

        @Serializable
        data class ComparePdf(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 75,
            title = R.string.compare_pdf,
            subtitle = R.string.compare_pdf_sub
        )

        @Serializable
        data class ResizePdfPages(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 76,
            title = R.string.resize_pdf_pages,
            subtitle = R.string.resize_pdf_pages_sub
        )

        @Serializable
        data class SanitizePdf(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 88,
            title = R.string.sanitize_pdf,
            subtitle = R.string.sanitize_pdf_sub
        )

        @Serializable
        data class DarkMode(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 57,
            title = R.string.pdf_dark_mode,
            subtitle = R.string.pdf_dark_mode_sub
        )
    }

    @Serializable
    data class RecognizeText(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 17,
        title = R.string.recognize_text,
        subtitle = R.string.recognize_text_sub
    ) {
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
    )

    @Serializable
    data class Watermarking(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 19,
        title = R.string.watermarking,
        subtitle = R.string.watermarking_sub,
    )

    @Serializable
    data class GifTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 20,
        title = R.string.gif_tools,
        subtitle = R.string.gif_tools_sub
    ) {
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
    )

    @Serializable
    data class JxlTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 23,
        title = R.string.jxl_tools,
        subtitle = R.string.jxl_tools_sub
    ) {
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
    )

    @Serializable
    data object DocumentScanner : Screen(
        id = 26,
        title = R.string.document_scanner,
        subtitle = R.string.document_scanner_sub
    )

    @Serializable
    data class ScanQrCode(
        val qrCodeContent: String? = null,
        val uriToAnalyze: Uri? = null
    ) : Screen(
        id = 27,
        title = R.string.qr_code,
        subtitle = R.string.barcodes_sub
    )

    @Serializable
    data class ImageStacking(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 28,
        title = R.string.image_stacking,
        subtitle = R.string.image_stacking_sub
    )

    @Serializable
    data class ImageSplitting(
        val uri: Uri? = null
    ) : Screen(
        id = 29,
        title = R.string.image_splitting,
        subtitle = R.string.image_splitting_sub
    )

    @Serializable
    data object ColorTools : Screen(
        id = 30,
        title = R.string.color_tools,
        subtitle = R.string.color_tools_sub
    )

    @Serializable
    data class WebpTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 31,
        title = R.string.webp_tools,
        subtitle = R.string.webp_tools_sub
    ) {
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
    )

    @Serializable
    data class CollageMaker(
        val uris: List<Uri>? = null,
        val projectUri: Uri? = null
    ) : Screen(
        id = 33,
        title = R.string.collage_maker,
        subtitle = R.string.collage_maker_sub
    )

    @Serializable
    data class MarkupLayers(
        val uri: Uri? = null
    ) : Screen(
        id = 34,
        title = R.string.markup_layers,
        subtitle = R.string.markup_layers_sub
    )

    @Serializable
    data class Base64Tools(
        val uri: Uri? = null
    ) : Screen(
        id = 35,
        title = R.string.base_64_tools,
        subtitle = R.string.base_64_tools_sub
    )

    @Serializable
    data class ChecksumTools(
        val uri: Uri? = null,
    ) : Screen(
        id = 36,
        title = R.string.checksum_tools,
        subtitle = R.string.checksum_tools_sub
    )

    @Serializable
    data object MeshGradients : Screen(
        id = -5,
        title = 0,
        subtitle = 0
    )

    @Serializable
    data class EditExif(
        val uri: Uri? = null,
    ) : Screen(
        id = 37,
        title = R.string.edit_exif_screen,
        subtitle = R.string.edit_exif_screen_sub
    )

    @Serializable
    data class ImageCutter(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 38,
        title = R.string.image_cutting,
        subtitle = R.string.image_cutting_sub
    )

    @Serializable
    data class AudioCoverExtractor(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 39,
        title = R.string.audio_cover_extractor,
        subtitle = R.string.audio_cover_extractor_sub
    )

    @Serializable
    data object WallpapersExport : Screen(
        id = 40,
        title = R.string.wallpapers_export,
        subtitle = R.string.wallpapers_export_sub
    )

    @Serializable
    data class AsciiArt(
        val uri: Uri? = null,
    ) : Screen(
        id = 41,
        title = R.string.ascii_art,
        subtitle = R.string.ascii_art_sub
    )

    @Serializable
    data class AiTools(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 42,
        title = R.string.ai_tools,
        subtitle = R.string.ai_tools_sub
    )

    @Serializable
    data object ColorLibrary : Screen(
        id = 43,
        title = R.string.color_library,
        subtitle = R.string.color_library_sub
    )

    @Serializable
    data object ShaderStudio : Screen(
        id = 68,
        title = R.string.shader_studio,
        subtitle = R.string.shader_studio_sub
    )

    @Serializable
    data class TextureGeneration(
        val preset: String? = null
    ) : Screen(
        id = 69,
        title = R.string.texture_generation,
        subtitle = R.string.texture_generation_sub
    )

    @Serializable
    data class BatchRename(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 70,
        title = R.string.batch_rename,
        subtitle = R.string.batch_rename_sub
    )

    @Serializable
    data class DuplicateFinder(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 71,
        title = R.string.duplicate_finder,
        subtitle = R.string.duplicate_finder_sub
    )

    @Serializable
    data class Curves(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 72,
        title = R.string.tone_curves,
        subtitle = R.string.tone_curves_sub
    )

    @Serializable
    data class Photomosaic(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 73,
        title = R.string.photomosaic,
        subtitle = R.string.photomosaic_sub
    )

    @Serializable
    data class MultiFrameFusion(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 77,
        title = R.string.multi_frame_fusion,
        subtitle = R.string.multi_frame_fusion_sub
    )

    @Serializable
    data class CompressionLab(
        val uri: Uri? = null
    ) : Screen(
        id = 78,
        title = R.string.compression_lab,
        subtitle = R.string.compression_lab_sub
    )

    @Serializable
    data class PalettePdfTool(
        val uri: Uri? = null,
        val isPaletteFile: Boolean? = null,
        val paletteFormat: String? = null
    ) : Screen(
        id = 74,
        title = R.string.palette_pdf,
        subtitle = R.string.palette_pdf_sub
    )

    @Serializable
    data object CodePreview : Screen(
        id = 80,
        title = R.string.code_preview_generator,
        subtitle = R.string.code_preview_generator_sub
    )

    @Serializable
    data object Gallery : Screen(
        id = 81,
        title = R.string.gallery_picker,
        subtitle = R.string.custom_gallery_sub
    )

    @Serializable
    data object FractalGeneration : Screen(
        id = 82,
        title = R.string.fractal_generation,
        subtitle = R.string.fractal_generation_sub
    )

    @Serializable
    data class ScreenshotFraming(
        val uris: List<Uri>? = null
    ) : Screen(
        id = 83,
        title = R.string.screenshot_framing,
        subtitle = R.string.screenshot_framing_sub
    )

    @Serializable
    data object EmojiKitchen : Screen(
        id = 84,
        title = R.string.emoji_kitchen,
        subtitle = R.string.emoji_kitchen_description
    )

    @Serializable
    data class ArcadeGames(
        val game: String? = null
    ) : Screen(
        id = 85,
        title = R.string.arcade_games,
        subtitle = R.string.arcade_games_sub
    )

    @Serializable
    data object SvgTools : Screen(
        id = 91,
        title = R.string.svg_tools,
        subtitle = R.string.svg_tools_sub
    ) {
        val options by lazy { options(null) }

        fun options(uris: List<AndroidUri>?): List<Screen> = buildList {
            if (uris == null) add(ImagesToSvg())
            if (uris == null || uris.size == 1) add(Editor(uris?.singleOrNull()))
            add(Optimizer(uris))
        }

        @Serializable
        data class ImagesToSvg(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 24,
            title = R.string.images_to_svg,
            subtitle = R.string.images_to_svg_sub
        )

        @Serializable
        data class Editor(
            val uri: Uri? = null
        ) : Screen(
            id = 89,
            title = R.string.svg_editor,
            subtitle = R.string.svg_editor_sub
        )

        @Serializable
        data class Optimizer(
            val uris: List<Uri>? = null
        ) : Screen(
            id = 92,
            title = R.string.svg_optimizer,
            subtitle = R.string.svg_optimizer_sub
        )
    }

    @Serializable
    data class TiffTools(
        @SerialName("dataType") val type: Type? = null
    ) : Screen(
        id = 90,
        title = R.string.tiff_tools,
        subtitle = R.string.tiff_tools_sub
    ) {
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