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

package com.t8rin.imagetoolbox.feature.settings.data

import android.content.Context
import android.graphics.Typeface
import android.system.Os
import androidx.core.net.toFile
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.t8rin.imagetoolbox.core.data.utils.isInstalledFromPlayStore
import com.t8rin.imagetoolbox.core.data.utils.outputStream
import com.t8rin.imagetoolbox.core.data.utils.sizeOnDisk
import com.t8rin.imagetoolbox.core.domain.BACKUP_FILE_EXT
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.HashingType
import com.t8rin.imagetoolbox.core.domain.model.PerformanceClass
import com.t8rin.imagetoolbox.core.domain.model.SystemBarsVisibility
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.StorageItem
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.updateHuggingFaceHost
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggle
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.domain.utils.toHuggingFaceHostOrNull
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.FontLibrary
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
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.settings.domain.model.FlingType
import com.t8rin.imagetoolbox.core.settings.domain.model.ImageHeaderState
import com.t8rin.imagetoolbox.core.settings.domain.model.LoadingGame
import com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerTextDefaults
import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.core.settings.domain.model.OneTimeSaveLocation
import com.t8rin.imagetoolbox.core.settings.domain.model.OverscrollType
import com.t8rin.imagetoolbox.core.settings.domain.model.RawDemosaicQuality
import com.t8rin.imagetoolbox.core.settings.domain.model.RawHighlightRecovery
import com.t8rin.imagetoolbox.core.settings.domain.model.RawOutputColorSpace
import com.t8rin.imagetoolbox.core.settings.domain.model.RawWhiteBalance
import com.t8rin.imagetoolbox.core.settings.domain.model.SemanticSearchSettings
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.core.settings.domain.model.SliderType
import com.t8rin.imagetoolbox.core.settings.domain.model.SnowfallMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SwitchType
import com.t8rin.imagetoolbox.core.ui.utils.helper.DeviceInfo
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.fileSize
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryIndexScheduler
import com.t8rin.imagetoolbox.feature.settings.data.keys.ADD_IMAGETOOLBOX_METADATA
import com.t8rin.imagetoolbox.feature.settings.data.keys.ADD_ORIGINAL_NAME_TO_FILENAME
import com.t8rin.imagetoolbox.feature.settings.data.keys.ADD_PRESET_TO_FILENAME
import com.t8rin.imagetoolbox.feature.settings.data.keys.ADD_SCALE_MODE_TO_FILENAME
import com.t8rin.imagetoolbox.feature.settings.data.keys.ADD_SEQ_NUM_TO_FILENAME
import com.t8rin.imagetoolbox.feature.settings.data.keys.ADD_SIZE_TO_FILENAME
import com.t8rin.imagetoolbox.feature.settings.data.keys.ADD_TIMESTAMP_TO_FILENAME
import com.t8rin.imagetoolbox.feature.settings.data.keys.AI_ASSISTANT_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.AI_ASSISTANT_MODEL_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.AI_ASSISTANT_SETUP_COMPLETE
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALLOW_ANALYTICS
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALLOW_AUTO_PASTE
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALLOW_BETAS
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALLOW_COLLAPSING_SETTINGS_GROUPS
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALLOW_CRASHLYTICS
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALLOW_IMAGE_MONET
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALLOW_SKIP_IF_LARGER
import com.t8rin.imagetoolbox.feature.settings.data.keys.ALWAYS_CLEAR_EXIF
import com.t8rin.imagetoolbox.feature.settings.data.keys.AMOLED_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.AMOLED_MODE_EXTENDED
import com.t8rin.imagetoolbox.feature.settings.data.keys.APPLY_SPOT_HEAL_MANUALLY
import com.t8rin.imagetoolbox.feature.settings.data.keys.APP_COLOR_TUPLE
import com.t8rin.imagetoolbox.feature.settings.data.keys.APP_ICON
import com.t8rin.imagetoolbox.feature.settings.data.keys.APP_OPEN_COUNT
import com.t8rin.imagetoolbox.feature.settings.data.keys.ARCADE_GAME_ORDER
import com.t8rin.imagetoolbox.feature.settings.data.keys.ASCII_CUSTOM_GRADIENTS
import com.t8rin.imagetoolbox.feature.settings.data.keys.AUTO_CACHE_CLEAR
import com.t8rin.imagetoolbox.feature.settings.data.keys.AUTO_HDR_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.BACKGROUND_COLOR_FOR_NA_FORMATS
import com.t8rin.imagetoolbox.feature.settings.data.keys.BORDER_WIDTH
import com.t8rin.imagetoolbox.feature.settings.data.keys.CACHE_AUTO_CLEAR_INTERVAL
import com.t8rin.imagetoolbox.feature.settings.data.keys.CACHE_AUTO_CLEAR_LIMIT_BYTES
import com.t8rin.imagetoolbox.feature.settings.data.keys.CAN_ENTER_PRESETS_BY_TEXT_FIELD
import com.t8rin.imagetoolbox.feature.settings.data.keys.CENTER_ALIGN_DIALOG_BUTTONS
import com.t8rin.imagetoolbox.feature.settings.data.keys.COLOR_BLIND_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.COLOR_TUPLES
import com.t8rin.imagetoolbox.feature.settings.data.keys.CONFETTI_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.CONFETTI_HARMONIZATION_LEVEL
import com.t8rin.imagetoolbox.feature.settings.data.keys.CONFETTI_HARMONIZER
import com.t8rin.imagetoolbox.feature.settings.data.keys.CONFETTI_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.COPY_TO_CLIPBOARD_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.CROP_OVERLAY_DRAGGABLE
import com.t8rin.imagetoolbox.feature.settings.data.keys.CUSTOM_ASPECT_RATIOS
import com.t8rin.imagetoolbox.feature.settings.data.keys.CUSTOM_FONTS
import com.t8rin.imagetoolbox.feature.settings.data.keys.DEFAULT_DRAW_ALPHA
import com.t8rin.imagetoolbox.feature.settings.data.keys.DEFAULT_DRAW_COLOR
import com.t8rin.imagetoolbox.feature.settings.data.keys.DEFAULT_DRAW_LINE_WIDTH
import com.t8rin.imagetoolbox.feature.settings.data.keys.DEFAULT_DRAW_PATH_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.DEFAULT_IMAGE_FORMAT
import com.t8rin.imagetoolbox.feature.settings.data.keys.DEFAULT_QUALITY
import com.t8rin.imagetoolbox.feature.settings.data.keys.DEFAULT_RESIZE_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.DELETE_ORIGINALS_AFTER_SAVE
import com.t8rin.imagetoolbox.feature.settings.data.keys.DIALOG_POSITION
import com.t8rin.imagetoolbox.feature.settings.data.keys.DONATE_DIALOG_OPEN_COUNT
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAG_HANDLE_WIDTH
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAW_APPBAR_SHADOWS
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAW_BITMAP_BORDER
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAW_BUTTON_SHADOWS
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAW_CONTAINER_SHADOWS
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAW_FAB_SHADOWS
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAW_SLIDER_SHADOWS
import com.t8rin.imagetoolbox.feature.settings.data.keys.DRAW_SWITCH_SHADOWS
import com.t8rin.imagetoolbox.feature.settings.data.keys.DYNAMIC_COLORS
import com.t8rin.imagetoolbox.feature.settings.data.keys.EMOJI_COUNT
import com.t8rin.imagetoolbox.feature.settings.data.keys.ENABLE_BACKGROUND_COLOR_FOR_ALPHA_FORMATS
import com.t8rin.imagetoolbox.feature.settings.data.keys.ENABLE_SHEET_GESTURES
import com.t8rin.imagetoolbox.feature.settings.data.keys.ENABLE_TOOL_EXIT_CONFIRMATION
import com.t8rin.imagetoolbox.feature.settings.data.keys.EXIF_WIDGET_INITIAL_STATE
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAB_ALIGNMENT
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAST_SETTINGS_SIDE
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAVORITE_APP_ICONS
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAVORITE_ARCADE_GAMES
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAVORITE_COLORS
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAVORITE_FONTS
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAVORITE_GRADIENTS
import com.t8rin.imagetoolbox.feature.settings.data.keys.FAVORITE_SCREENS
import com.t8rin.imagetoolbox.feature.settings.data.keys.FILENAME_BEHAVIOR
import com.t8rin.imagetoolbox.feature.settings.data.keys.FILENAME_PATTERN
import com.t8rin.imagetoolbox.feature.settings.data.keys.FILENAME_PREFIX
import com.t8rin.imagetoolbox.feature.settings.data.keys.FILENAME_SUFFIX
import com.t8rin.imagetoolbox.feature.settings.data.keys.FLING_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.FLOATING_NAVIGATION_BAR
import com.t8rin.imagetoolbox.feature.settings.data.keys.FONT_ORDER
import com.t8rin.imagetoolbox.feature.settings.data.keys.FONT_PACK_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.FONT_SCALE
import com.t8rin.imagetoolbox.feature.settings.data.keys.GALLERY_COLUMNS
import com.t8rin.imagetoolbox.feature.settings.data.keys.GALLERY_DISPLAY_SETTINGS
import com.t8rin.imagetoolbox.feature.settings.data.keys.GALLERY_OCR_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.GENERATE_PREVIEWS
import com.t8rin.imagetoolbox.feature.settings.data.keys.GROUPED_SCREEN_ORDER
import com.t8rin.imagetoolbox.feature.settings.data.keys.GROUP_OPTIONS_BY_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.HELP_TIPS_BUTTON_HINT_DISMISSED
import com.t8rin.imagetoolbox.feature.settings.data.keys.HIDDEN_FOR_SHARE_SCREENS
import com.t8rin.imagetoolbox.feature.settings.data.keys.HUGGING_FACE_HOST
import com.t8rin.imagetoolbox.feature.settings.data.keys.ICON_SHAPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.IMAGE_HEADER_BLOCKED
import com.t8rin.imagetoolbox.feature.settings.data.keys.IMAGE_HEADER_POSITION
import com.t8rin.imagetoolbox.feature.settings.data.keys.IMAGE_HEADER_ZOOM_RESET_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.IMAGE_PICKER_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.IMAGE_SCALE_COLOR_SPACE
import com.t8rin.imagetoolbox.feature.settings.data.keys.IMAGE_SCALE_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.IMAGE_SMOOTHING
import com.t8rin.imagetoolbox.feature.settings.data.keys.INITIAL_OCR_CODES
import com.t8rin.imagetoolbox.feature.settings.data.keys.INITIAL_OCR_ENGINE
import com.t8rin.imagetoolbox.feature.settings.data.keys.INITIAL_OCR_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.INITIAL_PADDLE_OCR_MODEL
import com.t8rin.imagetoolbox.feature.settings.data.keys.INVERT_THEME
import com.t8rin.imagetoolbox.feature.settings.data.keys.IS_LAUNCHER_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.IS_LINK_PREVIEW_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.IS_SYSTEM_BARS_VISIBLE_BY_SWIPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.IS_TELEGRAM_GROUP_OPENED
import com.t8rin.imagetoolbox.feature.settings.data.keys.KEEP_DATE_TIME
import com.t8rin.imagetoolbox.feature.settings.data.keys.LAMA_LIMIT_RESOLUTION
import com.t8rin.imagetoolbox.feature.settings.data.keys.LAMA_THREADS
import com.t8rin.imagetoolbox.feature.settings.data.keys.LAST_CACHE_AUTO_CLEAR_TIMESTAMP_MILLIS
import com.t8rin.imagetoolbox.feature.settings.data.keys.LOADING_GAME
import com.t8rin.imagetoolbox.feature.settings.data.keys.LOCK_DRAW_ORIENTATION
import com.t8rin.imagetoolbox.feature.settings.data.keys.MAGNIFIER_DOT_COLOR
import com.t8rin.imagetoolbox.feature.settings.data.keys.MAGNIFIER_DOT_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.MAGNIFIER_DOT_SIZE
import com.t8rin.imagetoolbox.feature.settings.data.keys.MAGNIFIER_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.MAIN_SCREEN_TITLE
import com.t8rin.imagetoolbox.feature.settings.data.keys.MARKUP_LAYER_TEXT_DEFAULTS
import com.t8rin.imagetoolbox.feature.settings.data.keys.MOTION_DURATION_SCALE
import com.t8rin.imagetoolbox.feature.settings.data.keys.NIGHT_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.ONE_TIME_SAVE_LOCATIONS
import com.t8rin.imagetoolbox.feature.settings.data.keys.OPEN_EDIT_INSTEAD_OF_PREVIEW
import com.t8rin.imagetoolbox.feature.settings.data.keys.OVERSCROLL_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.PERFORMANCE_VERSION
import com.t8rin.imagetoolbox.feature.settings.data.keys.PRESETS
import com.t8rin.imagetoolbox.feature.settings.data.keys.RANDOMIZE_SEED_AFTER_SAVE
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_APPLY_ORIENTATION
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_AUTO_BRIGHTNESS
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_BRIGHTNESS
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_DEMOSAIC_QUALITY
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_EXPOSURE_COMPENSATION
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_HALF_SIZE
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_HIGHLIGHT_PRESERVATION
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_HIGHLIGHT_RECONSTRUCTION_LEVEL
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_HIGHLIGHT_RECOVERY_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_OUTPUT_COLOR_SPACE
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_USE_EMBEDDED_PREVIEW
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_WHITE_BALANCE
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_WHITE_BALANCE_BLUE
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_WHITE_BALANCE_GREEN
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_WHITE_BALANCE_RED
import com.t8rin.imagetoolbox.feature.settings.data.keys.RAW_WHITE_BALANCE_SECOND_GREEN
import com.t8rin.imagetoolbox.feature.settings.data.keys.RECENT_COLORS
import com.t8rin.imagetoolbox.feature.settings.data.keys.RECENT_GRADIENTS
import com.t8rin.imagetoolbox.feature.settings.data.keys.REMEMBER_GALLERY_DISPLAY_SETTINGS
import com.t8rin.imagetoolbox.feature.settings.data.keys.REMEMBER_IMAGE_HEADER_STATE
import com.t8rin.imagetoolbox.feature.settings.data.keys.RETURN_TO_EXTERNAL_APP_AFTER_SAVE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SAVE_FOLDER_URI
import com.t8rin.imagetoolbox.feature.settings.data.keys.SAVE_TO_ORIGINAL_FOLDER
import com.t8rin.imagetoolbox.feature.settings.data.keys.SCREENS_WITH_BRIGHTNESS_ENFORCEMENT
import com.t8rin.imagetoolbox.feature.settings.data.keys.SCREEN_ORDER
import com.t8rin.imagetoolbox.feature.settings.data.keys.SCREEN_SEARCH_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.SECURE_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SELECTED_EMOJI_INDEX
import com.t8rin.imagetoolbox.feature.settings.data.keys.SELECTED_FONT
import com.t8rin.imagetoolbox.feature.settings.data.keys.SEMANTIC_SEARCH_ENABLED
import com.t8rin.imagetoolbox.feature.settings.data.keys.SEMANTIC_SEARCH_SETTINGS
import com.t8rin.imagetoolbox.feature.settings.data.keys.SETTINGS_GROUP_VISIBILITY
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHAPES_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHAPE_BY_INTERACTION_THROTTLE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHEET_NESTED_SCROLL
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_FAVORITE_AS_LAST
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_FAVORITE_TOOLS_IN_GROUPED_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_GALLERY_FILE_EXTENSION
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_GALLERY_FILE_SIZE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_HELP_TIPS_BUTTON
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_LOADING_GAME_BUTTON
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_SETTINGS_IN_LANDSCAPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_TOOLS_HISTORY
import com.t8rin.imagetoolbox.feature.settings.data.keys.SHOW_UPDATE_DIALOG
import com.t8rin.imagetoolbox.feature.settings.data.keys.SKIP_IMAGE_PICKING
import com.t8rin.imagetoolbox.feature.settings.data.keys.SLIDER_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SNOWFALL_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SPOT_HEAL_MODE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SWITCH_TYPE
import com.t8rin.imagetoolbox.feature.settings.data.keys.SYSTEM_BARS_VISIBILITY
import com.t8rin.imagetoolbox.feature.settings.data.keys.THEME_CONTRAST_LEVEL
import com.t8rin.imagetoolbox.feature.settings.data.keys.THEME_STYLE
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_ANIMATED_EMOJIS
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_CATEGORIZED_SETTINGS
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_COMPACT_SELECTORS_LAYOUT
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_COMPACT_SETTINGS
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_EMOJI_AS_PRIMARY_COLOR
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_FORMATTED_TIMESTAMP
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_FULLSCREEN_SETTINGS
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_GALLERY_STYLE_SELECTION
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_GPU
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_OPAQUE_IMAGE_VIEWER_BACKGROUND
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_RANDOM_EMOJIS
import com.t8rin.imagetoolbox.feature.settings.data.keys.USE_THEMED_APP_ICON
import com.t8rin.imagetoolbox.feature.settings.data.keys.VIBRATION_STRENGTH
import com.t8rin.imagetoolbox.feature.settings.data.keys.WEBLATE_INFO_DIALOG_OPEN_COUNT
import com.t8rin.imagetoolbox.feature.settings.data.keys.arcadeGameOrder
import com.t8rin.imagetoolbox.feature.settings.data.keys.setDynamicColors
import com.t8rin.imagetoolbox.feature.settings.data.keys.toGradientPalettes
import com.t8rin.imagetoolbox.feature.settings.data.keys.toScreenOrder
import com.t8rin.imagetoolbox.feature.settings.data.keys.toSettingsState
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPreferences
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.inject.Inject

internal class AndroidSettingsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
    private val appBackground: AppBackgroundPreferences,
    private val shareProvider: Lazy<ShareProvider>,
    private val fileController: Lazy<FileController>,
    private val fontLibrary: Lazy<FontLibrary>,
    private val galleryIndexScheduler: Lazy<GalleryIndexScheduler>,
    private val jsonParser: JsonParser,
    dispatchersHolder: DispatchersHolder,
    appScope: AppScope,
) : DispatchersHolder by dispatchersHolder, SettingsManager {

    private val default = SettingsState.Default

    init {
        appScope.launch {
            registerAppOpen()
        }
    }

    private val currentSettings: SettingsState get() = settingsState.value

    override suspend fun toggleRawUseEmbeddedPreview() = toggle(
        key = RAW_USE_EMBEDDED_PREVIEW,
        defaultValue = default.rawDevelopSettings.useEmbeddedPreview
    )

    override suspend fun setRawWhiteBalance(whiteBalance: RawWhiteBalance) = edit {
        it[RAW_WHITE_BALANCE] = when (whiteBalance) {
            RawWhiteBalance.Camera -> 0
            RawWhiteBalance.Auto -> 1
            RawWhiteBalance.Daylight -> 2
            is RawWhiteBalance.Custom -> 3
        }
        if (whiteBalance is RawWhiteBalance.Custom) {
            it[RAW_WHITE_BALANCE_RED] = whiteBalance.redMultiplier.toPositiveRawValue()
            it[RAW_WHITE_BALANCE_GREEN] = whiteBalance.greenMultiplier.toPositiveRawValue()
            it[RAW_WHITE_BALANCE_BLUE] = whiteBalance.blueMultiplier.toPositiveRawValue()
            it[RAW_WHITE_BALANCE_SECOND_GREEN] =
                whiteBalance.secondGreenMultiplier.toPositiveRawValue()
        }
    }

    override suspend fun setRawOutputColorSpace(colorSpace: RawOutputColorSpace) = edit {
        it[RAW_OUTPUT_COLOR_SPACE] = colorSpace.ordinal
    }

    override suspend fun setRawHighlightRecovery(recovery: RawHighlightRecovery) = edit {
        it[RAW_HIGHLIGHT_RECOVERY_TYPE] = when (recovery) {
            RawHighlightRecovery.Clip -> 0
            RawHighlightRecovery.Unclip -> 1
            RawHighlightRecovery.Blend -> 2
            is RawHighlightRecovery.Reconstruct -> 3
        }
        if (recovery is RawHighlightRecovery.Reconstruct) {
            it[RAW_HIGHLIGHT_RECONSTRUCTION_LEVEL] = recovery.level.coerceIn(3, 9)
        }
    }

    override suspend fun setRawExposureCompensation(value: Float) = edit {
        it[RAW_EXPOSURE_COMPENSATION] = value
            .takeIf(Float::isFinite)
            ?.coerceIn(-2f, 3f)
            ?: default.rawDevelopSettings.exposureCompensationEv
    }

    override suspend fun setRawHighlightPreservation(value: Float) = edit {
        it[RAW_HIGHLIGHT_PRESERVATION] = value
            .takeIf(Float::isFinite)
            ?.coerceIn(0f, 1f)
            ?: default.rawDevelopSettings.highlightPreservation
    }

    override suspend fun toggleRawAutoBrightness() = toggle(
        key = RAW_AUTO_BRIGHTNESS,
        defaultValue = default.rawDevelopSettings.autoBrightness
    )

    override suspend fun setRawBrightness(value: Float) = edit {
        it[RAW_BRIGHTNESS] = value.toPositiveRawValue()
    }

    override suspend fun setRawDemosaicQuality(quality: RawDemosaicQuality) = edit {
        it[RAW_DEMOSAIC_QUALITY] = quality.ordinal
    }

    override suspend fun toggleRawHalfSize() = toggle(
        key = RAW_HALF_SIZE,
        defaultValue = default.rawDevelopSettings.halfSize
    )

    override suspend fun toggleRawApplyOrientation() = toggle(
        key = RAW_APPLY_ORIENTATION,
        defaultValue = default.rawDevelopSettings.applyOrientation
    )

    override suspend fun getSettingsState(): SettingsState = rawFlow().first()

    private val temporaryImageHeaderState = MutableStateFlow<ImageHeaderState?>(null)

    private fun rawFlow(): Flow<SettingsState> = dataStore.data.map {
        it.toSettingsState(
            default = default,
            jsonParser = jsonParser
        )
    }.combine(temporaryImageHeaderState) { settings, imageState ->
        when {
            imageState != null -> settings.copy(imageHeaderState = imageState)
            settings.rememberImageHeaderState -> settings
            else -> settings.copy(
                imageHeaderState = settings.imageHeaderState.copy(
                    position = if (settings.generatePreviews) default.imageHeaderState.position else 0,
                    isBlocked = default.imageHeaderState.isBlocked
                )
            )
        }
    }

    override val settingsState: StateFlow<SettingsState> = runBlocking {
        rawFlow()
            .runningReduce { previous, current ->
                val background = current.appBackground
                if (background.customPhoto != null && background == previous.appBackground) {
                    current.copy(appBackground = previous.appBackground)
                } else current
            }
            .onEach { updateHuggingFaceHost(it.huggingFaceHost) }
            .stateIn(appScope)
    }

    override suspend fun toggleAddSequenceNumber() = toggle(
        key = ADD_SEQ_NUM_TO_FILENAME,
        defaultValue = default.addSequenceNumber
    )

    override suspend fun toggleAddOriginalFilename() = toggle(
        key = ADD_ORIGINAL_NAME_TO_FILENAME,
        defaultValue = default.addOriginalFilename
    )

    override suspend fun setEmojisCount(count: Int) = edit {
        it[EMOJI_COUNT] = count
    }

    override suspend fun setGalleryOcrEnabled(enabled: Boolean) = edit {
        it[GALLERY_OCR_ENABLED] = enabled
    }

    override suspend fun setSemanticSearchEnabled(enabled: Boolean) = edit {
        it[SEMANTIC_SEARCH_ENABLED] = enabled
    }

    override suspend fun toggleUseGpu() = toggle(
        key = USE_GPU,
        defaultValue = default.useGpu
    )

    override suspend fun setAiAssistantEnabled(enabled: Boolean) = edit {
        it[AI_ASSISTANT_ENABLED] = enabled
        if (!enabled) it[AI_ASSISTANT_SETUP_COMPLETE] = true
    }

    override suspend fun setAiAssistantSetupComplete() = edit {
        it[AI_ASSISTANT_SETUP_COMPLETE] = true
    }

    override suspend fun setAiAssistantModel(model: AssistantModel) = edit {
        it[AI_ASSISTANT_MODEL_TYPE] = model.ordinal
    }

    override suspend fun setHuggingFaceHost(host: String) = edit {
        it[HUGGING_FACE_HOST] = host.toHuggingFaceHostOrNull() ?: return@edit
    }

    override suspend fun setGalleryColumns(value: Int) = edit {
        it[GALLERY_COLUMNS] = value.coerceIn(0, SettingsState.MaxGalleryColumns)
    }

    override suspend fun setShowGalleryFileSize(value: Boolean) = edit {
        it[SHOW_GALLERY_FILE_SIZE] = value
    }

    override suspend fun setShowGalleryFileExtension(value: Boolean) = edit {
        it[SHOW_GALLERY_FILE_EXTENSION] = value
    }

    override suspend fun setUseGalleryStyleSelection(value: Boolean) = edit {
        it[USE_GALLERY_STYLE_SELECTION] = value
    }

    override suspend fun setRememberGalleryDisplaySettings(value: Boolean) = edit {
        it[REMEMBER_GALLERY_DISPLAY_SETTINGS] = value
    }

    override suspend fun setGalleryDisplaySettings(value: String) = edit {
        if (it[REMEMBER_GALLERY_DISPLAY_SETTINGS] ?: default.rememberGalleryDisplaySettings) {
            it[GALLERY_DISPLAY_SETTINGS] = value
        }
    }

    override suspend fun setSemanticSearchSettings(value: SemanticSearchSettings) = edit {
        jsonParser.toJson(value.normalized(), SemanticSearchSettings::class.java)?.apply {
            it[SEMANTIC_SEARCH_SETTINGS] = this
        }
    }

    override suspend fun setImagePickerMode(mode: Int) = edit {
        it[IMAGE_PICKER_MODE] = mode
    }

    override suspend fun toggleAddFileSize() = toggle(
        key = ADD_SIZE_TO_FILENAME,
        defaultValue = default.addSizeInFilename
    )

    override suspend fun setEmoji(emoji: Int) = edit {
        it[SELECTED_EMOJI_INDEX] = emoji
    }

    override suspend fun setFilenamePrefix(name: String) = edit {
        it[FILENAME_PREFIX] = name
    }

    override suspend fun toggleShowUpdateDialogOnStartup() = toggle(
        key = SHOW_UPDATE_DIALOG,
        defaultValue = default.showUpdateDialogOnStartup
    )


    override val isImportingAppBackgroundPhoto = appBackground.isImportingPhoto

    override suspend fun updateAppBackground(transform: (AppBackground) -> AppBackground) =
        appBackground.update(transform)

    override suspend fun setAppBackgroundPhoto(uri: String) = appBackground.setPhoto(uri)

    override suspend fun setAppBackgroundTransparency(value: Float) =
        appBackground.setTransparency(value)

    override suspend fun setAppBackgroundBlurRadius(value: Int) = appBackground.setBlurRadius(value)

    override suspend fun setUseAppBackgroundColors(value: Boolean) =
        appBackground.setUseBackgroundColors(value)

    override suspend fun setColorTuple(colorTuple: String) = edit {
        it[APP_COLOR_TUPLE] = colorTuple
    }

    override suspend fun setPresets(newPresets: List<Int>) = edit { preferences ->
        if (newPresets.size > 3) {
            preferences[PRESETS] = newPresets
                .map { it.coerceIn(10..500) }
                .toSortedSet()
                .toList()
                .reversed()
                .joinToString("*")
        }
    }

    override suspend fun setAspectRatios(
        aspectRatios: List<DomainAspectRatio.Custom>
    ) = edit { preferences ->
        preferences[CUSTOM_ASPECT_RATIOS] = aspectRatios
            .filter {
                it.widthProportion.isFinite() && it.heightProportion.isFinite() &&
                        it.widthProportion >= 1f && it.heightProportion >= 1f
            }
            .distinctBy { it.widthProportion to it.heightProportion }
            .joinToString("*") { "${it.widthProportion}:${it.heightProportion}" }
    }

    override suspend fun toggleDynamicColors() = edit {
        it.setDynamicColors(!(it[DYNAMIC_COLORS] ?: default.isDynamicColors))
    }

    override suspend fun setBorderWidth(width: Float) = edit {
        it[BORDER_WIDTH] = if (width > 0) width else -1f
    }

    override suspend fun toggleAllowImageMonet() = toggle(
        key = ALLOW_IMAGE_MONET,
        defaultValue = default.allowChangeColorByImage
    )

    override suspend fun toggleAmoledMode() = toggle(
        key = AMOLED_MODE,
        defaultValue = default.isAmoledMode
    )

    override suspend fun setAmoledModeExtended(enabled: Boolean) = edit {
        it[AMOLED_MODE_EXTENDED] = enabled
    }

    override suspend fun setNightMode(nightMode: NightMode) = edit {
        it[NIGHT_MODE] = nightMode.ordinal
    }

    override suspend fun setSaveFolderUri(uri: String?) = edit {
        it[SAVE_FOLDER_URI] = uri ?: ""
    }

    override suspend fun setColorTuples(colorTuples: String) = edit {
        it[COLOR_TUPLES] = colorTuples
    }

    override suspend fun setAlignment(align: Int) = edit {
        it[FAB_ALIGNMENT] = align
    }

    override suspend fun setScreenOrder(data: String) = edit {
        it[SCREEN_ORDER] = data
    }

    override suspend fun reorderScreens(
        screenIds: List<Int>,
        defaultOrder: List<Int>,
        grouped: Boolean
    ) = edit { preferences ->
        val key = if (grouped) GROUPED_SCREEN_ORDER else SCREEN_ORDER
        val currentOrder = preferences[key].toScreenOrder()
        val reorderedIds = screenIds.toSet()
        val reordered = reorderedIds.iterator()

        preferences[key] =
            (currentOrder + defaultOrder + reorderedIds).distinct().joinToString("/") {
                if (it in reorderedIds) reordered.next().toString() else it.toString()
            }
    }

    override suspend fun toggleClearCacheOnLaunch() = toggle(
        key = AUTO_CACHE_CLEAR,
        defaultValue = default.clearCacheOnLaunch
    )

    override suspend fun setCacheAutoClearLimitBytes(bytes: Long) = edit {
        it[CACHE_AUTO_CLEAR_LIMIT_BYTES] = bytes.coerceAtLeast(0L)
    }

    override suspend fun setCacheAutoClearInterval(interval: CacheAutoClearInterval) = edit {
        it[CACHE_AUTO_CLEAR_INTERVAL] = interval.key
    }

    override suspend fun setLastCacheAutoClearTimestampMillis(timestampMillis: Long) = edit {
        it[LAST_CACHE_AUTO_CLEAR_TIMESTAMP_MILLIS] = timestampMillis.coerceAtLeast(0L)
    }

    override suspend fun toggleGroupOptionsByTypes() = toggle(
        key = GROUP_OPTIONS_BY_TYPE,
        defaultValue = default.groupOptionsByTypes
    )

    override suspend fun toggleShowFavoriteToolsInGroupedMode() = toggle(
        key = SHOW_FAVORITE_TOOLS_IN_GROUPED_MODE,
        defaultValue = default.showFavoriteToolsInGroupedMode
    )

    override suspend fun toggleShowFavoriteAsLast() = toggle(
        key = SHOW_FAVORITE_AS_LAST,
        defaultValue = default.showFavoriteAsLast
    )

    override suspend fun toggleFloatingNavigationBar() = toggle(
        key = FLOATING_NAVIGATION_BAR,
        defaultValue = default.useFloatingNavigationBar
    )

    override suspend fun toggleRandomizeFilename() = toggleFilenameBehavior(
        behavior = FilenameBehavior.Random()
    )

    override suspend fun createBackupFile(
        writeable: Writeable,
        fullBackup: Boolean,
        onProgress: (BackupProgress) -> Unit
    ) = withContext(ioDispatcher) {
        dataStore.data.first()
        SettingsBackup.write(
            filesDir = context.filesDir,
            output = writeable.outputStream(),
            fullBackup = fullBackup,
            onProgress = onProgress
        )
    }

    override suspend fun getFullBackupSize(): Long = withContext(ioDispatcher) {
        SettingsBackup.size(context.filesDir)
    }

    override suspend fun restoreFromBackupFile(
        backupFileUri: String,
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit,
        onProgress: (BackupProgress) -> Unit,
    ) {
        runSuspendCatching {
            withContext(ioDispatcher) {
                val directory = File.createTempFile("backup_restore_", null, context.cacheDir)
                check(directory.delete() && directory.mkdirs())
                try {
                    val preferences = checkNotNull(
                        context.contentResolver.openInputStream(backupFileUri.toUri())
                    ).use {
                        SettingsBackup.read(
                            input = it,
                            directory = directory,
                            totalBytes = backupFileUri.toUri().fileSize()
                                ?.takeIf { size -> size >= 0 },
                            onProgress = onProgress
                        )
                    }
                    SettingsBackup.restoreFiles(
                        directory = directory,
                        filesDir = context.filesDir
                    )
                    appBackground.cancelPendingPhoto()
                    dataStore.updateData { preferences }
                } finally {
                    directory.deleteRecursively()
                }
            }
        }.onFailure(onFailure).onSuccess { onSuccess() }
    }

    override suspend fun resetSettings() {
        appBackground.cancelPendingPhoto()
        SettingsBackup.reset(dataStore)
    }

    override fun createBackupFilename(): String =
        "image_toolbox_${timestamp()}.$BACKUP_FILE_EXT"

    override suspend fun setFont(font: DomainFontFamily) = edit {
        it[SELECTED_FONT] = font.asString()
    }

    override suspend fun setFontScale(scale: Float) = edit {
        it[FONT_SCALE] = scale
    }

    override suspend fun toggleAllowCrashlytics() = toggle(
        key = ALLOW_CRASHLYTICS,
        defaultValue = default.allowCollectCrashlytics
    )

    override suspend fun toggleAllowAnalytics() = toggle(
        key = ALLOW_ANALYTICS,
        defaultValue = default.allowCollectAnalytics
    )

    override suspend fun toggleAllowBetas() = toggle(
        key = ALLOW_BETAS,
        defaultValue = default.allowBetas
    )

    override suspend fun toggleDrawContainerShadows() = toggle(
        key = DRAW_CONTAINER_SHADOWS,
        defaultValue = default.drawContainerShadows
    )

    override suspend fun toggleDrawButtonShadows() = toggle(
        key = DRAW_BUTTON_SHADOWS,
        defaultValue = default.drawButtonShadows
    )

    override suspend fun toggleDrawSliderShadows() = toggle(
        key = DRAW_SLIDER_SHADOWS,
        defaultValue = default.drawSliderShadows
    )

    override suspend fun toggleDrawSwitchShadows() = toggle(
        key = DRAW_SWITCH_SHADOWS,
        defaultValue = default.drawSwitchShadows
    )

    override suspend fun toggleDrawFabShadows() = toggle(
        key = DRAW_FAB_SHADOWS,
        defaultValue = default.drawFabShadows
    )

    private suspend fun registerAppOpen() = edit {
        val v = it[APP_OPEN_COUNT] ?: default.appOpenCount
        it[APP_OPEN_COUNT] = v + 1
    }

    override suspend fun toggleLockDrawOrientation() = toggle(
        key = LOCK_DRAW_ORIENTATION,
        defaultValue = default.lockDrawOrientation
    )

    override suspend fun setThemeStyle(value: Int) = edit {
        it[THEME_STYLE] = value
    }

    override suspend fun setThemeContrast(value: Double) = edit {
        it[THEME_CONTRAST_LEVEL] = value
    }

    override suspend fun toggleInvertColors() = toggle(
        key = INVERT_THEME,
        defaultValue = default.isInvertThemeColors
    )

    override suspend fun toggleScreensSearchEnabled() = toggle(
        key = SCREEN_SEARCH_ENABLED,
        defaultValue = default.screensSearchEnabled
    )

    override suspend fun toggleHelpTipsButton() = toggle(
        key = SHOW_HELP_TIPS_BUTTON,
        defaultValue = default.showHelpTipsButton
    )

    override suspend fun dismissHelpTipsButtonHint(hideButton: Boolean) = edit {
        it[HELP_TIPS_BUTTON_HINT_DISMISSED] = true
        if (hideButton) it[SHOW_HELP_TIPS_BUTTON] = false
    }

    override suspend fun toggleDrawAppBarShadows() = toggle(
        key = DRAW_APPBAR_SHADOWS,
        defaultValue = default.drawAppBarShadows
    )

    override suspend fun setCopyToClipboardMode(
        copyToClipboardMode: CopyToClipboardMode
    ) = edit {
        it[COPY_TO_CLIPBOARD_MODE] = copyToClipboardMode.value
    }

    override suspend fun setVibrationStrength(strength: Int) = edit {
        it[VIBRATION_STRENGTH] = strength
    }

    override suspend fun toggleOverwriteFiles() = toggleFilenameBehavior(
        behavior = FilenameBehavior.Overwrite()
    )

    override suspend fun toggleSaveToOriginalFolder() = toggle(
        key = SAVE_TO_ORIGINAL_FOLDER,
        defaultValue = default.saveToOriginalFolder,
        predicate = { it.filenameBehavior !is FilenameBehavior.Overwrite }
    )

    override suspend fun toggleDeleteOriginalsAfterSave() = toggle(
        key = DELETE_ORIGINALS_AFTER_SAVE,
        defaultValue = default.deleteOriginalsAfterSave,
        predicate = { it.filenameBehavior !is FilenameBehavior.Overwrite }
    )

    override suspend fun toggleRandomizeSeedAfterSave() = toggle(
        key = RANDOMIZE_SEED_AFTER_SAVE,
        defaultValue = default.randomizeSeedAfterSave
    )

    override suspend fun setApplySpotHealManually(value: Boolean) = edit {
        it[APPLY_SPOT_HEAL_MANUALLY] = value
    }

    override suspend fun setSpotHealMode(mode: Int) = edit {
        it[SPOT_HEAL_MODE] = mode
    }

    override suspend fun setLamaThreads(value: Int) = edit {
        it[LAMA_THREADS] = value.coerceIn(0, 8)
    }

    override suspend fun setLamaLimitResolution(value: Boolean) = edit {
        it[LAMA_LIMIT_RESOLUTION] = value
    }

    override suspend fun setFilenameSuffix(name: String) = edit {
        it[FILENAME_SUFFIX] = name
    }

    override suspend fun setDefaultImageScaleMode(imageScaleMode: ImageScaleMode) = edit {
        it[IMAGE_SCALE_MODE] = imageScaleMode.value
        it[IMAGE_SCALE_COLOR_SPACE] = imageScaleMode.scaleColorSpace.ordinal
    }

    override suspend fun toggleMagnifierEnabled() = toggle(
        key = MAGNIFIER_ENABLED,
        defaultValue = default.magnifierEnabled
    )

    override suspend fun toggleMagnifierDotEnabled() = toggle(
        key = MAGNIFIER_DOT_ENABLED,
        defaultValue = default.magnifierDotEnabled
    )

    override suspend fun setMagnifierDotSize(size: Int) = edit {
        it[MAGNIFIER_DOT_SIZE] = size
    }

    override suspend fun setMagnifierDotColor(color: ColorModel) = edit {
        it[MAGNIFIER_DOT_COLOR] = color.colorInt
    }

    override suspend fun toggleCropOverlayDraggable() = toggle(
        key = CROP_OVERLAY_DRAGGABLE,
        defaultValue = default.cropOverlayDraggable
    )

    override suspend fun toggleDrawBitmapBorder() = toggle(
        key = DRAW_BITMAP_BORDER,
        defaultValue = default.drawBitmapBorder
    )

    override suspend fun toggleExifWidgetInitialState() = toggle(
        key = EXIF_WIDGET_INITIAL_STATE,
        defaultValue = default.exifWidgetInitialState
    )

    override suspend fun setInitialOCRLanguageCodes(list: List<String>) = edit {
        it[INITIAL_OCR_CODES] = list.joinToString(separator = "+")
    }

    override suspend fun getStorageItems() = listOf(
        StorageItem(
            group = StorageItem.Group.Other,
            title = context.getString(R.string.font_pack),
            size = fontPackDirectory.sizeOnDisk(),
            delete = ::deleteFontPack
        ),
        StorageItem(
            group = StorageItem.Group.Other,
            title = context.getString(R.string.app_logs),
            size = Logger.getLogsSize(),
            delete = Logger::clearLogs
        )
    )

    override suspend fun createLogsExport(): String = withContext(ioDispatcher) {
        "Start Logs Export".makeLog("SettingsManager")
        DeviceInfo.getAsString().makeLog("DeviceInfo Logs export")
        galleryIndexScheduler.get().logDiagnostics()

        val logsFile = Logger.getLogsFile().toFile()
        val settingsFile = SettingsBackup.settingsFile(context.filesDir)

        shareProvider.get().cacheData(
            writeData = { writeable ->
                writeable.outputStream().createZip { zip ->
                    zip.putEntry(
                        name = logsFile.name,
                        input = FileInputStream(logsFile)
                    )
                    zip.putEntry(
                        name = createBackupFilename(),
                        input = settingsFile.inputStream()
                    )
                }
            },
            filename = "image_toolbox_logs_${timestamp()}.zip"
        ) ?: ""
    }

    override suspend fun toggleAddPresetInfoToFilename() = toggle(
        key = ADD_PRESET_TO_FILENAME,
        defaultValue = default.addPresetInfoToFilename
    )

    override suspend fun toggleAddImageScaleModeInfoToFilename() = toggle(
        key = ADD_SCALE_MODE_TO_FILENAME,
        defaultValue = default.addImageScaleModeInfoToFilename
    )

    override suspend fun toggleAllowSkipIfLarger() = toggle(
        key = ALLOW_SKIP_IF_LARGER,
        defaultValue = default.allowSkipIfLarger
    )

    override suspend fun toggleIsScreenSelectionLauncherMode() = toggle(
        key = IS_LAUNCHER_MODE,
        defaultValue = default.isScreenSelectionLauncherMode
    )

    override suspend fun setScreensWithBrightnessEnforcement(data: List<Int>) =
        edit { preferences ->
            preferences[SCREENS_WITH_BRIGHTNESS_ENFORCEMENT] =
                data.joinToString("/") { it.toString() }
        }

    override suspend fun toggleConfettiEnabled() = toggle(
        key = CONFETTI_ENABLED,
        defaultValue = default.isConfettiEnabled
    )

    override suspend fun toggleSecureMode() = toggle(
        key = SECURE_MODE,
        defaultValue = default.isSecureMode
    )

    override suspend fun toggleUseRandomEmojis() = toggle(
        key = USE_RANDOM_EMOJIS,
        defaultValue = default.useRandomEmojis
    )

    override suspend fun toggleUseAnimatedEmojis() = toggle(
        key = USE_ANIMATED_EMOJIS,
        defaultValue = default.useAnimatedEmojis
    )

    override suspend fun setIconShape(iconShape: Int) = edit {
        it[ICON_SHAPE] = iconShape
    }

    override suspend fun setAppIcon(appIcon: AppIcon) = edit {
        it[APP_ICON] = appIcon.name
    }

    override suspend fun toggleUseThemedAppIcon() = toggle(
        key = USE_THEMED_APP_ICON,
        defaultValue = default.useThemedAppIcon
    )

    override suspend fun toggleFavoriteAppIcon(icon: AppIcon) = edit {
        it[FAVORITE_APP_ICONS] = it[FAVORITE_APP_ICONS].orEmpty().toggle(icon.name)
    }

    override suspend fun toggleUseEmojiAsPrimaryColor() = toggle(
        key = USE_EMOJI_AS_PRIMARY_COLOR,
        defaultValue = default.useEmojiAsPrimaryColor
    )

    override suspend fun setDragHandleWidth(width: Int) = edit {
        it[DRAG_HANDLE_WIDTH] = width
    }

    override suspend fun setConfettiType(type: Int) = edit {
        it[CONFETTI_TYPE] = type
    }

    override suspend fun toggleAllowAutoClipboardPaste() = toggle(
        key = ALLOW_AUTO_PASTE,
        defaultValue = default.allowAutoClipboardPaste
    )

    override suspend fun setConfettiHarmonizer(colorHarmonizer: ColorHarmonizer) = edit {
        it[CONFETTI_HARMONIZER] = colorHarmonizer.ordinal
    }

    override suspend fun setConfettiHarmonizationLevel(level: Float) = edit {
        it[CONFETTI_HARMONIZATION_LEVEL] = level
    }

    override fun previewImageHeaderPosition(position: Int) {
        val state = temporaryImageHeaderState.value ?: currentSettings.imageHeaderState
        temporaryImageHeaderState.value = state.copy(position = position)
    }

    override suspend fun setImageHeaderState(state: ImageHeaderState) {
        temporaryImageHeaderState.value = state
        edit {
            if (it[REMEMBER_IMAGE_HEADER_STATE] ?: default.rememberImageHeaderState) {
                it[IMAGE_HEADER_POSITION] = state.position.coerceIn(0, 4)
                it[IMAGE_HEADER_BLOCKED] = state.isBlocked
            }
            it[IMAGE_HEADER_ZOOM_RESET_ENABLED] = state.isZoomResetEnabled
        }
    }

    override fun resetImageHeaderState() {
        temporaryImageHeaderState.value = null
    }

    override suspend fun toggleRememberImageHeaderState() {
        toggle(
            key = REMEMBER_IMAGE_HEADER_STATE,
            defaultValue = default.rememberImageHeaderState
        )
        resetImageHeaderState()
    }

    override suspend fun toggleGeneratePreviews() = toggle(
        key = GENERATE_PREVIEWS,
        defaultValue = default.generatePreviews
    )

    override suspend fun toggleEnableSheetGestures() = toggle(
        key = ENABLE_SHEET_GESTURES,
        defaultValue = default.enableSheetGestures
    )

    override suspend fun toggleSheetNestedScroll() = toggle(
        key = SHEET_NESTED_SCROLL,
        defaultValue = default.sheetNestedScrollEnabled
    )

    override suspend fun toggleSkipImagePicking() = toggle(
        key = SKIP_IMAGE_PICKING,
        defaultValue = default.skipImagePicking
    )

    override suspend fun toggleShowSettingsInLandscape() = toggle(
        key = SHOW_SETTINGS_IN_LANDSCAPE,
        defaultValue = default.showSettingsInLandscape
    )

    override suspend fun toggleShowLoadingGameButton() = toggle(
        key = SHOW_LOADING_GAME_BUTTON,
        defaultValue = default.showLoadingGameButton
    )

    override suspend fun setLoadingGame(game: LoadingGame) = edit {
        it[LOADING_GAME] = game.preferenceValue
    }

    override suspend fun toggleFavoriteArcadeGame(game: String) = edit { preferences ->
        val favorites = preferences[FAVORITE_ARCADE_GAMES].orEmpty()
        preferences[FAVORITE_ARCADE_GAMES] = if (game in favorites) {
            favorites - game
        } else {
            favorites + game
        }
    }

    override suspend fun reorderArcadeGames(
        games: List<String>,
        defaultOrder: List<String>
    ) = edit { preferences ->
        val registered = defaultOrder.toSet()
        val reorderedGames = games.filter { it in registered }.distinct()
        val reordered = reorderedGames.iterator()
        val savedOrder = preferences.arcadeGameOrder().filter { it in registered }
        preferences[ARCADE_GAME_ORDER] = (savedOrder + defaultOrder).distinct().joinToString("/") {
            if (it in reorderedGames) reordered.next() else it
        }
    }

    override suspend fun toggleUseFullscreenSettings() = toggle(
        key = USE_FULLSCREEN_SETTINGS,
        defaultValue = default.useFullscreenSettings
    )

    override suspend fun toggleUseCategorizedSettings() = toggle(
        key = USE_CATEGORIZED_SETTINGS,
        defaultValue = default.useCategorizedSettings
    )

    override suspend fun toggleUseCompactSettings() = toggle(
        key = USE_COMPACT_SETTINGS,
        defaultValue = default.useCompactSettings
    )

    override suspend fun toggleAllowCollapsingSettingsGroups() = toggle(
        key = ALLOW_COLLAPSING_SETTINGS_GROUPS,
        defaultValue = default.allowCollapsingSettingsGroups
    )

    override suspend fun setSwitchType(type: SwitchType) = edit {
        it[SWITCH_TYPE] = type.ordinal
    }

    override suspend fun setDefaultDrawLineWidth(value: Float) = edit {
        it[DEFAULT_DRAW_LINE_WIDTH] = value
    }

    override suspend fun setDefaultDrawAlpha(value: Float) = edit {
        it[DEFAULT_DRAW_ALPHA] = value
    }

    override suspend fun setOneTimeSaveLocations(
        value: List<OneTimeSaveLocation>
    ) = edit { preferences ->
        preferences[ONE_TIME_SAVE_LOCATIONS] = value.filter {
            it.uri.isNotEmpty() && it.date != null
        }.distinctBy { it.uri }.joinToString(", ")
    }

    override suspend fun toggleRecentColor(
        color: ColorModel,
        forceExclude: Boolean,
    ) = edit { preferences ->
        val current = currentSettings.recentColors
        val newColors = if (color in current) {
            if (forceExclude) {
                current - color
            } else {
                listOf(color) + (current - color)
            }
        } else {
            listOf(color) + current
        }

        preferences[RECENT_COLORS] = newColors.take(30).map { it.colorInt.toString() }.toSet()
    }

    override suspend fun toggleFavoriteColor(
        color: ColorModel,
        forceExclude: Boolean
    ) = edit { preferences ->
        val current = currentSettings.favoriteColors
        val newColors = if (color in current) {
            if (forceExclude) {
                current - color
            } else {
                listOf(color) + (current - color)
            }
        } else {
            listOf(color) + current
        }

        preferences[FAVORITE_COLORS] = newColors.joinToString("/") { it.colorInt.toString() }
    }

    override suspend fun toggleAutoHdr() = toggle(
        key = AUTO_HDR_ENABLED,
        defaultValue = default.autoHdrEnabled
    )

    override suspend fun toggleImageSmoothing() = toggle(
        key = IMAGE_SMOOTHING,
        defaultValue = default.imageSmoothing
    )

    override suspend fun toggleUseOpaqueImageViewerBackground() = toggle(
        key = USE_OPAQUE_IMAGE_VIEWER_BACKGROUND,
        defaultValue = default.useOpaqueImageViewerBackground
    )

    override suspend fun toggleOpenEditInsteadOfPreview() = toggle(
        key = OPEN_EDIT_INSTEAD_OF_PREVIEW,
        defaultValue = default.openEditInsteadOfPreview
    )

    override suspend fun toggleCanEnterPresetsByTextField() = toggle(
        key = CAN_ENTER_PRESETS_BY_TEXT_FIELD,
        defaultValue = default.canEnterPresetsByTextField
    )

    override suspend fun adjustPerformance() = edit {
        val performanceClass = context.performanceClass

        performanceClass.makeLog("adjustPerformance")

        val performanceVersion = it[PERFORMANCE_VERSION] ?: 0

        if (performanceVersion >= TARGET_PERFORMANCE_VERSION) return@edit

        it[PERFORMANCE_VERSION] = TARGET_PERFORMANCE_VERSION

        when (performanceClass) {
            PerformanceClass.Low -> {
                it[USE_ANIMATED_EMOJIS] = false
                it[CONFETTI_ENABLED] = false
                it[DRAW_BUTTON_SHADOWS] = false
                it[DRAW_SWITCH_SHADOWS] = false
                it[DRAW_SLIDER_SHADOWS] = false
                it[DRAW_CONTAINER_SHADOWS] = false
                it[DRAW_APPBAR_SHADOWS] = false
            }

            PerformanceClass.Average -> {
                it[USE_ANIMATED_EMOJIS] = true
                it[CONFETTI_ENABLED] = true
                it[DRAW_BUTTON_SHADOWS] = false
                it[DRAW_SWITCH_SHADOWS] = true
                it[DRAW_SLIDER_SHADOWS] = false
                it[DRAW_CONTAINER_SHADOWS] = false
                it[DRAW_APPBAR_SHADOWS] = true
            }

            PerformanceClass.High -> {
                it[USE_ANIMATED_EMOJIS] = true
                it[CONFETTI_ENABLED] = true
                it[DRAW_BUTTON_SHADOWS] = true
                it[DRAW_SWITCH_SHADOWS] = true
                it[DRAW_SLIDER_SHADOWS] = true
                it[DRAW_CONTAINER_SHADOWS] = true
                it[DRAW_APPBAR_SHADOWS] = true
            }
        }
    }

    override suspend fun registerDonateDialogOpen() = edit {
        val value = it[DONATE_DIALOG_OPEN_COUNT] ?: default.donateDialogOpenCount

        if (value != -1) {
            it[DONATE_DIALOG_OPEN_COUNT] = value + 1
        }
    }

    override suspend fun setNotShowDonateDialogAgain() = edit {
        it[DONATE_DIALOG_OPEN_COUNT] = -1
    }

    override suspend fun registerWeblateInfoDialogOpen() = edit {
        val value = it[WEBLATE_INFO_DIALOG_OPEN_COUNT] ?: default.weblateInfoDialogOpenCount

        if (value != -1) {
            it[WEBLATE_INFO_DIALOG_OPEN_COUNT] = value + 1
        }
    }

    override suspend fun setNotShowWeblateInfoDialogAgain() = edit {
        it[WEBLATE_INFO_DIALOG_OPEN_COUNT] = -1
    }

    override suspend fun setColorBlindType(value: Int?) = edit {
        it[COLOR_BLIND_TYPE] = value ?: -1
    }

    override suspend fun toggleFavoriteScreen(screenId: Int) = edit {
        val current = currentSettings.favoriteScreenList
        val newScreens = if (screenId in current) {
            current - screenId
        } else {
            current + screenId
        }

        it[FAVORITE_SCREENS] = newScreens.joinToString("/")
    }

    override suspend fun toggleIsLinkPreviewEnabled() = toggle(
        key = IS_LINK_PREVIEW_ENABLED,
        defaultValue = default.isLinkPreviewEnabled
    )

    override suspend fun setDefaultDrawColor(color: ColorModel) = edit {
        it[DEFAULT_DRAW_COLOR] = color.colorInt
    }

    override suspend fun setDefaultDrawPathMode(modeOrdinal: Int) = edit {
        it[DEFAULT_DRAW_PATH_MODE] = modeOrdinal
    }

    override suspend fun toggleAddTimestampToFilename() = toggle(
        key = ADD_TIMESTAMP_TO_FILENAME,
        defaultValue = default.addTimestampToFilename
    )

    override suspend fun toggleUseFormattedFilenameTimestamp() = toggle(
        key = USE_FORMATTED_TIMESTAMP,
        defaultValue = default.useFormattedFilenameTimestamp
    )

    override suspend fun registerTelegramGroupOpen() = edit {
        it[IS_TELEGRAM_GROUP_OPENED] = true
    }

    override suspend fun setDefaultResizeType(resizeType: ResizeType) = edit { preferences ->
        preferences[DEFAULT_RESIZE_TYPE] = ResizeType.entries.indexOfFirst {
            it::class.isInstance(resizeType)
        }
    }

    override suspend fun setSystemBarsVisibility(
        systemBarsVisibility: SystemBarsVisibility
    ) = edit {
        it[SYSTEM_BARS_VISIBILITY] = systemBarsVisibility.ordinal
    }

    override suspend fun toggleIsSystemBarsVisibleBySwipe() = toggle(
        key = IS_SYSTEM_BARS_VISIBLE_BY_SWIPE,
        defaultValue = default.isSystemBarsVisibleBySwipe
    )

    override suspend fun setInitialOcrMode(mode: Int) = edit {
        it[INITIAL_OCR_MODE] = mode
    }

    override suspend fun setInitialOcrEngine(engine: Int) = edit {
        it[INITIAL_OCR_ENGINE] = engine
    }

    override suspend fun setInitialPaddleOcrModel(model: Int) = edit {
        it[INITIAL_PADDLE_OCR_MODEL] = model
    }

    override suspend fun toggleUseCompactSelectorsLayout() = toggle(
        key = USE_COMPACT_SELECTORS_LAYOUT,
        defaultValue = default.isCompactSelectorsLayout
    )

    override suspend fun setMainScreenTitle(title: String) = edit {
        it[MAIN_SCREEN_TITLE] = title
    }

    override suspend fun setSliderType(type: SliderType) = edit {
        it[SLIDER_TYPE] = type.ordinal
    }

    override suspend fun toggleIsCenterAlignDialogButtons() = toggle(
        key = CENTER_ALIGN_DIALOG_BUTTONS,
        defaultValue = default.isCenterAlignDialogButtons
    )

    override suspend fun setDialogPosition(position: DialogPosition) = edit {
        it[DIALOG_POSITION] = position.ordinal
    }

    override fun isInstalledFromPlayStore(): Boolean = context.isInstalledFromPlayStore()

    override suspend fun toggleSettingsGroupVisibility(
        key: Int,
        value: Boolean
    ) = edit { preferences ->
        preferences[SETTINGS_GROUP_VISIBILITY] =
            currentSettings.settingGroupsInitialVisibility.toMutableMap().run {
                this[key] = value
                map {
                    "${it.key}:${it.value}"
                }.toSet()
            }
    }

    override suspend fun addRecentGradient(palette: GradientPalette) = edit { preferences ->
        val current = preferences[RECENT_GRADIENTS].toGradientPalettes()
        preferences[RECENT_GRADIENTS] = (listOf(palette) + (current - palette))
            .take(30).joinToString("\n", transform = GradientPalette::toSerializedString)
    }

    override suspend fun toggleFavoriteGradient(palette: GradientPalette) = edit { preferences ->
        val current = preferences[FAVORITE_GRADIENTS].toGradientPalettes()
        val updated = if (palette in current) current - palette else listOf(palette) + current
        preferences[FAVORITE_GRADIENTS] = updated
            .joinToString("\n", transform = GradientPalette::toSerializedString)
    }

    override suspend fun clearRecentGradients() = edit { it.remove(RECENT_GRADIENTS) }

    override suspend fun updateFavoriteGradients(palettes: List<GradientPalette>) = edit {
        it[FAVORITE_GRADIENTS] = palettes.distinct()
            .joinToString("\n", transform = GradientPalette::toSerializedString)
    }

    override suspend fun clearRecentColors() = edit {
        it[RECENT_COLORS] = emptySet()
    }

    override suspend fun updateFavoriteColors(
        colors: List<ColorModel>
    ) = edit { preferences ->
        preferences[FAVORITE_COLORS] = colors.joinToString("/") { it.colorInt.toString() }
    }

    override suspend fun setBackgroundColorForNoAlphaFormats(
        color: ColorModel
    ) = edit {
        it[BACKGROUND_COLOR_FOR_NA_FORMATS] = color.colorInt
    }

    override suspend fun setFastSettingsSide(side: FastSettingsSide) = edit {
        it[FAST_SETTINGS_SIDE] = side.ordinal
    }

    override suspend fun setChecksumTypeForFilename(type: HashingType?) = toggleFilenameBehavior(
        behavior = type?.let {
            FilenameBehavior.Checksum(type)
        } ?: FilenameBehavior.None()
    )

    override suspend fun setFontOrder(order: List<String>) = edit {
        it[FONT_ORDER] = JSONArray(
            order.distinct().filterNot { key ->
                key == DomainFontFamily.System.asString()
            }
        ).toString()
    }

    override suspend fun toggleFavoriteFont(key: String) = edit {
        if (key == DomainFontFamily.System.asString()) return@edit
        it[FAVORITE_FONTS] = (it[FAVORITE_FONTS] ?: emptySet()).toggle(key)
    }

    override suspend fun setCustomFonts(fonts: List<DomainFontFamily.Custom>) = edit {
        it[CUSTOM_FONTS] = fonts.map(DomainFontFamily::asString).toSet()
    }

    override suspend fun importCustomFonts(uri: String): List<DomainFontFamily.Custom> =
        withContext(ioDispatcher) {
            val stage =
                File(context.cacheDir, "font_import_${UUID.randomUUID()}").apply { mkdirs() }
            try {
                context.contentResolver.openInputStream(uri.toUri())?.buffered()?.use { input ->
                    input.mark(4)
                    val signature = ByteArray(4)
                    input.read(signature)
                    input.reset()
                    if (signature.contentEquals(byteArrayOf(0x50, 0x4b, 3, 4))) {
                        ZipInputStream(input).use { zip ->
                            while (true) {
                                ensureActive()
                                val entry = zip.nextEntry ?: break
                                val file = File(stage, entry.name).canonicalFile
                                if (!entry.isDirectory && file.startsWith(stage.canonicalFile) &&
                                    (file.extension.lowercase() in listOf(
                                        "ttf",
                                        "otf"
                                    ) || entry.name == "manifest.json")
                                ) {
                                    file.parentFile?.mkdirs()
                                    file.outputStream().use { zip.copyTo(it) }
                                }
                                zip.closeEntry()
                            }
                        }
                    } else {
                        val name = File(uri.toUri().filename(context) ?: "font.ttf").name
                        File(stage, name).outputStream().use { input.copyTo(it) }
                    }
                } ?: return@withContext emptyList()
                val names = runCatching {
                    val entries =
                        JSONObject(File(stage, "manifest.json").readText()).getJSONArray("fonts")
                    List(entries.length()) { entries.getJSONObject(it) }.associate {
                        it.getString("file") to it.getString("name")
                    }
                }.getOrDefault(emptyMap())
                val directory = File(context.filesDir, "customFonts").apply { mkdirs() }
                val destination = File(directory, UUID.randomUUID().toString())
                val fonts = stage.walkTopDown().filter {
                    it.isFile && it.extension.lowercase() in listOf("ttf", "otf")
                }.mapNotNull { file ->
                    ensureActive()
                    val typeface = runCatching { Typeface.createFromFile(file) }.getOrNull()
                    if (typeface == null || typeface === Typeface.DEFAULT) {
                        file.delete()
                        null
                    } else {
                        val relative = file.relativeTo(stage).invariantSeparatorsPath
                        DomainFontFamily.Custom(
                            name = names[relative]
                                ?: file.nameWithoutExtension.replace("[:\\-_.,]".toRegex(), " "),
                            filePath = File(destination, relative).absolutePath
                        )
                    }
                }.toList()
                if (fonts.isNotEmpty()) {
                    Os.rename(stage.absolutePath, destination.absolutePath)
                    setCustomFonts(currentSettings.customFonts + fonts)
                }
                fonts
            } finally {
                stage.deleteRecursively()
            }
        }

    private val fontPackDirectory get() = File(context.filesDir, "fontPack")

    override suspend fun setFontPackEnabled(enabled: Boolean) {
        if (!enabled) resetDownloadedFont()
        edit { it[FONT_PACK_ENABLED] = enabled }
    }

    override suspend fun deleteFontPack() {
        resetDownloadedFont()
        fontLibrary.get().remove()
    }

    private suspend fun resetDownloadedFont() {
        val font = currentSettings.font as? DomainFontFamily.Custom ?: return
        if (fontLibrary.get().getFonts().any { it.filePath == font.filePath }) {
            setFont(DomainFontFamily.System)
        }
    }

    override suspend fun removeCustomFont(
        font: DomainFontFamily.Custom
    ) = withContext(ioDispatcher) {
        File(font.filePath).delete()

        setCustomFonts(currentSettings.customFonts - font)
        if (currentSettings.font == font) setFont(DomainFontFamily.System)
    }

    override suspend fun exportCustomFonts(uri: String): SaveResult =
        fileController.get().transferBytes(
            fromUri = createCustomFontsExport(),
            toUri = uri
        )

    override suspend fun createCustomFontsExport(): String = withContext(ioDispatcher) {
        shareProvider.get().cacheDataOrThrow(
            writeData = { writeable ->
                writeable.outputStream().createZip { zip ->
                    val manifest = JSONArray()
                    val customDirectory = File(context.filesDir, "customFonts").canonicalFile
                    currentSettings.customFonts.forEach { font ->
                        val file = File(font.filePath).canonicalFile
                        if (file.isFile) {
                            val path =
                                "custom/" + file.relativeTo(customDirectory).invariantSeparatorsPath
                            zip.putEntry(path, file.inputStream())
                            manifest.put(
                                JSONObject()
                                    .put("name", font.name)
                                    .put("file", path)
                            )
                        }
                    }
                    val packDirectory = fontPackDirectory.canonicalFile
                    fontLibrary.get().getFonts().forEach { font ->
                        val file = File(font.filePath).canonicalFile
                        if (file.isFile) {
                            val path = file.relativeTo(packDirectory).invariantSeparatorsPath
                            zip.putEntry(path, file.inputStream())
                            manifest.put(
                                JSONObject()
                                    .put("name", font.name)
                                    .put("file", path)
                                    .put("variable", font.variable)
                                    .put("category", font.category.name)
                                    .put(
                                        "coverage",
                                        JSONObject(font.coverage.mapKeys { it.key.name })
                                    )
                            )
                        }
                    }
                    zip.putEntry("manifest.json") {
                        it.write(
                            JSONObject()
                                .put("version", 1)
                                .put("fontCount", manifest.length())
                                .put("fonts", manifest)
                                .toString()
                                .toByteArray()
                        )
                    }
                }
            },
            filename = "fonts_export.zip"
        )
    }

    override suspend fun toggleEnableToolExitConfirmation() = toggle(
        key = ENABLE_TOOL_EXIT_CONFIRMATION,
        defaultValue = default.enableToolExitConfirmation
    )

    override suspend fun toggleReturnToExternalAppAfterSave() = toggle(
        key = RETURN_TO_EXTERNAL_APP_AFTER_SAVE,
        defaultValue = default.returnToExternalAppAfterSave
    )

    override suspend fun toggleCustomAsciiGradient(gradient: String) = edit {
        it[ASCII_CUSTOM_GRADIENTS] = (it[ASCII_CUSTOM_GRADIENTS] ?: emptySet()).toggle(gradient)
    }

    override suspend fun setSnowfallMode(snowfallMode: SnowfallMode) = edit {
        it[SNOWFALL_MODE] = snowfallMode.ordinal
    }

    override suspend fun setDefaultImageFormat(imageFormat: ImageFormat?) = edit {
        if (imageFormat == null) {
            it[DEFAULT_IMAGE_FORMAT] = ""
        } else {
            it[DEFAULT_IMAGE_FORMAT] = imageFormat.title
        }
    }

    override suspend fun setDefaultQuality(quality: Quality) = edit {
        jsonParser.toJson(quality, Quality::class.java)?.apply {
            it[DEFAULT_QUALITY] = this
        }
    }

    override suspend fun setMarkupLayerTextDefaults(defaults: MarkupLayerTextDefaults) = edit {
        jsonParser.toJson(defaults, MarkupLayerTextDefaults::class.java)?.apply {
            it[MARKUP_LAYER_TEXT_DEFAULTS] = this
        }
    }

    override suspend fun setShapesType(shapeType: ShapeType) = edit {
        jsonParser.toJson(shapeType, ShapeType::class.java)?.apply {
            it[SHAPES_TYPE] = this
        }
    }

    override suspend fun setShapeByInteractionThrottle(delay: Long) = edit {
        it[SHAPE_BY_INTERACTION_THROTTLE] = delay.coerceIn(0, 500)
    }

    override suspend fun setFilenamePattern(pattern: String?) = edit {
        it[FILENAME_PATTERN] = pattern.orEmpty()
    }

    override suspend fun setFlingType(type: FlingType) = edit {
        it[FLING_TYPE] = type.ordinal
    }

    override suspend fun setOverscrollType(type: OverscrollType) = edit {
        it[OVERSCROLL_TYPE] = type.name
    }

    override suspend fun setHiddenForShareScreens(data: List<Int>) = edit { preferences ->
        preferences[HIDDEN_FOR_SHARE_SCREENS] = data.joinToString("/") { it.toString() }
    }

    override suspend fun toggleKeepDateTime() = toggle(
        key = KEEP_DATE_TIME,
        defaultValue = default.keepDateTime
    )

    override suspend fun toggleAlwaysClearExif() = toggle(
        key = ALWAYS_CLEAR_EXIF,
        defaultValue = default.isAlwaysClearExif
    )

    override suspend fun toggleAddImageToolboxMetadata() = toggle(
        key = ADD_IMAGETOOLBOX_METADATA,
        defaultValue = default.addImageToolboxMetadata
    )

    override suspend fun toggleEnableBackgroundColorForAlphaFormats() = toggle(
        key = ENABLE_BACKGROUND_COLOR_FOR_ALPHA_FORMATS,
        defaultValue = default.enableBackgroundColorForAlphaFormats
    )

    override suspend fun toggleShowToolsHistory() = toggle(
        key = SHOW_TOOLS_HISTORY,
        defaultValue = default.showToolsHistory
    )

    override suspend fun setMotionDurationScale(scale: Float) = edit {
        it[MOTION_DURATION_SCALE] = scale.coerceIn(0f, 5f)
    }

    private suspend fun toggleFilenameBehavior(
        behavior: FilenameBehavior
    ) = edit {
        if (behavior is FilenameBehavior.Overwrite) {
            val canOverwrite =
                !currentSettings.deleteOriginalsAfterSave && !currentSettings.saveToOriginalFolder &&
                        (currentSettings.filenameBehavior is FilenameBehavior.Overwrite || currentSettings.filenameBehavior is FilenameBehavior.None)

            if (!canOverwrite) return@edit
        }

        val useToggle = behavior is FilenameBehavior.Checksum
                || !currentSettings.filenameBehavior::class.isInstance(behavior)

        if (useToggle) {
            it[FILENAME_BEHAVIOR] =
                jsonParser.toJson(behavior, FilenameBehavior::class.java).orEmpty()
        } else {
            it[FILENAME_BEHAVIOR] = ""
        }
    }

    private fun MutablePreferences.toggle(
        key: Preferences.Key<Boolean>,
        defaultValue: Boolean,
    ) {
        val value = this[key] ?: defaultValue
        this[key] = !value
    }

    private suspend fun toggle(
        key: Preferences.Key<Boolean>,
        defaultValue: Boolean,
        predicate: (SettingsState) -> Boolean = { true }
    ) = edit {
        if (!predicate(currentSettings)) return@edit

        it.toggle(
            key = key,
            defaultValue = defaultValue
        )
    }

    private suspend fun edit(
        transform: suspend (MutablePreferences) -> Unit
    ) {
        dataStore.edit(transform)
    }

}

private fun Float.toPositiveRawValue(): Float = takeIf {
    it.isFinite() && it > 0f
} ?: 1f

private const val TARGET_PERFORMANCE_VERSION = 2
