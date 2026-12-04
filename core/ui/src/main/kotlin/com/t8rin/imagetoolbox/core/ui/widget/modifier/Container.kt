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

@file:Suppress("AnimateAsStateLabel")

package com.t8rin.imagetoolbox.core.ui.widget.modifier

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.modifier.modifierLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.t8rin.imagetoolbox.core.resources.utils.animation.animateColorAsState
import com.t8rin.imagetoolbox.core.resources.utils.compositeOverSafe
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.LocalAppBackgroundBackdrop
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundBehind
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.theme.isSurfaceColor
import com.t8rin.imagetoolbox.core.ui.theme.opaqueSurface
import com.t8rin.imagetoolbox.core.ui.theme.outlineVariant
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalContainerBrush
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalContainerShape
import com.t8rin.imagetoolbox.core.ui.utils.provider.SafeLocalContainerColor
import com.t8rin.imagetoolbox.core.ui.utils.provider.isInsideParentContainer
import kotlin.math.sqrt

private val ModifierLocalRaiseChildSurface = modifierLocalOf { false }

@Composable
fun selectableContainerColor(
    selected: Boolean,
    selectedColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    unselectedColor: Color = SafeLocalContainerColor,
    useAppBackground: Boolean = true
): Color {
    val target = if (selected) selectedColor else unselectedColor
    // With a wallpaper, container animates the resolved tint and wallpaper together.
    if (useAppBackground && LocalAppBackgroundBackdrop.current != null) return target
    // Resolve the surface role before interpolation loses its identity.
    return animateColorAsState(if (useAppBackground) target else target.opaqueSurface()).value
}

@Composable
fun selectableContainerBorderColor(selected: Boolean): Color? =
    if (selected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f) else null

@Composable
fun Modifier.container(
    shape: Shape? = null,
    color: Color = Color.Unspecified,
    resultPadding: Dp = 4.dp,
    borderWidth: Dp = Dp.Unspecified,
    borderColor: Color? = null,
    autoShadowElevation: Dp = if (color != Color.Transparent) 1.dp else 0.dp,
    clip: Boolean = true,
    composeColorOnTopOfBackground: Boolean = true,
    isShadowClip: Boolean = color.isUnspecified || color.alpha < 1f,
    isStandaloneContainer: Boolean = true,
    shadowColor: Color = Color.Black,
    useAppBackground: Boolean = composeColorOnTopOfBackground
): Modifier {
    val resultShape = LocalContainerShape.current ?: shape ?: ShapeDefaults.default
    val settingsState = LocalSettingsState.current

    val targetBorderWidth = borderWidth.takeOrElse {
        settingsState.borderWidth
    }

    val colorScheme = MaterialTheme.colorScheme
    val backdrop = LocalAppBackgroundBackdrop.current
    val brush = LocalContainerBrush.current
    val isNested = isInsideParentContainer
    val baseColor = color.takeOrElse { SafeLocalContainerColor }
    val isSurface = colorScheme.isSurfaceColor(baseColor)
    val hasBackdrop = backdrop != null && useAppBackground && brush == null
    val hasOwnAlpha = hasBackdrop && !isSurface && baseColor.alpha < 1f
    var opaqueColor = baseColor.opaqueSurface()
    var nesting: Modifier = Modifier
    if (hasBackdrop && !hasOwnAlpha) {
        var raiseChildren = baseColor != colorScheme.surfaceContainerHighest
        if (baseColor == colorScheme.surfaceContainerLow) {
            var useHighSurface by remember { mutableStateOf(isNested) }
            nesting = remember {
                Modifier.modifierLocalConsumer {
                    useHighSurface = ModifierLocalRaiseChildSurface.current
                }
            }
            val role = if (useHighSurface) colorScheme.surfaceContainerHighest
            else colorScheme.surfaceContainerHigh
            opaqueColor = opaqueColor.blend(
                color = role.copy(alpha = 1f),
                fraction = sqrt(1f - colorScheme.surface.alpha)
            ).copy(alpha = 1f) // blendARGB can truncate opaque alpha to 254.
            raiseChildren = !useHighSurface
        }
        val childSurface = remember(raiseChildren) {
            Modifier.modifierLocalProvider(ModifierLocalRaiseChildSurface) { raiseChildren }
        }
        nesting = nesting.then(childSurface)
    }
    val containerColor =
        if (!color.isUnspecified && composeColorOnTopOfBackground && !hasOwnAlpha) {
        opaqueColor.compositeOverSafe(colorScheme.background.copy(alpha = 1f))
    } else opaqueColor

    val enableShadow = !isStandaloneContainer || settingsState.drawContainerShadows

    val outlineColor = remember(borderColor, colorScheme.onSecondaryContainer, containerColor) {
        borderColor ?: colorScheme.outlineVariant(
            luminance = 0.1f,
            onTopOf = containerColor
        )
    }

    val surfaceAlpha = when {
        !hasBackdrop || hasOwnAlpha -> 1f
        isNested && !isSurface && !settingsState.isNightMode -> 1f - sqrt(1f - colorScheme.surface.alpha)
        else -> colorScheme.surface.alpha
    }
    val tint = containerColor.copy(alpha = containerColor.alpha * surfaceAlpha)
    val needsWallpaper = surfaceAlpha < 1f && containerColor.alpha == 1f && (!isNested || isSurface)
    val animateFill = hasBackdrop && backdrop.animateContainerColors.value
    val fillColor = if (animateFill) animateColorAsState(tint).value else tint
    val wallpaper = if (needsWallpaper) 1f - tint.alpha else 0f
    val wallpaperWeight = if (animateFill) animateFloatAsState(wallpaper).value else wallpaper
    val drawFill = wallpaperWeight <= 0f
    // The parent shows through wherever neither the wallpaper nor the tint covers the pixel.
    val opacity = (fillColor.alpha + wallpaperWeight).coerceIn(0f, 1f)
    val backing = if (drawFill) Modifier else {
        Modifier.appBackgroundBehind(
            shape = resultShape,
            tint = fillColor.copy(alpha = (fillColor.alpha / opacity).coerceIn(0f, 1f)),
            layerAlpha = opacity
        )
    }

    return this
        .then(nesting)
        .materialShadow(
            shape = resultShape,
            elevation = animateDpAsState(
                if (targetBorderWidth > 0.dp || !enableShadow) 0.dp else autoShadowElevation.coerceAtLeast(
                    0.dp
                )
            ),
            isClipped = isShadowClip || (hasBackdrop && opacity < 1f),
            color = shadowColor
        )
        .then(backing)
        .then(
            remember(
                resultShape,
                clip,
                resultPadding,
                brush,
                drawFill,
                fillColor,
                targetBorderWidth,
                outlineColor
            ) {
                Modifier
                    .then(
                        if (!drawFill && targetBorderWidth <= 0.dp) {
                            Modifier
                        } else if (resultShape is CornerBasedShape) {
                            Modifier
                                .then(
                                    when {
                                        brush != null -> Modifier.background(brush, resultShape)
                                        drawFill -> Modifier.background(fillColor, resultShape)
                                        else -> Modifier
                                    }
                                )
                                .then(
                                    if (targetBorderWidth > 0.dp) {
                                        Modifier.border(
                                            width = targetBorderWidth,
                                            color = outlineColor,
                                            shape = resultShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        } else {
                            Modifier.drawWithCache {
                                val outline = resultShape.createOutline(
                                    size = size,
                                    layoutDirection = layoutDirection,
                                    density = this
                                )
                                val stroke = if (targetBorderWidth > 0.dp) {
                                    Stroke(targetBorderWidth.toPx())
                                } else {
                                    null
                                }

                                onDrawWithContent {
                                    if (brush != null) {
                                        drawOutline(outline = outline, brush = brush)
                                    } else if (drawFill) {
                                        drawOutline(outline = outline, color = fillColor)
                                    }

                                    stroke?.let {
                                        drawOutline(
                                            outline = outline,
                                            color = outlineColor,
                                            style = stroke
                                        )
                                    }
                                    drawContent()
                                }
                            }
                        }
                    )
                    .then(if (clip) Modifier.clip(resultShape) else Modifier)
                    .then(if (resultPadding > 0.dp) Modifier.padding(resultPadding) else Modifier)
            }
        )
}