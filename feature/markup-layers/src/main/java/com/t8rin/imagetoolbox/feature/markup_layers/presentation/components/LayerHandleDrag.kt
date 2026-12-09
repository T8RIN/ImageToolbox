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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.MinTextBoxSize
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.ShapeContentInsetDp
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.resolveShapeLayerRenderData
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.ShapeMode
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.applyGroupGlobalChanges
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.uiCornerRadiusPercent
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent
import kotlin.math.atan2
import kotlin.math.roundToInt

internal fun MarkupLayersComponent.dragLayerHandle(
    handle: LayerHandle,
    layer: UiMarkupLayer,
    frame: LayerSelectionFrame,
    start: Offset,
    density: Density
): (Offset) -> Unit {
    val state = layer.state
    val canvas = state.canvasSize
    val scale = state.scale
    val rotation = state.rotation
    val offset = state.offset
    val text = (layer.type as? LayerType.Text)?.takeUnless { layer.isGroup }
    val shape = layer.type as? LayerType.Shape
    when {
        !handle.isCorner && shape != null -> return layer.dragShapeSide(
            shape = shape,
            handle = handle,
            start = start,
            inset = with(density) { ShapeContentInsetDp.dp.toPx() }
        ) { updateType(layer.id, it) }

        handle.scalesLayer -> {
            val diagonal = (frame.pointOnCanvas(handle) - frame.bounds.center) * 2f
            val opposite = frame.bounds.center - diagonal / 2f
            return { point ->
                val drag = point - start
                val projection =
                    (drag.x * diagonal.x + drag.y * diagonal.y) / diagonal.getDistanceSquared()
                setLayerScale(layer, scale * (1f + projection), commitToHistory = false)
                val center = opposite + (offset - opposite) * (state.scale / scale)
                moveLayerBy(layer, center - state.offset, commitToHistory = false)
            }
        }

        text != null && handle != LayerHandle.Rotate -> {
            val initial = state.contentSize
            if (handle == LayerHandle.FontSize) {
                val reference = minOf(canvas.width, canvas.height) * scale
                var resizedText: LayerType.Text = text
                return { point ->
                    val distance = start.y - point.y
                    val size =
                        (text.size + distance / reference).coerceIn(LayerType.Text.FontScaleRange)
                    resizedText = resizedText.withFontSize(size, state)
                    updateType(layer.id, resizedText)
                }
            }

            val horizontal = handle.x != 0
            val extent = if (horizontal) initial.width else initial.height
            val min = with(density) { MinTextBoxSize.roundToPx() }.coerceAtMost(extent)
            return { point ->
                val delta = (point - start).rotateBy(-rotation)
                val distance = delta.x * handle.x + delta.y * handle.y
                val value = (extent + distance / scale).roundToInt().coerceAtLeast(min)
                val type = when {
                    value == extent -> text
                    horizontal -> text.copy(widthRatio = value.toFloat() / canvas.width)
                    else -> text.copy(
                        widthRatio = text.widthRatio ?: (initial.width.toFloat() / canvas.width),
                        heightRatio = value.toFloat() / canvas.height
                    )
                }
                val size = if (horizontal) IntSize(value, initial.height) else IntSize(
                    initial.width,
                    value
                )
                layer.anchorSideResize(initial, size, offset, handle)
                updateType(layer.id, type)
            }
        }

        else -> {
            val pivot = frame.bounds.center
            var previous = start - pivot
            var degrees = 0f
            return rotate@{ point ->
                val next = point - pivot
                if (next.getDistanceSquared() < 1f) return@rotate
                val angle = atan2(
                    previous.x * next.y - previous.y * next.x,
                    previous.x * next.x + previous.y * next.y
                )
                degrees += Math.toDegrees(angle.toDouble()).toFloat()
                previous = next

                val rotationChange = rotation + degrees - state.rotation
                val offsetChange = pivot + (offset - pivot).rotateBy(degrees) - state.offset
                if (layer.isGroup) {
                    layer.applyGroupGlobalChanges(
                        offsetChange = offsetChange,
                        rotationChange = rotationChange
                    )
                } else {
                    state.applyGlobalChanges(
                        parentMaxWidth = canvas.width,
                        parentMaxHeight = canvas.height,
                        contentSize = state.contentSize,
                        cornerRadiusPercent = layer.uiCornerRadiusPercent(),
                        zoomChange = 1f,
                        offsetChange = offsetChange,
                        rotationChange = rotationChange
                    )
                }
            }
        }
    }
}

internal fun LayerType.Text.withFontSize(size: Float, state: EditBoxState): LayerType.Text {
    if (size == this.size) return this
    val box = state.contentSize
    val canvas = state.canvasSize
    if (box.width <= 0 || box.height <= 0 || canvas.width <= 0 || canvas.height <= 0) {
        return copy(size = size)
    }
    return copy(
        size = size,
        widthRatio = widthRatio ?: (box.width.toFloat() / canvas.width),
        heightRatio = heightRatio ?: (box.height.toFloat() / canvas.height)
    )
}

internal fun UiMarkupLayer.dragShapeSide(
    shape: LayerType.Shape,
    handle: LayerHandle,
    start: Offset,
    inset: Float,
    onShapeChange: (LayerType.Shape) -> Unit
): (Offset) -> Unit {
    val canvas = state.canvasSize
    val reference = minOf(canvas.width, canvas.height).toFloat()
    val horizontal = handle.x != 0
    val thickness = !horizontal && shape.shapeMode == ShapeMode.Line
    val initialValue = when {
        thickness -> shape.strokeWidth
        horizontal -> shape.widthRatio
        else -> shape.heightRatio
    }
    val units = if (thickness) 1f else reference
    val range = if (thickness) LayerType.Shape.StrokeWidthRange else LayerType.Shape.SizeRatioRange
    val initialSize = state.contentSize
    val offset = state.offset
    val rotation = state.rotation
    val scale = state.scale
    var lastValue = initialValue
    var size = initialSize
    return drag@{ point ->
        val delta = (point - start).rotateBy(-rotation)
        val distance = delta.x * handle.x + delta.y * handle.y
        val requested = initialValue + distance / (units * scale)
        val value = requested.coerceIn(range)
        val excess = (requested - value) * units * scale
        if (value == lastValue && excess == 0f && state.scale == scale) return@drag

        if (value != lastValue) {
            val type = when {
                thickness -> shape.copy(strokeWidth = value)
                horizontal -> shape.copy(widthRatio = value)
                else -> shape.copy(heightRatio = value)
            }
            val data = resolveShapeLayerRenderData(
                type = type,
                referenceSize = reference,
                maxWidth = canvas.width.toFloat(),
                maxHeight = canvas.height.toFloat(),
                contentInsetPx = inset
            )
            size = IntSize(data.width.roundToInt(), data.height.roundToInt())
            onShapeChange(type)
            lastValue = value
        }
        val extent = if (horizontal) size.width else size.height
        val targetScale = state.coerceInteractiveScale(scale + excess / extent)
        anchorSideResize(initialSize, size, offset, handle, scale, targetScale)
    }
}

private fun UiMarkupLayer.anchorSideResize(
    initialSize: IntSize,
    size: IntSize,
    initialOffset: Offset,
    handle: LayerHandle,
    initialScale: Float = state.scale,
    targetScale: Float = initialScale
) {
    val delta = Offset(
        x = (size.width * targetScale - initialSize.width * initialScale) * handle.x,
        y = (size.height * targetScale - initialSize.height * initialScale) * handle.y
    )
    val center = initialOffset + (delta / 2f).rotateBy(state.rotation)
    state.applyGlobalChanges(
        parentMaxWidth = state.canvasSize.width,
        parentMaxHeight = state.canvasSize.height,
        contentSize = size,
        cornerRadiusPercent = uiCornerRadiusPercent(),
        zoomChange = targetScale / state.scale,
        offsetChange = center - state.offset,
        rotationChange = 0f
    )
}

private fun MarkupLayersComponent.updateType(id: Long, type: LayerType) {
    val index = layers.indexOfFirst { it.id == id }
    val layer = layers.getOrNull(index) ?: return
    if (layer.type != type) updateLayerAt(index, layer.copy(type = type), commitToHistory = false)
}