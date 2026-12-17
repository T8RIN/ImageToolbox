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

package com.t8rin.imagetoolbox.core.ui.widget.image

import android.graphics.RectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import coil3.BitmapImage
import coil3.compose.AsyncImagePainter
import com.t8rin.imagetoolbox.core.ui.theme.White
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.theme.primaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.widget.other.rememberAnimatedBorderPhase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import net.engawapg.lib.zoomable.ZoomState

class PagerPreview(
    state: AsyncImagePainter.State.Success,
    internal val zoomState: ZoomState
) {
    internal val image = state.result.image
    val histogramModel = (image as? BitmapImage)?.bitmap ?: state.result.request.data
    internal val painter = state.painter
    internal var viewport by mutableStateOf(IntSize.Zero)
    internal var loading by mutableStateOf(false)
    internal val zoomed by derivedStateOf { zoomState.scale > 1.01f }

    internal fun visibleBounds(viewport: IntSize, size: Size = viewport.toSize()): RectF {
        val factor = size.previewScale(viewport) / zoomState.scale
        val x = size.width / 2 - zoomState.offsetX * factor
        val y = size.height / 2 - zoomState.offsetY * factor
        val halfWidth = viewport.width * factor / 2
        val halfHeight = viewport.height * factor / 2
        return RectF(x - halfWidth, y - halfHeight, x + halfWidth, y + halfHeight)
    }
}

@Composable
internal fun RowScope.ImageViewerPreview(
    preview: PagerPreview?,
    shape: Shape
) {
    if (preview == null || preview.image.width <= 0 || preview.image.height <= 0) return

    AnimatedVisibility(visible = preview.zoomed) {
        val white = White
        val colors = MaterialTheme.colorScheme
        val shimmerAlpha by animateFloatAsState(if (preview.loading) 1f else 0f)
        val phase = if (shimmerAlpha > 0f) rememberAnimatedBorderPhase(phase = -1f) else null
        val primaryContainerFixed = colors.primaryContainerFixed
        val primaryFixed = colors.primaryFixed
        val shimmerColors = remember(primaryContainerFixed, primaryFixed) {
            val edge = primaryContainerFixed.copy(alpha = 0.45f)
            val highlight = primaryContainerFixed.copy(alpha = 0.75f)
            listOf(edge, highlight, primaryFixed.copy(alpha = 0.75f), highlight, edge)
        }

        val frameColor by animateColorAsState(
            if (!preview.loading) white else primaryFixed
        )

        Picture(
            model = preview.painter,
            modifier = Modifier
                .padding(start = 12.dp)
                .sizeIn(maxWidth = 90.dp, maxHeight = 50.dp)
                .aspectRatio(preview.image.width.toFloat() / preview.image.height)
                .border(
                    width = 0.5.dp,
                    color = primaryFixed.blend(white, 0.5f),
                    shape = shape
                )
                .clip(shape)
                .background(Color.Black)
                .pointerInput(preview) { dragPreview(preview) }
                .drawWithContent {
                    drawContent()
                    val viewport = preview.viewport
                    if (viewport == IntSize.Zero) return@drawWithContent

                    val bounds = preview.visibleBounds(
                        viewport = viewport,
                        size = size
                    )

                    if (!bounds.intersect(0f, 0f, size.width, size.height)) {
                        drawRect(Color.Black.copy(0.55f))
                        return@drawWithContent
                    }

                    clipRect(
                        left = bounds.left,
                        top = bounds.top,
                        right = bounds.right,
                        bottom = bounds.bottom,
                        clipOp = ClipOp.Difference
                    ) {
                        drawRect(Color.Black.copy(0.55f))
                    }

                    val offset = Offset(bounds.left, bounds.top)
                    val frame = Size(bounds.width(), bounds.height())
                    if (phase != null) {
                        val span = (frame.width + frame.height) / 2
                        val shift = (-2 * phase - 1) * span
                        val start = offset + Offset(shift, shift)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = shimmerColors,
                                start = start,
                                end = start + Offset(span, span)
                            ),
                            topLeft = offset,
                            size = frame,
                            alpha = shimmerAlpha
                        )
                    }
                    drawRect(
                        color = frameColor,
                        topLeft = offset,
                        size = frame,
                        style = Stroke(1.5.dp.toPx())
                    )
                }
        )
    }
}

private fun Size.previewScale(viewport: IntSize) = maxOf(
    width / viewport.width,
    height / viewport.height
)

private suspend fun PointerInputScope.dragPreview(preview: PagerPreview) = coroutineScope {
    val positions = Channel<Offset>(Channel.CONFLATED)
    launch {
        for (position in positions) {
            preview.zoomState.centerByLayoutCoordinate(
                offset = position,
                scale = preview.zoomState.scale,
                animationSpec = snap()
            )
        }
    }

    awaitEachGesture {
        val down = awaitFirstDown()
        val viewport = preview.viewport
        if (viewport == IntSize.Zero) return@awaitEachGesture

        down.consume()
        val thumbnail = size.toSize()
        val bounds = preview.visibleBounds(viewport, thumbnail)
        val inside = bounds.contains(down.position.x, down.position.y)
        val grab = if (inside) {
            down.position - Offset(bounds.centerX(), bounds.centerY())
        } else Offset.Zero

        val maxX = (thumbnail.width - bounds.width()).coerceAtLeast(0f) / 2
        val maxY = (thumbnail.height - bounds.height()).coerceAtLeast(0f) / 2
        val scale = thumbnail.previewScale(viewport)

        fun target(position: Offset): Offset {
            val delta = position - thumbnail.center
            val offset = Offset(delta.x.coerceIn(-maxX, maxX), delta.y.coerceIn(-maxY, maxY))
            return viewport.toSize().center + offset / scale
        }

        var isTap = !inside
        val released = drag(down.id) {
            it.consume()
            if (isTap && (it.position - down.position).getDistance() < viewConfiguration.touchSlop) {
                return@drag
            }
            isTap = false
            positions.trySend(target(it.position - grab))
        }
        if (released && isTap) {
            this@coroutineScope.launch {
                preview.zoomState.centerByLayoutCoordinate(
                    offset = target(down.position),
                    scale = preview.zoomState.scale,
                    animationSpec = tween(180)
                )
            }
        }
    }
}