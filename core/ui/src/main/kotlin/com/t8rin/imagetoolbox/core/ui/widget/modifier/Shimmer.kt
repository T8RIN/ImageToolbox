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

package com.t8rin.imagetoolbox.core.ui.widget.modifier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme.LocalMaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.t8rin.imagetoolbox.core.ui.theme.blend
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max

fun Modifier.shimmer(
    visible: Boolean,
    color: Color = Color.Unspecified,
): Modifier = this then ShimmerElement(
    visible = visible,
    color = color,
)

private data class ShimmerElement(
    private val visible: Boolean,
    private val color: Color,
) : ModifierNodeElement<ShimmerNode>() {

    override fun create(): ShimmerNode = ShimmerNode(
        visible = visible,
        color = color,
    )

    override fun update(node: ShimmerNode) {
        node.update(
            visible = visible,
            color = color,
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "shimmer"
        properties["visible"] = visible
        properties["color"] = color
    }
}

private class ShimmerNode(
    private var visible: Boolean,
    private var color: Color,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode,
    ObserverModifierNode {

    private val placeholderAlpha = Animatable(if (visible) 1f else 0f)
    private val highlightProgress = Animatable(0f)

    private val paint = Paint()

    private var crossfadeJob: Job? = null
    private var shimmerJob: Job? = null

    private var cachedHighlight: Pair<Color, Brush>? = null

    private val resolvedColor: Color
        get() {
            val colorScheme = currentValueOf(LocalMaterialTheme).colorScheme

            return color.takeOrElse {
                colorScheme.surfaceColorAtElevation(16.dp)
            }
        }

    private val resolvedHighlightColor: Color
        get() {
            val colorScheme = currentValueOf(LocalMaterialTheme).colorScheme

            return Color.Unspecified.blend(
                color = colorScheme.primary,
                fraction = 0.5f,
            )
        }

    override fun onAttach() {
        val targetAlpha = if (visible) 1f else 0f
        if (placeholderAlpha.value != targetAlpha) startCrossfade()
        startOrStopShimmer()
    }

    override fun onDetach() {
        crossfadeJob?.cancel()
        shimmerJob?.cancel()
    }

    fun update(
        visible: Boolean,
        color: Color,
    ) {
        val visibleChanged = this.visible != visible
        val colorChanged = this.color != color

        this.visible = visible
        this.color = color

        if (visibleChanged) {
            startCrossfade()
            startOrStopShimmer()
        }

        if (colorChanged) {
            invalidateDraw()
        }
    }

    override fun onObservedReadsChanged() {
        invalidateDraw()
    }

    private fun startCrossfade() {
        crossfadeJob?.cancel()
        crossfadeJob = coroutineScope.launch {
            placeholderAlpha.animateTo(
                targetValue = if (visible) 1f else 0f,
                animationSpec = spring(),
            ) {
                invalidateDraw()
                startOrStopShimmer()
            }
        }
    }

    private fun startOrStopShimmer() {
        val shouldRun = visible || placeholderAlpha.value >= 0.01f

        if (!shouldRun) {
            shimmerJob?.cancel()
            shimmerJob = null
            return
        }

        if (shimmerJob?.isActive == true) return

        shimmerJob = coroutineScope.launch {
            highlightProgress.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1700, delayMillis = 200),
                    repeatMode = RepeatMode.Restart,
                ),
            ) {
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        observeReads {
            drawShimmer()
        }
    }

    private fun ContentDrawScope.drawShimmer() {
        val placeholderAlpha = placeholderAlpha.value
        val contentAlpha = 1f - placeholderAlpha

        if (contentAlpha in 0.01f..0.99f) {
            paint.alpha = contentAlpha
            withLayer(paint) {
                drawContent()
            }
        } else if (contentAlpha >= 0.99f) {
            drawContent()
        }

        if (placeholderAlpha < 0.01f) return

        val placeholderColor = resolvedColor
        if (placeholderAlpha in 0.01f..0.99f) {
            paint.alpha = placeholderAlpha
            withLayer(paint) {
                drawPlaceholder(placeholderColor)
            }
        } else {
            drawPlaceholder(placeholderColor)
        }
    }

    private fun ContentDrawScope.drawPlaceholder(color: Color) {
        val progress = highlightProgress.value
        drawRect(color = color)
        val highlightAlpha = if (progress <= 0.6f) lerp(0f, 1f, progress / 0.6f)
        else lerp(1f, 0f, (progress - 0.6f) / 0.4f)
        if (highlightAlpha <= 0f) return

        val highlightColor = resolvedHighlightColor
        val brush = cachedHighlight?.takeIf { it.first == highlightColor }?.second
            ?: Brush.radialGradient(
                colors = listOf(
                    highlightColor.copy(alpha = 0f),
                    highlightColor,
                    highlightColor.copy(alpha = 0f)
                ),
                center = Offset.Zero,
                radius = 1f
            ).also { cachedHighlight = highlightColor to it }
        val radius = (max(size.width, size.height) * progress * 2f).coerceAtLeast(0.01f)
        scale(radius, pivot = Offset.Zero) {
            drawRect(brush = brush, size = size / radius, alpha = highlightAlpha)
        }
    }
}

private inline fun ContentDrawScope.withLayer(
    paint: Paint,
    drawBlock: ContentDrawScope.() -> Unit,
) = drawIntoCanvas { canvas ->
    canvas.saveLayer(size.toRect(), paint)
    drawBlock()
    canvas.restore()
}