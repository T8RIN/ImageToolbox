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

package com.t8rin.imagetoolbox.feature.theme_editor.presentation.editor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.colors.util.roundToTwoDigits
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Percent
import com.t8rin.imagetoolbox.core.resources.icons.Texture
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.theme.takeColorFromScheme
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.other.ExpandableItem
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.AmoledModeSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.AppBackgroundSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.AppBarShadowsSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.AppIconSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.BorderThicknessSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.ButtonShadowsSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.ChangeFontSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.ColorBlindSchemeSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.ColorSchemeSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.ContainerShadowsSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.DynamicColorsSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.EmojiSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.FabShadowsSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.FontScaleSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.IconShapeSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.NightModeSettingItemGroup
import com.t8rin.imagetoolbox.feature.settings.presentation.components.ShapeTypeSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.SliderShadowsSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.SliderTypeSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.SwitchShadowsSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.SwitchTypeSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.UseAnimatedEmojisSettingItem
import com.t8rin.imagetoolbox.feature.settings.presentation.components.UseRandomEmojisSettingItem
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.editor.screenLogic.ThemeEditorComponent

@Composable
internal fun ThemeEditorControls(
    component: ThemeEditorComponent,
    settings: SettingsState,
    photoPreviews: List<State<Painter?>>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    LazyVerticalStaggeredGrid(
        modifier = modifier,
        columns = StaggeredGridCells.Adaptive(300.dp),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp,
        flingBehavior = enhancedFlingBehavior()
    ) {
        item(key = SettingsGroup.NightMode.titleId) {
            ThemeSettingsGroup(
                title = SettingsGroup.NightMode.titleId,
                icon = SettingsGroup.NightMode.icon
            ) {
                NightModeSettingItemGroup(
                    value = settings.nightMode,
                    onValueChange = { component.update { copy(nightMode = it) } }
                )
            }
        }
        item(key = R.string.app_theme_colors) {
            ThemeSettingsGroup(
                title = R.string.app_theme_colors,
                icon = Icons.Rounded.Palette
            ) {
                ColorSchemeSettingItem(
                    onToggleInvertColors = { component.update { copy(isInvertThemeColors = !isInvertThemeColors) } },
                    onSetThemeStyle = { component.update { copy(themeStyle = it) } },
                    onUpdateThemeContrast = { component.update { copy(themeContrastLevel = it.toDouble()) } },
                    onUpdateColorTuple = component::setColorTuple,
                    onUpdateColorTuples = component::setColorTuples,
                    onToggleUseEmojiAsPrimaryColor = {
                        component.update { copy(useEmojiAsPrimaryColor = !useEmojiAsPrimaryColor) }
                    },
                    shape = ShapeDefaults.top
                )
                DynamicColorsSettingItem(
                    onClick = component::toggleDynamicColors
                )
                AmoledModeSettingItem(
                    onClick = { component.update { copy(isAmoledMode = !isAmoledMode) } },
                    onModeChange = { component.update { copy(isAmoledModeExtended = it) } },
                    shape = ShapeDefaults.center
                )
                ColorBlindSchemeSettingItem(
                    onValueChange = { value -> component.update { copy(colorBlindType = value) } },
                    shape = ShapeDefaults.bottom
                )
            }
        }
        item(key = R.string.app_theme_background) {
            ThemeSettingsGroup(
                editorVersion = component.editorVersion,
                title = R.string.app_theme_background,
                icon = Icons.Outlined.Texture
            ) {
                AppBackgroundSettingItem(
                    isImportingPhoto = component.isImportingPhoto,
                    onValueChange = component::setBackground,
                    onPickPhoto = component::pickPhoto,
                    onTransparencyChange = { value ->
                        component.update { copy(appBackground = appBackground.copy(transparency = value)) }
                    },
                    onBlurRadiusChange = { value ->
                        component.update { copy(appBackground = appBackground.copy(blurRadius = value)) }
                    },
                    onUseBackgroundColorsChange = { enabled ->
                        component.setBackground { it.copy(useBackgroundColors = enabled) }
                    },
                    shape = ShapeDefaults.default,
                    photoPreviews = photoPreviews
                )
            }
        }
        item(key = SettingsGroup.Font.titleId) {
            ThemeSettingsGroup(SettingsGroup.Font.titleId, SettingsGroup.Font.icon) {
                ChangeFontSettingItem(
                    onValueChange = { component.update { copy(font = it.asDomain()) } },
                    shape = ShapeDefaults.top
                )
                FontScaleSettingItem(
                    onValueChange = { scale ->
                        component.update { copy(fontScale = scale.takeIf { it > 0f }) }
                    }
                )
            }
        }
        item(key = SettingsGroup.Emoji.titleId) {
            ThemeSettingsGroup(SettingsGroup.Emoji.titleId, SettingsGroup.Emoji.icon) {
                EmojiSettingItem(
                    selectedEmojiIndex = settings.selectedEmoji ?: 0,
                    onUpdateEmoji = component::setEmoji
                )
                UseAnimatedEmojisSettingItem(
                    onClick = {
                        component.update { copy(useAnimatedEmojis = !useAnimatedEmojis) }
                    }
                )
                UseRandomEmojisSettingItem(
                    onClick = {
                        component.update { copy(useRandomEmojis = !useRandomEmojis) }
                    },
                    shape = ShapeDefaults.bottom
                )
            }
        }
        item(key = R.string.shape) {
            ThemeSettingsGroup(
                title = R.string.shape,
                icon = SettingsGroup.Layout.icon,
                editorVersion = component.editorVersion
            ) {
                ShapeTypeSettingItem(onValueChange = component::setShape, shape = ShapeDefaults.top)
                var isSwapped by rememberSaveable { mutableStateOf(false) }
                EnhancedSliderItem(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    shape = ShapeDefaults.center,
                    value = settings.shapesType.strength,
                    title = stringResource(R.string.corners_size),
                    icon = Icons.Rounded.Percent,
                    onValueChange = {},
                    onValueChangeFinished = { value ->
                        val strength = value.roundToTwoDigits()
                        component.update {
                            val border = when {
                                shape is ShapeType.Smooth && drawContainerShadows && strength > 1f -> 0.2f
                                isSwapped && borderWidth == 0.2f -> -1f
                                else -> null
                            }
                            if (border != null) isSwapped = border > 0f
                            copy(cornerStrength = strength, borderWidth = border ?: borderWidth)
                        }
                    },
                    internalStateTransformation = { it.roundToTwoDigits() },
                    valueRange = 0f..2f
                )
                BorderThicknessSettingItem(
                    onValueChange = { component.update { copy(borderWidth = if (it > 0) it else -1f) } }
                )
                IconShapeSettingItem(
                    value = settings.iconShape,
                    onValueChange = { component.update { copy(iconShape = it) } },
                    shape = ShapeDefaults.center
                )
                AppIconSettingItem(
                    onValueChange = { component.update { copy(appIcon = it) } },
                    onToggleUseThemedAppIcon = {
                        component.update { copy(useThemedAppIcon = !useThemedAppIcon) }
                    },
                    shape = ShapeDefaults.center
                )
                SwitchTypeSettingItem(
                    onValueChange = { component.update { copy(switchType = it) } },
                    shape = ShapeDefaults.center
                )
                SliderTypeSettingItem(
                    onValueChange = { component.update { copy(sliderType = it) } },
                    shape = ShapeDefaults.bottom
                )
            }
        }
        item(key = SettingsGroup.Shadows.titleId) {
            BoxAnimatedVisibility(visible = settings.borderWidth <= 0f) {
                ThemeSettingsGroup(SettingsGroup.Shadows.titleId, SettingsGroup.Shadows.icon) {
                    ContainerShadowsSettingItem(
                        onClick = { component.update { copy(drawContainerShadows = !drawContainerShadows) } }
                    )
                    AppBarShadowsSettingItem(onClick = { component.update { copy(drawAppBarShadows = !drawAppBarShadows) } })
                    ButtonShadowsSettingItem(onClick = { component.update { copy(drawButtonShadows = !drawButtonShadows) } })
                    FabShadowsSettingItem(onClick = { component.update { copy(drawFabShadows = !drawFabShadows) } })
                    SwitchShadowsSettingItem(onClick = { component.update { copy(drawSwitchShadows = !drawSwitchShadows) } })
                    SliderShadowsSettingItem(onClick = { component.update { copy(drawSliderShadows = !drawSliderShadows) } })
                }
            }
        }
    }
}

@Composable
private fun ThemeSettingsGroup(
    title: Int,
    icon: ImageVector,
    editorVersion: Int? = null,
    content: @Composable () -> Unit
) {
    ExpandableItem(
        modifier = Modifier.fillMaxWidth(),
        visibleContent = {
            TitleItem(
                modifier = Modifier.padding(start = 8.dp),
                icon = icon,
                text = stringResource(title)
            )
        },
        color = takeColorFromScheme {
            surfaceContainer.blend(surfaceContainerLowest, 0.4f).copy(alpha = 1f)
        },
        expandableContent = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ProvideContainerDefaults(
                    color = MaterialTheme.colorScheme.surface,
                    isNested = true
                ) {
                    key(editorVersion) { content() }
                }
            }
        },
        initialState = true
    )
}
