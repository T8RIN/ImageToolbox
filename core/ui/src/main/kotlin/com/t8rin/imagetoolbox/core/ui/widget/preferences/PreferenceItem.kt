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

package com.t8rin.imagetoolbox.core.ui.widget.preferences

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.provider.isInsideParentContainer
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults

private val DefaultStartTransition: AnimatedContentTransitionScope<ImageVector>.() -> ContentTransform =
    {
        fadeIn() + scaleIn() + slideInVertically() togetherWith fadeOut() + scaleOut() + slideOutVertically() using SizeTransform(
            clip = false
        )
    }

private val DefaultEndTransition: AnimatedContentTransitionScope<ImageVector>.() -> ContentTransform =
    {
        fadeIn() + scaleIn() togetherWith fadeOut() + scaleOut() using SizeTransform(clip = false)
    }


@Composable
fun PreferenceItem(
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    title: String,
    enabled: Boolean = true,
    subtitle: String? = null,
    startIcon: ImageVector? = null,
    endIcon: ImageVector? = null,
    autoShadowElevation: Dp = 1.dp,
    shape: Shape = ShapeDefaults.default,
    pressedShape: Shape = ShapeDefaults.pressed,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = contentColorFor(backgroundColor = containerColor),
    overrideIconShapeContentColor: Boolean = false,
    drawStartIconContainer: Boolean = true,
    titleFontStyle: TextStyle = PreferenceItemDefaults.TitleFontStyle,
    animateTitle: Boolean = true,
    subtitleFontStyle: TextStyle = PreferenceItemDefaults.SubtitleFontStyle,
    startIconTransitionSpec: AnimatedContentTransitionScope<ImageVector>.() -> ContentTransform = DefaultStartTransition,
    endIconTransitionSpec: AnimatedContentTransitionScope<ImageVector>.() -> ContentTransform = DefaultEndTransition,
    onDisabledClick: (() -> Unit)? = null,
    placeBottomContentInside: Boolean = false,
    bottomContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
) {
    val targetIcon: (@Composable () -> Unit)? = if (startIcon == null) null else {
        {
            AnimatedContent(
                targetState = startIcon,
                transitionSpec = startIconTransitionSpec
            ) { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = null
                )
            }
        }
    }
    val targetEndIcon: (@Composable () -> Unit)? = if (endIcon == null) null else {
        {
            Box {
                AnimatedContent(
                    targetState = endIcon,
                    transitionSpec = endIconTransitionSpec
                ) { endIcon ->
                    Icon(
                        imageVector = endIcon,
                        contentDescription = null
                    )
                }
            }
        }
    }

    PreferenceItemOverload(
        autoShadowElevation = autoShadowElevation,
        contentColor = contentColor,
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        title = title,
        subtitle = subtitle,
        startIcon = targetIcon,
        endIcon = targetEndIcon,
        overrideIconShapeContentColor = overrideIconShapeContentColor,
        shape = shape,
        pressedShape = pressedShape,
        containerColor = containerColor,
        modifier = modifier,
        titleFontStyle = titleFontStyle,
        animateTitle = animateTitle,
        subtitleFontStyle = subtitleFontStyle,
        onDisabledClick = onDisabledClick,
        drawStartIconContainer = drawStartIconContainer,
        placeBottomContentInside = placeBottomContentInside,
        bottomContent = bottomContent
    )
}


object PreferenceItemDefaults {

    internal val SubtitleColor: Color
        @Composable
        get() {
            val surfaceAlpha = MaterialTheme.colorScheme.surface.alpha
            val alpha = lerp(1f, 0.5f, surfaceAlpha)
            return LocalContentColor.current.copy(
                alpha = if (isInsideParentContainer && !LocalSettingsState.current.isNightMode) {
                    lerp(1f, alpha, surfaceAlpha)
                } else alpha
            )
        }

    val TitleFontStyle: TextStyle
        @Composable
        get() = LocalTextStyle.current.copy(
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 18.sp
        )

    val SubtitleFontStyle: TextStyle
        @Composable
        get() = LocalTextStyle.current.copy(
            fontSize = 12.sp,
            textAlign = TextAlign.Start,
            fontWeight = FontWeight.Normal,
            lineHeight = 14.sp
        )

    val SubtitleFontStyleMedium: TextStyle
        @Composable
        get() = LocalTextStyle.current.copy(
            fontSize = 13.5.sp,
            textAlign = TextAlign.Start,
            fontWeight = FontWeight.Normal,
            lineHeight = 15.sp
        )


    val TitleFontStyleCentered: TextStyle
        @Composable
        get() = TitleFontStyle.copy(
            textAlign = TextAlign.Center
        )

    val TitleFontStyleCenteredSmall: TextStyle
        @Composable
        get() = TitleFontStyleSmall.copy(
            textAlign = TextAlign.Center
        )

    val TitleFontStyleSmall: TextStyle
        @Composable
        get() = LocalTextStyle.current.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 16.sp,
            textAlign = TextAlign.Start
        )

}