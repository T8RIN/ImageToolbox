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

package com.t8rin.imagetoolbox.feature.settings.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.dynamic.theme.ColorBlindType
import com.t8rin.dynamic.theme.PaletteStyle
import com.t8rin.dynamic.theme.rememberColorScheme
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.emoji.Emoji
import com.t8rin.imagetoolbox.core.resources.icons.Casino
import com.t8rin.imagetoolbox.core.resources.utils.animation.animateColorAsState
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.settings.domain.model.DomainFontFamily
import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.model.asColorTuple
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiFont
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeForPreview
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundPalette
import com.t8rin.imagetoolbox.core.ui.theme.rememberAppBackgroundColors
import com.t8rin.imagetoolbox.core.ui.theme.rememberFontDensity
import com.t8rin.imagetoolbox.core.ui.theme.resourceId
import com.t8rin.imagetoolbox.core.ui.theme.withAppBackground
import com.t8rin.imagetoolbox.core.ui.utils.helper.EnPreview
import com.t8rin.imagetoolbox.core.ui.utils.helper.toBrush
import com.t8rin.imagetoolbox.core.ui.widget.buttons.MediaCheckBox
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.AutoCornersShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shapeByInteraction
import com.t8rin.imagetoolbox.core.ui.widget.other.EmojiItem
import com.t8rin.imagetoolbox.feature.settings.domain.model.AppAppearance
import com.t8rin.imagetoolbox.feature.settings.presentation.components.additional.AppIconPreview

@Composable
internal fun AppThemePreview(
    appearance: AppAppearance,
    modifier: Modifier = Modifier,
    selected: Boolean,
    onClick: (() -> Unit)? = null
) {
    val emoji = Emoji.allIcons.getOrNull(appearance.selectedEmoji)
    val useRandomEmojis = appearance.useRandomEmojis
    val background = appearance.appBackground
    val transparency = if (background.isEnabled) background.transparency else 0f
    val wallpaperColors = if (background.hasBackgroundColors && !appearance.isDynamicColors) {
        rememberAppBackgroundColors(background)
    } else null
    val baseColorTuple =
        remember(appearance.appColorTuple) { appearance.appColorTuple.asColorTuple() }
    val colors = rememberColorScheme(
        isDarkTheme = when (appearance.nightMode) {
            NightMode.Dark -> true
            NightMode.Light -> false
            NightMode.System -> isSystemInDarkTheme()
        },
        amoledMode = appearance.isAmoledMode,
        colorTuple = wallpaperColors ?: baseColorTuple,
        style = PaletteStyle.entries.getOrNull(appearance.themeStyle) ?: PaletteStyle.TonalSpot,
        contrastLevel = appearance.themeContrastLevel,
        dynamicColor = appearance.isDynamicColors,
        isInvertColors = appearance.isInvertThemeColors && wallpaperColors == null,
        colorBlindType = appearance.colorBlindType?.let { ColorBlindType.entries.getOrNull(it) }
    )
    val previewColors = remember(colors, transparency) {
        colors.withAppBackground(transparency)
    }
    val surface by animateColorAsState(colors.surface)
    val card by animateColorAsState(previewColors.surfaceContainerHigh)
    val textColor by animateColorAsState(previewColors.onSurface)
    val primary by animateColorAsState(colors.primary)
    val secondary by animateColorAsState(colors.secondary)
    val tertiary by animateColorAsState(colors.tertiary)
    val border by animateColorAsState(if (selected) colors.primary else colors.outlineVariant)
    val borderWidth by animateDpAsState(if (selected) 2.dp else 1.dp)

    val type = remember(appearance.shapeType, appearance.cornerStrength) { appearance.shape }
    val interactionSource = remember { MutableInteractionSource() }
    val shape = shapeByInteraction(
        shape = AutoCornersShape(10.dp, type),
        pressedShape = AutoCornersShape(6.dp, type),
        interactionSource = interactionSource.takeIf { onClick != null }
    )
    val controlShape = AutoCornersShape(5.dp, type)
    val controlHeight = 14.dp

    Box(
        modifier = modifier
            .clip(shape)
            .background(surface)
            .border(borderWidth, border, shape)
            .then(
                if (onClick != null) {
                    Modifier.hapticsClickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        if (transparency > 0f) {
            when (background.mode) {
                AppBackground.Mode.Gradient -> {
                    val gradient = background.gradient
                    val brush = remember(gradient, background.blurRadius) {
                        gradient.geometry.withPalette(gradient.appBackgroundPalette(background.blurRadius))
                            .toBrush()
                    }
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(brush, alpha = transparency)
                    )
                }

                AppBackground.Mode.Photo -> {
                    val window = LocalWindowInfo.current.containerSize
                    val windowSize = minOf(window.width, window.height).coerceAtLeast(1)
                    Picture(
                        model = background.photo.resourceId ?: background.customPhoto,
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                val radius =
                                    background.blurRadius.dp.toPx() * size.minDimension / windowSize
                                renderEffect = if (radius > 0f) BlurEffect(
                                    radius,
                                    radius,
                                    TileMode.Clamp
                                ) else null
                            },
                        alpha = transparency,
                        shimmerEnabled = false,
                        showTransparencyChecker = false
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AppIconPreview(
                icon = appearance.appIcon,
                size = 18.dp,
                shape = controlShape,
                themed = appearance.useThemedAppIcon
            )

            if (emoji != null) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(card, controlShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (useRandomEmojis) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = textColor
                        )
                    } else {
                        EmojiItem(
                            emoji = emoji.toString(),
                            animatedEmoji = emoji.takeIf { appearance.useAnimatedEmojis }
                                ?.let(Emoji::animatedIconFor)
                                ?.toString(),
                            fontSize = 0.sp,
                            shape = controlShape,
                            animateEmojiChange = false,
                            shimmerEnabled = false
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(controlHeight)
                    .background(card, controlShape),
                contentAlignment = Alignment.Center
            ) {
                val font = remember(appearance.font) { appearance.font.toUiFont() }
                CompositionLocalProvider(LocalDensity provides rememberFontDensity(appearance.fontScale)) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = font.fontFamily,
                            fontSize = 10.sp,
                            lineHeight = TextUnit.Unspecified
                        ),
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
            Row(
                Modifier
                    .width(22.dp)
                    .height(controlHeight)
                    .clip(controlShape)
            ) {
                Spacer(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(primary)
                )
                Spacer(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(secondary)
                )
                Spacer(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(tertiary)
                )
            }
        }

        AnimatedVisibility(
            visible = selected,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
            enter = fadeIn() + scaleIn(initialScale = 0.75f),
            exit = fadeOut() + scaleOut(targetScale = 0.75f)
        ) {
            MediaCheckBox(
                isChecked = true,
                checkedColor = MaterialTheme.colorScheme.primaryFixed,
                modifier = Modifier
                    .size(16.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onPrimaryFixed,
                        shape = ShapeDefaults.circle
                    )
            )
        }
    }
}

@Composable
@EnPreview
private fun PreviewAppThemes() = ImageToolboxThemeForPreview(isDarkTheme = false) {
    val appearance = remember { AppAppearance.from(SettingsState.Default) }
    val tile = Modifier.size(width = 64.dp, height = 48.dp)
    Row(
        modifier = Modifier.padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppThemePreview(
            appearance = appearance.copy(
                nightMode = NightMode.Light,
                appBackground = AppBackground(
                    isEnabled = true,
                    mode = AppBackground.Mode.Photo,
                    transparency = 0.3f
                ),
                font = DomainFontFamily.Caveat
            ),
            modifier = tile,
            selected = true
        )
        AppThemePreview(
            appearance = appearance.copy(
                nightMode = NightMode.Dark,
                appBackground = AppBackground(
                    isEnabled = true,
                    mode = AppBackground.Mode.Photo,
                    transparency = 0.9f,
                    blurRadius = 24
                ),
                font = DomainFontFamily.Tektur,
                fontScale = 1.3f
            ),
            selected = false,
            modifier = tile
        )
    }
}