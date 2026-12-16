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

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import coil3.BitmapImage
import coil3.Image
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import net.engawapg.lib.zoomable.ZoomState
import kotlin.math.abs

@Composable
fun Modifier.pagerRegions(
    model: Any?,
    preview: Image?,
    zoomState: ZoomState,
    enabled: Boolean
): Modifier {
    if (!enabled || model == null || preview !is BitmapImage) return this
    val zoomed by remember(zoomState) { derivedStateOf { zoomState.scale > 1.01f } }
    if (!zoomed) return this

    val bitmap = preview.bitmap
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && bitmap.hasGainmap()) return this

    var size by remember { mutableStateOf(IntSize.Zero) }
    var region by remember(model, bitmap, size) { mutableStateOf<PagerRegion?>(null) }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }

    LaunchedEffect(model, bitmap, size, zoomState) {
        val viewport = size
        if (viewport == IntSize.Zero) return@LaunchedEffect

        withContext(Dispatchers.IO) {
            runCatching {
                withPagerDecoder(model) { decoder ->
                    decoder.observeRegions(viewport, zoomState, bitmap) { region = it }
                }
            }
        }
    }

    return onSizeChanged { size = it }.drawWithContent {
        val detail = region ?: return@drawWithContent drawContent()
        val rect = detail.destination
        clipRect(rect.left, rect.top, rect.right, rect.bottom, ClipOp.Difference) {
            this@drawWithContent.drawContent()
        }
        drawContext.canvas.nativeCanvas.drawBitmap(detail.bitmap, detail.matrix, paint)
    }
}

private suspend fun PagerRegionDecoder.observeRegions(
    viewport: IntSize,
    zoomState: ZoomState,
    preview: Bitmap,
    onRegion: (PagerRegion?) -> Unit
) {
    val displayWidth = if (rotated) height else width
    val displayHeight = if (rotated) width else height
    val ratio = displayWidth.toFloat() / displayHeight
    if (abs(preview.width - ratio * preview.height) > maxOf(1f, ratio)) return

    val fit = minOf(
        viewport.width.toFloat() / displayWidth,
        viewport.height.toFloat() / displayHeight
    )
    val transform = Matrix().apply {
        setTranslate(-width / 2f, -height / 2f)
        postScale(if (flipped) -fit else fit, fit)
        postRotate(rotation.toFloat())
        postTranslate(viewport.width / 2f, viewport.height / 2f)
    }
    val inverse = Matrix()
    transform.invert(inverse)
    val previewWidth = minOf(preview.width, displayWidth / previewSample)
    var current: PagerRegion? = null

    snapshotFlow {
        val scale = zoomState.scale
        val left = (viewport.width * (scale - 1) / 2 - zoomState.offsetX) / scale
        val top = (viewport.height * (scale - 1) / 2 - zoomState.offsetY) / scale
        val visible = RectF(left, top, left + viewport.width / scale, top + viewport.height / scale)
        inverse.mapRect(visible)
        val sample = (1.5f / (fit * scale)).toInt().coerceAtLeast(1).takeHighestOneBit()
        val bounds = Rect()
        visible.roundOut(bounds)
        if (displayWidth / sample > previewWidth && bounds.intersect(0, 0, width, height)) {
            bounds to sample
        } else null
    }.conflate().collect { request ->
        if (request == null) {
            current = null
            onRegion(null)
            return@collect
        }
        val [bounds, sample] = request
        if (current?.covers(bounds, sample) == true) return@collect

        // Keep a margin so small pans can reuse the same decoded pixels.
        val region = Rect(bounds)
        region.inset(-128 * sample, -128 * sample)
        if (!region.intersect(0, 0, width, height)) return@collect
        val detail = runInterruptible { decode(region, sample) } ?: return@collect
        detail.prepareToDraw()
        current = PagerRegion(detail, region, sample, transform)
        onRegion(current)
    }
}

private class PagerRegion(
    val bitmap: Bitmap,
    private val bounds: Rect,
    private val sample: Int,
    transform: Matrix
) {
    val destination = RectF(bounds).apply { transform.mapRect(this) }
    val matrix = Matrix().apply {
        setScale(bounds.width().toFloat() / bitmap.width, bounds.height().toFloat() / bitmap.height)
        postTranslate(bounds.left.toFloat(), bounds.top.toFloat())
        postConcat(transform)
    }

    fun covers(visible: Rect, sampleSize: Int): Boolean =
        sample == sampleSize && bounds.contains(visible)
}