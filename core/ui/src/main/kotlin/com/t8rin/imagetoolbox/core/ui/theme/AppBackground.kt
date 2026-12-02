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

import android.view.ViewTreeObserver
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.setOutline
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import coil3.compose.asPainter
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Scale
import com.t8rin.imagetoolbox.core.domain.model.GradientFill
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.ui.utils.animation.AlphaEasing
import com.t8rin.imagetoolbox.core.ui.utils.helper.toBrush
import kotlin.math.ceil

val LocalAppBackgroundTransparency = staticCompositionLocalOf { mutableFloatStateOf(0f) }
val LocalAppBackgroundGradientPreview =
    staticCompositionLocalOf { mutableStateOf<GradientGeometry?>(null) }
internal val LocalAppBackgroundBackdrop = staticCompositionLocalOf<AppBackgroundBackdrop?> { null }

internal class AppBackgroundBackdrop(val layer: GraphicsLayer) {
    var coordinates by mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy())
}

@Composable
internal fun rememberAppBackgroundBackdrop(): AppBackgroundBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { AppBackgroundBackdrop(layer) }
}

internal fun Modifier.recordAppBackground(backdrop: AppBackgroundBackdrop): Modifier =
    onGloballyPositioned { backdrop.coordinates = it }.drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

@Composable
fun appBackgroundSurface(
    color: Color,
    layerAlpha: Float = 1f
): Modifier = if (color.isSpecified && color.alpha < 1f) {
    Modifier.appBackgroundBehind(tint = color, layerAlpha = layerAlpha)
} else Modifier

@Composable
fun Modifier.appBackgroundBehind(
    shape: Shape = RectangleShape,
    tint: Color = Color.Transparent,
    layerAlpha: Float = 1f
): Modifier {
    val backdrop = LocalAppBackgroundBackdrop.current ?: return this
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    val layer = rememberGraphicsLayer()
    return onGloballyPositioned { coordinates = it }.drawWithCache {
        val wallpaperToLocal = Matrix()
        val localToScreen = Matrix()
        val outline = shape.createOutline(size, layoutDirection, this)
        val bounds = outline.bounds
        layer.setOutsets(
            left = ceil(-bounds.left).toInt().coerceAtLeast(0),
            top = ceil(-bounds.top).toInt().coerceAtLeast(0),
            right = ceil(bounds.right - size.width).toInt().coerceAtLeast(0),
            bottom = ceil(bounds.bottom - size.height).toInt().coerceAtLeast(0)
        )
        layer.setOutline(outline)
        layer.clip = true
        layer.alpha = layerAlpha
        layer.compositingStrategy = if (shape == RectangleShape) CompositingStrategy.Auto
        else CompositingStrategy.Offscreen
        onDrawBehind {
            val source = backdrop.coordinates
            val target = coordinates
            layer.record {
                if (source?.isAttached == true && target?.isAttached == true) {
                    wallpaperToLocal.reset()
                    localToScreen.reset()
                    source.transformToScreen(wallpaperToLocal)
                    target.transformToScreen(localToScreen)
                    localToScreen.invert()
                    wallpaperToLocal *= localToScreen
                    withTransform({ transform(wallpaperToLocal) }) { drawLayer(backdrop.layer) }
                }
                if (tint.alpha > 0f) drawRect(tint, bounds.topLeft, bounds.size)
            }
            drawLayer(layer)
        }
    }
}

@get:DrawableRes
val AppBackground.Photo.drawable: Int?
    get() = when (this) {
        AppBackground.Photo.Coast -> R.drawable.app_background_coast
        AppBackground.Photo.Hills -> R.drawable.app_background_hills
        AppBackground.Photo.Mountains -> R.drawable.app_background_mountains
        AppBackground.Photo.Forest -> R.drawable.app_background_forest
        AppBackground.Photo.Sunset -> R.drawable.app_background_sunset
        AppBackground.Photo.Custom -> null
    }

@Composable
internal fun AppBackgroundLayer(
    background: AppBackground,
    modifier: Modifier
) {
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 1f)
    val gradient = background.gradient.takeIf { background.mode == AppBackground.Mode.Gradient }
    val photo = if (gradient == null) background.photo.drawable ?: background.customPhoto else null
    val context = LocalContext.current
    val view = LocalView.current
    val size = LocalWindowInfo.current.containerSize
    val initialFrame = remember {
        when {
            gradient != null -> BackgroundFrame.Gradient(gradient)
            photo != null && !view.isLaidOut -> null
            else -> BackgroundFrame.Empty
        }
    }
    val frame = produceState(initialFrame, gradient, photo, size) {
        if (gradient != null) {
            value = BackgroundFrame.Gradient(gradient)
        } else if (photo != null && size.width > 0 && size.height > 0) {
            val request = ImageRequest.Builder(context)
                .data(photo)
                .size(size.width, size.height)
                .scale(Scale.FILL)
                .precision(Precision.INEXACT)
                .memoryCacheKeyExtra("appBackgroundSize", size.toString())
                .build()
            val result = context.imageLoader.execute(request)
            if (result is SuccessResult) {
                value = BackgroundFrame.Photo(result.image.asPainter(context, FilterQuality.High))
            } else if (value == null) {
                value = BackgroundFrame.Empty
            }
        }
    }.value

    if (frame == null) {
        DisposableEffect(view) {
            val observer = view.viewTreeObserver
            val listener = ViewTreeObserver.OnPreDrawListener { false }
            observer.addOnPreDrawListener(listener)
            onDispose {
                if (observer.isAlive) observer.removeOnPreDrawListener(listener)
                else view.viewTreeObserver.removeOnPreDrawListener(listener)
            }
        }
        return
    }

    AnimatedContent(
        targetState = frame,
        contentKey = { if (it is BackgroundFrame.Gradient) it.fill.type to it.fill.palette else it },
        transitionSpec = {
            fadeIn(
                tween(
                    350,
                    easing = AlphaEasing
                )
            ) togetherWith ExitTransition.KeepUntilTransitionsFinished
        },
        modifier = modifier
    ) { current ->
        val fill = when (current) {
            is BackgroundFrame.Gradient -> {
                val preview = LocalAppBackgroundGradientPreview.current
                Modifier.drawWithCache {
                    val geometry = preview.value?.takeIf { it.type == current.fill.type }
                    val brush =
                        (geometry?.withPalette(current.fill.palette) ?: current.fill).toBrush()
                    onDrawBehind { drawRect(brush) }
                }
            }

            is BackgroundFrame.Photo -> Modifier
                .clipToBounds()
                .paint(
                    painter = current.painter,
                    sizeToIntrinsics = false,
                    contentScale = ContentScale.Crop
                )

            BackgroundFrame.Empty -> Modifier
        }
        Box(Modifier.fillMaxSize().background(surface).then(fill))
    }
}

private sealed interface BackgroundFrame {
    data object Empty : BackgroundFrame
    data class Gradient(val fill: GradientFill) : BackgroundFrame
    class Photo(val painter: Painter) : BackgroundFrame
}