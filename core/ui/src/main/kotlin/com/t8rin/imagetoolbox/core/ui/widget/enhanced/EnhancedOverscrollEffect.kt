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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp

@Composable
internal fun rememberEnhancedOverscrollFactory(
    hasBackdrop: Boolean
): OverscrollFactory = rememberDefaultOverscrollFactory(hasBackdrop)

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
