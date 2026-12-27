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

package com.t8rin.imagetoolbox.feature.settings.domain.model

import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.domain.model.AppIcon
import com.t8rin.imagetoolbox.core.settings.domain.model.DomainFontFamily
import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.model.ShapeType
import com.t8rin.imagetoolbox.core.settings.domain.model.SliderType
import com.t8rin.imagetoolbox.core.settings.domain.model.SwitchType

internal data class AppAppearance(
    val nightMode: NightMode,
    val isDynamicColors: Boolean,
    val isAmoledMode: Boolean,
    val isAmoledModeExtended: Boolean,
    val appColorTuple: String,
    val themeContrastLevel: Double,
    val themeStyle: Int,
    val colorBlindType: Int?,
    val isInvertThemeColors: Boolean,
    val useEmojiAsPrimaryColor: Boolean,
    val selectedEmoji: Int,
    val useRandomEmojis: Boolean,
    val useAnimatedEmojis: Boolean,
    val appBackground: AppBackground,
    val font: DomainFontFamily,
    val fontScale: Float?,
    val borderWidth: Float,
    val iconShape: Int?,
    val appIcon: AppIcon,
    val useThemedAppIcon: Boolean,
    val switchType: SwitchType,
    val sliderType: SliderType,
    val drawContainerShadows: Boolean,
    val drawAppBarShadows: Boolean,
    val drawButtonShadows: Boolean,
    val drawFabShadows: Boolean,
    val drawSwitchShadows: Boolean,
    val drawSliderShadows: Boolean,
    val shapeType: Int,
    val cornerStrength: Float
) {
    val shape: ShapeType
        get() = ShapeType.entries[shapeType].copy(cornerStrength)

    fun applyTo(settings: SettingsState): SettingsState = settings.copy(
        nightMode = nightMode,
        isDynamicColors = isDynamicColors,
        isAmoledMode = isAmoledMode,
        isAmoledModeExtended = isAmoledModeExtended,
        appColorTuple = appColorTuple,
        themeContrastLevel = themeContrastLevel,
        themeStyle = themeStyle,
        colorBlindType = colorBlindType,
        isInvertThemeColors = isInvertThemeColors,
        useEmojiAsPrimaryColor = useEmojiAsPrimaryColor,
        selectedEmoji = selectedEmoji,
        useRandomEmojis = useRandomEmojis,
        useAnimatedEmojis = useAnimatedEmojis,
        appBackground = appBackground,
        font = font,
        fontScale = fontScale,
        borderWidth = borderWidth,
        iconShape = iconShape,
        appIcon = appIcon,
        useThemedAppIcon = useThemedAppIcon,
        switchType = switchType,
        sliderType = sliderType,
        drawContainerShadows = drawContainerShadows,
        drawAppBarShadows = drawAppBarShadows,
        drawButtonShadows = drawButtonShadows,
        drawFabShadows = drawFabShadows,
        drawSwitchShadows = drawSwitchShadows,
        drawSliderShadows = drawSliderShadows,
        shapesType = shape
    )

    companion object {
        fun from(settings: SettingsState): AppAppearance = with(settings) {
            AppAppearance(
                nightMode = nightMode,
                isDynamicColors = isDynamicColors,
                isAmoledMode = isAmoledMode,
                isAmoledModeExtended = isAmoledModeExtended,
                appColorTuple = appColorTuple,
                themeContrastLevel = themeContrastLevel,
                themeStyle = themeStyle,
                colorBlindType = colorBlindType,
                isInvertThemeColors = isInvertThemeColors,
                useEmojiAsPrimaryColor = useEmojiAsPrimaryColor,
                selectedEmoji = selectedEmoji ?: -1,
                useRandomEmojis = useRandomEmojis,
                useAnimatedEmojis = useAnimatedEmojis,
                appBackground = appBackground,
                font = font,
                fontScale = fontScale,
                borderWidth = borderWidth,
                iconShape = iconShape,
                appIcon = appIcon,
                useThemedAppIcon = useThemedAppIcon,
                switchType = switchType,
                sliderType = sliderType,
                drawContainerShadows = drawContainerShadows,
                drawAppBarShadows = drawAppBarShadows,
                drawButtonShadows = drawButtonShadows,
                drawFabShadows = drawFabShadows,
                drawSwitchShadows = drawSwitchShadows,
                drawSliderShadows = drawSliderShadows,
                shapeType = ShapeType.entries.indexOfFirst { it::class == shapesType::class },
                cornerStrength = shapesType.strength
            )
        }
    }
}
