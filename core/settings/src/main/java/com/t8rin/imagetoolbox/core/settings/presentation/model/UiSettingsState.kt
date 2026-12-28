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

package com.t8rin.imagetoolbox.core.settings.presentation.model

import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.t8rin.dynamic.theme.ColorBlindType
import com.t8rin.dynamic.theme.ColorTuple
import com.t8rin.dynamic.theme.PaletteStyle
import com.t8rin.dynamic.theme.extractPrimaryColor
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.SystemBarsVisibility
import com.t8rin.imagetoolbox.core.resources.BuildConfig
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.emoji.Emoji
import com.t8rin.imagetoolbox.core.resources.emoji.Emoji.initEmoji
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.domain.model.CacheAutoClearInterval
import com.t8rin.imagetoolbox.core.settings.domain.model.ColorHarmonizer
import com.t8rin.imagetoolbox.core.settings.domain.model.CopyToClipboardMode
import com.t8rin.imagetoolbox.core.settings.domain.model.DialogPosition
import com.t8rin.imagetoolbox.core.settings.domain.model.FastSettingsSide
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.settings.domain.model.FlingType
import com.t8rin.imagetoolbox.core.settings.domain.model.ImageHeaderState
import com.t8rin.imagetoolbox.core.settings.domain.model.LoadingGame
import com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerTextDefaults
import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.core.settings.domain.model.OneTimeSaveLocation
import com.t8rin.imagetoolbox.core.settings.domain.model.OverscrollType
import com.t8rin.imagetoolbox.core.settings.domain.model.RawDevelopSettings
import com.t8rin.imagetoolbox.core.settings.domain.model.SemanticSearchSettings
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.core.settings.domain.model.SliderType
import com.t8rin.imagetoolbox.core.settings.domain.model.SnowfallMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SwitchType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Stable
data class UiSettingsState(
    val isNightMode: Boolean,
    val isDynamicColors: Boolean,
    val allowChangeColorByImage: Boolean,
    val emojisCount: Int,
    val isAmoledMode: Boolean,
    val isAmoledModeExtended: Boolean,
    val appColorTuple: ColorTuple,
    val borderWidth: Dp,
    val presets: List<Int>,
    val fabAlignment: Alignment,
    val showUpdateDialogOnStartup: Boolean,
    val selectedEmoji: Uri?,
    val picturePickerMode: PicturePickerMode,
    val galleryColumns: Int,
    val showGalleryFileSize: Boolean,
    val showGalleryFileExtension: Boolean,
    val useGalleryStyleSelection: Boolean,
    val rememberGalleryDisplaySettings: Boolean,
    val isSemanticSearchEnabled: Boolean,
    val isGalleryOcrEnabled: Boolean,
    val semanticSearchSettings: SemanticSearchSettings,
    val useGpu: Boolean,
    val isAiAssistantEnabled: Boolean,
    val isAiAssistantSetupComplete: Boolean,
    val aiAssistantModel: AssistantModel,
    val huggingFaceHost: String,
    val clearCacheOnLaunch: Boolean,
    val cacheAutoClearLimitBytes: Long,
    val cacheAutoClearInterval: CacheAutoClearInterval,
    val lastCacheAutoClearTimestampMillis: Long,
    val groupOptionsByTypes: Boolean,
    val showFavoriteToolsInGroupedMode: Boolean,
    val showFavoriteAsLast: Boolean,
    val useFloatingNavigationBar: Boolean,
    val screenList: List<Int>,
    val groupedScreenOrder: List<Int>,
    val colorTupleList: List<ColorTuple>,
    val addSequenceNumber: Boolean,
    val saveFolderUri: Uri?,
    val saveToOriginalFolder: Boolean,
    val deleteOriginalsAfterSave: Boolean,
    val randomizeSeedAfterSave: Boolean,
    val returnToExternalAppAfterSave: Boolean,
    val filenamePrefix: String,
    val addSizeInFilename: Boolean,
    val addOriginalFilename: Boolean,
    val font: UiFontFamily,
    val fontScale: Float?,
    val allowCollectCrashlytics: Boolean,
    val allowCollectAnalytics: Boolean,
    val allowBetas: Boolean,
    val drawContainerShadows: Boolean,
    val drawButtonShadows: Boolean,
    val drawSliderShadows: Boolean,
    val drawSwitchShadows: Boolean,
    val drawFabShadows: Boolean,
    val drawAppBarShadows: Boolean,
    val appOpenCount: Int,
    val aspectRatios: List<DomainAspectRatio>,
    val lockDrawOrientation: Boolean,
    val themeContrastLevel: Double,
    val themeStyle: PaletteStyle,
    private val appBackgroundState: State<AppBackground>,
    val isInvertThemeColors: Boolean,
    val screensSearchEnabled: Boolean,
    val showHelpTipsButton: Boolean,
    val isHelpTipsButtonHintDismissed: Boolean,
    val copyToClipboardMode: CopyToClipboardMode,
    val hapticsStrength: Int,
    val filenameSuffix: String,
    val defaultImageScaleMode: ImageScaleMode,
    val magnifierEnabled: Boolean,
    val magnifierDotEnabled: Boolean,
    val magnifierDotSize: Dp,
    val magnifierDotColor: Color,
    val cropOverlayDraggable: Boolean,
    val drawBitmapBorder: Boolean,
    val exifWidgetInitialState: Boolean,
    val screenListWithMaxBrightnessEnforcement: List<Int>,
    val isConfettiEnabled: Boolean,
    val isSecureMode: Boolean,
    val useRandomEmojis: Boolean,
    val useAnimatedEmojis: Boolean,
    val iconShape: IconShape?,
    val appIcon: AppIcon,
    val useThemedAppIcon: Boolean,
    val favoriteAppIcons: Set<String>,
    val useEmojiAsPrimaryColor: Boolean,
    val dragHandleWidth: Dp,
    val confettiType: Int,
    val allowAutoClipboardPaste: Boolean,
    val confettiColorHarmonizer: ColorHarmonizer,
    val confettiHarmonizationLevel: Float,
    val skipImagePicking: Boolean,
    val generatePreviews: Boolean,
    val imageHeaderState: ImageHeaderState,
    val rememberImageHeaderState: Boolean,
    val enableSheetGestures: Boolean,
    val sheetNestedScrollEnabled: Boolean,
    val showSettingsInLandscape: Boolean,
    val showLoadingGameButton: Boolean,
    val loadingGame: LoadingGame,
    val favoriteArcadeGames: Set<String>,
    val arcadeGameOrder: List<String>,
    val useFullscreenSettings: Boolean,
    val allowCollapsingSettingsGroups: Boolean,
    val useCategorizedSettings: Boolean,
    val useCompactSettings: Boolean,
    val switchType: SwitchType,
    val defaultDrawLineWidth: Float,
    val defaultDrawAlpha: Float?,
    val oneTimeSaveLocations: List<OneTimeSaveLocation>,
    val openEditInsteadOfPreview: Boolean,
    val autoHdrEnabled: Boolean,
    val imageSmoothing: Boolean,
    val useOpaqueImageViewerBackground: Boolean,
    val canEnterPresetsByTextField: Boolean,
    val donateDialogOpenCount: Int?,
    val weblateInfoDialogOpenCount: Int?,
    val colorBlindType: ColorBlindType?,
    val favoriteScreenList: List<Int>,
    val isLinkPreviewEnabled: Boolean,
    val defaultDrawColor: Color,
    val defaultDrawPathMode: Int,
    val addTimestampToFilename: Boolean,
    val useFormattedFilenameTimestamp: Boolean,
    val favoriteColors: List<Color>,
    val favoriteGradients: List<GradientPalette>,
    val recentGradients: List<GradientPalette>,
    val defaultResizeType: ResizeType,
    val systemBarsVisibility: SystemBarsVisibility,
    val isSystemBarsVisibleBySwipe: Boolean,
    val isCompactSelectorsLayout: Boolean,
    val mainScreenTitle: String,
    val sliderType: SliderType,
    val isCenterAlignDialogButtons: Boolean,
    val dialogPosition: DialogPosition,
    val fastSettingsSide: FastSettingsSide,
    val settingGroupsInitialVisibility: Map<Int, Boolean>,
    val customFonts: List<UiFontFamily.Custom>,
    val fontPackEnabled: Boolean,
    val fontOrder: List<String>,
    val favoriteFonts: Set<String>,
    val enableToolExitConfirmation: Boolean,
    val recentColors: List<Color>,
    val backgroundForNoAlphaImageFormats: Color,
    val addPresetInfoToFilename: Boolean,
    val addImageScaleModeInfoToFilename: Boolean,
    val allowSkipIfLarger: Boolean,
    val customAsciiGradients: Set<String>,
    val isScreenSelectionLauncherMode: Boolean,
    val spotHealMode: Int,
    val lamaThreads: Int,
    val lamaLimitResolution: Boolean,
    val applySpotHealManually: Boolean,
    val snowfallMode: SnowfallMode,
    val defaultImageFormat: ImageFormat?,
    val defaultQuality: Quality,
    val shapesType: ShapeType,
    val shapeByInteractionThrottle: Long,
    val filenamePattern: String?,
    val filenameBehavior: FilenameBehavior,
    val flingType: FlingType,
    val overscrollType: OverscrollType,
    val hiddenForShareScreens: List<Int>,
    val keepDateTime: Boolean,
    val isAlwaysClearExif: Boolean,
    val addImageToolboxMetadata: Boolean,
    val enableBackgroundColorForAlphaFormats: Boolean,
    val showToolsHistory: Boolean,
    val motionDurationScale: Float,
    val markupLayerTextDefaults: MarkupLayerTextDefaults,
    val rawDevelopSettings: RawDevelopSettings,
) {
    val appBackground: AppBackground by appBackgroundState

    val settingsGroups: List<SettingsGroup>
        get() = SettingsGroup.entries(
            compact = useCompactSettings,
            showShadows = borderWidth <= 0.dp
        )

    val usesAutomaticColors: Boolean
        get() = isDynamicColors || appBackground.hasBackgroundColors

    val activeMagnifierDotColor: Color
        get() = if (magnifierDotEnabled) magnifierDotColor else Color.Unspecified
}

fun UiSettingsState.isFirstLaunch(
    approximate: Boolean = true,
) = if (approximate) {
    appOpenCount <= 3
} else appOpenCount <= 1

@Composable
fun SettingsState.toUiState(
    randomEmojiKey: Any? = null,
): UiSettingsState {
    val context = LocalContext.current
    context.initEmoji()

    val allEmojis = Emoji.allIcons
    val allIconShapes: ImmutableList<IconShape> = IconShape.entries

    val isNightMode = nightMode.isNightMode()

    val selectedEmojiIndex by remember(selectedEmoji, useRandomEmojis, randomEmojiKey) {
        derivedStateOf {
            selectedEmoji?.takeIf { it != -1 && allEmojis.isNotEmpty() }?.let {
                if (useRandomEmojis) allEmojis.indices.random()
                else it
            }
        }
    }

    var emojiColorTuple: ColorTuple? by remember {
        mutableStateOf(null)
    }

    val colorEmoji = selectedEmojiIndex?.let(allEmojis::getOrNull)
        ?.takeIf { useEmojiAsPrimaryColor }
    LaunchedEffect(context, colorEmoji) {
        if (colorEmoji == null) {
            emojiColorTuple = null
        } else {
            val request = ImageRequest.Builder(context).data(colorEmoji.toString()).build()
            val result = context.imageLoader.execute(request) as? SuccessResult
            if (result != null) {
                emojiColorTuple = withContext(Dispatchers.Default) {
                    ColorTuple(result.image.toBitmap().extractPrimaryColor())
                }
            }
        }
    }

    val baseColorTuple = remember(appColorTuple) { appColorTuple.asColorTuple() }
    val hasColorEmoji = colorEmoji != null
    val appColorTuple by remember(baseColorTuple, hasColorEmoji) {
        derivedStateOf {
            emojiColorTuple.takeIf { hasColorEmoji } ?: baseColorTuple
        }
    }

    val borderWidth by animateDpAsState(borderWidth.dp)

    val presets by remember(presets) {
        derivedStateOf {
            presets.mapNotNull(Preset::value)
        }
    }

    val selectedEmoji by remember(selectedEmojiIndex, allEmojis) {
        derivedStateOf {
            selectedEmojiIndex?.let(allEmojis::getOrNull)
        }
    }

    val colorTupleList by remember(colorTupleList) {
        derivedStateOf {
            colorTupleList.toColorTupleList()
        }
    }

    val saveFolderUri by remember(saveFolderUri) {
        derivedStateOf {
            saveFolderUri?.toUri()?.takeIf { it != Uri.EMPTY }
        }
    }

    val font by remember(font) {
        derivedStateOf {
            font.toUiFont()
        }
    }

    val themeStyle by remember(themeStyle) {
        derivedStateOf {
            PaletteStyle
                .entries
                .getOrNull(themeStyle) ?: PaletteStyle.TonalSpot
        }
    }

    val iconShape by remember(iconShape) {
        derivedStateOf {
            iconShape?.let(allIconShapes::getOrNull)
        }
    }

    val dragHandleWidth by animateDpAsState(dragHandleWidth.dp)

    val colorBlindType by remember(colorBlindType) {
        derivedStateOf {
            colorBlindType?.let {
                ColorBlindType.entries.getOrNull(it)
            }
        }
    }

    val favoriteColors by remember(favoriteColors) {
        derivedStateOf {
            favoriteColors.map { Color(it.colorInt) }
        }
    }

    val recentColors by remember(recentColors) {
        derivedStateOf {
            recentColors.map { Color(it.colorInt) }
        }
    }

    val mainScreenTitle = mainScreenTitle.ifEmpty { stringResource(R.string.app_name) }

    val customFonts by remember(customFonts) {
        derivedStateOf {
            customFonts.map {
                it.toUiFont() as UiFontFamily.Custom
            }
        }
    }

    val appBackgroundState = rememberUpdatedState(appBackground)
    return remember(this, selectedEmoji) {
        derivedStateOf {
            UiSettingsState(
                isNightMode = isNightMode,
                isDynamicColors = isDynamicColors,
                allowChangeColorByImage = allowChangeColorByImage && !appBackground.hasBackgroundColors,
                emojisCount = emojisCount,
                isAmoledMode = isAmoledMode,
                isAmoledModeExtended = isAmoledModeExtended,
                appColorTuple = appColorTuple,
                borderWidth = borderWidth,
                presets = presets,
                fabAlignment = fabAlignment.toAlignment(),
                showUpdateDialogOnStartup = showUpdateDialogOnStartup,
                selectedEmoji = selectedEmoji,
                picturePickerMode = PicturePickerMode.fromInt(picturePickerModeInt),
                galleryColumns = galleryColumns,
                showGalleryFileSize = showGalleryFileSize,
                showGalleryFileExtension = showGalleryFileExtension,
                useGalleryStyleSelection = useGalleryStyleSelection,
                rememberGalleryDisplaySettings = rememberGalleryDisplaySettings,
                isSemanticSearchEnabled = isSemanticSearchEnabled,
                isGalleryOcrEnabled = isGalleryOcrEnabled,
                semanticSearchSettings = semanticSearchSettings,
                useGpu = useGpu,
                isAiAssistantEnabled = isAiAssistantEnabled,
                isAiAssistantSetupComplete = isAiAssistantSetupComplete,
                aiAssistantModel = aiAssistantModel,
                huggingFaceHost = huggingFaceHost,
                clearCacheOnLaunch = clearCacheOnLaunch,
                cacheAutoClearLimitBytes = cacheAutoClearLimitBytes,
                cacheAutoClearInterval = cacheAutoClearInterval,
                lastCacheAutoClearTimestampMillis = lastCacheAutoClearTimestampMillis,
                groupOptionsByTypes = groupOptionsByTypes,
                showFavoriteToolsInGroupedMode = showFavoriteToolsInGroupedMode,
                showFavoriteAsLast = showFavoriteAsLast,
                useFloatingNavigationBar = useFloatingNavigationBar,
                screenList = screenList,
                groupedScreenOrder = groupedScreenOrder,
                colorTupleList = colorTupleList,
                addSequenceNumber = addSequenceNumber,
                saveFolderUri = saveFolderUri,
                saveToOriginalFolder = saveToOriginalFolder,
                deleteOriginalsAfterSave = deleteOriginalsAfterSave,
                randomizeSeedAfterSave = randomizeSeedAfterSave,
                returnToExternalAppAfterSave = returnToExternalAppAfterSave,
                filenamePrefix = filenamePrefix,
                addSizeInFilename = addSizeInFilename,
                addOriginalFilename = addOriginalFilename,
                font = font,
                fontScale = fontScale?.takeIf { it > 0 },
                allowCollectCrashlytics = allowCollectCrashlytics,
                allowCollectAnalytics = allowCollectAnalytics,
                allowBetas = allowBetas,
                drawContainerShadows = drawContainerShadows,
                drawButtonShadows = drawButtonShadows,
                drawFabShadows = drawFabShadows,
                drawSliderShadows = drawSliderShadows,
                drawSwitchShadows = drawSwitchShadows,
                drawAppBarShadows = drawAppBarShadows,
                appOpenCount = appOpenCount,
                aspectRatios = aspectRatios,
                lockDrawOrientation = lockDrawOrientation,
                themeContrastLevel = themeContrastLevel,
                themeStyle = themeStyle,
                appBackgroundState = appBackgroundState,
                isInvertThemeColors = isInvertThemeColors,
                screensSearchEnabled = screensSearchEnabled,
                showHelpTipsButton = showHelpTipsButton,
                isHelpTipsButtonHintDismissed = isHelpTipsButtonHintDismissed,
                copyToClipboardMode = copyToClipboardMode,
                hapticsStrength = hapticsStrength,
                filenameSuffix = filenameSuffix,
                defaultImageScaleMode = defaultImageScaleMode,
                magnifierEnabled = magnifierEnabled,
                magnifierDotEnabled = magnifierDotEnabled,
                magnifierDotSize = magnifierDotSize.dp,
                magnifierDotColor = Color(magnifierDotColor.colorInt),
                cropOverlayDraggable = cropOverlayDraggable,
                drawBitmapBorder = drawBitmapBorder,
                exifWidgetInitialState = exifWidgetInitialState,
                screenListWithMaxBrightnessEnforcement = screenListWithMaxBrightnessEnforcement,
                isConfettiEnabled = isConfettiEnabled,
                isSecureMode = isSecureMode,
                useRandomEmojis = useRandomEmojis,
                useAnimatedEmojis = useAnimatedEmojis,
                iconShape = iconShape,
                appIcon = appIcon,
                useThemedAppIcon = useThemedAppIcon,
                favoriteAppIcons = favoriteAppIcons,
                useEmojiAsPrimaryColor = useEmojiAsPrimaryColor,
                dragHandleWidth = dragHandleWidth,
                confettiType = confettiType,
                allowAutoClipboardPaste = allowAutoClipboardPaste,
                confettiColorHarmonizer = confettiColorHarmonizer,
                confettiHarmonizationLevel = confettiHarmonizationLevel,
                skipImagePicking = skipImagePicking,
                generatePreviews = generatePreviews,
                imageHeaderState = imageHeaderState,
                rememberImageHeaderState = rememberImageHeaderState,
                enableSheetGestures = enableSheetGestures,
                sheetNestedScrollEnabled = sheetNestedScrollEnabled,
                showSettingsInLandscape = showSettingsInLandscape,
                showLoadingGameButton = showLoadingGameButton,
                loadingGame = loadingGame,
                favoriteArcadeGames = favoriteArcadeGames,
                arcadeGameOrder = arcadeGameOrder,
                useFullscreenSettings = useFullscreenSettings,
                allowCollapsingSettingsGroups = allowCollapsingSettingsGroups,
                useCategorizedSettings = useCategorizedSettings,
                useCompactSettings = useCompactSettings,
                switchType = switchType,
                defaultDrawLineWidth = defaultDrawLineWidth,
                defaultDrawAlpha = defaultDrawAlpha,
                oneTimeSaveLocations = oneTimeSaveLocations,
                openEditInsteadOfPreview = openEditInsteadOfPreview,
                autoHdrEnabled = autoHdrEnabled,
                imageSmoothing = imageSmoothing,
                useOpaqueImageViewerBackground = useOpaqueImageViewerBackground,
                canEnterPresetsByTextField = canEnterPresetsByTextField,
                donateDialogOpenCount = donateDialogOpenCount.takeIf { it >= 0 },
                weblateInfoDialogOpenCount = weblateInfoDialogOpenCount.takeIf { it >= 0 },
                colorBlindType = colorBlindType,
                favoriteScreenList = favoriteScreenList,
                isLinkPreviewEnabled = isLinkPreviewEnabled,
                defaultDrawColor = Color(defaultDrawColor.colorInt),
                defaultDrawPathMode = defaultDrawPathMode,
                addTimestampToFilename = addTimestampToFilename,
                useFormattedFilenameTimestamp = useFormattedFilenameTimestamp,
                favoriteColors = favoriteColors,
                favoriteGradients = favoriteGradients,
                recentGradients = recentGradients,
                defaultResizeType = defaultResizeType,
                systemBarsVisibility = systemBarsVisibility,
                isSystemBarsVisibleBySwipe = isSystemBarsVisibleBySwipe,
                isCompactSelectorsLayout = isCompactSelectorsLayout,
                mainScreenTitle = mainScreenTitle,
                sliderType = sliderType,
                isCenterAlignDialogButtons = isCenterAlignDialogButtons,
                dialogPosition = dialogPosition,
                fastSettingsSide = fastSettingsSide,
                settingGroupsInitialVisibility = settingGroupsInitialVisibility,
                customFonts = customFonts,
                fontPackEnabled = fontPackEnabled,
                fontOrder = fontOrder,
                favoriteFonts = favoriteFonts,
                enableToolExitConfirmation = enableToolExitConfirmation,
                recentColors = recentColors,
                backgroundForNoAlphaImageFormats = Color(backgroundForNoAlphaImageFormats.colorInt),
                addPresetInfoToFilename = addPresetInfoToFilename,
                addImageScaleModeInfoToFilename = addImageScaleModeInfoToFilename,
                allowSkipIfLarger = allowSkipIfLarger,
                customAsciiGradients = customAsciiGradients,
                isScreenSelectionLauncherMode = isScreenSelectionLauncherMode,
                spotHealMode = spotHealMode,
                lamaThreads = lamaThreads,
                lamaLimitResolution = lamaLimitResolution,
                applySpotHealManually = applySpotHealManually,
                snowfallMode = snowfallMode,
                defaultImageFormat = defaultImageFormat,
                defaultQuality = defaultQuality,
                shapesType = shapesType,
                shapeByInteractionThrottle = shapeByInteractionThrottle,
                filenamePattern = filenamePattern,
                filenameBehavior = filenameBehavior,
                flingType = flingType,
                overscrollType = overscrollType,
                hiddenForShareScreens = hiddenForShareScreens,
                keepDateTime = keepDateTime,
                isAlwaysClearExif = isAlwaysClearExif,
                addImageToolboxMetadata = addImageToolboxMetadata,
                enableBackgroundColorForAlphaFormats = enableBackgroundColorForAlphaFormats,
                showToolsHistory = showToolsHistory,
                motionDurationScale = motionDurationScale,
                markupLayerTextDefaults = markupLayerTextDefaults,
                rawDevelopSettings = rawDevelopSettings,
            )
        }
    }.value
}

private fun String?.toColorTupleList(): List<ColorTuple> {
    val list = mutableListOf<ColorTuple>()
    this?.split("*")?.forEach { colorTuple ->
        val temp = colorTuple.split("/")
        temp.getOrNull(0)?.toIntOrNull()?.toColor()?.let {
            list.add(
                ColorTuple(
                    primary = it,
                    secondary = temp.getOrNull(1)?.toIntOrNull()?.toColor(),
                    tertiary = temp.getOrNull(2)?.toIntOrNull()?.toColor(),
                    surface = temp.getOrNull(3)?.toIntOrNull()?.toColor(),
                    neutralVariant = temp.getOrNull(4)?.toIntOrNull()?.toColor(),
                    error = temp.getOrNull(5)?.toIntOrNull()?.toColor()
                )
            )
        }
    }
    if (list.isEmpty()) {
        list.add(defaultColorTuple)
    }
    return list.toHashSet().toList()
}

private fun Int.toColor() = Color(this)

fun String.asColorTuple(): ColorTuple {
    val colorTuple = split("*")
    return ColorTuple(
        primary = colorTuple.getOrNull(0)?.toIntOrNull()?.let { Color(it) }
            ?: defaultColorTuple.primary,
        secondary = colorTuple.getOrNull(1)?.toIntOrNull()?.let { Color(it) },
        tertiary = colorTuple.getOrNull(2)?.toIntOrNull()?.let { Color(it) },
        surface = colorTuple.getOrNull(3)?.toIntOrNull()?.let { Color(it) },
        neutralVariant = colorTuple.getOrNull(4)?.toIntOrNull()?.let { Color(it) },
        error = colorTuple.getOrNull(5)?.toIntOrNull()?.let { Color(it) },
    )
}

private fun Int.toAlignment() = when (this) {
    0 -> Alignment.BottomStart
    1 -> Alignment.BottomCenter
    else -> Alignment.BottomEnd
}

@Composable
private fun NightMode.isNightMode(): Boolean = when (this) {
    NightMode.System -> isSystemInDarkTheme()
    else -> this is NightMode.Dark
}

val defaultColorTuple = ColorTuple(
    if (BuildConfig.DEBUG) Color(0xFF3ADBD6)
    else Color(0xFF8FDB3A)
)
