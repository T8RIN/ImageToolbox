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

package com.t8rin.imagetoolbox.feature.widgets.presentation.components.rendering

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.alpha
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.density
import com.t8rin.imagetoolbox.core.ui.utils.helper.image_vector.toPainter
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.feature.widgets.R
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetLayout
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Path as ComposePath

internal data class WidgetColors(
    val background: Color,
    val icon: Color
) {
    constructor(context: Context) : this(
        background = Color(context.getColor(R.color.widget_background)),
        icon = Color(context.getColor(R.color.widget_icon))
    )
}

internal data class WidgetRender(
    val config: WidgetConfig,
    val bitmap: Bitmap,
    val targets: List<WidgetTarget>,
    val page: Int,
    val pageCount: Int
)

internal fun WidgetConfig.toolBackground(
    index: Int?,
    colors: WidgetColors
): Color {
    val customColor = index?.let { tools[it].background } ?: background
    val color = when {
        customColor != null -> Color(customColor)
        layout.hasContainer -> colors.icon.copy(alpha = 0.1f).compositeOver(
            container?.let { Color(it).copy(alpha = 1f) } ?: colors.background
        )

        else -> colors.background
    }
    return color.copy(alpha = color.alpha * buttonOpacity)
}

internal fun WidgetConfig.toolTint(
    index: Int,
    colors: WidgetColors
): Color = (tools[index].tint ?: tint)?.let { Color(it) } ?: colors.icon

private fun WidgetConfig.backgroundColor(color: Int): Int =
    ColorUtils.setAlphaComponent(color, (color.alpha * opacity).roundToInt())

internal fun renderWidget(
    context: Context,
    config: WidgetConfig,
    width: Int,
    height: Int,
    colors: WidgetColors,
    photos: List<Bitmap?>,
    page: Int,
    isLoading: Boolean = false
): WidgetRender {
    val bitmap = createBitmap(
        width = width,
        height = height
    )
    val canvas = Canvas(bitmap)
    val size = Size(width.toFloat(), height.toFloat())
    val density = context.density
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth =
            min(config.borderWidth * density.density, size.minDimension * config.scale / 4)
        color = config.borderColor ?: colors.icon.toArgb()
    }
    val geometry = config.geometry(
        size = size,
        page = page,
        borderWidth = border.strokeWidth
    )

    if (config.layout == WidgetLayout.Photo || config.layout == WidgetLayout.Slideshow) {
        val side = size.minDimension * config.scale
        val mask = shapePath(
            shape = widgetShapes[config.resolvedPhotoShape(page)].shape,
            center = size.center,
            size = Size(side, side),
            rotation = config.rotation,
            density = density
        )
        canvas.drawPhoto(
            photo = photos.firstOrNull(),
            mask = mask,
            config = config,
            background = config.backgroundColor(config.background ?: colors.background.toArgb()),
            border = border
        )
    } else {
        canvas.drawLayout(
            config = config,
            geometry = geometry,
            colors = colors,
            density = density,
            border = border,
            photos = photos,
            isLoading = isLoading
        )
    }

    return WidgetRender(
        config = config,
        bitmap = bitmap,
        targets = geometry.targets.map { it.normalized(size) },
        page = page,
        pageCount = geometry.pageCount
    )
}

private fun shapePath(
    shape: Shape,
    center: Offset,
    size: Size,
    rotation: Float,
    density: Density,
    fit: Boolean = true
): Path {
    val path = ComposePath().apply {
        addOutline(
            shape.createOutline(
                size = size,
                layoutDirection = LayoutDirection.Ltr,
                density = density
            )
        )
    }
    if (rotation == 0f || (shape == CircleShape && size.width == size.height)) {
        return path.asAndroidPath()
            .apply { offset(center.x - size.center.x, center.y - size.center.y) }
    }
    val matrix = Matrix().apply {
        setTranslate(-size.center.x, -size.center.y)
        postRotate(rotation)
    }
    path.asAndroidPath().transform(matrix)
    matrix.reset()
    if (fit) {
        val bounds = path.getBounds()
        val scale = minOf(1f, size.width / bounds.width, size.height / bounds.height)
        matrix.setTranslate(-bounds.center.x, -bounds.center.y)
        matrix.postScale(scale, scale)
    }
    matrix.postTranslate(center.x, center.y)
    return path.asAndroidPath().apply { transform(matrix) }
}

private fun Canvas.drawLayout(
    config: WidgetConfig,
    geometry: WidgetGeometry,
    colors: WidgetColors,
    density: Density,
    border: Paint,
    photos: List<Bitmap?>,
    isLoading: Boolean
) = withSave {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val panel = config.toolLayout
    val container = geometry.container
    val photoTools = config.layout == WidgetLayout.PhotoTools
    val borderWidth = border.strokeWidth
    if (container != null) {
        val center = container.center
        val path = when (config.layout) {
            WidgetLayout.PhotoTools -> Path().apply {
                val radius = container.minDimension * 0.15f
                addRoundRect(container.toAndroidRectF(), radius, radius, Path.Direction.CW)
            }

            else -> shapePath(
                shape = requireNotNull(panel).shape,
                center = center,
                size = container.size,
                rotation = geometry.rotation,
                density = density,
                fit = config.layout == WidgetLayout.Polygon || config.layout == WidgetLayout.Capsule
            )
        }
        fill.color = config.backgroundColor(config.container ?: colors.background.toArgb())
        drawPath(path, fill)
        if (border.strokeWidth > 0f) drawPath(path, border)
        if (isLoading && fill.alpha > 0) return@withSave
        if (photoTools) clipPath(path)
    }

    val canvas = ComposeCanvas(this)
    val scope = CanvasDrawScope()
    geometry.targets.forEach { target ->
        val photoIndex = target.photoIndex
        if (photoIndex != null) {
            if (isLoading) return@forEach
            val mask = shapePath(
                shape = widgetShapes[config.resolvedPhotoShape(photoIndex)].shape,
                center = target.bounds.center,
                size = target.bounds.size,
                rotation = if (photoTools) 0f else config.rotation,
                density = density
            )
            withSave {
                val bounds = target.bounds.toAndroidRectF()
                clipRect(bounds)
                if (photoTools) saveLayer(bounds, null)
                drawPhoto(
                    photo = photos.getOrNull(photoIndex),
                    mask = mask,
                    config = config,
                    background = if (photoTools) Color.Transparent.toArgb()
                    else config.backgroundColor(config.background ?: colors.background.toArgb()),
                    border = if (photoTools) null else border
                )
            }
            return@forEach
        }
        val index = target.toolIndex
        val center = target.bounds.center
        val side = target.bounds.minDimension
        val shape = when {
            index != null -> config.toolShape(index)
            config.layout == WidgetLayout.Honeycomb -> config.shape.takeIf { it >= 0 } ?: 9
            else -> 0
        }
        val hexagon = config.layout == WidgetLayout.Honeycomb && shape == 9
        val large = index != null && when (config.layout) {
            WidgetLayout.Featured -> config.featuredPosition(index) == 4
            WidgetLayout.Mosaic -> config.mosaicPosition(index) in listOf(0, 5)
            else -> false
        }
        val diameter = when {
            photoTools -> side
            container != null -> {
                val ratio = requireNotNull(panel).diameter
                val size = container.width * ratio * (1.12f - 0.12f * config.spacing)
                if (shape == 0) size else min(size, side)
            }

            hexagon -> min(width, height) * config.scale * 0.334f * (1f - 0.054f * config.spacing)
            config.layout == WidgetLayout.Single -> side * config.scale * 0.88f
            else -> {
                val gap = if (large) 0.027f else 0.054f
                val scale = if (config.layout == WidgetLayout.Honeycomb) 1f else config.scale
                side * scale * (1f - gap * config.spacing)
            }
        }

        if (container == null || index != null || photoTools) {
            val outline = if (container == null) min(borderWidth, diameter / 4) else 0f
            val length = diameter - outline
            val path = shapePath(
                shape = widgetShapes[shape].shape,
                center = center,
                size = Size(length, length),
                rotation = if (container == null || photoTools) config.rotation else 0f,
                density = density,
                fit = !hexagon
            )
            fill.color = config.toolBackground(
                index = index,
                colors = colors
            ).toArgb()
            drawPath(path, fill)
            if (outline > 0f) {
                border.strokeWidth = outline
                drawPath(path, border)
            }
        }

        if (isLoading) return@forEach

        if (index == null) {
            fill.color = config.tint ?: colors.icon.toArgb()
            fill.alpha = (fill.alpha * 0.55f).toInt()
            val delta = diameter * 0.082f
            for (x in -1..1 step 2) {
                for (y in -1..1 step 2) {
                    drawCircle(center.x + x * delta, center.y + y * delta, diameter * 0.054f, fill)
                }
            }
        } else {
            val tool = config.tools[index]
            val icon = Screen.entries.find { it.id == tool.id }?.icon ?: return@forEach
            val ratio = when {
                photoTools -> 0.415f
                container != null -> 0.53f
                config.layout == WidgetLayout.Single -> 0.6f
                large -> 0.352f
                else -> 0.375f
            }
            val iconSize = diameter * min(0.8f, ratio * config.iconScale * tool.iconScale)
            val painter = icon.toPainter(density)
            val tint = config.toolTint(
                index = index,
                colors = colors
            )
            scope.draw(
                density = density,
                layoutDirection = LayoutDirection.Ltr,
                canvas = canvas,
                size = Size(iconSize, iconSize)
            ) {
                translate(
                    left = center.x - iconSize / 2,
                    top = center.y - iconSize / 2
                ) {
                    with(painter) {
                        draw(
                            size = Size(iconSize, iconSize),
                            colorFilter = ColorFilter.tint(tint)
                        )
                    }
                }
            }
        }
    }
}