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

package com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import com.t8rin.dynamic.theme.ColorTuple
import com.t8rin.dynamic.theme.extractPrimaryColor
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.HashingType
import com.t8rin.imagetoolbox.core.domain.model.SystemBarsVisibility
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.track
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggle
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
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
import com.t8rin.imagetoolbox.core.settings.domain.model.RawDemosaicQuality
import com.t8rin.imagetoolbox.core.settings.domain.model.RawHighlightRecovery
import com.t8rin.imagetoolbox.core.settings.domain.model.RawOutputColorSpace
import com.t8rin.imagetoolbox.core.settings.domain.model.RawWhiteBalance
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.core.settings.domain.model.SliderType
import com.t8rin.imagetoolbox.core.settings.domain.model.SnowfallMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SwitchType
import com.t8rin.imagetoolbox.core.settings.presentation.model.Setting
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryOcrRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.SemanticSearchRepository
import com.t8rin.imagetoolbox.feature.settings.domain.AppThemeRepository
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppThemeList
import com.t8rin.imagetoolbox.feature.settings.presentation.model.asString
import com.t8rin.imagetoolbox.feature.settings.presentation.model.description
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import java.util.Locale

class SettingsComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted private val onTryGetUpdate: (Boolean) -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    @Assisted val isUpdateAvailable: Value<Boolean>,
    @Assisted val onGoBack: (() -> Unit)?,
    @Assisted("search") initialSearchQuery: String,
    @Assisted("setting") val targetSetting: Setting?,
    @Assisted val categoryId: Int?,
    private val imageGetter: ImageGetter<Bitmap>,
    private val fileController: FileController,
    private val settingsManager: SettingsManager,
    private val appThemes: AppThemeRepository,
    private val resourceManager: ResourceManager,
    private val shareProvider: ShareProvider,
    private val keepAliveService: KeepAliveService,
    semanticSearchRepository: SemanticSearchRepository,
    galleryOcrRepository: GalleryOcrRepository,
    filenameCreator: FilenameCreator,
    dispatchersHolder: DispatchersHolder,
) : BaseComponent(dispatchersHolder, componentContext), FilenameCreator by filenameCreator {

    private val _settingsState = mutableStateOf(SettingsState.Default)
    val settingsState: SettingsState by _settingsState

    internal val appThemeList: StateFlow<AppThemeList> = appThemes.themes

    internal fun applyTheme(id: String) = componentScope.launch {
        runSuspendCatching { appThemes.apply(id) }
            .onFailure(AppToastHost::showFailureToast)
    }

    internal fun reorderThemes(ids: List<String>) = componentScope.launch {
        runSuspendCatching { appThemes.reorder(ids) }
            .onFailure(AppToastHost::showFailureToast)
    }

    val isImportingAppBackgroundPhoto = settingsManager.isImportingAppBackgroundPhoto
    val semanticSearchState = semanticSearchRepository.state
    val galleryOcrState = galleryOcrRepository.state

    private val _isBackupLoading = mutableStateOf(false)
    val isBackupLoading by _isBackupLoading

    private val _backupProgress = mutableStateOf(BackupProgress())
    val backupProgress by _backupProgress

    private val _backupTitle = mutableIntStateOf(R.string.backup_creating)
    val backupTitle by _backupTitle

    private val _storageSize = mutableStateOf<Long?>(null)
    val storageSize by _storageSize

    private var storageSizeJob by smartJob()

    private val _fullBackupSize = mutableStateOf<Long?>(null)
    val fullBackupSize by _fullBackupSize

    private var backupSizeJob by smartJob()

    private val _searchKeyword = mutableStateOf("")
    val searchKeyword by _searchKeyword

    private val _filteredSettings: MutableState<List<Pair<SettingsGroup, Setting>>?> =
        mutableStateOf(null)
    val filteredSettings by _filteredSettings

    private val _isFilteringSettings = mutableStateOf(false)
    val isFilteringSettings by _isFilteringSettings

    private val _isSendingLogs = mutableStateOf(false)
    val isSendingLogs by _isSendingLogs

    private var filterJob by smartJob()
    private fun filterSettings() {
        filterJob = componentScope.launch {
            delay(150)
            _isFilteringSettings.update { searchKeyword.isNotEmpty() }
            _filteredSettings.update {
                searchKeyword.takeIf { it.trim().isNotEmpty() }?.let {
                    val newList = mutableListOf<Pair<Pair<SettingsGroup, Setting>, Int>>()
                    SettingsGroup.entries(
                        compact = settingsState.useCompactSettings,
                        showShadows = settingsState.borderWidth <= 0f
                    ).forEach { group ->
                        group.settingsList.forEach { setting ->
                            val keywords = mutableListOf<String>().apply {
                                add(resourceManager.getString(group.titleId))
                                add(resourceManager.getString(setting.title))
                                add(
                                    resourceManager.getStringLocalized(
                                        group.titleId,
                                        Locale.ENGLISH.language
                                    )
                                )
                                add(
                                    resourceManager.getStringLocalized(
                                        setting.title,
                                        Locale.ENGLISH.language
                                    )
                                )
                                setting.subtitle?.let {
                                    add(resourceManager.getString(it))
                                    add(
                                        resourceManager.getStringLocalized(
                                            it,
                                            Locale.ENGLISH.language
                                        )
                                    )
                                }
                            }

                            val substringStart = keywords
                                .joinToString()
                                .indexOf(
                                    string = searchKeyword,
                                    ignoreCase = true
                                ).takeIf { it != -1 }

                            substringStart?.plus(searchKeyword.length)?.let { substringEnd ->
                                newList.add(group to setting to (substringEnd - substringStart))
                            }
                        }
                    }
                    newList.sortedBy { it.second }.map { it.first }
                }
            }
            _isFilteringSettings.update { false }
        }
    }

    fun updateSearchKeyword(value: String) {
        _searchKeyword.update { value }
        filterSettings()
    }

    fun tryGetUpdate(isNewRequest: Boolean = false) = onTryGetUpdate(isNewRequest)

    init {
        settingsScope {
            settingsState.onEach {
                if (it.useCompactSettings != _settingsState.value.useCompactSettings && searchKeyword.isNotBlank()) {
                    filterSettings()
                }
                _settingsState.value = it
            }.collect()
        }

        debounce {
            updateSearchKeyword(initialSearchQuery)
        }
    }

    fun updateStorageSize() {
        storageSizeJob = componentScope.launch {
            _storageSize.value = fileController.getStorageSize().used
        }
    }

    fun getReadableCacheSize(): String = humanFileSize(fileController.getCacheSize())

    fun clearCache(onComplete: (String) -> Unit = {}) = fileController.clearCache {
        onComplete(humanFileSize(it))
        updateStorageSize()
    }

    fun toggleAddSequenceNumber() = settingsScope { toggleAddSequenceNumber() }

    fun toggleRawUseEmbeddedPreview() = settingsScope { toggleRawUseEmbeddedPreview() }

    fun setRawWhiteBalance(whiteBalance: RawWhiteBalance) =
        settingsScope { setRawWhiteBalance(whiteBalance) }

    fun setRawOutputColorSpace(colorSpace: RawOutputColorSpace) =
        settingsScope { setRawOutputColorSpace(colorSpace) }

    fun setRawHighlightRecovery(recovery: RawHighlightRecovery) =
        settingsScope { setRawHighlightRecovery(recovery) }

    fun setRawExposureCompensation(value: Float) =
        settingsScope { setRawExposureCompensation(value) }

    fun setRawHighlightPreservation(value: Float) =
        settingsScope { setRawHighlightPreservation(value) }

    fun toggleRawAutoBrightness() = settingsScope { toggleRawAutoBrightness() }

    fun setRawBrightness(value: Float) = settingsScope { setRawBrightness(value) }

    fun setRawDemosaicQuality(quality: RawDemosaicQuality) =
        settingsScope { setRawDemosaicQuality(quality) }

    fun toggleRawHalfSize() = settingsScope { toggleRawHalfSize() }

    fun toggleRawApplyOrientation() = settingsScope { toggleRawApplyOrientation() }

    fun toggleAddOriginalFilename() = settingsScope { toggleAddOriginalFilename() }

    fun setEmojisCount(count: Int) = settingsScope { setEmojisCount(count) }

    fun setImagePickerMode(mode: Int) = settingsScope { setImagePickerMode(mode) }

    fun setGalleryColumns(value: Int) = settingsScope { setGalleryColumns(value) }

    fun setShowGalleryFileSize(value: Boolean) = settingsScope { setShowGalleryFileSize(value) }

    fun setShowGalleryFileExtension(value: Boolean) =
        settingsScope { setShowGalleryFileExtension(value) }

    fun setUseGalleryStyleSelection(value: Boolean) =
        settingsScope { setUseGalleryStyleSelection(value) }

    fun setRememberGalleryDisplaySettings(value: Boolean) =
        settingsScope { setRememberGalleryDisplaySettings(value) }

    fun setGalleryOcrEnabled(enabled: Boolean) =
        settingsScope { setGalleryOcrEnabled(enabled) }

    fun setSemanticSearchEnabled(enabled: Boolean) =
        settingsScope { setSemanticSearchEnabled(enabled) }

    fun toggleUseGpu() = settingsScope { toggleUseGpu() }

    fun setAiAssistantEnabled(enabled: Boolean) =
        settingsScope { setAiAssistantEnabled(enabled) }

    fun setHuggingFaceHost(host: String) = settingsScope { setHuggingFaceHost(host) }

    fun toggleAddFileSize() = settingsScope { toggleAddFileSize() }

    fun setEmoji(emoji: Int) = settingsScope { setEmoji(emoji) }

    fun setFilenamePrefix(name: String) = settingsScope { setFilenamePrefix(name) }

    fun setFilenameSuffix(name: String) = settingsScope { setFilenameSuffix(name) }

    fun toggleShowUpdateDialog() = settingsScope { toggleShowUpdateDialogOnStartup() }

    fun setColorTuple(colorTuple: ColorTuple) =
        settingsScope { setColorTuple(colorTuple.asString()) }

    fun toggleDynamicColors() = settingsScope { toggleDynamicColors() }

    fun toggleLockDrawOrientation() = settingsScope { toggleLockDrawOrientation() }

    fun setBorderWidth(width: Float) = settingsScope { setBorderWidth(width) }

    fun toggleAllowImageMonet() = settingsScope { toggleAllowImageMonet() }

    fun toggleAmoledMode() = settingsScope { toggleAmoledMode() }

    fun setAmoledModeExtended(enabled: Boolean) = settingsScope { setAmoledModeExtended(enabled) }

    fun setNightMode(nightMode: NightMode) = settingsScope { setNightMode(nightMode) }

    fun setSaveFolderUri(uri: Uri?) = settingsScope { setSaveFolderUri(uri?.toString()) }

    fun setColorTuples(colorTuples: List<ColorTuple>) =
        settingsScope { setColorTuples(colorTuples.asString()) }

    fun setAlignment(align: Float) = settingsScope { setAlignment(align.toInt()) }

    fun setScreenOrder(data: List<Screen>) =
        settingsScope { setScreenOrder(data.joinToString("/") { it.id.toString() }) }

    fun toggleClearCacheOnLaunch() = settingsScope { toggleClearCacheOnLaunch() }

    fun setCacheAutoClearLimitBytes(bytes: Long) = settingsScope {
        setCacheAutoClearLimitBytes(bytes)
    }

    fun setCacheAutoClearInterval(interval: CacheAutoClearInterval) = settingsScope {
        setCacheAutoClearInterval(interval)
    }

    fun toggleGroupOptionsByType() = settingsScope { toggleGroupOptionsByTypes() }

    fun toggleFavoriteToolsInGroupedMode() =
        settingsScope { toggleShowFavoriteToolsInGroupedMode() }

    fun toggleFavoriteAsLast() = settingsScope { toggleShowFavoriteAsLast() }

    fun toggleFloatingNavigation() = settingsScope { toggleFloatingNavigationBar() }

    fun toggleRandomizeFilename() = settingsScope { toggleRandomizeFilename() }

    fun createBackup(
        uri: Uri,
        fullBackup: Boolean
    ) = backupScope(R.string.backup_creating) {
        fileController.writeBytes(
            uri = uri.toString(),
            block = { createBackupFile(it, fullBackup, ::onBackupProgress) }
        ).also(::parseFileSaveResult)
    }

    fun restoreBackupFrom(
        uri: Uri,
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit,
    ) = backupScope(R.string.backup_restoring) {
        restoreFromBackupFile(
            backupFileUri = uri.toString(),
            onSuccess = onSuccess,
            onFailure = onFailure,
            onProgress = ::onBackupProgress
        )
    }

    fun updateFullBackupSize() {
        _fullBackupSize.update { null }
        backupSizeJob = componentScope.launch {
            runSuspendCatching { settingsManager.getFullBackupSize() }.onSuccess { size ->
                _fullBackupSize.update { size }
            }
        }
    }

    fun resetSettings() = settingsScope { resetSettings() }

    fun createBackupFilename(): String = settingsManager.createBackupFilename()

    fun setFont(font: DomainFontFamily) = settingsScope { setFont(font) }

    fun setFontScale(scale: Float) = settingsScope { setFontScale(scale) }

    fun toggleAllowCollectCrashlytics() = settingsScope { toggleAllowCrashlytics() }

    fun toggleAllowCollectAnalytics() = settingsScope { toggleAllowAnalytics() }

    fun toggleAllowBetas() = settingsScope { toggleAllowBetas() }

    fun toggleDrawContainerShadows() = settingsScope { toggleDrawContainerShadows() }

    fun toggleDrawSwitchShadows() = settingsScope { toggleDrawSwitchShadows() }

    fun toggleDrawSliderShadows() = settingsScope { toggleDrawSliderShadows() }

    fun toggleDrawButtonShadows() = settingsScope { toggleDrawButtonShadows() }

    fun toggleDrawFabShadows() = settingsScope { toggleDrawFabShadows() }

    fun addColorTupleFromEmoji(emoji: String) = settingsScope {
        if (emoji.contains("shoe", true)) {
            setFont(DomainFontFamily.DejaVu)
            val colorTuple = ColorTuple(
                primary = Color(0xFF6D216D),
                secondary = Color(0xFF240A95),
                tertiary = Color(0xFFFFFFA0),
                surface = Color(0xFF1D2D3D),
                neutralVariant = Color(0xFF2F3F4F),
                error = Color(0xFFFFB4AB)
            )
            val colorTupleS = listOf(colorTuple).asString()
            setColorTuple(colorTuple)
            setColorTuples(this@SettingsComponent.settingsState.colorTupleList + "*" + colorTupleS)
            setThemeContrast(0f)
            setThemeStyle(0)
            if (this@SettingsComponent.settingsState.useEmojiAsPrimaryColor) toggleUseEmojiAsPrimaryColor()
            if (this@SettingsComponent.settingsState.isInvertThemeColors) toggleInvertColors()
        } else {
            imageGetter.getImage(data = emoji)
                ?.extractPrimaryColor()
                ?.let { primary ->
                    val colorTuple = ColorTuple(primary)
                    setColorTuple(colorTuple)
                    settingsManager.setColorTuples(
                        this@SettingsComponent.settingsState.colorTupleList + "*" + listOf(
                            colorTuple
                        ).asString()
                    )
                }
        }
        val settings = this@SettingsComponent.settingsState
        if (settings.isDynamicColors) toggleDynamicColors()
        if (settings.appBackground.hasBackgroundColors) setUseAppBackgroundColors(false)
    }

    fun setThemeContrast(value: Float) = settingsScope { setThemeContrast(value.toDouble()) }

    fun setAppBackground(transform: (AppBackground) -> AppBackground) = settingsScope {
        updateAppBackground(transform)
    }

    fun setAppBackgroundTransparency(value: Float) = settingsScope {
        setAppBackgroundTransparency(value)
    }

    fun setAppBackgroundBlurRadius(value: Int) = settingsScope {
        setAppBackgroundBlurRadius(value)
    }

    fun setUseAppBackgroundColors(value: Boolean) = settingsScope {
        setUseAppBackgroundColors(value)
    }

    fun setAppBackgroundPhoto(uri: Uri) = settingsScope {
        runSuspendCatching { setAppBackgroundPhoto(uri.toString()) }
            .onFailure(AppToastHost::showFailureToast)
    }

    fun setThemeStyle(value: Int) = settingsScope { setThemeStyle(value) }

    fun toggleInvertColors() = settingsScope { toggleInvertColors() }

    fun toggleScreenSearchEnabled() = settingsScope { toggleScreensSearchEnabled() }

    fun toggleHelpTipsButton() = settingsScope { toggleHelpTipsButton() }

    fun toggleDrawAppBarShadows() = settingsScope { toggleDrawAppBarShadows() }

    private fun setCopyToClipboardMode(copyToClipboardMode: CopyToClipboardMode) =
        settingsScope { setCopyToClipboardMode(copyToClipboardMode) }

    fun toggleAutoPinClipboard(value: Boolean) {
        val mode = if (value) {
            CopyToClipboardMode.Enabled.WithSaving
        } else {
            CopyToClipboardMode.Disabled
        }
        setCopyToClipboardMode(mode)
    }

    fun toggleAutoPinClipboardOnlyClip(value: Boolean) {
        val mode = if (value) {
            CopyToClipboardMode.Enabled.WithoutSaving
        } else {
            CopyToClipboardMode.Enabled.WithSaving
        }
        setCopyToClipboardMode(mode)
    }

    fun setVibrationStrength(strength: Int) = settingsScope { setVibrationStrength(strength) }

    fun toggleOverwriteFiles() = settingsScope { toggleOverwriteFiles() }

    fun toggleSaveToOriginalFolder() = settingsScope { toggleSaveToOriginalFolder() }

    fun toggleDeleteOriginalsAfterSave() = settingsScope { toggleDeleteOriginalsAfterSave() }

    fun toggleReturnToExternalAppAfterSave() =
        settingsScope { toggleReturnToExternalAppAfterSave() }

    fun setDefaultImageScaleMode(imageScaleMode: ImageScaleMode) =
        settingsScope { setDefaultImageScaleMode(imageScaleMode) }

    fun setSwitchType(type: SwitchType) = settingsScope { setSwitchType(type) }

    fun toggleMagnifierEnabled() = settingsScope { toggleMagnifierEnabled() }

    fun toggleMagnifierDotEnabled() = settingsScope { toggleMagnifierDotEnabled() }

    fun setMagnifierDotSize(size: Int) = settingsScope { setMagnifierDotSize(size) }

    fun setMagnifierDotColor(color: ColorModel) = settingsScope { setMagnifierDotColor(color) }

    fun toggleDrawBitmapBorder() = settingsScope { toggleDrawBitmapBorder() }

    fun toggleExifWidgetInitialState() = settingsScope { toggleExifWidgetInitialState() }

    fun setScreensWithBrightnessEnforcement(screen: Screen) = settingsScope {
        val screens =
            this@SettingsComponent.settingsState.screenListWithMaxBrightnessEnforcement
                .toggle(screen.id)

        setScreensWithBrightnessEnforcement(screens)
    }

    fun toggleConfettiEnabled() = settingsScope { toggleConfettiEnabled() }

    fun toggleSecureMode() = settingsScope { toggleSecureMode() }

    fun toggleUseEmojiAsPrimaryColor() = settingsScope { toggleUseEmojiAsPrimaryColor() }

    fun toggleUseRandomEmojis() = settingsScope { toggleUseRandomEmojis() }

    fun toggleUseAnimatedEmojis() = settingsScope { toggleUseAnimatedEmojis() }

    fun setIconShape(iconShape: Int) = settingsScope { setIconShape(iconShape) }

    fun setAppIcon(appIcon: AppIcon) = settingsScope { setAppIcon(appIcon) }

    fun toggleUseThemedAppIcon() = settingsScope { toggleUseThemedAppIcon() }

    fun setDragHandleWidth(width: Int) = settingsScope { setDragHandleWidth(width) }

    fun setConfettiType(type: Int) = settingsScope { setConfettiType(type) }

    fun toggleAllowAutoClipboardPaste() = settingsScope { toggleAllowAutoClipboardPaste() }

    fun setConfettiHarmonizer(colorHarmonizer: ColorHarmonizer) =
        settingsScope { setConfettiHarmonizer(colorHarmonizer) }

    fun setConfettiHarmonizationLevel(level: Float) =
        settingsScope { setConfettiHarmonizationLevel(level) }

    fun toggleGeneratePreviews() = settingsScope { toggleGeneratePreviews() }

    fun toggleRememberImageHeaderState() = settingsScope { toggleRememberImageHeaderState() }

    fun toggleEnableSheetGestures() = settingsScope { toggleEnableSheetGestures() }

    fun toggleSheetNestedScroll() = settingsScope { toggleSheetNestedScroll() }

    fun toggleSkipImagePicking() = settingsScope { toggleSkipImagePicking() }

    fun toggleShowSettingsInLandscape() = settingsScope { toggleShowSettingsInLandscape() }

    fun toggleShowLoadingGameButton() = settingsScope { toggleShowLoadingGameButton() }

    fun setLoadingGame(game: LoadingGame) = settingsScope { setLoadingGame(game) }

    fun toggleUseFullscreenSettings() = settingsScope { toggleUseFullscreenSettings() }

    fun toggleUseCategorizedSettings() = settingsScope { toggleUseCategorizedSettings() }

    fun toggleUseCompactSettings() = settingsScope { toggleUseCompactSettings() }

    fun toggleAllowCollapsingSettingsGroups() = settingsScope {
        toggleAllowCollapsingSettingsGroups()
    }

    fun setDefaultDrawLineWidth(value: Float) = settingsScope { setDefaultDrawLineWidth(value) }

    fun setDefaultDrawAlpha(value: Float) = settingsScope { setDefaultDrawAlpha(value) }

    fun toggleOpenEditInsteadOfPreview() = settingsScope { toggleOpenEditInsteadOfPreview() }

    fun toggleAutoHdr() = settingsScope {
        toggleAutoHdr()
    }

    fun toggleImageSmoothing() = settingsScope {
        toggleImageSmoothing()
    }

    fun toggleUseOpaqueImageViewerBackground() = settingsScope {
        toggleUseOpaqueImageViewerBackground()
    }

    fun toggleCanEnterPresetsByTextField() = settingsScope { toggleCanEnterPresetsByTextField() }

    fun setColorBlindScheme(value: Int?) = settingsScope { setColorBlindType(value) }

    fun toggleIsLinksPreviewEnabled() = settingsScope { toggleIsLinkPreviewEnabled() }

    fun setDefaultDrawColor(colorModel: ColorModel) =
        settingsScope { setDefaultDrawColor(colorModel) }

    fun setDefaultDrawPathMode(mode: Int) = settingsScope { setDefaultDrawPathMode(mode) }

    fun toggleAddTimestampToFilename() = settingsScope { toggleAddTimestampToFilename() }

    fun toggleUseFormattedFilenameTimestamp() =
        settingsScope { toggleUseFormattedFilenameTimestamp() }

    fun setDefaultResizeType(resizeType: ResizeType) =
        settingsScope { setDefaultResizeType(resizeType) }

    fun setSystemBarsVisibility(systemBarsVisibility: SystemBarsVisibility) =
        settingsScope { setSystemBarsVisibility(systemBarsVisibility) }

    fun toggleIsSystemBarsVisibleBySwipe() = settingsScope { toggleIsSystemBarsVisibleBySwipe() }

    fun toggleUseCompactSelectors() = settingsScope { toggleUseCompactSelectorsLayout() }

    fun setMainScreenTitle(title: String) = settingsScope { setMainScreenTitle(title) }

    fun setSliderType(sliderType: SliderType) = settingsScope { setSliderType(sliderType) }

    fun toggleIsCenterAlignDialogButtons() = settingsScope { toggleIsCenterAlignDialogButtons() }

    fun setDialogPosition(position: DialogPosition) = settingsScope { setDialogPosition(position) }

    fun setFastSettingsSide(side: FastSettingsSide) = settingsScope { setFastSettingsSide(side) }

    fun setChecksumTypeForFilename(type: HashingType?) =
        settingsScope { setChecksumTypeForFilename(type) }

    fun toggleEnableToolExitConfirmation() = settingsScope { toggleEnableToolExitConfirmation() }

    fun shareLogs() = settingsScope {
        _isSendingLogs.update { true }
        runSuspendCatching {
            shareProvider.shareUri(
                uri = settingsManager.createLogsExport(),
                onComplete = {}
            )
        }
        _isSendingLogs.update { false }
    }

    fun toggleAddPresetInfoToFilename() = settingsScope { toggleAddPresetInfoToFilename() }

    fun toggleAddImageScaleModeInfoToFilename() =
        settingsScope { toggleAddImageScaleModeInfoToFilename() }

    fun toggleAllowSkipIfLarger() = settingsScope { toggleAllowSkipIfLarger() }

    fun toggleIsScreenSelectionLauncherMode() =
        settingsScope { toggleIsScreenSelectionLauncherMode() }

    fun setSnowfallMode(snowfallMode: SnowfallMode) =
        settingsScope { setSnowfallMode(snowfallMode) }

    fun setDefaultImageFormat(imageFormat: ImageFormat?) =
        settingsScope { setDefaultImageFormat(imageFormat) }

    fun setDefaultQuality(quality: Quality) =
        settingsScope { setDefaultQuality(quality) }

    fun setMarkupLayerTextDefaults(defaults: MarkupLayerTextDefaults) =
        settingsScope { setMarkupLayerTextDefaults(defaults) }

    fun setShapesType(shapeType: ShapeType) = settingsScope { setShapesType(shapeType) }

    fun setShapeByInteractionThrottle(delay: Long) =
        settingsScope { setShapeByInteractionThrottle(delay) }

    fun setFilenamePattern(value: String) = settingsScope { setFilenamePattern(value) }

    fun setFlingType(type: FlingType) = settingsScope { setFlingType(type) }

    fun setOverscrollType(type: OverscrollType) = settingsScope { setOverscrollType(type) }

    fun setMotionDurationScale(scale: Float) = settingsScope { setMotionDurationScale(scale) }

    fun setHiddenForShareScreens(screen: Screen) = settingsScope {
        val screens =
            this@SettingsComponent.settingsState.hiddenForShareScreens
                .toggle(screen.id)

        setHiddenForShareScreens(screens)
    }

    fun toggleKeepDateTime() =
        settingsScope { toggleKeepDateTime() }

    fun toggleAlwaysClearExif() =
        settingsScope { toggleAlwaysClearExif() }

    fun toggleAddImageToolboxMetadata() =
        settingsScope { toggleAddImageToolboxMetadata() }

    fun toggleEnableBackgroundColorForAlphaFormats() =
        settingsScope { toggleEnableBackgroundColorForAlphaFormats() }

    fun toggleShowToolsHistory() =
        settingsScope { toggleShowToolsHistory() }

    private inline fun backupScope(
        title: Int,
        crossinline action: suspend SettingsManager.() -> Unit
    ) = settingsScope {
        if (isBackupLoading) return@settingsScope
        _isBackupLoading.update { true }
        _backupTitle.update { title }
        _backupProgress.update { BackupProgress() }
        try {
            keepAliveService.track(
                initial = { onBackupProgress(BackupProgress()) },
                action = { action() }
            )
        } finally {
            _isBackupLoading.update { false }
        }
    }

    private fun onBackupProgress(progress: BackupProgress) {
        _backupProgress.update { progress }
        keepAliveService.updateOrStart(
            title = resourceManager.getString(backupTitle),
            description = progress.description(resourceManager),
            progress = progress.fraction ?: KeepAliveService.PROGRESS_INDETERMINATE
        )
    }

    private inline fun settingsScope(
        crossinline action: suspend SettingsManager.() -> Unit
    ) {
        componentScope.launch {
            settingsManager.action()
        }
    }

    @AssistedFactory
    interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            onTryGetUpdate: (Boolean) -> Unit,
            onNavigate: (Screen) -> Unit,
            isUpdateAvailable: Value<Boolean>,
            onGoBack: (() -> Unit)?,
            @Assisted("search") initialSearchQuery: String,
            @Assisted("setting") targetSetting: Setting? = null,
            categoryId: Int? = null
        ): SettingsComponent
    }
}
