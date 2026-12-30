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

package com.t8rin.imagetoolbox.core.ui.widget.utils

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getExtension
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.withInput
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.palette.PaletteFormat

private val imageTools by lazy { Screen.entries.filter { it.acceptsImages } }

fun List<Uri>.screensFor(
    extraDataType: ExtraDataType?,
    includeAllModes: Boolean = false
): List<Screen> {
    val uris = this

    fun Uri?.type(
        vararg extensions: String
    ): Boolean {
        if (this == null) return false

        val extension = getExtension() ?: return false

        return extensions.any(extension::contains)
    }

    val filesAvailableScreens by lazy {
        buildList {
            val uri = uris.singleOrNull()
            val extension = uri?.getExtension().orEmpty()

            if (listOf("cbr", "cbz", "cb7", "cbt").any(extension::contains)) {
                add(Screen.PdfTools.ComicToPdf(uri))
            }
            if (extension == "svg" || (uris.size > 1 && uris.all { it.getExtension() == "svg" })) {
                addAll(Screen.SvgTools.options(uris))
            }
            add(Screen.BatchRename(uris))
            if (uris.size <= 1) {
                add(Screen.Cipher(uri))
                add(Screen.ChecksumTools(uri))
            }
            add(Screen.ArchiveTools(uris))
        }
    }
    val audioAvailableScreens by lazy {
        listOfNotNull(
            Screen.AudioCoverExtractor(uris),
            uris.singleOrNull()?.let { Screen.VideoTools.Visualizer(it) }
        ) + filesAvailableScreens
    }
    val gifAvailableScreens by lazy {
        listOf(
            Screen.GifTools(
                Screen.GifTools.Type.GifToImage(
                    uris.firstOrNull()
                )
            ),
            Screen.GifTools(
                Screen.GifTools.Type.GifToApng(uris)
            ),
            Screen.GifTools(
                Screen.GifTools.Type.GifToJxl(uris)
            ),
            Screen.GifTools(
                Screen.GifTools.Type.GifToWebp(uris)
            )
        ) + filesAvailableScreens + if (includeAllModes) {
            listOf(Screen.GifTools(Screen.GifTools.Type.MergeGif(uris)))
        } else emptyList()
    }
    val pdfAvailableScreens by lazy {
        if (uris.size > 1) {
            return@lazy Screen.PdfTools.options(uris, includeAllModes) + filesAvailableScreens
        }

        val pdfScreens: List<Screen> = if (uris.isEmpty()) {
            listOf(Screen.PdfTools.Merge())
        } else {
            buildList {
                Screen.PdfTools.options(uris).forEach { screen ->
                    when (screen) {
                        is Screen.PdfTools.ImagesToPdf,
                        is Screen.PdfTools.PdfContactSheet,
                        is Screen.PalettePdfTool,
                        is Screen.PdfTools.ComparePdf,
                        is Screen.PdfTools.ResizePdfPages,
                        is Screen.PdfTools.SanitizePdf,
                        is Screen.PdfTools.ComicToPdf -> Unit

                        is Screen.PdfTools.DarkMode -> add(1, screen)
                        else -> add(screen)
                    }
                }
            }
        }

        pdfScreens + filesAvailableScreens + if (includeAllModes) {
            listOf(
                Screen.PdfTools.ComparePdf(uris),
                Screen.PdfTools.ResizePdfPages(uris),
                Screen.PdfTools.SanitizePdf(uris)
            )
        } else emptyList()
    }
    val singleImageScreens by lazy {
        buildList {
            val uri = uris.firstOrNull()
            add(Screen.SingleEdit(uri))
            add(Screen.ResizeAndConvert(uris))
            add(Screen.FormatConversion(uris))
            add(Screen.CompressionLab(uri))
            add(Screen.WeightResize(uris))
            add(Screen.Crop(uri))
            add(Screen.Filter(type = Screen.Filter.Type.Basic(uris)))
            add(Screen.Draw(uri))
            add(Screen.Curves(uris))
            add(Screen.RecognizeText(Screen.RecognizeText.Type.Extraction(uri)))
            add(Screen.EraseBackground(uri))
            add(Screen.Filter(type = Screen.Filter.Type.Masking(uri)))
            add(Screen.AiTools(uris))
            add(Screen.MarkupLayers(uri))
            imageTools.mapNotNullTo(this) { it.withInput(uris) ?: it.withInput(uris.take(1)) }
            add(Screen.Watermarking(uris))
            add(Screen.ImageStitching(uris))
            add(Screen.ImageStacking(uris))
            add(Screen.Photomosaic(uris))
            add(Screen.MultiFrameFusion(uris))
            add(Screen.ImageSplitting(uri))
            add(Screen.ImageCutter(uris))
            add(Screen.ScanQrCode(uriToAnalyze = uri))
            add(Screen.GradientMaker(uris))
            add(Screen.PdfTools.ImagesToPdf(uris))
            add(Screen.VideoTools.Merge(uris))
            add(Screen.VideoTools.AudioToVideo(uri))
            add(Screen.TiffTools(Screen.TiffTools.Type.ImageToTiff(uris)))
            add(Screen.PdfTools.PdfContactSheet(uris))
            add(Screen.GifTools(Screen.GifTools.Type.ImageToGif(uris)))
            add(Screen.Base64Tools(uri))
            add(Screen.ImagePreview(uris))
            add(Screen.DuplicateFinder(uris))
            add(Screen.PickColorFromImage(uri))
            add(Screen.PaletteTools(uri))
            add(Screen.AsciiArt(uri))
            add(Screen.ApngTools(Screen.ApngTools.Type.ImageToApng(uris)))
            add(Screen.JxlTools(Screen.JxlTools.Type.ImageToJxl(uris)))
            add(Screen.SvgTools.ImagesToSvg(uris))
            add(Screen.EditExif(uri))
            add(Screen.DeleteExif(uris))
            add(Screen.LimitResize(uris))
        }.let { list ->
            val uri = uris.firstOrNull()
            val mergedList = if (uris.size == 1 && uri.type("jpg", "jpeg", "heic", "heif")) {
                list + Screen.VideoTools.MotionPhoto(uri) + filesAvailableScreens
            } else list + filesAvailableScreens

            if (uri.type("png")) {
                mergedList + listOf(
                    Screen.ApngTools(
                        Screen.ApngTools.Type.ApngToImage(uris.firstOrNull())
                    ),
                    Screen.ApngTools(
                        Screen.ApngTools.Type.ApngToGif(uris)
                    ),
                    Screen.ApngTools(
                        Screen.ApngTools.Type.ApngToWebp(uris)
                    )
                )
            } else if (uri.type("jpg", "jpeg")) {
                mergedList + Screen.JxlTools(
                    Screen.JxlTools.Type.JpegToJxl(uris)
                )
            } else if (uri.type("jxl")) {
                mergedList + Screen.JxlTools(
                    Screen.JxlTools.Type.JxlToJpeg(uris)
                ) + Screen.JxlTools(
                    Screen.JxlTools.Type.JxlToImage(uris.firstOrNull())
                )
            } else if (uri.type("tif")) {
                mergedList + Screen.TiffTools(
                    Screen.TiffTools.Type.TiffToImage(uri)
                )
            } else if (uri.type("webp")) {
                mergedList + listOf(
                    Screen.WebpTools(
                        Screen.WebpTools.Type.WebpToImage(uris.firstOrNull())
                    ),
                    Screen.WebpTools(
                        Screen.WebpTools.Type.WebpToGif(uris)
                    ),
                    Screen.WebpTools(
                        Screen.WebpTools.Type.WebpToApng(uris)
                    )
                )
            } else mergedList
        }
    }
    val multipleImageScreens by lazy {
        mutableListOf(
            Screen.ResizeAndConvert(uris),
            Screen.WeightResize(uris),
            Screen.FormatConversion(uris),
            Screen.Filter(
                type = Screen.Filter.Type.Basic(uris)
            ),
        ).apply {
            add(Screen.ImageStitching(uris))
            add(Screen.PdfTools.ImagesToPdf(uris))
            add(Screen.VideoTools.Merge(uris))
            add(Screen.PdfTools.PdfContactSheet(uris))
            add(Screen.Curves(uris))
            if (uris.size == 2) add(Screen.Compare(uris))
            if (uris.size in 1..20) {
                add(Screen.CollageMaker(uris))
            }
            add(Screen.AiTools(uris))
            add(Screen.GradientMaker(uris))
            add(
                Screen.RecognizeText(
                    Screen.RecognizeText.Type.WriteToFile(uris)
                )
            )
            add(
                Screen.RecognizeText(
                    Screen.RecognizeText.Type.WriteToMetadata(uris)
                )
            )
            add(
                Screen.RecognizeText(
                    Screen.RecognizeText.Type.WriteToSearchablePdf(uris)
                )
            )
            add(Screen.Watermarking(uris))
            imageTools.mapNotNullTo(this) { it.withInput(uris) }
            add(
                Screen.GifTools(
                    Screen.GifTools.Type.ImageToGif(uris)
                )
            )
            add(Screen.ImageStacking(uris))
            add(Screen.MultiFrameFusion(uris))
            add(Screen.ImageCutter(uris))
            add(Screen.ImagePreview(uris))
            add(Screen.DuplicateFinder(uris))
            add(Screen.LimitResize(uris))
            addAll(filesAvailableScreens)
            add(Screen.SvgTools.ImagesToSvg(uris))

            var haveJpeg = false
            var haveJxl = false

            for (uri in uris) {
                if (uri.type("jpg", "jpeg")) {
                    haveJpeg = true
                } else if (uri.type("jxl")) {
                    haveJxl = true
                }
                if (haveJpeg && haveJxl) break
            }

            if (haveJpeg) {
                add(
                    Screen.JxlTools(
                        Screen.JxlTools.Type.JpegToJxl(uris)
                    )
                )
            } else if (haveJxl) {
                add(
                    Screen.JxlTools(
                        Screen.JxlTools.Type.JxlToJpeg(uris)
                    )
                )
                add(
                    Screen.JxlTools(
                        Screen.JxlTools.Type.JxlToImage(uris.firstOrNull())
                    )
                )
            }
            add(
                Screen.JxlTools(
                    Screen.JxlTools.Type.ImageToJxl(uris)
                )
            )
            add(
                Screen.ApngTools(
                    Screen.ApngTools.Type.ImageToApng(uris)
                )
            )
            add(
                Screen.WebpTools(
                    Screen.WebpTools.Type.ImageToWebp(uris)
                )
            )
            add(
                Screen.TiffTools(
                    Screen.TiffTools.Type.ImageToTiff(uris)
                )
            )
            if (uris.all { it.type("png") }) {
                add(
                    Screen.ApngTools(
                        Screen.ApngTools.Type.ApngToGif(uris)
                    )
                )
                add(
                    Screen.ApngTools(
                        Screen.ApngTools.Type.ApngToWebp(uris)
                    )
                )
            }
            if (uris.all { it.type("webp") }) {
                add(
                    Screen.WebpTools(
                        Screen.WebpTools.Type.WebpToGif(uris)
                    )
                )
                add(
                    Screen.WebpTools(
                        Screen.WebpTools.Type.WebpToApng(uris)
                    )
                )
            }
            add(Screen.DeleteExif(uris))
        }
    }
    val imageScreens by lazy {
        when {
            includeAllModes -> {
                val screens = if (uris.size == 1) singleImageScreens + multipleImageScreens
                else multipleImageScreens + singleImageScreens
                screens + Screen.PalettePdfTool(uris.firstOrNull()) + when {
                    uris.all { it.type("png", "apng") } -> listOf(
                        Screen.ApngTools(Screen.ApngTools.Type.ApngToJxl(uris)),
                        Screen.ApngTools(Screen.ApngTools.Type.MergeApng(uris))
                    )

                    uris.all { it.type("jxl") } -> listOf(
                        Screen.JxlTools(Screen.JxlTools.Type.JxlToGif(uris)),
                        Screen.JxlTools(Screen.JxlTools.Type.JxlToApng(uris)),
                        Screen.JxlTools(Screen.JxlTools.Type.JxlToWebp(uris)),
                        Screen.JxlTools(Screen.JxlTools.Type.MergeJxl(uris))
                    )

                    uris.all { it.type("webp") } -> listOf(
                        Screen.WebpTools(Screen.WebpTools.Type.WebpToJxl(uris)),
                        Screen.WebpTools(Screen.WebpTools.Type.MergeWebp(uris))
                    )

                    else -> emptyList()
                }
            }

            uris.size == 1 -> singleImageScreens
            else -> multipleImageScreens
        }
    }

    val textAvailableScreens by lazy {
        val text = (extraDataType as? ExtraDataType.Text)?.text ?: ""
        listOf(
            Screen.ScanQrCode(text),
            Screen.LoadNetImage(text)
        )
    }

    return when (extraDataType) {
        is ExtraDataType.Backup -> filesAvailableScreens
        is ExtraDataType.Template -> filesAvailableScreens
        is ExtraDataType.Text -> textAvailableScreens
        ExtraDataType.Video -> Screen.VideoTools.options(uris) + filesAvailableScreens
        ExtraDataType.Audio -> audioAvailableScreens
        ExtraDataType.File -> filesAvailableScreens + listOfNotNull(
            Screen.PalettePdfTool(uris.firstOrNull()).takeIf {
                includeAllModes && PaletteFormat.matchingFilename(
                    uris.firstOrNull()?.filename().orEmpty()
                ).any { it != PaletteFormat.IMAGE }
            }
        )

        ExtraDataType.Gif -> gifAvailableScreens + Screen.VideoTools.FromAnimation(uris)
        ExtraDataType.Pdf -> pdfAvailableScreens
        null -> if (uris.isNotEmpty() && uris.all { it.type("gif", "apng", "webp", "jxl") }) {
            imageScreens + Screen.VideoTools.FromAnimation(uris)
        } else imageScreens
    }
}

fun Screen.withSelectedUris(uris: List<Uri>, extraDataType: ExtraDataType?): Screen {
    if (uris.isEmpty()) return this
    fun matches(candidate: Screen): Boolean {
        return !(candidate.id != id || candidate::class != this::class) && when (this) {
            is Screen.Filter -> type == null ||
                    (candidate as? Screen.Filter)?.type?.javaClass == type.javaClass

            is Screen.RecognizeText -> type == null ||
                    (candidate as? Screen.RecognizeText)?.type?.javaClass == type.javaClass

            is Screen.GifTools -> type == null ||
                    (candidate as? Screen.GifTools)?.type?.javaClass == type.javaClass

            is Screen.ApngTools -> type == null ||
                    (candidate as? Screen.ApngTools)?.type?.javaClass == type.javaClass

            is Screen.JxlTools -> type == null ||
                    (candidate as? Screen.JxlTools)?.type?.javaClass == type.javaClass

            is Screen.WebpTools -> type == null ||
                    (candidate as? Screen.WebpTools)?.type?.javaClass == type.javaClass

            is Screen.TiffTools -> type == null ||
                    (candidate as? Screen.TiffTools)?.type?.javaClass == type.javaClass

            else -> true
        }
    }

    val target = uris.screensFor(extraDataType, includeAllModes = true).firstOrNull(::matches)
        ?: uris.take(1).screensFor(extraDataType, includeAllModes = true).firstOrNull(::matches)
        ?: return this
    return if (this is Screen.Filter && type is Screen.Filter.Type.Basic &&
        target is Screen.Filter && target.type is Screen.Filter.Type.Basic
    ) {
        target.copy(type = target.type.copy(filterKey = type.filterKey))
    } else target
}

@Composable
internal fun List<Uri>.screenList(
    extraDataType: ExtraDataType?
): State<Pair<List<Screen>, List<Screen>>> {
    val uris = this
    val baseScreens = remember(uris, extraDataType) { uris.screensFor(extraDataType) }
    val settingsState = LocalSettingsState.current
    val favoriteScreens = settingsState.favoriteScreenList
    val hiddenForShareScreens = settingsState.hiddenForShareScreens
    val screenOrder = settingsState.screenList

    return remember(baseScreens, favoriteScreens, hiddenForShareScreens, screenOrder) {
        derivedStateOf {
            val orderIndex = screenOrder.withIndex().associate { it.value to it.index }
            val favSet = favoriteScreens.toSet()
            val allScreens = baseScreens.sortedWith(
                compareByDescending<Screen> { it.id in favSet }
                    .thenBy { orderIndex[it.id] ?: Int.MAX_VALUE }
            )
            allScreens.partition { it.id !in hiddenForShareScreens }
        }
    }
}