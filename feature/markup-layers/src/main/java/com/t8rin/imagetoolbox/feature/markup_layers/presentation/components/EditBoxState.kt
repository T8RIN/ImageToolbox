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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.fastCoerceIn
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class EditBoxState(
    scale: Float = 1f,
    rotation: Float = 0f,
    isFlippedHorizontally: Boolean = false,
    isFlippedVertically: Boolean = false,
    offset: Offset = Offset.Zero,
    alpha: Float = 1f,
    isActive: Boolean = false,
    canvasSize: IntegerSize = IntegerSize.Zero,
    contentSize: IntSize = IntSize.Zero,
    isVisible: Boolean = true,
    coerceToBounds: Boolean = true,
    isInEditMode: Boolean = false,
) {
    fun copy(
        scale: Float = this.scale,
        rotation: Float = this.rotation,
        isFlippedHorizontally: Boolean = this.isFlippedHorizontally,
        isFlippedVertically: Boolean = this.isFlippedVertically,
        offset: Offset = this.offset,
        alpha: Float = this.alpha,
        isActive: Boolean = this.isActive,
        canvasSize: IntegerSize = this.canvasSize,
        contentSize: IntSize = this.contentSize,
        isVisible: Boolean = this.isVisible,
        coerceToBounds: Boolean = this.coerceToBounds,
        isInEditMode: Boolean = this.isInEditMode,
    ): EditBoxState = EditBoxState(
        scale = scale,
        rotation = rotation,
        isFlippedHorizontally = isFlippedHorizontally,
        isFlippedVertically = isFlippedVertically,
        offset = offset,
        alpha = alpha,
        isActive = isActive,
        canvasSize = canvasSize,
        contentSize = contentSize,
        isVisible = isVisible,
        coerceToBounds = coerceToBounds,
        isInEditMode = isInEditMode
    ).also { copied ->
        copied.preserveGeometryOnNextCanvasResize = preserveGeometryOnNextCanvasResize
    }

    private var tapAnimation by mutableStateOf<Animatable<Float, AnimationVector1D>?>(null)
    internal val tapScale get() = tapAnimation?.value ?: 1f

    internal suspend fun animateTap() {
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return
        val animation = Animatable(tapScale)
        tapAnimation = animation
        try {
            animation.animateTo(0.98f)
            animation.animateTo(1.02f)
            animation.animateTo(1f)
        } finally {
            if (tapAnimation === animation) tapAnimation = null
        }
    }

    var isActive by mutableStateOf(isActive)
        internal set

    var isInEditMode by mutableStateOf(isInEditMode)
        internal set

    private val _isVisible = mutableStateOf(isVisible)

    var isVisible: Boolean
        get() = _isVisible.value
        internal set(value) {
            if (!value) {
                isActive = false
            }
            _isVisible.value = value
        }

    fun activate() {
        isActive = true
    }

    fun deactivate() {
        isActive = false
    }

    internal fun applyChanges(
        parentMaxWidth: Int,
        parentMaxHeight: Int,
        contentSize: IntSize,
        cornerRadiusPercent: Int,
        zoomChange: Float,
        offsetChange: Offset,
        rotationChange: Float
    ) {
        applyChangeSet(
            parentMaxWidth = parentMaxWidth,
            parentMaxHeight = parentMaxHeight,
            contentSize = contentSize,
            cornerRadiusPercent = cornerRadiusPercent,
            zoomChange = zoomChange,
            offsetChange = (offsetChange * scale).rotateBy(rotation),
            rotationChange = rotationChange
        )
    }

    internal fun applyGlobalChanges(
        parentMaxWidth: Int,
        parentMaxHeight: Int,
        contentSize: IntSize,
        cornerRadiusPercent: Int,
        zoomChange: Float,
        offsetChange: Offset,
        rotationChange: Float
    ) {
        applyChangeSet(
            parentMaxWidth = parentMaxWidth,
            parentMaxHeight = parentMaxHeight,
            contentSize = contentSize,
            cornerRadiusPercent = cornerRadiusPercent,
            zoomChange = zoomChange,
            offsetChange = offsetChange,
            rotationChange = rotationChange
        )
    }

    private fun applyChangeSet(
        parentMaxWidth: Int,
        parentMaxHeight: Int,
        contentSize: IntSize,
        cornerRadiusPercent: Int,
        zoomChange: Float,
        offsetChange: Offset,
        rotationChange: Float
    ) {
        rotation += rotationChange
        scale = coerceInteractiveScale(scale * zoomChange)

        val halfExtents = contentSize.rotatedHalfExtents(
            degrees = rotation,
            cornerRadiusPercent = cornerRadiusPercent
        )
        val halfParentWidth = parentMaxWidth / 2f
        val halfParentHeight = parentMaxHeight / 2f
        val maxX = (halfParentWidth - halfExtents.x * scale).absoluteValue
        val maxY = (halfParentHeight - halfExtents.y * scale).absoluteValue

        offset = Offset(
            x = (offset.x + offsetChange.x).coerceIn(-maxX, maxX, coerceToBounds),
            y = (offset.y + offsetChange.y).coerceIn(-maxY, maxY, coerceToBounds),
        )
    }

    private fun Float.coerceIn(
        minimumValue: Float,
        maximumValue: Float,
        enable: Boolean
    ) = if (enable) coerceIn(minimumValue, maximumValue) else this

    var scale by mutableFloatStateOf(scale)
        internal set

    var rotation by mutableFloatStateOf(rotation)
        internal set

    var isFlippedHorizontally by mutableStateOf(isFlippedHorizontally)
        internal set

    var isFlippedVertically by mutableStateOf(isFlippedVertically)
        internal set

    var offset by mutableStateOf(offset)
        internal set

    var alpha by mutableFloatStateOf(alpha)
        internal set

    var coerceToBounds by mutableStateOf(coerceToBounds)
        internal set

    var contentSize by mutableStateOf(contentSize)
        internal set

    private val _canvasSize = mutableStateOf(IntegerSize.Zero)
    private var preserveGeometryOnNextCanvasResize = false

    init {
        adjustByCanvasSize(canvasSize)
    }

    var canvasSize: IntegerSize
        get() = _canvasSize.value
        set(value) {
            adjustByCanvasSize(value)
        }

    internal fun syncCanvasSize(
        value: IntegerSize,
        forceScaleAdjustment: Boolean = false,
        adjustScale: Boolean = true,
        preserveBoundsPosition: Boolean = false
    ) {
        syncCanvasGeometry(
            canvasSize = value,
            contentSize = contentSize,
            forceScaleAdjustment = forceScaleAdjustment,
            adjustScale = adjustScale,
            preserveBoundsPosition = preserveBoundsPosition
        )
    }

    internal fun syncCanvasGeometry(
        canvasSize: IntegerSize,
        contentSize: IntSize,
        forceScaleAdjustment: Boolean = false,
        cornerRadiusPercent: Int = 0,
        adjustScale: Boolean = true,
        preserveBoundsPosition: Boolean = false
    ) {
        adjustByCanvasGeometry(
            canvasSize = canvasSize,
            contentSize = contentSize,
            forceScaleAdjustment = forceScaleAdjustment,
            cornerRadiusPercent = cornerRadiusPercent,
            adjustScale = adjustScale,
            preserveBoundsPosition = preserveBoundsPosition
        )
    }

    internal fun markPreserveGeometryOnNextCanvasResize() {
        preserveGeometryOnNextCanvasResize = true
    }

    private fun adjustByCanvasSize(
        value: IntegerSize
    ) {
        adjustByCanvasGeometry(
            canvasSize = value,
            contentSize = contentSize
        )
    }

    private fun adjustByCanvasGeometry(
        canvasSize: IntegerSize,
        contentSize: IntSize,
        forceScaleAdjustment: Boolean = false,
        cornerRadiusPercent: Int = 0,
        adjustScale: Boolean = true,
        preserveBoundsPosition: Boolean = false
    ) {
        val previousCanvasSize = _canvasSize.value
        val previousContentSize = this.contentSize
        if (previousCanvasSize == canvasSize && previousContentSize == contentSize) {
            _canvasSize.value = canvasSize
            this.contentSize = contentSize
            preserveGeometryOnNextCanvasResize = false
            return
        }
        if (preserveGeometryOnNextCanvasResize) {
            _canvasSize.value = canvasSize
            this.contentSize = contentSize
            preserveGeometryOnNextCanvasResize = false
            return
        }
        if (previousCanvasSize != IntegerSize.Zero && previousCanvasSize != canvasSize) {
            if (
                previousCanvasSize.width <= 0 ||
                previousCanvasSize.height <= 0 ||
                canvasSize.width <= 0 ||
                canvasSize.height <= 0
            ) {
                _canvasSize.value = canvasSize
                this.contentSize = contentSize
                return
            }

            val normalizedBoundsPosition = if (preserveBoundsPosition) {
                calculateNormalizedPosition(
                    canvasSize = previousCanvasSize,
                    contentSize = previousContentSize,
                    offset = offset,
                    scale = scale,
                    rotation = rotation,
                    cornerRadiusPercent = cornerRadiusPercent
                )
            } else null
            val sx = canvasSize.width.toFloat() / previousCanvasSize.width
            val sy = canvasSize.height.toFloat() / previousCanvasSize.height
            val referenceScale = min(canvasSize.width, canvasSize.height).toFloat() /
                    min(previousCanvasSize.width, previousCanvasSize.height)

            val contentReferenceScale = previousContentSize.referenceScaleTo(contentSize)
            if (
                adjustScale &&
                contentReferenceScale > 0f &&
                previousContentSize.isSpecified() &&
                contentSize.isSpecified() &&
                (forceScaleAdjustment || !previousContentSize.isBoundedByCanvas(previousCanvasSize))
            ) {
                scale = (scale * referenceScale / contentReferenceScale).fastCoerceIn(
                    minimumValue = SCALE_RANGE.start,
                    maximumValue = SCALE_RANGE.endInclusive
                )
            }

            offset = normalizedBoundsPosition?.let {
                calculateOffsetForNormalizedPosition(
                    normalizedPosition = it,
                    canvasSize = canvasSize,
                    contentSize = contentSize,
                    scale = scale,
                    rotation = rotation,
                    cornerRadiusPercent = cornerRadiusPercent
                )
            } ?: Offset(
                x = offset.x * sx,
                y = offset.y * sy
            )
        }
        _canvasSize.value = canvasSize
        this.contentSize = contentSize
    }

    internal fun normalizedPosition(
        cornerRadiusPercent: Int
    ): Offset? = calculateNormalizedPosition(
        canvasSize = canvasSize,
        contentSize = contentSize,
        offset = offset,
        scale = scale,
        rotation = rotation,
        cornerRadiusPercent = cornerRadiusPercent
    )

    internal fun setNormalizedPosition(
        x: Float? = null,
        y: Float? = null,
        cornerRadiusPercent: Int
    ) {
        if (x == null && y == null) return

        val contentSize = contentSize
        val canvasWidth = canvasSize.width.takeIf { it > 0 } ?: return
        val canvasHeight = canvasSize.height.takeIf { it > 0 } ?: return

        if (contentSize.width <= 0 || contentSize.height <= 0) return

        val halfExtents = contentSize.rotatedHalfExtents(
            degrees = rotation,
            cornerRadiusPercent = cornerRadiusPercent
        )

        val halfWidth = halfExtents.x * scale
        val halfHeight = halfExtents.y * scale
        val layerWidth = halfWidth * 2f
        val layerHeight = halfHeight * 2f
        val currentLeft = canvasWidth / 2f + offset.x - halfWidth
        val currentTop = canvasHeight / 2f + offset.y - halfHeight

        val targetLeft = x?.denormalizeEdgeAware(
            axisSize = canvasWidth.toFloat(),
            layerSize = layerWidth
        ) ?: currentLeft
        val targetTop = y?.denormalizeEdgeAware(
            axisSize = canvasHeight.toFloat(),
            layerSize = layerHeight
        ) ?: currentTop
        val targetOffset = Offset(
            x = targetLeft - canvasWidth / 2f + halfWidth,
            y = targetTop - canvasHeight / 2f + halfHeight
        )

        applyGlobalChanges(
            parentMaxWidth = canvasWidth,
            parentMaxHeight = canvasHeight,
            contentSize = contentSize,
            cornerRadiusPercent = cornerRadiusPercent,
            zoomChange = 1f,
            offsetChange = Offset(
                x = targetOffset.x - offset.x,
                y = targetOffset.y - offset.y
            ),
            rotationChange = 0f
        )
    }

    internal fun coerceInteractiveScale(targetScale: Float): Float {
        val minimum = if (scale < SCALE_RANGE.start) MIN_SCALE_EPSILON else SCALE_RANGE.start
        return targetScale.coerceIn(minimum, SCALE_RANGE.endInclusive)
    }

    internal fun setScalePrecisely(
        targetScale: Float,
        cornerRadiusPercent: Int
    ) {
        val contentSize = contentSize
        val scale = coerceInteractiveScale(targetScale)

        if (contentSize.width <= 0 || contentSize.height <= 0) {
            this.scale = scale
            return
        }

        val canvasWidth = canvasSize.width.takeIf { it > 0 } ?: contentSize.width
        val canvasHeight = canvasSize.height.takeIf { it > 0 } ?: contentSize.height

        applyGlobalChanges(
            parentMaxWidth = canvasWidth,
            parentMaxHeight = canvasHeight,
            contentSize = contentSize,
            cornerRadiusPercent = cornerRadiusPercent,
            zoomChange = scale / this.scale.coerceAtLeast(0.0001f),
            offsetChange = Offset.Zero,
            rotationChange = 0f
        )
    }
}

private fun calculateNormalizedPosition(
    canvasSize: IntegerSize,
    contentSize: IntSize,
    offset: Offset,
    scale: Float,
    rotation: Float,
    cornerRadiusPercent: Int
): Offset? {
    val canvasWidth = canvasSize.width.takeIf { it > 0 } ?: return null
    val canvasHeight = canvasSize.height.takeIf { it > 0 } ?: return null

    if (contentSize.width <= 0 || contentSize.height <= 0) return null

    val halfExtents = contentSize.rotatedHalfExtents(
        degrees = rotation,
        cornerRadiusPercent = cornerRadiusPercent
    )

    val halfWidth = halfExtents.x * scale
    val halfHeight = halfExtents.y * scale
    val layerWidth = halfWidth * 2f
    val layerHeight = halfHeight * 2f
    val left = canvasWidth / 2f + offset.x - halfWidth
    val top = canvasHeight / 2f + offset.y - halfHeight

    return Offset(
        x = left.normalizeEdgeAware(
            axisSize = canvasWidth.toFloat(),
            layerSize = layerWidth
        ),
        y = top.normalizeEdgeAware(
            axisSize = canvasHeight.toFloat(),
            layerSize = layerHeight
        )
    )
}

private fun calculateOffsetForNormalizedPosition(
    normalizedPosition: Offset,
    canvasSize: IntegerSize,
    contentSize: IntSize,
    scale: Float,
    rotation: Float,
    cornerRadiusPercent: Int
): Offset? {
    val canvasWidth = canvasSize.width.takeIf { it > 0 } ?: return null
    val canvasHeight = canvasSize.height.takeIf { it > 0 } ?: return null

    if (contentSize.width <= 0 || contentSize.height <= 0) return null

    val halfExtents = contentSize.rotatedHalfExtents(
        degrees = rotation,
        cornerRadiusPercent = cornerRadiusPercent
    )

    val halfWidth = halfExtents.x * scale
    val halfHeight = halfExtents.y * scale
    val layerWidth = halfWidth * 2f
    val layerHeight = halfHeight * 2f
    val targetLeft = normalizedPosition.x.denormalizeEdgeAware(
        axisSize = canvasWidth.toFloat(),
        layerSize = layerWidth
    )
    val targetTop = normalizedPosition.y.denormalizeEdgeAware(
        axisSize = canvasHeight.toFloat(),
        layerSize = layerHeight
    )

    return Offset(
        x = targetLeft - canvasWidth / 2f + halfWidth,
        y = targetTop - canvasHeight / 2f + halfHeight
    )
}

private fun Float.normalizeEdgeAware(
    axisSize: Float,
    layerSize: Float
): Float {
    val safeAxisSize = axisSize.coerceAtLeast(1f)
    val safeLayerSize = layerSize.coerceAtLeast(1f)
    val maxInsideStart = safeAxisSize - safeLayerSize

    return when {
        maxInsideStart > 0f -> when {
            this < 0f -> this / safeLayerSize
            this + safeLayerSize > safeAxisSize -> 1f + (this - maxInsideStart) / safeLayerSize
            else -> this / maxInsideStart
        }

        maxInsideStart == 0f -> when {
            this < 0f -> this / safeLayerSize
            this > 0f -> 1f + this / safeLayerSize
            else -> 0f
        }

        else -> when {
            this > 0f -> -this / safeLayerSize
            this < maxInsideStart -> 1f + (maxInsideStart - this) / safeLayerSize
            else -> this / maxInsideStart
        }
    }
}

private fun Float.denormalizeEdgeAware(
    axisSize: Float,
    layerSize: Float
): Float {
    val safeAxisSize = axisSize.coerceAtLeast(1f)
    val safeLayerSize = layerSize.coerceAtLeast(1f)
    val maxInsideStart = safeAxisSize - safeLayerSize

    return when {
        maxInsideStart > 0f -> when {
            this < 0f -> this * safeLayerSize
            this > 1f -> maxInsideStart + (this - 1f) * safeLayerSize
            else -> this * maxInsideStart
        }

        maxInsideStart == 0f -> when {
            this < 0f -> this * safeLayerSize
            this > 1f -> (this - 1f) * safeLayerSize
            else -> 0f
        }

        else -> when {
            this < 0f -> -this * safeLayerSize
            this > 1f -> maxInsideStart - (this - 1f) * safeLayerSize
            else -> this * maxInsideStart
        }
    }
}

private fun IntSize.rotatedHalfExtents(
    degrees: Float,
    cornerRadiusPercent: Int
): Offset {
    val halfWidth = width / 2f
    val halfHeight = height / 2f

    val cornerRadiusPx = (
            min(width, height) *
                    (cornerRadiusPercent.coerceIn(0, 50) / 100f)
            ).coerceIn(0f, min(halfWidth, halfHeight))

    // Rounded rectangle can be represented as an inner rectangle expanded by a circle.
    // This gives accurate support extents for collision checks in any rotation.
    val innerHalfWidth = max(0f, halfWidth - cornerRadiusPx)
    val innerHalfHeight = max(0f, halfHeight - cornerRadiusPx)

    val radians = Math.toRadians(degrees.toDouble())
    val cos = abs(cos(radians)).toFloat()
    val sin = abs(sin(radians)).toFloat()

    return Offset(
        x = innerHalfWidth * cos + innerHalfHeight * sin + cornerRadiusPx,
        y = innerHalfWidth * sin + innerHalfHeight * cos + cornerRadiusPx
    )
}

private fun IntSize.isSpecified(): Boolean = width > 0 && height > 0

private fun IntSize.referenceScaleTo(
    value: IntSize
): Float {
    if (!isSpecified() || !value.isSpecified()) return 0f

    return min(value.width, value.height).toFloat() / min(width, height)
}

private fun IntSize.isBoundedByCanvas(
    canvasSize: IntegerSize,
    tolerancePx: Int = 1
): Boolean {
    val maxWidth = canvasSize.width / 2
    val maxHeight = canvasSize.height / 2

    return width >= maxWidth - tolerancePx || height >= maxHeight - tolerancePx
}

internal fun Offset.rotateBy(
    angle: Float
): Offset {
    val angleInRadians = ROTATION_CONST * angle
    val newX = x * cos(angleInRadians) - y * sin(angleInRadians)
    val newY = x * sin(angleInRadians) + y * cos(angleInRadians)
    return Offset(newX, newY)
}

private const val ROTATION_CONST = (Math.PI / 180f).toFloat()
private const val MIN_SCALE_EPSILON = 0.0001f
private val SCALE_RANGE = 0.1f..10f
