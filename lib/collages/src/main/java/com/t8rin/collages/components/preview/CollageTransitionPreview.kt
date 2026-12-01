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

package com.t8rin.collages.components.preview

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.withClip
import com.t8rin.collages.image.CollageTransitionMasks
import com.t8rin.collages.image.applyCollageTransitionEffect
import com.t8rin.collages.image.collageTransitionBand
import com.t8rin.collages.image.usesPatternMask
import com.t8rin.collages.model.CollageTransition
import com.t8rin.collages.model.blendFraction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CollageTransitionPreview(
    transition: CollageTransition,
    @DrawableRes firstImage: Int,
    @DrawableRes secondImage: Int,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val key = PreviewKey(transition, firstImage, secondImage)
    val preview by produceState(previews.get(key), key) {
        value = previews.get(key) ?: withContext(previewDispatcher) {
            transitionPreview(key, resources)
        }
    }
    Canvas(modifier) {
        preview?.let { bitmap ->
            val scale = max(size.width / bitmap.width, size.height / bitmap.height)
            if (scale <= 0f) return@Canvas
            val cropWidth = (size.width / scale).roundToInt().coerceIn(1, bitmap.width)
            val cropHeight = (size.height / scale).roundToInt().coerceIn(1, bitmap.height)
            drawImage(
                image = bitmap.asImageBitmap(),
                srcOffset = IntOffset(
                    (bitmap.width - cropWidth) / 2,
                    (bitmap.height - cropHeight) / 2
                ),
                srcSize = IntSize(cropWidth, cropHeight),
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
            )
        }
    }
}

private data class PreviewKey(val transition: CollageTransition, val first: Int, val second: Int)
private data class BlendKey(val first: Int, val second: Int, val fraction: Float)

// Newly visible cards share the same decoded photos and base images.
private val previewDispatcher = Dispatchers.Default.limitedParallelism(1)
private val previews = LruCache<PreviewKey, Bitmap>(CollageTransition.entries.size)
private val blends = LruCache<BlendKey, Bitmap>(8)
private val photos = LruCache<Int, Bitmap>(2)
private const val previewBandPercent = 84f

private fun transitionPreview(key: PreviewKey, resources: Resources): Bitmap {
    previews.get(key)?.let { return it }
    val transition = key.transition
    val result = if (transition.usesPatternMask) {
        previewPhotos(key, resources)
    } else {
        val blendKey = BlendKey(key.first, key.second, transition.blendFraction)
        val base = blends.get(blendKey) ?: previewPhotos(key, resources).also {
            blends.put(blendKey, it)
        }
        if (transition == CollageTransition.None || transition == CollageTransition.Smooth) base
        else base.copy(Bitmap.Config.ARGB_8888, true).also { bitmap ->
            val middle = bitmap.width / 2f
            val edge = Path().apply {
                moveTo(middle, 0f)
                lineTo(middle, bitmap.height.toFloat())
            }
            applyCollageTransitionEffect(
                bitmap, transition, edge, collageTransitionBand(middle, previewBandPercent)
            )
        }
    }
    previews.put(key, result)
    return result
}

private fun previewPhotos(key: PreviewKey, resources: Resources): Bitmap {
    val width = 180
    val height = 120
    val middle = width / 2f
    val transition = key.transition
    val band = collageTransitionBand(middle, previewBandPercent)
    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val slots = listOf(
        RectF(0f, 0f, middle, height.toFloat()),
        RectF(middle, 0f, width.toFloat(), height.toFloat())
    )
    val masks = if (transition.blendFraction == 0f) null else CollageTransitionMasks(
        width, height, slots.map { Path().apply { addRect(it, Path.Direction.CW) } },
        previewBandPercent, transition, quickPreview = true
    )
    try {
        slots.forEachIndexed { index, bounds ->
            val id = if (index == 0) key.first else key.second
            val center = width * if (index == 0) .33f else .67f
            val photo = photos.get(id) ?: BitmapFactory.decodeResource(
                resources, id, BitmapFactory.Options().apply {
                    inSampleSize = 2
                    inScaled = false
                }
            ).also { photos.put(id, it) }
            val scale = max(height.toFloat() / photo.height, (width + band) / 2 / photo.width)
            val matrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate(center - photo.width * scale / 2, (height - photo.height * scale) / 2)
            }
            val mask = masks?.masks?.get(index)
            if (mask == null) {
                canvas.withClip(bounds) { drawBitmap(photo, matrix, paint) }
            } else {
                mask.draw(canvas, photo, matrix, allowEmptySpace = false)
            }
        }
    } finally {
        masks?.release()
    }
    return result
}