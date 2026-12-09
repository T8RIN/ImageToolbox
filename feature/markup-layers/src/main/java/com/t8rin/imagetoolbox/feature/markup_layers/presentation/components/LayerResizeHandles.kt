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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.RotateRight
import com.t8rin.imagetoolbox.core.resources.icons.TextFields
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.longPress
import com.t8rin.imagetoolbox.core.ui.widget.other.rememberAnimatedBorder
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.visibleGroupBounds
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
internal fun LayerResizeHandles(
    component: MarkupLayersComponent,
    activeLayer: UiMarkupLayer?,
    canvasScale: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val selected = activeLayer?.takeIf {
        !it.isLocked && !it.isBackground && it.state.isVisible && !it.state.isInEditMode
    }
    val currentLayer by rememberUpdatedState(selected)
    var pressed by remember(selected?.id) { mutableStateOf<LayerHandle?>(null) }
    var hint by remember(selected?.id) { mutableStateOf<HandleHint?>(null) }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .pointerInput(component, selected?.id, canvasScale, density) {
                if (currentLayer == null) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                    val layer = currentLayer ?: return@awaitEachGesture
                    val frame = layer.selectionFrame() ?: return@awaitEachGesture
                    val origin = Offset(size.width / 2f, size.height / 2f)
                    val start = down.position - origin
                    val handle = frame.handleAt(start, HandleTouchRadius.toPx() / canvasScale)
                        ?: return@awaitEachGesture

                    down.consume()
                    pressed = handle
                    if (handle == LayerHandle.FontSize || handle == LayerHandle.Rotate) {
                        hint = HandleHint(handle, start)
                    }
                    var update: ((Offset) -> Unit)? = null
                    val slop =
                        if (layer.type is LayerType.Text && !layer.isGroup && !handle.scalesLayer) {
                            0f
                        } else viewConfiguration.touchSlop / canvasScale
                    try {
                        do {
                            val change = awaitPointerEvent(PointerEventPass.Initial)
                                .changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            val point = change.position - origin
                            if (update == null && (point - start).getDistance() > slop) {
                                update = component.dragLayerHandle(
                                    handle = handle,
                                    layer = layer,
                                    frame = frame,
                                    start = start,
                                    density = density
                                )
                                component.beginHistoryTransaction()
                                haptics.longPress()
                            }
                            if (change.position != change.previousPosition) update?.invoke(point)
                            change.consume()
                        } while (change.pressed)
                    } finally {
                        pressed = null
                        if (update != null) component.commitHistoryTransaction()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
        AnimatedContent(
            targetState = selected,
            modifier = Modifier.matchParentSize(),
            transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) using null },
            contentKey = { it?.id }
        ) { layer ->
            if (layer != null) {
                SelectionFrame(
                    layer = layer,
                    canvasScale = canvasScale,
                    interactive = layer.id == selected?.id,
                    pressed = pressed.takeIf { layer.id == selected?.id }
                )
            }
        }
        hint?.let {
            if (selected != null) LayerHandleTooltip(it, selected, visible = pressed == it.handle)
        }
    }
}

private data class HandleHint(val handle: LayerHandle, val anchor: Offset)

@Composable
private fun LayerHandleTooltip(hint: HandleHint, layer: UiMarkupLayer, visible: Boolean) {
    val state = rememberTooltipState(isPersistent = true)
    LaunchedEffect(visible) {
        if (visible) state.show() else state.dismiss()
    }

    Box(Modifier.absoluteOffset { hint.anchor.round() }) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                positioning = TooltipAnchorPosition.Above,
                spacingBetweenTooltipAndAnchor = 72.dp
            ),
            state = state,
            enableUserInput = false,
            tooltip = {
                val rotating = hint.handle == LayerHandle.Rotate
                val title = stringResource(if (rotating) R.string.rotation else R.string.font)
                val locale = LocalConfiguration.current.locales[0]
                val percent = remember(locale) { NumberFormat.getPercentInstance(locale) }
                val value = if (rotating) {
                    "${layer.state.rotation.normalizeForUi().roundToInt()}°"
                } else {
                    val text = layer.type as? LayerType.Text ?: return@TooltipBox
                    percent.format(text.size.toDouble())
                }
                val widestLabel = if (rotating) "$title 360°" else "$title ${percent.format(1.0)}"
                val style = MaterialTheme.typography.labelLarge
                val measurer = rememberTextMeasurer()
                val width = remember(measurer, widestLabel, style) {
                    measurer.measure(widestLabel, style).size.width
                }
                PlainTooltip(shape = CircleShape) {
                    Text(
                        text = "$title $value",
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .widthIn(min = with(LocalDensity.current) { width.toDp() }),
                        style = style,
                        textAlign = TextAlign.Center
                    )
                }
            },
            content = {}
        )
    }
}

internal enum class LayerHandle(val x: Int, val y: Int) {
    TopLeft(-1, -1), Top(0, -1), Rotate(1, -1),
    Left(-1, 0), Right(1, 0),
    BottomLeft(-1, 1), Bottom(0, 1), BottomRight(1, 1), FontSize(-1, 1);

    val isCorner: Boolean get() = x != 0 && y != 0
    val scalesLayer: Boolean get() = isCorner && this != Rotate && this != FontSize

    fun positionIn(bounds: Rect): Offset = bounds.center + Offset(
        x = bounds.width * x / 2f,
        y = bounds.height * y / 2f
    )
}

internal data class LayerSelectionFrame(
    val bounds: Rect,
    val canvas: Rect,
    val rotation: Float,
    val handles: List<LayerHandle>
) {
    fun handleAt(point: Offset, touchRadius: Float): LayerHandle? {
        if (point !in canvas) return null
        val local = bounds.center + (point - bounds.center).rotateBy(-rotation)
        val dp = handleDp(touchRadius / HandleTouchRadius.value)
        var nearest: LayerHandle? = null
        var nearestDistance = (bounds.center - local).getDistanceSquared()
        for (handle in handles) {
            val distance = (handle.positionIn(bounds) - local).getDistanceSquared()
            if (distance < nearestDistance && distance <= touchRadius * touchRadius && isHandleVisible(
                    handle,
                    dp
                )
            ) {
                nearestDistance = distance
                nearest = handle
            }
        }
        return nearest
    }

    fun handleDp(screenDp: Float): Float = if (LayerHandle.FontSize in handles) {
        minOf(screenDp, bounds.size.minDimension / 32f)
    } else screenDp

    private fun isHandleVisible(handle: LayerHandle, dp: Float): Boolean {
        val center = pointOnCanvas(handle)
        if (center in canvas) return true
        if (handle == LayerHandle.Rotate || handle == LayerHandle.FontSize) {
            val closest = Offset(
                center.x.coerceIn(canvas.left, canvas.right),
                center.y.coerceIn(canvas.top, canvas.bottom)
            )
            return (center - closest).getDistance() <= bounds.buttonRadius(dp) + dp
        }

        fun strokeIntersects(start: Offset, end: Offset, radius: Float): Boolean {
            val a = center + start.rotateBy(rotation)
            val b = center + end.rotateBy(rotation)
            val clip = canvas.inflate(radius)
            if (maxOf(a.x, b.x) < clip.left || minOf(a.x, b.x) > clip.right) return false
            fun clippedY(point: Offset): Float {
                if (a.x == b.x) return point.y
                val x = point.x.coerceIn(clip.left, clip.right)
                return point.y + (x - point.x) * (b.y - a.y) / (b.x - a.x)
            }

            val y1 = clippedY(a)
            val y2 = clippedY(b)
            return maxOf(y1, y2) >= clip.top && minOf(y1, y2) <= clip.bottom
        }
        if (handle.isCorner) {
            val arm = bounds.cornerArms(dp)
            return strokeIntersects(Offset.Zero, Offset(-handle.x * arm.x, 0f), 3f * dp) ||
                    strokeIntersects(Offset.Zero, Offset(0f, -handle.y * arm.y), 3f * dp)
        }
        val half = handle.sideHalfLength(bounds, dp)
        return strokeIntersects(-half, half, 3.5f * dp)
    }

    fun pointOnCanvas(handle: LayerHandle): Offset =
        bounds.center + (handle.positionIn(bounds) - bounds.center).rotateBy(rotation)
}

internal fun UiMarkupLayer.selectionFrame(): LayerSelectionFrame? {
    val size = state.contentSize
    if (size.width <= 0 || size.height <= 0) return null

    val group = if (isGroup) visibleGroupBounds() ?: return null else null
    val localCenter = group?.center ?: Offset.Zero
    val center = state.offset + Offset(
        x = if (state.isFlippedHorizontally) -localCenter.x else localCenter.x,
        y = if (state.isFlippedVertically) -localCenter.y else localCenter.y
    ).rotateBy(state.rotation) * state.scale
    val width = group?.let { it.right - it.left } ?: size.width.toFloat()
    val height = group?.let { it.bottom - it.top } ?: size.height.toFloat()
    val extent = Size(width, height) * state.scale
    val halfCanvas = Offset(state.canvasSize.width / 2f, state.canvasSize.height / 2f)
    return LayerSelectionFrame(
        bounds = Rect(center - Offset(extent.width, extent.height) / 2f, extent),
        canvas = Rect(-halfCanvas, halfCanvas),
        rotation = state.rotation,
        handles = when {
            isGroup -> CornerHandles
            type is LayerType.Text -> TextHandles
            type is LayerType.Shape -> ShapeHandles
            else -> CornerHandles
        }
    )
}

@Composable
private fun SelectionFrame(
    layer: UiMarkupLayer,
    canvasScale: Float,
    interactive: Boolean,
    pressed: LayerHandle?
) {
    val selection by remember(layer) { derivedStateOf(layer::selectionFrame) }
    val frame = selection ?: return
    val colors = MaterialTheme.colorScheme
    val groupBorder = if (layer.isGroup) rememberAnimatedBorder() else null
    val rotateIcon = rememberVectorPainter(Icons.Rounded.RotateRight)
    val fontIcon = rememberVectorPainter(Icons.Rounded.TextFields)
    val iconTint = ColorFilter.tint(colors.onPrimary)
    val corner = remember { Path() }
    val handleScales = frame.handles.map { handle ->
        animateFloatAsState(if (pressed == handle) 1.25f else 1f)
    }

    val radius = with(LocalDensity.current) { HandleTouchRadius.toPx() } / canvasScale
    val modifier = remember(frame, interactive, radius) {
        if (interactive) {
            frame.handles.fold(Modifier.fillMaxSize()) { modifier, handle ->
                modifier.systemGestureExclusion { coordinates ->
                    Rect(coordinates.size.toSize().center + frame.pointOnCanvas(handle), radius)
                }
            }
        } else Modifier.fillMaxSize()
    }

    Canvas(modifier.layerTapScale(layer)) {
        val current = selection ?: return@Canvas
        val rect = current.bounds.translate(center)
        val screenDp = 1.dp.toPx() / canvasScale
        val dp = current.handleDp(screenDp)
        rotate(current.rotation, rect.center) {
            if (groupBorder != null) {
                drawRect(colors.primary, rect.topLeft, rect.size, style = Stroke(1.5f * dp))
                drawRect(
                    color = colors.primaryContainer,
                    topLeft = rect.topLeft,
                    size = rect.size,
                    style = Stroke(1.5f * dp, pathEffect = groupBorder)
                )
            }
            frame.handles.forEachIndexed { index, handle ->
                val position = handle.positionIn(rect)
                val scale = handleScales[index].value
                when {
                    handle == LayerHandle.Rotate || handle == LayerHandle.FontSize -> {
                        val icon = if (handle == LayerHandle.Rotate) rotateIcon else fontIcon
                        val radius = rect.buttonRadius(dp) * scale
                        drawCircle(colors.onPrimary, radius + dp, position)
                        drawCircle(colors.primary, radius, position)
                        val iconSize = radius * 1.6f
                        translate(position.x - iconSize / 2f, position.y - iconSize / 2f) {
                            with(icon) { draw(Size(iconSize, iconSize), colorFilter = iconTint) }
                        }
                    }

                    handle.isCorner -> {
                        val arm = rect.cornerArms(dp) * scale
                        corner.rewind()
                        corner.moveTo(position.x, position.y - handle.y * arm.y)
                        corner.lineTo(position.x, position.y)
                        corner.lineTo(position.x - handle.x * arm.x, position.y)
                        drawPath(
                            path = corner,
                            color = colors.onPrimary,
                            style = Stroke(6f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = corner,
                            color = colors.primary,
                            style = Stroke(
                                3.5f * dp,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    else -> {
                        val half = handle.sideHalfLength(rect, dp)
                        drawSideHandle(position, half * scale, dp, colors.primary, colors.onPrimary)
                    }
                }
            }
        }
    }
}

private fun Rect.buttonRadius(dp: Float) = minOf(9f * dp, height / 5f, width / 5f)

private fun Rect.cornerArms(dp: Float) =
    Offset(minOf(12f * dp, width / 5f), minOf(12f * dp, height / 5f))

private fun LayerHandle.sideHalfLength(rect: Rect, dp: Float) = if (x == 0) {
    Offset(minOf(8f * dp, rect.width / 7f), 0f)
} else Offset(0f, minOf(8f * dp, rect.height / 7f))

private fun DrawScope.drawSideHandle(
    center: Offset,
    halfLength: Offset,
    dp: Float,
    color: Color,
    outline: Color
) {
    drawLine(outline, center - halfLength, center + halfLength, 7f * dp, StrokeCap.Round)
    drawLine(color, center - halfLength, center + halfLength, 4.5f * dp, StrokeCap.Round)
}

private val TextHandles = LayerHandle.entries - LayerHandle.BottomLeft
private val ShapeHandles = LayerHandle.entries - LayerHandle.FontSize
private val CornerHandles = ShapeHandles.filter(LayerHandle::isCorner)
private val HandleTouchRadius = 24.dp
