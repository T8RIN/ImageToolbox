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

package com.t8rin.imagetoolbox.feature.root.presentation.components.navigation

import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.collage_maker.presentation.screenLogic.CollageMakerComponent
import com.t8rin.imagetoolbox.color_library.presentation.screenLogic.ColorLibraryComponent
import com.t8rin.imagetoolbox.color_tools.presentation.screenLogic.ColorToolsComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.ai_tools.presentation.screenLogic.AiToolsComponent
import com.t8rin.imagetoolbox.feature.apng_tools.presentation.screenLogic.ApngToolsComponent
import com.t8rin.imagetoolbox.feature.arcade_games.presentation.screenLogic.ArcadeGamesComponent
import com.t8rin.imagetoolbox.feature.archive_tools.presentation.screenLogic.ArchiveToolsComponent
import com.t8rin.imagetoolbox.feature.ascii_art.presentation.screenLogic.AsciiArtComponent
import com.t8rin.imagetoolbox.feature.assistant.presentation.screenLogic.AssistantComponent
import com.t8rin.imagetoolbox.feature.audio_cover_extractor.ui.screenLogic.AudioCoverExtractorComponent
import com.t8rin.imagetoolbox.feature.base64_tools.presentation.screenLogic.Base64ToolsComponent
import com.t8rin.imagetoolbox.feature.batchrename.presentation.screenLogic.BatchRenameComponent
import com.t8rin.imagetoolbox.feature.checksum_tools.presentation.screenLogic.ChecksumToolsComponent
import com.t8rin.imagetoolbox.feature.cipher.presentation.screenLogic.CipherComponent
import com.t8rin.imagetoolbox.feature.code_preview.presentation.screenLogic.CodePreviewComponent
import com.t8rin.imagetoolbox.feature.compare.presentation.screenLogic.CompareComponent
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.screenLogic.CompressionLabComponent
import com.t8rin.imagetoolbox.feature.crop.presentation.screenLogic.CropComponent
import com.t8rin.imagetoolbox.feature.curves.presentation.screenLogic.CurvesComponent
import com.t8rin.imagetoolbox.feature.delete_exif.presentation.screenLogic.DeleteExifComponent
import com.t8rin.imagetoolbox.feature.document_scanner.presentation.screenLogic.DocumentScannerComponent
import com.t8rin.imagetoolbox.feature.draw.presentation.screenLogic.DrawComponent
import com.t8rin.imagetoolbox.feature.duplicate_finder.presentation.screenLogic.DuplicateFinderComponent
import com.t8rin.imagetoolbox.feature.easter_egg.presentation.screenLogic.EasterEggComponent
import com.t8rin.imagetoolbox.feature.edit_exif.presentation.screenLogic.EditExifComponent
import com.t8rin.imagetoolbox.feature.emoji_kitchen.presentation.screenLogic.EmojiKitchenComponent
import com.t8rin.imagetoolbox.feature.erase_background.presentation.screenLogic.EraseBackgroundComponent
import com.t8rin.imagetoolbox.feature.filters.presentation.screenLogic.FiltersComponent
import com.t8rin.imagetoolbox.feature.format_conversion.presentation.screenLogic.FormatConversionComponent
import com.t8rin.imagetoolbox.feature.fractal_generation.presentation.screenLogic.FractalGenerationComponent
import com.t8rin.imagetoolbox.feature.gif_tools.presentation.screenLogic.GifToolsComponent
import com.t8rin.imagetoolbox.feature.gradient_maker.presentation.screenLogic.GradientMakerComponent
import com.t8rin.imagetoolbox.feature.help.presentation.screenLogic.HelpComponent
import com.t8rin.imagetoolbox.feature.image_preview.presentation.screenLogic.ImagePreviewComponent
import com.t8rin.imagetoolbox.feature.image_stacking.presentation.screenLogic.ImageStackingComponent
import com.t8rin.imagetoolbox.feature.image_stitch.presentation.screenLogic.ImageStitchingComponent
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.screenLogic.JxlToolsComponent
import com.t8rin.imagetoolbox.feature.libraries_info.presentation.screenLogic.LibrariesInfoComponent
import com.t8rin.imagetoolbox.feature.limits_resize.presentation.screenLogic.LimitsResizeComponent
import com.t8rin.imagetoolbox.feature.load_net_image.presentation.screenLogic.LoadNetImageComponent
import com.t8rin.imagetoolbox.feature.main.presentation.screenLogic.MainComponent
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent
import com.t8rin.imagetoolbox.feature.media_picker.presentation.screenLogic.MediaPickerComponent
import com.t8rin.imagetoolbox.feature.mesh_gradients.presentation.screenLogic.MeshGradientsComponent
import com.t8rin.imagetoolbox.feature.multi_frame_fusion.presentation.screenLogic.MultiFrameFusionComponent
import com.t8rin.imagetoolbox.feature.palette_pdf.presentation.screenLogic.PalettePdfToolComponent
import com.t8rin.imagetoolbox.feature.palette_tools.presentation.screenLogic.PaletteToolsComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.comic_to_pdf.screenLogic.ComicToPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compare.screenLogic.ComparePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compress.screenLogic.CompressPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.contact_sheet.screenLogic.PdfContactSheetToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.crop.screenLogic.CropPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.dark_mode.screenLogic.PdfDarkModeToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_images.screenLogic.ExtractImagesPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_pages.screenLogic.ExtractPagesPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.flatten.screenLogic.FlattenPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.grayscale.screenLogic.GrayscalePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.images_to_pdf.screenLogic.ImagesToPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.screenLogic.MarkupPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.merge.screenLogic.MergePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.metadata.screenLogic.MetadataPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.ocr.screenLogic.OCRPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.page_numbers.screenLogic.PageNumbersPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.preview.screenLogic.PreviewPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.print.screenLogic.PrintPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.protect.screenLogic.ProtectPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.rearrange.screenLogic.RearrangePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.remove_annotations.screenLogic.RemoveAnnotationsPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.remove_pages.screenLogic.RemovePagesPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.repair.screenLogic.RepairPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.resize_pages.screenLogic.ResizePdfPagesToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.root.screenLogic.RootPdfToolsComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.rotate.screenLogic.RotatePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.sanitize.screenLogic.SanitizePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.signature.screenLogic.SignaturePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.split.screenLogic.SplitPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.unlock.screenLogic.UnlockPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.watermark.screenLogic.WatermarkPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.zip_convert.screenLogic.ZipConvertPdfToolComponent
import com.t8rin.imagetoolbox.feature.photomosaic.presentation.screenLogic.PhotomosaicComponent
import com.t8rin.imagetoolbox.feature.pick_color.presentation.screenLogic.PickColorFromImageComponent
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.screenLogic.RecognizeTextComponent
import com.t8rin.imagetoolbox.feature.resize_convert.presentation.screenLogic.ResizeAndConvertComponent
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.AdjustVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.AiTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ApngTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.AppLogs
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ArchiveTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.AsciiArt
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.AudioCoverExtractor
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.AudioToVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Base64Tools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.BatchRename
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ChecksumTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Cipher
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CodePreview
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CollageMaker
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CollageVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ColorLibrary
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ColorTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ComicToPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Compare
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ComparePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CompressPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CompressVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CompressionLab
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ContactSheetVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ConvertVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Crop
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CropPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.CropVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Curves
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.DeleteExif
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.DocumentScanner
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Draw
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.DualCropVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.DuplicateFinder
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.EasterEgg
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.EditExif
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.EraseBackground
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ExtractAudioVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ExtractImagesPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ExtractPagesPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ExtractSubtitlesVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FadeVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Filter
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FiltersVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FlattenPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FormatConversion
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FractalGeneration
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FramingVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FreezeVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.FromAnimationVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Gallery
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.GifTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.GradientMaker
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.GrayscalePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Help
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ImageCutter
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ImagePreview
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ImageSplitting
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ImageStacking
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ImageStitching
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ImagesToPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ImagesVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.JxlTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.LibrariesInfo
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.LibraryDetails
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.LimitResize
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.LoadNetImage
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Main
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MarkupLayers
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MarkupPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MergePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MergeVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MeshGradients
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MetadataPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MetadataVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MotionPhotoCreatorVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MotionPhotoVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MultiFrameFusion
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.MuteVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.NoiseGeneration
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.OCRPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.OverlayVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PageNumbersPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PalettePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PaletteTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PdfContactSheetTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PdfDarkModeTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Photomosaic
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PickColorFromImage
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PreviewPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PreviewVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.PrintPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ProtectPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RearrangePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RecognizeText
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RemoveAnnotationsPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RemovePagesPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RepairPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RepairVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ReplaceAudioVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ResizeAndConvert
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ResizePdfPagesTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ResizeVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ReverseVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RootPdfTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RootSvgTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RootVideoTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RotatePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.RotateVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SanitizePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ScanQrCode
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ScreenshotFraming
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Settings
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SettingsCategory
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ShaderStudio
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SignaturePdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SilenceVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SingleEdit
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SpeedVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SplitPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SplitVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.StabilizerVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SubtitlesVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SvgEditor
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SvgMaker
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.SvgOptimizer
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.TextureGeneration
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.TiffTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ToAnimationVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.TrimVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.UnlockPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.UsageStatistics
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.VisualizerVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.VolumeVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.WallpapersExport
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.WatermarkPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.WatermarkVideoTool
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.Watermarking
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.WebpTools
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.WeightResize
import com.t8rin.imagetoolbox.feature.root.presentation.components.navigation.NavigationChild.ZipConvertPdfTool
import com.t8rin.imagetoolbox.feature.root.presentation.screenLogic.RootComponent
import com.t8rin.imagetoolbox.feature.scan_qr_code.presentation.screenLogic.ScanQrCodeComponent
import com.t8rin.imagetoolbox.feature.screenshot_framing.presentation.screenLogic.ScreenshotFramingComponent
import com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic.SettingsComponent
import com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic.ThemeLibraryComponent
import com.t8rin.imagetoolbox.feature.shader_studio.presentation.screenLogic.ShaderStudioComponent
import com.t8rin.imagetoolbox.feature.single_edit.presentation.screenLogic.SingleEditComponent
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.editor.screenLogic.SvgEditorComponent
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.images_to_svg.screenLogic.SvgMakerComponent
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.optimizer.screenLogic.SvgOptimizerComponent
import com.t8rin.imagetoolbox.feature.svg_tools.presentation.root.screenLogic.RootSvgToolsComponent
import com.t8rin.imagetoolbox.feature.tiff_tools.presentation.screenLogic.TiffToolsComponent
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.screenLogic.ArcadeStatisticsComponent
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.screenLogic.StorageUsageComponent
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.screenLogic.UsageStatisticsComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.adjust.screenLogic.AdjustVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.audio_to_video.screenLogic.AudioToVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.collage.screenLogic.CollageVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.compress.screenLogic.CompressVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.contact_sheet.screenLogic.ContactSheetVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.convert.screenLogic.ConvertVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.crop.screenLogic.CropVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.dual_crop.screenLogic.DualCropVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.extract_audio.screenLogic.ExtractAudioVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.extract_subtitles.screenLogic.ExtractSubtitlesVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.fade.screenLogic.FadeVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.screenLogic.FiltersVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.framing.screenLogic.FramingVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.freeze.screenLogic.FreezeVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.from_animation.screenLogic.FromAnimationVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.images.screenLogic.ImagesVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.merge.screenLogic.MergeVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.metadata.screenLogic.MetadataVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.motion_photo.screenLogic.MotionPhotoVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.motion_photo_creator.screenLogic.MotionPhotoCreatorVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.mute.screenLogic.MuteVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.overlay.screenLogic.OverlayVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.preview.screenLogic.PreviewVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.repair.screenLogic.RepairVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.replace_audio.screenLogic.ReplaceAudioVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.resize.screenLogic.ResizeVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.reverse.screenLogic.ReverseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.root.screenLogic.RootVideoToolsComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.rotate.screenLogic.RotateVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.silence.screenLogic.SilenceVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.speed.screenLogic.SpeedVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.split.screenLogic.SplitVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.stabilizer.screenLogic.StabilizerVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.subtitles.screenLogic.SubtitlesVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.to_animation.screenLogic.ToAnimationVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.trim.screenLogic.TrimVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.visualizer.screenLogic.VisualizerVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.volume.screenLogic.VolumeVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.watermark.screenLogic.WatermarkVideoToolComponent
import com.t8rin.imagetoolbox.feature.wallpapers_export.presentation.screenLogic.WallpapersExportComponent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.screenLogic.WatermarkingComponent
import com.t8rin.imagetoolbox.feature.webp_tools.presentation.screenLogic.WebpToolsComponent
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.WeightResizeComponent
import com.t8rin.imagetoolbox.image_cutting.presentation.screenLogic.ImageCutterComponent
import com.t8rin.imagetoolbox.image_splitting.presentation.screenLogic.ImageSplitterComponent
import com.t8rin.imagetoolbox.library_details.presentation.screenLogic.LibraryDetailsComponent
import com.t8rin.imagetoolbox.noise_generation.presentation.screenLogic.NoiseGenerationComponent
import com.t8rin.imagetoolbox.presentation.app_logs.screenLogic.AppLogsComponent
import com.t8rin.imagetoolbox.texture_generation.presentation.screenLogic.TextureGenerationComponent
import javax.inject.Inject

internal class ChildProvider @Inject constructor(
    private val apngToolsComponentFactory: ApngToolsComponent.Factory,
    private val cipherComponentFactory: CipherComponent.Factory,
    private val collageMakerComponentFactory: CollageMakerComponent.Factory,
    private val compareComponentFactory: CompareComponent.Factory,
    private val compressionLabComponentFactory: CompressionLabComponent.Factory,
    private val codePreviewComponentFactory: CodePreviewComponent.Factory,
    private val screenshotFramingComponentFactory: ScreenshotFramingComponent.Factory,
    private val emojiKitchenComponentFactory: EmojiKitchenComponent.Factory,
    private val cropComponentFactory: CropComponent.Factory,
    private val curvesComponentFactory: CurvesComponent.Factory,
    private val deleteExifComponentFactory: DeleteExifComponent.Factory,
    private val documentScannerComponentFactory: DocumentScannerComponent.Factory,
    private val drawComponentFactory: DrawComponent.Factory,
    private val duplicateFinderComponentFactory: DuplicateFinderComponent.Factory,
    private val eraseBackgroundComponentFactory: EraseBackgroundComponent.Factory,
    private val filtersComponentFactory: FiltersComponent.Factory,
    private val formatConversionComponentFactory: FormatConversionComponent.Factory,
    private val paletteToolsComponentFactory: PaletteToolsComponent.Factory,
    private val palettePdfToolComponentFactory: PalettePdfToolComponent.Factory,
    private val gifToolsComponentFactory: GifToolsComponent.Factory,
    private val gradientMakerComponentFactory: GradientMakerComponent.Factory,
    private val imagePreviewComponentFactory: ImagePreviewComponent.Factory,
    private val imageSplittingComponentFactory: ImageSplitterComponent.Factory,
    private val imageStackingComponentFactory: ImageStackingComponent.Factory,
    private val photomosaicComponentFactory: PhotomosaicComponent.Factory,
    private val multiFrameFusionComponentFactory: MultiFrameFusionComponent.Factory,
    private val imageStitchingComponentFactory: ImageStitchingComponent.Factory,
    private val jxlToolsComponentFactory: JxlToolsComponent.Factory,
    private val limitResizeComponentFactory: LimitsResizeComponent.Factory,
    private val loadNetImageComponentFactory: LoadNetImageComponent.Factory,
    private val fractalGenerationComponentFactory: FractalGenerationComponent.Factory,
    private val noiseGenerationComponentFactory: NoiseGenerationComponent.Factory,
    private val textureGenerationComponentFactory: TextureGenerationComponent.Factory,
    private val rootVideoToolsComponentFactory: RootVideoToolsComponent.Factory,
    private val previewVideoToolComponentFactory: PreviewVideoToolComponent.Factory,
    private val trimVideoToolComponentFactory: TrimVideoToolComponent.Factory,
    private val cropVideoToolComponentFactory: CropVideoToolComponent.Factory,
    private val speedVideoToolComponentFactory: SpeedVideoToolComponent.Factory,
    private val mergeVideoToolComponentFactory: MergeVideoToolComponent.Factory,
    private val splitVideoToolComponentFactory: SplitVideoToolComponent.Factory,
    private val compressVideoToolComponentFactory: CompressVideoToolComponent.Factory,
    private val resizeVideoToolComponentFactory: ResizeVideoToolComponent.Factory,
    private val rotateVideoToolComponentFactory: RotateVideoToolComponent.Factory,
    private val reverseVideoToolComponentFactory: ReverseVideoToolComponent.Factory,
    private val muteVideoToolComponentFactory: MuteVideoToolComponent.Factory,
    private val extractAudioVideoToolComponentFactory: ExtractAudioVideoToolComponent.Factory,
    private val replaceAudioVideoToolComponentFactory: ReplaceAudioVideoToolComponent.Factory,
    private val watermarkVideoToolComponentFactory: WatermarkVideoToolComponent.Factory,
    private val repairVideoToolComponentFactory: RepairVideoToolComponent.Factory,
    private val metadataVideoToolComponentFactory: MetadataVideoToolComponent.Factory,
    private val imagesVideoToolComponentFactory: ImagesVideoToolComponent.Factory,
    private val contactSheetVideoToolComponentFactory: ContactSheetVideoToolComponent.Factory,
    private val subtitlesVideoToolComponentFactory: SubtitlesVideoToolComponent.Factory,
    private val convertVideoToolComponentFactory: ConvertVideoToolComponent.Factory,
    private val toAnimationVideoToolComponentFactory: ToAnimationVideoToolComponent.Factory,
    private val fromAnimationVideoToolComponentFactory: FromAnimationVideoToolComponent.Factory,
    private val adjustVideoToolComponentFactory: AdjustVideoToolComponent.Factory,
    private val filtersVideoToolComponentFactory: FiltersVideoToolComponent.Factory,
    private val framingVideoToolComponentFactory: FramingVideoToolComponent.Factory,
    private val silenceVideoToolComponentFactory: SilenceVideoToolComponent.Factory,
    private val visualizerVideoToolComponentFactory: VisualizerVideoToolComponent.Factory,
    private val motionPhotoCreatorVideoToolComponentFactory: MotionPhotoCreatorVideoToolComponent.Factory,
    private val stabilizerVideoToolComponentFactory: StabilizerVideoToolComponent.Factory,
    private val fadeVideoToolComponentFactory: FadeVideoToolComponent.Factory,
    private val volumeVideoToolComponentFactory: VolumeVideoToolComponent.Factory,
    private val audioToVideoToolComponentFactory: AudioToVideoToolComponent.Factory,
    private val overlayVideoToolComponentFactory: OverlayVideoToolComponent.Factory,
    private val dualCropVideoToolComponentFactory: DualCropVideoToolComponent.Factory,
    private val collageVideoToolComponentFactory: CollageVideoToolComponent.Factory,
    private val motionPhotoVideoToolComponentFactory: MotionPhotoVideoToolComponent.Factory,
    private val freezeVideoToolComponentFactory: FreezeVideoToolComponent.Factory,
    private val extractSubtitlesVideoToolComponentFactory: ExtractSubtitlesVideoToolComponent.Factory,
    private val rootPdfToolsComponentFactory: RootPdfToolsComponent.Factory,
    private val pickColorFromImageComponentFactory: PickColorFromImageComponent.Factory,
    private val recognizeTextComponentFactory: RecognizeTextComponent.Factory,
    private val resizeAndConvertComponentFactory: ResizeAndConvertComponent.Factory,
    private val scanQrCodeComponentFactory: ScanQrCodeComponent.Factory,
    private val settingsComponentFactory: SettingsComponent.Factory,
    private val themeLibraryComponentFactory: ThemeLibraryComponent.Factory,
    private val shaderStudioComponentFactory: ShaderStudioComponent.Factory,
    private val singleEditComponentFactory: SingleEditComponent.Factory,
    private val rootSvgToolsComponentFactory: RootSvgToolsComponent.Factory,
    private val svgOptimizerComponentFactory: SvgOptimizerComponent.Factory,
    private val svgEditorComponentFactory: SvgEditorComponent.Factory,
    private val svgMakerComponentFactory: SvgMakerComponent.Factory,
    private val watermarkingComponentFactory: WatermarkingComponent.Factory,
    private val webpToolsComponentFactory: WebpToolsComponent.Factory,
    private val tiffToolsComponentFactory: TiffToolsComponent.Factory,
    private val weightResizeComponentFactory: WeightResizeComponent.Factory,
    private val archiveToolsComponentFactory: ArchiveToolsComponent.Factory,
    private val arcadeGamesComponentFactory: ArcadeGamesComponent.Factory,
    private val arcadeStatisticsComponentFactory: ArcadeStatisticsComponent.Factory,
    private val easterEggComponentFactory: EasterEggComponent.Factory,
    private val colorToolsComponentFactory: ColorToolsComponent.Factory,
    private val librariesInfoComponentFactory: LibrariesInfoComponent.Factory,
    private val appLogsComponentFactory: AppLogsComponent.Factory,
    private val storageUsageComponentFactory: StorageUsageComponent.Factory,
    private val usageStatisticsComponentFactory: UsageStatisticsComponent.Factory,
    private val mainComponentFactory: MainComponent.Factory,
    private val mediaPickerComponentFactory: MediaPickerComponent.Factory,
    private val markupLayersComponentFactory: MarkupLayersComponent.Factory,
    private val base64ToolsComponentFactory: Base64ToolsComponent.Factory,
    private val checksumToolsComponentFactory: ChecksumToolsComponent.Factory,
    private val meshGradientsComponentFactory: MeshGradientsComponent.Factory,
    private val editExifComponentFactory: EditExifComponent.Factory,
    private val imageCutterComponentFactory: ImageCutterComponent.Factory,
    private val audioCoverExtractorComponentFactory: AudioCoverExtractorComponent.Factory,
    private val libraryDetailsComponentFactory: LibraryDetailsComponent.Factory,
    private val wallpapersExportComponentFactory: WallpapersExportComponent.Factory,
    private val asciiArtComponentFactory: AsciiArtComponent.Factory,
    private val aiToolsComponentFactory: AiToolsComponent.Factory,
    private val colorLibraryComponentFactory: ColorLibraryComponent.Factory,
    private val mergePdfToolComponentFactory: MergePdfToolComponent.Factory,
    private val comparePdfToolComponentFactory: ComparePdfToolComponent.Factory,
    private val resizePdfPagesToolComponentFactory: ResizePdfPagesToolComponent.Factory,
    private val sanitizePdfToolComponentFactory: SanitizePdfToolComponent.Factory,
    private val splitPdfToolComponentFactory: SplitPdfToolComponent.Factory,
    private val rotatePdfToolComponentFactory: RotatePdfToolComponent.Factory,
    private val rearrangePdfToolComponentFactory: RearrangePdfToolComponent.Factory,
    private val pageNumbersPdfToolComponentFactory: PageNumbersPdfToolComponent.Factory,
    private val ocrPdfToolComponentFactory: OCRPdfToolComponent.Factory,
    private val watermarkPdfToolComponentFactory: WatermarkPdfToolComponent.Factory,
    private val signaturePdfToolComponentFactory: SignaturePdfToolComponent.Factory,
    private val markupPdfToolComponentFactory: MarkupPdfToolComponent.Factory,
    private val protectPdfToolComponentFactory: ProtectPdfToolComponent.Factory,
    private val unlockPdfToolComponentFactory: UnlockPdfToolComponent.Factory,
    private val compressPdfToolComponentFactory: CompressPdfToolComponent.Factory,
    private val grayscalePdfToolComponentFactory: GrayscalePdfToolComponent.Factory,
    private val pdfDarkModeToolComponentFactory: PdfDarkModeToolComponent.Factory,
    private val repairPdfToolComponentFactory: RepairPdfToolComponent.Factory,
    private val metadataPdfToolComponentFactory: MetadataPdfToolComponent.Factory,
    private val removePagesPdfToolComponentFactory: RemovePagesPdfToolComponent.Factory,
    private val cropPdfToolComponentFactory: CropPdfToolComponent.Factory,
    private val flattenPdfToolComponentFactory: FlattenPdfToolComponent.Factory,
    private val extractImagesPdfToolComponentFactory: ExtractImagesPdfToolComponent.Factory,
    private val zipConvertPdfToolComponentFactory: ZipConvertPdfToolComponent.Factory,
    private val comicToPdfToolComponentFactory: ComicToPdfToolComponent.Factory,
    private val printPdfToolComponentFactory: PrintPdfToolComponent.Factory,
    private val previewPdfToolComponentFactory: PreviewPdfToolComponent.Factory,
    private val imagesToPdfToolComponentFactory: ImagesToPdfToolComponent.Factory,
    private val pdfContactSheetToolComponentFactory: PdfContactSheetToolComponent.Factory,
    private val extractPagesPdfToolComponentFactory: ExtractPagesPdfToolComponent.Factory,
    private val removeAnnotationsPdfToolComponentFactory: RemoveAnnotationsPdfToolComponent.Factory,
    private val helpComponentFactory: HelpComponent.Factory,
    private val assistantComponentFactory: AssistantComponent.Factory,
    private val batchRenameComponentFactory: BatchRenameComponent.Factory,
) {
    fun RootComponent.createChild(
        config: Screen,
        componentContext: ComponentContext
    ): NavigationChild = when (config) {
        is Screen.ArcadeGames -> NavigationChild.ArcadeGames(
            arcadeGamesComponentFactory(
                componentContext = componentContext,
                config = config,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.ArcadeStatistics -> NavigationChild.ArcadeStatistics(
            arcadeStatisticsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.ColorTools -> ColorTools(
            colorToolsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack
            )
        )

        Screen.EasterEgg -> EasterEgg(
            easterEggComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack
            )
        )

        Screen.Main -> Main(
            mainComponentFactory(
                componentContext = componentContext,
                onTryGetUpdate = ::tryGetUpdate,
                onGetClipList = ::updateUris,
                onNavigate = ::navigateToNew,
                isUpdateAvailable = isUpdateAvailable
            )
        )

        is Screen.ApngTools -> ApngTools(
            apngToolsComponentFactory(
                componentContext = componentContext,
                initialType = config.type,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Cipher -> Cipher(
            cipherComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack
            )
        )

        is Screen.CollageMaker -> CollageMaker(
            collageMakerComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                initialProjectUri = config.projectUri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Compare -> Compare(
            compareComponentFactory(
                componentContext = componentContext,
                initialComparableUris = config.uris
                    ?.takeIf { it.size == 2 }
                    ?.let { it[0] to it[1] },
                onGoBack = ::navigateBack
            )
        )

        is Screen.Crop -> Crop(
            cropComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.DeleteExif -> DeleteExif(
            deleteExifComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.DuplicateFinder -> DuplicateFinder(
            duplicateFinderComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.DocumentScanner -> DocumentScanner(
            documentScannerComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Draw -> Draw(
            drawComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.EraseBackground -> EraseBackground(
            eraseBackgroundComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Filter -> Filter(
            filtersComponentFactory(
                componentContext = componentContext,
                initialType = config.type,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.FormatConversion -> FormatConversion(
            formatConversionComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Curves -> Curves(
            curvesComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.PaletteTools -> PaletteTools(
            paletteToolsComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.PalettePdfTool -> PalettePdfTool(
            palettePdfToolComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                initialIsPaletteFile = config.isPaletteFile,
                initialPaletteFormat = config.paletteFormat,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.GifTools -> GifTools(
            gifToolsComponentFactory(
                componentContext = componentContext,
                initialType = config.type,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.GradientMaker -> GradientMaker(
            gradientMakerComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ImagePreview -> ImagePreview(
            imagePreviewComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ImageSplitting -> ImageSplitting(
            imageSplittingComponentFactory(
                componentContext = componentContext,
                initialUris = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ImageStacking -> ImageStacking(
            imageStackingComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Photomosaic -> Photomosaic(
            photomosaicComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.MultiFrameFusion -> MultiFrameFusion(
            multiFrameFusionComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.CompressionLab -> CompressionLab(
            compressionLabComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.CodePreview -> CodePreview(
            codePreviewComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ScreenshotFraming -> ScreenshotFraming(
            screenshotFramingComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.EmojiKitchen -> NavigationChild.EmojiKitchen(
            emojiKitchenComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.Gallery -> Gallery(
            mediaPickerComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onPicked = ::updateUris,
                isGalleryMode = true
            )
        )

        is Screen.ImageStitching -> ImageStitching(
            imageStitchingComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.JxlTools -> JxlTools(
            jxlToolsComponentFactory(
                componentContext = componentContext,
                initialType = config.type,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.LimitResize -> LimitResize(
            limitResizeComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.LoadNetImage -> LoadNetImage(
            loadNetImageComponentFactory(
                componentContext = componentContext,
                initialUrl = config.url,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.FractalGeneration -> FractalGeneration(
            fractalGenerationComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo,
            )
        )

        Screen.NoiseGeneration -> NoiseGeneration(
            noiseGenerationComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo,
            )
        )

        is Screen.TextureGeneration -> TextureGeneration(
            textureGenerationComponentFactory(
                preset = config.preset,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo,
            )
        )

        is Screen.VideoTools -> RootVideoTools(
            rootVideoToolsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.VideoTools.Preview -> PreviewVideoTool(
            previewVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.VideoTools.Trim -> TrimVideoTool(
            trimVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Crop -> CropVideoTool(
            cropVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Speed -> SpeedVideoTool(
            speedVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Merge -> MergeVideoTool(
            mergeVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Split -> SplitVideoTool(
            splitVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Compress -> CompressVideoTool(
            compressVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Resize -> ResizeVideoTool(
            resizeVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Rotate -> RotateVideoTool(
            rotateVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Reverse -> ReverseVideoTool(
            reverseVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Mute -> MuteVideoTool(
            muteVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.ExtractAudio -> ExtractAudioVideoTool(
            extractAudioVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.ReplaceAudio -> ReplaceAudioVideoTool(
            replaceAudioVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Watermark -> WatermarkVideoTool(
            watermarkVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Repair -> RepairVideoTool(
            repairVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Metadata -> MetadataVideoTool(
            metadataVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Images -> ImagesVideoTool(
            imagesVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.ContactSheet -> ContactSheetVideoTool(
            contactSheetVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Subtitles -> SubtitlesVideoTool(
            subtitlesVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Convert -> ConvertVideoTool(
            convertVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.ToAnimation -> ToAnimationVideoTool(
            toAnimationVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.FromAnimation -> FromAnimationVideoTool(
            fromAnimationVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Adjust -> AdjustVideoTool(
            adjustVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Filters -> FiltersVideoTool(
            filtersVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Framing -> FramingVideoTool(
            framingVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Silence -> SilenceVideoTool(
            silenceVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Visualizer -> VisualizerVideoTool(
            visualizerVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.MotionPhotoCreator -> MotionPhotoCreatorVideoTool(
            motionPhotoCreatorVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Stabilizer -> StabilizerVideoTool(
            stabilizerVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Fade -> FadeVideoTool(
            fadeVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Volume -> VolumeVideoTool(
            volumeVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.AudioToVideo -> AudioToVideoTool(
            audioToVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Overlay -> OverlayVideoTool(
            overlayVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.DualCrop -> DualCropVideoTool(
            dualCropVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Collage -> CollageVideoTool(
            collageVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.MotionPhoto -> MotionPhotoVideoTool(
            motionPhotoVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.Freeze -> FreezeVideoTool(
            freezeVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.VideoTools.ExtractSubtitles -> ExtractSubtitlesVideoTool(
            extractSubtitlesVideoToolComponentFactory(
                screen = config,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools -> RootPdfTools(
            rootPdfToolsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.PickColorFromImage -> PickColorFromImage(
            pickColorFromImageComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack
            )
        )

        is Screen.RecognizeText -> RecognizeText(
            recognizeTextComponentFactory(
                componentContext = componentContext,
                initialType = config.type,
                onGoBack = ::navigateBack
            )
        )

        is Screen.ResizeAndConvert -> ResizeAndConvert(
            resizeAndConvertComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ScanQrCode -> ScanQrCode(
            scanQrCodeComponentFactory(
                componentContext = componentContext,
                initialQrCodeContent = config.qrCodeContent,
                uriToAnalyze = config.uriToAnalyze,
                onGoBack = ::navigateBack
            )
        )

        is Screen.ThemeEditor -> NavigationChild.ThemeLibrary(
            themeLibraryComponentFactory(
                componentContext = componentContext,
                importUri = config.importUri,
                onGoBack = ::navigateBack
            )
        )

        is Screen.SettingsCategory -> SettingsCategory(
            component = settingsComponentFactory(
                componentContext = componentContext,
                onTryGetUpdate = ::tryGetUpdate,
                onNavigate = ::navigateToNew,
                isUpdateAvailable = isUpdateAvailable,
                onGoBack = ::navigateBack,
                initialSearchQuery = "",
                targetSetting = null,
                categoryId = config.categoryId
            )
        )

        is Screen.Settings -> Settings(
            settingsComponentFactory(
                componentContext = componentContext,
                onTryGetUpdate = ::tryGetUpdate,
                onNavigate = ::navigateToNew,
                isUpdateAvailable = isUpdateAvailable,
                onGoBack = ::navigateBack,
                initialSearchQuery = config.searchQuery,
                targetSetting = config.targetSetting
            )
        )

        Screen.ShaderStudio -> ShaderStudio(
            shaderStudioComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack
            )
        )

        is Screen.Help -> Help(
            helpComponentFactory(
                componentContext = componentContext,
                initialCategory = config.categoryName,
                initialTipId = config.tipId,
                showButtonHint = config.showButtonHint,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Assistant -> NavigationChild.Assistant(
            assistantComponentFactory(
                componentContext = componentContext,
                route = config,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.SingleEdit -> SingleEdit(
            singleEditComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onNavigate = ::navigateTo,
                onGoBack = ::navigateBack
            )
        )

        is Screen.SvgTools -> RootSvgTools(
            rootSvgToolsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.SvgTools.Editor -> SvgEditor(
            svgEditorComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.SvgTools.Optimizer -> SvgOptimizer(
            svgOptimizerComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.SvgTools.ImagesToSvg -> SvgMaker(
            svgMakerComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack
            )
        )

        is Screen.Watermarking -> Watermarking(
            watermarkingComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.WebpTools -> WebpTools(
            webpToolsComponentFactory(
                componentContext = componentContext,
                initialType = config.type,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.TiffTools -> TiffTools(
            tiffToolsComponentFactory(
                componentContext = componentContext,
                initialType = config.type,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.WeightResize -> WeightResize(
            weightResizeComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ArchiveTools -> ArchiveTools(
            archiveToolsComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack
            )
        )

        Screen.LibrariesInfo -> LibrariesInfo(
            librariesInfoComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        Screen.AppLogs -> AppLogs(
            appLogsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack
            )
        )

        Screen.StorageUsage -> NavigationChild.StorageUsage(
            storageUsageComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack
            )
        )

        Screen.UsageStatistics -> UsageStatistics(
            usageStatisticsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.MarkupLayers -> MarkupLayers(
            markupLayersComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.Base64Tools -> Base64Tools(
            base64ToolsComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ChecksumTools -> ChecksumTools(
            checksumToolsComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack
            )
        )

        is Screen.MeshGradients -> MeshGradients(
            meshGradientsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.EditExif -> EditExif(
            editExifComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ImageCutter -> ImageCutter(
            imageCutterComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.AudioCoverExtractor -> AudioCoverExtractor(
            audioCoverExtractorComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.LibraryDetails -> LibraryDetails(
            libraryDetailsComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                libraryName = config.name,
                libraryDescription = config.htmlDescription,
                libraryLink = config.link
            )
        )

        is Screen.WallpapersExport -> WallpapersExport(
            wallpapersExportComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.AsciiArt -> AsciiArt(
            asciiArtComponentFactory(
                componentContext = componentContext,
                initialUri = config.uri,
                onGoBack = ::navigateBack
            )
        )

        is Screen.AiTools -> AiTools(
            aiToolsComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack,
                onNavigate = ::navigateTo
            )
        )

        is Screen.ColorLibrary -> ColorLibrary(
            colorLibraryComponentFactory(
                componentContext = componentContext,
                onGoBack = ::navigateBack
            )
        )

        is Screen.PdfTools.Merge -> MergePdfTool(
            mergePdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Split -> SplitPdfTool(
            splitPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Rotate -> RotatePdfTool(
            rotatePdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Rearrange -> RearrangePdfTool(
            rearrangePdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.PageNumbers -> PageNumbersPdfTool(
            pageNumbersPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.OCR -> OCRPdfTool(
            ocrPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Watermark -> WatermarkPdfTool(
            watermarkPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Signature -> SignaturePdfTool(
            signaturePdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Markup -> MarkupPdfTool(
            markupPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Protect -> ProtectPdfTool(
            protectPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Unlock -> UnlockPdfTool(
            unlockPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Compress -> CompressPdfTool(
            compressPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Grayscale -> GrayscalePdfTool(
            grayscalePdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.DarkMode -> PdfDarkModeTool(
            pdfDarkModeToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Repair -> RepairPdfTool(
            repairPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Metadata -> MetadataPdfTool(
            metadataPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.RemovePages -> RemovePagesPdfTool(
            removePagesPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Crop -> CropPdfTool(
            cropPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Flatten -> FlattenPdfTool(
            flattenPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.ExtractImages -> ExtractImagesPdfTool(
            extractImagesPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.ZipConvert -> ZipConvertPdfTool(
            zipConvertPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.ComicToPdf -> ComicToPdfTool(
            comicToPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Print -> PrintPdfTool(
            printPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.Preview -> PreviewPdfTool(
            previewPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.ImagesToPdf -> ImagesToPdfTool(
            imagesToPdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.PdfContactSheet -> PdfContactSheetTool(
            pdfContactSheetToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.ComparePdf -> ComparePdfTool(
            comparePdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.ResizePdfPages -> ResizePdfPagesTool(
            resizePdfPagesToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.SanitizePdf -> SanitizePdfTool(
            sanitizePdfToolComponentFactory(
                initialUris = config.uris,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.ExtractPages -> ExtractPagesPdfTool(
            extractPagesPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.PdfTools.RemoveAnnotations -> RemoveAnnotationsPdfTool(
            removeAnnotationsPdfToolComponentFactory(
                initialUri = config.uri,
                componentContext = componentContext,
                onGoBack = ::navigateBack,
                onNavigate = ::replaceTo
            )
        )

        is Screen.BatchRename -> BatchRename(
            batchRenameComponentFactory(
                componentContext = componentContext,
                initialUris = config.uris,
                onGoBack = ::navigateBack
            )
        )

    }
}