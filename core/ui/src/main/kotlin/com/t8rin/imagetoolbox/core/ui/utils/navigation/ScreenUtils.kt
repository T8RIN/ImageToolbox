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

import android.os.Build
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Album
import com.t8rin.imagetoolbox.core.resources.icons.AnimatedImages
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
import com.t8rin.imagetoolbox.core.resources.icons.FileImage
import com.t8rin.imagetoolbox.core.resources.icons.FileRename
import com.t8rin.imagetoolbox.core.resources.icons.FilterBAndW
import com.t8rin.imagetoolbox.core.resources.icons.FilterFrames
import com.t8rin.imagetoolbox.core.resources.icons.FindInPage
import com.t8rin.imagetoolbox.core.resources.icons.FolderZip
import com.t8rin.imagetoolbox.core.resources.icons.FormatPaintVariant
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
import com.t8rin.imagetoolbox.core.resources.icons.Jxl
import com.t8rin.imagetoolbox.core.resources.icons.KeyVariant
import com.t8rin.imagetoolbox.core.resources.icons.Labs
import com.t8rin.imagetoolbox.core.resources.icons.Landscape
import com.t8rin.imagetoolbox.core.resources.icons.Manga
import com.t8rin.imagetoolbox.core.resources.icons.MiniEditLarge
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
import com.t8rin.imagetoolbox.core.resources.icons.ServiceToolbox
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
import com.t8rin.imagetoolbox.core.resources.icons.TiffBox
import com.t8rin.imagetoolbox.core.resources.icons.Unarchive
import com.t8rin.imagetoolbox.core.resources.icons.VectorPolyline
import com.t8rin.imagetoolbox.core.resources.icons.VideoLibrary
import com.t8rin.imagetoolbox.core.resources.icons.VideoSettings
import com.t8rin.imagetoolbox.core.resources.icons.ViewQuilt
import com.t8rin.imagetoolbox.core.resources.icons.VolumeOff
import com.t8rin.imagetoolbox.core.resources.icons.WallArt
import com.t8rin.imagetoolbox.core.resources.icons.WallpaperAlt
import com.t8rin.imagetoolbox.core.resources.icons.WandShine
import com.t8rin.imagetoolbox.core.resources.icons.Watermark
import com.t8rin.imagetoolbox.core.resources.icons.WatermarkAlt
import com.t8rin.imagetoolbox.core.resources.icons.Waves
import com.t8rin.imagetoolbox.core.resources.icons.WebpBox
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.AiTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ApngTools
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.AppLogs
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.ArcadeGames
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
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen.EmojiKitchen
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
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import android.net.Uri as AndroidUri

@Suppress("UnusedReceiverParameter")
internal fun Screen.isBetaFeature(): Boolean = false

internal fun Screen.canExpandSettings(): Boolean = when {
    this is ColorLibrary || this is Gallery || this is ArcadeGames -> false
    id >= 0 -> true
    else -> false
}

internal fun Screen.simpleName(): String = when (this) {
    is Screen.Assistant -> "AI_Assistant"
    is ApngTools -> "APNG_Tools"
    is Cipher -> "Cipher"
    is Compare -> "Compare"
    is CompressionLab -> "Compression_Lab"
    is CodePreview -> "Code_Preview"
    is ScreenshotFraming -> "Screenshot_Framing"
    is EmojiKitchen -> "Emoji_Kitchen"
    is ArcadeGames -> "Arcade_Games"
    is Crop -> "Crop"
    is Curves -> "Tone_Curves"
    is DeleteExif -> "Delete_Exif"
    is Draw -> "Draw"
    is DuplicateFinder -> "Duplicate_Finder"
    is EasterEgg -> "Easter_Egg"
    is EraseBackground -> "Erase_Background"
    is Filter -> "Filter"
    is PalettePdfTool -> "Palette_PDF"
    is PaletteTools -> "Palette_Tools"
    is Photomosaic -> "Photomosaic"
    is GifTools -> "GIF_Tools"
    is GradientMaker -> "Gradient_Maker"
    is Gallery -> "Gallery"
    is ImagePreview -> "Image_Preview"
    is ImageStitching -> "Image_Stitching"
    is JxlTools -> "JXL_Tools"
    is LimitResize -> "Limit_Resize"
    is LoadNetImage -> "Load_Net_Image"
    is Main -> "Main"
    is VideoTools -> "Video_Tools"
    is VideoTools.Preview -> "VideoTools_Preview"
    is VideoTools.Trim -> "VideoTools_Trim"
    is VideoTools.Crop -> "VideoTools_Crop"
    is VideoTools.Speed -> "VideoTools_Speed"
    is VideoTools.Merge -> "VideoTools_Merge"
    is VideoTools.Split -> "VideoTools_Split"
    is VideoTools.Compress -> "VideoTools_Compress"
    is VideoTools.Resize -> "VideoTools_Resize"
    is VideoTools.Rotate -> "VideoTools_Rotate"
    is VideoTools.Reverse -> "VideoTools_Reverse"
    is VideoTools.Mute -> "VideoTools_Mute"
    is VideoTools.ExtractAudio -> "VideoTools_ExtractAudio"
    is VideoTools.ReplaceAudio -> "VideoTools_ReplaceAudio"
    is VideoTools.Watermark -> "VideoTools_Watermark"
    is VideoTools.Repair -> "VideoTools_Repair"
    is VideoTools.Metadata -> "VideoTools_Metadata"
    is VideoTools.Images -> "VideoTools_Images"
    is VideoTools.ContactSheet -> "VideoTools_ContactSheet"
    is VideoTools.Subtitles -> "VideoTools_Subtitles"
    is VideoTools.Convert -> "VideoTools_Convert"
    is VideoTools.ToAnimation -> "VideoTools_ToAnimation"
    is VideoTools.FromAnimation -> "VideoTools_FromAnimation"
    is VideoTools.Adjust -> "VideoTools_Adjust"
    is VideoTools.Filters -> "VideoTools_Filters"
    is VideoTools.Framing -> "VideoTools_Framing"
    is VideoTools.Silence -> "VideoTools_Silence"
    is VideoTools.Visualizer -> "VideoTools_Visualizer"
    is VideoTools.MotionPhotoCreator -> "VideoTools_MotionPhotoCreator"
    is VideoTools.Stabilizer -> "VideoTools_Stabilizer"
    is VideoTools.Fade -> "VideoTools_Fade"
    is VideoTools.Volume -> "VideoTools_Volume"
    is VideoTools.AudioToVideo -> "VideoTools_AudioToVideo"
    is VideoTools.Overlay -> "VideoTools_Overlay"
    is VideoTools.DualCrop -> "VideoTools_DualCrop"
    is VideoTools.Collage -> "VideoTools_Collage"
    is VideoTools.MotionPhoto -> "VideoTools_MotionPhoto"
    is VideoTools.Freeze -> "VideoTools_Freeze"
    is VideoTools.ExtractSubtitles -> "VideoTools_ExtractSubtitles"
    is PdfTools -> "PDF_Tools"
    is PickColorFromImage -> "Pick_Color_From_Image"
    is RecognizeText -> "Recognize_Text"
    is ResizeAndConvert -> "Resize_And_Convert"
    is WeightResize -> "Resize_By_Bytes"
    is Settings -> "Settings"
    is SettingsCategory -> "Settings_Category"
    is Screen.ThemeEditor -> "Theme_Editor"
    is SingleEdit -> "Single_Edit"
    is Watermarking -> "Watermarking"
    is ArchiveTools -> "ArchiveTools"
    is SvgTools.ImagesToSvg -> "Svg"
    is SvgTools.Editor -> "SVG_Editor"
    is SvgTools.Optimizer -> "SVG_Optimizer"
    is SvgTools -> "SVG_Tools"
    is FormatConversion -> "Convert"
    is FractalGeneration -> "Fractal_Generation"
    is DocumentScanner -> "Document_Scanner"
    is ScanQrCode -> "QR_Code"
    is ImageStacking -> "Image_Stacking"
    is ImageSplitting -> "Image_Splitting"
    is ColorTools -> "Color_Tools"
    is WebpTools -> "WEBP_Tools"
    is TiffTools -> "TIFF_Tools"
    is NoiseGeneration -> "Noise_Generation"
    is TextureGeneration -> "Texture_Generation"
    is CollageMaker -> "Collage_Maker"
    is AppLogs -> "App_Logs"
    is LibrariesInfo -> "Libraries_Info"
    is MarkupLayers -> "Markup_Layers"
    is MultiFrameFusion -> "Multi_Frame_Fusion"
    is Base64Tools -> "Base64_Tools"
    is BatchRename -> "Batch_Rename"
    is ChecksumTools -> "Checksum_Tools"
    is MeshGradients -> "Mesh_Gradients"
    is EditExif -> "Edit_EXIF"
    is ImageCutter -> "Image_Cutting"
    is AudioCoverExtractor -> "Audio_Cover_Extractor"
    is LibraryDetails -> "Library_Details"
    is WallpapersExport -> "Wallpapers_Export"
    is AsciiArt -> "Ascii_Art"
    is AiTools -> "Ai_Tools"
    is ColorLibrary -> "ColorLibrary"
    is ShaderStudio -> "Shader_Studio"
    is Help -> "Help_Tips"
    is UsageStatistics -> "Usage_Statistics"
    is Screen.StorageUsage -> "Storage_Usage"
    is Screen.ArcadeStatistics -> "Arcade_Statistics"
    is PdfTools.Merge -> "PdfTools_Merge"
    is PdfTools.Split -> "PdfTools_Split"
    is PdfTools.Rotate -> "PdfTools_Rotate"
    is PdfTools.Rearrange -> "PdfTools_Rearrange"
    is PdfTools.PageNumbers -> "PdfTools_PageNumbers"
    is PdfTools.OCR -> "PdfTools_OCR"
    is PdfTools.Watermark -> "PdfTools_Watermark"
    is PdfTools.Signature -> "PdfTools_Signature"
    is PdfTools.Markup -> "PdfTools_Markup"
    is PdfTools.Protect -> "PdfTools_Protect"
    is PdfTools.Unlock -> "PdfTools_Unlock"
    is PdfTools.Compress -> "PdfTools_Compress"
    is PdfTools.Grayscale -> "PdfTools_Grayscale"
    is PdfTools.Repair -> "PdfTools_Repair"
    is PdfTools.Metadata -> "PdfTools_Metadata"
    is PdfTools.RemovePages -> "PdfTools_RemovePages"
    is PdfTools.Crop -> "PdfTools_Crop"
    is PdfTools.Flatten -> "PdfTools_Flatten"
    is PdfTools.ExtractImages -> "PdfTools_ExtractImages"
    is PdfTools.ZipConvert -> "PdfTools_ZipConvert"
    is PdfTools.ComicToPdf -> "PdfTools_ComicToPdf"
    is PdfTools.Print -> "PdfTools_Print"
    is PdfTools.Preview -> "PdfTools_Preview"
    is PdfTools.DarkMode -> "PdfTools_DarkMode"
    is PdfTools.ImagesToPdf -> "PdfTools_ImagesToPdf"
    is PdfTools.PdfContactSheet -> "PdfTools_PdfContactSheet"
    is PdfTools.ComparePdf -> "PdfTools_Compare"
    is PdfTools.ResizePdfPages -> "PdfTools_ResizePages"
    is PdfTools.SanitizePdf -> "PdfTools_Sanitize"
    is PdfTools.ExtractPages -> "PdfTools_ExtractPages"
    is PdfTools.RemoveAnnotations -> "PdfTools_RemoveAnnotations"
}

internal fun Screen.icon(): ImageVector? = when (this) {
    is Screen.Assistant -> Icons.Outlined.Neurology
    is EasterEgg,
    is Main,
    is Settings,
    is SettingsCategory,
    is Screen.ThemeEditor,
    is AppLogs,
    is LibrariesInfo,
    is MeshGradients,
    is LibraryDetails,
    is Help,
    is UsageStatistics,
    is Screen.StorageUsage,
    is Screen.ArcadeStatistics -> null

    is SingleEdit -> Icons.Outlined.ImageEdit
    is ApngTools -> Icons.Outlined.ApngBox
    is Cipher -> Icons.Outlined.Encrypted
    is Compare -> Icons.Outlined.Compare
    is CompressionLab -> Icons.Rounded.Labs
    is CodePreview -> Icons.Outlined.Terminal
    is ScreenshotFraming -> Icons.Outlined.WallArt
    is EmojiKitchen -> Icons.Outlined.FamilyStar
    is ArcadeGames -> Icons.Outlined.StadiaController
    is Crop -> Icons.Rounded.CropSmall
    is Curves -> Icons.Outlined.Curve
    is DeleteExif -> Icons.Outlined.Exif
    is Draw -> Icons.Outlined.Draw
    is DuplicateFinder -> Icons.Outlined.ImageSearch
    is EraseBackground -> Icons.Rounded.Eraser
    is Filter -> Icons.Outlined.AutoFixHigh
    is PalettePdfTool -> Icons.Outlined.PaletteSwatch
    is PaletteTools -> Icons.Outlined.PaletteSwatch
    is Photomosaic -> Icons.Outlined.ViewQuilt
    is GifTools -> Icons.Outlined.GifBox
    is GradientMaker -> Icons.Outlined.Gradient
    is Gallery -> Icons.Outlined.ImagesMode
    is ImagePreview -> Icons.Outlined.Landscape
    is ImageStitching -> Icons.Rounded.ImageCombine
    is JxlTools -> Icons.Filled.Jxl
    is LimitResize -> Icons.Outlined.ImageResize
    is LoadNetImage -> Icons.Outlined.ImageDownload
    is VideoTools -> Icons.Outlined.VideoLibrary
    is VideoTools.Preview -> Icons.Outlined.Preview
    is VideoTools.Trim -> Icons.Rounded.Scissors
    is VideoTools.Crop -> Icons.Rounded.CropSmall
    is VideoTools.Speed -> Icons.Outlined.Speed
    is VideoTools.Merge -> Icons.Rounded.ImageCombine
    is VideoTools.Split -> Icons.Outlined.SplitAlt
    is VideoTools.Compress -> Icons.Rounded.Compress
    is VideoTools.Resize -> Icons.Outlined.ImageResize
    is VideoTools.Rotate -> Icons.Outlined.Rotate90Cw
    is VideoTools.Reverse -> Icons.Rounded.Repeat
    is VideoTools.Mute -> Icons.Outlined.VolumeOff
    is VideoTools.ExtractAudio -> Icons.Outlined.AudioFile
    is VideoTools.ReplaceAudio -> Icons.Rounded.ReplaceAudio
    is VideoTools.Watermark -> Icons.Outlined.Watermark
    is VideoTools.Repair -> Icons.Outlined.Build
    is VideoTools.Metadata -> Icons.Outlined.TagText
    is VideoTools.Images -> Icons.Outlined.ArtTrack
    is VideoTools.ContactSheet -> Icons.Outlined.GridOn
    is VideoTools.Subtitles -> Icons.Outlined.ClosedCaptionAdd
    is VideoTools.Convert -> Icons.Outlined.VideoSettings
    is VideoTools.ToAnimation -> Icons.Outlined.AnimatedImages
    is VideoTools.FromAnimation -> Icons.Outlined.Movie
    is VideoTools.Adjust -> Icons.Outlined.PaletteSwatch
    is VideoTools.Filters -> Icons.Outlined.AutoFixHigh
    is VideoTools.Framing -> Icons.Outlined.FilterFrames
    is VideoTools.Silence -> Icons.Outlined.NoiseAlt
    is VideoTools.Visualizer -> Icons.Rounded.Waves
    is VideoTools.MotionPhotoCreator -> Icons.Rounded.MotionPhotosAuto
    is VideoTools.Stabilizer -> Icons.Rounded.CenterFocusStrong
    is VideoTools.Fade -> Icons.Outlined.Gradient
    is VideoTools.Volume -> Icons.Outlined.GraphicEq
    is VideoTools.AudioToVideo -> Icons.Rounded.MusicAdd
    is VideoTools.Overlay -> Icons.Outlined.ImageOverlay
    is VideoTools.DualCrop -> Icons.Rounded.HorizontalSplit
    is VideoTools.Collage -> Icons.Outlined.Collage
    is VideoTools.MotionPhoto -> Icons.Outlined.MotionPhotosOn
    is VideoTools.Freeze -> Icons.Outlined.PauseCircle
    is VideoTools.ExtractSubtitles -> Icons.Outlined.TextSearch
    is PdfTools -> Icons.Outlined.Pdf
    is PickColorFromImage -> Icons.Outlined.Eyedropper
    is RecognizeText -> Icons.Outlined.TextSearch
    is ResizeAndConvert -> Icons.Outlined.MultipleImageEdit
    is WeightResize -> Icons.Outlined.ImageWeight
    is Watermarking -> Icons.Outlined.Watermark
    is ArchiveTools -> Icons.Outlined.FolderZip
    is SvgTools.ImagesToSvg -> Icons.Outlined.VectorPolyline
    is SvgTools.Editor -> Icons.Outlined.RebaseEdit
    is SvgTools.Optimizer -> Icons.Outlined.Bolt
    is SvgTools -> Icons.Outlined.Svg
    is FormatConversion -> Icons.Outlined.ImageConvert
    is FractalGeneration -> Icons.Outlined.Hub
    is DocumentScanner -> Icons.Outlined.DocumentScanner
    is ScanQrCode -> Icons.Outlined.QrCode
    is ImageStacking -> Icons.Outlined.ImageOverlay
    is ImageSplitting -> Icons.Outlined.SplitAlt
    is ColorTools -> Icons.Outlined.Palette
    is WebpTools -> Icons.Outlined.WebpBox
    is TiffTools -> Icons.Outlined.TiffBox
    is NoiseGeneration -> Icons.Outlined.NoiseAlt
    is TextureGeneration -> Icons.Outlined.Brick
    is CollageMaker -> Icons.Outlined.Collage
    is MarkupLayers -> Icons.Outlined.Stacks
    is MultiFrameFusion -> Icons.Outlined.JoinInner
    is Base64Tools -> Icons.Outlined.Base64
    is BatchRename -> Icons.Outlined.FileRename
    is ChecksumTools -> Icons.Rounded.HashTag
    is EditExif -> Icons.Outlined.ExifEdit
    is ImageCutter -> Icons.Outlined.ScissorsSmall
    is AudioCoverExtractor -> Icons.Outlined.Album
    is WallpapersExport -> Icons.Outlined.WallpaperAlt
    is AsciiArt -> Icons.Outlined.Ascii
    is AiTools -> Icons.Outlined.Neurology
    is ColorLibrary -> Icons.Outlined.FormatPaintVariant
    is ShaderStudio -> Icons.Rounded.EvShadow
    is PdfTools.Merge -> Icons.Rounded.ImageCombine
    is PdfTools.Split -> Icons.Outlined.SplitAlt
    is PdfTools.Rotate -> Icons.Outlined.Rotate90Cw
    is PdfTools.Rearrange -> Icons.Outlined.SwapVerticalCircle
    is PdfTools.PageNumbers -> Icons.Outlined.Counter
    is PdfTools.OCR -> Icons.Outlined.FindInPage
    is PdfTools.Watermark -> Icons.Outlined.WatermarkAlt
    is PdfTools.Signature -> Icons.Outlined.Stylus
    is PdfTools.Markup -> Icons.Outlined.Draw
    is PdfTools.Protect -> Icons.Outlined.ShieldLock
    is PdfTools.Unlock -> Icons.Outlined.KeyVariant
    is PdfTools.Compress -> Icons.Outlined.Bolt
    is PdfTools.Grayscale -> Icons.Rounded.FilterBAndW
    is PdfTools.Repair -> Icons.Outlined.Build
    is PdfTools.Metadata -> Icons.Outlined.TagText
    is PdfTools.RemovePages -> Icons.Outlined.DeleteSweep
    is PdfTools.Crop -> Icons.Rounded.CropSmall
    is PdfTools.Flatten -> Icons.Outlined.Panorama
    is PdfTools.ExtractImages -> Icons.Outlined.Unarchive
    is PdfTools.ZipConvert -> Icons.Outlined.FolderZip
    is PdfTools.ComicToPdf -> Icons.Outlined.Manga
    is PdfTools.Print -> Icons.Outlined.Print
    is PdfTools.Preview -> Icons.Outlined.Preview
    is PdfTools.DarkMode -> Icons.Outlined.DarkMode
    is PdfTools.ImagesToPdf -> Icons.Outlined.Scanner
    is PdfTools.PdfContactSheet -> Icons.Outlined.GridOn
    is PdfTools.ComparePdf -> Icons.Outlined.Compare
    is PdfTools.ResizePdfPages -> Icons.Outlined.ImageResize
    is PdfTools.SanitizePdf -> Icons.Outlined.HouseholdSupplies
    is PdfTools.ExtractPages -> Icons.Outlined.ArtTrack
    is PdfTools.RemoveAnnotations -> Icons.Outlined.BubbleDelete
}

internal fun Screen.twoToneIcon(): ImageVector? = when (this) {
    is Screen.Assistant -> Icons.TwoTone.Neurology
    is EasterEgg,
    is Main,
    is Settings,
    is SettingsCategory,
    is Screen.ThemeEditor,
    is AppLogs,
    is LibrariesInfo,
    is MeshGradients,
    is LibraryDetails,
    is Help,
    is UsageStatistics,
    is Screen.StorageUsage,
    is Screen.ArcadeStatistics -> null

    is SingleEdit -> Icons.TwoTone.ImageEdit
    is ApngTools -> Icons.TwoTone.ApngBox
    is Cipher -> Icons.TwoTone.Encrypted
    is Compare -> Icons.TwoTone.Compare
    is CompressionLab -> Icons.TwoTone.Labs
    is CodePreview -> Icons.TwoTone.Terminal
    is ScreenshotFraming -> Icons.TwoTone.WallArt
    is EmojiKitchen -> Icons.TwoTone.FamilyStar
    is ArcadeGames -> Icons.TwoTone.StadiaController
    is Crop -> Icons.TwoTone.CropSmall
    is Curves -> Icons.TwoTone.Curve
    is DeleteExif -> Icons.TwoTone.Exif
    is Draw -> Icons.TwoTone.Draw
    is DuplicateFinder -> Icons.TwoTone.ImageSearch
    is EraseBackground -> Icons.TwoTone.Eraser
    is Filter -> Icons.TwoTone.AutoFixHigh
    is PalettePdfTool -> Icons.TwoTone.PaletteSwatch
    is PaletteTools -> Icons.TwoTone.PaletteSwatch
    is Photomosaic -> Icons.TwoTone.ViewQuilt
    is GifTools -> Icons.TwoTone.GifBox
    is GradientMaker -> Icons.TwoTone.Gradient
    is Gallery -> Icons.TwoTone.ImagesMode
    is ImagePreview -> Icons.TwoTone.Landscape
    is ImageStitching -> Icons.TwoTone.ImageCombine
    is JxlTools -> Icons.Filled.Jxl
    is LimitResize -> Icons.TwoTone.ImageResize
    is LoadNetImage -> Icons.TwoTone.ImageDownload
    is VideoTools -> Icons.TwoTone.VideoLibrary
    is VideoTools.Preview -> Icons.TwoTone.Preview
    is VideoTools.Trim -> Icons.TwoTone.Scissors
    is VideoTools.Crop -> Icons.TwoTone.CropSmall
    is VideoTools.Speed -> Icons.TwoTone.Speed
    is VideoTools.Merge -> Icons.TwoTone.ImageCombine
    is VideoTools.Split -> Icons.TwoTone.SplitAlt
    is VideoTools.Compress -> Icons.TwoTone.Compress
    is VideoTools.Resize -> Icons.TwoTone.ImageResize
    is VideoTools.Rotate -> Icons.TwoTone.Rotate90Cw
    is VideoTools.Reverse -> Icons.Rounded.Repeat
    is VideoTools.Mute -> Icons.TwoTone.VolumeOff
    is VideoTools.ExtractAudio -> Icons.TwoTone.AudioFile
    is VideoTools.ReplaceAudio -> Icons.Rounded.ReplaceAudio
    is VideoTools.Watermark -> Icons.TwoTone.Watermark
    is VideoTools.Repair -> Icons.TwoTone.Build
    is VideoTools.Metadata -> Icons.TwoTone.TagText
    is VideoTools.Images -> Icons.TwoTone.ArtTrack
    is VideoTools.ContactSheet -> Icons.TwoTone.GridOn
    is VideoTools.Subtitles -> Icons.TwoTone.ClosedCaptionAdd
    is VideoTools.Convert -> Icons.TwoTone.VideoSettings
    is VideoTools.ToAnimation -> Icons.TwoTone.AnimatedImages
    is VideoTools.FromAnimation -> Icons.TwoTone.Movie
    is VideoTools.Adjust -> Icons.TwoTone.PaletteSwatch
    is VideoTools.Filters -> Icons.TwoTone.AutoFixHigh
    is VideoTools.Framing -> Icons.TwoTone.FilterFrames
    is VideoTools.Silence -> Icons.TwoTone.NoiseAlt
    is VideoTools.Visualizer -> Icons.Rounded.Waves
    is VideoTools.MotionPhotoCreator -> Icons.TwoTone.MotionPhotosAuto
    is VideoTools.Stabilizer -> Icons.TwoTone.CenterFocusStrong
    is VideoTools.Fade -> Icons.TwoTone.Gradient
    is VideoTools.Volume -> Icons.Outlined.GraphicEq
    is VideoTools.AudioToVideo -> Icons.Rounded.MusicAdd
    is VideoTools.Overlay -> Icons.TwoTone.ImageOverlay
    is VideoTools.DualCrop -> Icons.Rounded.HorizontalSplit
    is VideoTools.Collage -> Icons.TwoTone.Collage
    is VideoTools.MotionPhoto -> Icons.TwoTone.MotionPhotosOn
    is VideoTools.Freeze -> Icons.TwoTone.PauseCircle
    is VideoTools.ExtractSubtitles -> Icons.TwoTone.TextSearch
    is PdfTools -> Icons.TwoTone.Pdf
    is PickColorFromImage -> Icons.TwoTone.Eyedropper
    is RecognizeText -> Icons.TwoTone.TextSearch
    is ResizeAndConvert -> Icons.TwoTone.MultipleImageEdit
    is WeightResize -> Icons.TwoTone.ImageWeight
    is Watermarking -> Icons.TwoTone.Watermark
    is ArchiveTools -> Icons.TwoTone.FolderZip
    is SvgTools.ImagesToSvg -> Icons.TwoTone.VectorPolyline
    is SvgTools.Editor -> Icons.TwoTone.RebaseEdit
    is SvgTools.Optimizer -> Icons.TwoTone.Bolt
    is SvgTools -> Icons.Outlined.Svg
    is FormatConversion -> Icons.TwoTone.ImageConvert
    is FractalGeneration -> Icons.TwoTone.Hub
    is DocumentScanner -> Icons.TwoTone.DocumentScanner
    is ScanQrCode -> Icons.TwoTone.QrCode
    is ImageStacking -> Icons.TwoTone.ImageOverlay
    is ImageSplitting -> Icons.TwoTone.SplitAlt
    is ColorTools -> Icons.TwoTone.Palette
    is WebpTools -> Icons.TwoTone.WebpBox
    is TiffTools -> Icons.TwoTone.TiffBox
    is NoiseGeneration -> Icons.TwoTone.NoiseAlt
    is TextureGeneration -> Icons.TwoTone.Brick
    is CollageMaker -> Icons.TwoTone.Collage
    is MarkupLayers -> Icons.TwoTone.Stacks
    is MultiFrameFusion -> Icons.TwoTone.JoinInner
    is Base64Tools -> Icons.TwoTone.Base64
    is BatchRename -> Icons.TwoTone.FileRename
    is ChecksumTools -> Icons.Rounded.HashTag
    is EditExif -> Icons.TwoTone.ExifEdit
    is ImageCutter -> Icons.TwoTone.ScissorsSmall
    is AudioCoverExtractor -> Icons.TwoTone.Album
    is WallpapersExport -> Icons.TwoTone.WallpaperAlt
    is AsciiArt -> Icons.Outlined.Ascii
    is AiTools -> Icons.TwoTone.Neurology
    is ColorLibrary -> Icons.TwoTone.FormatPaintVariant
    is ShaderStudio -> Icons.TwoTone.EvShadow
    is PdfTools.Merge -> Icons.TwoTone.ImageCombine
    is PdfTools.Split -> Icons.TwoTone.SplitAlt
    is PdfTools.Rotate -> Icons.TwoTone.Rotate90Cw
    is PdfTools.Rearrange -> Icons.TwoTone.SwapVerticalCircle
    is PdfTools.PageNumbers -> Icons.TwoTone.Counter
    is PdfTools.OCR -> Icons.TwoTone.FindInPage
    is PdfTools.Watermark -> Icons.TwoTone.WatermarkAlt
    is PdfTools.Signature -> Icons.TwoTone.Stylus
    is PdfTools.Markup -> Icons.TwoTone.Draw
    is PdfTools.Protect -> Icons.TwoTone.ShieldLock
    is PdfTools.Unlock -> Icons.TwoTone.KeyVariant
    is PdfTools.Compress -> Icons.TwoTone.Bolt
    is PdfTools.Grayscale -> Icons.TwoTone.FilterBAndW
    is PdfTools.Repair -> Icons.TwoTone.Build
    is PdfTools.Metadata -> Icons.TwoTone.TagText
    is PdfTools.RemovePages -> Icons.TwoTone.DeleteSweep
    is PdfTools.Crop -> Icons.TwoTone.CropSmall
    is PdfTools.Flatten -> Icons.TwoTone.Panorama
    is PdfTools.ExtractImages -> Icons.TwoTone.Unarchive
    is PdfTools.ZipConvert -> Icons.TwoTone.FolderZip
    is PdfTools.ComicToPdf -> Icons.TwoTone.Manga
    is PdfTools.Print -> Icons.TwoTone.Print
    is PdfTools.Preview -> Icons.TwoTone.Preview
    is PdfTools.DarkMode -> Icons.TwoTone.DarkMode
    is PdfTools.ImagesToPdf -> Icons.TwoTone.Scanner
    is PdfTools.PdfContactSheet -> Icons.TwoTone.GridOn
    is PdfTools.ComparePdf -> Icons.TwoTone.Compare
    is PdfTools.ResizePdfPages -> Icons.TwoTone.ImageResize
    is PdfTools.SanitizePdf -> Icons.TwoTone.HouseholdSupplies
    is PdfTools.ExtractPages -> Icons.TwoTone.ArtTrack
    is PdfTools.RemoveAnnotations -> Icons.TwoTone.BubbleDelete
}

internal object UriSerializer : KSerializer<AndroidUri> {
    override val descriptor = PrimitiveSerialDescriptor("Uri", PrimitiveKind.STRING)

    override fun deserialize(
        decoder: Decoder
    ): AndroidUri = decoder.decodeString().toUri()

    override fun serialize(
        encoder: Encoder,
        value: AndroidUri
    ) = encoder.encodeString(value.toString())
}

internal typealias Uri = @Serializable(UriSerializer::class) AndroidUri

internal interface ScreenConstants {
    val typedEntries: List<ScreenGroup>

    val entries: List<Screen>

    val FEATURES_COUNT: Int

    companion object : ScreenConstants by ScreenConstantsImpl
}

private object ScreenConstantsImpl : ScreenConstants {
    override val typedEntries by lazy {
        listOf(
            ScreenGroup(
                entries = listOf(
                    SingleEdit(),
                    ResizeAndConvert(),
                    FormatConversion(),
                    Crop(),
                    ImageCutter(),
                    WeightResize(),
                    LimitResize(),
                    EditExif(),
                    DeleteExif(),
                    BatchRename(),
                ),
                title = R.string.edit,
                selectedIcon = Icons.Rounded.MiniEditLarge,
                baseIcon = Icons.Outlined.MiniEditLarge
            ),
            ScreenGroup(
                entries = listOf(
                    Filter(),
                    Draw(),
                    EraseBackground(),
                    MarkupLayers(),
                    AiTools(),
                    Curves(),
                    CollageMaker(),
                    Photomosaic(),
                    ImageStitching(),
                    ImageStacking(),
                    ImageSplitting(),
                    Watermarking(),
                    GradientMaker(),
                    MultiFrameFusion(),
                    ShaderStudio,
                    CodePreview,
                    ScreenshotFraming(),
                    NoiseGeneration,
                    TextureGeneration(),
                    FractalGeneration,
                ),
                title = R.string.create,
                selectedIcon = Icons.Rounded.WandShine,
                baseIcon = Icons.Outlined.WandShine
            ),
            ScreenGroup(
                entries = listOfNotNull(
                    PickColorFromImage(),
                    RecognizeText(),
                    Compare(),
                    CompressionLab(),
                    DuplicateFinder(),
                    Gallery.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.O },
                    ImagePreview(),
                    WallpapersExport,
                    Base64Tools(),
                    PaletteTools(),
                    LoadNetImage(),
                ),
                title = R.string.image,
                selectedIcon = Icons.Rounded.FileImage,
                baseIcon = Icons.Outlined.FileImage
            ),
            ScreenGroup(
                entries = listOf(
                    PdfTools,
                    VideoTools,
                    DocumentScanner,
                    ScanQrCode(),
                    ColorTools,
                    ColorLibrary,
                    EmojiKitchen,
                    GifTools(),
                    Cipher(),
                    ChecksumTools(),
                    SvgTools,
                    ArchiveTools(),
                    AsciiArt(),
                    JxlTools(),
                    ApngTools(),
                    WebpTools(),
                    TiffTools(),
                    AudioCoverExtractor(),
                    ArcadeGames()
                ),
                title = R.string.tools,
                selectedIcon = Icons.Rounded.ServiceToolbox,
                baseIcon = Icons.Outlined.ServiceToolbox
            )
        )
    }

    override val entries by lazy {
        typedEntries
            .asSequence()
            .flatMap { it.entries }
            .plus(PdfTools.options)
            .plus(VideoTools.options)
            .plus(SvgTools.options)
            .distinctBy { it.id }
            .sortedBy { it.id }
            .toList()
    }

    override val FEATURES_COUNT = 116 + PdfTools.options.size + VideoTools.options.size
}