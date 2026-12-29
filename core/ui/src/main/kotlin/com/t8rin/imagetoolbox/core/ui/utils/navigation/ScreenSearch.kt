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
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.VideoTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.WallpapersExport
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.Watermarking
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.WebpTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.WeightResize
import com.t8rin.imagetoolbox.core.utils.appContext

fun Screen.matchesSearchQuery(query: String): Boolean {
    val trimmedQuery = query.trim()

    if (trimmedQuery.isEmpty()) return true

    val searchableText = searchText {
        "${appContext.getString(it)} ${appContext.getStringEnglish(it)}"
    }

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
    val mode = when (this) {
        is ApngTools -> type?.let { listOf(it.title, it.subtitle) }
        is Filter -> type?.let { listOf(it.title, it.subtitle) }
        is GifTools -> type?.let { listOf(it.title, it.subtitle) }
        is JxlTools -> type?.let { listOf(it.title, it.subtitle) }
        is RecognizeText -> type?.let { listOf(it.title, it.subtitle) }
        is WebpTools -> type?.let { listOf(it.title, it.subtitle) }
        is TiffTools -> type?.let { listOf(it.title, it.subtitle) }
        else -> null
    }

    return (listOf(title, subtitle) + searchKeywordsRes() + mode.orEmpty())
        .filter { it != 0 }
        .map(resolveString)
        .plus(simpleName.replace("_", " "))
        .joinToString(separator = " ")
}

private fun Screen.searchKeywordsRes(): List<Int> = when (this) {
    is SingleEdit -> listOf(R.string.search_keywords_single_edit)
    is ResizeAndConvert -> listOf(R.string.search_keywords_resize_and_convert)
    is WeightResize -> listOf(R.string.search_keywords_weight_resize)
    is Crop -> listOf(R.string.search_keywords_crop)
    is Curves -> listOf(R.string.search_keywords_tone_curves)
    is Filter -> listOf(R.string.search_keywords_filter)
    is Draw -> listOf(R.string.search_keywords_draw)
    is DuplicateFinder -> listOf(R.string.search_keywords_duplicate_finder)
    is Cipher -> listOf(R.string.search_keywords_cipher)
    is EraseBackground -> listOf(R.string.search_keywords_erase_background)
    is ImagePreview -> listOf(R.string.search_keywords_image_preview)
    is Gallery -> listOf(R.string.search_keywords_gallery)
    is ImageStitching -> listOf(R.string.search_keywords_image_stitching)
    is LoadNetImage -> listOf(R.string.search_keywords_load_net_image)
    is PickColorFromImage -> listOf(R.string.search_keywords_pick_color_from_image)
    is PaletteTools -> listOf(R.string.search_keywords_palette_tools)
    is Photomosaic -> listOf(R.string.search_keywords_photomosaic)
    is MultiFrameFusion -> listOf(R.string.search_keywords_multi_frame_fusion)
    is DeleteExif -> listOf(R.string.search_keywords_delete_exif)
    is Compare -> listOf(R.string.search_keywords_compare)
    is CompressionLab -> listOf(R.string.search_keywords_compression_lab)
    is CodePreview -> listOf(R.string.search_keywords_code_preview)
    is ScreenshotFraming -> listOf(R.string.screenshot_framing_search)
    is Screen.EmojiKitchen -> listOf(R.string.emoji_kitchen_search_keywords)
    is LimitResize -> listOf(R.string.search_keywords_limit_resize)
    is PdfTools -> listOf(R.string.search_keywords_pdf_tools)
    is RecognizeText -> listOf(R.string.search_keywords_recognize_text)
    is GradientMaker -> listOf(R.string.search_keywords_gradient_maker)
    is Watermarking -> listOf(R.string.search_keywords_watermarking)
    is GifTools -> listOf(R.string.search_keywords_gif_tools)
    is ApngTools -> listOf(R.string.search_keywords_apng_tools)
    is ArchiveTools -> listOf(R.string.search_keywords_zip)
    is JxlTools -> listOf(R.string.search_keywords_jxl_tools)
    is SvgTools.ImagesToSvg -> listOf(R.string.search_keywords_svg_maker)
    is SvgTools.Editor -> listOf(R.string.search_keywords_svg_editor)
    is SvgTools.Optimizer -> listOf(R.string.search_keywords_svg_optimizer)
    is SvgTools -> listOf(R.string.search_keywords_svg_tools)
    is FormatConversion -> listOf(R.string.search_keywords_format_conversion)
    is FractalGeneration -> listOf(R.string.search_keywords_fractal_generation)
    is DocumentScanner -> listOf(R.string.search_keywords_document_scanner)
    is ScanQrCode -> listOf(R.string.search_keywords_scan_qr_code)
    is ImageStacking -> listOf(R.string.search_keywords_image_stacking)
    is ImageSplitting -> listOf(R.string.search_keywords_image_splitting)
    is ColorTools -> listOf(R.string.search_keywords_color_tools)
    is WebpTools -> listOf(R.string.search_keywords_webp_tools)
    is TiffTools -> listOf(R.string.search_keywords_tiff_tools)
    is NoiseGeneration -> listOf(R.string.search_keywords_noise_generation)
    is TextureGeneration -> listOf(R.string.search_keywords_texture_generation)
    is CollageMaker -> listOf(R.string.search_keywords_collage_maker)
    is MarkupLayers -> listOf(R.string.search_keywords_markup_layers)
    is Base64Tools -> listOf(R.string.search_keywords_base64_tools)
    is BatchRename -> listOf(R.string.search_keywords_batch_rename)
    is ChecksumTools -> listOf(R.string.search_keywords_checksum_tools)
    is MeshGradients -> listOf(R.string.search_keywords_mesh_gradients)
    is EditExif -> listOf(R.string.search_keywords_edit_exif)
    is ImageCutter -> listOf(R.string.search_keywords_image_cutter)
    is AudioCoverExtractor -> listOf(R.string.search_keywords_audio_cover_extractor)
    is WallpapersExport -> listOf(R.string.search_keywords_wallpapers_export)
    is AsciiArt -> listOf(R.string.search_keywords_ascii_art)
    is AiTools -> listOf(R.string.search_keywords_ai_tools)
    is ColorLibrary -> listOf(R.string.search_keywords_color_library)
    is ShaderStudio -> listOf(R.string.search_keywords_shader_studio)
    is PdfTools.Merge -> listOf(R.string.search_keywords_pdf_merge)
    is PdfTools.Split -> listOf(R.string.search_keywords_pdf_split)
    is PdfTools.Rotate -> listOf(R.string.search_keywords_pdf_rotate)
    is PdfTools.Rearrange -> listOf(R.string.search_keywords_pdf_rearrange)
    is PdfTools.PageNumbers -> listOf(R.string.search_keywords_pdf_page_numbers)
    is PdfTools.OCR -> listOf(R.string.search_keywords_pdf_ocr)
    is PdfTools.Watermark -> listOf(R.string.search_keywords_pdf_watermark)
    is PdfTools.Signature -> listOf(R.string.search_keywords_pdf_signature)
    is PdfTools.Markup -> listOf(R.string.search_keywords_pdf_markup)
    is PdfTools.Protect -> listOf(R.string.search_keywords_pdf_protect)
    is PdfTools.Unlock -> listOf(R.string.search_keywords_pdf_unlock)
    is PdfTools.Compress -> listOf(R.string.search_keywords_pdf_compress)
    is PdfTools.Grayscale -> listOf(R.string.search_keywords_pdf_grayscale)
    is PdfTools.Repair -> listOf(R.string.search_keywords_pdf_repair)
    is PdfTools.Metadata -> listOf(R.string.search_keywords_pdf_metadata)
    is PdfTools.RemovePages -> listOf(R.string.search_keywords_pdf_remove_pages)
    is PdfTools.Crop -> listOf(R.string.search_keywords_pdf_crop)
    is PdfTools.Flatten -> listOf(R.string.search_keywords_pdf_flatten)
    is PdfTools.ExtractImages -> listOf(R.string.search_keywords_pdf_extract_images)
    is PdfTools.ZipConvert -> listOf(R.string.search_keywords_pdf_zip_convert)
    is PdfTools.ComicToPdf -> listOf(R.string.search_keywords_pdf_comic_to_pdf)
    is PdfTools.Print -> listOf(R.string.search_keywords_pdf_print)
    is PdfTools.Preview -> listOf(R.string.search_keywords_pdf_preview)
    is PdfTools.DarkMode -> listOf(R.string.search_keywords_pdf_dark_mode)
    is PdfTools.ImagesToPdf -> listOf(R.string.search_keywords_pdf_images_to_pdf)
    is PdfTools.PdfContactSheet -> listOf(R.string.search_keywords_pdf_contact_sheet)
    is PdfTools.ComparePdf -> listOf(R.string.search_keywords_compare)
    is PdfTools.ResizePdfPages -> listOf(
        R.string.page_size,
        R.string.width,
        R.string.height,
        R.string.scale
    )

    is PdfTools.SanitizePdf -> listOf(
        R.string.pdf_forms,
        R.string.pdf_attachments,
        R.string.pdf_scripts,
        R.string.metadata
    )

    is PdfTools.ExtractPages -> listOf(R.string.search_keywords_pdf_extract_pages)
    is PdfTools.RemoveAnnotations -> listOf(R.string.search_keywords_pdf_remove_annotations)
    is VideoTools -> listOf(
        R.string.edit,
        R.string.video_filters,
        R.string.convert_video,
        R.string.trim_video,
        R.string.merge_video
    )

    is VideoTools.Preview -> listOf(
        R.string.search_keywords_image_preview,
        R.string.play,
        R.string.help_tip_video_preview_step_1
    )

    is VideoTools.Trim -> listOf(
        R.string.cut,
        R.string.video_fast_trim,
        R.string.video_add_range,
        R.string.video_remove_range
    )

    is VideoTools.Crop -> listOf(R.string.search_keywords_crop, R.string.video_keep_ratio)
    is VideoTools.Speed -> listOf(
        R.string.video_constant_speed,
        R.string.video_variable_speed,
        R.string.video_start_speed,
        R.string.video_end_speed,
        R.string.video_pitch
    )

    is VideoTools.Merge -> listOf(
        R.string.transition,
        R.string.video_transition_duration,
        R.string.video_slide_duration,
        R.string.video_pick_audio
    )

    is VideoTools.Split -> listOf(
        R.string.video_split_points,
        R.string.video_parts,
        R.string.video_add_point
    )

    is VideoTools.Compress -> listOf(
        R.string.search_keywords_weight_resize,
        R.string.video_target_size,
        R.string.video_bitrate
    )

    is VideoTools.Resize -> listOf(R.string.resolution, R.string.scale, R.string.video_keep_ratio)
    is VideoTools.Rotate -> listOf(
        R.string.rotation,
        R.string.orientation,
        R.string.video_flip_h,
        R.string.video_flip_v
    )

    is VideoTools.Reverse -> listOf(
        R.string.video_reverse_audio,
        R.string.video_loop_pause,
        R.string.video_hold_end
    )

    is VideoTools.Mute -> listOf(R.string.audio, R.string.video_audio_track, R.string.video_volume)
    is VideoTools.ExtractAudio -> listOf(
        R.string.video_audio_track,
        R.string.video_audio_codec,
        R.string.video_sample_rate
    )

    is VideoTools.ReplaceAudio -> listOf(
        R.string.video_pick_audio,
        R.string.video_loop_audio,
        R.string.video_original_volume
    )

    is VideoTools.Watermark -> listOf(
        R.string.search_keywords_watermarking,
        R.string.video_y_position
    )

    is VideoTools.Repair -> listOf(R.string.video_repair_reference)
    is VideoTools.Metadata -> listOf(
        R.string.video_artist,
        R.string.video_album,
        R.string.video_genre,
        R.string.video_year,
        R.string.video_comment
    )

    is VideoTools.Images -> listOf(
        R.string.video_selected_frames,
        R.string.video_all_frames,
        R.string.video_frame_interval
    )

    is VideoTools.ContactSheet -> listOf(R.string.video_timestamps, R.string.frames)
    is VideoTools.Subtitles -> listOf(
        R.string.video_pick_subtitles,
        R.string.video_y_position,
        R.string.font_size
    )

    is VideoTools.Convert -> listOf(
        R.string.video_codec,
        R.string.video_profile,
        R.string.video_audio_codec,
        R.string.video_keyframe_interval,
        R.string.video_convert_to_sdr
    )

    is VideoTools.ToAnimation -> listOf(
        R.string.frames,
        R.string.video_max_fps,
        R.string.frame_delay
    )

    is VideoTools.FromAnimation -> listOf(
        R.string.video_original_timing,
        R.string.frame_delay,
        R.string.video_max_fps
    )

    is VideoTools.Adjust -> listOf(
        R.string.exposure,
        R.string.highlights,
        R.string.shadows,
        R.string.contrast,
        R.string.saturation
    )

    is VideoTools.Filters -> listOf(
        R.string.video_chroma_key,
        R.string.video_heatmap,
        R.string.video_filter_deinterlace,
        R.string.video_filter_temporal_denoise,
        R.string.type_denoise,
        R.string.cube_lut
    )

    is VideoTools.Framing -> listOf(
        R.string.border_thickness,
        R.string.border_color,
        R.string.frame_color
    )

    is VideoTools.Silence -> listOf(
        R.string.video_silence_minimum,
        R.string.video_silence_padding,
        R.string.video_skip_silence,
        R.string.threshold
    )

    is VideoTools.Visualizer -> listOf(
        R.string.waveform,
        R.string.video_radial_spectrum,
        R.string.video_spectrum_bands
    )

    is VideoTools.MotionPhotoCreator -> listOf(
        R.string.video_motion_cover,
        R.string.video_selected_frames
    )

    is VideoTools.Stabilizer -> listOf(R.string.video_camera_smoothing, R.string.auto_crop)
    is VideoTools.Fade -> listOf(
        R.string.video_fade_in,
        R.string.video_fade_out,
        R.string.video_fade_audio
    )

    is VideoTools.Volume -> listOf(
        R.string.video_semitones,
        R.string.video_audio_channels,
        R.string.video_stereo,
        R.string.video_mono,
        R.string.video_fade_audio
    )

    is VideoTools.AudioToVideo -> listOf(R.string.video_pick_audio, R.string.video_motion_cover)
    is VideoTools.Overlay -> listOf(
        R.string.video_sticker,
        R.string.video_overlay_start,
        R.string.video_overlay_duration
    )

    is VideoTools.DualCrop -> listOf(R.string.vertical, R.string.horizontal)
    is VideoTools.Collage -> listOf(
        R.string.search_keywords_collage_maker,
        R.string.horizontal,
        R.string.vertical
    )

    is VideoTools.MotionPhoto -> listOf(R.string.video_motion_cover, R.string.extract)
    is VideoTools.Freeze -> listOf(R.string.video_freeze_here, R.string.video_freeze_duration)
    is VideoTools.ExtractSubtitles -> listOf(R.string.video_subtitle_track, R.string.export)
    is PalettePdfTool -> listOf(
        R.string.palette_pdf_show_names,
        R.string.palette_pdf_show_hex,
        R.string.palette_pdf_color_spacing,
        R.string.palette_pdf_page_margin
    )

    is Screen.ArcadeGames -> ArcadeGameRegistry.games.map { it.title }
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
    is Screen.StorageUsage,
    is Screen.ArcadeStatistics -> emptyList()
}