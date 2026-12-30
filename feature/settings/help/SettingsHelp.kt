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

package com.t8rin.imagetoolbox.feature.settings.presentation

import com.t8rin.imagetoolbox.core.resources.Book2
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AccessTime
import com.t8rin.imagetoolbox.core.resources.icons.AlignVerticalCenter
import com.t8rin.imagetoolbox.core.resources.icons.Analytics
import com.t8rin.imagetoolbox.core.resources.icons.Animation
import com.t8rin.imagetoolbox.core.resources.icons.Apps
import com.t8rin.imagetoolbox.core.resources.icons.AutoDelete
import com.t8rin.imagetoolbox.core.resources.icons.AvTimer
import com.t8rin.imagetoolbox.core.resources.icons.BatchPrediction
import com.t8rin.imagetoolbox.core.resources.icons.Beta
import com.t8rin.imagetoolbox.core.resources.icons.BlurLinear
import com.t8rin.imagetoolbox.core.resources.icons.Bookmark
import com.t8rin.imagetoolbox.core.resources.icons.BorderStyle
import com.t8rin.imagetoolbox.core.resources.icons.Brightness4
import com.t8rin.imagetoolbox.core.resources.icons.BrightnessAuto
import com.t8rin.imagetoolbox.core.resources.icons.BrightnessHigh
import com.t8rin.imagetoolbox.core.resources.icons.BrushColor
import com.t8rin.imagetoolbox.core.resources.icons.BugReport
import com.t8rin.imagetoolbox.core.resources.icons.Casino
import com.t8rin.imagetoolbox.core.resources.icons.Category
import com.t8rin.imagetoolbox.core.resources.icons.Celebration
import com.t8rin.imagetoolbox.core.resources.icons.ContentPasteGo
import com.t8rin.imagetoolbox.core.resources.icons.Contrast
import com.t8rin.imagetoolbox.core.resources.icons.Cool
import com.t8rin.imagetoolbox.core.resources.icons.Crashlytics
import com.t8rin.imagetoolbox.core.resources.icons.DataSaverOff
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.DeleteSweep
import com.t8rin.imagetoolbox.core.resources.icons.Description
import com.t8rin.imagetoolbox.core.resources.icons.Difference
import com.t8rin.imagetoolbox.core.resources.icons.DonutLarge
import com.t8rin.imagetoolbox.core.resources.icons.DoorBack
import com.t8rin.imagetoolbox.core.resources.icons.DownloadFile
import com.t8rin.imagetoolbox.core.resources.icons.DragHandle
import com.t8rin.imagetoolbox.core.resources.icons.EditAlt
import com.t8rin.imagetoolbox.core.resources.icons.Emergency
import com.t8rin.imagetoolbox.core.resources.icons.EmojiMultiple
import com.t8rin.imagetoolbox.core.resources.icons.Exercise
import com.t8rin.imagetoolbox.core.resources.icons.ExpansionCard
import com.t8rin.imagetoolbox.core.resources.icons.FabCorner
import com.t8rin.imagetoolbox.core.resources.icons.FileReplace
import com.t8rin.imagetoolbox.core.resources.icons.FilterFrames
import com.t8rin.imagetoolbox.core.resources.icons.FinanceMode
import com.t8rin.imagetoolbox.core.resources.icons.FitScreen
import com.t8rin.imagetoolbox.core.resources.icons.FolderOpen
import com.t8rin.imagetoolbox.core.resources.icons.FolderSpecial
import com.t8rin.imagetoolbox.core.resources.icons.FontFamily
import com.t8rin.imagetoolbox.core.resources.icons.FormatColorFill
import com.t8rin.imagetoolbox.core.resources.icons.FormatLineSpacing
import com.t8rin.imagetoolbox.core.resources.icons.FormatParagraph
import com.t8rin.imagetoolbox.core.resources.icons.FormatShapes
import com.t8rin.imagetoolbox.core.resources.icons.Forum
import com.t8rin.imagetoolbox.core.resources.icons.Fullscreen
import com.t8rin.imagetoolbox.core.resources.icons.FullscreenExit
import com.t8rin.imagetoolbox.core.resources.icons.Gamepad
import com.t8rin.imagetoolbox.core.resources.icons.Github
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.resources.icons.HandshakeAlt
import com.t8rin.imagetoolbox.core.resources.icons.HashTag
import com.t8rin.imagetoolbox.core.resources.icons.HdrOn
import com.t8rin.imagetoolbox.core.resources.icons.Highlight
import com.t8rin.imagetoolbox.core.resources.icons.History
import com.t8rin.imagetoolbox.core.resources.icons.HomeAndGarden
import com.t8rin.imagetoolbox.core.resources.icons.HorizontalSplit
import com.t8rin.imagetoolbox.core.resources.icons.Huggingface
import com.t8rin.imagetoolbox.core.resources.icons.Image
import com.t8rin.imagetoolbox.core.resources.icons.ImageSearch
import com.t8rin.imagetoolbox.core.resources.icons.ImagesMode
import com.t8rin.imagetoolbox.core.resources.icons.Info
import com.t8rin.imagetoolbox.core.resources.icons.KeyboardArrowDown
import com.t8rin.imagetoolbox.core.resources.icons.LabelPercent
import com.t8rin.imagetoolbox.core.resources.icons.Language
import com.t8rin.imagetoolbox.core.resources.icons.LastPage
import com.t8rin.imagetoolbox.core.resources.icons.LayersSearchOutline
import com.t8rin.imagetoolbox.core.resources.icons.License
import com.t8rin.imagetoolbox.core.resources.icons.LightMode
import com.t8rin.imagetoolbox.core.resources.icons.Lightbulb
import com.t8rin.imagetoolbox.core.resources.icons.LineWeight
import com.t8rin.imagetoolbox.core.resources.icons.Link
import com.t8rin.imagetoolbox.core.resources.icons.LocationSearching
import com.t8rin.imagetoolbox.core.resources.icons.Memory
import com.t8rin.imagetoolbox.core.resources.icons.MobileLandscape
import com.t8rin.imagetoolbox.core.resources.icons.MobileRotateLock
import com.t8rin.imagetoolbox.core.resources.icons.MobileShare
import com.t8rin.imagetoolbox.core.resources.icons.MotionMode
import com.t8rin.imagetoolbox.core.resources.icons.MotionPlay
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.resources.icons.NextPlan
import com.t8rin.imagetoolbox.core.resources.icons.Numeric
import com.t8rin.imagetoolbox.core.resources.icons.Opacity
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.PaletteBox
import com.t8rin.imagetoolbox.core.resources.icons.Percent
import com.t8rin.imagetoolbox.core.resources.icons.PhotoSizeSelectSmall
import com.t8rin.imagetoolbox.core.resources.icons.PictureInPictureCenter
import com.t8rin.imagetoolbox.core.resources.icons.Place
import com.t8rin.imagetoolbox.core.resources.icons.Png
import com.t8rin.imagetoolbox.core.resources.icons.Prefix
import com.t8rin.imagetoolbox.core.resources.icons.Preview
import com.t8rin.imagetoolbox.core.resources.icons.PushPin
import com.t8rin.imagetoolbox.core.resources.icons.QualityHigh
import com.t8rin.imagetoolbox.core.resources.icons.ReleaseAlert
import com.t8rin.imagetoolbox.core.resources.icons.RestartAlt
import com.t8rin.imagetoolbox.core.resources.icons.RoundedCorner
import com.t8rin.imagetoolbox.core.resources.icons.Routine
import com.t8rin.imagetoolbox.core.resources.icons.RssFeed
import com.t8rin.imagetoolbox.core.resources.icons.SaveAs
import com.t8rin.imagetoolbox.core.resources.icons.SaveConfirm
import com.t8rin.imagetoolbox.core.resources.icons.ScaleUnbalanced
import com.t8rin.imagetoolbox.core.resources.icons.ScreenRotationAlt
import com.t8rin.imagetoolbox.core.resources.icons.Security
import com.t8rin.imagetoolbox.core.resources.icons.SettingsTimelapse
import com.t8rin.imagetoolbox.core.resources.icons.Shadow
import com.t8rin.imagetoolbox.core.resources.icons.ShareOff
import com.t8rin.imagetoolbox.core.resources.icons.ShineDiamond
import com.t8rin.imagetoolbox.core.resources.icons.SkipNext
import com.t8rin.imagetoolbox.core.resources.icons.Slider
import com.t8rin.imagetoolbox.core.resources.icons.Snowflake
import com.t8rin.imagetoolbox.core.resources.icons.Speed
import com.t8rin.imagetoolbox.core.resources.icons.StackGroup
import com.t8rin.imagetoolbox.core.resources.icons.StadiaController
import com.t8rin.imagetoolbox.core.resources.icons.Suffix
import com.t8rin.imagetoolbox.core.resources.icons.SwipeDown
import com.t8rin.imagetoolbox.core.resources.icons.SwipeVertical
import com.t8rin.imagetoolbox.core.resources.icons.Symbol
import com.t8rin.imagetoolbox.core.resources.icons.SyncArrowDown
import com.t8rin.imagetoolbox.core.resources.icons.Telegram
import com.t8rin.imagetoolbox.core.resources.icons.TelevisionAmbientLight
import com.t8rin.imagetoolbox.core.resources.icons.TextFields
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.resources.icons.TextSticky
import com.t8rin.imagetoolbox.core.resources.icons.Texture
import com.t8rin.imagetoolbox.core.resources.icons.Thermostat
import com.t8rin.imagetoolbox.core.resources.icons.TiltArrowDown
import com.t8rin.imagetoolbox.core.resources.icons.Timelapse
import com.t8rin.imagetoolbox.core.resources.icons.Timer
import com.t8rin.imagetoolbox.core.resources.icons.Title
import com.t8rin.imagetoolbox.core.resources.icons.ToggleOff
import com.t8rin.imagetoolbox.core.resources.icons.ToggleOn
import com.t8rin.imagetoolbox.core.resources.icons.TouchApp
import com.t8rin.imagetoolbox.core.resources.icons.Translate
import com.t8rin.imagetoolbox.core.resources.icons.UploadFile
import com.t8rin.imagetoolbox.core.resources.icons.Verified
import com.t8rin.imagetoolbox.core.resources.icons.ViewColumn
import com.t8rin.imagetoolbox.core.resources.icons.ViewComfy
import com.t8rin.imagetoolbox.core.resources.icons.Visibility
import com.t8rin.imagetoolbox.core.resources.icons.VolunteerActivism
import com.t8rin.imagetoolbox.core.resources.icons.VotingChip
import com.t8rin.imagetoolbox.core.resources.icons.WaterDrop
import com.t8rin.imagetoolbox.core.resources.icons.WrapText
import com.t8rin.imagetoolbox.core.resources.icons.ZoomIn
import com.t8rin.imagetoolbox.core.settings.presentation.model.Setting
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpCategory
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpContributor
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpPage
import com.t8rin.imagetoolbox.core.ui.utils.help.HelpTip
import com.t8rin.imagetoolbox.core.ui.utils.help.tip

internal object SettingsHelp : HelpContributor {

    override fun tips() = listOf(
        tip(
            order = 5,
            id = "cache-cleanup",
            title = R.string.cache_auto_clear_limit,
            subtitle = R.string.help_tip_cache_cleanup_subtitle,
            icon = Icons.Outlined.Speed,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.CacheAutoClearLimit),
            description = R.string.help_tip_cache_cleanup_description,
            steps = listOf(
                R.string.help_tip_cache_cleanup_step_1,
                R.string.help_tip_cache_cleanup_step_2,
                R.string.help_tip_cache_cleanup_step_3
            )
        ),
        tip(
            order = 6,
            id = "settings-navigation",
            title = R.string.help_tip_settings_navigation_title,
            subtitle = R.string.help_tip_settings_navigation_subtitle,
            icon = Icons.Outlined.Category,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.UseCategorizedSettings),
            pageTitle = R.string.help_tip_settings_navigation_page_title,
            description = R.string.help_tip_settings_navigation_description,
            steps = listOf(
                R.string.help_tip_settings_navigation_step_1,
                R.string.help_tip_settings_navigation_step_2,
                R.string.help_tip_settings_navigation_step_3
            )
        ),
        tip(
            order = 7,
            id = "setting-compact-settings",
            title = R.string.compact_settings,
            subtitle = R.string.compact_settings_sub,
            icon = Icons.Outlined.StackGroup,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.UseCompactSettings),
            steps = listOf(R.string.help_tip_setting_compact_settings_step)
        ),
        tip(
            order = 8,
            id = "settings-panels",
            title = R.string.help_tip_settings_panels_title,
            subtitle = R.string.help_tip_settings_panels_subtitle,
            icon = Icons.Rounded.Fullscreen,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.UseFullscreenSettings),
            pageTitle = R.string.help_tip_settings_panels_page_title,
            description = R.string.help_tip_settings_panels_description,
            steps = listOf(
                R.string.help_tip_settings_panels_step_1,
                R.string.help_tip_settings_panels_step_2,
                R.string.help_tip_settings_panels_step_3
            )
        ),
        tip(
            order = 9,
            id = "theme-customization",
            title = R.string.help_tip_theme_customization_title,
            subtitle = R.string.help_tip_theme_customization_subtitle,
            icon = Icons.Outlined.PaletteBox,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ColorScheme),
            pageTitle = R.string.help_tip_theme_customization_page_title,
            description = R.string.help_tip_theme_customization_description,
            steps = listOf(
                R.string.help_tip_theme_customization_step_1,
                R.string.help_tip_theme_customization_step_2,
                R.string.help_tip_theme_customization_step_3
            )
        ),
        tip(
            order = 10,
            id = "setting-app-themes",
            title = R.string.app_themes,
            subtitle = R.string.app_themes_sub,
            icon = Icons.Outlined.PaletteBox,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AppThemes),
            description = R.string.help_tip_setting_app_themes_description,
            steps = listOf(
                R.string.help_tip_setting_app_themes_step_1,
                R.string.help_tip_setting_app_themes_step_2,
                R.string.help_tip_setting_app_themes_step_3
            )
        ),
        tip(
            order = 11,
            id = "setting-app-background",
            title = R.string.app_background,
            subtitle = R.string.app_background_sub,
            icon = Icons.Outlined.Texture,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AppBackground),
            description = R.string.help_tip_setting_app_background_description,
            steps = listOf(
                R.string.help_tip_setting_app_background_step_1,
                R.string.help_tip_setting_app_background_step_2
            )
        ),
        tip(
            order = 12,
            id = "interface-typography",
            title = R.string.help_tip_interface_typography_title,
            subtitle = R.string.help_tip_interface_typography_subtitle,
            icon = Icons.Rounded.FontFamily,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ChangeFont),
            pageTitle = R.string.help_tip_interface_typography_page_title,
            description = R.string.help_tip_interface_typography_description,
            steps = listOf(
                R.string.help_tip_interface_typography_step_1,
                R.string.help_tip_interface_typography_step_2,
                R.string.help_tip_interface_typography_step_3
            )
        ),
        tip(
            order = 13,
            id = "interface-motion",
            title = R.string.help_tip_interface_motion_title,
            subtitle = R.string.help_tip_interface_motion_subtitle,
            icon = Icons.Outlined.MotionPlay,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.MotionDurationScale),
            pageTitle = R.string.help_tip_interface_motion_page_title,
            description = R.string.help_tip_interface_motion_description,
            steps = listOf(
                R.string.help_tip_interface_motion_step_1,
                R.string.help_tip_interface_motion_step_2,
                R.string.help_tip_interface_motion_step_3
            )
        ),
        tip(
            order = 14,
            id = "settings-group-visibility",
            title = R.string.help_tip_settings_group_visibility_title,
            subtitle = R.string.help_tip_settings_group_visibility_subtitle,
            icon = Icons.Rounded.KeyboardArrowDown,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AllowCollapsingSettingsGroups),
            pageTitle = R.string.help_tip_settings_group_visibility_page_title,
            description = R.string.help_tip_settings_group_visibility_description,
            steps = listOf(
                R.string.help_tip_settings_group_visibility_step_1,
                R.string.help_tip_settings_group_visibility_step_2,
                R.string.help_tip_settings_group_visibility_step_3
            )
        ),
        tip(
            order = 21,
            id = "default-values",
            title = R.string.help_tip_default_values_title,
            subtitle = R.string.help_tip_default_values_subtitle,
            icon = Icons.Outlined.Png,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultImageFormat),
            pageTitle = R.string.help_tip_default_values_page_title,
            description = R.string.help_tip_default_values_description,
            steps = listOf(
                R.string.help_tip_default_values_step_1,
                R.string.help_tip_default_values_step_2,
                R.string.help_tip_default_values_step_3
            )
        ),
        tip(
            order = 22,
            id = "picker-launcher",
            title = R.string.help_tip_picker_launcher_title,
            subtitle = R.string.help_tip_picker_launcher_subtitle,
            icon = Icons.Outlined.Apps,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.EnableLauncherMode),
            pageTitle = R.string.help_tip_picker_launcher_page_title,
            description = R.string.help_tip_picker_launcher_description,
            steps = listOf(
                R.string.help_tip_picker_launcher_step_1,
                R.string.help_tip_picker_launcher_step_2,
                R.string.help_tip_picker_launcher_step_3
            )
        ),
        tip(
            order = 23,
            id = "image-source",
            title = R.string.help_tip_image_source_title,
            subtitle = R.string.help_tip_image_source_subtitle,
            icon = Icons.Rounded.ImageSearch,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.ImagePickerMode),
            pageTitle = R.string.help_tip_image_source_page_title,
            description = R.string.help_tip_image_source_description,
            steps = listOf(
                R.string.help_tip_image_source_step_1,
                R.string.help_tip_image_source_step_2,
                R.string.help_tip_image_source_step_3
            )
        ),
        HelpTip(
            order = 24,
            id = "gallery-search",
            title = R.string.help_tip_gallery_search_title,
            subtitle = R.string.help_tip_gallery_search_subtitle,
            icon = Icons.Outlined.ImageSearch,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.SemanticSearch),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_gallery_search_page_title,
                    description = R.string.help_tip_gallery_search_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_step_1,
                        R.string.help_tip_gallery_search_step_2,
                        R.string.help_tip_gallery_search_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_page_2_title,
                    description = R.string.help_tip_gallery_search_query_types,
                    steps = listOf(
                        R.string.help_tip_gallery_search_page_2_step_1,
                        R.string.help_tip_gallery_search_page_2_step_2,
                        R.string.help_tip_gallery_search_page_2_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_image_title,
                    description = R.string.help_tip_gallery_search_image_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_image_step_1,
                        R.string.help_tip_gallery_search_image_step_2,
                        R.string.help_tip_gallery_search_image_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_custom_title,
                    description = R.string.help_tip_gallery_search_custom_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_custom_step_1,
                        R.string.help_tip_gallery_search_custom_step_2,
                        R.string.help_tip_gallery_search_custom_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_people_title,
                    description = R.string.help_tip_gallery_search_people_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_people_step_1,
                        R.string.help_tip_gallery_people_threshold,
                        R.string.help_tip_gallery_search_people_step_2,
                        R.string.help_tip_gallery_search_people_step_3,
                        R.string.help_tip_gallery_search_people_step_4,
                        R.string.help_tip_gallery_search_people_step_5
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_accuracy_title,
                    description = R.string.help_tip_gallery_search_accuracy_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_accuracy_step_1,
                        R.string.help_tip_gallery_search_accuracy_step_2,
                        R.string.help_tip_gallery_search_accuracy_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_page_3_title,
                    description = R.string.help_tip_gallery_search_page_3_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_index_progress,
                        R.string.help_tip_gallery_search_page_3_step_2,
                        R.string.help_tip_gallery_search_resume_index
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_page_4_title,
                    description = R.string.help_tip_gallery_search_page_4_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_page_4_step_1,
                        R.string.help_tip_gallery_search_page_4_step_2,
                        R.string.help_tip_gallery_search_page_4_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_gallery_search_page_5_title,
                    description = R.string.help_tip_gallery_search_page_5_description,
                    steps = listOf(
                        R.string.help_tip_gallery_search_page_5_step_1,
                        R.string.help_tip_gallery_search_page_5_step_2,
                        R.string.help_tip_gallery_search_page_5_step_3
                    )
                )
            )
        ),
        tip(
            order = 25,
            id = "gallery-text-search",
            title = R.string.gallery_ocr,
            subtitle = R.string.gallery_ocr_sub,
            icon = Icons.Outlined.TextSearch,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.GalleryOcr),
            steps = listOf(
                R.string.help_tip_gallery_ocr_setup,
                R.string.help_tip_gallery_ocr_query,
                R.string.help_tip_gallery_ocr_progress,
                R.string.help_tip_gallery_ocr_assistant
            )
        ),
        tip(
            order = 26,
            id = "setting-gallery-style-selection",
            title = R.string.gallery_style_selection,
            subtitle = R.string.gallery_style_selection_sub,
            icon = Icons.Outlined.ImageSearch,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.UseGalleryStyleSelection),
            steps = listOf(R.string.help_tip_gallery_style_selection)
        ),
        tip(
            order = 27,
            id = "setting-remember-gallery-display-settings",
            title = R.string.remember_gallery_display_settings,
            subtitle = R.string.remember_gallery_display_settings_sub,
            icon = Icons.Outlined.ImagesMode,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.RememberGalleryDisplaySettings),
            description = R.string.help_tip_setting_remember_gallery_display_settings_description,
            steps = listOf(
                R.string.help_tip_setting_remember_gallery_display_settings_step_1,
                R.string.help_tip_setting_remember_gallery_display_settings_step_2
            )
        ),
        tip(
            order = 28,
            id = "skip-file-picking",
            title = R.string.help_tip_skip_file_picking_title,
            subtitle = R.string.help_tip_skip_file_picking_subtitle,
            icon = Icons.Outlined.SkipNext,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.SkipFilePicking),
            pageTitle = R.string.help_tip_skip_file_picking_page_title,
            description = R.string.help_tip_skip_file_picking_description,
            steps = listOf(
                R.string.help_tip_skip_file_picking_step_1,
                R.string.help_tip_skip_file_picking_step_2,
                R.string.help_tip_skip_file_picking_step_3
            )
        ),
        tip(
            order = 30,
            id = "setting-games-while-waiting",
            title = R.string.show_loading_game_button,
            subtitle = R.string.show_loading_game_button_sub,
            icon = Icons.Outlined.StadiaController,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowLoadingGameButton),
            steps = listOf(
                R.string.help_tip_loading_games,
                R.string.help_tip_loading_game_choice
            )
        ),
        tip(
            order = 31,
            id = "open-edit-directly",
            title = R.string.help_tip_open_edit_directly_title,
            subtitle = R.string.help_tip_open_edit_directly_subtitle,
            icon = Icons.Rounded.EditAlt,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.OpenEditInsteadOfPreview),
            pageTitle = R.string.help_tip_open_edit_directly_page_title,
            description = R.string.help_tip_open_edit_directly_description,
            steps = listOf(
                R.string.help_tip_open_edit_directly_step_1,
                R.string.help_tip_open_edit_directly_step_2,
                R.string.help_tip_open_edit_directly_step_3
            )
        ),
        tip(
            order = 32,
            id = "favorites-share-tools",
            title = R.string.help_tip_favorites_share_tools_title,
            subtitle = R.string.help_tip_favorites_share_tools_subtitle,
            icon = Icons.Outlined.ShareOff,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.ToolsHiddenForShare),
            pageTitle = R.string.help_tip_favorites_share_tools_page_title,
            description = R.string.help_tip_favorites_share_tools_description,
            steps = listOf(
                R.string.help_tip_favorites_share_tools_step_1,
                R.string.help_tip_favorites_share_tools_step_2,
                R.string.help_tip_favorites_share_tools_step_3,
                R.string.help_tip_favorites_reorder
            )
        ),
        tip(
            order = 33,
            id = "tool-arrangement",
            title = R.string.help_tip_tool_arrangement_title,
            subtitle = R.string.help_tip_tool_arrangement_subtitle,
            icon = Icons.Rounded.FormatLineSpacing,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.ScreenOrder),
            pageTitle = R.string.help_tip_tool_arrangement_page_title,
            description = R.string.help_tip_tool_arrangement_main_screen,
            steps = listOf(
                R.string.help_tip_tool_arrangement_drag,
                R.string.help_tip_tool_arrangement_settings,
                R.string.help_tip_tool_arrangement_step_3
            )
        ),
        tip(
            order = 34,
            id = "backup-restore-settings",
            title = R.string.help_tip_backup_restore_settings_title,
            subtitle = R.string.help_tip_backup_restore_settings_subtitle,
            icon = Icons.Outlined.UploadFile,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.Backup),
            pageTitle = R.string.help_tip_backup_restore_settings_page_title,
            description = R.string.help_tip_backup_restore_settings_description,
            steps = listOf(
                R.string.help_tip_backup_restore_settings_step_1,
                R.string.help_tip_backup_restore_settings_step_2,
                R.string.help_tip_backup_restore_settings_step_3
            )
        ),
        tip(
            order = 35,
            id = "preset-text-entry",
            title = R.string.help_tip_preset_text_entry_title,
            subtitle = R.string.help_tip_preset_text_entry_subtitle,
            icon = Icons.Rounded.WrapText,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.CanEnterPresetsByTextField),
            pageTitle = R.string.help_tip_preset_text_entry_page_title,
            description = R.string.help_tip_preset_text_entry_description,
            steps = listOf(
                R.string.help_tip_preset_text_entry_step_1,
                R.string.help_tip_preset_text_entry_step_2,
                R.string.help_tip_preset_text_entry_step_3
            )
        ),
        tip(
            order = 40,
            id = "resize-type",
            title = R.string.help_tip_resize_type_title,
            subtitle = R.string.help_tip_resize_type_subtitle,
            icon = Icons.Outlined.PhotoSizeSelectSmall,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultResizeType),
            pageTitle = R.string.help_tip_resize_type_page_title,
            description = R.string.help_tip_resize_type_description,
            steps = listOf(
                R.string.help_tip_resize_type_step_1,
                R.string.help_tip_resize_type_step_2,
                R.string.help_tip_resize_type_step_3,
                R.string.help_tip_resize_type_canvas,
                R.string.help_tip_resize_flexible_sides
            )
        ),
        tip(
            order = 41,
            id = "image-scale-mode",
            title = R.string.help_tip_image_scale_mode_title,
            subtitle = R.string.help_tip_image_scale_mode_subtitle,
            icon = Icons.Outlined.FitScreen,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultScaleMode),
            pageTitle = R.string.help_tip_image_scale_mode_page_title,
            description = R.string.help_tip_image_scale_mode_description,
            steps = listOf(
                R.string.help_tip_image_scale_mode_step_1,
                R.string.help_tip_image_scale_mode_step_2,
                R.string.help_tip_image_scale_mode_step_3
            )
        ),
        tip(
            order = 42,
            id = "scale-color-space",
            title = R.string.help_tip_scale_color_space_title,
            subtitle = R.string.help_tip_scale_color_space_subtitle,
            icon = Icons.Outlined.Palette,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultColorSpace),
            pageTitle = R.string.help_tip_scale_color_space_page_title,
            description = R.string.help_tip_scale_color_space_description,
            steps = listOf(
                R.string.help_tip_scale_color_space_step_1,
                R.string.help_tip_scale_color_space_step_2,
                R.string.help_tip_scale_color_space_step_3
            )
        ),
        HelpTip(
            order = 53,
            id = "raw-development",
            title = R.string.help_tip_raw_development_title,
            subtitle = R.string.help_tip_raw_development_subtitle,
            icon = Icons.Outlined.Thermostat,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawWhiteBalance),
            pages = listOf(
                HelpPage(
                    title = R.string.help_tip_raw_development_page_title,
                    description = R.string.help_tip_raw_development_description,
                    steps = listOf(
                        R.string.help_tip_raw_development_step_1,
                        R.string.help_tip_raw_development_dng,
                        R.string.help_tip_raw_development_step_2,
                        R.string.help_tip_raw_development_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_raw_development_page_2_title,
                    description = R.string.help_tip_raw_development_page_2_description,
                    steps = listOf(
                        R.string.help_tip_raw_development_page_2_step_1,
                        R.string.help_tip_raw_development_page_2_step_2,
                        R.string.help_tip_raw_development_page_2_step_3
                    )
                ),
                HelpPage(
                    title = R.string.help_tip_raw_development_page_3_title,
                    description = R.string.help_tip_raw_development_page_3_description,
                    steps = listOf(
                        R.string.help_tip_raw_development_page_3_step_1,
                        R.string.help_tip_raw_development_page_3_step_2,
                        R.string.help_tip_raw_development_page_3_step_3
                    )
                )
            )
        ),
        tip(
            order = 61,
            id = "draw-defaults",
            title = R.string.help_tip_draw_defaults_title,
            subtitle = R.string.help_tip_draw_defaults_subtitle,
            icon = Icons.Rounded.LineWeight,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultDrawLineWidth),
            pageTitle = R.string.help_tip_draw_defaults_page_title,
            description = R.string.help_tip_draw_defaults_description,
            steps = listOf(
                R.string.help_tip_draw_defaults_step_1,
                R.string.help_tip_draw_defaults_step_2,
                R.string.help_tip_draw_defaults_step_3
            )
        ),
        tip(
            order = 72,
            id = "automatic-exif-cleanup",
            title = R.string.help_tip_automatic_exif_cleanup_title,
            subtitle = R.string.help_tip_automatic_exif_cleanup_subtitle,
            icon = Icons.Outlined.DeleteSweep,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AlwaysClearExif),
            pageTitle = R.string.help_tip_automatic_exif_cleanup_page_title,
            description = R.string.help_tip_automatic_exif_cleanup_description,
            steps = listOf(
                R.string.help_tip_automatic_exif_cleanup_step_1,
                R.string.help_tip_automatic_exif_cleanup_step_2,
                R.string.help_tip_automatic_exif_cleanup_step_3
            )
        ),
        tip(
            order = 74,
            id = "filename-collision-safety",
            title = R.string.help_tip_filename_collision_safety_title,
            subtitle = R.string.help_tip_filename_collision_safety_subtitle,
            icon = Icons.Outlined.Description,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.FilenamePattern),
            pageTitle = R.string.help_tip_filename_collision_safety_page_title,
            description = R.string.help_tip_filename_collision_safety_description,
            steps = listOf(
                R.string.help_tip_filename_collision_safety_step_1,
                R.string.help_tip_filename_collision_safety_step_2,
                R.string.help_tip_filename_collision_safety_step_3
            )
        ),
        tip(
            order = 75,
            id = "overwrite-files",
            title = R.string.help_tip_overwrite_files_title,
            subtitle = R.string.help_tip_overwrite_files_subtitle,
            icon = Icons.Outlined.FileReplace,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.OverwriteFiles),
            pageTitle = R.string.help_tip_overwrite_files_page_title,
            description = R.string.help_tip_overwrite_files_description,
            steps = listOf(
                R.string.help_tip_overwrite_files_step_1,
                R.string.help_tip_overwrite_files_step_2,
                R.string.help_tip_overwrite_files_step_3
            )
        ),
        tip(
            order = 76,
            id = "filename-patterns",
            title = R.string.help_tip_filename_patterns_title,
            subtitle = R.string.help_tip_filename_patterns_subtitle,
            icon = Icons.Outlined.Description,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.FilenamePattern),
            pageTitle = R.string.help_tip_filename_patterns_page_title,
            description = R.string.help_tip_filename_patterns_description,
            steps = listOf(
                R.string.help_tip_filename_patterns_step_1,
                R.string.help_tip_filename_patterns_step_2,
                R.string.help_tip_filename_patterns_step_3
            )
        ),
        tip(
            order = 77,
            id = "save-location",
            title = R.string.help_tip_save_location_title,
            subtitle = R.string.help_tip_save_location_subtitle,
            icon = Icons.Outlined.FolderSpecial,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.SavingFolder),
            pageTitle = R.string.help_tip_save_location_page_title,
            description = R.string.help_tip_save_location_description,
            steps = listOf(
                R.string.help_tip_save_location_step_1,
                R.string.help_tip_save_location_step_2,
                R.string.help_tip_save_location_step_3
            )
        ),
        tip(
            order = 79,
            id = "save-original-folder",
            title = R.string.help_tip_save_original_folder_title,
            subtitle = R.string.help_tip_save_original_folder_subtitle,
            icon = Icons.Outlined.FolderOpen,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.SaveToOriginalFolder),
            pageTitle = R.string.help_tip_save_original_folder_page_title,
            description = R.string.help_tip_save_original_folder_description,
            steps = listOf(
                R.string.help_tip_save_original_folder_step_1,
                R.string.help_tip_save_original_folder_step_2,
                R.string.help_tip_save_original_folder_step_3,
                R.string.help_tip_save_original_folder_subfolders
            )
        ),
        tip(
            order = 80,
            id = "one-time-save-location",
            title = R.string.help_tip_one_time_save_location_title,
            subtitle = R.string.help_tip_one_time_save_location_subtitle,
            icon = Icons.Rounded.LocationSearching,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.OneTimeSaveLocation),
            pageTitle = R.string.help_tip_one_time_save_location_page_title,
            description = R.string.help_tip_one_time_save_location_description,
            steps = listOf(
                R.string.help_tip_one_time_save_location_step_1,
                R.string.help_tip_one_time_save_location_step_2,
                R.string.help_tip_one_time_save_location_step_3
            )
        ),
        tip(
            order = 81,
            id = "skip-larger-outputs",
            title = R.string.help_tip_skip_larger_outputs_title,
            subtitle = R.string.help_tip_skip_larger_outputs_subtitle,
            icon = Icons.Outlined.NextPlan,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AllowSkipIfLarger),
            pageTitle = R.string.help_tip_skip_larger_outputs_page_title,
            description = R.string.help_tip_skip_larger_outputs_description,
            steps = listOf(
                R.string.help_tip_skip_larger_outputs_step_1,
                R.string.help_tip_skip_larger_outputs_step_2,
                R.string.help_tip_skip_larger_outputs_step_3
            )
        ),
        tip(
            order = 108,
            id = "clipboard-and-links",
            title = R.string.help_tip_clipboard_and_links_title,
            subtitle = R.string.help_tip_clipboard_and_links_subtitle,
            icon = Icons.Rounded.ContentPasteGo,
            category = HelpCategory.TextAndData,
            deepLink = SettingsScreen(targetSetting = Setting.AllowAutoClipboardPaste),
            pageTitle = R.string.help_tip_clipboard_and_links_page_title,
            description = R.string.help_tip_clipboard_and_links_description,
            steps = listOf(
                R.string.help_tip_clipboard_and_links_step_1,
                R.string.help_tip_clipboard_and_links_step_2,
                R.string.help_tip_clipboard_and_links_step_3
            )
        ),
        tip(
            order = 109,
            id = "clipboard-privacy",
            title = R.string.help_tip_clipboard_privacy_title,
            subtitle = R.string.help_tip_clipboard_privacy_subtitle,
            icon = Icons.Outlined.PushPin,
            category = HelpCategory.TextAndData,
            deepLink = SettingsScreen(targetSetting = Setting.AutoPinClipboard),
            pageTitle = R.string.help_tip_clipboard_privacy_page_title,
            description = R.string.help_tip_clipboard_privacy_description,
            steps = listOf(
                R.string.help_tip_clipboard_privacy_step_1,
                R.string.help_tip_clipboard_privacy_step_2,
                R.string.help_tip_clipboard_privacy_step_3
            )
        ),
        tip(
            order = 116,
            id = "color-accessibility",
            title = R.string.help_tip_color_accessibility_title,
            subtitle = R.string.help_tip_color_accessibility_subtitle,
            icon = Icons.Outlined.Visibility,
            category = HelpCategory.ColorTools,
            deepLink = SettingsScreen(targetSetting = Setting.ColorBlindScheme),
            pageTitle = R.string.help_tip_color_accessibility_page_title,
            description = R.string.help_tip_color_accessibility_description,
            steps = listOf(
                R.string.help_tip_color_accessibility_step_1,
                R.string.help_tip_color_accessibility_step_2,
                R.string.help_tip_color_accessibility_step_3
            )
        ),
        tip(
            order = 117,
            id = "alpha-background-color",
            title = R.string.help_tip_alpha_background_color_title,
            subtitle = R.string.help_tip_alpha_background_color_subtitle,
            icon = Icons.Outlined.Gradient,
            category = HelpCategory.ColorTools,
            deepLink = SettingsScreen(targetSetting = Setting.EnableBackgroundColorForAlphaFormats),
            pageTitle = R.string.help_tip_alpha_background_color_page_title,
            description = R.string.help_tip_alpha_background_color_description,
            steps = listOf(
                R.string.help_tip_alpha_background_color_step_1,
                R.string.help_tip_alpha_background_color_step_2,
                R.string.help_tip_alpha_background_color_step_3
            )
        ),
        tip(
            order = 119,
            id = "setting-hugging-face-host",
            title = R.string.hugging_face_host,
            subtitle = R.string.help_tip_setting_hugging_face_host_description,
            icon = Icons.Rounded.Huggingface,
            category = HelpCategory.AiTools,
            deepLink = SettingsScreen(targetSetting = Setting.HuggingFaceHost),
            steps = listOf(
                R.string.help_tip_setting_hugging_face_host_step_1,
                R.string.help_tip_setting_hugging_face_host_step_2
            )
        ),
        tip(
            order = 184,
            id = "cache-and-previews",
            title = R.string.help_tip_cache_and_previews_title,
            subtitle = R.string.help_tip_cache_and_previews_subtitle,
            icon = Icons.Outlined.Preview,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.GeneratePreviews),
            pageTitle = R.string.help_tip_cache_and_previews_page_title,
            description = R.string.help_tip_cache_and_previews_description,
            steps = listOf(
                R.string.help_tip_cache_and_previews_step_1,
                R.string.help_tip_cache_and_previews_step_2,
                R.string.help_tip_cache_and_previews_step_3
            )
        ),
        tip(
            order = 185,
            id = "screen-behavior",
            title = R.string.help_tip_screen_behavior_title,
            subtitle = R.string.help_tip_screen_behavior_subtitle,
            icon = Icons.Rounded.Security,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.SecureMode),
            pageTitle = R.string.help_tip_screen_behavior_page_title,
            description = R.string.help_tip_screen_behavior_description,
            steps = listOf(
                R.string.help_tip_screen_behavior_step_1,
                R.string.help_tip_screen_behavior_step_2,
                R.string.help_tip_screen_behavior_step_3
            )
        ),
        tip(
            order = 186,
            id = "compact-controls",
            title = R.string.help_tip_compact_controls_title,
            subtitle = R.string.help_tip_compact_controls_subtitle,
            icon = Icons.Rounded.FullscreenExit,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.UseCompactSelectors),
            pageTitle = R.string.help_tip_compact_controls_page_title,
            description = R.string.help_tip_compact_controls_description,
            steps = listOf(
                R.string.help_tip_compact_controls_step_1,
                R.string.help_tip_compact_controls_step_2,
                R.string.help_tip_compact_controls_step_3
            )
        ),
        tip(
            order = 189,
            id = "exit-confirmation",
            title = R.string.help_tip_exit_confirmation_title,
            subtitle = R.string.help_tip_exit_confirmation_subtitle,
            icon = Icons.Outlined.SaveConfirm,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.EnableToolExitConfirmation),
            pageTitle = R.string.help_tip_exit_confirmation_page_title,
            description = R.string.help_tip_exit_confirmation_description,
            steps = listOf(
                R.string.help_tip_exit_confirmation_step_1,
                R.string.help_tip_exit_confirmation_step_2,
                R.string.help_tip_exit_confirmation_step_3
            )
        ),
        tip(
            order = 245,
            id = "setting-author",
            title = R.string.app_developer,
            subtitle = R.string.app_developer_nick,
            icon = Icons.Outlined.Forum,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.Author),
            description = R.string.help_tip_setting_author_description,
            steps = listOf(
                R.string.help_tip_setting_author_step_1,
                R.string.help_tip_setting_author_step_2
            )
        ),
        tip(
            order = 246,
            id = "setting-send-logs",
            title = R.string.send_logs,
            subtitle = R.string.send_logs_sub,
            icon = Icons.Outlined.MobileShare,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.SendLogs),
            description = R.string.help_tip_setting_send_logs_description,
            steps = listOf(
                R.string.help_tip_setting_send_logs_step_1,
                R.string.help_tip_setting_send_logs_step_2
            )
        ),
        tip(
            order = 247,
            id = "setting-donate",
            title = R.string.donation,
            subtitle = R.string.donation_sub,
            icon = Icons.Outlined.VolunteerActivism,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.Donate),
            description = R.string.help_tip_setting_donate_description,
            steps = listOf(
                R.string.help_tip_setting_donate_step_1,
                R.string.help_tip_setting_donate_step_2
            )
        ),
        tip(
            order = 248,
            id = "setting-dynamic-colors",
            title = R.string.dynamic_colors,
            subtitle = R.string.dynamic_colors_sub,
            icon = Icons.Rounded.FormatColorFill,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.DynamicColors),
            description = R.string.help_tip_setting_dynamic_colors_description,
            steps = listOf(
                R.string.help_tip_setting_dynamic_colors_step_1,
                R.string.help_tip_setting_dynamic_colors_step_2
            )
        ),
        tip(
            order = 249,
            id = "setting-amoled-mode",
            title = R.string.amoled_mode,
            subtitle = R.string.amoled_mode_sub,
            icon = Icons.Outlined.Brightness4,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AmoledMode),
            description = R.string.help_tip_setting_amoled_mode_description,
            steps = listOf(
                R.string.help_tip_setting_amoled_mode_step_1,
                R.string.help_tip_setting_amoled_mode_step_2,
                R.string.help_tip_setting_amoled_extended
            )
        ),
        tip(
            order = 250,
            id = "setting-icon-shape",
            title = R.string.icon_shape,
            subtitle = R.string.icon_shape_sub,
            icon = Icons.Outlined.FormatShapes,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.IconShape),
            description = R.string.help_tip_setting_icon_shape_description,
            steps = listOf(
                R.string.help_tip_setting_icon_shape_step_1,
                R.string.help_tip_setting_icon_shape_step_2
            )
        ),
        tip(
            order = 251,
            id = "setting-app-icon",
            title = R.string.app_icon,
            subtitle = R.string.help_tip_setting_app_icon_description,
            icon = Icons.Outlined.HomeAndGarden,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AppIcon),
            steps = listOf(
                R.string.help_tip_setting_app_icon_step_1,
                R.string.help_tip_setting_app_icon_step_2
            )
        ),
        tip(
            order = 252,
            id = "setting-allow-image-monet",
            title = R.string.allow_image_monet,
            subtitle = R.string.allow_image_monet_sub,
            icon = Icons.Outlined.WaterDrop,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AllowImageMonet),
            description = R.string.help_tip_setting_allow_image_monet_description,
            steps = listOf(
                R.string.help_tip_setting_allow_image_monet_step_1,
                R.string.help_tip_setting_allow_image_monet_step_2
            )
        ),
        tip(
            order = 253,
            id = "setting-border-thickness",
            title = R.string.border_thickness,
            subtitle = R.string.help_tip_setting_border_thickness_description,
            icon = Icons.Rounded.BorderStyle,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.BorderThickness),
            steps = listOf(
                R.string.help_tip_setting_border_thickness_step_1,
                R.string.help_tip_setting_border_thickness_step_2
            )
        ),
        tip(
            order = 254,
            id = "setting-main-screen-title",
            title = R.string.main_screen_title,
            subtitle = R.string.help_tip_setting_main_screen_title_description,
            icon = Icons.Rounded.Title,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.MainScreenTitle),
            steps = listOf(
                R.string.help_tip_setting_main_screen_title_step_1,
                R.string.help_tip_setting_main_screen_title_step_2
            )
        ),
        tip(
            order = 255,
            id = "setting-switch-type",
            title = R.string.switch_type,
            subtitle = R.string.help_tip_setting_switch_type_description,
            icon = Icons.Outlined.ToggleOn,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SwitchType),
            steps = listOf(
                R.string.help_tip_setting_switch_type_step_1,
                R.string.help_tip_setting_switch_type_step_2
            )
        ),
        tip(
            order = 256,
            id = "setting-slider-type",
            title = R.string.slider_type,
            subtitle = R.string.help_tip_setting_slider_type_description,
            icon = Icons.Rounded.Slider,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SliderType),
            steps = listOf(
                R.string.help_tip_setting_slider_type_step_1,
                R.string.help_tip_setting_slider_type_step_2
            )
        ),
        tip(
            order = 257,
            id = "setting-shape-type",
            title = R.string.shapes_type,
            subtitle = R.string.help_tip_setting_shape_type_description,
            icon = Icons.Rounded.RoundedCorner,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShapeType),
            steps = listOf(
                R.string.help_tip_setting_shape_type_step_1,
                R.string.help_tip_setting_shape_type_step_2
            )
        ),
        tip(
            order = 258,
            id = "setting-corners-size",
            title = R.string.corners_size,
            subtitle = R.string.help_tip_setting_corners_size_description,
            icon = Icons.Rounded.Percent,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.CornersSize),
            steps = listOf(
                R.string.help_tip_setting_corners_size_step_1,
                R.string.help_tip_setting_corners_size_step_2
            )
        ),
        tip(
            order = 259,
            id = "setting-shape-by-interaction-throttle",
            title = R.string.shape_by_interaction_throttle,
            subtitle = R.string.help_tip_setting_shape_by_interaction_throttle_description,
            icon = Icons.Outlined.Timelapse,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShapeByInteractionThrottle),
            steps = listOf(
                R.string.help_tip_setting_shape_by_interaction_throttle_step_1,
                R.string.help_tip_setting_shape_by_interaction_throttle_step_2
            )
        ),
        tip(
            order = 260,
            id = "setting-fling-type",
            title = R.string.fling_type,
            subtitle = R.string.help_tip_setting_fling_type_description,
            icon = Icons.Rounded.Animation,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FlingType),
            steps = listOf(
                R.string.help_tip_setting_fling_type_step_1,
                R.string.help_tip_setting_fling_type_step_2
            )
        ),
        tip(
            order = 261,
            id = "setting-overscroll-type",
            title = R.string.overscroll_type,
            subtitle = R.string.help_tip_setting_overscroll_type_description,
            icon = Icons.Outlined.SwipeVertical,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.OverscrollType),
            steps = listOf(
                R.string.help_tip_setting_overscroll_type_step_1,
                R.string.help_tip_setting_overscroll_type_step_2
            )
        ),
        tip(
            order = 262,
            id = "setting-floating-navigation-bar",
            title = R.string.floating_navigation_bar,
            subtitle = R.string.floating_navigation_bar_sub,
            icon = Icons.Outlined.VotingChip,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FloatingNavigationBar),
            steps = listOf(R.string.help_tip_setting_floating_navigation_bar_step)
        ),
        tip(
            order = 263,
            id = "setting-drag-handle-width",
            title = R.string.drag_handle_width,
            subtitle = R.string.help_tip_setting_drag_handle_width_description,
            icon = Icons.Rounded.DragHandle,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.DragHandleWidth),
            steps = listOf(
                R.string.help_tip_setting_drag_handle_width_step_1,
                R.string.help_tip_setting_drag_handle_width_step_2
            )
        ),
        tip(
            order = 264,
            id = "setting-dialog-position",
            title = R.string.dialog_position,
            subtitle = R.string.dialog_position_sub,
            icon = Icons.Outlined.Place,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.DialogPosition),
            description = R.string.help_tip_setting_dialog_position_description,
            steps = listOf(
                R.string.help_tip_setting_dialog_position_step_1,
                R.string.help_tip_setting_dialog_position_step_2
            )
        ),
        tip(
            order = 265,
            id = "setting-center-align-dialog-buttons",
            title = R.string.center_align_dialog_buttons,
            subtitle = R.string.center_align_dialog_buttons_sub,
            icon = Icons.Outlined.PictureInPictureCenter,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.CenterAlignDialogButtons),
            description = R.string.help_tip_setting_center_align_dialog_buttons_description,
            steps = listOf(
                R.string.help_tip_setting_center_align_dialog_buttons_step_1,
                R.string.help_tip_setting_center_align_dialog_buttons_step_2
            )
        ),
        tip(
            order = 266,
            id = "setting-fab-alignment",
            title = R.string.fab_alignment,
            subtitle = R.string.help_tip_setting_fab_alignment_description,
            icon = Icons.Rounded.AlignVerticalCenter,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FabAlignment),
            steps = listOf(
                R.string.help_tip_setting_fab_alignment_step_1,
                R.string.help_tip_setting_fab_alignment_step_2
            )
        ),
        tip(
            order = 267,
            id = "setting-night-mode",
            title = R.string.night_mode,
            subtitle = R.string.help_tip_setting_night_mode_description,
            icon = Icons.Rounded.Routine,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.NightMode),
            steps = listOf(
                R.string.help_tip_setting_night_mode_step_1,
                R.string.help_tip_setting_night_mode_step_2
            )
        ),
        tip(
            order = 268,
            id = "setting-container-shadows",
            title = R.string.containers_shadow,
            subtitle = R.string.containers_shadow_sub,
            icon = Icons.Outlined.ViewComfy,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ContainerShadows),
            description = R.string.help_tip_setting_container_shadows_description,
            steps = listOf(
                R.string.help_tip_setting_container_shadows_step_1,
                R.string.help_tip_setting_container_shadows_step_2
            )
        ),
        tip(
            order = 269,
            id = "setting-app-bar-shadows",
            title = R.string.app_bars_shadow,
            subtitle = R.string.app_bars_shadow_sub,
            icon = Icons.Rounded.HorizontalSplit,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AppBarShadows),
            description = R.string.help_tip_setting_app_bar_shadows_description,
            steps = listOf(
                R.string.help_tip_setting_app_bar_shadows_step_1,
                R.string.help_tip_setting_app_bar_shadows_step_2
            )
        ),
        tip(
            order = 270,
            id = "setting-button-shadows",
            title = R.string.buttons_shadow,
            subtitle = R.string.buttons_shadow_sub,
            icon = Icons.Outlined.Gamepad,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ButtonShadows),
            description = R.string.help_tip_setting_button_shadows_description,
            steps = listOf(
                R.string.help_tip_setting_button_shadows_step_1,
                R.string.help_tip_setting_button_shadows_step_2
            )
        ),
        tip(
            order = 271,
            id = "setting-f-a-b-shadows",
            title = R.string.fabs_shadow,
            subtitle = R.string.fabs_shadow_sub,
            icon = Icons.Outlined.FabCorner,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FABShadows),
            description = R.string.help_tip_setting_f_a_b_shadows_description,
            steps = listOf(
                R.string.help_tip_setting_f_a_b_shadows_step_1,
                R.string.help_tip_setting_f_a_b_shadows_step_2
            )
        ),
        tip(
            order = 272,
            id = "setting-switch-shadows",
            title = R.string.switches_shadow,
            subtitle = R.string.switches_shadow_sub,
            icon = Icons.Outlined.ToggleOff,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SwitchShadows),
            description = R.string.help_tip_setting_switch_shadows_description,
            steps = listOf(
                R.string.help_tip_setting_switch_shadows_step_1,
                R.string.help_tip_setting_switch_shadows_step_2
            )
        ),
        tip(
            order = 273,
            id = "setting-slider-shadows",
            title = R.string.sliders_shadow,
            subtitle = R.string.sliders_shadow_sub,
            icon = Icons.Rounded.Slider,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SliderShadows),
            description = R.string.help_tip_setting_slider_shadows_description,
            steps = listOf(
                R.string.help_tip_setting_slider_shadows_step_1,
                R.string.help_tip_setting_slider_shadows_step_2
            )
        ),
        tip(
            order = 274,
            id = "setting-change-language",
            title = R.string.language,
            subtitle = R.string.help_tip_setting_change_language_description,
            icon = Icons.Rounded.Language,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ChangeLanguage),
            steps = listOf(
                R.string.help_tip_setting_change_language_step_1,
                R.string.help_tip_setting_change_language_step_2
            )
        ),
        tip(
            order = 275,
            id = "setting-font-scale",
            title = R.string.font_scale,
            subtitle = R.string.help_tip_setting_font_scale_description,
            icon = Icons.Rounded.TextFields,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FontScale),
            steps = listOf(
                R.string.help_tip_setting_font_scale_step_1,
                R.string.help_tip_setting_font_scale_step_2
            )
        ),
        tip(
            order = 276,
            id = "setting-show-tools-history",
            title = R.string.show_recent_tools,
            subtitle = R.string.show_recent_tools_sub,
            icon = Icons.Rounded.History,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowToolsHistory),
            description = R.string.help_tip_setting_show_tools_history_description,
            steps = listOf(
                R.string.help_tip_setting_show_tools_history_step_1,
                R.string.help_tip_setting_show_tools_history_step_2
            )
        ),
        tip(
            order = 277,
            id = "setting-screen-search",
            title = R.string.search_option,
            subtitle = R.string.search_option_sub,
            icon = Icons.Outlined.LayersSearchOutline,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ScreenSearch),
            description = R.string.help_tip_setting_screen_search_description,
            steps = listOf(
                R.string.help_tip_setting_screen_search_step_1,
                R.string.help_tip_setting_screen_search_step_2
            )
        ),
        tip(
            order = 278,
            id = "setting-show-help-tips-button",
            title = R.string.show_help_tips_button,
            subtitle = R.string.show_help_tips_button_sub,
            icon = Icons.Outlined.Lightbulb,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowHelpTipsButton),
            description = R.string.help_tip_setting_show_help_tips_button_description,
            steps = listOf(
                R.string.help_tip_setting_show_help_tips_button_step_1,
                R.string.help_tip_setting_show_help_tips_button_step_2
            )
        ),
        tip(
            order = 279,
            id = "setting-group-options",
            title = R.string.group_tools_by_type,
            subtitle = R.string.group_tools_by_type_sub,
            icon = Icons.Outlined.BatchPrediction,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.GroupOptions),
            description = R.string.help_tip_setting_group_options_description,
            steps = listOf(
                R.string.help_tip_setting_group_options_step_1,
                R.string.help_tip_setting_group_options_step_2
            )
        ),
        tip(
            order = 280,
            id = "setting-favorite-tools-in-grouped-mode",
            title = R.string.favorite_tools_in_grouped_mode,
            subtitle = R.string.favorite_tools_in_grouped_mode_sub,
            icon = Icons.Outlined.Bookmark,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FavoriteToolsInGroupedMode),
            description = R.string.help_tip_setting_favorite_tools_in_grouped_mode_description,
            steps = listOf(
                R.string.help_tip_setting_favorite_tools_in_grouped_mode_step_1,
                R.string.help_tip_setting_favorite_tools_in_grouped_mode_step_2
            )
        ),
        tip(
            order = 281,
            id = "setting-show-favorite-as-last",
            title = R.string.show_favorite_as_last,
            subtitle = R.string.show_favorite_as_last_sub,
            icon = Icons.Outlined.LastPage,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowFavoriteAsLast),
            description = R.string.help_tip_setting_show_favorite_as_last_description,
            steps = listOf(
                R.string.help_tip_setting_show_favorite_as_last_step_1,
                R.string.help_tip_setting_show_favorite_as_last_step_2
            )
        ),
        tip(
            order = 282,
            id = "setting-presets",
            title = R.string.presets,
            subtitle = R.string.presets_sub,
            icon = Icons.Rounded.HashTag,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.Presets),
            description = R.string.help_tip_setting_presets_description,
            steps = listOf(
                R.string.help_tip_setting_presets_step_1,
                R.string.help_tip_setting_presets_step_2
            )
        ),
        tip(
            order = 283,
            id = "setting-default-quality",
            title = R.string.quality,
            subtitle = R.string.help_tip_setting_default_quality_description,
            icon = Icons.Outlined.ShineDiamond,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultQuality),
            steps = listOf(
                R.string.help_tip_setting_default_quality_step_1,
                R.string.help_tip_setting_default_quality_step_2
            )
        ),
        tip(
            order = 284,
            id = "setting-markup-layer-text-defaults",
            title = R.string.markup_layers,
            subtitle = R.string.markup_layer_text_defaults_sub,
            icon = Icons.Outlined.TextSticky,
            category = HelpCategory.CreativeTools,
            deepLink = SettingsScreen(targetSetting = Setting.MarkupLayerTextDefaults),
            description = R.string.help_tip_setting_markup_layer_text_defaults_description,
            steps = listOf(
                R.string.help_tip_setting_markup_layer_text_defaults_step_1,
                R.string.help_tip_setting_markup_layer_text_defaults_step_2
            )
        ),
        tip(
            order = 285,
            id = "setting-lock-draw-orientation",
            title = R.string.lock_draw_orientation,
            subtitle = R.string.lock_draw_orientation_sub,
            icon = Icons.Outlined.MobileRotateLock,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.LockDrawOrientation),
            description = R.string.help_tip_setting_lock_draw_orientation_description,
            steps = listOf(
                R.string.help_tip_setting_lock_draw_orientation_step_1,
                R.string.help_tip_setting_lock_draw_orientation_step_2
            )
        ),
        tip(
            order = 286,
            id = "setting-default-draw-color",
            title = R.string.default_draw_color,
            subtitle = R.string.help_tip_setting_default_draw_color_description,
            icon = Icons.Outlined.BrushColor,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultDrawColor),
            steps = listOf(
                R.string.help_tip_setting_default_draw_color_step_1,
                R.string.help_tip_setting_default_draw_color_step_2
            )
        ),
        tip(
            order = 287,
            id = "setting-default-draw-alpha",
            title = R.string.default_paint_alpha,
            subtitle = R.string.help_tip_setting_default_draw_alpha_description,
            icon = Icons.Rounded.Opacity,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultDrawAlpha),
            steps = listOf(R.string.help_tip_setting_default_draw_alpha_step)
        ),
        tip(
            order = 288,
            id = "setting-default-draw-path-mode",
            title = R.string.default_draw_path_mode,
            subtitle = R.string.help_tip_setting_default_draw_path_mode_description,
            icon = Icons.Outlined.TouchApp,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DefaultDrawPathMode),
            steps = listOf(
                R.string.help_tip_setting_default_draw_path_mode_step_1,
                R.string.help_tip_setting_default_draw_path_mode_step_2
            )
        ),
        tip(
            order = 289,
            id = "setting-magnifier",
            title = R.string.magnifier,
            subtitle = R.string.magnifier_sub,
            icon = Icons.Outlined.ZoomIn,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.Magnifier),
            description = R.string.help_tip_setting_magnifier_description,
            steps = listOf(
                R.string.help_tip_setting_magnifier_step_1,
                R.string.help_tip_setting_magnifier_step_2
            )
        ),
        tip(
            order = 290,
            id = "setting-magnifier-dot",
            title = R.string.magnifier_dot,
            subtitle = R.string.magnifier_dot_sub,
            icon = Icons.Outlined.ZoomIn,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.MagnifierDot),
            description = R.string.help_tip_setting_magnifier_dot_description,
            steps = listOf(
                R.string.help_tip_setting_magnifier_dot_step_1,
                R.string.help_tip_setting_magnifier_dot_step_2
            )
        ),
        tip(
            order = 291,
            id = "setting-opaque-image-viewer-background",
            title = R.string.opaque_image_viewer_background,
            subtitle = R.string.opaque_image_viewer_background_sub,
            icon = Icons.Outlined.Preview,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.OpaqueImageViewerBackground),
            steps = listOf(
                R.string.help_tip_setting_opaque_viewer_step_1,
                R.string.help_tip_setting_opaque_viewer_step_2
            )
        ),
        tip(
            order = 292,
            id = "setting-draw-bitmap-border",
            title = R.string.draw_bitmap_border,
            subtitle = R.string.draw_bitmap_border_sub,
            icon = Icons.Outlined.FilterFrames,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.DrawBitmapBorder),
            description = R.string.help_tip_setting_draw_bitmap_border_description,
            steps = listOf(
                R.string.help_tip_setting_draw_bitmap_border_step_1,
                R.string.help_tip_setting_draw_bitmap_border_step_2
            )
        ),
        tip(
            order = 293,
            id = "setting-exif-widget-initial-state",
            title = R.string.force_exif_widget_initial_value,
            subtitle = R.string.force_exif_widget_initial_value_sub,
            icon = Icons.Rounded.DataSaverOff,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.ExifWidgetInitialState),
            description = R.string.help_tip_setting_exif_widget_initial_state_description,
            steps = listOf(
                R.string.help_tip_setting_exif_widget_initial_state_step_1,
                R.string.help_tip_setting_exif_widget_initial_state_step_2
            )
        ),
        tip(
            order = 294,
            id = "setting-keep-date-time",
            title = R.string.keep_date_time,
            subtitle = R.string.keep_date_time_sub,
            icon = Icons.Outlined.AccessTime,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.KeepDateTime),
            description = R.string.help_tip_setting_keep_date_time_description,
            steps = listOf(
                R.string.help_tip_setting_keep_date_time_step_1,
                R.string.help_tip_setting_keep_date_time_step_2
            )
        ),
        tip(
            order = 295,
            id = "setting-add-image-toolbox-metadata",
            title = R.string.add_imagetoolbox_metadata,
            subtitle = R.string.add_imagetoolbox_metadata_sub,
            icon = Icons.Outlined.Info,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AddImageToolboxMetadata),
            description = R.string.help_tip_setting_add_image_toolbox_metadata_description,
            steps = listOf(
                R.string.help_tip_setting_add_image_toolbox_metadata_step_1,
                R.string.help_tip_setting_add_image_toolbox_metadata_step_2
            )
        ),
        tip(
            order = 296,
            id = "setting-delete-originals-after-save",
            title = R.string.delete_originals_after_save,
            subtitle = R.string.delete_originals_after_save_sub,
            icon = Icons.Outlined.Delete,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.DeleteOriginalsAfterSave),
            description = R.string.help_tip_setting_delete_originals_after_save_description,
            steps = listOf(
                R.string.help_tip_setting_delete_originals_after_save_step_1,
                R.string.help_tip_setting_delete_originals_after_save_step_2
            )
        ),
        tip(
            order = 297,
            id = "setting-filename-prefix",
            title = R.string.prefix,
            subtitle = R.string.help_tip_setting_filename_prefix_description,
            icon = Icons.Filled.Prefix,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.FilenamePrefix),
            steps = listOf(
                R.string.help_tip_setting_filename_prefix_step_1,
                R.string.help_tip_setting_filename_prefix_step_2
            )
        ),
        tip(
            order = 298,
            id = "setting-filename-suffix",
            title = R.string.suffix,
            subtitle = R.string.help_tip_setting_filename_suffix_description,
            icon = Icons.Filled.Suffix,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.FilenameSuffix),
            steps = listOf(
                R.string.help_tip_setting_filename_suffix_step_1,
                R.string.help_tip_setting_filename_suffix_step_2
            )
        ),
        tip(
            order = 299,
            id = "setting-add-file-size",
            title = R.string.add_file_size,
            subtitle = R.string.add_file_size_sub,
            icon = Icons.Outlined.ScaleUnbalanced,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AddFileSize),
            description = R.string.help_tip_setting_add_file_size_description,
            steps = listOf(
                R.string.help_tip_setting_add_file_size_step_1,
                R.string.help_tip_setting_add_file_size_step_2
            )
        ),
        tip(
            order = 300,
            id = "setting-add-original-filename",
            title = R.string.add_original_filename,
            subtitle = R.string.add_original_filename_sub,
            icon = Icons.Outlined.Difference,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AddOriginalFilename),
            description = R.string.help_tip_setting_add_original_filename_description,
            steps = listOf(
                R.string.help_tip_setting_add_original_filename_step_1,
                R.string.help_tip_setting_add_original_filename_step_2
            )
        ),
        tip(
            order = 301,
            id = "setting-replace-sequence-number",
            title = R.string.replace_sequence_number,
            subtitle = R.string.replace_sequence_number_sub,
            icon = Icons.Filled.Numeric,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.ReplaceSequenceNumber),
            description = R.string.help_tip_setting_replace_sequence_number_description,
            steps = listOf(
                R.string.help_tip_setting_replace_sequence_number_step_1,
                R.string.help_tip_setting_replace_sequence_number_step_2
            )
        ),
        tip(
            order = 302,
            id = "setting-add-timestamp-to-filename",
            title = R.string.add_timestamp,
            subtitle = R.string.add_timestamp_sub,
            icon = Icons.Outlined.Timer,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AddTimestampToFilename),
            description = R.string.help_tip_setting_add_timestamp_to_filename_description,
            steps = listOf(
                R.string.help_tip_setting_add_timestamp_to_filename_step_1,
                R.string.help_tip_setting_add_timestamp_to_filename_step_2
            )
        ),
        tip(
            order = 303,
            id = "setting-use-formatted-filename-timestamp",
            title = R.string.formatted_timestamp,
            subtitle = R.string.formatted_timestamp_sub,
            icon = Icons.Rounded.FormatParagraph,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.UseFormattedFilenameTimestamp),
            description = R.string.help_tip_setting_use_formatted_filename_timestamp_description,
            steps = listOf(
                R.string.help_tip_setting_use_formatted_filename_timestamp_step_1,
                R.string.help_tip_setting_use_formatted_filename_timestamp_step_2
            )
        ),
        tip(
            order = 304,
            id = "setting-add-preset-to-filename",
            title = R.string.add_preset_to_filename,
            subtitle = R.string.add_preset_to_filename_sub,
            icon = Icons.Outlined.LabelPercent,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AddPresetToFilename),
            description = R.string.help_tip_setting_add_preset_to_filename_description,
            steps = listOf(
                R.string.help_tip_setting_add_preset_to_filename_step_1,
                R.string.help_tip_setting_add_preset_to_filename_step_2
            )
        ),
        tip(
            order = 305,
            id = "setting-add-image-scale-mode-to-filename",
            title = R.string.add_image_scale_mode_to_filename,
            subtitle = R.string.add_image_scale_mode_to_filename_sub,
            icon = Icons.Outlined.FitScreen,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.AddImageScaleModeToFilename),
            description = R.string.help_tip_setting_add_image_scale_mode_to_filename_description,
            steps = listOf(
                R.string.help_tip_setting_add_image_scale_mode_to_filename_step_1,
                R.string.help_tip_setting_add_image_scale_mode_to_filename_step_2
            )
        ),
        tip(
            order = 306,
            id = "setting-checksum-as-filename",
            title = R.string.checksum_as_filename,
            subtitle = R.string.checksum_as_filename_sub,
            icon = Icons.Rounded.HashTag,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.ChecksumAsFilename),
            description = R.string.help_tip_setting_checksum_as_filename_description,
            steps = listOf(
                R.string.help_tip_setting_checksum_as_filename_step_1,
                R.string.help_tip_setting_checksum_as_filename_step_2
            )
        ),
        tip(
            order = 307,
            id = "setting-randomize-filename",
            title = R.string.randomize_filename,
            subtitle = R.string.randomize_filename_sub,
            icon = Icons.Rounded.Symbol,
            category = HelpCategory.FilesAndMetadata,
            deepLink = SettingsScreen(targetSetting = Setting.RandomizeFilename),
            description = R.string.help_tip_setting_randomize_filename_description,
            steps = listOf(
                R.string.help_tip_setting_randomize_filename_step_1,
                R.string.help_tip_setting_randomize_filename_step_2
            )
        ),
        tip(
            order = 308,
            id = "setting-storage-usage",
            title = R.string.storage_usage,
            subtitle = R.string.help_tip_setting_storage_usage_description,
            icon = Icons.Outlined.DonutLarge,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.StorageUsage),
            steps = listOf(
                R.string.help_tip_setting_storage_usage_step_1,
                R.string.help_tip_setting_storage_usage_step_2
            )
        ),
        tip(
            order = 309,
            id = "setting-clear-cache",
            title = R.string.cache,
            subtitle = R.string.cache_size,
            icon = Icons.Outlined.Memory,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.ClearCache),
            description = R.string.help_tip_setting_clear_cache_description,
            steps = listOf(
                R.string.help_tip_setting_clear_cache_step_1,
                R.string.help_tip_setting_clear_cache_step_2
            )
        ),
        tip(
            order = 310,
            id = "setting-auto-cache-clear",
            title = R.string.auto_cache_clearing,
            subtitle = R.string.auto_cache_clearing_sub,
            icon = Icons.Outlined.AutoDelete,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.AutoCacheClear),
            description = R.string.help_tip_setting_auto_cache_clear_description,
            steps = listOf(
                R.string.help_tip_setting_auto_cache_clear_step_1,
                R.string.help_tip_setting_auto_cache_clear_step_2
            )
        ),
        tip(
            order = 311,
            id = "setting-cache-auto-clear-interval",
            title = R.string.cache_auto_clear_interval,
            subtitle = R.string.cache_auto_clear_interval_sub,
            icon = Icons.Outlined.AvTimer,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.CacheAutoClearInterval),
            description = R.string.help_tip_setting_cache_auto_clear_interval_description,
            steps = listOf(
                R.string.help_tip_setting_cache_auto_clear_interval_step_1,
                R.string.help_tip_setting_cache_auto_clear_interval_step_2
            )
        ),
        tip(
            order = 312,
            id = "setting-restore",
            title = R.string.restore,
            subtitle = R.string.restore_sub,
            icon = Icons.Outlined.DownloadFile,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.Restore),
            description = R.string.help_tip_setting_restore_description,
            steps = listOf(
                R.string.help_tip_setting_restore_step_1,
                R.string.help_tip_setting_restore_step_2
            )
        ),
        tip(
            order = 313,
            id = "setting-reset",
            title = R.string.reset,
            subtitle = R.string.reset_settings_sub,
            icon = Icons.Rounded.RestartAlt,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.Reset),
            description = R.string.help_tip_setting_reset_description,
            steps = listOf(
                R.string.help_tip_setting_reset_step_1,
                R.string.help_tip_setting_reset_step_2
            )
        ),
        tip(
            order = 314,
            id = "setting-crashlytics",
            title = R.string.crashlytics,
            subtitle = R.string.crashlytics_sub,
            icon = Icons.Rounded.Crashlytics,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.Crashlytics),
            description = R.string.help_tip_setting_crashlytics_description,
            steps = listOf(
                R.string.help_tip_setting_crashlytics_step_1,
                R.string.help_tip_setting_crashlytics_step_2
            )
        ),
        tip(
            order = 315,
            id = "setting-analytics",
            title = R.string.analytics,
            subtitle = R.string.analytics_sub,
            icon = Icons.Rounded.Analytics,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.Analytics),
            description = R.string.help_tip_setting_analytics_description,
            steps = listOf(
                R.string.help_tip_setting_analytics_step_1,
                R.string.help_tip_setting_analytics_step_2
            )
        ),
        tip(
            order = 316,
            id = "setting-auto-check-updates",
            title = R.string.check_updates,
            subtitle = R.string.check_updates_sub,
            icon = Icons.Outlined.ReleaseAlert,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AutoCheckUpdates),
            description = R.string.help_tip_setting_auto_check_updates_description,
            steps = listOf(
                R.string.help_tip_setting_auto_check_updates_step_1,
                R.string.help_tip_setting_auto_check_updates_step_2
            )
        ),
        tip(
            order = 317,
            id = "setting-allow-betas",
            title = R.string.allow_betas,
            subtitle = R.string.allow_betas_sub,
            icon = Icons.Rounded.Beta,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AllowBetas),
            description = R.string.help_tip_setting_allow_betas_description,
            steps = listOf(
                R.string.help_tip_setting_allow_betas_step_1,
                R.string.help_tip_setting_allow_betas_step_2
            )
        ),
        tip(
            order = 318,
            id = "setting-check-updates-button",
            title = R.string.check_updates,
            subtitle = R.string.check_updates_sub,
            icon = Icons.Outlined.SyncArrowDown,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.CheckUpdatesButton),
            description = R.string.help_tip_setting_check_updates_button_description,
            steps = listOf(
                R.string.help_tip_setting_check_updates_button_step_1,
                R.string.help_tip_setting_check_updates_button_step_2
            )
        ),
        tip(
            order = 319,
            id = "setting-current-version-code",
            title = R.string.app_name,
            subtitle = R.string.version,
            icon = Icons.Outlined.Verified,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.CurrentVersionCode),
            description = R.string.help_tip_setting_current_version_code_description,
            steps = listOf(
                R.string.help_tip_setting_current_version_code_step_1,
                R.string.help_tip_setting_current_version_code_step_2
            )
        ),
        tip(
            order = 320,
            id = "setting-app-usage-statistics",
            title = R.string.usage_statistics,
            subtitle = R.string.usage_statistics_sub,
            icon = Icons.Outlined.FinanceMode,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AppUsageStatistics),
            description = R.string.help_tip_setting_app_usage_statistics_description,
            steps = listOf(
                R.string.help_tip_setting_app_usage_statistics_step_1,
                R.string.help_tip_setting_app_usage_statistics_step_2
            )
        ),
        tip(
            order = 321,
            id = "setting-app-logs",
            title = R.string.app_logs,
            subtitle = R.string.app_logs_sub,
            icon = Icons.Outlined.Book2,
            category = HelpCategory.Troubleshooting,
            deepLink = SettingsScreen(targetSetting = Setting.AppLogs),
            description = R.string.help_tip_setting_app_logs_description,
            steps = listOf(
                R.string.help_tip_setting_app_logs_step_1,
                R.string.help_tip_setting_app_logs_step_2
            )
        ),
        tip(
            order = 322,
            id = "setting-open-source-licenses",
            title = R.string.open_source_licenses,
            subtitle = R.string.open_source_licenses_sub,
            icon = Icons.Outlined.License,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.OpenSourceLicenses),
            description = R.string.help_tip_setting_open_source_licenses_description,
            steps = listOf(
                R.string.help_tip_setting_open_source_licenses_step_1,
                R.string.help_tip_setting_open_source_licenses_step_2
            )
        ),
        tip(
            order = 323,
            id = "setting-help-translate",
            title = R.string.help_translate,
            subtitle = R.string.help_translate_sub,
            icon = Icons.Rounded.Translate,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.HelpTranslate),
            description = R.string.help_tip_setting_help_translate_description,
            steps = listOf(
                R.string.help_tip_setting_help_translate_step_1,
                R.string.help_tip_setting_help_translate_step_2
            )
        ),
        tip(
            order = 324,
            id = "setting-issue-tracker",
            title = R.string.issue_tracker,
            subtitle = R.string.issue_tracker_sub,
            icon = Icons.Outlined.BugReport,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.IssueTracker),
            description = R.string.help_tip_setting_issue_tracker_description,
            steps = listOf(
                R.string.help_tip_setting_issue_tracker_step_1,
                R.string.help_tip_setting_issue_tracker_step_2
            )
        ),
        tip(
            order = 325,
            id = "setting-free-software-partner",
            title = R.string.free_software_partner,
            subtitle = R.string.free_software_partner_sub,
            icon = Icons.Outlined.HandshakeAlt,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FreeSoftwarePartner),
            description = R.string.help_tip_setting_free_software_partner_description,
            steps = listOf(
                R.string.help_tip_setting_free_software_partner_step_1,
                R.string.help_tip_setting_free_software_partner_step_2
            )
        ),
        tip(
            order = 326,
            id = "setting-telegram-group",
            title = R.string.tg_chat,
            subtitle = R.string.tg_chat_sub,
            icon = Icons.Rounded.Telegram,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.TelegramGroup),
            description = R.string.help_tip_setting_telegram_group_description,
            steps = listOf(
                R.string.help_tip_setting_telegram_group_step_1,
                R.string.help_tip_setting_telegram_group_step_2
            )
        ),
        tip(
            order = 327,
            id = "setting-telegram-channel",
            title = R.string.ci_channel,
            subtitle = R.string.ci_channel_sub,
            icon = Icons.Rounded.RssFeed,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.TelegramChannel),
            description = R.string.help_tip_setting_telegram_channel_description,
            steps = listOf(
                R.string.help_tip_setting_telegram_channel_step_1,
                R.string.help_tip_setting_telegram_channel_step_2
            )
        ),
        tip(
            order = 328,
            id = "setting-source-code",
            title = R.string.check_source_code,
            subtitle = R.string.check_source_code_sub,
            icon = Icons.Rounded.Github,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SourceCode),
            description = R.string.help_tip_setting_source_code_description,
            steps = listOf(
                R.string.help_tip_setting_source_code_step_1,
                R.string.help_tip_setting_source_code_step_2
            )
        ),
        tip(
            order = 329,
            id = "setting-help-tips",
            title = R.string.help_tips,
            subtitle = R.string.help_tips_settings_sub,
            icon = Icons.TwoTone.Lightbulb,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.HelpTips),
            description = R.string.help_tip_setting_help_tips_description,
            steps = listOf(
                R.string.help_tip_setting_help_tips_step_1,
                R.string.help_tip_setting_help_tips_step_2
            )
        ),
        tip(
            order = 330,
            id = "setting-debug-menu",
            title = R.string.debug_menu,
            subtitle = R.string.debug_menu_sub,
            icon = Icons.TwoTone.BugReport,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.DebugMenu),
            description = R.string.help_tip_setting_debug_menu_description,
            steps = listOf(
                R.string.help_tip_setting_debug_menu_step_1,
                R.string.help_tip_setting_debug_menu_step_2
            )
        ),
        tip(
            order = 331,
            id = "setting-auto-pin-clipboard-only-clip",
            title = R.string.only_clip,
            subtitle = R.string.only_clip_sub,
            icon = Icons.Outlined.SaveAs,
            category = HelpCategory.TextAndData,
            deepLink = SettingsScreen(targetSetting = Setting.AutoPinClipboardOnlyClip),
            description = R.string.help_tip_setting_auto_pin_clipboard_only_clip_description,
            steps = listOf(
                R.string.help_tip_setting_auto_pin_clipboard_only_clip_step_1,
                R.string.help_tip_setting_auto_pin_clipboard_only_clip_step_2
            )
        ),
        tip(
            order = 332,
            id = "setting-vibration-strength",
            title = R.string.vibration_strength,
            subtitle = R.string.help_tip_setting_vibration_strength_description,
            icon = Icons.Outlined.Exercise,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.VibrationStrength),
            steps = listOf(
                R.string.help_tip_setting_vibration_strength_step_1,
                R.string.help_tip_setting_vibration_strength_step_2
            )
        ),
        tip(
            order = 333,
            id = "setting-brightness-enforcement",
            title = R.string.brightness_enforcement,
            subtitle = R.string.help_tip_setting_brightness_enforcement_description,
            icon = Icons.Outlined.BrightnessHigh,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.BrightnessEnforcement),
            steps = listOf(
                R.string.help_tip_setting_brightness_enforcement_step_1,
                R.string.help_tip_setting_brightness_enforcement_step_2
            )
        ),
        tip(
            order = 334,
            id = "setting-system-bars-visibility",
            title = R.string.system_bars_visibility,
            subtitle = R.string.help_tip_setting_system_bars_visibility_description,
            icon = Icons.Outlined.TelevisionAmbientLight,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SystemBarsVisibility),
            steps = listOf(
                R.string.help_tip_setting_system_bars_visibility_step_1,
                R.string.help_tip_setting_system_bars_visibility_step_2
            )
        ),
        tip(
            order = 335,
            id = "setting-show-system-bars-by-swipe",
            title = R.string.show_system_bars_by_swipe,
            subtitle = R.string.show_system_bars_by_swipe_sub,
            icon = Icons.Outlined.SwipeVertical,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowSystemBarsBySwipe),
            description = R.string.help_tip_setting_show_system_bars_by_swipe_description,
            steps = listOf(
                R.string.help_tip_setting_show_system_bars_by_swipe_step_1,
                R.string.help_tip_setting_show_system_bars_by_swipe_step_2
            )
        ),
        tip(
            order = 336,
            id = "setting-emoji",
            title = R.string.emoji,
            subtitle = R.string.emoji_sub,
            icon = Icons.Outlined.Cool,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.Emoji),
            description = R.string.help_tip_setting_emoji_description,
            steps = listOf(
                R.string.help_tip_setting_emoji_step_1,
                R.string.help_tip_setting_emoji_step_2
            )
        ),
        tip(
            order = 337,
            id = "setting-emojis-count",
            title = R.string.emojis_count,
            subtitle = R.string.help_tip_setting_emojis_count_description,
            icon = Icons.Outlined.EmojiMultiple,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.EmojisCount),
            steps = listOf(
                R.string.help_tip_setting_emojis_count_step_1,
                R.string.help_tip_setting_emojis_count_step_2
            )
        ),
        tip(
            order = 338,
            id = "setting-use-animated-emojis",
            title = R.string.animated_emojis,
            subtitle = R.string.animated_emojis_sub,
            icon = Icons.Outlined.MotionMode,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.UseAnimatedEmojis),
            description = R.string.help_tip_setting_use_animated_emojis_description,
            steps = listOf(
                R.string.help_tip_setting_use_animated_emojis_step_1,
                R.string.help_tip_setting_use_animated_emojis_step_2
            )
        ),
        tip(
            order = 339,
            id = "setting-use-random-emojis",
            title = R.string.random_emojis,
            subtitle = R.string.random_emojis_sub,
            icon = Icons.Outlined.Casino,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.UseRandomEmojis),
            description = R.string.help_tip_setting_use_random_emojis_description,
            steps = listOf(
                R.string.help_tip_setting_use_random_emojis_step_1,
                R.string.help_tip_setting_use_random_emojis_step_2
            )
        ),
        tip(
            order = 340,
            id = "setting-confetti",
            title = R.string.confetti,
            subtitle = R.string.confetti_sub,
            icon = Icons.Outlined.Celebration,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.Confetti),
            description = R.string.help_tip_setting_confetti_description,
            steps = listOf(
                R.string.help_tip_setting_confetti_step_1,
                R.string.help_tip_setting_confetti_step_2
            )
        ),
        tip(
            order = 341,
            id = "setting-confetti-harmonizer",
            title = R.string.harmonization_color,
            subtitle = R.string.help_tip_setting_confetti_harmonizer_description,
            icon = Icons.Outlined.Palette,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ConfettiHarmonizer),
            steps = listOf(
                R.string.help_tip_setting_confetti_harmonizer_step_1,
                R.string.help_tip_setting_confetti_harmonizer_step_2
            )
        ),
        tip(
            order = 342,
            id = "setting-confetti-harmonization-level",
            title = R.string.harmonization_level,
            subtitle = R.string.help_tip_setting_confetti_harmonization_level_description,
            icon = Icons.Outlined.Exercise,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ConfettiHarmonizationLevel),
            steps = listOf(
                R.string.help_tip_setting_confetti_harmonization_level_step_1,
                R.string.help_tip_setting_confetti_harmonization_level_step_2
            )
        ),
        tip(
            order = 343,
            id = "setting-confetti-type",
            title = R.string.confetti_type,
            subtitle = R.string.help_tip_setting_confetti_type_description,
            icon = Icons.Rounded.Emergency,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ConfettiType),
            steps = listOf(
                R.string.help_tip_setting_confetti_type_step_1,
                R.string.help_tip_setting_confetti_type_step_2
            )
        ),
        tip(
            order = 344,
            id = "setting-return-to-external-app-after-save",
            title = R.string.return_to_external_app_after_save,
            subtitle = R.string.return_to_external_app_after_save_sub,
            icon = Icons.Outlined.DoorBack,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ReturnToExternalAppAfterSave),
            description = R.string.help_tip_setting_return_to_external_app_after_save_description,
            steps = listOf(
                R.string.help_tip_setting_return_to_external_app_after_save_step_1,
                R.string.help_tip_setting_return_to_external_app_after_save_step_2
            )
        ),
        tip(
            order = 345,
            id = "setting-gallery-columns",
            title = R.string.columns_count,
            subtitle = R.string.help_tip_setting_gallery_columns_description,
            icon = Icons.Outlined.ViewColumn,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.GalleryColumns),
            steps = listOf(R.string.help_tip_setting_gallery_columns_step)
        ),
        tip(
            order = 346,
            id = "setting-auto-hdr",
            title = R.string.auto_hdr,
            subtitle = R.string.auto_hdr_sub,
            icon = Icons.Outlined.HdrOn,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.AutoHdr),
            steps = listOf(R.string.help_tip_setting_auto_hdr_step)
        ),
        tip(
            order = 347,
            id = "setting-gallery-file-size",
            title = R.string.gallery_show_file_size,
            subtitle = R.string.gallery_show_file_size_sub,
            icon = Icons.Outlined.Description,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowGalleryFileSize),
            steps = listOf(R.string.help_tip_setting_gallery_file_size_step)
        ),
        tip(
            order = 348,
            id = "setting-gallery-file-extension",
            title = R.string.gallery_show_file_extension,
            subtitle = R.string.gallery_show_file_extension_sub,
            icon = Icons.Outlined.Description,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowGalleryFileExtension),
            steps = listOf(R.string.help_tip_setting_gallery_file_extension_step)
        ),
        tip(
            order = 349,
            id = "setting-image-smoothing",
            title = R.string.image_smoothing,
            subtitle = R.string.image_smoothing_sub,
            icon = Icons.Outlined.BlurLinear,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ImageSmoothing),
            steps = listOf(R.string.help_tip_setting_image_smoothing_step)
        ),
        tip(
            order = 350,
            id = "setting-remember-preview-layout",
            title = R.string.remember_image_header_state,
            subtitle = R.string.remember_image_header_state_sub,
            icon = Icons.Outlined.Image,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.RememberImageHeaderState),
            steps = listOf(R.string.help_tip_setting_remember_preview_layout_step)
        ),
        tip(
            order = 351,
            id = "setting-show-settings-in-landscape",
            title = R.string.show_settings_in_landscape,
            subtitle = R.string.show_settings_in_landscape_sub,
            icon = Icons.Outlined.MobileLandscape,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ShowSettingsInLandscape),
            description = R.string.help_tip_setting_show_settings_in_landscape_description,
            steps = listOf(
                R.string.help_tip_setting_show_settings_in_landscape_step_1,
                R.string.help_tip_setting_show_settings_in_landscape_step_2
            )
        ),
        tip(
            order = 352,
            id = "setting-fast-settings-side",
            title = R.string.fast_settings_side,
            subtitle = R.string.fast_settings_side_sub,
            icon = Icons.Outlined.SettingsTimelapse,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.FastSettingsSide),
            description = R.string.help_tip_setting_fast_settings_side_description,
            steps = listOf(
                R.string.help_tip_setting_fast_settings_side_step_1,
                R.string.help_tip_setting_fast_settings_side_step_2
            )
        ),
        tip(
            order = 353,
            id = "setting-use-gpu",
            title = R.string.use_gpu,
            subtitle = R.string.use_gpu_sub,
            icon = Icons.Outlined.ExpansionCard,
            category = HelpCategory.AiTools,
            deepLink = SettingsScreen(targetSetting = Setting.UseGpu),
            steps = listOf(R.string.help_tip_setting_use_gpu_step)
        ),
        tip(
            order = 354,
            id = "setting-ai-assistant",
            title = R.string.ai_assistant,
            subtitle = R.string.ai_assistant_subtitle,
            icon = Icons.Outlined.Neurology,
            category = HelpCategory.GettingStarted,
            deepLink = SettingsScreen(targetSetting = Setting.AiAssistant),
            description = R.string.help_tip_setting_ai_assistant_description,
            steps = listOf(
                R.string.help_tip_setting_ai_assistant_step_1,
                R.string.help_tip_setting_ai_assistant_step_2,
                R.string.help_tip_setting_ai_assistant_step_3
            )
        ),
        tip(
            order = 355,
            id = "setting-snowfall-mode",
            title = R.string.snowfall_mode,
            subtitle = R.string.help_tip_setting_snowfall_mode_description,
            icon = Icons.Outlined.Snowflake,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SnowfallMode),
            steps = listOf(
                R.string.help_tip_setting_snowfall_mode_step_1,
                R.string.help_tip_setting_snowfall_mode_step_2
            )
        ),
        tip(
            order = 356,
            id = "setting-enable-links-preview",
            title = R.string.links_preview,
            subtitle = R.string.links_preview_sub,
            icon = Icons.Rounded.Link,
            category = HelpCategory.TextAndData,
            deepLink = SettingsScreen(targetSetting = Setting.EnableLinksPreview),
            description = R.string.help_tip_setting_enable_links_preview_description,
            steps = listOf(
                R.string.help_tip_setting_enable_links_preview_step_1,
                R.string.help_tip_setting_enable_links_preview_step_2
            )
        ),
        tip(
            order = 357,
            id = "setting-enable-sheet-gestures",
            title = R.string.sheet_gestures,
            subtitle = R.string.sheet_gestures_sub,
            icon = Icons.Outlined.SwipeDown,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.EnableSheetGestures),
            description = R.string.help_tip_setting_enable_sheet_gestures_description,
            steps = listOf(
                R.string.help_tip_setting_enable_sheet_gestures_step_1,
                R.string.help_tip_setting_enable_sheet_gestures_step_2
            )
        ),
        tip(
            order = 358,
            id = "setting-sheet-nested-scroll",
            title = R.string.sheet_nested_scroll,
            subtitle = R.string.sheet_nested_scroll_sub,
            icon = Icons.Outlined.TiltArrowDown,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.SheetNestedScroll),
            description = R.string.help_tip_setting_sheet_nested_scroll_description,
            steps = listOf(
                R.string.help_tip_setting_sheet_nested_scroll_step_1,
                R.string.help_tip_setting_sheet_nested_scroll_step_2
            )
        ),
        tip(
            order = 359,
            id = "setting-raw-use-embedded-preview",
            title = R.string.raw_use_embedded_preview,
            subtitle = R.string.raw_use_embedded_preview_sub,
            icon = Icons.Outlined.Preview,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawUseEmbeddedPreview),
            description = R.string.help_tip_setting_raw_use_embedded_preview_description,
            steps = listOf(
                R.string.help_tip_setting_raw_use_embedded_preview_step_1,
                R.string.help_tip_setting_raw_use_embedded_preview_step_2
            )
        ),
        tip(
            order = 360,
            id = "setting-raw-output-color-space",
            title = R.string.raw_output_color_space,
            subtitle = R.string.help_tip_setting_raw_output_color_space_description,
            icon = Icons.Outlined.Palette,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawOutputColorSpace),
            steps = listOf(
                R.string.help_tip_setting_raw_output_color_space_step_1,
                R.string.help_tip_setting_raw_output_color_space_step_2
            )
        ),
        tip(
            order = 361,
            id = "setting-raw-highlight-recovery",
            title = R.string.raw_highlight_recovery,
            subtitle = R.string.help_tip_setting_raw_highlight_recovery_description,
            icon = Icons.Outlined.Highlight,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawHighlightRecovery),
            steps = listOf(
                R.string.help_tip_setting_raw_highlight_recovery_step_1,
                R.string.help_tip_setting_raw_highlight_recovery_step_2
            )
        ),
        tip(
            order = 362,
            id = "setting-raw-exposure-compensation",
            title = R.string.raw_exposure_compensation,
            subtitle = R.string.help_tip_setting_raw_exposure_compensation_description,
            icon = Icons.Outlined.LightMode,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawExposureCompensation),
            steps = listOf(
                R.string.help_tip_setting_raw_exposure_compensation_step_1,
                R.string.help_tip_setting_raw_exposure_compensation_step_2
            )
        ),
        tip(
            order = 363,
            id = "setting-raw-highlight-preservation",
            title = R.string.raw_highlight_preservation,
            subtitle = R.string.help_tip_setting_raw_highlight_preservation_description,
            icon = Icons.Rounded.Contrast,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawHighlightPreservation),
            steps = listOf(
                R.string.help_tip_setting_raw_highlight_preservation_step_1,
                R.string.help_tip_setting_raw_highlight_preservation_step_2
            )
        ),
        tip(
            order = 364,
            id = "setting-raw-auto-brightness",
            title = R.string.raw_auto_brightness,
            subtitle = R.string.raw_auto_brightness_sub,
            icon = Icons.Outlined.BrightnessAuto,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawAutoBrightness),
            description = R.string.help_tip_setting_raw_auto_brightness_description,
            steps = listOf(
                R.string.help_tip_setting_raw_auto_brightness_step_1,
                R.string.help_tip_setting_raw_auto_brightness_step_2
            )
        ),
        tip(
            order = 365,
            id = "setting-raw-demosaic-quality",
            title = R.string.raw_demosaic_quality,
            subtitle = R.string.raw_demosaic_quality_sub,
            icon = Icons.Outlined.QualityHigh,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawDemosaicQuality),
            description = R.string.help_tip_setting_raw_demosaic_quality_description,
            steps = listOf(
                R.string.help_tip_setting_raw_demosaic_quality_step_1,
                R.string.help_tip_setting_raw_demosaic_quality_step_2
            )
        ),
        tip(
            order = 366,
            id = "setting-raw-half-size",
            title = R.string.raw_half_size,
            subtitle = R.string.raw_half_size_sub,
            icon = Icons.Outlined.PhotoSizeSelectSmall,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawHalfSize),
            description = R.string.help_tip_setting_raw_half_size_description,
            steps = listOf(
                R.string.help_tip_setting_raw_half_size_step_1,
                R.string.help_tip_setting_raw_half_size_step_2
            )
        ),
        tip(
            order = 367,
            id = "setting-raw-apply-orientation",
            title = R.string.raw_apply_orientation,
            subtitle = R.string.raw_apply_orientation_sub,
            icon = Icons.Rounded.ScreenRotationAlt,
            category = HelpCategory.ImageEditing,
            deepLink = SettingsScreen(targetSetting = Setting.RawApplyOrientation),
            description = R.string.help_tip_setting_raw_apply_orientation_description,
            steps = listOf(
                R.string.help_tip_setting_raw_apply_orientation_step_1,
                R.string.help_tip_setting_raw_apply_orientation_step_2
            )
        ),
        tip(
            order = 369,
            id = "interface-shadows",
            title = R.string.help_tip_interface_shadows_title,
            subtitle = R.string.help_tip_interface_shadows_subtitle,
            icon = Icons.Outlined.Shadow,
            category = HelpCategory.Customization,
            deepLink = SettingsScreen(targetSetting = Setting.ContainerShadows),
            description = R.string.help_tip_interface_shadows_description,
            steps = listOf(
                R.string.help_tip_interface_shadows_step_1,
                R.string.help_tip_interface_shadows_step_2,
                R.string.help_tip_interface_shadows_step_3
            )
        )
    ).filter { tip ->
        val setting = (tip.deepLink as? SettingsScreen)?.targetSetting
        setting == null || SettingsGroup.entries.any { setting in it.settingsList }
    }

}