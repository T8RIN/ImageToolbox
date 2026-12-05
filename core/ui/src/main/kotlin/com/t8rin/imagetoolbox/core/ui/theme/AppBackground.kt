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

import android.app.WallpaperColors
import android.graphics.Bitmap
import android.os.Build
import android.view.ViewTreeObserver
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSimple
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.setOutline
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.asPainter
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import com.t8rin.dynamic.theme.ColorTuple
import com.t8rin.dynamic.theme.extractPrimaryColor
import com.t8rin.imagetoolbox.core.domain.model.GradientFill
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.GradientType
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.model.AppBackground
import com.t8rin.imagetoolbox.core.ui.utils.animation.AlphaEasing
import com.t8rin.imagetoolbox.core.ui.utils.helper.toBrush
import com.t8rin.imagetoolbox.core.ui.utils.helper.toModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt

val LocalAppBackgroundTransparency = staticCompositionLocalOf { mutableFloatStateOf(0f) }
val LocalAppBackgroundBlurRadius = staticCompositionLocalOf { mutableIntStateOf(0) }
val LocalAppBackgroundGradientPreview =
    staticCompositionLocalOf { mutableStateOf<GradientGeometry?>(null) }
internal val LocalAppBackgroundBackdrop = staticCompositionLocalOf<AppBackgroundBackdrop?> { null }

internal class AppBackgroundBackdrop(
    val layer: GraphicsLayer,
    val animateContainerColors: State<Boolean>
) {
    var coordinates by mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy())
        private set
    var rootCoordinates: LayoutCoordinates? = null
        private set
    var photoFrame: BackgroundFrame.Photo? = null

    fun updateCoordinates(coordinates: LayoutCoordinates) {
        rootCoordinates = coordinates.findRootCoordinates()
        this.coordinates = coordinates
    }
}

@Composable
internal fun rememberAppBackgroundBackdrop(animateContainerColors: State<Boolean>): AppBackgroundBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer, animateContainerColors) {
        AppBackgroundBackdrop(
            layer = layer,
            animateContainerColors = animateContainerColors
        )
    }
}

internal fun Modifier.recordAppBackground(backdrop: AppBackgroundBackdrop): Modifier =
    onGloballyPositioned(backdrop::updateCoordinates)
        .graphicsLayer()
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }

@Composable
fun Modifier.surfaceBackground(color: Color): Modifier =
    if (color.alpha > 0f && color.alpha < 1f && LocalAppBackgroundBackdrop.current != null) {
        appBackgroundBehind(tint = color)
    } else background(color)

@Composable
fun Modifier.appBackgroundSurface(
    color: Color,
    layerAlpha: Float = 1f
): Modifier = if (color.isSpecified && color.alpha < 1f) {
    appBackgroundBehind(tint = color, layerAlpha = layerAlpha)
} else this

@Composable
fun Modifier.appBackgroundBehind(
    shape: Shape = RectangleShape,
    tint: Color = Color.Transparent,
    layerAlpha: Float = 1f
): Modifier {
    val backdrop = LocalAppBackgroundBackdrop.current ?: return this
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    var rootCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val layer = if (shape == RectangleShape && layerAlpha == 1f) null else rememberGraphicsLayer()
    return onGloballyPositioned {
        rootCoordinates = it.findRootCoordinates()
        coordinates = it
    }.drawWithCache {
        val wallpaperToLocal = Matrix()
        val localToScreen = Matrix()
        val outline = shape.createOutline(size, layoutDirection, this)
        val bounds = outline.bounds
        val drawBackdrop: DrawScope.() -> Unit = {
            val source = backdrop.coordinates
            val target = coordinates
            if (source?.isAttached == true && target?.isAttached == true) {
                wallpaperToLocal.reset()
                if (rootCoordinates === backdrop.rootCoordinates) {
                    target.transformFrom(source, wallpaperToLocal)
                } else {
                    localToScreen.reset()
                    source.transformToScreen(wallpaperToLocal)
                    target.transformToScreen(localToScreen)
                    localToScreen.invert()
                    wallpaperToLocal *= localToScreen
                }
                withTransform({ transform(wallpaperToLocal) }) { drawLayer(backdrop.layer) }
            }
            if (tint.alpha > 0f) drawRect(tint, bounds.topLeft, bounds.size)
        }
        if (layer == null) {
            return@drawWithCache onDrawBehind {
                clipRect { drawBackdrop() }
            }
        }
        layer.setOutsets(
            left = ceil(-bounds.left).toInt().coerceAtLeast(0),
            top = ceil(-bounds.top).toInt().coerceAtLeast(0),
            right = ceil(bounds.right - size.width).toInt().coerceAtLeast(0),
            bottom = ceil(bounds.bottom - size.height).toInt().coerceAtLeast(0)
        )
        layer.setOutline(outline)
        layer.clip = true
        layer.alpha = layerAlpha
        val clipsInLayer = outline is Outline.Rectangle ||
                (outline is Outline.Rounded && outline.roundRect.isSimple)
        layer.compositingStrategy = if (clipsInLayer) CompositingStrategy.Auto
        else CompositingStrategy.Offscreen
        onDrawBehind {
            layer.record(block = drawBackdrop)
            drawLayer(layer)
        }
    }
}

val AppBackground.Photo.resourceId: Int?
    get() = when (this) {
        AppBackground.Photo.Coast -> R.raw.app_background_coast
        AppBackground.Photo.Hills -> R.raw.app_background_hills
        AppBackground.Photo.Mountains -> R.raw.app_background_mountains
        AppBackground.Photo.Forest -> R.raw.app_background_forest
        AppBackground.Photo.Sunset -> R.raw.app_background_sunset
        AppBackground.Photo.Desert -> R.raw.app_background_desert
        AppBackground.Photo.Arctic -> R.raw.app_background_arctic
        AppBackground.Photo.CherryBlossom -> R.raw.app_background_cherry_blossom
        AppBackground.Photo.Aurora -> R.raw.app_background_aurora
        AppBackground.Photo.Waterfall -> R.raw.app_background_waterfall
        AppBackground.Photo.Custom -> null
    }

@Composable
fun rememberAppBackgroundColors(background: AppBackground): ColorTuple? {
    val palette =
        background.gradient.palette.takeIf { background.mode == AppBackground.Mode.Gradient }
    val photo = if (palette == null) background.photo.resourceId ?: background.customPhoto else null
    val context = LocalContext.current

    return produceState<ColorTuple?>(null, palette, photo, context) {
        withContext(Dispatchers.Default) {
            val bitmap = if (palette != null) {
                val samples = IntArray(64) { palette.colorIntAt((it + 0.5) / 64) }
                Bitmap.createBitmap(samples, samples.size, 1, Bitmap.Config.ARGB_8888)
            } else {
                val request = ImageRequest.Builder(context)
                    .data(photo)
                    .size(256)
                    .allowHardware(false)
                    .precision(Precision.EXACT)
                    .build()
                (context.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()
            } ?: return@withContext null
            bitmap.runSuspendCatching { backgroundColorTuple() }.getOrNull()
        }?.let { value = it }
    }.value
}

private fun Bitmap.backgroundColorTuple(): ColorTuple {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return ColorTuple(extractPrimaryColor())

    val colors = WallpaperColors.fromBitmap(this)
    return ColorTuple(
        primary = Color(colors.primaryColor.toArgb()),
        secondary = colors.secondaryColor?.let { Color(it.toArgb()) },
        tertiary = colors.tertiaryColor?.let { Color(it.toArgb()) }
    )
}

@Composable
internal fun AppBackgroundLayer(
    background: AppBackground,
    backdrop: AppBackgroundBackdrop,
    parentBackdrop: AppBackgroundBackdrop?,
    modifier: Modifier
) {
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 1f)
    val gradient = background.gradient.takeIf { background.mode == AppBackground.Mode.Gradient }
    val photo =
        if (gradient == null) background.photo.resourceId ?: background.customPhoto else null
    val context = LocalContext.current
    val view = LocalView.current
    val windowSize = LocalWindowInfo.current.containerSize
    val initialFrame = remember {
        parentBackdrop?.photoFrame?.takeIf { it.matches(photo, windowSize) } ?: when {
            gradient != null -> BackgroundFrame.Gradient(gradient)
            photo != null && !view.isLaidOut -> null
            else -> BackgroundFrame.Empty
        }
    }
    val frame = produceState(initialFrame, gradient, photo, windowSize) {
        if (gradient != null) {
            backdrop.photoFrame = null
            value = BackgroundFrame.Gradient(gradient)
        } else if (photo != null && windowSize.width > 0 && windowSize.height > 0) {
            val cached = backdrop.photoFrame?.takeIf { it.matches(photo, windowSize) }
                ?: parentBackdrop?.photoFrame?.takeIf { it.matches(photo, windowSize) }
            val photoFrame = cached ?: run {
                val request = ImageRequest.Builder(context)
                    .data(photo)
                    .size(windowSize.width, windowSize.height)
                    .scale(Scale.FILL)
                    .precision(Precision.INEXACT)
                    .allowHardware(photo is Int)
                    .memoryCacheKeyExtra("appBackgroundSize", windowSize.toString())
                    .build()
                val result = context.imageLoader.execute(request) as? SuccessResult
                result?.let {
                    BackgroundFrame.Photo(
                        model = photo,
                        windowSize = windowSize,
                        painter = it.image.asPainter(context, FilterQuality.High)
                    )
                }
            }
            if (photoFrame != null) {
                backdrop.photoFrame = photoFrame
                value = photoFrame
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

    val transition = updateTransition(frame.key, label = "App background")
    val visible = remember { mutableStateListOf(frame) }
    if (transition.currentState == transition.targetState && visible.size > 1) {
        visible.removeAll { it.key != frame.key }
    }
    val index = visible.indexOfFirst { it.key == frame.key }
    if (index < 0) visible.add(frame) else if (visible[index] != frame) visible[index] = frame

    val layers = visible.map { current ->
        key(current.key) {
            val weight =
                transition.animateFloat({ tween(350, easing = AlphaEasing) }, label = "Weight") {
                    if (it == current.key) 1f else 0f
                }
            weight to rememberFrameLayer(current, surface, background.blurRadius)
        }
    }

    // Consumers replay this layer in other parts of the UI. Record only wallpaper primitives,
    // so a recycled layout node can never point back to the layer that contains it.
    Spacer(modifier.drawWithCache {
        if (size.isEmpty()) return@drawWithCache onDrawBehind {}
        val prepared = layers.map { (weight, prepare) -> weight to prepare() }
        onDrawBehind {
            var total = 0f
            prepared.forEach { (weight, layer) ->
                val alpha = weight.value
                if (alpha > 0f) {
                    total += alpha
                    layer.alpha = alpha / total
                    scale(
                        size.width / layer.size.width,
                        size.height / layer.size.height,
                        Offset.Zero
                    ) {
                        drawLayer(layer)
                    }
                }
            }
        }
    })
}

@Composable
private fun rememberFrameLayer(
    current: BackgroundFrame,
    surface: Color,
    savedRadius: Int
): CacheDrawScope.() -> GraphicsLayer {
    val preview = LocalAppBackgroundGradientPreview.current
    val blur = LocalAppBackgroundBlurRadius.current
    val full = rememberGraphicsLayer()
    val reduced = if (current is BackgroundFrame.Photo) rememberGraphicsLayer() else full
    val fill = (current as? BackgroundFrame.Gradient)?.fill
    val palette = remember(fill?.palette, fill?.type, blur) {
        derivedStateOf { fill?.appBackgroundPalette(blur.intValue) }
    }
    return {
        val radius =
            if (current is BackgroundFrame.Photo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blur.intValue
            } else 0
        val radiusPx = radius.dp.toPx()
        val divisor = when {
            radius == savedRadius || radiusPx < 12f -> 1
            radiusPx < 24f -> 2
            else -> 4
        }
        val layer = if (divisor == 1) full else reduced
        val sampleSize = IntSize(
            ceil(size.width / divisor).toInt(),
            ceil(size.height / divisor).toInt()
        )
        val scaleX = sampleSize.width / size.width
        val scaleY = sampleSize.height / size.height
        layer.clip = true
        layer.renderEffect = if (radius > 0) {
            BlurEffect(radiusPx * scaleX, radiusPx * scaleY, TileMode.Clamp)
        } else null
        layer.record(this, layoutDirection, sampleSize) {
            if (current !is BackgroundFrame.Photo || current.model !is Int) drawRect(surface)
            when (current) {
                is BackgroundFrame.Gradient -> {
                    val geometry = preview.value?.takeIf { it.type == current.fill.type }
                        ?: current.fill.geometry
                    drawRect(geometry.withPalette(checkNotNull(palette.value)).toBrush())
                }

                is BackgroundFrame.Photo -> with(current.painter) {
                    val factor = ContentScale.Crop.computeScaleFactor(intrinsicSize, size)
                    val scaled = Size(
                        intrinsicSize.width * factor.scaleX,
                        intrinsicSize.height * factor.scaleY
                    )
                    translate(
                        (size.width - scaled.width) / 2f,
                        (size.height - scaled.height) / 2f
                    ) {
                        draw(scaled)
                    }
                }

                BackgroundFrame.Empty -> Unit
            }
        }
        layer
    }
}

internal sealed interface BackgroundFrame {
    val key: Any get() = this

    data object Empty : BackgroundFrame
    data class Gradient(val fill: GradientFill) : BackgroundFrame {
        override val key = fill.type to fill.palette
    }
    class Photo(
        val model: Any,
        private val windowSize: IntSize,
        val painter: Painter
    ) : BackgroundFrame {
        fun matches(model: Any?, windowSize: IntSize): Boolean =
            this.model == model && this.windowSize == windowSize
    }
}

fun GradientFill.appBackgroundPalette(blurRadius: Int): GradientPalette =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        palette.blurForAppBackground(blurRadius, type == GradientType.Sweep)
    } else palette

internal fun GradientPalette.blurForAppBackground(radius: Int, sweep: Boolean): GradientPalette {
    if (radius <= 0) return this

    // Sample between the output stops so the two sides of a sweep seam have equal weight.
    val segments = 128
    val samples = sampleColors(segments * 2 + 1)
    val strength = radius.coerceIn(AppBackground.BlurRadiusRange).toDouble() /
            AppBackground.BlurRadiusRange.last
    // At full strength the kernel reaches across the gradient. A sweep spans a circumference.
    val sigma = strength * segments / 3.0 / (if (sweep) Math.PI else 1.0)
    val reach = ceil(3.0 * sigma).toInt()
    val weights = DoubleArray(2 * reach) { tap ->
        val distance = (tap - reach + 0.5) / sigma
        exp(-0.5 * distance * distance)
    }
    val weightSum = weights.sum()
    return GradientPalette.Custom(List(segments + 1) { stop ->
        var alpha = 0.0
        var red = 0.0
        var green = 0.0
        var blue = 0.0
        for (tap in weights.indices) {
            val index = 2 * (stop + tap - reach) + 1
            val sample = if (sweep) Math.floorMod(index, samples.lastIndex)
            else index.coerceIn(0, samples.lastIndex)
            val argb = samples[sample].colorInt
            val weight = weights[tap] * (argb ushr 24)
            alpha += weight
            red += weight * (argb ushr 16 and 255)
            green += weight * (argb ushr 8 and 255)
            blue += weight * (argb and 255)
        }
        if (alpha == 0.0) Color.Transparent.toModel()
        else Color(
            red = (red / alpha).roundToInt(),
            green = (green / alpha).roundToInt(),
            blue = (blue / alpha).roundToInt(),
            alpha = (alpha / weightSum).roundToInt()
        ).toModel()
    })
}