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

package com.t8rin.imagetoolbox.core.ui.utils.navigation

import androidx.annotation.StringRes
import com.t8rin.imagetoolbox.core.games.presentation.components.utils.ArcadeGameRegistry
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getStringEnglish
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.AiTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ApngTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.AppLogs
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ArchiveTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.AsciiArt
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.AudioCoverExtractor
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Base64Tools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.BatchRename
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ChecksumTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Cipher
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.CodePreview
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.CollageMaker
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ColorLibrary
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ColorTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Compare
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.CompressionLab
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Crop
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Curves
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.DeleteExif
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.DocumentScanner
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Draw
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.DuplicateFinder
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.EasterEgg
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.EditExif
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.EraseBackground
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Filter
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.FormatConversion
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.FractalGeneration
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Gallery
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.GifTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.GradientMaker
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Help
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ImageCutter
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ImagePreview
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ImageSplitting
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ImageStacking
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ImageStitching
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.JxlTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.LibrariesInfo
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.LibraryDetails
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.LimitResize
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.LoadNetImage
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Main
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.MarkupLayers
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.MeshGradients
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.MultiFrameFusion
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.NoiseGeneration
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.PalettePdfTool
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.PaletteTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.PdfTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Photomosaic
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.PickColorFromImage
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.RecognizeText
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ResizeAndConvert
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ScanQrCode
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ScreenshotFraming
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Settings
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.SettingsCategory
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ShaderStudio
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.SingleEdit
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.SvgTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.TextureGeneration
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.TiffTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.UsageStatistics
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.WallpapersExport
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Watermarking
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.WebpTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.WeightResize
import com.t8rin.imagetoolbox.core.utils.appContext

fun Screen.matchesSearchQuery(query: String): Boolean {
    val trimmedQuery = query.trim()

    if (trimmedQuery.isEmpty()) return true

    val searchableText = listOf(
        searchText(appContext::getString),
        searchText { appContext.getStringEnglish(it) }
    ).joinToString(separator = " ")

    return searchableText.contains(
        other = trimmedQuery,
        ignoreCase = true
    ) || trimmedQuery.split(Regex("\\s+")).all { word ->
        searchableText.contains(
            other = word,
            ignoreCase = true
        )
    }
}

fun Screen.searchText(resolveString: (Int) -> String): String {
    val typeStrings = when (this) {
        is Screen.ArcadeGames -> ArcadeGameRegistry.games.map { it.title }
        is ApngTools -> type?.let { listOf(it.title, it.subtitle) }
        is Filter -> type?.let { listOf(it.title, it.subtitle) }
        is GifTools -> type?.let { listOf(it.title, it.subtitle) }
        is JxlTools -> type?.let { listOf(it.title, it.subtitle) }
        is RecognizeText -> type?.let { listOf(it.title, it.subtitle) }
        is Screen.VideoTools.Trim -> listOf(R.string.video_fast_trim)
        is Screen.VideoTools.Merge -> listOf(
            R.string.transition,
            R.string.video_transition_duration
        )

        is Screen.VideoTools.DualCrop -> listOf(R.string.vertical, R.string.horizontal)
        is Screen.VideoTools.Repair -> listOf(R.string.video_repair_reference)
        is Screen.VideoTools.Overlay -> listOf(R.string.video_sticker)
        is Screen.VideoTools.Visualizer -> listOf(
            R.string.waveform,
            R.string.video_radial_spectrum,
            R.string.video_spectrum_bands
        )

        is Screen.VideoTools.Filters -> listOf(
            R.string.video_chroma_key,
            R.string.video_heatmap,
            R.string.video_filter_deinterlace,
            R.string.video_filter_temporal_denoise,
            R.string.type_denoise,
            R.string.cube_lut
        )
        is WebpTools -> type?.let { listOf(it.title, it.subtitle) }
        is TiffTools -> type?.let { listOf(it.title, it.subtitle) }
        else -> null
    }.orEmpty()
    return (listOfNotNull(title, subtitle, searchKeywordsRes()) + typeStrings)
        .filter { it != 0 }
        .map(resolveString)
        .plus(simpleName.replace("_", " "))
        .joinToString(separator = " ")
}

@StringRes
private fun Screen.searchKeywordsRes(): Int? = when (this) {
    is SingleEdit -> R.string.search_keywords_single_edit
    is ResizeAndConvert -> R.string.search_keywords_resize_and_convert
    is WeightResize -> R.string.search_keywords_weight_resize
    is Crop -> R.string.search_keywords_crop
    is Curves -> R.string.search_keywords_tone_curves
    is Filter -> R.string.search_keywords_filter
    is Draw -> R.string.search_keywords_draw
    is DuplicateFinder -> R.string.search_keywords_duplicate_finder
    is Cipher -> R.string.search_keywords_cipher
    is EraseBackground -> R.string.search_keywords_erase_background
    is ImagePreview -> R.string.search_keywords_image_preview
    is Gallery -> R.string.search_keywords_gallery
    is ImageStitching -> R.string.search_keywords_image_stitching
    is LoadNetImage -> R.string.search_keywords_load_net_image
    is PickColorFromImage -> R.string.search_keywords_pick_color_from_image
    is PaletteTools -> R.string.search_keywords_palette_tools
    is Photomosaic -> R.string.search_keywords_photomosaic
    is MultiFrameFusion -> R.string.search_keywords_multi_frame_fusion
    is DeleteExif -> R.string.search_keywords_delete_exif
    is Compare -> R.string.search_keywords_compare
    is CompressionLab -> R.string.search_keywords_compression_lab
    is CodePreview -> R.string.search_keywords_code_preview
    is ScreenshotFraming -> R.string.screenshot_framing_search
    is Screen.EmojiKitchen -> R.string.emoji_kitchen_search_keywords
    is LimitResize -> R.string.search_keywords_limit_resize
    is PdfTools -> R.string.search_keywords_pdf_tools
    is RecognizeText -> R.string.search_keywords_recognize_text
    is GradientMaker -> R.string.search_keywords_gradient_maker
    is Watermarking -> R.string.search_keywords_watermarking
    is GifTools -> R.string.search_keywords_gif_tools
    is ApngTools -> R.string.search_keywords_apng_tools
    is ArchiveTools -> R.string.search_keywords_zip
    is JxlTools -> R.string.search_keywords_jxl_tools
    is SvgTools.ImagesToSvg -> R.string.search_keywords_svg_maker
    is SvgTools.Editor -> R.string.search_keywords_svg_editor
    is SvgTools.Optimizer -> R.string.search_keywords_svg_optimizer
    is SvgTools -> R.string.search_keywords_svg_tools
    is FormatConversion -> R.string.search_keywords_format_conversion
    is FractalGeneration -> R.string.search_keywords_fractal_generation
    is DocumentScanner -> R.string.search_keywords_document_scanner
    is ScanQrCode -> R.string.search_keywords_scan_qr_code
    is ImageStacking -> R.string.search_keywords_image_stacking
    is ImageSplitting -> R.string.search_keywords_image_splitting
    is ColorTools -> R.string.search_keywords_color_tools
    is WebpTools -> R.string.search_keywords_webp_tools
    is TiffTools -> R.string.search_keywords_tiff_tools
    is NoiseGeneration -> R.string.search_keywords_noise_generation
    is TextureGeneration -> R.string.search_keywords_texture_generation
    is CollageMaker -> R.string.search_keywords_collage_maker
    is MarkupLayers -> R.string.search_keywords_markup_layers
    is Base64Tools -> R.string.search_keywords_base64_tools
    is BatchRename -> R.string.search_keywords_batch_rename
    is ChecksumTools -> R.string.search_keywords_checksum_tools
    is MeshGradients -> R.string.search_keywords_mesh_gradients
    is EditExif -> R.string.search_keywords_edit_exif
    is ImageCutter -> R.string.search_keywords_image_cutter
    is AudioCoverExtractor -> R.string.search_keywords_audio_cover_extractor
    is WallpapersExport -> R.string.search_keywords_wallpapers_export
    is AsciiArt -> R.string.search_keywords_ascii_art
    is AiTools -> R.string.search_keywords_ai_tools
    is ColorLibrary -> R.string.search_keywords_color_library
    is ShaderStudio -> R.string.search_keywords_shader_studio
    is PdfTools.Merge -> R.string.search_keywords_pdf_merge
    is PdfTools.Split -> R.string.search_keywords_pdf_split
    is PdfTools.Rotate -> R.string.search_keywords_pdf_rotate
    is PdfTools.Rearrange -> R.string.search_keywords_pdf_rearrange
    is PdfTools.PageNumbers -> R.string.search_keywords_pdf_page_numbers
    is PdfTools.OCR -> R.string.search_keywords_pdf_ocr
    is PdfTools.Watermark -> R.string.search_keywords_pdf_watermark
    is PdfTools.Signature -> R.string.search_keywords_pdf_signature
    is PdfTools.Markup -> R.string.search_keywords_pdf_markup
    is PdfTools.Protect -> R.string.search_keywords_pdf_protect
    is PdfTools.Unlock -> R.string.search_keywords_pdf_unlock
    is PdfTools.Compress -> R.string.search_keywords_pdf_compress
    is PdfTools.Grayscale -> R.string.search_keywords_pdf_grayscale
    is PdfTools.Repair -> R.string.search_keywords_pdf_repair
    is PdfTools.Metadata -> R.string.search_keywords_pdf_metadata
    is PdfTools.RemovePages -> R.string.search_keywords_pdf_remove_pages
    is PdfTools.Crop -> R.string.search_keywords_pdf_crop
    is PdfTools.Flatten -> R.string.search_keywords_pdf_flatten
    is PdfTools.ExtractImages -> R.string.search_keywords_pdf_extract_images
    is PdfTools.ZipConvert -> R.string.search_keywords_pdf_zip_convert
    is PdfTools.ComicToPdf -> R.string.search_keywords_pdf_comic_to_pdf
    is PdfTools.Print -> R.string.search_keywords_pdf_print
    is PdfTools.Preview -> R.string.search_keywords_pdf_preview
    is PdfTools.DarkMode -> R.string.search_keywords_pdf_dark_mode
    is PdfTools.ImagesToPdf -> R.string.search_keywords_pdf_images_to_pdf
    is PdfTools.PdfContactSheet -> R.string.search_keywords_pdf_contact_sheet
    is PdfTools.ComparePdf -> R.string.compare_pdf_sub
    is PdfTools.ResizePdfPages -> R.string.resize_pdf_pages_sub
    is PdfTools.SanitizePdf -> R.string.sanitize_pdf_sub
    is PdfTools.ExtractPages -> R.string.search_keywords_pdf_extract_pages
    is PdfTools.RemoveAnnotations -> R.string.search_keywords_pdf_remove_annotations
    is Screen.VideoTools,
    is Screen.VideoTools.Preview,
    is Screen.VideoTools.Trim,
    is Screen.VideoTools.Crop,
    is Screen.VideoTools.Speed,
    is Screen.VideoTools.Merge,
    is Screen.VideoTools.Split,
    is Screen.VideoTools.Compress,
    is Screen.VideoTools.Resize,
    is Screen.VideoTools.Rotate,
    is Screen.VideoTools.Reverse,
    is Screen.VideoTools.Mute,
    is Screen.VideoTools.ExtractAudio,
    is Screen.VideoTools.ReplaceAudio,
    is Screen.VideoTools.Watermark,
    is Screen.VideoTools.Repair,
    is Screen.VideoTools.Metadata,
    is Screen.VideoTools.Images,
    is Screen.VideoTools.ContactSheet,
    is Screen.VideoTools.Subtitles,
    is Screen.VideoTools.Convert,
    is Screen.VideoTools.ToAnimation,
    is Screen.VideoTools.FromAnimation,
    is Screen.VideoTools.Adjust,
    is Screen.VideoTools.Filters,
    is Screen.VideoTools.Framing,
    is Screen.VideoTools.Silence,
    is Screen.VideoTools.Visualizer,
    is Screen.VideoTools.MotionPhotoCreator,
    is Screen.VideoTools.Stabilizer,
    is Screen.VideoTools.Fade,
    is Screen.VideoTools.Volume,
    is Screen.VideoTools.AudioToVideo,
    is Screen.VideoTools.Overlay,
    is Screen.VideoTools.DualCrop,
    is Screen.VideoTools.Collage,
    is Screen.VideoTools.MotionPhoto,
    is Screen.VideoTools.Freeze,
    is Screen.VideoTools.ExtractSubtitles,
    is PalettePdfTool,
    is EasterEgg,
    is Main,
    is Settings,
    is SettingsCategory,
    is Screen.ThemeEditor,
    is AppLogs,
    is LibrariesInfo,
    is LibraryDetails,
    is Screen.Assistant,
    is Help,
    is UsageStatistics,
    is Screen.ArcadeGames,
    is Screen.StorageUsage,
    is Screen.ArcadeStatistics -> null
}