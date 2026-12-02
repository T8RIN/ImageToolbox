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

package com.t8rin.imagetoolbox.core.ui.theme

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalTonalElevationEnabled
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.lerp
import com.t8rin.dynamic.theme.ColorTuple
import com.t8rin.dynamic.theme.DynamicTheme
import com.t8rin.dynamic.theme.rememberDynamicThemeState
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.games.presentation.components.LocalArcadeButton
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.provider.rememberAppColorTuple
import com.t8rin.imagetoolbox.core.ui.utils.animation.AlphaEasing
import com.t8rin.imagetoolbox.core.ui.utils.animation.FancyTransitionEasing
import com.t8rin.imagetoolbox.core.ui.utils.helper.DeviceInfo
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.modifier.AutoCornersShape

@SuppressLint("NewApi")
@Composable
fun ImageToolboxTheme(
    backgroundTransparency: Float = 0f,
    content: @Composable () -> Unit
) {
    val settingsState = LocalSettingsState.current
    val context = LocalContext.current

    DynamicTheme(
        typography = rememberTypography(settingsState.font),
        state = rememberDynamicThemeState(rememberAppColorTuple()),
        colorBlindType = settingsState.colorBlindType,
        defaultColorTuple = settingsState.appColorTuple,
        dynamicColor = settingsState.isDynamicColors,
        dynamicColorsOverride = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && DeviceInfo.isPixel()) {
                val colors = dynamicLightColorScheme(context)

                ColorTuple(
                    primary = colors.primary,
                    secondary = colors.secondary,
                    tertiary = colors.tertiary,
                    surface = colors.surface,
                    neutralVariant = colors.surfaceVariant,
                    error = colors.error
                )
            } else null
        },
        amoledMode = settingsState.isAmoledMode,
        isDarkTheme = settingsState.isNightMode,
        contrastLevel = settingsState.themeContrastLevel,
        style = settingsState.themeStyle,
        isInvertColors = settingsState.isInvertThemeColors,
        colorAnimationSpec = tween(
            durationMillis = 400,
            easing = FancyTransitionEasing
        ),
        content = {
            CompositionLocalProvider(
                LocalArcadeButton provides { onClick, enabled, containerColor, contentColor, buttonContent ->
                    EnhancedButton(
                        onClick = onClick,
                        enabled = enabled,
                        containerColor = containerColor,
                        contentColor = contentColor,
                        content = buttonContent
                    )
                },
                LocalTonalElevationEnabled provides (backgroundTransparency == 0f && !(settingsState.isAmoledMode &&
                        settingsState.isAmoledModeExtended && settingsState.isNightMode))
            ) {
                val colors = MaterialTheme.colorScheme
                MaterialExpressiveTheme(
                    colorScheme = remember(
                        colors,
                        backgroundTransparency,
                        settingsState.isNightMode
                    ) {
                        colors.withAppBackground(backgroundTransparency, settingsState.isNightMode)
                    },
                    motionScheme = CustomMotionScheme,
                    shapes = modifiedShapes(),
                    content = content
                )
            }
        }
    )
}

@Composable
fun ImageToolboxThemeSurface(
    content: @Composable BoxScope.() -> Unit
) {
    val background = LocalSettingsState.current.appBackground
    val visibility by animateFloatAsState(
        targetValue = if (background.isEnabled) 1f else 0f,
        animationSpec = tween(350, easing = AlphaEasing)
    )
    val transparency =
        remember(background.transparency) { mutableFloatStateOf(background.transparency) }
    val backdrop =
        if (background.isEnabled || visibility > 0f) rememberAppBackgroundBackdrop() else null
    CompositionLocalProvider(
        LocalAppBackgroundBackdrop provides backdrop,
        LocalAppBackgroundGradientPreview provides remember { mutableStateOf<GradientGeometry?>(null) },
        LocalAppBackgroundTransparency provides transparency
    ) {
        ImageToolboxTheme(backgroundTransparency = transparency.floatValue * visibility) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 1f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (backdrop != null) {
                        AppBackgroundLayer(
                            background = background,
                            modifier = Modifier.matchParentSize().recordAppBackground(backdrop)
                        )
                    }
                    content()
                }
            }
        }
    }
}

private fun ColorScheme.withAppBackground(transparency: Float, isNightMode: Boolean): ColorScheme {
    if (transparency == 0f) return this
    val alpha = 1f - 0.75f * transparency
    val containerAlpha = lerp(1f, alpha, if (isNightMode) 0.75f else 0.5f)
    return copy(
        background = surface.copy(alpha = alpha),
        surface = surface.copy(alpha = alpha),
        surfaceDim = surfaceDim.copy(alpha = alpha),
        surfaceBright = surfaceBright.copy(alpha = alpha),
        surfaceVariant = surfaceVariant.copy(alpha = containerAlpha),
        onSurfaceVariant = onSurfaceVariant.blend(onSurface, 1f - alpha),
        surfaceContainerLowest = surfaceContainerLowest.copy(alpha = containerAlpha),
        surfaceContainerLow = surfaceContainerLow.copy(alpha = containerAlpha),
        surfaceContainer = surfaceContainer.copy(alpha = containerAlpha),
        surfaceContainerHigh = surfaceContainerHigh.copy(alpha = containerAlpha),
        surfaceContainerHighest = surfaceContainerHighest.copy(alpha = containerAlpha)
    )
}

@Composable
internal fun modifiedShapes(): Shapes {
    val shapes = MaterialTheme.shapes
    val shapesType = LocalSettingsState.current.shapesType

    return remember(shapes, shapesType) {
        derivedStateOf {
            shapes.copy(
                extraSmall = AutoCornersShape(
                    topStart = shapes.extraSmall.topStart,
                    topEnd = shapes.extraSmall.topEnd,
                    bottomEnd = shapes.extraSmall.bottomEnd,
                    bottomStart = shapes.extraSmall.bottomStart,
                    shapesType = shapesType
                ),
                small = AutoCornersShape(
                    topStart = shapes.small.topStart,
                    topEnd = shapes.small.topEnd,
                    bottomEnd = shapes.small.bottomEnd,
                    bottomStart = shapes.small.bottomStart,
                    shapesType = shapesType
                ),
                medium = AutoCornersShape(
                    topStart = shapes.medium.topStart,
                    topEnd = shapes.medium.topEnd,
                    bottomEnd = shapes.medium.bottomEnd,
                    bottomStart = shapes.medium.bottomStart,
                    shapesType = shapesType
                ),
                large = AutoCornersShape(
                    topStart = shapes.large.topStart,
                    topEnd = shapes.large.topEnd,
                    bottomEnd = shapes.large.bottomEnd,
                    bottomStart = shapes.large.bottomStart,
                    shapesType = shapesType
                ),
                extraLarge = AutoCornersShape(
                    topStart = shapes.extraLarge.topStart,
                    topEnd = shapes.extraLarge.topEnd,
                    bottomEnd = shapes.extraLarge.bottomEnd,
                    bottomStart = shapes.extraLarge.bottomStart,
                    shapesType = shapesType
                ),
                largeIncreased = AutoCornersShape(
                    topStart = shapes.largeIncreased.topStart,
                    topEnd = shapes.largeIncreased.topEnd,
                    bottomEnd = shapes.largeIncreased.bottomEnd,
                    bottomStart = shapes.largeIncreased.bottomStart,
                    shapesType = shapesType
                ),
                extraLargeIncreased = AutoCornersShape(
                    topStart = shapes.extraLargeIncreased.topStart,
                    topEnd = shapes.extraLargeIncreased.topEnd,
                    bottomEnd = shapes.extraLargeIncreased.bottomEnd,
                    bottomStart = shapes.extraLargeIncreased.bottomStart,
                    shapesType = shapesType
                ),
                extraExtraLarge = AutoCornersShape(
                    topStart = shapes.extraExtraLarge.topStart,
                    topEnd = shapes.extraExtraLarge.topEnd,
                    bottomEnd = shapes.extraExtraLarge.bottomEnd,
                    bottomStart = shapes.extraExtraLarge.bottomStart,
                    shapesType = shapesType
                )
            )
        }
    }.value
}

const val DisabledAlpha = 0.38f