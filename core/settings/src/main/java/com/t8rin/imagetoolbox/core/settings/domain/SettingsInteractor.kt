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

package com.t8rin.imagetoolbox.core.settings.domain

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.HashingType
import com.t8rin.imagetoolbox.core.domain.model.SystemBarsVisibility
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.domain.model.BackupProgress
import com.t8rin.imagetoolbox.core.settings.domain.model.CacheAutoClearInterval
import com.t8rin.imagetoolbox.core.settings.domain.model.ColorHarmonizer
import com.t8rin.imagetoolbox.core.settings.domain.model.CopyToClipboardMode
import com.t8rin.imagetoolbox.core.settings.domain.model.DialogPosition
import com.t8rin.imagetoolbox.core.settings.domain.model.DomainFontFamily
import com.t8rin.imagetoolbox.core.settings.domain.model.FastSettingsSide
import com.t8rin.imagetoolbox.core.settings.domain.model.FlingType
import com.t8rin.imagetoolbox.core.settings.domain.model.LoadingGame
import com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerTextDefaults
import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.core.settings.domain.model.OverscrollType
import com.t8rin.imagetoolbox.core.settings.domain.model.SemanticSearchSettings
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.core.settings.domain.model.SliderType
import com.t8rin.imagetoolbox.core.settings.domain.model.SnowfallMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SwitchType
import kotlinx.coroutines.flow.Flow

interface SettingsInteractor : SimpleSettingsInteractor {

    suspend fun toggleAddSequenceNumber()

    suspend fun toggleAddOriginalFilename()

    suspend fun setEmojisCount(count: Int)

    suspend fun setImagePickerMode(mode: Int)

    suspend fun setSemanticSearchEnabled(enabled: Boolean)

    suspend fun setGalleryOcrEnabled(enabled: Boolean)

    suspend fun setGalleryColumns(value: Int)

    suspend fun setShowGalleryFileSize(value: Boolean)

    suspend fun setShowGalleryFileExtension(value: Boolean)

    suspend fun setUseGalleryStyleSelection(value: Boolean)

    suspend fun setRememberGalleryDisplaySettings(value: Boolean)

    suspend fun setGalleryDisplaySettings(value: String)

    suspend fun setSemanticSearchSettings(value: SemanticSearchSettings)

    suspend fun toggleUseGpu()

    suspend fun setAiAssistantEnabled(enabled: Boolean)

    suspend fun setAiAssistantSetupComplete()

    suspend fun setAiAssistantModel(model: AssistantModel)

    suspend fun setHuggingFaceHost(host: String)

    suspend fun toggleAddFileSize()

    suspend fun setEmoji(emoji: Int)

    suspend fun setFilenamePrefix(name: String)

    suspend fun toggleShowUpdateDialogOnStartup()

    suspend fun setColorTuple(colorTuple: String)

    suspend fun setPresets(newPresets: List<Int>)

    suspend fun toggleDynamicColors()

    override suspend fun setBorderWidth(width: Float)

    suspend fun toggleAllowImageMonet()

    suspend fun toggleAmoledMode()

    suspend fun setAmoledModeExtended(enabled: Boolean)

    suspend fun setNightMode(nightMode: NightMode)

    suspend fun setSaveFolderUri(uri: String?)

    suspend fun setColorTuples(colorTuples: String)

    suspend fun setAlignment(align: Int)

    suspend fun setScreenOrder(data: String)

    suspend fun reorderScreens(
        screenIds: List<Int>,
        defaultOrder: List<Int>,
        grouped: Boolean = false
    )

    suspend fun toggleClearCacheOnLaunch()

    suspend fun setCacheAutoClearLimitBytes(bytes: Long)

    suspend fun setCacheAutoClearInterval(interval: CacheAutoClearInterval)

    suspend fun setLastCacheAutoClearTimestampMillis(timestampMillis: Long)

    suspend fun toggleGroupOptionsByTypes()

    suspend fun toggleShowFavoriteToolsInGroupedMode()

    suspend fun toggleShowFavoriteAsLast()

    suspend fun toggleFloatingNavigationBar()

    suspend fun toggleRandomizeFilename()

    suspend fun createBackupFile(
        writeable: Writeable,
        fullBackup: Boolean,
        onProgress: (BackupProgress) -> Unit,
    )

    suspend fun getFullBackupSize(): Long

    suspend fun restoreFromBackupFile(
        backupFileUri: String,
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit,
        onProgress: (BackupProgress) -> Unit,
    )

    suspend fun resetSettings()

    fun createBackupFilename(): String

    suspend fun setFont(font: DomainFontFamily)

    suspend fun setFontScale(scale: Float)

    suspend fun toggleAllowCrashlytics()

    suspend fun toggleAllowAnalytics()

    suspend fun toggleAllowBetas()

    suspend fun toggleDrawContainerShadows()

    suspend fun toggleDrawButtonShadows()

    suspend fun toggleDrawSliderShadows()

    suspend fun toggleDrawSwitchShadows()

    suspend fun toggleDrawFabShadows()

    suspend fun toggleLockDrawOrientation()

    val isImportingAppBackgroundPhoto: Flow<Boolean>

    suspend fun updateAppBackground(transform: (AppBackground) -> AppBackground)

    suspend fun setAppBackgroundPhoto(uri: String)

    suspend fun setAppBackgroundTransparency(value: Float)

    suspend fun setAppBackgroundBlurRadius(value: Int)

    suspend fun setUseAppBackgroundColors(value: Boolean)

    suspend fun setThemeStyle(value: Int)

    suspend fun setThemeContrast(value: Double)

    suspend fun toggleInvertColors()

    suspend fun toggleScreensSearchEnabled()

    suspend fun toggleHelpTipsButton()

    suspend fun dismissHelpTipsButtonHint(hideButton: Boolean)

    suspend fun toggleDrawAppBarShadows()

    suspend fun setCopyToClipboardMode(copyToClipboardMode: CopyToClipboardMode)

    suspend fun setVibrationStrength(strength: Int)

    suspend fun toggleMagnifierDotEnabled()

    suspend fun setMagnifierDotSize(size: Int)

    suspend fun setMagnifierDotColor(color: ColorModel)

    suspend fun setFilenameSuffix(name: String)

    suspend fun setDefaultImageScaleMode(imageScaleMode: ImageScaleMode)

    suspend fun toggleDrawBitmapBorder()

    suspend fun toggleExifWidgetInitialState()

    suspend fun setInitialOCRLanguageCodes(list: List<String>)

    suspend fun setScreensWithBrightnessEnforcement(data: List<Int>)

    suspend fun toggleConfettiEnabled()

    suspend fun toggleSecureMode()

    suspend fun toggleUseRandomEmojis()

    suspend fun toggleUseAnimatedEmojis()

    suspend fun setIconShape(iconShape: Int)

    suspend fun setAppIcon(appIcon: AppIcon)

    suspend fun toggleUseThemedAppIcon()

    suspend fun toggleUseEmojiAsPrimaryColor()

    suspend fun setDragHandleWidth(width: Int)

    suspend fun setConfettiType(type: Int)

    suspend fun toggleAllowAutoClipboardPaste()

    suspend fun setConfettiHarmonizer(colorHarmonizer: ColorHarmonizer)

    suspend fun setConfettiHarmonizationLevel(level: Float)

    suspend fun toggleGeneratePreviews()

    suspend fun toggleRememberImageHeaderState()

    fun resetImageHeaderState()

    suspend fun toggleEnableSheetGestures()

    suspend fun toggleSheetNestedScroll()

    suspend fun toggleSkipImagePicking()

    suspend fun toggleShowSettingsInLandscape()

    suspend fun toggleShowLoadingGameButton()

    suspend fun setLoadingGame(game: LoadingGame)

    suspend fun toggleFavoriteArcadeGame(game: String)

    suspend fun reorderArcadeGames(
        games: List<String>,
        defaultOrder: List<String>
    )

    suspend fun toggleUseFullscreenSettings()

    suspend fun toggleAllowCollapsingSettingsGroups()

    suspend fun toggleUseCategorizedSettings()

    suspend fun toggleUseCompactSettings()

    suspend fun setSwitchType(type: SwitchType)

    suspend fun setDefaultDrawLineWidth(value: Float)

    suspend fun setDefaultDrawAlpha(value: Float)

    suspend fun toggleOpenEditInsteadOfPreview()

    suspend fun toggleAutoHdr()

    suspend fun toggleImageSmoothing()

    suspend fun toggleUseOpaqueImageViewerBackground()

    suspend fun toggleCanEnterPresetsByTextField()

    suspend fun adjustPerformance()

    suspend fun registerDonateDialogOpen()

    suspend fun setNotShowDonateDialogAgain()

    suspend fun registerWeblateInfoDialogOpen()

    suspend fun setNotShowWeblateInfoDialogAgain()

    suspend fun setColorBlindType(value: Int?)

    suspend fun toggleFavoriteScreen(screenId: Int)

    suspend fun toggleIsLinkPreviewEnabled()

    suspend fun setDefaultDrawColor(color: ColorModel)

    suspend fun setDefaultDrawPathMode(modeOrdinal: Int)

    suspend fun toggleAddTimestampToFilename()

    suspend fun toggleUseFormattedFilenameTimestamp()

    suspend fun registerTelegramGroupOpen()

    suspend fun setDefaultResizeType(resizeType: ResizeType)

    suspend fun setSystemBarsVisibility(systemBarsVisibility: SystemBarsVisibility)

    suspend fun toggleIsSystemBarsVisibleBySwipe()

    suspend fun setInitialOcrMode(mode: Int)

    suspend fun setInitialOcrEngine(engine: Int)

    suspend fun setInitialPaddleOcrModel(model: Int)

    suspend fun toggleUseCompactSelectorsLayout()

    suspend fun setMainScreenTitle(title: String)

    suspend fun setSliderType(type: SliderType)

    suspend fun toggleIsCenterAlignDialogButtons()

    suspend fun setDialogPosition(position: DialogPosition)

    suspend fun setFastSettingsSide(side: FastSettingsSide)

    suspend fun setChecksumTypeForFilename(type: HashingType?)

    suspend fun setCustomFonts(fonts: List<DomainFontFamily.Custom>)

    suspend fun createCustomFontsExport(): String?

    suspend fun toggleEnableToolExitConfirmation()

    suspend fun toggleReturnToExternalAppAfterSave()

    suspend fun createLogsExport(): String

    suspend fun toggleAddPresetInfoToFilename()

    suspend fun toggleAddImageScaleModeInfoToFilename()

    suspend fun toggleAllowSkipIfLarger()

    suspend fun toggleIsScreenSelectionLauncherMode()

    suspend fun setSnowfallMode(snowfallMode: SnowfallMode)

    suspend fun setDefaultImageFormat(imageFormat: ImageFormat?)

    suspend fun setDefaultQuality(quality: Quality)

    suspend fun setMarkupLayerTextDefaults(defaults: MarkupLayerTextDefaults)

    suspend fun setShapesType(shapeType: ShapeType)

    suspend fun setShapeByInteractionThrottle(delay: Long)

    suspend fun setFilenamePattern(pattern: String?)

    suspend fun setFlingType(type: FlingType)

    suspend fun setOverscrollType(type: OverscrollType)

    suspend fun setHiddenForShareScreens(data: List<Int>)

    suspend fun toggleKeepDateTime()

    suspend fun toggleAlwaysClearExif()

    suspend fun toggleAddImageToolboxMetadata()

    suspend fun toggleEnableBackgroundColorForAlphaFormats()

    suspend fun toggleShowToolsHistory()

    suspend fun setMotionDurationScale(scale: Float)

}

fun SettingsInteractor.toSimpleSettingsInteractor(): SimpleSettingsInteractor =
    object : SimpleSettingsInteractor by this {}
