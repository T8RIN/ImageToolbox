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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation

import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArtTrack
import com.t8rin.imagetoolbox.core.resources.icons.Bolt
import com.t8rin.imagetoolbox.core.resources.icons.BubbleDelete
import com.t8rin.imagetoolbox.core.resources.icons.Build
import com.t8rin.imagetoolbox.core.resources.icons.Compare
import com.t8rin.imagetoolbox.core.resources.icons.Counter
import com.t8rin.imagetoolbox.core.resources.icons.CropSmall
import com.t8rin.imagetoolbox.core.resources.icons.DarkMode
import com.t8rin.imagetoolbox.core.resources.icons.DeleteSweep
import com.t8rin.imagetoolbox.core.resources.icons.Draw
import com.t8rin.imagetoolbox.core.resources.icons.FilterBAndW
import com.t8rin.imagetoolbox.core.resources.icons.FindInPage
import com.t8rin.imagetoolbox.core.resources.icons.FolderZip
import com.t8rin.imagetoolbox.core.resources.icons.GridOn
import com.t8rin.imagetoolbox.core.resources.icons.HouseholdSupplies
import com.t8rin.imagetoolbox.core.resources.icons.ImageCombine
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.resources.icons.KeyVariant
import com.t8rin.imagetoolbox.core.resources.icons.Manga
import com.t8rin.imagetoolbox.core.resources.icons.Panorama
import com.t8rin.imagetoolbox.core.resources.icons.Pdf
import com.t8rin.imagetoolbox.core.resources.icons.Preview
import com.t8rin.imagetoolbox.core.resources.icons.Print
import com.t8rin.imagetoolbox.core.resources.icons.Rotate90Cw
import com.t8rin.imagetoolbox.core.resources.icons.Scanner
import com.t8rin.imagetoolbox.core.resources.icons.ShieldLock
import com.t8rin.imagetoolbox.core.resources.icons.SplitAlt
import com.t8rin.imagetoolbox.core.resources.icons.Stylus
import com.t8rin.imagetoolbox.core.resources.icons.SwapVerticalCircle
import com.t8rin.imagetoolbox.core.resources.icons.TagText
import com.t8rin.imagetoolbox.core.resources.icons.Unarchive
import com.t8rin.imagetoolbox.core.resources.icons.WatermarkAlt
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import com.t8rin.imagetoolbox.core.ui.utils.navigation.withInput
import com.t8rin.imagetoolbox.feature.palette_pdf.presentation.PalettePdfToolScreen
import kotlinx.serialization.Serializable
import android.net.Uri as AndroidUri

@Serializable
data object PdfToolsScreen : Screen.Tool(
    id = 16,
    title = R.string.pdf_tools,
    subtitle = R.string.pdf_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 1
    override val isStackRoot get() = true
    override val simpleName get() = "PDF_Tools"
    override val icon get() = Icons.Outlined.Pdf
    override val twoToneIcon get() = Icons.TwoTone.Pdf
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_pdf_tools)

    override fun ScreenInput.addScreens() {
        images(single = 25, multiple = 6) { ImagesToPdf(uris) }
        images(single = 29, multiple = 8) { PdfContactSheet(uris) }
        files?.apply {
            if (uris.size == 1 && listOf("cbr", "cbz", "cb7", "cbt").any(firstExtension::contains)) {
                add(1, ComicToPdf(firstUri))
            }
        }

        if (extraDataType != ExtraDataType.Pdf) return
        if (uris.size > 1) {
            primary.addAll(1, options(uris, includeAllModes))
            return
        }

        if (uris.isEmpty()) {
            primary.add(1, Merge())
        } else {
            val tools = buildList {
                options(uris).forEach { screen ->
                    when (screen) {
                        is ImagesToPdf, is PdfContactSheet, is PalettePdfToolScreen,
                        is ComparePdf, is ResizePdfPages, is SanitizePdf, is ComicToPdf -> Unit

                        is DarkMode -> add(1, screen)
                        else -> add(screen)
                    }
                }
            }
            primary.addAll(1, tools)
        }

        if (includeAllModes) {
            extra.add(1, ComparePdf(uris))
            extra.add(2, ResizePdfPages(uris))
            extra.add(3, SanitizePdf(uris))
        }
    }

    val options: List<Screen> get() = Screen.inGroup(Group.Pdf)

    fun options(
        uris: List<AndroidUri>?,
        includeAllModes: Boolean = false
    ): List<Screen> {
        if (uris == null) return options

        return options.mapNotNull { screen ->
            when (screen) {
                is ImagesToPdf, is PalettePdfToolScreen -> screen.takeIf { uris.size <= 1 }
                is PdfContactSheet -> screen.takeIf { uris.size <= 1 }?.copy(uris = uris)
                is ComparePdf -> screen.takeIf { uris.size <= 2 || includeAllModes }?.copy(uris = uris)
                else -> screen.withInput(uris)
            }
        }
    }

    @Serializable
    data class Merge(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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
    ) : Screen.Tool(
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