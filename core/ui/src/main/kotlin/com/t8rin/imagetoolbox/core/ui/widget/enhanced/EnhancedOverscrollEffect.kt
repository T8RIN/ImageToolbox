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

package com.t8rin.imagetoolbox.core.ui.widget.enhanced

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.spring
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.foundation.rememberPlatformOverscrollFactory
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.settings.domain.model.OverscrollType
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

@Composable
internal fun rememberEnhancedOverscrollFactory(
    hasBackdrop: Boolean,
    type: OverscrollType
): OverscrollFactory? = when (type) {
    OverscrollType.DEFAULT -> rememberDefaultOverscrollFactory(hasBackdrop)
    OverscrollType.ANDROID_NATIVE -> rememberPlatformOverscrollFactory()
    OverscrollType.DISABLED -> null
    else -> remember(type) { PresetOverscrollFactory(type) }
}

@Composable
private fun rememberDefaultOverscrollFactory(hasBackdrop: Boolean): OverscrollFactory =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || hasBackdrop) {
        WallpaperOverscrollFactory
    } else {
        rememberPlatformOverscrollFactory()
    }

private data object WallpaperOverscrollFactory : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = WallpaperOverscrollEffect()
}

private class WallpaperOverscrollEffect : OverscrollEffect {
    private var viewport = IntSize.Zero
    private var pull by mutableStateOf(Offset.Zero)
    private var springJob: Job? = null
    private val layoutNode = StretchLayoutNode()

    override val node: DelegatableNode = layoutNode
    override val isInProgress: Boolean get() = pull != Offset.Zero

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset
    ): Offset {
        if (!canStretch()) {
            resetPull()
            return performScroll(delta)
        }

        val fromTouch = source == NestedScrollSource.UserInput
        if (fromTouch) cancelSpring()
        val multiplier = if (source == NestedScrollSource.SideEffect) 4f else 1f
        val relaxed = Offset(
            relaxPull(pull.x, delta.x, multiplier),
            relaxPull(pull.y, delta.y, multiplier)
        )
        if (relaxed != Offset.Zero) pull += relaxed * multiplier

        val available = delta - relaxed
        val scrolled = performScroll(available)
        if (fromTouch) {
            val leftover = available - scrolled
            pull = Offset(
                addPull(pull.x, leftover.x, viewport.width),
                addPull(pull.y, leftover.y, viewport.height)
            )
            if (pull != Offset.Zero && scrolled != Offset.Zero && leftover == Offset.Zero) {
                release(Velocity.Zero)
            }
        }
        return relaxed + scrolled
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity
    ) {
        if (!canStretch()) {
            resetPull()
            performFling(velocity)
            return
        }

        val absorbed = absorbReverseFling(velocity)
        val available = velocity - absorbed
        val scrolled = performFling(available)
        currentCoroutineContext().ensureActive()
        release(absorbed + available - scrolled)
    }

    private fun canStretch(): Boolean = layoutNode.isAttached &&
            viewport.width > 0 && viewport.height > 0 &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled())

    private fun absorbReverseFling(velocity: Velocity): Velocity {
        val reversesX = pull.x * velocity.x < 0f
        val reversesY = pull.y * velocity.y < 0f
        if (!reversesX && !reversesY) return Velocity.Zero

        val decay = splineBasedDecay<Float>(layoutNode.requireDensity())
        return Velocity(
            if (reversesX && abs(decay.calculateTargetValue(0f, velocity.x)) <= abs(pull.x)) {
                velocity.x
            } else 0f,
            if (reversesY && abs(decay.calculateTargetValue(0f, velocity.y)) <= abs(pull.y)) {
                velocity.y
            } else 0f
        )
    }

    private fun release(velocity: Velocity) {
        cancelSpring()
        if (!layoutNode.isAttached || (pull == Offset.Zero && velocity == Velocity.Zero)) return

        val initial = pull
        val xLimit = pullLimit(initial.x, velocity.x, viewport.width)
        val yLimit = pullLimit(initial.y, velocity.y, viewport.height)
        val lower = Offset(minOf(xLimit, 0f), minOf(yLimit, 0f))
        val upper = Offset(maxOf(xLimit, 0f), maxOf(yLimit, 0f))
        val start =
            Offset(initial.x.coerceIn(lower.x, upper.x), initial.y.coerceIn(lower.y, upper.y))
        val launchVelocity = Offset(velocity.x * 13f, velocity.y * 13f)
        springJob = layoutNode.coroutineScope.launch {
            val animation = Animatable(start, Offset.VectorConverter)
            animation.updateBounds(lower, upper)
            val result = animation.animateTo(Offset.Zero, ReleaseSpring, launchVelocity) {
                pull = value
            }
            if (result.endReason == AnimationEndReason.BoundReached && animation.value != Offset.Zero) {
                animation.animateTo(Offset.Zero, ReleaseSpring) { pull = value }
            }
            pull = Offset.Zero
        }
    }

    private fun cancelSpring() {
        springJob?.cancel()
        springJob = null
    }

    private fun resetPull() {
        cancelSpring()
        pull = Offset.Zero
    }

    private inner class StretchLayoutNode : Modifier.Node(), LayoutModifierNode {
        override fun MeasureScope.measure(
            measurable: Measurable,
            constraints: Constraints
        ): MeasureResult {
            val placeable = measurable.measure(constraints)
            viewport = IntSize(placeable.width, placeable.height)
            return layout(placeable.width, placeable.height) {
                placeable.placeWithLayer(0, 0) {
                    val current = pull
                    scaleX = stretchScale(current.x, size.width)
                    scaleY = stretchScale(current.y, size.height)
                    transformOrigin = TransformOrigin(
                        pivotFractionX = if (current.x < 0f) 1f else 0f,
                        pivotFractionY = if (current.y < 0f) 1f else 0f
                    )
                }
            }
        }

        override fun onDetach() {
            resetPull()
            viewport = IntSize.Zero
        }
    }
}

private val ReleaseSpring = spring(
    stiffness = 608f,
    dampingRatio = 0.98f,
    visibilityThreshold = Offset(0.5f, 0.5f)
)

private fun relaxPull(pull: Float, delta: Float, multiplier: Float): Float = when {
    pull > 0f && delta < 0f -> delta.coerceAtLeast(-pull / multiplier)
    pull < 0f && delta > 0f -> delta.coerceAtMost(-pull / multiplier)
    else -> 0f
}

private fun addPull(pull: Float, delta: Float, size: Int): Float = if (abs(delta) > 0.5f) {
    (pull + delta).coerceIn(-size.toFloat(), size.toFloat())
} else pull

private fun pullLimit(pull: Float, velocity: Float, size: Int): Float = when {
    pull > 0f || (pull == 0f && velocity > 0f) -> size.toFloat()
    pull < 0f || velocity < 0f -> -size.toFloat()
    else -> 0f
}

private fun stretchScale(pull: Float, size: Float): Float {
    if (pull == 0f || size <= 0f) return 1f
    val distance = (abs(pull) / size).coerceAtMost(1f)
    // EdgeEffect's resistance, scaled to approximate the motion of the platform's nonuniform stretch.
    val stretch = 0.016f * (distance + 1f - exp(-8.24f * distance))
    return 1f + 1.18f * stretch
}

private data class PresetOverscrollFactory(
    val type: OverscrollType
) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = PresetOverscrollEffect(type)
}

private class PresetOverscrollEffect(private val type: OverscrollType) : OverscrollEffect {
    private val drawsEdge = type == OverscrollType.GLOW || type == OverscrollType.EDGE_HIGHLIGHT
    private val releaseSpring = spring(
        stiffness = when (type) {
            OverscrollType.SOFT_STRETCH, OverscrollType.SOFT_BOUNCE -> 245f
            OverscrollType.SPRING -> 290f
            OverscrollType.IOS_STYLE -> 320f
            OverscrollType.ZOOM_OUT -> 420f
            OverscrollType.BOUNCE -> 460f
            else -> 630f
        },
        dampingRatio = when (type) {
            OverscrollType.SPRING -> 0.54f
            OverscrollType.BOUNCE -> 0.62f
            OverscrollType.IOS_STYLE, OverscrollType.SOFT_BOUNCE -> 0.86f
            else -> 1f
        },
        visibilityThreshold = Offset(0.5f, 0.5f)
    )

    private var viewport = IntSize.Zero
    private var pull by mutableStateOf(Offset.Zero)
    private var animation: Job? = null
    private val effectNode = if (drawsEdge) EdgeNode() else MotionNode()

    override val node: DelegatableNode = effectNode
    override val isInProgress: Boolean get() = pull != Offset.Zero

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset
    ): Offset {
        if (!canOverscroll()) {
            reset()
            return performScroll(delta)
        }

        val fromTouch = source == NestedScrollSource.UserInput
        if (fromTouch) animation?.cancel()
        val multiplier = if (fromTouch) 1f else 4f
        val released = Offset(
            relax(pull.x, delta.x * multiplier),
            relax(pull.y, delta.y * multiplier)
        )
        if (released != Offset.Zero) pull += released

        val consumedByEffect = if (drawsEdge) Offset.Zero else released / multiplier
        val available = delta - consumedByEffect
        val scrolled = performScroll(available)
        if (fromTouch) {
            val leftover = available - scrolled
            val added = Offset(
                leftover.x.takeIf { abs(it) > 0.5f } ?: 0f,
                leftover.y.takeIf { abs(it) > 0.5f } ?: 0f
            )
            pull = limit(pull + added)
            if (pull != Offset.Zero && scrolled != Offset.Zero && added == Offset.Zero) {
                settle(Velocity.Zero)
            }
        }
        return consumedByEffect + scrolled
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity
    ) {
        val remaining = velocity - performFling(velocity)
        currentCoroutineContext().ensureActive()
        if (canOverscroll()) settle(remaining) else reset()
    }

    private fun canOverscroll(): Boolean = effectNode.isAttached &&
            viewport.width > 0 && viewport.height > 0 &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled())

    private fun settle(velocity: Velocity) {
        animation?.cancel()
        if (!effectNode.isAttached || (pull == Offset.Zero && velocity == Velocity.Zero)) return

        val start = pull
        val speed = Offset(velocity.x, velocity.y) * 3f
        animation = effectNode.coroutineScope.launch {
            Animatable(start, Offset.VectorConverter).animateTo(
                targetValue = Offset.Zero,
                animationSpec = releaseSpring,
                initialVelocity = speed
            ) {
                pull = limit(value)
            }
            pull = Offset.Zero
        }
    }

    private fun limit(value: Offset): Offset {
        val width = viewport.width.toFloat()
        val height = viewport.height.toFloat()
        return Offset(value.x.coerceIn(-width, width), value.y.coerceIn(-height, height))
    }

    private fun reset() {
        animation?.cancel()
        animation = null
        pull = Offset.Zero
    }

    private open inner class PresetNode : Modifier.Node() {
        override fun onDetach() {
            reset()
            viewport = IntSize.Zero
        }
    }

    private inner class MotionNode : PresetNode(), LayoutModifierNode {
        override fun MeasureScope.measure(
            measurable: Measurable,
            constraints: Constraints
        ): MeasureResult {
            val child = measurable.measure(constraints)
            viewport = IntSize(child.width, child.height)
            return layout(child.width, child.height) {
                child.placeWithLayer(0, 0) {
                    val current = pull
                    when (type) {
                        OverscrollType.IOS_STYLE -> {
                            translationX = rubberBand(current.x, size.width)
                            translationY = rubberBand(current.y, size.height)
                        }

                        OverscrollType.SPRING -> {
                            translationX = rubberBand(current.x, size.width) * 0.62f
                            translationY = rubberBand(current.y, size.height) * 0.62f
                            scaleX = 1f + strength(current.x, size.width) * 0.024f
                            scaleY = 1f + strength(current.y, size.height) * 0.024f
                            transformOrigin = TransformOrigin(
                                pivotFractionX = pivot(current.x, compress = false),
                                pivotFractionY = pivot(current.y, compress = false)
                            )
                        }

                        OverscrollType.ZOOM_OUT -> {
                            val amount = maxOf(
                                strength(current.x, size.width),
                                strength(current.y, size.height)
                            )
                            val scale = 1f - 0.035f * amount
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin.Center
                            translationX = rubberBand(current.x, size.width) * 0.32f
                            translationY = rubberBand(current.y, size.height) * 0.32f
                        }

                        OverscrollType.BOUNCE, OverscrollType.SOFT_BOUNCE -> {
                            val travel = if (type == OverscrollType.BOUNCE) 0.05f else 0.085f
                            translationX = current.x.sign * size.width * strength(
                                current.x,
                                size.width
                            ) * travel
                            translationY = current.y.sign * size.height * strength(
                                current.y,
                                size.height
                            ) * travel
                        }

                        else -> {
                            val stretch = when (type) {
                                OverscrollType.SOFT_STRETCH -> 0.022f
                                OverscrollType.COMPRESS -> -0.035f
                                else -> 0.045f
                            }
                            scaleX = 1f + strength(current.x, size.width) * stretch
                            scaleY = 1f + strength(current.y, size.height) * stretch
                            val compress = type == OverscrollType.COMPRESS
                            transformOrigin = TransformOrigin(
                                pivotFractionX = pivot(current.x, compress),
                                pivotFractionY = pivot(current.y, compress)
                            )
                        }
                    }
                }
            }
        }
    }

    private inner class EdgeNode : PresetNode(), DrawModifierNode,
        CompositionLocalConsumerModifierNode {
        override fun ContentDrawScope.draw() {
            viewport = IntSize(size.width.roundToInt(), size.height.roundToInt())
            drawContent()
            val current = pull
            if (current == Offset.Zero) return

            val color = currentValueOf(LocalContentColor)
            drawEdge(current.x, vertical = false, color = color)
            drawEdge(current.y, vertical = true, color = color)
        }
    }

    private fun DrawScope.drawEdge(pull: Float, vertical: Boolean, color: Color) {
        val length = if (vertical) size.height else size.width
        val amount = strength(pull, length)
        if (amount == 0f) return

        val glow = type == OverscrollType.GLOW
        val thickness = (if (glow) 42.dp.toPx() * amount else 2.dp.toPx()).coerceAtMost(length)
        val start = if (pull > 0f) 0f else length - thickness
        val topLeft = if (vertical) Offset(0f, start) else Offset(start, 0f)
        val bounds = if (vertical) Size(size.width, thickness) else Size(thickness, size.height)
        val tint = color.copy(alpha = amount * if (glow) 0.52f else 1f)
        if (glow) {
            val transparent = tint.copy(alpha = 0f)
            val colors = if (pull > 0f) listOf(tint, transparent) else listOf(transparent, tint)
            val brush = if (vertical) {
                Brush.verticalGradient(colors, startY = start, endY = start + thickness)
            } else {
                Brush.horizontalGradient(colors, startX = start, endX = start + thickness)
            }
            drawRect(brush, topLeft = topLeft, size = bounds)
        } else {
            drawRect(tint, topLeft = topLeft, size = bounds)
        }
    }
}

private fun relax(pull: Float, delta: Float): Float = when {
    pull > 0f && delta < 0f -> delta.coerceAtLeast(-pull)
    pull < 0f && delta > 0f -> delta.coerceAtMost(-pull)
    else -> 0f
}

private fun strength(pull: Float, length: Float): Float = if (length > 0f) {
    1f - exp(-8f * (abs(pull) / length).coerceAtMost(1f))
} else 0f

private fun pivot(pull: Float, compress: Boolean): Float {
    val atEnd = if (compress) pull > 0f else pull < 0f
    return if (atEnd) 1f else 0f
}

private fun rubberBand(pull: Float, length: Float): Float {
    if (length <= 0f) return 0f
    val distance = pull * 0.55f
    return distance / (1f + abs(distance) / (length * 0.24f))
}
